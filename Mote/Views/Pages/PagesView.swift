import SwiftUI

struct PagesView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var model = PagesViewModel()

    @State private var editorTarget: PageEditorTarget?
    @State private var pageToDelete: PageSummary?

    var body: some View {
        NavigationStack {
            Group {
                if model.isLoading && model.pages.isEmpty {
                    ScrollView {
                        AdminLoadingCard()
                            .padding(16)
                    }
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                } else if model.pages.isEmpty {
                    ScrollView {
                        ContentUnavailableView {
                            Label("pages.empty", systemImage: "doc.text")
                        } description: {
                            Text("pages.empty.description")
                        }
                        .frame(maxWidth: .infinity, minHeight: 360)
                    }
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                    .refreshable {
                        await model.reload(using: session.apiClient)
                    }
                } else {
                    List {
                        ForEach(model.pages) { page in
                            Button {
                                editorTarget = PageEditorTarget(pageID: page.id)
                            } label: {
                                PageRow(page: page)
                            }
                            .buttonStyle(MotePressableButtonStyle(pressedScale: 0.985, pressedOpacity: 0.75))
                            .listRowInsets(EdgeInsets(top: 5, leading: 16, bottom: 5, trailing: 16))
                            .listRowSeparator(.hidden)
                            .listRowBackground(Color.clear)
                            .swipeActions(edge: .trailing, allowsFullSwipe: false) {
                                Button(role: .destructive) {
                                    pageToDelete = page
                                } label: {
                                    Label("common.delete", systemImage: "trash")
                                }
                            }
                        }
                    }
                    .listStyle(.plain)
                    .scrollContentBackground(.hidden)
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                    .refreshable {
                        await model.reload(using: session.apiClient)
                    }
                }
            }
            .moteAnimation(MoteMotion.standard, value: model.isLoading, reduceMotion: reduceMotion)
            .moteAnimation(MoteMotion.standard, value: model.pages.isEmpty, reduceMotion: reduceMotion)
            .background(Theme.groupedBackground)
            .navigationTitle("pages.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarBackground(AppTheme.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("common.close") { dismiss() }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        editorTarget = PageEditorTarget(pageID: nil)
                    } label: {
                        Image(systemName: "plus")
                    }
                    .buttonStyle(MoteIconButtonStyle())
                    .accessibilityLabel("pages.new")
                }
            }
            .sheet(item: $editorTarget) { target in
                PageEditorView(pageID: target.pageID)
                    .environmentObject(session)
            }
            .confirmationDialog(
                "pages.deleteTitle",
                isPresented: Binding(
                    get: { pageToDelete != nil },
                    set: { if !$0 { pageToDelete = nil } }
                ),
                titleVisibility: .visible
            ) {
                Button("common.delete", role: .destructive) {
                    guard let page = pageToDelete else { return }
                    pageToDelete = nil
                    Task { _ = await model.delete(page, using: session.apiClient) }
                }
                Button("common.cancel", role: .cancel) { pageToDelete = nil }
            } message: {
                Text(pageToDelete?.title ?? "")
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
            .onReceive(NotificationCenter.default.publisher(for: .moteAdminDataChanged)) { _ in
                Task { await model.reload(using: session.apiClient) }
            }
        }
    }
}

private struct PageEditorTarget: Identifiable {
    let id = UUID()
    let pageID: Int64?
}

private struct PageRow: View {
    let page: PageSummary

    var body: some View {
        VStack(alignment: .leading, spacing: 9) {
            HStack(alignment: .firstTextBaseline, spacing: 10) {
                Text(page.title)
                    .font(.system(.headline, weight: .semibold))
                    .foregroundStyle(AppTheme.textPrimary)
                    .lineLimit(2)
                Spacer(minLength: 8)
                MoteStatusPill(
                    text: page.status == "published" ? "status.published" : "status.draft",
                    color: page.status == "published" ? Theme.success : Theme.warning
                )
            }

            HStack(spacing: 6) {
                Image(systemName: "link")
                    .font(.system(size: 10, weight: .semibold))
                Text(page.slug.isEmpty ? String(localized: "common.notAvailable") : "/\(page.slug)")
                    .lineLimit(1)
                Spacer(minLength: 8)
                Text(page.updatedAt.adminDateText(time: true))
            }
            .font(.caption)
            .foregroundStyle(AppTheme.textSecondary)
        }
        .moteCard(padding: 14)
        .contentShape(Rectangle())
    }
}

