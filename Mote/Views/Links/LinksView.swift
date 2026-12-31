import SwiftUI

enum LinkFilter: String, CaseIterable, Identifiable {
    case all
    case pending
    case approved
    case rejected

    var id: String { rawValue }

    var titleKey: LocalizedStringKey {
        switch self {
        case .all: return "links.filter.all"
        case .pending: return "links.status.pending"
        case .approved: return "links.status.approved"
        case .rejected: return "links.status.rejected"
        }
    }

    var statusValue: String? {
        self == .all ? nil : rawValue
    }
}

@MainActor
final class LinksViewModel: ObservableObject {
    @Published private(set) var links: [FriendLink] = []
    @Published private(set) var counts: [String: Int] = [:]
    @Published var filter: LinkFilter = .pending
    @Published private(set) var isLoading = false
    @Published private(set) var mutatingID: Int64?
    @Published var errorMessage: String?
    @Published var actionError: String?
    @Published var moduleDisabled = false

    @Published private(set) var loadedOnce = false

    var totalCount: Int {
        counts["all"] ?? LinkFilter.allCases
            .filter { $0 != .all }
            .reduce(0) { $0 + (counts[$1.rawValue] ?? 0) }
    }

    func count(for filter: LinkFilter) -> Int {
        filter == .all ? totalCount : (counts[filter.rawValue] ?? 0)
    }

    func loadIfNeeded(using client: APIClient?) async {
        guard !loadedOnce else { return }
        await load(using: client)
    }

    func load(using client: APIClient?) async {
        guard let client, !isLoading else { return }
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }
        do {
            let payload = try await client.links(status: filter.statusValue)
            links = payload.links
            if let counts = payload.counts {
                self.counts = counts
            }
            loadedOnce = true
            moduleDisabled = false
        } catch is CancellationError {
            return
        } catch let error as APIError {
            if case .http(let status, _, _) = error, status == 404 {
                moduleDisabled = true
                links = []
                errorMessage = nil
            } else {
                errorMessage = error.userMessage
            }
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
    }

    func select(_ newFilter: LinkFilter, using client: APIClient?) async {
        guard filter != newFilter else { return }
        filter = newFilter
        await load(using: client)
    }

