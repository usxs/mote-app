import Foundation

@MainActor
final class NavViewModel: ObservableObject {
    @Published private(set) var groups: [NavGroup] = []
    @Published private(set) var isLoading = false
    @Published private(set) var isMutating = false
    @Published private(set) var hasLoaded = false
    @Published var errorMessage: String?
    @Published var actionError: String?

    func loadIfNeeded(using client: APIClient?) async {
        guard !hasLoaded, !isLoading else { return }
        await reload(using: client)
    }

    func reload(using client: APIClient?) async {
        guard let client, !isLoading else { return }
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }

        do {
            groups = try await client.navGroups()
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

    @discardableResult
    func saveGroup(id: Int64?, input: NavGroupInput, using client: APIClient?) async -> Bool {
        guard let client, !isMutating else { return false }
        isMutating = true
        actionError = nil
        defer { isMutating = false }

        do {
            if let id {
                _ = try await client.updateNavGroup(id: id, input: input)
            } else {
                _ = try await client.createNavGroup(input)
            }
            await reload(using: client)
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
            return true
        } catch is CancellationError {
            return false
        } catch let error as APIError {
            actionError = error.userMessage
            return false
        } catch {
            actionError = String(localized: "error.invalidResponse")
            return false
        }
    }

    @discardableResult
    func saveItem(id: Int64?, input: NavItemInput, using client: APIClient?) async -> Bool {
        guard let client, !isMutating else { return false }
        isMutating = true
        actionError = nil
        defer { isMutating = false }

        do {
            if let id {
                _ = try await client.updateNavItem(id: id, input: input)
            } else {
                _ = try await client.createNavItem(input)
            }
            await reload(using: client)
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
            return true
        } catch is CancellationError {
            return false
        } catch let error as APIError {
            actionError = error.userMessage
            return false
        } catch {
            actionError = String(localized: "error.invalidResponse")
            return false
        }
    }

    @discardableResult
    func deleteGroup(_ group: NavGroup, using client: APIClient?) async -> Bool {
        guard let client, !isMutating else { return false }
        isMutating = true
        actionError = nil
        defer { isMutating = false }

        do {
            try await client.deleteNavGroup(id: group.id)
            await reload(using: client)
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
            return true
        } catch is CancellationError {
            return false
        } catch let error as APIError {
            actionError = error.userMessage
            return false
        } catch {
            actionError = String(localized: "error.invalidResponse")
            return false
        }
    }

    @discardableResult
    func deleteItem(_ item: NavItem, using client: APIClient?) async -> Bool {
        guard let client, !isMutating else { return false }
        isMutating = true
        actionError = nil
        defer { isMutating = false }

        do {
            try await client.deleteNavItem(id: item.id)
            await reload(using: client)
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
            return true
        } catch is CancellationError {
            return false
        } catch let error as APIError {
            actionError = error.userMessage
            return false
        } catch {
            actionError = String(localized: "error.invalidResponse")
            return false
        }
    }

    @discardableResult
    func moveGroup(_ group: NavGroup, by offset: Int, using client: APIClient?) async -> Bool {
        guard let client, !isMutating,
              let index = groups.firstIndex(where: { $0.id == group.id }) else { return false }
        let target = index + offset
        guard groups.indices.contains(target) else { return false }

        var groupIDs = groups.map(\.id)
        groupIDs.swapAt(index, target)

        isMutating = true
        actionError = nil
        defer { isMutating = false }

        do {
            try await client.reorderNav(
                NavReorderInput(
                    groupIds: groupIDs,
                    itemIds: groups.flatMap { $0.safeItems.map(\.id) }
                )
            )
            await reload(using: client)
            return true
        } catch is CancellationError {
            return false
        } catch let error as APIError {
            actionError = error.userMessage
            return false
        } catch {
            actionError = String(localized: "error.invalidResponse")
            return false
        }
    }

    @discardableResult
    func moveItem(
        _ item: NavItem,
        in group: NavGroup,
        by offset: Int,
        using client: APIClient?
    ) async -> Bool {
        guard let client, !isMutating,
              let groupIndex = groups.firstIndex(where: { $0.id == group.id }) else { return false }

        let items = group.safeItems
        guard let itemIndex = items.firstIndex(where: { $0.id == item.id }) else { return false }
        let targetIndex = itemIndex + offset
        guard items.indices.contains(targetIndex) else { return false }

        let base = groups.prefix(groupIndex).reduce(0) { $0 + $1.safeItems.count }
        var itemIDs = groups.flatMap { $0.safeItems.map(\.id) }
        itemIDs.swapAt(base + itemIndex, base + targetIndex)

        isMutating = true
        actionError = nil
        defer { isMutating = false }

        do {
            try await client.reorderNav(
                NavReorderInput(
                    groupIds: groups.map(\.id),
                    itemIds: itemIDs
                )
            )
            await reload(using: client)
            return true
        } catch is CancellationError {
            return false
        } catch let error as APIError {
            actionError = error.userMessage
            return false
        } catch {
            actionError = String(localized: "error.invalidResponse")
            return false
        }
    }
}
