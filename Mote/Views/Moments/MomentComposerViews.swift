import PhotosUI
import SwiftUI
import UIKit

struct MomentQuickComposer: View {
    let onSaved: () -> Void

    @EnvironmentObject private var session: SiteSessionStore
    @StateObject private var model = MomentComposerViewModel()
    @State private var pickerItems: [PhotosPickerItem] = []
    @State private var showCamera = false
    @State private var cameraUnavailable = false
    @State private var preview: MomentImageRef?

    var body: some View {
        VStack(alignment: .leading, spacing: 11) {
            HStack(spacing: 8) {
                Image(systemName: "sparkles")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(AppTheme.accent)
                Text("moment.composer.title")
                    .font(.system(.subheadline, weight: .semibold))
                Spacer(minLength: 0)
                MoteStatusPill(
                    text: model.status == "published" ? "common.published" : "common.draft",
                    color: model.status == "published" ? Theme.accent : AppTheme.textSecondary
                )
            }

            TextField("moment.composer.placeholder", text: $model.content, axis: .vertical)
                .lineLimit(2 ... 6)
                .font(.system(.subheadline))
                .foregroundStyle(AppTheme.textPrimary)

            if !model.images.isEmpty {
                imageStrip
            }

            HStack(spacing: 14) {
                if model.canAddMore {
                    PhotosPicker(
                        selection: $pickerItems,
                        maxSelectionCount: max(1, 9 - model.images.count),
                        matching: .images
                    ) {
                        Image(systemName: "photo")
                            .font(.system(size: 15, weight: .semibold))
                    }
                    .accessibilityLabel(Text("moment.composer.album"))

                    Button {
                        if CameraAvailability.isAvailable {
                            showCamera = true
                        } else {
                            cameraUnavailable = true
                        }
                    } label: {
                        Image(systemName: "camera")
                            .font(.system(size: 15, weight: .semibold))
                    }
                    .accessibilityLabel(Text("moment.composer.camera"))
                }

                if model.isUploading {
                    ProgressView()
                        .controlSize(.small)
                }

                Spacer(minLength: 0)

                Menu {
                    Button("common.published") { model.status = "published" }
                    Button("common.draft") { model.status = "draft" }
                } label: {
                    Text(model.status == "published" ? "common.published" : "common.draft")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(AppTheme.textSecondary)
                }

                Button {
                    Task {
                        guard let client = session.apiClient else { return }
                        if await model.save(using: client) != nil {
                            model.reset()
                            pickerItems = []
                            onSaved()
                        }
                    }
                } label: {
                    if model.isSaving {
                        ProgressView()
                            .controlSize(.small)
                            .tint(AppTheme.onAccent)
                    } else {
                        Text("moment.composer.publish")
                    }
                }
                .buttonStyle(MotePrimaryButtonStyle())
                .disabled(model.isSaving || model.isUploading)
            }
            .foregroundStyle(AppTheme.textSecondary)

            if !model.content.isEmpty {
                Text("\(model.remainingCharacters)")
                    .font(.caption2.monospacedDigit())
                    .foregroundStyle(model.remainingCharacters < 0 ? Color.red : AppTheme.textSecondary.opacity(0.7))
                    .frame(maxWidth: .infinity, alignment: .trailing)
            }
        }
        .moteCard()
        .onChange(of: pickerItems) { _, items in
            guard !items.isEmpty else { return }
            Task { await ingest(items) }
        }
        .sheet(isPresented: $showCamera) {
            CameraPicker { image in
                guard let data = image.jpegData(compressionQuality: 0.95) else { return }
                Task {
                    guard let client = session.apiClient else { return }
                    await model.addImage(data: data, originalName: nil, using: client)
                }
            }
            .ignoresSafeArea()
        }
        .fullScreenCover(item: $preview) { item in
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
        .alert("moment.camera.unavailable", isPresented: $cameraUnavailable) {
            Button("common.ok", role: .cancel) {}
        }
    }

    private var imageStrip: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 7) {
                ForEach(Array(model.images.enumerated()), id: \.offset) { index, path in
                    ZStack(alignment: .topTrailing) {
                        Button {
                            preview = MomentImageRef(path: path)
                        } label: {
                            AuthorizedAsyncImage(path: path, contentMode: .fill) {
                                Theme.raisedFill
                            }
                            .frame(width: 68, height: 68)
                            .clipShape(RoundedRectangle(cornerRadius: 9, style: .continuous))
                        }
                        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.96, pressedOpacity: 0.88))

                        Button {
                            model.removeImage(at: index)
                        } label: {
                            Image(systemName: "xmark")
                                .font(.system(size: 8, weight: .bold))
                                .foregroundStyle(.white)
                                .frame(width: 18, height: 18)
                                .background(.black.opacity(0.56), in: Circle())
                        }
                        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.85, pressedOpacity: 0.7))
                        .offset(x: 4, y: -4)
                        .accessibilityLabel(Text("common.delete"))
                    }
                }
            }
            .padding(.top, 4)
            .padding(.trailing, 4)
        }
    }

    private func ingest(_ items: [PhotosPickerItem]) async {
        for item in items {
            guard model.canAddMore else { break }
            guard let data = try? await item.loadTransferable(type: Data.self),
                  let client = session.apiClient else {
                continue
            }
            await model.addImage(data: data, originalName: nil, using: client)
        }
        pickerItems = []
    }
}

