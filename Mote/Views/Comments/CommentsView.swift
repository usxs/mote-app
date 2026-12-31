import SwiftUI

struct CommentsView: View {
    var embedded: Bool = false

    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var model = CommentsViewModel()
    @State private var selectedComment: Comment?

    var body: some View {
        Group {
            if embedded {
                contentBody
            } else {
                NavigationStack {
                    contentBody
                }
            }
        }
    }

    private var contentBody: some View {
        VStack(spacing: 0) {
            statusRow
                .padding(.horizontal, 16)
                .padding(.top, embedded ? 4 : 10)

            targetRow
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 8)

            if let errorMessage = model.errorMessage, model.comments.isEmpty {
                AdminErrorCard(message: errorMessage) {
                    Task { await model.reload(using: session.apiClient) }
                }
                .padding(.horizontal, 16)
                .padding(.top, 4)
            }

            Group {
                if model.isLoading && model.comments.isEmpty {
                    VStack(spacing: 0) {
                        AdminLoadingCard()
                            .padding(.horizontal, 16)
                            .padding(.top, 4)
                        Spacer(minLength: 0)
                    }
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                } else if model.comments.isEmpty {
                    VStack(spacing: 0) {
                        AdminEmptyCard(
                            icon: "text.bubble",
                            title: "comments.empty",
                            message: "comments.emptyHint"
                        )
                        .padding(.horizontal, 16)
                        .padding(.top, 4)
                        Spacer(minLength: 0)
                    }
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                } else {
                    commentList
                        .moteTransition(.opacity, reduceMotion: reduceMotion)
                }
            }
            .moteAnimation(MoteMotion.standard, value: model.isLoading, reduceMotion: reduceMotion)
            .moteAnimation(MoteMotion.standard, value: model.comments.isEmpty, reduceMotion: reduceMotion)
            .moteAnimation(MoteMotion.quick, value: model.filter, reduceMotion: reduceMotion)
            .moteAnimation(MoteMotion.quick, value: model.target, reduceMotion: reduceMotion)
        }
        .background(Theme.groupedBackground)
        .navigationTitle(embedded ? "review.title" : "comments.title")
        .navigationBarTitleDisplayMode(.inline)
        .toolbarBackground(AppTheme.background, for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
        .sheet(item: $selectedComment) { comment in
            CommentDetailSheet(comment: comment, model: model)
        }
        .alert("common.error", isPresented: Binding(
            get: { model.actionError != nil },
            set: { if !$0 { model.actionError = nil } }
        )) {
            Button("common.ok") { model.actionError = nil }
        } message: {
            Text(model.actionError ?? "")
        }
        .task {
            await model.loadIfNeeded(using: session.apiClient)
        }
    }

    private var targetRow: some View {
        HStack(spacing: 7) {
            ForEach(CommentTargetFilter.allCases) { target in
                AdminFilterPill(
                    title: target.title,
                    isSelected: model.target == target
                ) {
                    guard model.target != target else { return }
                    model.target = target
                    Task { await model.reload(using: session.apiClient) }
                }
            }
            Spacer(minLength: 0)
        }
    }

