import SwiftUI
import UIKit

struct AppRootView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var dashboard = DashboardViewModel()

    @State private var launchPhase: LaunchPhase = .loading
    @State private var launchError: String?
    @State private var launchAttempt = 0

    private enum LaunchPhase: Equatable {
        case loading
        case ready
        case failed
    }

    var body: some View {
        ZStack {
            if launchPhase == .loading {
                LaunchLoadingView()
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
            } else if launchPhase == .failed {
                LaunchErrorView(
                    message: launchError ?? String(localized: "launch.errorFallback")
                ) {
                    launchAttempt += 1
                }
                .moteTransition(.opacity, reduceMotion: reduceMotion)
            } else {
                rootContent
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
            }
        }
        .moteAnimation(MoteMotion.standard, value: launchPhase, reduceMotion: reduceMotion)
        .background(KeyboardDismissOnTapInstaller())
        .overlay {
            // Keep the app switcher/launch snapshot on the same warm canvas as
            // the loading screen, so a cold launch never flashes stale content.
            if scenePhase != .active {
                LaunchPalette.background
                    .ignoresSafeArea()
            }
        }
        .task(id: launchAttempt) {
            await prepareLaunch()
        }
        .onChange(of: session.phase) { oldPhase, newPhase in
            // Pairing completes inside BindView. Keep the dashboard hidden
            // until its first snapshot is fully loaded.
            if oldPhase == .unbound, newPhase == .bound, launchPhase == .ready {
                beginDashboardLoad()
            }
        }
        .onChange(of: session.site?.baseURL) { oldURL, newURL in
            // Re-pairing can keep the same session phase while switching sites.
            if oldURL != nil, newURL != nil, oldURL != newURL, launchPhase == .ready {
                beginDashboardLoad()
            }
        }
    }

    @ViewBuilder
    private var rootContent: some View {
        switch session.phase {
        case .unbound:
            BindView()
        case .bound:
            // Never mount the tab shell before its first complete snapshot.
            // This also closes the one-frame gap between BindView setting
            // `.bound` and the onChange handler starting the dashboard load.
            if dashboard.hasLoaded || session.isOffline {
                MainTabView(dashboard: dashboard)
            } else {
                LaunchLoadingView()
            }
        case .failed(let message):
            LaunchErrorView(message: message) {
                launchAttempt += 1
            }
        case .loading:
            LaunchLoadingView()
        }
    }

    private func beginDashboardLoad() {
        moteAnimate(MoteMotion.quick, reduceMotion: reduceMotion) {
            launchPhase = .loading
        }
        launchAttempt += 1
    }

    @MainActor
    private func prepareLaunch() async {
        let attempt = launchAttempt
        launchError = nil
        moteAnimate(MoteMotion.quick, reduceMotion: reduceMotion) {
            launchPhase = .loading
        }

        // The timeout runs alongside the requests so a dead connection cannot
        // leave the loading screen up forever. Work that finishes after the
        // deadline is ignored because the attempt/gate no longer matches.
        let timeoutTask = Task { @MainActor in
            try? await Task.sleep(for: .seconds(20))
            guard !Task.isCancelled,
                  attempt == launchAttempt,
                  launchPhase == .loading else {
                return
            }

            // A stored binding is enough to enter the shell. The banner and
            // each screen own their retry affordances, so a dead connection
            // never traps the app on the launch screen.
            session.enterOffline(message: String(localized: "offline.timeout"))
            if session.site != nil || session.phase == .unbound {
                launchError = nil
                moteAnimate(MoteMotion.standard, reduceMotion: reduceMotion) {
                    launchPhase = .ready
                }
            } else {
                launchError = String(localized: "launch.timeout")
                moteAnimate(MoteMotion.standard, reduceMotion: reduceMotion) {
                    launchPhase = .failed
                }
            }
        }
        defer { timeoutTask.cancel() }

        dashboard.reset()
        if session.phase != .bound {
            await session.bootstrap(force: attempt > 0)
        }
        guard attempt == launchAttempt, launchPhase == .loading else { return }

        switch session.phase {
        case .unbound:
            moteAnimate(MoteMotion.standard, reduceMotion: reduceMotion) {
                launchPhase = .ready
            }
        case .failed(let message):
            launchError = message
            if session.site != nil {
                // Keep the launch screen until the 20s deadline, then enter
                // the shell with the offline banner instead of a dead end.
                await timeoutTask.value
            } else {
                moteAnimate(MoteMotion.standard, reduceMotion: reduceMotion) {
                    launchPhase = .failed
                }
            }
        case .bound:
            guard let client = session.apiClient else {
                launchError = String(localized: "error.noSite")
                moteAnimate(MoteMotion.standard, reduceMotion: reduceMotion) {
                    launchPhase = .failed
                }
                return
            }

            await dashboard.loadIfNeeded(using: client)
            guard attempt == launchAttempt, launchPhase == .loading else { return }

            if dashboard.hasLoaded {
                timeoutTask.cancel()
                moteAnimate(MoteMotion.standard, reduceMotion: reduceMotion) {
                    launchPhase = .ready
                }
            } else {
                launchError = dashboard.errorMessage ?? String(localized: "launch.errorFallback")
                session.enterOffline(message: launchError ?? "")
                // The timeout task is already handling the shell handoff.
                await timeoutTask.value
            }
        case .loading:
            break
        }
    }
}

