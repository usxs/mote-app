import Foundation
import SwiftUI

enum PostStatusFilter: String, CaseIterable, Identifiable {
    case all
    case published
    case draft

    var id: String { rawValue }

    var title: LocalizedStringKey {
        switch self {
        case .all:
            return "common.all"
        case .published:
            return "common.published"
        case .draft:
            return "common.draft"
        }
    }

    var apiValue: String? {
        self == .all ? nil : rawValue
    }
}

@MainActor
final class ContentViewModel: ObservableObject {
    @Published var query = ""
    @Published var statusFilter: PostStatusFilter = .all
    @Published var categorySlug: String?
    @Published var tagSlug: String?

    @Published private(set) var posts: [PostSummary] = []
    @Published private(set) var categories: [Category] = []
    @Published private(set) var tags: [Tag] = []
    @Published private(set) var pagination: Pagination?
    @Published private(set) var isLoading = false
    @Published private(set) var isLoadingMore = false
    @Published private(set) var hasLoaded = false
    @Published private(set) var errorMessage: String?

    private var page = 1
    private var referenceDataLoaded = false

    var canLoadMore: Bool {
        guard let pagination else { return false }
        return page < pagination.totalPages
    }

    var hasActiveFilters: Bool {
        statusFilter != .all || categorySlug != nil || tagSlug != nil
            || !query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    var selectedCategoryName: String? {
        categories.first(where: { $0.slug == categorySlug })?.name
    }

    var selectedTagName: String? {
        tags.first(where: { $0.slug == tagSlug })?.name
    }

    func loadIfNeeded(using client: APIClient?) async {
        guard !hasLoaded, !isLoading else { return }
        await loadReferenceData(using: client)
        await reload(using: client)
    }

    func reload(using client: APIClient?) async {
        guard let client, !isLoading else { return }

        isLoading = true
        isLoadingMore = false
        errorMessage = nil
        defer { isLoading = false }

        do {
            let result = try await fetchPage(client: client, page: 1)
            posts = result.items
            pagination = result.pagination
            page = 1
            hasLoaded = true
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
            hasLoaded = true
        }
    }

    func loadMore(using client: APIClient?) async {
        guard let client, !isLoading, !isLoadingMore, canLoadMore else { return }

        let nextPage = page + 1
        isLoadingMore = true
        defer { isLoadingMore = false }

        do {
            let result = try await fetchPage(client: client, page: nextPage)
            posts.append(contentsOf: result.items)
            pagination = result.pagination
            page = nextPage
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    func resetFilters(using client: APIClient?) async {
        query = ""
        statusFilter = .all
        categorySlug = nil
        tagSlug = nil
        await reload(using: client)
    }

    private func fetchPage(client: APIClient, page: Int) async throws -> Page<PostSummary> {
        try await client.posts(
            page: page,
            limit: 20,
            query: query.trimmingCharacters(in: .whitespacesAndNewlines),
            status: statusFilter.apiValue,
            category: categorySlug,
            tag: tagSlug
        )
    }

    private func loadReferenceData(using client: APIClient?) async {
        guard let client, !referenceDataLoaded else { return }
        referenceDataLoaded = true

        async let categoryRequest = client.categories()
        async let tagRequest = client.tags()
        categories = (try? await categoryRequest) ?? []
        tags = (try? await tagRequest) ?? []
    }
}
