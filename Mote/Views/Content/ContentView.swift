import SwiftUI

struct ContentView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var model = ContentViewModel()
    @State private var editorRoute: ContentEditorRoute?
    @State private var showRecycle = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 12) {
                    searchField
                    statusRow
                    filterMenus

                    if let errorMessage = model.errorMessage {
                        AdminErrorCard(message: errorMessage) {
                            Task { await model.reload(using: session.apiClient) }
                        }
                    }

                    Group {
                        if model.isLoading && model.posts.isEmpty {
                            AdminLoadingCard()
                                .moteTransition(.opacity, reduceMotion: reduceMotion)
                        } else if model.posts.isEmpty {
                            AdminEmptyCard(
                                icon: "doc.text.magnifyingglass",
                                title: model.hasActiveFilters ? "content.noMatches" : "content.empty",
                                message: model.hasActiveFilters ? "content.noMatchesHint" : "content.emptyHint"
                            )
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                        } else {
                            postList
                                .moteTransition(.opacity, reduceMotion: reduceMotion)
                            if model.canLoadMore {
                                AdminLoadMoreButton(isLoading: model.isLoadingMore) {
                                    Task { await model.loadMore(using: session.apiClient) }
                                }
                                .moteTransition(.opacity, reduceMotion: reduceMotion)
                            }
                        }
                    }
                    .moteAnimation(MoteMotion.standard, value: model.isLoading, reduceMotion: reduceMotion)
                    .moteAnimation(MoteMotion.standard, value: model.posts.isEmpty, reduceMotion: reduceMotion)
                    .moteAnimation(MoteMotion.standard, value: model.hasActiveFilters, reduceMotion: reduceMotion)
                }
                .padding(.horizontal, 16)
                .padding(.top, 12)
                .padding(.bottom, 92)
            }
            .scrollDismissesKeyboard(.interactively)
            .background(Theme.groupedBackground)
            .navigationTitle("content.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button {
                        showRecycle = true
                    } label: {
                        Image(systemName: "trash")
                    }
                    .buttonStyle(MotePressableButtonStyle(pressedScale: 0.9, pressedOpacity: 0.6))
                    .accessibilityLabel(Text("recycle.title"))
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        editorRoute = .new
                    } label: {
                        Image(systemName: "plus")
                    }
                    .buttonStyle(MotePressableButtonStyle(pressedScale: 0.9, pressedOpacity: 0.6))
                    .accessibilityLabel(Text("content.newPost"))
                }
            }
            .sheet(item: $editorRoute) { route in
                PostEditorView(postID: route.postID) {
                    Task { await model.reload(using: session.apiClient) }
                }
                .environmentObject(session)
            }
            .sheet(isPresented: $showRecycle) {
                RecycleBinView()
                    .environmentObject(session)
            }
            .onReceive(NotificationCenter.default.publisher(for: .moteAdminDataChanged)) { _ in
                Task { await model.reload(using: session.apiClient) }
            }
            .refreshable {
                await model.reload(using: session.apiClient)
            }
            .task {
                await model.loadIfNeeded(using: session.apiClient)
            }
        }
    }

    private var searchField: some View {
        HStack(spacing: 9) {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(AppTheme.textSecondary)
            TextField("content.search", text: $model.query)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .submitLabel(.search)
                .onSubmit {
                    Task { await model.reload(using: session.apiClient) }
                }
            if !model.query.isEmpty {
                Button {
                    model.query = ""
                    Task { await model.reload(using: session.apiClient) }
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

    private var statusRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 7) {
                ForEach(PostStatusFilter.allCases) { filter in
                    AdminFilterPill(
                        title: filter.title,
                        isSelected: model.statusFilter == filter
                    ) {
                        guard model.statusFilter != filter else { return }
                        model.statusFilter = filter
                        Task { await model.reload(using: session.apiClient) }
                    }
                }
            }
            .padding(.vertical, 1)
        }
    }

    private var filterMenus: some View {
        HStack(spacing: 8) {
            Menu {
                Button {
                    setCategory(nil)
                } label: {
                    menuChoice("common.all", selected: model.categorySlug == nil)
                }
                ForEach(model.categories) { category in
                    Button {
                        setCategory(category.slug)
                    } label: {
                        menuChoice(category.name, selected: model.categorySlug == category.slug)
                    }
                }
            } label: {
                menuLabel(
                    model.selectedCategoryName ?? String(localized: "content.category"),
                    icon: "folder",
                    active: model.categorySlug != nil
                )
            }

            Menu {
                Button {
                    setTag(nil)
                } label: {
                    menuChoice("common.all", selected: model.tagSlug == nil)
                }
                ForEach(model.tags) { tag in
                    Button {
                        setTag(tag.slug)
                    } label: {
                        menuChoice(tag.name, selected: model.tagSlug == tag.slug)
                    }
                }
            } label: {
                menuLabel(
                    model.selectedTagName ?? String(localized: "content.tag"),
                    icon: "number",
                    active: model.tagSlug != nil
                )
            }

            if model.hasActiveFilters {
                Button("common.clear") {
                    Task { await model.resetFilters(using: session.apiClient) }
                }
                .font(.caption.weight(.semibold))
                .foregroundStyle(Theme.accent)
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.94, pressedOpacity: 0.65))
                .moteTransition(.opacity, reduceMotion: reduceMotion)
            }

            Spacer(minLength: 0)
        }
        .menuOrder(.fixed)
        .moteAnimation(MoteMotion.quick, value: model.hasActiveFilters, reduceMotion: reduceMotion)
    }

    private func menuChoice(_ title: String, selected: Bool) -> some View {
        HStack {
            Text(title)
            if selected {
                Image(systemName: "checkmark")
            }
        }
    }

    private func menuLabel(_ title: String, icon: String, active: Bool) -> some View {
        HStack(spacing: 5) {
            Image(systemName: icon)
                .font(.system(size: 11, weight: .semibold))
            Text(title)
                .lineLimit(1)
            Image(systemName: "chevron.down")
                .font(.system(size: 9, weight: .bold))
        }
        .font(.system(size: 12, weight: .semibold))
        .foregroundStyle(active ? Theme.accentDeep : AppTheme.textSecondary)
        .padding(.horizontal, 10)
        .padding(.vertical, 7)
        .background(active ? Theme.accentSoft : Theme.raisedFill, in: Capsule())
        .animation(reduceMotion ? nil : MoteMotion.quick, value: active)
    }

    private var postList: some View {
        VStack(spacing: 0) {
            ForEach(Array(model.posts.enumerated()), id: \.element.id) { index, post in
                Button {
                    editorRoute = .edit(post.id)
                } label: {
                    ContentPostRow(post: post, categoryName: model.categories.first(where: { $0.id == post.categoryId })?.name)
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.99, pressedOpacity: 0.72))
                if index < model.posts.count - 1 {
                    Divider()
                        .overlay(Theme.separator.opacity(0.65))
                        .padding(.leading, 2)
                }
            }
        }
        .moteCard(padding: 4)
    }

    private func setCategory(_ slug: String?) {
        model.categorySlug = slug
        Task { await model.reload(using: session.apiClient) }
    }

    private func setTag(_ slug: String?) {
        model.tagSlug = slug
        Task { await model.reload(using: session.apiClient) }
    }
}

