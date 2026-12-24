import Foundation

@MainActor
final class MediaLibraryViewModel: ObservableObject {
    @Published var query = ""
    @Published var selectedGroupID: Int64?
    @Published private(set) var groups: [MediaGroup] = []
    @Published private(set) var items: [MediaItem] = []
    @Published private(set) var isLoading = false
    @Published private(set) var isLoadingMore = false
    @Published private(set) var isUploading = false
    @Published private(set) var isWorking = false
    @Published private(set) var deletingID: Int64?
    @Published private(set) var hasLoaded = false
    @Published var errorMessage: String?
    @Published var selectionMode = false
    @Published var selectedIDs: Set<Int64> = []

    private var page = 1
    private var totalPages = 1

    var canLoadMore: Bool { page < totalPages }

    var selectedGroup: MediaGroup? {
        groups.first(where: { $0.id == selectedGroupID })
    }

    var uploadGroupID: Int64? {
        guard let group = selectedGroup, !group.isDefault else { return nil }
        return group.id
    }

    func loadIfNeeded(using client: APIClient?) async {
        guard !hasLoaded, !isLoading else { return }
        await loadGroups(using: client)
        await load(using: client, reset: true)
    }

    func loadGroups(using client: APIClient?) async {
        guard let client else { return }
        do {
            groups = try await client.mediaGroups()
        } catch is CancellationError {
            return
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
    }

    func selectGroup(_ id: Int64?, using client: APIClient?) async {
        selectedGroupID = id
        clearSelection()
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
            let result = try await client.media(page: page, query: query, groupId: selectedGroupID)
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
            let result = try await client.media(page: nextPage, query: query, groupId: selectedGroupID)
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
            let item = try await client.uploadMedia(
                data: image.data,
                filename: image.filename,
                groupId: uploadGroupID
            )
            if selectedGroupID == nil || selectedGroupID == item.groupId {
                items.insert(item, at: 0)
                if items.count > 30 {
                    items = Array(items.prefix(30))
                }
            }
            await loadGroups(using: client)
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
            selectedIDs.remove(item.id)
            await loadGroups(using: client)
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

    func deleteSelected(using client: APIClient?) async {
        guard let client, !selectedIDs.isEmpty, !isWorking else { return }
        isWorking = true
        errorMessage = nil
        defer { isWorking = false }
        let ids = selectedIDs
        var failed = 0
        for id in ids {
            do {
                try await client.deleteMedia(id: id)
                items.removeAll { $0.id == id }
            } catch is CancellationError {
                return
            } catch {
                failed += 1
            }
        }
        selectedIDs.removeAll()
        selectionMode = false
        await loadGroups(using: client)
        if failed > 0 {
            errorMessage = String(localized: "media.batchDeletePartial \(failed)")
        }
        NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
    }

    @discardableResult
    func moveSelected(to groupID: Int64, using client: APIClient?) async -> Bool {
        await move(ids: Array(selectedIDs), to: groupID, using: client, clear: true)
    }

    @discardableResult
    func move(ids: [Int64], to groupID: Int64, using client: APIClient?, clear: Bool = false) async -> Bool {
        guard let client, !ids.isEmpty, !isWorking else { return false }
        isWorking = true
        errorMessage = nil
        defer { isWorking = false }
        do {
            _ = try await client.moveMedia(ids: ids, groupId: groupID)
            if clear {
                selectedIDs.removeAll()
                selectionMode = false
            }
            await loadGroups(using: client)
            await load(using: client, reset: true)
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
    func updateAlt(_ item: MediaItem, alt: String, using client: APIClient?) async -> MediaItem? {
        guard let client else { return nil }
        errorMessage = nil
        do {
            let updated = try await client.updateMediaAlt(id: item.id, alt: alt)
            if let index = items.firstIndex(where: { $0.id == item.id }) {
                items[index] = updated
            }
            return updated
        } catch is CancellationError {
            return nil
        } catch let error as APIError {
            errorMessage = error.userMessage
            return nil
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
            return nil
        }
    }

    @discardableResult
    func createGroup(name: String, using client: APIClient?) async -> Bool {
        guard let client, !isWorking else { return false }
        isWorking = true
        errorMessage = nil
        defer { isWorking = false }
        do {
            _ = try await client.createMediaGroup(name: name)
            await loadGroups(using: client)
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
    func renameGroup(_ group: MediaGroup, name: String, using client: APIClient?) async -> Bool {
        guard let client, !isWorking else { return false }
        isWorking = true
        errorMessage = nil
        defer { isWorking = false }
        do {
            _ = try await client.updateMediaGroup(id: group.id, name: name)
            await loadGroups(using: client)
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
    func deleteGroup(_ group: MediaGroup, using client: APIClient?) async -> Bool {
        guard let client, !isWorking else { return false }
        isWorking = true
        errorMessage = nil
        defer { isWorking = false }
        do {
            try await client.deleteMediaGroup(id: group.id)
            if selectedGroupID == group.id {
                selectedGroupID = nil
            }
            await loadGroups(using: client)
            await load(using: client, reset: true)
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

    func toggleSelection(_ id: Int64) {
        if selectedIDs.contains(id) {
            selectedIDs.remove(id)
        } else {
            selectedIDs.insert(id)
        }
    }

    func toggleSelectionMode() {
        selectionMode.toggle()
        if !selectionMode {
            selectedIDs.removeAll()
        }
    }

    func selectAllVisible() {
        if selectedIDs.count == items.count {
            selectedIDs.removeAll()
        } else {
            selectedIDs = Set(items.map(\.id))
        }
    }

    func clearSelection() {
        selectedIDs.removeAll()
        selectionMode = false
    }
}
