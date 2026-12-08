import PhotosUI
import SwiftUI
import UIKit

struct MediaLibraryView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @StateObject private var model = MediaLibraryViewModel()

    @State private var selectedPhoto: PhotosPickerItem?
    @State private var selectedMedia: MediaItem?

    private let columns = [
        GridItem(.flexible(), spacing: 8),
        GridItem(.flexible(), spacing: 8),
        GridItem(.flexible(), spacing: 8)
    ]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 14) {
                    if model.isUploading {
                        uploadBanner
                    }

                    if model.isLoading && model.items.isEmpty {
                        AdminLoadingCard()
                            .padding(.horizontal, 16)
                            .padding(.top, 8)
                    } else if model.items.isEmpty {
                        ContentUnavailableView {
                            Label("media.empty", systemImage: "photo.on.rectangle")
                        } description: {
                            Text("media.empty.description")
                        }
                        .frame(maxWidth: .infinity, minHeight: 320)
                    } else {
                        grid
                    }

                    if model.canLoadMore {
                        AdminLoadMoreButton(isLoading: model.isLoadingMore) {
                            Task { await model.loadMore(using: session.apiClient) }
                        }
                        .padding(.horizontal, 16)
                        .padding(.bottom, 20)
                    }
                }
                .padding(.top, 8)
            }
            .background(Theme.groupedBackground)
            .searchable(text: $model.query, prompt: "media.search.prompt")
            .onSubmit(of: .search) {
                Task { await model.load(using: session.apiClient, reset: true) }
            }
            .refreshable {
                await model.load(using: session.apiClient, reset: true)
            }
            .navigationTitle("media.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarBackground(AppTheme.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("common.close") { dismiss() }
                }
                ToolbarItemGroup(placement: .topBarTrailing) {
                    if model.isUploading {
                        ProgressView()
                            .controlSize(.small)
                            .tint(Theme.accent)
                    } else {
                        PhotosPicker(selection: $selectedPhoto, matching: .images) {
                            Image(systemName: "plus")
                        }
                        .buttonStyle(MoteIconButtonStyle())
                        .accessibilityLabel("media.upload")
                    }
                }
            }
            .onChange(of: selectedPhoto) { _, item in
                Task { await importPhoto(item) }
            }
            .sheet(item: $selectedMedia) { item in
                MediaDetailSheet(item: item, model: model) {
                    selectedMedia = nil
                }
            }
            .alert("common.error", isPresented: Binding(
                get: { model.errorMessage != nil },
                set: { if !$0 { model.errorMessage = nil } }
            )) {
                Button("common.ok") { model.errorMessage = nil }
            } message: {
                Text(model.errorMessage ?? "")
            }
            .task {
                await model.loadIfNeeded(using: session.apiClient)
            }
        }
    }

    private var grid: some View {
        LazyVGrid(columns: columns, spacing: 8) {
            ForEach(model.items) { item in
                Button {
                    selectedMedia = item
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
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                        }
                        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                        .contentShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                        .overlay(alignment: .bottomLeading) {
                            if model.deletingID == item.id {
                                ProgressView()
                                    .controlSize(.small)
                                    .padding(6)
                                    .background(.ultraThinMaterial, in: Circle())
                                    .padding(6)
                            }
                        }
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 16)
    }

    private var uploadBanner: some View {
        HStack(spacing: 9) {
            ProgressView()
                .controlSize(.small)
                .tint(Theme.accent)
            Text("media.uploading")
                .font(.footnote)
                .foregroundStyle(AppTheme.textSecondary)
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 11)
        .background(Theme.accentSoft, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
        .padding(.horizontal, 16)
    }

    private func importPhoto(_ item: PhotosPickerItem?) async {
        guard let item else { return }
        selectedPhoto = nil

        do {
            guard let data = try await item.loadTransferable(type: Data.self) else {
                model.errorMessage = String(localized: "image.error.invalid")
                return
            }
            let prepared = try ImageProcessor.prepare(data: data)
            _ = await model.upload(prepared, using: session.apiClient)
        } catch {
            model.errorMessage = error.localizedDescription
        }
    }
}

private struct MediaDetailSheet: View {
    let item: MediaItem
    @ObservedObject var model: MediaLibraryViewModel
    let onDeleted: () -> Void

    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss

    @State private var showDeleteConfirmation = false
    @State private var copiedMessage: String?

    private var absoluteURL: String {
        session.mediaURL(for: item.path)?.absoluteString ?? item.path
    }

    private var markdown: String {
        "![\(item.filename)](\(absoluteURL))"
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    AuthorizedAsyncImage(path: item.path, contentMode: .fit) {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(AppTheme.raisedFill)
                            .overlay {
                                Image(systemName: "photo")
                                    .font(.system(size: 28))
                                    .foregroundStyle(AppTheme.textSecondary)
                            }
                    }
                    .frame(maxWidth: .infinity)
                    .frame(maxHeight: 360)
                    .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .overlay {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .strokeBorder(Theme.separator.opacity(0.35), lineWidth: 0.5)
                    }

                    VStack(alignment: .leading, spacing: 10) {
                        Text(item.filename)
                            .font(.system(.headline, design: .rounded, weight: .semibold))
                            .textSelection(.enabled)

                        detailRow("doc", "media.detail.path", item.path)
                        detailRow("photo", "media.detail.dimensions", dimensions)
                        detailRow("externaldrive", "media.detail.size", sizeText)
                        detailRow("doc.text", "media.detail.mime", item.mime)
                        detailRow("clock", "media.detail.created", item.createdAt.adminDateText(time: true))
                    }
                    .moteCard()

                    VStack(spacing: 9) {
                        Button {
                            copy(absoluteURL, message: String(localized: "media.copied.link"))
                        } label: {
                            Label("media.copy.link", systemImage: "link")
                        }
                        .buttonStyle(MoteSecondaryButtonStyle(fullWidth: true))

                        Button {
                            copy(markdown, message: String(localized: "media.copied.markdown"))
                        } label: {
                            Label("media.copy.markdown", systemImage: "text.badge.plus")
                        }
                        .buttonStyle(MoteSecondaryButtonStyle(fullWidth: true))

                        Button(role: .destructive) {
                            showDeleteConfirmation = true
                        } label: {
                            Label("media.delete", systemImage: "trash")
                        }
                        .buttonStyle(MoteSecondaryButtonStyle(fullWidth: true, tint: Theme.warning))
                    }

                    if model.deletingID == item.id {
                        HStack(spacing: 8) {
                            ProgressView()
                                .controlSize(.small)
                            Text("common.deleting")
                                .font(.footnote)
                                .foregroundStyle(AppTheme.textSecondary)
                        }
                        .frame(maxWidth: .infinity)
                    }
                }
                .padding(20)
            }
            .background(Theme.groupedBackground)
            .navigationTitle("media.detail.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("common.close") { dismiss() }
                }
            }
            .confirmationDialog(
                "media.deleteTitle",
                isPresented: $showDeleteConfirmation,
                titleVisibility: .visible
            ) {
                Button("common.delete", role: .destructive) {
                    Task {
                        if await model.delete(item, using: session.apiClient) {
                            onDeleted()
                            dismiss()
                        }
                    }
                }
                Button("common.cancel", role: .cancel) {}
            } message: {
                Text("media.deleteMessage")
            }
            .alert("media.copied.title", isPresented: Binding(
                get: { copiedMessage != nil },
                set: { if !$0 { copiedMessage = nil } }
            )) {
                Button("common.ok") { copiedMessage = nil }
            } message: {
                Text(copiedMessage ?? "")
            }
        }
    }

    private var dimensions: String {
        guard let width = item.width, let height = item.height else {
            return String(localized: "common.notAvailable")
        }
        return "\(width) × \(height)"
    }

    private var sizeText: String {
        ByteCountFormatter.string(fromByteCount: item.size, countStyle: .file)
    }

    private func detailRow(_ icon: String, _ label: LocalizedStringKey, _ value: String) -> some View {
        HStack(alignment: .top, spacing: 9) {
            Image(systemName: icon)
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(Theme.accent)
                .frame(width: 16)
            Text(label)
                .font(.footnote)
                .foregroundStyle(AppTheme.textSecondary)
            Spacer(minLength: 12)
            Text(value)
                .font(.footnote)
                .foregroundStyle(AppTheme.textPrimary)
                .multilineTextAlignment(.trailing)
                .textSelection(.enabled)
        }
    }

    private func copy(_ value: String, message: String) {
        UIPasteboard.general.string = value
        copiedMessage = message
    }
}
