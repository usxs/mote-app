import SwiftUI

@main
struct MoteApp: App {
    @StateObject private var session = SiteSessionStore()

    init() {
        AppTheme.applyGlobalAppearance()
    }

    var body: some Scene {
        WindowGroup {
            AppRootView()
                .environmentObject(session)
                .tint(AppTheme.accent)
                .foregroundStyle(AppTheme.textPrimary)
                .task {
                    await session.bootstrap()
                }
        }
    }
}

