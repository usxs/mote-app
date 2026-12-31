import SwiftUI

struct RevisionsView: View {
    let target: Target
    let onRestored: () -> Void

    enum Target {
        case post(Int64)
        case page(Int64)
    }

    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @State private var revisions: [ContentRevision] = []
    @State private var isLoading = true
    @State private var errorMessage: String?
    @State private var selected: ContentRevision?
    @State private var restoringID: Int64?

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 12) {
                    if let errorMessage {
                        AdminErrorCard(message: errorMessage) {
                            Task { await load() }
                        }
                    }
                    Group {
                        if isLoading && revisions.isEmpty {
                            AdminLoadingCard()
                                .moteTransition(.opacity, reduceMotion: reduceMotion)
                        } else if revisions.isEmpty {
                            AdminEmptyCard(
                                icon: "clock.arrow.circlepath",
                                title: "revisions.empty",
                                message: "revisions.emptyHint"
                            )
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                        } else {
                            VStack(spacing: 0) {
                            ForEach(Array(revisions.enumerated()), id: \.element.id) { index, revision in
                                Button {
                                    selected = revision
                                } label: {
                                    HStack(spacing: 10) {
                                        Image(systemName: "clock.arrow.circlepath")
                                            .font(.system(size: 13, weight: .semibold))
                                            .foregroundStyle(Theme.accent)
                                        VStack(alignment: .leading, spacing: 3) {
                                            Text(revision.title.isEmpty ? String(localized: "revisions.untitled") : revision.title)
                                                .font(.system(.subheadline, weight: .semibold))
                                                .foregroundStyle(AppTheme.textPrimary)
                                                .lineLimit(1)
                                            Text(revision.createdAt.adminDateText(time: true))
                                                .font(.caption)
                                                .foregroundStyle(AppTheme.textSecondary)
                                        }
                                        Spacer(minLength: 8)
                                        Image(systemName: "chevron.right")
                                            .font(.system(size: 11, weight: .semibold))
                                            .foregroundStyle(AppTheme.textSecondary.opacity(0.6))
                                    }
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 11)
                                    .contentShape(Rectangle())
                                }
                                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.99, pressedOpacity: 0.75))
                                if index < revisions.count - 1 {
                                    Divider().overlay(Theme.separator.opacity(0.65)).padding(.leading, 12)
                                }
                            }
                        }
                            .moteCard(padding: 4)
                            .padding(.horizontal, 16)
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                        }
                    }
                    .moteAnimation(MoteMotion.standard, value: isLoading, reduceMotion: reduceMotion)
                    .moteAnimation(MoteMotion.standard, value: revisions.isEmpty, reduceMotion: reduceMotion)
                }
                .padding(.top, 10)
                .padding(.bottom, 30)
            }
            .background(Theme.groupedBackground)
            .navigationTitle("revisions.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("common.close") { dismiss() }
                }
            }
            .task { await load() }
            .sheet(item: $selected) { revision in
                RevisionDetailSheet(revisionID: revision.id) {
                    onRestored()
                    dismiss()
                }
                .environmentObject(session)
            }
        }
    }

    private func load() async {
        guard let client = session.apiClient else {
            isLoading = false
            return
        }
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }
        do {
            switch target {
            case .post(let id): revisions = try await client.postRevisions(id: id)
            case .page(let id): revisions = try await client.pageRevisions(id: id)
            }
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}

private struct RevisionDetailSheet: View {
    let revisionID: Int64
    let onRestored: () -> Void

    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss

    @State private var detail: ContentRevisionDetail?
    @State private var isLoading = true
    @State private var isRestoring = false
    @State private var errorMessage: String?
    @State private var showConfirm = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    if isLoading && detail == nil {
                        AdminLoadingCard()
                    } else if let detail {
                        VStack(alignment: .leading, spacing: 8) {
                            Text(detail.title.isEmpty ? String(localized: "revisions.untitled") : detail.title)
                                .font(.system(.title3, weight: .bold))
                            HStack(spacing: 6) {
                                if let status = detail.data.status {
                                    MoteStatusPill(
                                        text: AdminContentStatus.key(status),
                                        color: AdminContentStatus.color(status)
                                    )
                                }
                                Text(detail.createdAt.adminDateText(time: true))
                                    .font(.caption)
                                    .foregroundStyle(AppTheme.textSecondary)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .moteCard()

                        if let excerpt = detail.data.excerpt, !excerpt.isEmpty {
                            VStack(alignment: .leading, spacing: 5) {
                                Text("revisions.excerpt")
                                    .font(.caption.weight(.semibold))
                                    .foregroundStyle(AppTheme.textSecondary)
                                Text(excerpt)
                                    .font(.footnote)
                                    .foregroundStyle(AppTheme.textPrimary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .moteCard()
                        }

                        VStack(alignment: .leading, spacing: 5) {
                            Text("revisions.content")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(AppTheme.textSecondary)
                            Text(detail.data.content?.isEmpty == false ? detail.data.content! : String(localized: "revisions.emptyContent"))
                                .font(.system(.footnote, design: .monospaced))
                                .foregroundStyle(AppTheme.textPrimary)
                                .textSelection(.enabled)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .moteCard()

                        Button {
                            showConfirm = true
                        } label: {
                            HStack {
                                if isRestoring {
                                    ProgressView().controlSize(.small).tint(AppTheme.onAccent)
                                }
                                Text("revisions.restore")
                            }
                        }
                        .buttonStyle(MotePrimaryButtonStyle(fullWidth: true))
                        .disabled(isRestoring)
                    }
                    if let errorMessage {
                        Text(errorMessage)
                            .font(.footnote)
                            .foregroundStyle(Theme.warning)
                    }
                }
                .padding(16)
            }
            .background(Theme.groupedBackground)
            .navigationTitle("revisions.detailTitle")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("common.close") { dismiss() }
                }
            }
            .task { await load() }
            .confirmationDialog("revisions.restoreTitle", isPresented: $showConfirm, titleVisibility: .visible) {
                Button("revisions.restore", role: .destructive) {
                    Task { await restore() }
                }
                Button("common.cancel", role: .cancel) {}
            } message: {
                Text("revisions.restoreMessage")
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
            detail = try await client.revision(id: revisionID)
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func restore() async {
        guard let client = session.apiClient, !isRestoring else { return }
        isRestoring = true
        errorMessage = nil
        defer { isRestoring = false }
        do {
            _ = try await client.restoreRevision(id: revisionID)
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
            onRestored()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
