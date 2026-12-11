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
    @ObservedObject var dashboard: DashboardViewModel

    var body: some View {
        VStack(spacing: 0) {
            if session.isOffline {
                OfflineBanner(
                    message: session.offlineMessage ?? String(localized: "offline.message"),
                    isRetrying: session.isRefreshing
                ) {
                    Task {
                        await session.reconnect()
                        if !session.isOffline {
                            await dashboard.reload(using: session.apiClient)
                        }
                    }
                }
                .transition(.move(edge: .top).combined(with: .opacity))
            }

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
        }
        .background(AppTheme.background)
        .animation(.easeInOut(duration: 0.2), value: session.isOffline)
        .task {
            await dashboard.loadIfNeeded(using: session.apiClient)
        }
        .onReceive(NotificationCenter.default.publisher(for: .moteAdminDataChanged)) { _ in
            Task { await dashboard.reload(using: session.apiClient) }
        }
    }
}

private struct OfflineBanner: View {
    let message: String
    let isRetrying: Bool
    let retry: () -> Void

    var body: some View {
        HStack(spacing: 10) {
            Image(systemName: "wifi.exclamationmark")
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(AppTheme.accent)

            VStack(alignment: .leading, spacing: 1) {
                Text("offline.title")
                    .font(.system(size: 12, weight: .semibold, design: .rounded))
                    .foregroundStyle(AppTheme.textPrimary)
                Text(message)
                    .font(.system(size: 11))
                    .foregroundStyle(AppTheme.textSecondary)
                    .lineLimit(1)
            }

            Spacer(minLength: 8)

            Button(action: retry) {
                if isRetrying {
                    ProgressView()
                        .controlSize(.mini)
                } else {
                    Text("offline.retry")
                        .font(.system(size: 12, weight: .semibold, design: .rounded))
                }
            }
            .buttonStyle(.plain)
            .foregroundStyle(AppTheme.accent)
            .disabled(isRetrying)
            .accessibilityIdentifier("offline.retry")
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 8)
        .background(AppTheme.raisedFill)
        .overlay(alignment: .bottom) {
            Rectangle()
                .fill(AppTheme.divider)
                .frame(height: 1)
        }
        .accessibilityElement(children: .combine)
    }
}
