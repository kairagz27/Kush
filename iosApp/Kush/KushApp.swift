import SwiftUI
import KushKit

@main
struct KushApp: App {
    var body: some Scene {
        WindowGroup { KushView().ignoresSafeArea(.keyboard) }
    }
}

private struct KushView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