struct MomentEditorView: View {
    let moment: Moment
    let onSaved: () -> Void

    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @StateObject private var model: MomentComposerViewModel
    @State private var pickerItems: [PhotosPickerItem] = []
    @State private var showCamera = false
    @State private var cameraUnavailable = false
    @State private var preview: MomentImageRef?

    init(moment: Moment, onSaved: @escaping () -> Void) {
        self.moment = moment
        self.onSaved = onSaved
        _model = StateObject(wrappedValue: MomentComposerViewModel(moment: moment))
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    TextEditor(text: $model.content)
                        .font(.system(.body))
                        .foregroundStyle(AppTheme.textPrimary)
                        .scrollContentBackground(.hidden)
                        .frame(minHeight: 180)
                        .padding(10)
                        .background(AppTheme.surface, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                        .overlay {
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .stroke(AppTheme.divider, lineWidth: 0.6)
                        }

                    HStack {
                        PhotosPicker(
                            selection: $pickerItems,
                            maxSelectionCount: max(1, 9 - model.images.count),
                            matching: .images
                        ) {
                            Label("moment.composer.album", systemImage: "photo")
                        }
                        Button {
                            if CameraAvailability.isAvailable {
                                showCamera = true
                            } else {
                                cameraUnavailable = true
                            }
                        } label: {
                            Label("moment.composer.camera", systemImage: "camera")
                        }
                        Spacer()
                        if model.isUploading { ProgressView().controlSize(.small) }
                    }
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(AppTheme.accent)

                    if !model.images.isEmpty {
                        imageStrip
                    }

                    Picker("editor.field.status", selection: $model.status) {
                        Text("common.published").tag("published")
                        Text("common.draft").tag("draft")
                    }
                    .pickerStyle(.segmented)

                    VStack(spacing: 10) {
                        Toggle("editor.field.pinned", isOn: $model.pinned)
                            .toggleStyle(MoteCompactToggleStyle())
                        Toggle("editor.field.hidden", isOn: $model.hidden)
                            .toggleStyle(MoteCompactToggleStyle())
                    }

                    Text("\(model.remainingCharacters)")
                        .font(.caption.monospacedDigit())
                        .foregroundStyle(model.remainingCharacters < 0 ? Color.red : AppTheme.textSecondary)
                        .frame(maxWidth: .infinity, alignment: .trailing)
                }
                .padding(16)
            }
            .scrollDismissesKeyboard(.interactively)
            .background(AppTheme.background)
            .navigationTitle("moment.editor.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("common.cancel") { dismiss() }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        Task {
                            guard let client = session.apiClient else { return }
                            if await model.save(using: client) != nil {
                                onSaved()
                                dismiss()
                            }
                        }
                    } label: {
                        Text("common.save")
                    }
                    .disabled(model.isSaving || model.isUploading)
                }
            }
            .toolbarBackground(AppTheme.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
        }
        .onChange(of: pickerItems) { _, items in
            guard !items.isEmpty else { return }
            Task { await ingest(items) }
        }
        .sheet(isPresented: $showCamera) {
            CameraPicker { image in
                guard let data = image.jpegData(compressionQuality: 0.95) else { return }
                Task {
                    guard let client = session.apiClient else { return }
                    await model.addImage(data: data, originalName: nil, using: client)
                }
            }
            .ignoresSafeArea()
        }
        .fullScreenCover(item: $preview) { item in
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
        .alert("moment.camera.unavailable", isPresented: $cameraUnavailable) {
            Button("common.ok", role: .cancel) {}
        }
    }

    private var imageStrip: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(Array(model.images.enumerated()), id: \.offset) { index, path in
                    ZStack(alignment: .topTrailing) {
                        Button {
                            preview = MomentImageRef(path: path)
                        } label: {
                            AuthorizedAsyncImage(path: path, contentMode: .fill) {
                                Theme.raisedFill
                            }
                            .frame(width: 96, height: 96)
                            .clipShape(RoundedRectangle(cornerRadius: 11, style: .continuous))
                        }
                        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.96, pressedOpacity: 0.88))

                        Button {
                            model.removeImage(at: index)
                        } label: {
                            Image(systemName: "xmark")
                                .font(.system(size: 9, weight: .bold))
                                .foregroundStyle(.white)
                                .frame(width: 20, height: 20)
                                .background(.black.opacity(0.56), in: Circle())
                        }
                        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.85, pressedOpacity: 0.7))
                        .offset(x: 5, y: -5)
                    }
                }
            }
            .padding(.top, 5)
            .padding(.trailing, 5)
        }
    }

    private func ingest(_ items: [PhotosPickerItem]) async {
        for item in items {
            guard model.canAddMore else { break }
            guard let data = try? await item.loadTransferable(type: Data.self),
                  let client = session.apiClient else {
                continue
            }
            await model.addImage(data: data, originalName: nil, using: client)
        }
        pickerItems = []
    }
}