    @discardableResult
    func updateStatus(_ link: FriendLink, status: String, reason: String = "", using client: APIClient?) async -> Bool {
        guard let client, mutatingID == nil else { return false }
        mutatingID = link.id
        actionError = nil
        defer { mutatingID = nil }
        let input = LinkInput(
            name: link.name,
            url: link.url,
            icon: link.icon,
            email: link.email,
            description: link.description,
            status: status,
            sortOrder: link.sortOrder
        )
        do {
            let updated = try await client.updateLink(id: link.id, input: input, reason: reason)
            if filter == .all || filter.rawValue == updated.status {
                if let index = links.firstIndex(where: { $0.id == updated.id }) {
                    links[index] = updated
                }
            } else {
                links.removeAll { $0.id == updated.id }
            }
            adjustCounts(from: link.status, to: updated.status)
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
    func delete(_ link: FriendLink, using client: APIClient?) async -> Bool {
        guard let client, mutatingID == nil else { return false }
        mutatingID = link.id
        actionError = nil
        defer { mutatingID = nil }
        do {
            try await client.deleteLink(id: link.id)
            links.removeAll { $0.id == link.id }
            counts[link.status] = max(0, (counts[link.status] ?? 1) - 1)
            if let all = counts["all"] {
                counts["all"] = max(0, all - 1)
            } else {
                let total = LinkFilter.allCases
                    .filter { $0 != .all }
                    .reduce(0) { $0 + (counts[$1.rawValue] ?? 0) }
                counts["all"] = total
            }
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

    private func adjustCounts(from old: String, to new: String) {
        guard old != new else { return }
        counts[old] = max(0, (counts[old] ?? 1) - 1)
        counts[new] = (counts[new] ?? 0) + 1
    }
}

struct LinksView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var model = LinksViewModel()
    @State private var selectedLink: FriendLink?

    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                filterRow

                if model.moduleDisabled {
                    AdminEmptyCard(
                        icon: "link.badge.plus",
                        title: "links.disabled",
                        message: "links.disabledHint"
                    )
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                } else if let errorMessage = model.errorMessage, model.links.isEmpty {
                    AdminErrorCard(message: errorMessage) {
                        Task { await model.load(using: session.apiClient) }
                    }
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                } else if model.isLoading && model.links.isEmpty {
                    AdminLoadingCard()
                        .moteTransition(.opacity, reduceMotion: reduceMotion)
                } else if model.links.isEmpty {
                    AdminEmptyCard(
                        icon: "link",
                        title: emptyTitleKey,
                        message: "links.emptyHint"
                    )
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                } else {
                    LazyVStack(spacing: 10) {
                        ForEach(model.links) { link in
                            Button {
                                selectedLink = link
                            } label: {
                                linkCard(link)
                            }
                            .buttonStyle(MotePressableButtonStyle(pressedScale: 0.985, pressedOpacity: 0.8))
                            .opacity(model.mutatingID == link.id ? 0.55 : 1)
                            .moteAnimation(MoteMotion.quick, value: model.mutatingID == link.id, reduceMotion: reduceMotion)
                        }
                    }
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 10)
            .padding(.bottom, 28)
            .moteAnimation(MoteMotion.standard, value: model.isLoading, reduceMotion: reduceMotion)
            .moteAnimation(MoteMotion.standard, value: model.links.isEmpty, reduceMotion: reduceMotion)
            .moteAnimation(MoteMotion.quick, value: model.filter, reduceMotion: reduceMotion)
            .moteAnimation(MoteMotion.standard, value: model.moduleDisabled, reduceMotion: reduceMotion)
        }
        .background(Theme.groupedBackground)
        .refreshable {
            await model.load(using: session.apiClient)
        }
        .task {
            await model.loadIfNeeded(using: session.apiClient)
        }
        .onReceive(NotificationCenter.default.publisher(for: .moteAdminDataChanged)) { _ in
            guard model.loadedOnce || model.filter == .pending else { return }
            Task { await model.load(using: session.apiClient) }
        }
        .sheet(item: $selectedLink) { link in
            LinkReviewSheet(
                link: link,
                onApprove: { await model.updateStatus(link, status: "approved", using: session.apiClient) },
                onReject: { reason in
                    await model.updateStatus(link, status: "rejected", reason: reason, using: session.apiClient)
                },
                onDelete: { await model.delete(link, using: session.apiClient) }
            )
            .environmentObject(session)
        }
        .alert("common.error", isPresented: Binding(
            get: { model.actionError != nil },
            set: { if !$0 { model.actionError = nil } }
        )) {
            Button("common.ok") { model.actionError = nil }
        } message: {
            Text(model.actionError ?? "")
        }
    }

    private var emptyTitleKey: LocalizedStringKey {
        switch model.filter {
        case .all: return "links.empty.all"
        case .pending: return "links.empty.pending"
        case .approved: return "links.empty.approved"
        case .rejected: return "links.empty.rejected"
        }
    }

    private var filterRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(LinkFilter.allCases) { item in
                    Button {
                        Task { await model.select(item, using: session.apiClient) }
                    } label: {
                        HStack(spacing: 5) {
                            Text(item.titleKey)
                            Text("\(model.count(for: item))")
                                .font(.caption2.monospacedDigit())
                                .opacity(0.75)
                        }
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(model.filter == item ? .white : AppTheme.textSecondary)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 7)
                        .background(
                            model.filter == item ? Theme.accent : Theme.card,
                            in: Capsule()
                        )
                        .overlay {
                            if model.filter != item {
                                Capsule().stroke(Theme.separator.opacity(0.6), lineWidth: 0.6)
                            }
                        }
                        .contentShape(Capsule())
                        .animation(reduceMotion ? nil : MoteMotion.quick, value: model.filter == item)
                    }
                    .buttonStyle(MotePressableButtonStyle(pressedScale: 0.95, pressedOpacity: 0.85))
                }
            }
            .padding(.vertical, 1)
        }
    }

    private func linkCard(_ link: FriendLink) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(alignment: .top, spacing: 10) {
                ZStack {
                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                        .fill(Theme.accentSoft)
                    if let iconURL = URL(string: link.icon), !link.icon.isEmpty {
                        AsyncImage(url: iconURL) { image in
                            image.resizable().scaledToFill()
                        } placeholder: {
                            Image(systemName: "link")
                                .font(.system(size: 14, weight: .semibold))
                                .foregroundStyle(Theme.accent)
                        }
                        .frame(width: 34, height: 34)
                        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                    } else {
                        Image(systemName: "link")
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundStyle(Theme.accent)
                    }
                }
                .frame(width: 34, height: 34)

                VStack(alignment: .leading, spacing: 2) {
                    Text(link.name)
                        .font(.system(.subheadline, weight: .semibold))
                        .foregroundStyle(AppTheme.textPrimary)
                        .lineLimit(1)
                    Text(link.url)
                        .font(.caption2)
                        .foregroundStyle(Theme.accentDeep)
                        .lineLimit(1)
                }

                Spacer(minLength: 0)

                linkStatusBadge(link.status)
            }

            if !link.description.isEmpty {
                Text(link.description)
                    .font(.caption)
                    .foregroundStyle(AppTheme.textSecondary)
                    .lineLimit(2)
                    .multilineTextAlignment(.leading)
            }

            HStack(spacing: 8) {
                if !link.email.isEmpty {
                    Label(link.email, systemImage: "envelope")
                        .font(.caption2)
                        .foregroundStyle(AppTheme.textSecondary)
                        .lineLimit(1)
                }
                Spacer(minLength: 0)
                Image(systemName: "chevron.right")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(AppTheme.textSecondary.opacity(0.6))
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .moteCard()
    }

    private func linkStatusBadge(_ status: String) -> some View {
        let style = linkStatusStyle(status)
        return Text(style.title)
            .font(.caption2.weight(.semibold))
            .foregroundStyle(style.color)
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .background(style.color.opacity(0.12), in: Capsule())
    }
}

