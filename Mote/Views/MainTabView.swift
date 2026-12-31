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
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var selectedTab: AppTab
    @State private var pendingLinkCount = 0
    @ObservedObject var dashboard: DashboardViewModel

    init(dashboard: DashboardViewModel) {
        self.dashboard = dashboard
        var initialTab: AppTab = .dashboard
        #if DEBUG
        switch ProcessInfo.processInfo.environment["MOTE_DEBUG_TAB"] {
        case "content": initialTab = .content
        case "moments": initialTab = .moments
        case "review", "comments": initialTab = .comments
        case "more", "media": initialTab = .more
        default: break
        }
        #endif
        _selectedTab = State(initialValue: initialTab)
    }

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
                .moteTransition(.move(edge: .top).combined(with: .opacity), reduceMotion: reduceMotion)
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

                ReviewView()
                    .tabItem {
                        Label("tab.review", systemImage: "checkmark.shield")
                    }
                    .tag(AppTab.comments)
                    .badge(reviewBadgeCount > 0 ? reviewBadgeCount : 0)

                MoreView()
                    .tabItem {
                        Label("tab.more", systemImage: "ellipsis.circle")
                    }
                    .tag(AppTab.more)
            }
            .tint(AppTheme.accent)
            .toolbarBackground(AppTheme.background, for: .tabBar)
            .toolbarBackground(.visible, for: .tabBar)
            .sensoryFeedback(.selection, trigger: selectedTab)
        }
        .background(AppTheme.background)
        .moteAnimation(MoteMotion.standard, value: session.isOffline, reduceMotion: reduceMotion)
        .task {
            await dashboard.loadIfNeeded(using: session.apiClient)
            await refreshPendingLinks()
        }
        .onReceive(NotificationCenter.default.publisher(for: .moteAdminDataChanged)) { _ in
            Task {
                await dashboard.reload(using: session.apiClient)
                await refreshPendingLinks()
            }
        }
    }

    private var reviewBadgeCount: Int {
        dashboard.pendingCommentCount + pendingLinkCount
    }

    private func refreshPendingLinks() async {
        guard let client = session.apiClient else {
            pendingLinkCount = 0
            return
        }
        do {
            let payload = try await client.links(status: "pending")
            pendingLinkCount = payload.counts?["pending"] ?? payload.links.count
        } catch {
            pendingLinkCount = 0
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
                    .font(.system(size: 12, weight: .semibold))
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
                        .font(.system(size: 12, weight: .semibold))
                }
            }
            .buttonStyle(MotePressableButtonStyle(pressedScale: 0.94, pressedOpacity: 0.64))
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
