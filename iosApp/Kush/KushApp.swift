import SwiftUI
import UniformTypeIdentifiers
import KushKit

@main
struct KushApp: App {
    var body: some Scene {
        WindowGroup { KushView().ignoresSafeArea(.keyboard) }
    }
}

private struct KushView: UIViewControllerRepresentable {
    func makeCoordinator() -> BackupDocumentCoordinator { BackupDocumentCoordinator() }

    func makeUIViewController(context: Context) -> UIViewController {
        let controller = MainViewControllerKt.MainViewController(documents: context.coordinator)
        context.coordinator.presenter = controller
        return controller
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}

private final class BackupDocumentCoordinator: NSObject, IosBackupDocuments, UIDocumentPickerDelegate,
    UIAdaptivePresentationControllerDelegate {
    private static let maxBackupBytes = 16 * 1024 * 1024
    private typealias Completion = (String?, String?) -> KotlinUnit

    weak var presenter: UIViewController?
    private var completion: Completion?
    private var temporaryDirectory: URL?

    func open(completion: @escaping (String?, String?) -> KotlinUnit) {
        let picker = UIDocumentPickerViewController(forOpeningContentTypes: [.data], asCopy: true)
        present(picker, completion: completion)
    }

    func save(filename: String, contents: String, completion: @escaping (String?, String?) -> KotlinUnit) {
        let directory = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString, isDirectory: true)
        let document = directory.appendingPathComponent(filename)
        do {
            try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
            try contents.write(to: document, atomically: true, encoding: .utf8)
        } catch {
            try? FileManager.default.removeItem(at: directory)
            _ = completion(nil, "write")
            return
        }
        present(UIDocumentPickerViewController(forExporting: [document], asCopy: true),
            directory: directory, completion: completion)
    }

    private func present(_ picker: UIDocumentPickerViewController, directory: URL? = nil,
                         completion: @escaping Completion) {
        var visible = presenter
        while let next = visible?.presentedViewController { visible = next }
        guard self.completion == nil, let visible, visible.viewIfLoaded?.window != nil else {
            if let directory { try? FileManager.default.removeItem(at: directory) }
            _ = completion(nil, "presentation")
            return
        }
        self.completion = completion
        temporaryDirectory = directory
        picker.directoryURL = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first
        picker.delegate = self
        picker.presentationController?.delegate = self
        visible.present(picker, animated: true)
    }

    func documentPicker(_ controller: UIDocumentPickerViewController, didPickDocumentsAt urls: [URL]) {
        if temporaryDirectory != nil {
            resolve("", nil)
            return
        }
        guard let url = urls.first else { resolve(nil, nil); return }
        // Import mode supplies a local copy. Its resource size is inspected before reading it.
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            let text: String?
            if let size = try? url.resourceValues(forKeys: [.fileSizeKey]).fileSize,
               size <= Self.maxBackupBytes,
               let data = try? Data(contentsOf: url), data.count <= Self.maxBackupBytes {
                text = String(data: data, encoding: .utf8)
            } else {
                text = nil
            }
            DispatchQueue.main.async { self?.resolve(text, text == nil ? "read" : nil) }
        }
    }

    func documentPickerWasCancelled(_ controller: UIDocumentPickerViewController) { resolve(nil, nil) }
    func presentationControllerDidDismiss(_ presentationController: UIPresentationController) { resolve(nil, nil) }

    private func resolve(_ value: String?, _ error: String?) {
        let completed = completion
        completion = nil
        if let directory = temporaryDirectory {
            try? FileManager.default.removeItem(at: directory)
            temporaryDirectory = nil
        }
        _ = completed?(value, error)
    }
}
