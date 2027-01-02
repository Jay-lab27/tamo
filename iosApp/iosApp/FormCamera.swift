import AVFoundation
import Shared
import UIKit
import Vision

private enum FormFiles {
    static func folder(_ permanent: Bool) -> URL {
        let base = FileManager.default.urls(for: permanent ? .applicationSupportDirectory : .cachesDirectory,
                                            in: .userDomainMask)[0]
        let dir = base.appendingPathComponent("form-videos", isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        var url = dir
        var values = URLResourceValues()
        values.isExcludedFromBackup = true
        try? url.setResourceValues(values)
        return dir
    }
    static func file(_ id: String, _ permanent: Bool) -> URL? {
        guard UUID(uuidString: id) != nil else { return nil }
        return folder(permanent).appendingPathComponent(id.lowercased() + ".mov")
    }
    static func delete(_ id: String) {
        for permanent in [false, true] {
            if let url = file(id, permanent) { try? FileManager.default.removeItem(at: url) }
        }
    }
}

private final class FormPlayerView: UIView {
    private let player: AVPlayer
    private let playerLayer: AVPlayerLayer
    init(url: URL) {
        player = AVPlayer(url: url)
        playerLayer = AVPlayerLayer(player: player)
        super.init(frame: .zero)
        playerLayer.videoGravity = .resizeAspect
        layer.addSublayer(playerLayer)
        backgroundColor = .black
        player.play()
    }
    required init?(coder: NSCoder) { fatalError("init(coder:) is unavailable") }
    override func layoutSubviews() {
        super.layoutSubviews()
        playerLayer.frame = bounds
    }
    deinit { player.pause() }
}

final class NativeFormHost: NSObject, IosFormHost {
    func createSession() -> IosFormSession { NativeFormSession() }
    func makePlayer(id: String) -> UIView {
        let urls = [FormFiles.file(id, true), FormFiles.file(id, false)].compactMap { $0 }
        guard let url = urls.first(where: { FileManager.default.fileExists(atPath: $0.path) }) else {
            return UIView()
        }
        return FormPlayerView(url: url)
    }
    func retainVideo(id: String) -> Bool {
        guard let source = FormFiles.file(id, false), let target = FormFiles.file(id, true) else { return false }
        do {
            try FileManager.default.moveItem(at: source, to: target)
            return true
        } catch { return false }
    }
    func deleteVideo(id: String) { FormFiles.delete(id) }
    func clearVideos() {
        for permanent in [false, true] {
            try? FileManager.default.removeItem(at: FormFiles.folder(permanent))
        }
    }
}

private final class FormPreview: UIView {
    private let preview: AVCaptureVideoPreviewLayer
    init(session: AVCaptureSession) {
        preview = AVCaptureVideoPreviewLayer(session: session)
        super.init(frame: .zero)
        preview.videoGravity = .resizeAspect
        backgroundColor = .black
        layer.addSublayer(preview)
    }
    required init?(coder: NSCoder) { fatalError("init(coder:) is unavailable") }
    override func layoutSubviews() {
        super.layoutSubviews()
        preview.frame = bounds
        if let connection = preview.connection, connection.isVideoOrientationSupported {
            connection.videoOrientation = .portrait
        }
    }
}

private final class NativeFormSession: NSObject, IosFormSession,
    AVCaptureVideoDataOutputSampleBufferDelegate, AVCaptureFileOutputRecordingDelegate {
    private let session = AVCaptureSession()
    private let movie = AVCaptureMovieFileOutput()
    private let data = AVCaptureVideoDataOutput()
    private let sessionQueue = DispatchQueue(label: "tamo.form.session")
    private let frameQueue = DispatchQueue(label: "tamo.form.frames")
    private let frameLock = NSLock()
    private var analyzing = false
    private var lastFrame: TimeInterval = 0
    private var listener: IosFormListener?
    private var recordingURL: URL?
    private var destination: URL?
    private var segments: [URL] = []
    private var closed = false
    private var stopping = false
    private var pausing = false

    func makePreview() -> UIView { FormPreview(session: session) }
    func start(listener: IosFormListener) {
        self.listener = listener
        let begin: (Bool) -> Void = { [weak self] allowed in
            guard let self else { return }
            guard allowed else {
                DispatchQueue.main.async { [weak self] in self?.listener?.onReady(ready: false) }
                return
            }
            self.sessionQueue.async { [weak self] in
                guard let self, !self.closed else { return }
                self.session.beginConfiguration()
                self.session.sessionPreset = .medium
                guard let camera = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .back),
                      let input = try? AVCaptureDeviceInput(device: camera),
                      self.session.canAddInput(input), self.session.canAddOutput(self.movie),
                      self.session.canAddOutput(self.data) else {
                    self.session.commitConfiguration()
                    DispatchQueue.main.async { [weak self] in self?.listener?.onReady(ready: false) }
                    return
                }
                self.session.addInput(input)
                self.session.addOutput(self.movie)
                self.data.alwaysDiscardsLateVideoFrames = true
                self.data.setSampleBufferDelegate(self, queue: self.frameQueue)
                self.session.addOutput(self.data)
                for output in [self.data as AVCaptureOutput, self.movie as AVCaptureOutput] {
                    if let connection = output.connection(with: .video), connection.isVideoOrientationSupported {
                        connection.videoOrientation = .portrait
                    }
                }
                self.session.commitConfiguration()
                self.session.startRunning()
                let running = self.session.isRunning
                DispatchQueue.main.async { [weak self] in self?.listener?.onReady(ready: running) }
            }
        }
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized: begin(true)
        case .notDetermined: AVCaptureDevice.requestAccess(for: .video, completionHandler: begin)
        default: begin(false)
        }
    }
    func record(id: String) {
        guard let url = FormFiles.file(id, false) else {
            DispatchQueue.main.async { [weak self] in self?.listener?.onFinished(success: false) }
            return
        }
        sessionQueue.async { [weak self] in
            guard let self, !self.closed, self.session.isRunning, !self.movie.isRecording else {
                DispatchQueue.main.async { [weak self] in self?.listener?.onFinished(success: false) }
                return
            }
            self.destination = url
            self.segments = []
            self.stopping = false
            self.pausing = false
            self.startSegment()
        }
    }
    private func startSegment() {
        guard let destination else { return }
        let segment = destination.deletingLastPathComponent()
            .appendingPathComponent(UUID().uuidString + ".mov")
        recordingURL = segment
        movie.startRecording(to: segment, recordingDelegate: self)
    }
    func pause() {
        sessionQueue.async { [weak self] in
            guard let self, self.movie.isRecording else { return }
            self.pausing = true
            self.movie.stopRecording()
        }
    }
    func resume() {
        sessionQueue.async { [weak self] in
            guard let self, !self.closed, !self.movie.isRecording, !self.pausing else { return }
            self.startSegment()
        }
    }
    func finish() {
        sessionQueue.async { [weak self] in
            guard let self else { return }
            self.stopping = true
            if self.movie.isRecording { self.movie.stopRecording() }
            else { self.completeRecording() }
        }
    }
    func close() {
        sessionQueue.async { [self] in
            closed = true
            if movie.isRecording { movie.stopRecording() }
            for url in segments { try? FileManager.default.removeItem(at: url) }
            segments = []
            session.stopRunning()
            data.setSampleBufferDelegate(nil, queue: nil)
            DispatchQueue.main.async { [self] in listener = nil }
        }
    }
    func fileOutput(_ output: AVCaptureFileOutput, didFinishRecordingTo outputFileURL: URL,
                    from connections: [AVCaptureConnection], error: Error?) {
        sessionQueue.async { [weak self] in
            guard let self else { return }
            guard error == nil, !self.closed else {
                try? FileManager.default.removeItem(at: outputFileURL)
                for url in self.segments { try? FileManager.default.removeItem(at: url) }
                self.segments = []
                DispatchQueue.main.async { [weak self] in self?.listener?.onFinished(success: false) }
                return
            }
            self.segments.append(outputFileURL)
            self.recordingURL = nil
            if self.pausing {
                self.pausing = false
                DispatchQueue.main.async { [weak self] in self?.listener?.onPaused() }
            } else if self.stopping { self.completeRecording() }
            else {
                for url in self.segments { try? FileManager.default.removeItem(at: url) }
                self.segments = []
                DispatchQueue.main.async { [weak self] in self?.listener?.onFinished(success: false) }
            }
        }
    }
    private func completeRecording() {
        guard let destination, let first = segments.first else {
            DispatchQueue.main.async { [weak self] in self?.listener?.onFinished(success: false) }
            return
        }
        let parts = segments
        segments = []
        if parts.count == 1 {
            let success = (try? FileManager.default.moveItem(at: first, to: destination)) != nil
            if !success { try? FileManager.default.removeItem(at: first) }
            DispatchQueue.main.async { [weak self] in self?.listener?.onFinished(success: success) }
            return
        }
        let composition = AVMutableComposition()
        guard let track = composition.addMutableTrack(withMediaType: .video,
                    preferredTrackID: kCMPersistentTrackID_Invalid) else {
            for url in parts { try? FileManager.default.removeItem(at: url) }
            DispatchQueue.main.async { [weak self] in self?.listener?.onFinished(success: false) }
            return
        }
        do {
            var cursor = CMTime.zero
            for url in parts {
                let asset = AVURLAsset(url: url)
                guard let source = asset.tracks(withMediaType: .video).first else { throw CocoaError(.fileReadCorruptFile) }
                try track.insertTimeRange(CMTimeRange(start: .zero, duration: asset.duration), of: source, at: cursor)
                track.preferredTransform = source.preferredTransform
                cursor = CMTimeAdd(cursor, asset.duration)
            }
            guard let export = AVAssetExportSession(asset: composition, presetName: AVAssetExportPresetMediumQuality) else {
                throw CocoaError(.fileWriteUnknown)
            }
            export.outputURL = destination
            export.outputFileType = .mov
            export.exportAsynchronously { [weak self] in
                for url in parts { try? FileManager.default.removeItem(at: url) }
                let success = export.status == .completed
                if !success { try? FileManager.default.removeItem(at: destination) }
                guard let self else { try? FileManager.default.removeItem(at: destination); return }
                self.sessionQueue.async {
                    if self.closed { try? FileManager.default.removeItem(at: destination); return }
                    DispatchQueue.main.async { [weak self] in self?.listener?.onFinished(success: success) }
                }
            }
        } catch {
            for url in parts { try? FileManager.default.removeItem(at: url) }
            DispatchQueue.main.async { [weak self] in self?.listener?.onFinished(success: false) }
        }
    }
    func captureOutput(_ output: AVCaptureOutput, didOutput sampleBuffer: CMSampleBuffer,
                       from connection: AVCaptureConnection) {
        let now = ProcessInfo.processInfo.systemUptime
        guard now - lastFrame >= 0.1, let buffer = CMSampleBufferGetImageBuffer(sampleBuffer) else { return }
        lastFrame = now
        let request = VNDetectHumanBodyPoseRequest()
        let handler = VNImageRequestHandler(cvPixelBuffer: buffer, orientation: .up)
        let points: [VNHumanBodyPoseObservation.JointName: VNRecognizedPoint]
        if (try? handler.perform([request])) != nil, let observation = request.results?.first,
           let recognized = try? observation.recognizedPoints(.all) {
            points = recognized
        } else {
            points = [:]
        }
        let joints: [(String, VNHumanBodyPoseObservation.JointName)] = [
            ("Nose", .nose), ("LeftShoulder", .leftShoulder), ("RightShoulder", .rightShoulder),
            ("LeftElbow", .leftElbow), ("RightElbow", .rightElbow),
            ("LeftWrist", .leftWrist), ("RightWrist", .rightWrist),
            ("LeftHip", .leftHip), ("RightHip", .rightHip),
            ("LeftKnee", .leftKnee), ("RightKnee", .rightKnee),
            ("LeftAnkle", .leftAnkle), ("RightAnkle", .rightAnkle)
        ]
        let payload = joints.compactMap { name, key -> String? in
            guard let p = points[key] else { return nil }
            let width = CGFloat(CVPixelBufferGetWidth(buffer))
            let height = CGFloat(CVPixelBufferGetHeight(buffer))
            return "\(name),\(p.location.x * width),\((1 - p.location.y) * height),\(p.confidence)"
        }.joined(separator: ";")
        let time = Int64(now * 1000)
        DispatchQueue.main.async { [weak self] in self?.listener?.onFrame(timeMs: time, landmarks: payload) }
    }
}