private enum ContentEditorRoute: Identifiable {
    case new
    case edit(Int64)

    var id: String {
        switch self {
        case .new: return "new"
        case .edit(let id): return "edit-\(id)"
        }
    }

    var postID: Int64? {
        if case .edit(let id) = self { return id }
        return nil
    }
}

private struct ContentPostRow: View {
    let post: PostSummary
    let categoryName: String?

    var body: some View {
        VStack(alignment: .leading, spacing: 7) {
            HStack(alignment: .top, spacing: 8) {
                Text(post.title)
                    .font(.system(.subheadline, weight: .semibold))
                    .foregroundStyle(AppTheme.textPrimary)
                    .lineLimit(2)
                    .frame(maxWidth: .infinity, alignment: .leading)

                MoteStatusPill(
                    text: AdminContentStatus.key(post.status),
                    color: AdminContentStatus.color(post.status)
                )
            }

            HStack(spacing: 6) {
                Text(categoryName ?? String(localized: "content.uncategorized"))
                Text("·")
                Text(dateText)
                if !post.tags.isEmpty {
                    Text("·")
                    Text(post.tags.map(\.name).joined(separator: " / "))
                        .lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            .font(.caption)
            .foregroundStyle(AppTheme.textSecondary)

        }
        .padding(.horizontal, 10)
        .padding(.vertical, 12)
    }

    private var dateText: String {
        if post.status == "draft" {
            return post.updatedAt.adminDateText()
        }
        return post.publishedAt.adminDateText()
    }
}
