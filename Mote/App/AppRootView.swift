import SwiftUI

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
