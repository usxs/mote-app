import PhotosUI
import SwiftUI
import UIKit

struct MediaLibraryView: View {
    var embedded: Bool = false

    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var model = MediaLibraryViewModel()

    @State private var selectedPhoto: PhotosPickerItem?
    @State private var selectedMedia: MediaItem?
    @State private var showMoveSheet = false
    @State private var showGroupsSheet = false
    @State private var showBatchDelete = false

    private let columns = [
        GridItem(.flexible(), spacing: 8),
        GridItem(.flexible(), spacing: 8),
        GridItem(.flexible(), spacing: 8)
    ]

    var body: some View {
        if embedded {
            libraryBody
        } else {
            NavigationStack {
                libraryBody
            }
        }
    }

    private var libraryBody: some View {
        ScrollView {
            VStack(spacing: 12) {
                groupStrip

                if model.isUploading {
                    uploadBanner
                        .moteTransition(.move(edge: .top).combined(with: .opacity), reduceMotion: reduceMotion)
                }

                Group {
                    if model.isLoading && model.items.isEmpty {
                        AdminLoadingCard()
                            .padding(.horizontal, 16)
                            .padding(.top, 8)
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                    } else if model.items.isEmpty {
                        ContentUnavailableView {
                            Label("media.empty", systemImage: "photo.on.rectangle")
                        } description: {
                            Text("media.empty.description")
                        }
                        .frame(maxWidth: .infinity, minHeight: 260)
                        .moteTransition(.opacity, reduceMotion: reduceMotion)
                    } else {
                        grid
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                    }
                }
                .moteAnimation(MoteMotion.standard, value: model.isLoading, reduceMotion: reduceMotion)
                .moteAnimation(MoteMotion.standard, value: model.items.isEmpty, reduceMotion: reduceMotion)

                if model.canLoadMore {
                    AdminLoadMoreButton(isLoading: model.isLoadingMore) {
                        Task { await model.loadMore(using: session.apiClient) }
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 20)
                }
            }
            .padding(.top, 8)
            .padding(.bottom, model.selectionMode ? 84 : 0)
            .moteAnimation(MoteMotion.standard, value: model.isUploading, reduceMotion: reduceMotion)
            .moteAnimation(MoteMotion.quick, value: model.selectionMode, reduceMotion: reduceMotion)
        }
        .background(Theme.groupedBackground)
        .safeAreaInset(edge: .bottom) {
            if model.selectionMode {
                selectionBar
                    .moteTransition(.move(edge: .bottom).combined(with: .opacity), reduceMotion: reduceMotion)
            }
        }
        .searchable(text: $model.query, prompt: "media.search.prompt")
        .onSubmit(of: .search) {
            Task { await model.load(using: session.apiClient, reset: true) }
        }
        .refreshable {
            await model.loadGroups(using: session.apiClient)
            await model.load(using: session.apiClient, reset: true)
        }
        .navigationTitle("media.title")
        .navigationBarTitleDisplayMode(.inline)
        .toolbarBackground(AppTheme.background, for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
        .toolbar {
            if !embedded {
                ToolbarItem(placement: .topBarLeading) {
                    Button("common.close") { dismiss() }
                }
            }
            ToolbarItemGroup(placement: .topBarTrailing) {
                if !model.items.isEmpty {
                    Button(model.selectionMode ? "common.cancel" : "media.select") {
                        model.toggleSelectionMode()
                    }
                }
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
        .sheet(isPresented: $showMoveSheet) {
            MediaGroupPickerSheet(
                title: "media.move.title",
                groups: model.groups,
                currentGroupID: nil
            ) { groupID in
                showMoveSheet = false
                Task { _ = await model.moveSelected(to: groupID, using: session.apiClient) }
            }
            .presentationDetents([.medium])
        }
        .sheet(isPresented: $showGroupsSheet) {
            MediaGroupsSheet(model: model)
                .environmentObject(session)
        }
        .confirmationDialog(
            "media.batchDelete.title",
            isPresented: $showBatchDelete,
            titleVisibility: .visible
        ) {
            Button("common.delete", role: .destructive) {
                Task { await model.deleteSelected(using: session.apiClient) }
            }
            Button("common.cancel", role: .cancel) {}
        } message: {
            Text("media.batchDelete.message \(model.selectedIDs.count)")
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

    private var groupStrip: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 7) {
                groupPill(title: "media.group.all", selected: model.selectedGroupID == nil) {
                    Task { await model.selectGroup(nil, using: session.apiClient) }
                }
                ForEach(model.groups) { group in
                    groupPill(
                        title: "\(group.name) \(group.count)",
                        selected: model.selectedGroupID == group.id
                    ) {
                        Task { await model.selectGroup(group.id, using: session.apiClient) }
                    }
                }
                Button {
                    showGroupsSheet = true
                } label: {
                    Image(systemName: "folder.badge.gearshape")
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundStyle(AppTheme.textSecondary)
                        .frame(width: 30, height: 30)
                        .background(Theme.raisedFill, in: Circle())
                }
                .contentShape(Circle())
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.9, pressedOpacity: 0.65))
                .accessibilityLabel("media.groups.manage")
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 1)
        }
    }

