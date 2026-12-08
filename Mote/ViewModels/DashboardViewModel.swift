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

    var pendingCommentCount: Int {
        Int(stats?.commentsPending ?? 0)
    }

    func loadIfNeeded(using client: APIClient?) async {
        guard !hasLoaded, !isLoading else { return }
        await reload(using: client)
    }

    func reload(using client: APIClient?) async {
        guard let client, !isLoading else { return }

        isLoading = true
        errorMessage = nil
        defer { isLoading = false }

        async let statsRequest = client.stats()
        async let insightsRequest = Self.fetchInsights(client)
        async let recentRequest = Self.fetchRecent(client)

        do {
            let payload = try await statsRequest
            stats = payload.stats
            version = payload.version
            system = payload.system
            hasLoaded = true
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }

        insights = await insightsRequest
        let recent = await recentRequest
        recentPosts = recent.posts
        recentMoments = recent.moments
        pendingComments = recent.comments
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
