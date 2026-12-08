import SwiftUI

struct MomentsView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @StateObject private var model = MomentsViewModel()
    @State private var preview: MomentImageRef?
    @State private var editingMoment: Moment?
    @State private var pendingDelete: Moment?

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 12) {
                    searchField
                    MomentQuickComposer {
                        Task { await model.reload(using: session.apiClient) }
                    }

                    if let errorMessage = model.errorMessage {
                        AdminErrorCard(message: errorMessage) {
                            Task { await model.reload(using: session.apiClient) }
                        }
                    }

                    if model.isLoading && model.moments.isEmpty {
                        AdminLoadingCard()
                    } else if model.filteredMoments.isEmpty {
                        AdminEmptyCard(
                            icon: "bolt.horizontal.circle",
                            title: hasActiveFilter ? "moments.noMatches" : "moments.empty",
                            message: hasActiveFilter ? "moments.noMatchesHint" : "moments.emptyHint"
                        )
                    } else {
                        LazyVStack(spacing: 12) {
                            ForEach(model.filteredMoments) { moment in
                                MomentCard(
                                    moment: moment,
                                    onPreview: { path in
                                        preview = MomentImageRef(path: path)
                                    },
                                    onEdit: {
                                        editingMoment = moment
                                    },
                                    onDelete: {
                                        pendingDelete = moment
                                    }
                                )
                            }
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 12)
                .padding(.bottom, 92)
            }
            .scrollDismissesKeyboard(.interactively)
            .background(Theme.groupedBackground)
            .navigationTitle("moments.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    filterMenu
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        editingMoment = Moment.newDraftPlaceholder
                    } label: {
                        Image(systemName: "plus")
                            .font(.system(size: 16, weight: .semibold))
                    }
                    .accessibilityLabel(Text("moments.new"))
                }
            }
            .refreshable {
                await model.reload(using: session.apiClient)
            }
            .task {
                await model.loadIfNeeded(using: session.apiClient)
            }
            .fullScreenCover(item: $preview) { item in
                MomentImagePreview(path: item.path)
            }
            .sheet(item: $editingMoment) { moment in
                MomentEditorView(moment: moment) {
                    Task { await model.reload(using: session.apiClient) }
                }
                .environmentObject(session)
            }
            .confirmationDialog(
                "common.delete",
                isPresented: Binding(
                    get: { pendingDelete != nil },
                    set: { if !$0 { pendingDelete = nil } }
                ),
                titleVisibility: .visible
            ) {
                Button("common.delete", role: .destructive) {
                    guard let moment = pendingDelete else { return }
                    pendingDelete = nil
                    Task { await model.delete(moment, using: session.apiClient) }
                }
                Button("common.cancel", role: .cancel) { pendingDelete = nil }
            } message: {
                Text("moments.delete.message")
            }
        }
    }

    private var hasActiveFilter: Bool {
        model.filter != .all || !model.query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    private var searchField: some View {
        HStack(spacing: 9) {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(AppTheme.textSecondary)
            TextField("moments.search", text: $model.query)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            if !model.query.isEmpty {
                Button {
                    model.query = ""
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundStyle(AppTheme.textSecondary.opacity(0.68))
                }
                .buttonStyle(.plain)
            }
        }
        .font(.subheadline)
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .background(Theme.card, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
        .overlay {
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .stroke(Theme.separator.opacity(0.7), lineWidth: 0.6)
        }
    }

    private var filterMenu: some View {
        Menu {
            ForEach(MomentFilter.allCases) { filter in
                Button {
                    model.filter = filter
                } label: {
                    HStack {
                        Text(filter.title)
                        if model.filter == filter {
                            Image(systemName: "checkmark")
                        }
                    }
                }
            }
        } label: {
            HStack(spacing: 4) {
                Text(model.filter.title)
                    .font(.system(size: 13, weight: .semibold, design: .rounded))
                Image(systemName: "chevron.down")
                    .font(.system(size: 9, weight: .bold))
            }
            .foregroundStyle(Theme.accentDeep)
        }
    }
}

private struct MomentCard: View {
    let moment: Moment
    let onPreview: (String) -> Void
    let onEdit: () -> Void
    let onDelete: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 9) {
            HStack(alignment: .center, spacing: 8) {
                Text(moment.createdAt.adminDateText(time: true))
                    .font(.caption.weight(.medium))
                    .foregroundStyle(AppTheme.textSecondary)
                Spacer(minLength: 0)
                MoteStatusPill(
                    text: AdminContentStatus.key(moment.status),
                    color: AdminContentStatus.color(moment.status)
                )
                Menu {
                    Button {
                        onEdit()
                    } label: {
                        Label("common.edit", systemImage: "pencil")
                    }
                    Button(role: .destructive) {
                        onDelete()
                    } label: {
                        Label("common.delete", systemImage: "trash")
                    }
                } label: {
                    Image(systemName: "ellipsis")
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(AppTheme.textSecondary)
                        .frame(width: 28, height: 28)
                        .contentShape(Rectangle())
                }
                .accessibilityLabel(Text("common.more"))
            }

            if let content = moment.content, !content.isEmpty {
                Text(content)
                    .font(.system(.subheadline, design: .rounded))
                    .foregroundStyle(AppTheme.textPrimary)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if !moment.images.isEmpty {
                imageGrid
            }
        }
        .moteCard()
    }

    private var imageGrid: some View {
        LazyVGrid(columns: columns, spacing: 5) {
            ForEach(Array(moment.images.enumerated()), id: \.offset) { _, path in
                Button {
                    onPreview(path)
                } label: {
                    Color.clear
                        .frame(height: moment.images.count == 1 ? 170 : 92)
                        .overlay {
                            AuthorizedAsyncImage(path: path, contentMode: .fill) {
                                Theme.raisedFill
                            }
                        }
                        .clipShape(RoundedRectangle(cornerRadius: 9, style: .continuous))
                }
                .buttonStyle(.plain)
            }
        }
        .frame(maxWidth: moment.images.count == 1 ? 240 : .infinity, alignment: .leading)
    }

    private var columns: [GridItem] {
        let count = moment.images.count == 1 ? 1 : (moment.images.count == 2 ? 2 : 3)
        return Array(repeating: GridItem(.flexible(), spacing: 5), count: count)
    }
}

private extension Moment {
    static var newDraftPlaceholder: Moment {
        Moment(
            id: 0,
            content: "",
            contentHTML: nil,
            images: [],
            status: "draft",
            createdAt: 0,
            updatedAt: 0
        )
    }
}
