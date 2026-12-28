import AVFoundation
import CoreImage
import Shared
import UIKit

private final class StudioPreviewView: UIView {
    var orientationChanged: ((UIInterfaceOrientation) -> Void)?
    private var lastOrientation: UIInterfaceOrientation = .unknown

    override init(frame: CGRect) {
        super.init(frame: frame)
        backgroundColor = .black
        layer.contentsGravity = .resizeAspectFill
        clipsToBounds = true
        isUserInteractionEnabled = false
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) is unavailable") }

    override func layoutSubviews() {
        super.layoutSubviews()
        if let orientation = window?.windowScene?.interfaceOrientation,
           orientation != .unknown, orientation != lastOrientation {
            lastOrientation = orientation
            orientationChanged?(orientation)
        }
    }

    func display(_ image: CGImage) {
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        layer.contents = image
        CATransaction.commit()
    }
}

final class NativeStudioCamera: NSObject, IosStudioCameraSession,
    AVCapturePhotoCaptureDelegate, AVCaptureVideoDataOutputSampleBufferDelegate {
    private let session = AVCaptureSession()
    private let photoOutput = AVCapturePhotoOutput()
    private let videoOutput = AVCaptureVideoDataOutput()
    private let sessionQueue = DispatchQueue(label: "tamo.studio.session")
    private let frameQueue = DispatchQueue(label: "tamo.studio.frames")
    private let ciContext = CIContext(options: [.cacheIntermediates: false])
    private let frameInFlight = DispatchSemaphore(value: 1)
    private weak var preview: StudioPreviewView?
    private var input: AVCaptureDeviceInput?
    private var zoomBase: CGFloat = 1
    private var front = false
    private var rotation: CGFloat = 90
    private var filter = "Original"
    private var generation = 0
    private var shots: [Int64: (CGFloat, IosStudioImageListener)] = [:]
    private let filterLock = NSLock()

    private(set) var minZoom: Float = 1
    private(set) var maxZoom: Float = 1
    private(set) var minExposure: Int32 = 0
    private(set) var maxExposure: Int32 = 0
    private(set) var exposureStep: Float = 0
    private(set) var hasTorch = false
    private(set) var hasFront = false

    func makePreview() -> UIView {
        let view = StudioPreviewView(frame: .zero)
        view.orientationChanged = { [weak self] orientation in
            guard let self else { return }
            let angle: CGFloat
            switch orientation {
            case .landscapeLeft: angle = 180
            case .landscapeRight: angle = 0
            case .portraitUpsideDown: angle = 270
            default: angle = 90
            }
            self.sessionQueue.async {
                self.rotation = angle
                self.updateConnections()
            }
        }
        preview = view
        return view
    }

    func start(front: Bool, listener: IosStudioReadyListener) {
        generation += 1
        let token = generation
        let begin = { [weak self] (authorized: Bool) in
            DispatchQueue.main.async {
                guard let self, self.generation == token else { return }
                guard authorized else { listener.onReady(ready: false); return }
                self.sessionQueue.async {
                    let result = self.configure(front: front)
                    DispatchQueue.main.async {
                        guard self.generation == token else { return }
                        if let result {
                            self.minZoom = result.0
                            self.maxZoom = result.1
                            self.minExposure = result.2
                            self.maxExposure = result.3
                            self.exposureStep = 1.0 / 3.0
                            self.hasTorch = result.4
                            self.hasFront = UIImagePickerController.isCameraDeviceAvailable(.front)
                            listener.onReady(ready: true)
                        } else {
                            listener.onReady(ready: false)
                        }
                    }
                }
            }
        }
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized: begin(true)
        case .notDetermined: AVCaptureDevice.requestAccess(for: .video, completionHandler: begin)
        default: begin(false)
        }
    }

    private func configure(front: Bool) -> (Float, Float, Int32, Int32, Bool)? {
        let position: AVCaptureDevice.Position = front ? .front : .back
        let types: [AVCaptureDevice.DeviceType] = front
            ? [.builtInTrueDepthCamera, .builtInWideAngleCamera]
            : [.builtInTripleCamera, .builtInDualWideCamera, .builtInDualCamera, .builtInWideAngleCamera]
        let discovery = AVCaptureDevice.DiscoverySession(deviceTypes: types, mediaType: .video, position: position)
        guard let device = types.compactMap({ type in discovery.devices.first { $0.deviceType == type } }).first,
              let nextInput = try? AVCaptureDeviceInput(device: device) else { return nil }
        session.beginConfiguration()
        session.sessionPreset = .photo
        if let input { session.removeInput(input) }
        guard session.canAddInput(nextInput) else { session.commitConfiguration(); return nil }
        session.addInput(nextInput)
        input = nextInput
        self.front = front
        if !session.outputs.contains(photoOutput) {
            guard session.canAddOutput(photoOutput) else { session.commitConfiguration(); return nil }
            session.addOutput(photoOutput)
            photoOutput.maxPhotoQualityPrioritization = .quality
        }
        if !session.outputs.contains(videoOutput) {
            videoOutput.alwaysDiscardsLateVideoFrames = true
            videoOutput.videoSettings = [kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32BGRA]
            videoOutput.setSampleBufferDelegate(self, queue: frameQueue)
            guard session.canAddOutput(videoOutput) else { session.commitConfiguration(); return nil }
            session.addOutput(videoOutput)
        }
        zoomBase = (device.deviceType == .builtInTripleCamera || device.deviceType == .builtInDualWideCamera)
            ? CGFloat(truncating: device.virtualDeviceSwitchOverVideoZoomFactors.first ?? 1) : 1
        session.commitConfiguration()
        let supported = device.activeFormat.supportedMaxPhotoDimensions
        let preferred = supported.filter { Int64($0.width) * Int64($0.height) <= 12_500_000 }
        if let dimensions = (preferred.isEmpty ? supported : preferred).max(by: {
            Int64($0.width) * Int64($0.height) < Int64($1.width) * Int64($1.height)
        }) { photoOutput.maxPhotoDimensions = dimensions }
        updateConnections()
        if !session.isRunning { session.startRunning() }
        let minimum = max(0.1, device.minAvailableVideoZoomFactor / zoomBase)
        let maximum = min(5, device.maxAvailableVideoZoomFactor / zoomBase)
        let low = Int32(ceil(device.minExposureTargetBias * 3))
        let high = Int32(floor(device.maxExposureTargetBias * 3))
        return (Float(minimum), Float(max(minimum, maximum)), low, high, device.hasTorch)
    }

    private func updateConnections() {
        for connection in [videoOutput.connection(with: .video), photoOutput.connection(with: .video)].compactMap({ $0 }) {
            if connection.isVideoRotationAngleSupported(rotation) { connection.videoRotationAngle = rotation }
            if connection.isVideoMirroringSupported {
                connection.automaticallyAdjustsVideoMirroring = false
                connection.isVideoMirrored = front
            }
        }
    }

    func setControls(zoom: Float, exposure: Int32, torch: Bool) {
        sessionQueue.async {
            guard let device = self.input?.device, (try? device.lockForConfiguration()) != nil else { return }
            defer { device.unlockForConfiguration() }
            let factor = CGFloat(zoom) * self.zoomBase
            device.videoZoomFactor = min(device.maxAvailableVideoZoomFactor, max(device.minAvailableVideoZoomFactor, factor))
            let bias = min(device.maxExposureTargetBias, max(device.minExposureTargetBias, Float(exposure) / 3))
            device.setExposureTargetBias(bias, completionHandler: nil)
            if device.hasTorch, device.isTorchModeSupported(.on) {
                if torch { try? device.setTorchModeOn(level: AVCaptureDevice.maxAvailableTorchLevel) }
                else { device.torchMode = .off }
            }
        }
    }

    private func currentFilter() -> String {
        filterLock.lock()
        defer { filterLock.unlock() }
        return filter
    }

    func setFilter(filter: String) {
        filterLock.lock()
        self.filter = filter
        filterLock.unlock()
    }

    func capture(ratio: Float, listener: IosStudioImageListener) {
        sessionQueue.async {
            guard self.session.isRunning else {
                DispatchQueue.main.async { listener.onImage(image: nil) }
                return
            }
            let settings = AVCapturePhotoSettings()
            settings.photoQualityPrioritization = .quality
            if #available(iOS 16.0, *) { settings.maxPhotoDimensions = self.photoOutput.maxPhotoDimensions }
            self.shots[settings.uniqueID] = (CGFloat(ratio), listener)
            self.photoOutput.capturePhoto(with: settings, delegate: self)
        }
    }

    func photoOutput(_ output: AVCapturePhotoOutput, didFinishProcessingPhoto photo: AVCapturePhoto, error: Error?) {
        let id = photo.resolvedSettings.uniqueID
        let image = error == nil ? photo.fileDataRepresentation().flatMap(UIImage.init(data:)) : nil
        sessionQueue.async {
            guard let (ratio, listener) = self.shots.removeValue(forKey: id) else { return }
            let cropped = image.flatMap { Self.crop($0, ratio: ratio) }
            DispatchQueue.main.async { listener.onImage(image: cropped) }
        }
    }

    private static func crop(_ image: UIImage, ratio: CGFloat) -> UIImage? {
        guard ratio > 0, image.size.width > 0, image.size.height > 0 else { return nil }
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let scale = min(1, 3000 / max(image.size.width, image.size.height))
        let size = CGSize(width: image.size.width * scale, height: image.size.height * scale)
        let upright = UIGraphicsImageRenderer(size: size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: size))
        }
        guard let cg = upright.cgImage else { return nil }
        let w = CGFloat(cg.width), h = CGFloat(cg.height)
        let cw = min(w, h * ratio), ch = min(h, w / ratio)
        guard let result = cg.cropping(to: CGRect(x: (w - cw) / 2, y: (h - ch) / 2, width: cw, height: ch)) else { return nil }
        return UIImage(cgImage: result)
    }

    func captureOutput(_ output: AVCaptureOutput, didOutput sampleBuffer: CMSampleBuffer, from connection: AVCaptureConnection) {
        guard frameInFlight.wait(timeout: .now()) == .success else { return }
        guard let buffer = CMSampleBufferGetImageBuffer(sampleBuffer) else { frameInFlight.signal(); return }
        let source = CIImage(cvPixelBuffer: buffer)
        let processed = Self.applyFilter(currentFilter(), to: source)
        guard let image = ciContext.createCGImage(processed, from: source.extent) else { frameInFlight.signal(); return }
        DispatchQueue.main.async { [weak self] in
            guard let self else { return }
            self.preview?.display(image)
            self.frameInFlight.signal()
        }
    }

    private static func applyFilter(_ name: String, to image: CIImage) -> CIImage {
        if name == "Mono" { return image.applyingFilter("CIColorControls", parameters: [kCIInputSaturationKey: 0]) }
        let matrix: [[CGFloat]]
        switch name {
        case "Punch": matrix = [[1.18,0,0,-12],[0,1.18,0,-12],[0,0,1.18,-12]]
        case "Warm": matrix = [[1.10,0.04,0,8],[0.02,1.03,0,4],[0,0,0.86,-6]]
        case "Fade": matrix = [[0.88,0.03,0.03,18],[0.02,0.88,0.03,18],[0.02,0.04,0.90,20]]
        case "Slate": matrix = [[0.76,0.14,0.10,-10],[0.14,0.78,0.12,-8],[0.14,0.16,0.88,-2]]
        default: return image
        }
        func vector(_ row: [CGFloat]) -> CIVector { CIVector(x: row[0], y: row[1], z: row[2], w: 0) }
        return image.applyingFilter("CIColorMatrix", parameters: [
            "inputRVector": vector(matrix[0]), "inputGVector": vector(matrix[1]), "inputBVector": vector(matrix[2]),
            "inputBiasVector": CIVector(x: matrix[0][3]/255, y: matrix[1][3]/255, z: matrix[2][3]/255, w: 0)
        ])
    }

    func stop() {
        generation += 1
        sessionQueue.async {
            if let device = self.input?.device, device.hasTorch, (try? device.lockForConfiguration()) != nil {
                device.torchMode = .off
                device.unlockForConfiguration()
            }
            if self.session.isRunning { self.session.stopRunning() }
            let pending = self.shots.values.map { $0.2 }
            self.shots.removeAll()
            DispatchQueue.main.async { pending.forEach { $0.onImage(image: nil) } }
        }
    }
}