private struct PageEditorView: View {
    let pageID: Int64?

    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var model: PageEditorViewModel

    init(pageID: Int64?) {
        self.pageID = pageID
        _model = StateObject(wrappedValue: PageEditorViewModel(pageID: pageID))
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    if model.isLoading {
                        AdminLoadingCard()
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                    } else {
                        VStack(alignment: .leading, spacing: 12) {
                            TextField("pages.field.title", text: $model.title, axis: .vertical)
                                .font(.system(.title3, weight: .bold))
                                .textInputAutocapitalization(.sentences)
                                .lineLimit(1...4)

                            Divider()
                                .overlay(Theme.separator)

                            HStack(spacing: 8) {
                                Text("/")
                                    .font(.system(.subheadline, design: .monospaced))
                                    .foregroundStyle(AppTheme.textSecondary)
                                TextField("pages.field.slug", text: $model.slug)
                                    .font(.system(.subheadline, design: .monospaced))
                                    .textInputAutocapitalization(.never)
                                    .autocorrectionDisabled()
                            }
                        }
                        .moteCard()

                        HStack {
                            Text("pages.field.status")
                                .font(.subheadline)
                                .foregroundStyle(AppTheme.textSecondary)
                            Spacer()
                            Picker("pages.field.status", selection: $model.status) {
                                Text("status.draft").tag("draft")
                                Text("status.published").tag("published")
                            }
                            .pickerStyle(.segmented)
                            .frame(width: 190)
                        }
                        .moteCard()

                        VStack(alignment: .leading, spacing: 9) {
                            MoteSectionTitle(title: "pages.field.content")

                            ZStack(alignment: .topLeading) {
                                if model.content.isEmpty {
                                    Text("pages.field.content.placeholder")
                                        .font(.system(.body, design: .monospaced))
                                        .foregroundStyle(AppTheme.textSecondary.opacity(0.7))
                                        .padding(.horizontal, 5)
                                        .padding(.vertical, 9)
                                        .allowsHitTesting(false)
                                }

                                TextEditor(text: $model.content)
                                    .font(.system(.body, design: .monospaced))
                                    .scrollContentBackground(.hidden)
                                    .frame(minHeight: 360)
                            }
                        }
                        .moteCard()

                        Text("pages.editor.hint")
                            .font(.caption)
                            .foregroundStyle(AppTheme.textSecondary)
                            .padding(.horizontal, 4)

                        if let error = model.errorMessage, !model.isLoading {
                            Text(error)
                                .font(.footnote)
                                .foregroundStyle(Theme.warning)
                                .padding(.horizontal, 4)
                        }
                    }
                }
                .padding(16)
                .moteAnimation(MoteMotion.standard, value: model.isLoading, reduceMotion: reduceMotion)
            }
            .scrollDismissesKeyboard(.interactively)
            .background(Theme.groupedBackground)
            .navigationTitle(model.isNew ? "pages.new" : "pages.edit")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("common.cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button {
                        Task {
                            if await model.save(using: session.apiClient) {
                                dismiss()
                            }
                        }
                    } label: {
                        ZStack {
                            if model.isSaving {
                                ProgressView()
                                    .controlSize(.small)
                                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                            } else {
                                Text("common.save")
                                    .moteTransition(.opacity, reduceMotion: reduceMotion)
                            }
                        }
                        .moteAnimation(MoteMotion.quick, value: model.isSaving, reduceMotion: reduceMotion)
                    }
                    .disabled(model.isSaving || model.isLoading || model.title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                    .fontWeight(.semibold)
                    .tint(Theme.accent)
                }
            }
            .task {
                await model.loadIfNeeded(using: session.apiClient)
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
