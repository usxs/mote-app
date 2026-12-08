import SwiftUI

enum AppTab: Hashable {
    case dashboard
    case content
    case moments
    case comments
    case more
}

struct MainTabView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @State private var selectedTab: AppTab = .dashboard
    @StateObject private var dashboard = DashboardViewModel()

    var body: some View {
        TabView(selection: $selectedTab) {
            DashboardView(model: dashboard, selectedTab: $selectedTab)
                .tabItem {
                    Label("tab.dashboard", systemImage: "square.grid.2x2")
                }
                .tag(AppTab.dashboard)

            ContentView()
                .tabItem {
                    Label("tab.content", systemImage: "doc.text")
                }
                .tag(AppTab.content)

            MomentsView()
                .tabItem {
                    Label("tab.moments", systemImage: "bolt.horizontal")
                }
                .tag(AppTab.moments)

            CommentsView()
                .tabItem {
                    Label("tab.comments", systemImage: "text.bubble")
                }
                .tag(AppTab.comments)
                .badge(dashboard.pendingCommentCount > 0 ? dashboard.pendingCommentCount : 0)

            MoreView()
                .tabItem {
                    Label("tab.more", systemImage: "ellipsis.circle")
                }
                .tag(AppTab.more)
        }
        .tint(AppTheme.accent)
        .toolbarBackground(AppTheme.background, for: .tabBar)
        .toolbarBackground(.visible, for: .tabBar)
        .task {
            await dashboard.loadIfNeeded(using: session.apiClient)
        }
        .onChange(of: session.site?.baseURL) { _, _ in
            Task { await dashboard.reload(using: session.apiClient) }
        }
        .onReceive(NotificationCenter.default.publisher(for: .moteAdminDataChanged)) { _ in
            Task { await dashboard.reload(using: session.apiClient) }
        }    }
}
