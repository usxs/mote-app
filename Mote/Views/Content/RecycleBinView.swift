import SwiftUI

struct RecycleBinView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @State private var kind = ""
    @State private var query = ""
    @State private var items: [RecycleItem] = []
    @State private var retentionDays = 30
    @State private var isLoading = true
    @State private var isLoadingMore = false
    @State private var hasLoaded = false
    @State private var workingKey: String?
    @State private var errorMessage: String?
    @State private var showClearConfirm = false
    @State private var pendingPurge: RecycleItem?
    @State private var page = 1
    @State private var totalPages = 1

    private let kinds: [(value: String, key: String)] = [
        ("", "recycle.kind.all"),
        ("post", "recycle.kind.post"),
        ("moment", "recycle.kind.moment"),
        ("page", "recycle.kind.page")
    ]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 12) {
                    searchField
                    kindRow
                    if retentionDays > 0 {
                        Text("recycle.retention \(retentionDays)")
                            .font(.caption2)
                            .foregroundStyle(AppTheme.textSecondary)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(.horizontal, 4)
                    }

                    if let errorMessage {
                        AdminErrorCard(message: errorMessage) {
                            Task { await reload() }
                        }
                    }

                    Group {
                        if isLoading && items.isEmpty {
                            AdminLoadingCard()
                                .moteTransition(.opacity, reduceMotion: reduceMotion)
                        } else if items.isEmpty {
                            AdminEmptyCard(
                                icon: "trash.slash",
                                title: "recycle.empty",
                                message: "recycle.emptyHint"
                            )
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                        } else {
                            VStack(spacing: 10) {
                                LazyVStack(spacing: 10) {
                                    ForEach(items) { item in
                                        recycleRow(item)
                                    }
                                }
                                if page < totalPages {
                                    AdminLoadMoreButton(isLoading: isLoadingMore) {
                                        Task { await loadMore() }
                                    }
                                }
                            }
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                        }
                    }
                    .moteAnimation(MoteMotion.standard, value: isLoading, reduceMotion: reduceMotion)
                    .moteAnimation(MoteMotion.standard, value: items.isEmpty, reduceMotion: reduceMotion)
                }
                .padding(.horizontal, 16)
                .padding(.top, 10)
                .padding(.bottom, 90)
            }
            .background(Theme.groupedBackground)
            .navigationTitle("recycle.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    if !items.isEmpty {
                        Button("recycle.clear", role: .destructive) {
                            showClearConfirm = true
                        }
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(Theme.warning)
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button("common.close") { dismiss() }
                }
            }
            .refreshable { await reload() }
            .task {
                guard !hasLoaded else { return }
                hasLoaded = true
                await reload()
            }
            .confirmationDialog(
                "recycle.clearTitle",
                isPresented: $showClearConfirm,
                titleVisibility: .visible
            ) {
                Button("recycle.clearConfirm", role: .destructive) {
                    Task { await clearAll() }
                }
                Button("common.cancel", role: .cancel) {}
            } message: {
                Text("recycle.clearMessage")
            }
            .confirmationDialog(
                "recycle.purgeTitle",
                isPresented: Binding(
                    get: { pendingPurge != nil },
                    set: { if !$0 { pendingPurge = nil } }
                ),
                titleVisibility: .visible
            ) {
                Button("recycle.purge", role: .destructive) {
                    guard let item = pendingPurge else { return }
                    pendingPurge = nil
                    Task { await act("purge", on: item) }
                }
                Button("common.cancel", role: .cancel) { pendingPurge = nil }
            } message: {
                Text("recycle.purgeMessage")
            }
        }
    }

    private var searchField: some View {
        HStack(spacing: 9) {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(AppTheme.textSecondary)
            TextField("recycle.search", text: $query)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .submitLabel(.search)
                .onSubmit { Task { await reload() } }
            if !query.isEmpty {
                Button {
                    query = ""
                    Task { await reload() }
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundStyle(AppTheme.textSecondary.opacity(0.68))
                        .frame(width: 28, height: 28)
                        .contentShape(Rectangle())
                        .moteTransition(.opacity, reduceMotion: reduceMotion)
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.85, pressedOpacity: 0.6))
            }
        }
        .font(.subheadline)
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .moteAnimation(MoteMotion.quick, value: query.isEmpty, reduceMotion: reduceMotion)
        .background(Theme.card, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
        .overlay {
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .stroke(Theme.separator.opacity(0.7), lineWidth: 0.6)
        }
    }

    private var kindRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 7) {
                ForEach(kinds, id: \.value) { option in
                    AdminFilterPill(
                        title: LocalizedStringKey(option.key),
                        isSelected: kind == option.value
                    ) {
                        guard kind != option.value else { return }
                        kind = option.value
                        Task { await reload() }
                    }
                }
            }
            .padding(.vertical, 1)
        }
    }

    private func recycleRow(_ item: RecycleItem) -> some View {
        VStack(alignment: .leading, spacing: 9) {
            HStack(alignment: .top, spacing: 8) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(item.title.isEmpty ? String(localized: "revisions.untitled") : item.title)
                        .font(.system(.subheadline, weight: .semibold))
                        .foregroundStyle(AppTheme.textPrimary)
                        .lineLimit(2)
                    HStack(spacing: 6) {
                        MoteStatusPill(
                            text: LocalizedStringKey(kindLabel(item.kind)),
                            color: Theme.accent
                        )
                        MoteStatusPill(
                            text: AdminContentStatus.key(item.status),
                            color: AdminContentStatus.color(item.status)
                        )
                    }
                }
                Spacer(minLength: 8)
            }
            Text("recycle.deletedAt \(item.deletedAt.adminDateText(time: true))")
                .font(.caption)
                .foregroundStyle(AppTheme.textSecondary)
            HStack(spacing: 9) {
                Button {
                    Task { await act("restore", on: item) }
                } label: {
                    if workingKey == item.identity {
                        ProgressView().controlSize(.small)
                    } else {
                        Label("recycle.restore", systemImage: "arrow.uturn.backward")
                    }
                }
                .buttonStyle(MoteSecondaryButtonStyle())
                .disabled(workingKey != nil)

                Button(role: .destructive) {
                    pendingPurge = item
                } label: {
                    Label("recycle.purge", systemImage: "trash")
                }
                .buttonStyle(MoteSecondaryButtonStyle(tint: Theme.warning))
                .disabled(workingKey != nil)
            }
        }
        .moteCard()
    }

    private func kindLabel(_ value: String) -> String {
        switch value {
        case "post": return String(localized: "recycle.kind.post")
        case "moment": return String(localized: "recycle.kind.moment")
        case "page": return String(localized: "recycle.kind.page")
        default: return value
        }
    }

    private func reload() async {
        guard let client = session.apiClient, !isLoading else { return }
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }
        do {
            let result = try await client.recycle(
                kind: kind.isEmpty ? nil : kind,
                query: query,
                page: 1
            )
            items = result.items
            retentionDays = result.payload.retentionDays
            page = result.pagination?.page ?? 1
            totalPages = result.pagination?.totalPages ?? 1
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func loadMore() async {
        guard let client = session.apiClient, page < totalPages, !isLoadingMore else { return }
        isLoadingMore = true
        defer { isLoadingMore = false }
        do {
            let result = try await client.recycle(
                kind: kind.isEmpty ? nil : kind,
                query: query,
                page: page + 1
            )
            items.append(contentsOf: result.items)
            page = result.pagination?.page ?? (page + 1)
            totalPages = result.pagination?.totalPages ?? totalPages
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func act(_ action: String, on item: RecycleItem) async {
        guard let client = session.apiClient else { return }
        workingKey = item.identity
        errorMessage = nil
        defer { workingKey = nil }
        do {
            _ = try await client.bulkRecycle(
                action: action,
                items: [ContentTarget(kind: item.kind, id: item.id)]
            )
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
            await reload()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func clearAll() async {
        guard let client = session.apiClient else { return }
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }
        do {
            _ = try await client.clearRecycle()
            await reload()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