    private func groupPill(title: LocalizedStringKey, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(selected ? Theme.accentDeep : AppTheme.textSecondary)
                .padding(.horizontal, 11)
                .padding(.vertical, 7)
                .background(selected ? Theme.accentSoft : Theme.raisedFill, in: Capsule())
                .contentShape(Capsule())
                .animation(reduceMotion ? nil : MoteMotion.quick, value: selected)
        }
        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.95, pressedOpacity: 0.85))
    }

    private var grid: some View {
        LazyVGrid(columns: columns, spacing: 8) {
            ForEach(model.items) { item in
                let isSelected = model.selectedIDs.contains(item.id)
                Button {
                    if model.selectionMode {
                        model.toggleSelection(item.id)
                    } else {
                        selectedMedia = item
                    }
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
                        .overlay {
                            RoundedRectangle(cornerRadius: 10, style: .continuous)
                                .strokeBorder(Theme.accent, lineWidth: isSelected ? 2.5 : 0)
                        }
                        .overlay(alignment: .topTrailing) {
                            if model.selectionMode {
                                Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                                    .font(.system(size: 19, weight: .semibold))
                                    .foregroundStyle(isSelected ? Theme.accent : .white)
                                    .padding(6)
                                    .moteTransition(.scale(scale: 0.6).combined(with: .opacity), reduceMotion: reduceMotion)
                            }
                        }
                        .overlay(alignment: .bottomLeading) {
                            if model.deletingID == item.id {
                                ProgressView()
                                    .controlSize(.small)
                                    .padding(6)
                                    .background(.ultraThinMaterial, in: Circle())
                                    .padding(6)
                                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                            }
                        }
                        .moteAnimation(MoteMotion.quick, value: isSelected, reduceMotion: reduceMotion)
                        .moteAnimation(MoteMotion.quick, value: model.selectionMode, reduceMotion: reduceMotion)
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.97, pressedOpacity: 0.9))
            }
        }
        .padding(.horizontal, 16)
    }

    private var selectionBar: some View {
        HStack(spacing: 10) {
            Button {
                model.selectAllVisible()
            } label: {
                Text(model.selectedIDs.count == model.items.count ? "common.clear" : "common.selectAll")
                    .font(.footnote.weight(.semibold))
                    .contentShape(Rectangle())
            }
            .buttonStyle(MotePressableButtonStyle(pressedScale: 0.94, pressedOpacity: 0.65))
            .foregroundStyle(Theme.accentDeep)

            Text("media.selectedCount \(model.selectedIDs.count)")
                .font(.footnote)
                .foregroundStyle(AppTheme.textSecondary)

            Spacer(minLength: 0)

            Button {
                showMoveSheet = true
            } label: {
                Label("media.move", systemImage: "folder")
                    .font(.footnote.weight(.semibold))
            }
            .buttonStyle(.bordered)
            .tint(Theme.accent)
            .disabled(model.selectedIDs.isEmpty || model.isWorking)

            Button(role: .destructive) {
                showBatchDelete = true
            } label: {
                Label("common.delete", systemImage: "trash")
                    .font(.footnote.weight(.semibold))
            }
            .buttonStyle(.bordered)
            .tint(Theme.warning)
            .disabled(model.selectedIDs.isEmpty || model.isWorking)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .background(.bar)
        .overlay(alignment: .top) {
            Divider().overlay(Theme.separator.opacity(0.5))
        }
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

    @State private var alt = ""
    @State private var showDeleteConfirmation = false
    @State private var copiedMessage: String?
    @State private var isSaving = false
    @State private var isMoving = false

    private var currentItem: MediaItem {
        model.items.first(where: { $0.id == item.id }) ?? item
    }

    private var absoluteURL: String {
        session.mediaURL(for: currentItem.path)?.absoluteString ?? currentItem.path
    }

    private var markdown: String {
        let text = currentItem.altText.isEmpty ? currentItem.filename : currentItem.altText
        return "![\(text)](\(absoluteURL))"
    }

    private var currentGroupName: String {
        model.groups.first(where: { $0.id == currentItem.groupId })?.name
            ?? String(localized: "media.group.default")
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    AuthorizedAsyncImage(path: currentItem.path, contentMode: .fit) {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(AppTheme.raisedFill)
                            .overlay {
                                Image(systemName: "photo")
                                    .font(.system(size: 28))
                                    .foregroundStyle(AppTheme.textSecondary)
                            }
                    }
                    .frame(maxWidth: .infinity)
                    .frame(maxHeight: 320)
                    .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .overlay {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .strokeBorder(Theme.separator.opacity(0.35), lineWidth: 0.5)
                    }

                    VStack(alignment: .leading, spacing: 12) {
                        Text(currentItem.filename)
                            .font(.system(.headline, weight: .semibold))
                            .textSelection(.enabled)

                        VStack(alignment: .leading, spacing: 6) {
                            Text("media.alt.label")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(AppTheme.textSecondary)
                            HStack(spacing: 8) {
                                TextField("media.alt.placeholder", text: $alt, axis: .vertical)
                                    .lineLimit(1...3)
                                    .textFieldStyle(.plain)
                                    .padding(.horizontal, 11)
                                    .padding(.vertical, 8)
                                    .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                                Button {
                                    Task { await saveAlt() }
                                } label: {
                                    if isSaving {
                                        ProgressView().controlSize(.small)
                                    } else {
                                        Text("common.save")
                                    }
                                }
                                .buttonStyle(.borderedProminent)
                                .tint(Theme.accent)
                                .disabled(isSaving || alt == currentItem.altText)
                            }
                        }

                        HStack(spacing: 8) {
                            Text("media.detail.group")
                                .font(.footnote)
                                .foregroundStyle(AppTheme.textSecondary)
                            Spacer(minLength: 8)
                            Menu {
                                ForEach(model.groups) { group in
                                    Button {
                                        Task { await move(to: group.id) }
                                    } label: {
                                        if group.id == currentItem.groupId {
                                            Label(group.name, systemImage: "checkmark")
                                        } else {
                                            Text(group.name)
                                        }
                                    }
                                }
                            } label: {
                                HStack(spacing: 4) {
                                    if isMoving {
                                        ProgressView().controlSize(.small)
                                    }
                                    Text(currentGroupName)
                                    Image(systemName: "chevron.up.chevron.down")
                                        .font(.system(size: 9, weight: .bold))
                                }
                                .font(.footnote.weight(.semibold))
                                .foregroundStyle(Theme.accentDeep)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 5)
                                .background(Theme.accentSoft, in: Capsule())
                            }
                            .disabled(isMoving || model.isWorking)
                        }

                        detailRow("doc", "media.detail.path", currentItem.path)
                        detailRow("photo", "media.detail.dimensions", dimensions)
                        detailRow("externaldrive", "media.detail.size", sizeText)
                        detailRow("doc.text", "media.detail.mime", currentItem.mime)
                        detailRow("clock", "media.detail.created", currentItem.createdAt.adminDateText(time: true))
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
            .onAppear {
                alt = item.altText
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

    private func saveAlt() async {
        isSaving = true
        defer { isSaving = false }
        if await model.updateAlt(item, alt: alt, using: session.apiClient) != nil {
            copiedMessage = String(localized: "media.alt.saved")
        }
    }

    private func move(to groupID: Int64) async {
        isMoving = true
        defer { isMoving = false }
        _ = await model.move(ids: [item.id], to: groupID, using: session.apiClient)
    }

    private var dimensions: String {
        guard let width = currentItem.width, let height = currentItem.height else {
            return String(localized: "common.notAvailable")
        }
        return "\(width) × \(height)"
    }

    private var sizeText: String {
        ByteCountFormatter.string(fromByteCount: currentItem.size, countStyle: .file)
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

struct MediaGroupPickerSheet: View {
    let title: LocalizedStringKey
    let groups: [MediaGroup]
    let currentGroupID: Int64?
    let onPick: (Int64) -> Void

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                ForEach(groups) { group in
                    Button {
                        onPick(group.id)
                    } label: {
                        HStack {
                            Image(systemName: "folder")
                                .foregroundStyle(Theme.accent)
                            Text(group.name)
                                .foregroundStyle(AppTheme.textPrimary)
                            Spacer()
                            if group.id == currentGroupID {
                                Image(systemName: "checkmark")
                                    .foregroundStyle(Theme.accent)
                            }
                        }
                    }
                }
            }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("common.cancel") { dismiss() }
                }
            }
        }
    }
}

