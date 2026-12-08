import Foundation

@MainActor
final class MediaLibraryViewModel: ObservableObject {
    @Published var query = ""
    @Published private(set) var items: [MediaItem] = []
    @Published private(set) var isLoading = false
    @Published private(set) var isLoadingMore = false
    @Published private(set) var isUploading = false
    @Published private(set) var deletingID: Int64?
    @Published private(set) var hasLoaded = false
    @Published var errorMessage: String?

    private var page = 1
    private var totalPages = 1

    var canLoadMore: Bool { page < totalPages }

    func loadIfNeeded(using client: APIClient?) async {
        guard !hasLoaded, !isLoading else { return }
        await load(using: client, reset: true)
    }

    func load(using client: APIClient?, reset: Bool = false) async {
        guard let client, !isLoading else { return }

        if reset {
            page = 1
            totalPages = 1
        }
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }

        do {
            let result = try await client.media(page: page, query: query)
            items = reset ? result.items : items + result.items
            if let pagination = result.pagination {
                totalPages = pagination.totalPages
                page = pagination.page + 1
            } else {
                totalPages = page
                page += 1
            }
            hasLoaded = true
        } catch is CancellationError {
            return
        } catch let error as APIError {
            errorMessage = error.userMessage
            hasLoaded = true
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
            hasLoaded = true
        }
    }

    func loadMore(using client: APIClient?) async {
        guard let client, canLoadMore, !isLoading, !isLoadingMore else { return }

        let nextPage = page
        isLoadingMore = true
        defer { isLoadingMore = false }

        do {
            let result = try await client.media(page: nextPage, query: query)
            items.append(contentsOf: result.items)
            if let pagination = result.pagination {
                totalPages = pagination.totalPages
                page = pagination.page + 1
            } else {
                totalPages = nextPage
                page = nextPage + 1
            }
        } catch is CancellationError {
            return
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
    }

    @discardableResult
    func upload(_ image: PreparedImage, using client: APIClient?) async -> Bool {
        guard let client, !isUploading else { return false }
        isUploading = true
        errorMessage = nil
        defer { isUploading = false }

        do {
            let item = try await client.uploadMedia(data: image.data, filename: image.filename)
            items.insert(item, at: 0)
            if items.count > 30 {
                items = Array(items.prefix(30))
            }
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
            return true
        } catch is CancellationError {
            return false
        } catch let error as APIError {
            errorMessage = error.userMessage
            return false
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
            return false
        }
    }

    @discardableResult
    func delete(_ item: MediaItem, using client: APIClient?) async -> Bool {
        guard let client, deletingID == nil else { return false }
        deletingID = item.id
        errorMessage = nil
        defer { deletingID = nil }

        do {
            try await client.deleteMedia(id: item.id)
            items.removeAll { $0.id == item.id }
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
            return true
        } catch is CancellationError {
            return false
        } catch let error as APIError {
            errorMessage = error.userMessage
            return false
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
            return false
        }
    }
}
