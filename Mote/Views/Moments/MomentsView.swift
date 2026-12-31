import SwiftUI

struct MomentsView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var model = MomentsViewModel()
    @State private var preview: MomentImageRef?
    @State private var editingMoment: Moment?
    @State private var pendingDelete: Moment?
    @State private var commentsMoment: Moment?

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

                    Group {
                        if model.isLoading && model.moments.isEmpty {
                            AdminLoadingCard()
                                .moteTransition(.opacity, reduceMotion: reduceMotion)
                        } else if model.filteredMoments.isEmpty {
                            AdminEmptyCard(
                                icon: "bolt.horizontal.circle",
                                title: hasActiveFilter ? "moments.noMatches" : "moments.empty",
                                message: hasActiveFilter ? "moments.noMatchesHint" : "moments.emptyHint"
                            )
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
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
                                        },
                                        onComments: {
                                            commentsMoment = moment
                                        }
                                    )
                                }
                            }
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                        }
                    }
                    .moteAnimation(MoteMotion.standard, value: model.isLoading, reduceMotion: reduceMotion)
                    .moteAnimation(MoteMotion.standard, value: model.filteredMoments.isEmpty, reduceMotion: reduceMotion)
                    .moteAnimation(MoteMotion.standard, value: model.filteredMoments.count, reduceMotion: reduceMotion)
                    .moteAnimation(MoteMotion.quick, value: model.filter, reduceMotion: reduceMotion)
                }
                .padding(.horizontal, 16)
                .padding(.top, 12)
                .padding(.bottom, 92)
            }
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
                    .buttonStyle(MotePressableButtonStyle(pressedScale: 0.9, pressedOpacity: 0.6))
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
            .sheet(item: $commentsMoment) { moment in
                MomentCommentsSheet(moment: moment)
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
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.88, pressedOpacity: 0.6))
                .moteTransition(.opacity.combined(with: .scale(scale: 0.8)), reduceMotion: reduceMotion)
            }
        }
        .moteAnimation(MoteMotion.quick, value: model.query.isEmpty, reduceMotion: reduceMotion)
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
                    .font(.system(size: 13, weight: .semibold))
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
    let onComments: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 9) {
            HStack(alignment: .center, spacing: 8) {
                Text(moment.createdAt.adminDateText(time: true))
                    .font(.caption.weight(.medium))
                    .foregroundStyle(AppTheme.textSecondary)
                Spacer(minLength: 0)
                if moment.pinned {
                    Image(systemName: "pin.fill")
                        .font(.system(size: 11, weight: .semibold))
                        .foregroundStyle(Theme.accent)
                        .accessibilityLabel(Text("editor.field.pinned"))
                }
                if moment.hidden {
                    MoteStatusPill(
                        text: "common.hidden",
                        color: AppTheme.textSecondary
                    )
                }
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
                    .font(.system(.subheadline))
                    .foregroundStyle(AppTheme.textPrimary)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if !moment.images.isEmpty {
                imageGrid
            }

            HStack(spacing: 14) {
                Label("\(moment.likeCount)", systemImage: "heart")
                    .foregroundStyle(AppTheme.textSecondary)
                    .accessibilityLabel(Text("moments.likes \(moment.likeCount)"))
                Button(action: onComments) {
                    HStack(spacing: 5) {
                        Image(systemName: "bubble.left")
                        Text("\(moment.commentCount)")
                        if moment.pendingCommentCount > 0 {
                            Text("· \(moment.pendingCommentCount)")
                                .foregroundStyle(Theme.warning)
                        }
                    }
                    .foregroundStyle(AppTheme.textSecondary)
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.9, pressedOpacity: 0.6))
                .accessibilityLabel(Text("moments.comments \(moment.commentCount)"))
                Spacer(minLength: 0)
            }
            .font(.caption)
            .padding(.top, 2)
        }
        .moteCard()
    }

    private var imageGrid: some View {
        LazyVGrid(columns: columns, spacing: 5) {
            ForEach(Array(moment.images.enumerated()), id: \.offset) { _, path in
                Button {
                    onPreview(path)
                } label: {
                    AuthorizedAsyncImage(path: path, contentMode: .fill) {
                        Theme.raisedFill
                    }
                    .frame(maxWidth: .infinity)
                    .frame(height: moment.images.count == 1 ? 170 : 92)
                    .clipped()
                    .clipShape(RoundedRectangle(cornerRadius: 9, style: .continuous))
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.97, pressedOpacity: 0.88))
            }
        }
        .frame(maxWidth: moment.images.count == 1 ? 240 : .infinity, alignment: .leading)
        .clipped()
    }

    private var columns: [GridItem] {
        let count = moment.images.count == 1 ? 1 : (moment.images.count == 2 ? 2 : 3)
        return Array(repeating: GridItem(.flexible(), spacing: 5), count: count)
    }
}

struct MoteOwnerBadge: View {
    var body: some View {
        Image(systemName: "checkmark.seal.fill")
            .font(.system(size: 11, weight: .bold))
            .foregroundStyle(Theme.accent)
            .accessibilityLabel(Text("comments.owner"))
    }
}