private struct MediaGroupsSheet: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @ObservedObject var model: MediaLibraryViewModel

    @State private var newName = ""
    @State private var renaming: MediaGroup?
    @State private var renameText = ""
    @State private var deleteTarget: MediaGroup?

    var body: some View {
        NavigationStack {
            List {
                Section {
                    HStack(spacing: 8) {
                        TextField("media.groups.namePlaceholder", text: $newName)
                            .textFieldStyle(.plain)
                            .padding(.horizontal, 11)
                            .padding(.vertical, 8)
                            .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                        Button("common.add") {
                            let name = newName.trimmingCharacters(in: .whitespacesAndNewlines)
                            guard !name.isEmpty else { return }
                            Task {
                                if await model.createGroup(name: name, using: session.apiClient) {
                                    newName = ""
                                }
                            }
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(Theme.accent)
                        .disabled(newName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || model.isWorking)
                    }
                } footer: {
                    Text("media.groups.footer")
                }

                Section("media.groups.title") {
                    ForEach(model.groups) { group in
                        HStack(spacing: 10) {
                            Image(systemName: group.isDefault ? "folder.fill" : "folder")
                                .foregroundStyle(Theme.accent)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(group.name)
                                    .font(.footnote.weight(.semibold))
                                Text("media.groups.count \(group.count)")
                                    .font(.caption2)
                                    .foregroundStyle(AppTheme.textSecondary)
                            }
                            Spacer(minLength: 8)
                            Menu {
                                Button {
                                    renaming = group
                                    renameText = group.name
                                } label: {
                                    Label("common.rename", systemImage: "pencil")
                                }
                                if !group.isDefault {
                                    Button(role: .destructive) {
                                        deleteTarget = group
                                    } label: {
                                        Label("common.delete", systemImage: "trash")
                                    }
                                }
                            } label: {
                                Image(systemName: "ellipsis")
                                    .font(.system(size: 14, weight: .semibold))
                                    .foregroundStyle(AppTheme.textSecondary)
                                    .frame(width: 30, height: 30)
                            }
                        }
                    }
                }
            }
            .navigationTitle("media.groups.manage")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("common.close") { dismiss() }
                }
            }
            .alert("media.groups.renameTitle", isPresented: Binding(
                get: { renaming != nil },
                set: { if !$0 { renaming = nil } }
            )) {
                TextField("media.groups.namePlaceholder", text: $renameText)
                Button("common.save") {
                    guard let group = renaming else { return }
                    let name = renameText.trimmingCharacters(in: .whitespacesAndNewlines)
                    renaming = nil
                    guard !name.isEmpty else { return }
                    Task { _ = await model.renameGroup(group, name: name, using: session.apiClient) }
                }
                Button("common.cancel", role: .cancel) { renaming = nil }
            }
            .confirmationDialog(
                "media.groups.deleteTitle",
                isPresented: Binding(
                    get: { deleteTarget != nil },
                    set: { if !$0 { deleteTarget = nil } }
                ),
                titleVisibility: .visible
            ) {
                Button("common.delete", role: .destructive) {
                    guard let group = deleteTarget else { return }
                    deleteTarget = nil
                    Task { _ = await model.deleteGroup(group, using: session.apiClient) }
                }
                Button("common.cancel", role: .cancel) { deleteTarget = nil }
            } message: {
                Text("media.groups.deleteMessage")
            }
            .alert("common.error", isPresented: Binding(
                get: { model.errorMessage != nil },
                set: { if !$0 { model.errorMessage = nil } }
            )) {
                Button("common.ok") { model.errorMessage = nil }
            } message: {
                Text(model.errorMessage ?? "")
            }
        }
    }
}
