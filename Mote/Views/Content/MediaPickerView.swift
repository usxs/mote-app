import SwiftUI

@MainActor
final class MediaPickerViewModel: ObservableObject {
    @Published var items: [MediaItem] = []
    @Published var query = ""
    @Published var isLoading = false
    @Published var isLoadingMore = false
    @Published var errorMessage: String?

    private var page = 1
    private var totalPages = 1
    private var hasLoaded = false

    var canLoadMore: Bool { page < totalPages }

    func load(using client: APIClient, reset: Bool = false) async {
        if reset {
            page = 1
            totalPages = 1
            hasLoaded = false
            items = []
        }
        guard !isLoading else { return }
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }

        do {
            let result = try await client.media(page: page, query: query)
            if reset {
                items = result.items
            } else {
                items.append(contentsOf: result.items)
            }
            if let pagination = result.pagination {
                totalPages = pagination.totalPages
                page = pagination.page + 1
            } else {
                totalPages = page
                page += 1
            }
            hasLoaded = true
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
    }

    func loadMore(using client: APIClient) async {
        guard canLoadMore, !isLoading, !isLoadingMore else { return }
        isLoadingMore = true
        defer { isLoadingMore = false }
        do {
            let result = try await client.media(page: page, query: query)
            items.append(contentsOf: result.items)
            if let pagination = result.pagination {
                totalPages = pagination.totalPages
                page = pagination.page + 1
            } else {
                totalPages = page
            }
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
    }
}

struct MediaPickerView: View {
    let onSelect: (MediaItem) -> Void

    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var model = MediaPickerViewModel()

    private let columns = [
        GridItem(.flexible(), spacing: 8),
        GridItem(.flexible(), spacing: 8),
        GridItem(.flexible(), spacing: 8)
    ]

    var body: some View {
        NavigationStack {
            Group {
                if model.isLoading && model.items.isEmpty {
                    ProgressView(String(localized: "media.loading"))
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .background(AppTheme.background)
                        .moteTransition(.opacity, reduceMotion: reduceMotion)
                } else if model.items.isEmpty {
                    ContentUnavailableView(
                        String(localized: "media.empty"),
                        systemImage: "photo.on.rectangle",
                        description: Text(String(localized: "media.empty.description"))
                    )
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(AppTheme.background)
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                } else {
                    ScrollView {
                        LazyVGrid(columns: columns, spacing: 8) {
                            ForEach(model.items) { item in
                                Button {
                                    onSelect(item)
                                    dismiss()
                                } label: {
                                    Color.clear
                                        .aspectRatio(1, contentMode: .fit)
                                        .overlay {
                                            AuthorizedAsyncImage(path: item.previewPath) {
                                                RoundedRectangle(cornerRadius: 10, style: .continuous)
                                                    .fill(AppTheme.raisedFill)
                                                    .overlay {
                                                        Image(systemName: "photo")
                                                            .foregroundStyle(AppTheme.textSecondary)
                                                    }
                                            }
                                            .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                                        }
                                }
                                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.96, pressedOpacity: 0.9))
                            }
                        }
                        .padding(16)

                        if model.canLoadMore {
                            Button {
                                guard let client = session.apiClient else { return }
                                Task { await model.loadMore(using: client) }
                            } label: {
                                if model.isLoadingMore {
                                    ProgressView()
                                } else {
                                    Text(String(localized: "common.loadMore"))
                                }
                            }
                            .buttonStyle(MoteSecondaryButtonStyle(fullWidth: true))
                            .padding(.horizontal, 16)
                            .padding(.bottom, 24)
                        }
                    }
                    .background(AppTheme.background)
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                }
            }
            .moteAnimation(MoteMotion.standard, value: model.isLoading, reduceMotion: reduceMotion)
            .moteAnimation(MoteMotion.standard, value: model.items.isEmpty, reduceMotion: reduceMotion)
            .searchable(text: $model.query, prompt: String(localized: "media.search.prompt"))
            .onSubmit(of: .search) {
                Task {
                    guard let client = session.apiClient else { return }
                    await model.load(using: client, reset: true)
                }
            }
            .navigationTitle(String(localized: "media.picker.title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(String(localized: "common.cancel")) { dismiss() }
                }
            }
            .toolbarBackground(AppTheme.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .alert(String(localized: "common.error"), isPresented: Binding(
                get: { model.errorMessage != nil },
                set: { if !$0 { model.errorMessage = nil } }
            )) {
                Button(String(localized: "common.ok")) { model.errorMessage = nil }
            } message: {
                Text(model.errorMessage ?? "")
            }
        }
        .task {
            guard let client = session.apiClient else { return }
            await model.load(using: client, reset: true)
        }
    }
}