private struct MomentCommentsSheet: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss

    let moment: Moment

    @State private var comments: [Comment] = []
    @State private var isLoading = true
    @State private var errorMessage: String?
    @State private var replyText = ""
    @State private var replyTo: Comment?
    @State private var isSending = false
    @FocusState private var composerFocused: Bool

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    HStack(spacing: 14) {
                        Label("\(moment.likeCount)", systemImage: "heart")
                        Label("\(moment.commentCount)", systemImage: "bubble.left")
                        Spacer(minLength: 0)
                    }
                    .font(.footnote.weight(.medium))
                    .foregroundStyle(AppTheme.textSecondary)

                    if isLoading && comments.isEmpty {
                        AdminLoadingCard()
                    } else if comments.isEmpty {
                        AdminEmptyCard(
                            icon: "bubble.left",
                            title: "moments.comments.empty",
                            message: "moments.comments.emptyHint"
                        )
                    } else {
                        LazyVStack(alignment: .leading, spacing: 10) {
                            ForEach(comments) { comment in
                                commentRow(comment)
                            }
                        }
                    }

                    composer
                        .padding(.top, 4)
                }
                .padding(16)
            }
            .background(Theme.groupedBackground)
            .navigationTitle("moments.comments.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("common.close") { dismiss() }
                }
            }
            .task { await load() }
            .alert("common.error", isPresented: Binding(
                get: { errorMessage != nil },
                set: { if !$0 { errorMessage = nil } }
            )) {
                Button("common.ok") { errorMessage = nil }
            } message: {
                Text(errorMessage ?? "")
            }
        }
    }

    @ViewBuilder
    private func commentRow(_ comment: Comment) -> some View {
        VStack(alignment: .leading, spacing: 7) {
            HStack(alignment: .firstTextBaseline, spacing: 6) {
                Text(String(comment.name.prefix(1)).uppercased())
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(Theme.accentDeep)
                    .frame(width: 24, height: 24)
                    .background(Theme.accentSoft, in: Circle())
                Text(comment.name)
                    .font(.system(.subheadline, weight: .semibold))
                if comment.isOwner {
                    MoteOwnerBadge()
                }
                Spacer(minLength: 4)
                Text(comment.createdAt.adminDateText(time: true))
                    .font(.caption2)
                    .foregroundStyle(AppTheme.textSecondary)
            }

            Text(comment.content)
                .font(.system(.subheadline))
                .foregroundStyle(AppTheme.textPrimary)
                .fixedSize(horizontal: false, vertical: true)

            HStack(spacing: 10) {
                if comment.status != "approved" {
                    Text(AdminCommentStatus.key(comment.status))
                        .font(.caption2)
                        .foregroundStyle(AppTheme.textSecondary)
                }
                Button {
                    replyTo = comment
                    composerFocused = true
                } label: {
                    Label("comments.reply", systemImage: "arrowshape.turn.up.left")
                        .font(.caption)
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.94, pressedOpacity: 0.65))
                .foregroundStyle(Theme.accentDeep)
            }
        }
        .padding(.leading, comment.parentId == nil ? 0 : 22)
        .moteCard(padding: 12)
    }

    private var composer: some View {
        VStack(alignment: .leading, spacing: 8) {
            if let replyTo {
                HStack(spacing: 6) {
                    Text("comments.replying \(replyTo.name)")
                        .font(.caption)
                        .foregroundStyle(AppTheme.textSecondary)
                    Spacer(minLength: 0)
                    Button {
                        self.replyTo = nil
                    } label: {
                        Image(systemName: "xmark.circle.fill")
                    }
                    .buttonStyle(MotePressableButtonStyle(pressedScale: 0.85, pressedOpacity: 0.6))
                    .foregroundStyle(AppTheme.textSecondary)
                }
            }
            HStack(alignment: .bottom, spacing: 8) {
                TextField("comments.replyPlaceholder", text: $replyText, axis: .vertical)
                    .lineLimit(2...5)
                    .textFieldStyle(.plain)
                    .focused($composerFocused)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 9)
                    .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 11, style: .continuous))
                Button {
                    Task { await send() }
                } label: {
                    if isSending {
                        ProgressView().controlSize(.small)
                    } else {
                        Image(systemName: "paperplane.fill")
                            .font(.system(size: 14, weight: .semibold))
                    }
                }
                .buttonStyle(.borderedProminent)
                .tint(Theme.accent)
                .disabled(isSending || replyText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                .accessibilityLabel(Text("comments.send"))
            }
        }
    }

    private func load() async {
        guard let client = session.apiClient else {
            isLoading = false
            return
        }
        isLoading = true
        defer { isLoading = false }
        do {
            comments = try await client.momentComments(id: moment.id)
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func send() async {
        let content = replyText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard let client = session.apiClient, !content.isEmpty, !isSending else { return }
        isSending = true
        defer { isSending = false }
        do {
            if let replyTo {
                _ = try await client.replyComment(id: replyTo.id, content: content)
            } else {
                _ = try await client.replyMoment(id: moment.id, content: content)
            }
            replyText = ""
            self.replyTo = nil
            comments = try await client.momentComments(id: moment.id)
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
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
            updatedAt: 0,
            likeCount: 0,
            commentCount: 0,
            pendingCommentCount: 0
        )
    }
}
