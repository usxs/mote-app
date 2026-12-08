import Foundation
import SwiftUI

enum MomentFilter: String, CaseIterable, Identifiable {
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
final class MomentsViewModel: ObservableObject {
    @Published var query = ""
    @Published var filter: MomentFilter = .all

    @Published private(set) var moments: [Moment] = []
    @Published private(set) var isLoading = false
    @Published private(set) var hasLoaded = false
    @Published private(set) var errorMessage: String?

    var filteredMoments: [Moment] {
        let needle = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        return moments.filter { moment in
            guard filter.apiValue == nil || moment.status == filter.apiValue else {
                return false
            }
            guard !needle.isEmpty else { return true }
            return (moment.content ?? "").lowercased().contains(needle)
        }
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

        do {
            moments = try await client.moments()
            hasLoaded = true
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
            hasLoaded = true
        }
    }

    func delete(_ moment: Moment, using client: APIClient?) async {
        guard let client else { return }
        errorMessage = nil
        do {
            try await client.deleteMoment(id: moment.id)
            moments.removeAll { $0.id == moment.id }
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