    private var statusRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 7) {
                ForEach(CommentFilter.allCases) { filter in
                    AdminFilterPill(
                        title: filter.title,
                        isSelected: model.filter == filter
                    ) {
                        guard model.filter != filter else { return }
                        model.filter = filter
                        Task { await model.reload(using: session.apiClient) }
                    }
                }
            }
            .padding(.vertical, 1)
        }
    }

    private var commentList: some View {
        List {
            if let errorMessage = model.errorMessage {
                AdminErrorCard(message: errorMessage) {
                    Task { await model.reload(using: session.apiClient) }
                }
                .listRowInsets(EdgeInsets(top: 6, leading: 16, bottom: 6, trailing: 16))
                .listRowSeparator(.hidden)
                .listRowBackground(Color.clear)
            }

            ForEach(model.comments) { comment in
                Button {
                    selectedComment = comment
                } label: {
                    CommentRow(comment: comment)
                        .contentShape(Rectangle())
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.985, pressedOpacity: 0.8))
                .opacity(model.mutatingCommentID == comment.id ? 0.55 : 1)
                .moteAnimation(MoteMotion.quick, value: model.mutatingCommentID == comment.id, reduceMotion: reduceMotion)
                .listRowInsets(EdgeInsets(top: 6, leading: 16, bottom: 6, trailing: 16))
                    .listRowSeparator(.hidden)
                    .listRowBackground(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Theme.card)
                    )
                    .swipeActions(edge: .trailing, allowsFullSwipe: false) {
                        Button(role: .destructive) {
                            Task { await model.delete(comment, using: session.apiClient) }
                        } label: {
                            Label("common.delete", systemImage: "trash")
                        }

                        if comment.status != "spam" {
                            Button {
                                Task { await model.updateStatus(comment, to: "spam", using: session.apiClient) }
                            } label: {
                                Label("common.spam", systemImage: "xmark.bin")
                            }
                            .tint(.gray)
                        }

                        if comment.status != "approved" {
                            Button {
                                Task { await model.updateStatus(comment, to: "approved", using: session.apiClient) }
                            } label: {
                                Label("comments.action.approve", systemImage: "checkmark")
                            }
                            .tint(Theme.success)
                        }
                    }
                    .contextMenu {
                        if comment.status != "approved" {
                            Button {
                                Task { await model.updateStatus(comment, to: "approved", using: session.apiClient) }
                            } label: {
                                Label("comments.action.approve", systemImage: "checkmark.circle")
                            }
                        }
                        if comment.status != "spam" {
                            Button {
                                Task { await model.updateStatus(comment, to: "spam", using: session.apiClient) }
                            } label: {
                                Label("comments.action.spam", systemImage: "xmark.bin")
                            }
                        }
                        if comment.status != "rejected" {
                            Button {
                                Task { await model.updateStatus(comment, to: "rejected", using: session.apiClient) }
                            } label: {
                                Label("comments.action.reject", systemImage: "hand.raised")
                            }
                        }
                        Divider()
                        Button(role: .destructive) {
                            Task { await model.delete(comment, using: session.apiClient) }
                        } label: {
                            Label("common.delete", systemImage: "trash")
                        }
                    }
            }

            if model.canLoadMore {
                AdminLoadMoreButton(isLoading: model.isLoadingMore) {
                    Task { await model.loadMore(using: session.apiClient) }
                }
                .padding(.vertical, 4)
                .listRowInsets(EdgeInsets(top: 2, leading: 16, bottom: 12, trailing: 16))
                .listRowSeparator(.hidden)
                .listRowBackground(Color.clear)
            }
        }
        .listStyle(.plain)
        .scrollContentBackground(.hidden)
        .background(Theme.groupedBackground)
        .refreshable {
            await model.reload(using: session.apiClient)
        }
    }
}

private struct CommentRow: View {
    let comment: Comment

    var body: some View {
        VStack(alignment: .leading, spacing: 7) {
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text(comment.name)
                    .font(.system(.subheadline, weight: .semibold))
                    .lineLimit(1)
                if comment.isOwner {
                    MoteOwnerBadge()
                }
                if let email = comment.email, !email.isEmpty {
                    Text(email)
                        .font(.caption)
                        .foregroundStyle(AppTheme.textSecondary)
                        .lineLimit(1)
                }
                Spacer(minLength: 0)
                MoteStatusPill(
                    text: AdminCommentStatus.key(comment.status),
                    color: AdminCommentStatus.color(comment.status)
                )
            }

            Text(comment.content)
                .font(.system(.subheadline))
                .foregroundStyle(AppTheme.textPrimary)
                .lineLimit(6)
                .fixedSize(horizontal: false, vertical: true)

            HStack(spacing: 5) {
                Image(systemName: comment.isMoment ? "bolt.horizontal" : "doc.text")
                    .font(.system(size: 9, weight: .semibold))
                Text(commentTarget(comment))
                    .lineLimit(1)
                Spacer(minLength: 6)
                Text(comment.createdAt.adminDateText(time: true))
                    .lineLimit(1)
                Image(systemName: "chevron.right")
                    .font(.system(size: 8, weight: .bold))
            }
            .font(.caption2)
            .foregroundStyle(AppTheme.textSecondary)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 12)
    }

    private func commentTarget(_ comment: Comment) -> String {
        if comment.isMoment {
            if let preview = comment.momentPreview, !preview.isEmpty {
                return preview
            }
            return String(localized: "comments.moment")
        }
        return comment.postTitle ?? String(localized: "comments.unknownPost")
    }
}

private struct CommentDetailSheet: View {
    let comment: Comment
    @ObservedObject var model: CommentsViewModel
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss

    @State private var showDeleteConfirmation = false
    @State private var localError: String?

