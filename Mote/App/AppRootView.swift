import SwiftUI
import UIKit

struct AppRootView: View {
    @EnvironmentObject private var session: SiteSessionStore

    var body: some View {
        ZStack {
            Theme.groupedBackground
                .ignoresSafeArea()

            switch session.phase {
            case .loading:
                loadingView
            case .unbound:
                BindView()
                    .transition(.opacity)
            case .bound:
                MainTabView()
                    .transition(.opacity)
            }
        }
        .animation(.easeInOut(duration: 0.25), value: session.phase)
        .background(KeyboardDismissOnTapInstaller())
    }

    private var loadingView: some View {
        VStack(spacing: 16) {
            LogoMark(size: 58)
            ProgressView()
                .tint(Theme.accent)
            Text("app.loading")
                .font(.footnote)
                .foregroundStyle(AppTheme.textSecondary)
        }
    }
}

/// Installs a window-wide tap recognizer so tapping anywhere outside a text
/// input dismisses the keyboard, while taps that move focus between text
/// inputs keep it open.
private struct KeyboardDismissOnTapInstaller: UIViewRepresentable {
    func makeUIView(context: Context) -> UIView {
        KeyboardDismissInstallerView()
    }

    func updateUIView(_ uiView: UIView, context: Context) {}

    final class KeyboardDismissInstallerView: UIView, UIGestureRecognizerDelegate {
        private weak var installedRecognizer: UITapGestureRecognizer?

        override func didMoveToWindow() {
            super.didMoveToWindow()

            if let installedRecognizer {
                installedRecognizer.view?.removeGestureRecognizer(installedRecognizer)
                self.installedRecognizer = nil
            }

            guard let window else { return }

            let recognizer = UITapGestureRecognizer(target: self, action: #selector(dismissKeyboard))
            recognizer.cancelsTouchesInView = false
            recognizer.delegate = self
            window.addGestureRecognizer(recognizer)
            installedRecognizer = recognizer
        }

        @objc private func dismissKeyboard() {
            UIApplication.shared.sendAction(
                #selector(UIResponder.resignFirstResponder),
                to: nil,
                from: nil,
                for: nil
            )
        }

        func gestureRecognizer(
            _ gestureRecognizer: UIGestureRecognizer,
            shouldReceive touch: UITouch
        ) -> Bool {
            // The floating markdown toolbar is not a text input. Let its
            // buttons act without resigning the editor's first responder.
            if let window = touch.window ?? gestureRecognizer.view?.window {
                let location = touch.location(in: window)
                if KeyboardToolbarHitArea.frame.contains(location) ||
                    KeyboardToolbarHitArea.menuFrame.contains(location) {
                    return false
                }
            }

            var current = touch.view
            while let view = current {
                if view is UITextField || view is UITextView {
                    return false
                }
                current = view.superview
            }
            return true
        }
    }
}