private struct LinkStatusStyle {
    let title: LocalizedStringKey
    let color: Color
}

private enum LinkPalette {
    static let approved = Color(red: 31 / 255, green: 138 / 255, blue: 91 / 255)
    static let rejected = Color(red: 193 / 255, green: 69 / 255, blue: 61 / 255)
    static let pending = Color(red: 183 / 255, green: 121 / 255, blue: 31 / 255)
}

private func linkStatusStyle(_ status: String) -> LinkStatusStyle {
    switch status {
    case "approved":
        return LinkStatusStyle(title: "links.status.approved", color: LinkPalette.approved)
    case "rejected":
        return LinkStatusStyle(title: "links.status.rejected", color: LinkPalette.rejected)
    default:
        return LinkStatusStyle(title: "links.status.pending", color: LinkPalette.pending)
    }
}

private struct LinkReviewSheet: View {
    let link: FriendLink
    let onApprove: () async -> Bool
    let onReject: (String) async -> Bool
    let onDelete: () async -> Bool

    @Environment(\.dismiss) private var dismiss
    @State private var reason = ""
    @State private var isWorking = false
    @State private var errorMessage: String?
    @State private var confirmDelete = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    VStack(alignment: .leading, spacing: 8) {
                        HStack(spacing: 10) {
                            Text(link.name)
                                .font(.system(.title3, weight: .bold))
                                .foregroundStyle(AppTheme.textPrimary)
                            Spacer(minLength: 0)
                            let style = linkStatusStyle(link.status)
                            Text(style.title)
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(style.color)
                                .padding(.horizontal, 9)
                                .padding(.vertical, 5)
                                .background(style.color.opacity(0.12), in: Capsule())
                        }
                        if let url = URL(string: link.url) {
                            Link(destination: url) {
                                Label(link.url, systemImage: "arrow.up.right.square")
                                    .font(.caption)
                                    .foregroundStyle(Theme.accentDeep)
                            }
                        }
                        if !link.description.isEmpty {
                            Text(link.description)
                                .font(.subheadline)
                                .foregroundStyle(AppTheme.textSecondary)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .moteCard()

                    VStack(spacing: 0) {
                        infoRow("links.detail.email", value: link.email.isEmpty ? "—" : link.email)
                        Divider().overlay(Theme.separator)
                        infoRow("links.detail.url", value: link.url)
                        Divider().overlay(Theme.separator)
                        infoRow("links.detail.sort", value: "\(link.sortOrder)")
                        Divider().overlay(Theme.separator)
                        infoRow("links.detail.created", value: link.createdAt.adminDateText(time: true))
                    }
                    .moteCard()

                    if link.status == "pending" {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("links.rejectReason")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(AppTheme.textSecondary)
                            TextField("links.rejectReasonPlaceholder", text: $reason, axis: .vertical)
                                .lineLimit(2 ... 4)
                                .font(.subheadline)
                                .padding(10)
                                .background(Theme.groupedBackground, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .moteCard()

                        pendingActionRow
                    } else {
                        HStack(spacing: 10) {
                            if link.status != "approved" {
                                Button {
                                    performApprove()
                                } label: {
                                    Label("links.action.approve", systemImage: "checkmark")
                                        .frame(maxWidth: .infinity)
                                }
                                .buttonStyle(.borderedProminent)
                                .tint(Theme.accent)
                                .disabled(isWorking)
                            }
                            if link.status != "rejected" {
                                Button {
                                    performReject()
                                } label: {
                                    Label("links.action.reject", systemImage: "xmark")
                                        .frame(maxWidth: .infinity)
                                }
                                .buttonStyle(.bordered)
                                .tint(LinkPalette.rejected)
                                .disabled(isWorking)
                            }
                        }
                    }

                    Button(role: .destructive) {
                        confirmDelete = true
                    } label: {
                        Label("links.action.delete", systemImage: "trash")
                            .font(.footnote.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 8)
                    }
                    .disabled(isWorking)
                }
                .padding(16)
            }
            .background(Theme.groupedBackground)
            .navigationTitle("links.detail.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarBackground(AppTheme.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("common.close") { dismiss() }
                }
                if isWorking {
                    ToolbarItem(placement: .topBarTrailing) {
                        ProgressView().controlSize(.small)
                    }
                }
            }
            .confirmationDialog("links.delete.title", isPresented: $confirmDelete, titleVisibility: .visible) {
                Button("common.delete", role: .destructive) {
                    perform { await onDelete() }
                }
                Button("common.cancel", role: .cancel) {}
            } message: {
                Text("links.delete.message")
            }
            .alert("common.error", isPresented: Binding(
                get: { errorMessage != nil },
                set: { if !$0 { errorMessage = nil } }
            )) {
                Button("common.ok") { errorMessage = nil }
            } message: {
                Text(errorMessage ?? "")
            }
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }

    private var pendingActionRow: some View {
        HStack(spacing: 10) {
            Button {
                performReject()
            } label: {
                Label("links.action.reject", systemImage: "xmark")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.bordered)
            .tint(LinkPalette.rejected)
            .disabled(isWorking)

            Button {
                performApprove()
            } label: {
                Label("links.action.approve", systemImage: "checkmark")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(Theme.accent)
            .disabled(isWorking)
        }
    }

    private func performApprove() {
        perform { await onApprove() }
    }

    private func performReject() {
        let trimmed = reason.trimmingCharacters(in: .whitespacesAndNewlines)
        perform { await onReject(trimmed) }
    }

    private func infoRow(_ label: LocalizedStringKey, value: String) -> some View {
        HStack(alignment: .top, spacing: 12) {
            Text(label)
                .font(.caption)
                .foregroundStyle(AppTheme.textSecondary)
                .frame(width: 64, alignment: .leading)
            Text(value)
                .font(.caption)
                .foregroundStyle(AppTheme.textPrimary)
                .textSelection(.enabled)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
    }

    private func perform(_ operation: @escaping () async -> Bool) {
        guard !isWorking else { return }
        isWorking = true
        errorMessage = nil
        Task {
            let success = await operation()
            isWorking = false
            if success {
                dismiss()
            } else if errorMessage == nil {
                errorMessage = String(localized: "error.actionFailed")
            }
        }
    }
}