    private var isBusy: Bool { model.mutatingCommentID == comment.id }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    HStack(alignment: .top, spacing: 10) {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(comment.name)
                                .font(.system(.title3, weight: .bold))
                            if comment.isOwner {
                                MoteOwnerBadge()
                            }
                            if let email = comment.email, !email.isEmpty {
                                Text(email)
                                    .font(.footnote)
                                    .foregroundStyle(AppTheme.textSecondary)
                            }
                        }
                        Spacer(minLength: 8)
                        MoteStatusPill(
                            text: AdminCommentStatus.key(comment.status),
                            color: AdminCommentStatus.color(comment.status)
                        )
                    }

                    VStack(alignment: .leading, spacing: 10) {
                        Label {
                            Text(detailTarget(comment))
                        } icon: {
                            Image(systemName: comment.isMoment ? "bolt.horizontal" : "doc.text")
                        }
                        Label {
                            Text(comment.createdAt.adminDateText(time: true))
                        } icon: {
                            Image(systemName: "clock")
                        }
                        if let ip = comment.ip, !ip.isEmpty {
                            Label(ip, systemImage: "network")
                        }
                        if let agent = comment.userAgent, !agent.isEmpty {
                            Label {
                                Text(agent)
                                    .textSelection(.enabled)
                            } icon: {
                                Image(systemName: "desktopcomputer")
                            }
                        }
                    }
                    .font(.footnote)
                    .foregroundStyle(AppTheme.textSecondary)

                    VStack(alignment: .leading, spacing: 8) {
                        Text("comments.detail.content")
                            .font(.system(.caption, weight: .semibold))
                            .foregroundStyle(Theme.accent)
                        Text(comment.content)
                            .font(.system(.body))
                            .textSelection(.enabled)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .moteCard()

                    VStack(spacing: 9) {
                        if comment.status != "approved" {
                            actionButton(
                                title: "comments.action.approve",
                                icon: "checkmark.circle.fill",
                                tint: Theme.success
                            ) {
                                perform("approved")
                            }
                        }
                        if comment.status != "spam" {
                            actionButton(
                                title: "comments.action.spam",
                                icon: "xmark.bin.fill",
                                tint: AppTheme.textSecondary
                            ) {
                                perform("spam")
                            }
                        }
                        if comment.status != "rejected" {
                            actionButton(
                                title: "comments.action.reject",
                                icon: "hand.raised.fill",
                                tint: Theme.warning
                            ) {
                                perform("rejected")
                            }
                        }
                        actionButton(
                            title: "common.delete",
                            icon: "trash",
                            tint: Theme.warning,
                            role: .destructive
                        ) {
                            showDeleteConfirmation = true
                        }
                    }
                    .disabled(isBusy)
                    .opacity(isBusy ? 0.6 : 1)

                    if isBusy {
                        HStack(spacing: 8) {
                            ProgressView()
                                .controlSize(.small)
                            Text("common.saving")
                                .font(.footnote)
                                .foregroundStyle(AppTheme.textSecondary)
                        }
                        .frame(maxWidth: .infinity)
                    }
                }
                .padding(20)
            }
            .background(Theme.groupedBackground)
            .navigationTitle("comments.detail.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("common.close") { dismiss() }
                }
            }
            .confirmationDialog(
                "comments.deleteTitle",
                isPresented: $showDeleteConfirmation,
                titleVisibility: .visible
            ) {
                Button("common.delete", role: .destructive) {
                    Task {
                        if await model.delete(comment, using: session.apiClient) {
                            dismiss()
                        } else {
                            localError = model.actionError
                        }
                    }
                }
                Button("common.cancel", role: .cancel) {}
            } message: {
                Text("comments.deleteMessage")
            }
            .alert("common.error", isPresented: Binding(
                get: { localError != nil },
                set: { if !$0 { localError = nil } }
            )) {
                Button("common.ok") { localError = nil }
            } message: {
                Text(localError ?? "")
            }
        }
    }

    private func detailTarget(_ comment: Comment) -> String {
        if comment.isMoment {
            if let preview = comment.momentPreview, !preview.isEmpty {
                return preview
            }
            return String(localized: "comments.moment")
        }
        return comment.postTitle ?? String(localized: "comments.unknownPost")
    }

    private func perform(_ status: String) {
        Task {
            if await model.updateStatus(comment, to: status, using: session.apiClient) {
                dismiss()
            } else {
                localError = model.actionError
            }
        }
    }

    private func actionButton(
        title: LocalizedStringKey,
        icon: String,
        tint: Color,
        role: ButtonRole? = nil,
        action: @escaping () -> Void
    ) -> some View {
        Button(role: role, action: action) {
            Label(title, systemImage: icon)
                .font(.system(.subheadline, weight: .semibold))
                .foregroundStyle(tint)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 14)
                .padding(.vertical, 12)
                .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 11, style: .continuous))
        }
        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.98, pressedOpacity: 0.82))
    }
}
