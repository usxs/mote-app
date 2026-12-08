import Foundation

@MainActor
final class PagesViewModel: ObservableObject {
    @Published private(set) var pages: [PageSummary] = []
    @Published private(set) var isLoading = false
    @Published private(set) var hasLoaded = false
    @Published private(set) var deletingID: Int64?
    @Published var errorMessage: String?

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
            pages = try await client.pages()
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
    func delete(_ page: PageSummary, using client: APIClient?) async -> Bool {
        guard let client, deletingID == nil else { return false }
        deletingID = page.id
        errorMessage = nil
        defer { deletingID = nil }

        do {
            try await client.deletePage(id: page.id)
            pages.removeAll { $0.id == page.id }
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

@MainActor
final class PageEditorViewModel: ObservableObject {
    let pageID: Int64?

    @Published var title = ""
    @Published var slug = ""
    @Published var content = ""
    @Published var status = "draft"
    @Published private(set) var isLoading = false
    @Published private(set) var isSaving = false
    @Published private(set) var hasLoaded = false
    @Published var errorMessage: String?

    init(pageID: Int64?) {
        self.pageID = pageID
    }

    var isNew: Bool { pageID == nil }

    func loadIfNeeded(using client: APIClient?) async {
        guard !hasLoaded, !isLoading else { return }
        guard let pageID else {
            hasLoaded = true
            return
        }
        guard let client else {
            errorMessage = String(localized: "error.noSite")
            return
        }

        isLoading = true
        errorMessage = nil
        defer { isLoading = false }

        do {
            let detail = try await client.page(id: pageID)
            title = detail.title
            slug = detail.slug
            content = detail.content
            status = detail.status
            hasLoaded = true
        } catch is CancellationError {
            return
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
    }

    @discardableResult
    func save(using client: APIClient?) async -> Bool {
        guard let client, !isSaving else { return false }
        let trimmedTitle = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedTitle.isEmpty else {
            errorMessage = String(localized: "pages.error.titleRequired")
            return false
        }

        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        let input = PageInput(
            slug: slug.trimmingCharacters(in: .whitespacesAndNewlines),
            title: trimmedTitle,
            content: content,
            status: status
        )

        do {
            if let pageID {
                _ = try await client.updatePage(id: pageID, input: input)
            } else {
                _ = try await client.createPage(input)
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
}
