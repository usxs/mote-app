import Foundation

@MainActor
final class DashboardViewModel: ObservableObject {
    @Published private(set) var stats: SiteStats?
    @Published private(set) var version: VersionPayload?
    @Published private(set) var system: SystemPayload?
    @Published private(set) var insights: Insights?
    @Published private(set) var recentPosts: [PostSummary] = []
    @Published private(set) var recentMoments: [Moment] = []
    @Published private(set) var pendingComments: [Comment] = []
    @Published private(set) var isLoading = false
    @Published private(set) var hasLoaded = false
    @Published private(set) var errorMessage: String?

    private var loadGeneration = 0

    var pendingCommentCount: Int {
        Int(stats?.commentsPending ?? 0)
    }

    func loadIfNeeded(using client: APIClient?) async {
        guard !hasLoaded, !isLoading else { return }
        await reload(using: client)
    }

    /// Invalidates any in-flight snapshot and clears the surface. The root view
    /// calls this before gating a launch or a site switch, so stale values from
    /// the previous site can never be rendered during the transition.
    func reset() {
        loadGeneration += 1
        stats = nil
        version = nil
        system = nil
        insights = nil
        recentPosts = []
        recentMoments = []
        pendingComments = []
        isLoading = false
        hasLoaded = false
        errorMessage = nil
    }

    func reload(using client: APIClient?) async {
        guard let client else { return }

        loadGeneration += 1
        let generation = loadGeneration
        isLoading = true
        errorMessage = nil

        async let statsRequest = client.stats()
        async let insightsRequest = Self.fetchInsights(client)
        async let recentRequest = Self.fetchRecent(client)

        defer {
            if generation == loadGeneration {
                isLoading = false
            }
        }

        do {
            let payload = try await statsRequest
            guard generation == loadGeneration else { return }
            stats = payload.stats
            version = payload.version
            system = payload.system
        } catch is CancellationError {
            return
        } catch {
            guard generation == loadGeneration else { return }
            errorMessage = error.localizedDescription
            return
        }

        // Optional panels are part of the first complete snapshot too. Mark
        // the dashboard ready only after they settle, otherwise the shell can
        // appear and then visibly pop in insights and recent activity.
        let insightsValue = await insightsRequest
        let recent = await recentRequest
        guard generation == loadGeneration else { return }
        insights = insightsValue
        recentPosts = recent.posts
        recentMoments = recent.moments
        pendingComments = recent.comments
        hasLoaded = true
    }

    private nonisolated static func fetchInsights(_ client: APIClient) async -> Insights? {
        do {
            return try await client.insights().insights
        } catch {
            // Insights are optional. A disabled stats module returns a plain-text
            // 404, so the dashboard just hides the whole section.
            return nil
        }
    }

    private nonisolated static func fetchRecent(
        _ client: APIClient
    ) async -> (posts: [PostSummary], moments: [Moment], comments: [Comment]) {
        async let posts = optionalPosts(client)
        async let moments = optionalMoments(client)
        async let comments = optionalComments(client)
        return await (posts, moments, comments)
    }

    private nonisolated static func optionalPosts(_ client: APIClient) async -> [PostSummary] {
        (try? await client.posts(page: 1, limit: 2))?.items ?? []
    }

    private nonisolated static func optionalMoments(_ client: APIClient) async -> [Moment] {
        Array((try? await client.moments())?.prefix(2) ?? [])
    }

    private nonisolated static func optionalComments(_ client: APIClient) async -> [Comment] {
        (try? await client.comments(page: 1, limit: 2, status: "pending"))?.items ?? []
    }
}
