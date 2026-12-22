import SwiftUI
import UIKit
import IrideSharedUi

struct IrideHostView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}

@main
struct IrideApp: App {
    var body: some Scene {
        WindowGroup {
            IrideHostView()
                .ignoresSafeArea()
        }
    }
}
