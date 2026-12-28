import Photos
import PhotosUI
import Shared
import UIKit
import UniformTypeIdentifiers

final class NativeStudioHost: NSObject, IosStudioHost, PHPickerViewControllerDelegate,
    UIImagePickerControllerDelegate, UINavigationControllerDelegate, UIDocumentPickerDelegate {
    private var imageListener: IosStudioImageListener?
    private var routeListener: IosStudioRouteListener?

    func createCamera() -> IosStudioCameraSession { NativeStudioCamera() }

    private func presenter() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive }
        var controller = scene?.windows.first { $0.isKeyWindow }?.rootViewController
        while let presented = controller?.presentedViewController { controller = presented }
        return controller
    }

    func choosePhoto(listener: IosStudioImageListener) {
        guard imageListener == nil, let controller = presenter() else { listener.onImage(image: nil); return }
        imageListener = listener
        var configuration = PHPickerConfiguration(photoLibrary: .shared())
        configuration.filter = .images
        configuration.selectionLimit = 1
        let picker = PHPickerViewController(configuration: configuration)
        picker.delegate = self
        controller.present(picker, animated: true)
    }

    func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
        let listener = imageListener
        imageListener = nil
        picker.dismiss(animated: true)
        guard let provider = results.first?.itemProvider, provider.canLoadObject(ofClass: UIImage.self) else {
            listener?.onImage(image: nil)
            return
        }
        provider.loadObject(ofClass: UIImage.self) { object, _ in
            let image = (object as? UIImage).map(Self.uprightPhoto)
            DispatchQueue.main.async { listener?.onImage(image: image) }
        }
    }

    private static func uprightPhoto(_ image: UIImage) -> UIImage {
        let size = image.size
        guard size.width > 0, size.height > 0 else { return image }
        let scale = min(1, 3000 / max(size.width, size.height))
        let target = CGSize(width: size.width * scale, height: size.height * scale)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        return UIGraphicsImageRenderer(size: target, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: target))
        }
    }

    func takePhoto(listener: IosStudioImageListener) {
        guard imageListener == nil, UIImagePickerController.isSourceTypeAvailable(.camera),
              let controller = presenter() else { listener.onImage(image: nil); return }
        imageListener = listener
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        picker.mediaTypes = [UTType.image.identifier]
        picker.delegate = self
        controller.present(picker, animated: true)
    }

    func imagePickerController(_ picker: UIImagePickerController,
                               didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
        let listener = imageListener
        imageListener = nil
        picker.dismiss(animated: true)
        listener?.onImage(image: (info[.originalImage] as? UIImage).map(Self.uprightPhoto))
    }

    func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
        let listener = imageListener
        imageListener = nil
        picker.dismiss(animated: true)
        listener?.onImage(image: nil)
    }

    func chooseRoute(listener: IosStudioRouteListener) {
        guard routeListener == nil, let controller = presenter() else {
            listener.onRoute(text: nil, error: "File picker is unavailable."); return
        }
        routeListener = listener
        let picker = UIDocumentPickerViewController(forOpeningContentTypes: [.xml, .data], asCopy: true)
        picker.delegate = self
        controller.present(picker, animated: true)
    }

    func documentPickerWasCancelled(_ controller: UIDocumentPickerViewController) {
        let listener = routeListener
        routeListener = nil
        listener?.onRoute(text: nil, error: nil)
    }

    func documentPicker(_ controller: UIDocumentPickerViewController, didPickDocumentsAt urls: [URL]) {
        let listener = routeListener
        routeListener = nil
        guard let url = urls.first else { listener?.onRoute(text: nil, error: nil); return }
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }
        do {
            let size = try url.resourceValues(forKeys: [.fileSizeKey]).fileSize ?? 0
            guard size <= 5_000_000 else { throw CocoaError(.fileReadTooLarge) }
            let data = try Data(contentsOf: url)
            guard data.count <= 5_000_000, let text = String(data: data, encoding: .utf8) else {
                listener?.onRoute(text: nil, error: "Choose a UTF-8 GPX file under 5 MB."); return
            }
            listener?.onRoute(text: text, error: nil)
        } catch { listener?.onRoute(text: nil, error: "Could not open the route file.") }
    }

    func exportImage(image: UIImage, width: Int32, height: Int32, share: Bool, listener: IosStudioExportListener) {
        guard width > 0, height > 0 else { listener.onExport(message: "Invalid image size."); return }
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let size = CGSize(width: Int(width), height: Int(height))
        let output = UIGraphicsImageRenderer(size: size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: size))
        }
        if share {
            guard let controller = presenter() else { listener.onExport(message: "Share sheet unavailable."); return }
            let sheet = UIActivityViewController(activityItems: [output], applicationActivities: nil)
            if let popover = sheet.popoverPresentationController {
                popover.sourceView = controller.view
                popover.sourceRect = CGRect(x: controller.view.bounds.midX, y: controller.view.bounds.midY, width: 1, height: 1)
            }
            controller.present(sheet, animated: true) { listener.onExport(message: "Share sheet opened.") }
        } else {
            PHPhotoLibrary.requestAuthorization(for: .addOnly) { status in
                guard status == .authorized || status == .limited else {
                    DispatchQueue.main.async { listener.onExport(message: "Allow photo saving in Settings.") }; return
                }
                PHPhotoLibrary.shared().performChanges({ PHAssetChangeRequest.creationRequestForAsset(from: output) }) { ok, _ in
                    DispatchQueue.main.async { listener.onExport(message: ok ? "Saved to Photos." : "Could not save the image.") }
                }
            }
        }
    }
}
