import PhotosUI
import SwiftUI

private enum PostEditorSheet: Identifiable {
    case preview
    case coverLibrary
    case bodyLibrary

    var id: String {
        switch self {
        case .preview: return "preview"
        case .coverLibrary: return "cover"
        case .bodyLibrary: return "body"
        }
    }
}

struct PostEditorView: View {
    let postID: Int64?
    let onSaved: () -> Void

    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var model: PostEditorViewModel
    @StateObject private var editor = MarkdownEditorController()

    @State private var sheet: PostEditorSheet?
    @State private var previewImage: MomentImageRef?
    @State private var coverItem: PhotosPickerItem?
    @State private var bodyItem: PhotosPickerItem?
    @State private var showBodyPhotoPicker = false
    @State private var showImageSourceDialog = false
    @State private var showDiscardDialog = false
    @State private var showUnlockAlert = false
    @State private var unlockPassword = ""
    @State private var showMoreSettings = false
    @State private var showMarkdownToolbar = false
    @State private var showRevisions = false

    init(postID: Int64?, onSaved: @escaping () -> Void) {
        self.postID = postID
        self.onSaved = onSaved
        _model = StateObject(wrappedValue: PostEditorViewModel(postID: postID))
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 14) {
                    draftBanner
                    metadataCard
                    bodyCard
                }
                .padding(.horizontal, 16)
                .padding(.top, 12)
                .padding(.bottom, 40)
            }
            .scrollDismissesKeyboard(.interactively)
            .safeAreaInset(edge: .bottom, spacing: 0) {
                if showMarkdownToolbar {
                    MarkdownKeyboardToolbar(
                        controller: editor,
                        isActive: editor.isFocused,
                        onImageAction: { showImageSourceDialog = true },
                        onDismissed: {
                            moteAnimate(MoteMotion.quick, reduceMotion: reduceMotion) {
                                showMarkdownToolbar = false
                            }
                        }
                    )
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                }
            }
            .moteAnimation(MoteMotion.quick, value: showMarkdownToolbar, reduceMotion: reduceMotion)
            .onChange(of: editor.isFocused) { _, focused in
                if focused {
                    showMarkdownToolbar = true
                }
            }
            .background(AppTheme.background)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .principal) {
                    Text(LocalizedStringKey(model.documentTitleKey))
                        .font(.headline)
                        .lineLimit(1)
                }

                ToolbarItem(placement: .topBarLeading) {
                    Button("common.cancel") {
                        if model.hasUnsavedChanges {
                            showDiscardDialog = true
                        } else {
                            dismiss()
                        }
                    }
                    .foregroundStyle(AppTheme.textSecondary)
                    .confirmationDialog("editor.discard.title", isPresented: $showDiscardDialog, titleVisibility: .visible) {
                        Button("editor.discard.confirm", role: .destructive) { dismiss() }
                        Button("common.cancel", role: .cancel) {}
                    } message: {
                        Text("editor.discard.message")
                    }
                }

                ToolbarItemGroup(placement: .topBarTrailing) {
                    Button {
                        sheet = .preview
                    } label: {
                        Text("editor.action.preview")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(AppTheme.textSecondary)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 6)
                            .background(Theme.raisedFill, in: Capsule())
                            .fixedSize()
                            .contentShape(Capsule())
                    }
                    .buttonStyle(MotePressableButtonStyle(pressedScale: 0.96, pressedOpacity: 0.8))

                    Button {
                        save()
                    } label: {
                        Group {
                            if model.isSaving {
                                ProgressView()
                                    .controlSize(.small)
                                    .tint(AppTheme.onAccent)
                                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                            } else {
                                Text(LocalizedStringKey(model.saveButtonKey))
                                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                            }
                        }
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(AppTheme.onAccent)
                        .padding(.horizontal, 13)
                        .padding(.vertical, 7)
                        .background(AppTheme.accent, in: Capsule())
                        .fixedSize()
                        .moteAnimation(MoteMotion.quick, value: model.isSaving, reduceMotion: reduceMotion)
                    }
                    .buttonStyle(MotePressableButtonStyle(pressedScale: 0.96, pressedOpacity: 0.8))
                    .disabled(model.isSaving || model.isLoading || model.isUploading)
                }
            }
            .toolbarBackground(AppTheme.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .task {
                guard let client = session.apiClient else { return }
                await model.load(using: client)
            }
            .sheet(isPresented: $showRevisions) {
                if let postID {
                    RevisionsView(target: .post(postID)) {
                        if let client = session.apiClient {
                            Task { await model.load(using: client) }
                        }
                    }
                    .environmentObject(session)
                }
            }
            .onChange(of: model.autosaveToken) { _, _ in
                model.noteChange()
            }            .sheet(item: $sheet) { destination in
                switch destination {
                case .preview:
                    if let client = session.apiClient {
                        MarkdownPreviewView(client: client, markdown: model.content)
                    }
                case .coverLibrary:
                    MediaPickerView { item in
                        model.cover = item.path
                        model.noteChange()
                    }
                case .bodyLibrary:
                    MediaPickerView { item in
                        editor.insertImage(path: item.path)
                    }
                }
            }
            .photosPicker(isPresented: $showBodyPhotoPicker, selection: $bodyItem, matching: .images)
            .confirmationDialog("editor.image.source", isPresented: $showImageSourceDialog, titleVisibility: .visible) {
                Button("editor.image.album") { showBodyPhotoPicker = true }
                Button("editor.image.library") { sheet = .bodyLibrary }
                Button("common.cancel", role: .cancel) {}
            }
            .onChange(of: coverItem) { _, item in
                guard let item else { return }
                Task { await importCover(item) }
            }
            .onChange(of: bodyItem) { _, item in
                guard let item else { return }
                Task { await importBodyImage(item) }
            }
            .fullScreenCover(item: $previewImage) { item in
                MomentImagePreview(path: item.path)
            }
            .alert("common.error", isPresented: Binding(
                get: { model.errorMessage != nil },
                set: { if !$0 { model.errorMessage = nil } }
            )) {
                Button("common.ok") { model.errorMessage = nil }
            } message: {
                Text(model.errorMessage ?? "")
            }
            .overlay {
                if model.isLoading {
                    ProgressView("editor.loading")
                        .padding(18)
                        .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
            }
        }
    }

    private var draftBanner: some View {
        HStack(spacing: 7) {
            Image(systemName: model.draftSavedAt == nil ? "checkmark.circle" : "checkmark.circle.fill")
                .font(.system(size: 12, weight: .semibold))
            Text(draftStatusText)
                .font(.caption.weight(.medium))
            Spacer(minLength: 0)
        }
        .foregroundStyle(AppTheme.accent)
        .padding(.horizontal, 12)
        .padding(.vertical, 9)
        .background(AppTheme.accentSoft, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
    }

    private var draftStatusText: String {
        if model.didRestoreDraft {
            return String(localized: "editor.draft.restored")
        }
        if let date = model.draftSavedAt {
            return String(
                format: String(localized: "editor.draft.savedFormat"),
                date.formatted(date: .omitted, time: .shortened)
            )
        }
        return String(localized: "editor.draft.enabled")
    }

    private var metadataCard: some View {
        VStack(alignment: .leading, spacing: 13) {
            TextField("editor.field.title.placeholder", text: $model.title, axis: .vertical)
                .font(AppTheme.displayFont(size: 22, relativeTo: .title2))
                .foregroundStyle(AppTheme.textPrimary)
                .lineLimit(2 ... 4)

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    Menu {
                        Button("editor.category.none") { model.categoryID = nil }
                    ForEach(model.categories) { category in
                        Button(category.name) { model.categoryID = category.id }
                    }
                } label: {
                    propertyChip(
                        icon: "folder",
                        title: model.selectedCategoryName,
                        active: model.categoryID != nil
                    )
                }

                Menu {
                    Button("common.draft") {
                        model.status = "draft"
                        model.noteChange()
                    }
                    Button("common.published") {
                        model.status = "published"
                        model.noteChange()
                    }
                } label: {
                    propertyChip(
                        icon: model.isPublished ? "circle.fill" : "circle.dashed",
                        title: model.isPublished
                            ? String(localized: "common.published")
                            : String(localized: "common.draft"),
                        active: model.isPublished
                    )
                }

                Button {
                    model.allowComments.toggle()
                    model.noteChange()
                } label: {
                    propertyChip(
                        icon: model.allowComments ? "bubble.left.fill" : "bubble.left",
                        title: String(localized: "editor.field.comments"),
                        active: model.allowComments
                    )
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.95, pressedOpacity: 0.85))

                Button {
                    model.pinned.toggle()
                    model.noteChange()
                } label: {
                    propertyChip(
                        icon: model.pinned ? "pin.fill" : "pin",
                        title: String(localized: "editor.field.pinned"),
                        active: model.pinned
                    )
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.95, pressedOpacity: 0.85))

                Button {
                    showMoreSettings = true
                } label: {
                    propertyChip(
                        icon: model.encrypted ? "lock.fill" : "lock.open",
                        title: String(localized: "editor.field.security"),
                        active: model.encrypted
                    )
                }
                .buttonStyle(.plain)
                }
                .font(.caption.weight(.semibold))
            }

            tagSection

            coverSection

            if postID != nil {
                Button {
                    showRevisions = true
                } label: {
                    Label("revisions.title", systemImage: "clock.arrow.circlepath")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(Theme.accent)
                        .contentShape(Rectangle())
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.94, pressedOpacity: 0.65))
            }

            DisclosureGroup(isExpanded: $showMoreSettings) {
                VStack(alignment: .leading, spacing: 11) {
                    TextField("editor.field.slug.placeholder", text: $model.slug)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .font(.subheadline.monospaced())
                        .padding(.horizontal, 10)
                        .padding(.vertical, 9)
                        .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 9, style: .continuous))

                    TextField("editor.field.excerpt.placeholder", text: $model.excerpt, axis: .vertical)
                        .lineLimit(2 ... 4)
                        .font(.subheadline)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 9)
                        .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 9, style: .continuous))

                    Toggle("editor.field.hidden", isOn: $model.hidden)
                        .toggleStyle(MoteCompactToggleStyle())

                    Toggle("editor.field.schedule", isOn: $model.scheduleEnabled)
                        .toggleStyle(MoteCompactToggleStyle())
                    if model.scheduleEnabled && model.isPublished {
                        DatePicker(
                            "editor.field.publishDate",
                            selection: $model.scheduledDate,
                            displayedComponents: [.date, .hourAndMinute]
                        )
                        .font(.subheadline)
                    }

                    Divider()

                    Toggle("editor.field.encrypted", isOn: $model.encrypted)
                        .toggleStyle(MoteCompactToggleStyle())
                    if model.encrypted {
                        TextField("editor.field.encHint", text: $model.encHint)
                            .font(.subheadline)
                            .padding(.horizontal, 10)
                            .padding(.vertical, 9)
                            .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 9, style: .continuous))
                        SecureField("editor.field.encPassword", text: $model.encPassword)
                            .font(.subheadline)
                            .padding(.horizontal, 10)
                            .padding(.vertical, 9)
                            .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 9, style: .continuous))
                        Text("editor.field.encPasswordHint")
                            .font(.caption)
                            .foregroundStyle(AppTheme.textSecondary)
                    }
                }
                .padding(.top, 8)
            } label: {
                Text("editor.more")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(AppTheme.textSecondary)
            }
        }
        .moteCard()
    }

    private var tagSection: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text("editor.field.tags")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(AppTheme.textSecondary)
                Text("\(model.selectedTags.count)/12")
                    .font(.caption2.monospacedDigit())
                    .foregroundStyle(AppTheme.textSecondary.opacity(0.7))
                Spacer()
                Menu {
                    ForEach(model.availableTags.filter { tag in
                        !model.selectedTags.contains(where: { $0.caseInsensitiveCompare(tag.name) == .orderedSame })
                    }) { tag in
                        Button(tag.name) { model.toggleTag(tag.name) }
                    }
                } label: {
                    Image(systemName: "plus.circle")
                        .font(.system(size: 15, weight: .semibold))
                }
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(model.selectedTags, id: \.self) { tag in
                        HStack(spacing: 4) {
                            Text(tag)
                            Button {
                                model.toggleTag(tag)
                            } label: {
                                Image(systemName: "xmark")
                                    .font(.system(size: 8, weight: .bold))
                                    .frame(width: 20, height: 20)
                                    .contentShape(Rectangle())
                            }
                            .buttonStyle(MotePressableButtonStyle(pressedScale: 0.8, pressedOpacity: 0.6))
                        }
                        .font(.caption.weight(.medium))
                        .foregroundStyle(AppTheme.accent)
                        .padding(.horizontal, 9)
                        .padding(.vertical, 6)
                        .background(AppTheme.accentSoft, in: Capsule())
                    }
                }
            }

            HStack(spacing: 8) {
                TextField("editor.tags.new", text: $model.newTag)
                    .font(.subheadline)
                    .onSubmit { model.addTag(model.newTag) }
                Button("editor.tags.add") {
                    model.addTag(model.newTag)
                }
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(AppTheme.accent)
                .disabled(model.newTag.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            }
        }
    }

    private var coverSection: some View {
        HStack(spacing: 10) {
            if !model.cover.isEmpty {
                Button {
                    previewImage = MomentImageRef(path: model.cover)
                } label: {
                    AuthorizedAsyncImage(path: model.cover, contentMode: .fill) {
                        Theme.raisedFill
                    }
                    .frame(width: 58, height: 58)
                    .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.96, pressedOpacity: 0.88))
            } else {
                RoundedRectangle(cornerRadius: 10, style: .continuous)
                    .fill(Theme.raisedFill)
                    .frame(width: 58, height: 58)
                    .overlay {
                        Image(systemName: "photo")
                            .foregroundStyle(AppTheme.textSecondary)
                    }
            }

            VStack(alignment: .leading, spacing: 4) {
                let coverTitle = model.cover.isEmpty
                    ? String(localized: "editor.cover.choose")
                    : String(localized: "editor.cover.change")
                PhotosPicker(selection: $coverItem, matching: .images) {
                    Text(coverTitle)
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(AppTheme.accent)
                }
                Button("editor.cover.library") {
                    sheet = .coverLibrary
                }
                .font(.caption.weight(.semibold))
                .foregroundStyle(AppTheme.textSecondary)

                if !model.cover.isEmpty {
                    Text(model.cover)
                        .font(.caption2.monospaced())
                        .foregroundStyle(AppTheme.textSecondary)
                        .lineLimit(1)
                        .truncationMode(.middle)
                }
            }

            Spacer(minLength: 0)

            if !model.cover.isEmpty {
                Button {
                    model.cover = ""
                    model.noteChange()
                } label: {
                    Image(systemName: "trash")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(AppTheme.textSecondary)
                        .frame(width: 32, height: 32)
                        .contentShape(Rectangle())
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.9, pressedOpacity: 0.6))
            }
        }
    }

    private var bodyCard: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack {
                Text("editor.field.body")
                    .font(.system(.headline))
                Spacer()
                if model.isEncryptedLocked {
                    Label("editor.body.locked", systemImage: "lock.fill")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(AppTheme.accent)
                }
            }
            .padding(.bottom, 8)

            if model.isEncryptedLocked {
                VStack(spacing: 12) {
                    Image(systemName: "lock.shield")
                        .font(.system(size: 30, weight: .light))
                        .foregroundStyle(AppTheme.accent)
                    Text("editor.locked.title")
                        .font(AppTheme.displayFont(size: 17, relativeTo: .headline))
                    Text("editor.locked.message")
                        .font(.subheadline)
                        .foregroundStyle(AppTheme.textSecondary)
                        .multilineTextAlignment(.center)
                    Button("editor.locked.unlock") { showUnlockAlert = true }
                        .buttonStyle(MotePrimaryButtonStyle())
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 32)
            } else {
                MarkdownTextEditor(
                    text: $model.content,
                    controller: editor,
                    isEditable: true,
                    onImageAction: { showImageSourceDialog = true }
                )
                .frame(minHeight: 380)
            }
        }
        .moteCard()
        .alert("editor.locked.prompt", isPresented: $showUnlockAlert) {
            SecureField("editor.field.password", text: $unlockPassword)
            Button("common.cancel", role: .cancel) { unlockPassword = "" }
            Button("editor.locked.unlock") {
                let password = unlockPassword
                unlockPassword = ""
                Task {
                    guard let client = session.apiClient else { return }
                    await model.unlock(using: client, password: password)
                }
            }
        } message: {
            Text("editor.locked.promptMessage")
        }
    }

    private func propertyChip(icon: String, title: String, active: Bool) -> some View {
        HStack(spacing: 4) {
            Image(systemName: icon)
                .font(.system(size: 10, weight: .semibold))
            Text(title)
                .lineLimit(1)
        }
        .font(.caption.weight(.semibold))
        .foregroundStyle(active ? AppTheme.accent : AppTheme.textSecondary)
        .padding(.horizontal, 9)
        .padding(.vertical, 7)
        .background(active ? AppTheme.accentSoft : Theme.raisedFill, in: Capsule())
        .contentShape(Capsule())
        .animation(reduceMotion ? nil : MoteMotion.quick, value: active)
    }

    private func importCover(_ item: PhotosPickerItem) async {
        defer { coverItem = nil }
        guard let data = try? await item.loadTransferable(type: Data.self),
              let client = session.apiClient else {
            return
        }
        await model.uploadCover(data: data, originalName: nil, using: client)
    }

    private func importBodyImage(_ item: PhotosPickerItem) async {
        defer { bodyItem = nil }
        guard let data = try? await item.loadTransferable(type: Data.self),
              let client = session.apiClient else {
            return
        }
        if let path = await model.uploadBodyImage(data: data, originalName: nil, using: client) {
            editor.insertImage(path: path)
        }
    }

    private func save() {
        Task {
            guard let client = session.apiClient else { return }
            if await model.save(using: client) {
                onSaved()
                dismiss()
            }
        }
    }
}
