import Foundation
import SwiftUI

enum CommentFilter: String, CaseIterable, Identifiable {
    case all
    case pending
    case approved
    case spam
    case rejected

    var id: String { rawValue }

    var title: LocalizedStringKey {
        switch self {
        case .all:
            return "common.all"
        case .pending:
            return "common.pending"
        case .approved:
            return "common.approved"
        case .spam:
            return "common.spam"
        case .rejected:
            return "common.rejected"
        }
    }

    var apiValue: String? {
        self == .all ? nil : rawValue
    }
}

enum CommentTargetFilter: String, CaseIterable, Identifiable {
    case all
    case post
    case moment

    var id: String { rawValue }

    var title: LocalizedStringKey {
        switch self {
        case .all: return "common.all"
        case .post: return "comments.target.post"
        case .moment: return "comments.target.moment"
        }
    }

    var apiValue: String? {
        self == .all ? nil : rawValue
    }
}

extension Notification.Name {
    static let moteAdminDataChanged = Notification.Name("mote.admin.data.changed")
    static let moteOpenMedia = Notification.Name("mote.open.media")
    static let moteOpenPages = Notification.Name("mote.open.pages")
    static let moteOpenNav = Notification.Name("mote.open.nav")
}

@MainActor
final class CommentsViewModel: ObservableObject {
    @Published var filter: CommentFilter = .all
    @Published var target: CommentTargetFilter = .all

    @Published private(set) var comments: [Comment] = []
    @Published private(set) var pagination: Pagination?
    @Published private(set) var isLoading = false
    @Published private(set) var isLoadingMore = false
    @Published private(set) var hasLoaded = false
    @Published private(set) var errorMessage: String?
    @Published private(set) var mutatingCommentID: Int64?
    @Published var actionError: String?

    private var page = 1

    var canLoadMore: Bool {
        guard let pagination else { return false }
        return page < pagination.totalPages
    }

    func loadIfNeeded(using client: APIClient?) async {
        guard !hasLoaded, !isLoading else { return }
        await reload(using: client)
    }

    func reload(using client: APIClient?) async {
        guard let client, !isLoading else { return }

        isLoading = true
        isLoadingMore = false
        errorMessage = nil
        defer { isLoading = false }

        do {
            let result = try await client.comments(page: 1, limit: 20, status: filter.apiValue, target: target.apiValue)
            comments = result.items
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
            let result = try await client.comments(page: nextPage, limit: 20, status: filter.apiValue, target: target.apiValue)
            comments.append(contentsOf: result.items)
            pagination = result.pagination
            page = nextPage
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    @discardableResult
    func updateStatus(_ comment: Comment, to status: String, using client: APIClient?) async -> Bool {
        guard let client, mutatingCommentID == nil else { return false }
        mutatingCommentID = comment.id
        actionError = nil
        defer { mutatingCommentID = nil }

        do {
            _ = try await client.updateComment(id: comment.id, status: status)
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
    func delete(_ comment: Comment, using client: APIClient?) async -> Bool {
        guard let client, mutatingCommentID == nil else { return false }
        mutatingCommentID = comment.id
        actionError = nil
        defer { mutatingCommentID = nil }

        do {
            try await client.deleteComment(id: comment.id)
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
}