// MARK: - Launch UI

private struct LaunchLoadingView: View {
    var body: some View {
        ZStack {
            LaunchPalette.background
                .ignoresSafeArea()

            VStack(spacing: 22) {
                LogoMark(size: 88)

                LaunchSpinner()

                VStack(spacing: 7) {
                    Text("launch.loading")
                        .font(.system(.headline, weight: .semibold))
                        .foregroundStyle(LaunchPalette.primary)
                    Text("launch.loadingHint")
                        .font(.footnote)
                        .foregroundStyle(LaunchPalette.secondary)
                        .multilineTextAlignment(.center)
                }
                .padding(.horizontal, 36)
            }
            .accessibilityElement(children: .combine)
            .accessibilityLabel(Text("launch.loading"))
        }
    }
}

private struct LaunchErrorView: View {
    let message: String
    let retry: () -> Void

    var body: some View {
        ZStack {
            LaunchPalette.background
                .ignoresSafeArea()

            VStack(spacing: 18) {
                LogoMark(size: 68)

                Image(systemName: "exclamationmark.triangle")
                    .font(.system(size: 21, weight: .semibold))
                    .foregroundStyle(LaunchPalette.accent)
                    .frame(width: 46, height: 46)
                    .background(LaunchPalette.accent.opacity(0.1), in: Circle())

                VStack(spacing: 7) {
                    Text("launch.errorTitle")
                        .font(.system(.title3, weight: .bold))
                        .foregroundStyle(LaunchPalette.primary)
                    Text(message)
                        .font(.footnote)
                        .foregroundStyle(LaunchPalette.secondary)
                        .multilineTextAlignment(.center)
                        .fixedSize(horizontal: false, vertical: true)
                    Text("launch.errorHint")
                        .font(.caption)
                        .foregroundStyle(LaunchPalette.secondary.opacity(0.82))
                        .multilineTextAlignment(.center)
                }
                .padding(.horizontal, 34)

                Button(action: retry) {
                    Label("common.retry", systemImage: "arrow.clockwise")
                }
                .buttonStyle(MotePrimaryButtonStyle())
                .accessibilityIdentifier("launch.retry")
            }
            .frame(maxWidth: 360)
        }
    }
}

private struct LaunchSpinner: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        Group {
            if reduceMotion {
                ring
            } else {
                TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { context in
                    let cycle = context.date.timeIntervalSinceReferenceDate
                        .truncatingRemainder(dividingBy: 1.05) / 1.05
                    ring
                        .rotationEffect(.degrees(cycle * 360))
                }
            }
        }
        .frame(width: 26, height: 26)
        .accessibilityHidden(true)
    }

    private var ring: some View {
        Circle()
            .trim(from: 0.08, to: 0.34)
            .stroke(
                LaunchPalette.accent,
                style: StrokeStyle(lineWidth: 2.4, lineCap: .round)
            )
            .frame(width: 26, height: 26)
    }
}

private enum LaunchPalette {
    static var background: Color { AppTheme.background }
    static var primary: Color { AppTheme.textPrimary }
    static var secondary: Color { AppTheme.textSecondary }
    static var accent: Color { AppTheme.accent }
}

// MARK: - Keyboard dismissal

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
