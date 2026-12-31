import SwiftUI

struct NavManagementView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @StateObject private var model = NavViewModel()

    @State private var groupEditor: NavGroupEditorTarget?
    @State private var itemEditor: NavItemEditorTarget?
    @State private var pendingDelete: NavDeleteTarget?

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 14) {
                    if model.isMutating {
                        HStack(spacing: 9) {
                            ProgressView()
                                .controlSize(.small)
                                .tint(Theme.accent)
                            Text("common.saving")
                                .font(.footnote)
                                .foregroundStyle(AppTheme.textSecondary)
                            Spacer(minLength: 0)
                        }
                        .padding(.horizontal, 14)
                        .padding(.vertical, 11)
                        .background(Theme.accentSoft, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .padding(.horizontal, 16)
                        .moteTransition(.move(edge: .top).combined(with: .opacity), reduceMotion: reduceMotion)
                    }

                    Group {
                    if model.isLoading && model.groups.isEmpty {
                        AdminLoadingCard()
                            .padding(.horizontal, 16)
                            .padding(.top, 8)
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                    } else if model.groups.isEmpty {
                        ContentUnavailableView {
                            Label("nav.empty", systemImage: "list.bullet.indent")
                        } description: {
                            Text("nav.empty.description")
                        } actions: {
                            Button("nav.group.new") {
                                groupEditor = NavGroupEditorTarget(group: nil)
                            }
                            .buttonStyle(MotePrimaryButtonStyle(fullWidth: false))
                        }
                        .frame(maxWidth: .infinity, minHeight: 360)
                    } else {
                        ForEach(model.groups) { group in
                            groupCard(group)
                        }

                        Button {
                            groupEditor = NavGroupEditorTarget(group: nil)
                        } label: {
                            Label("nav.group.new", systemImage: "plus")
                        }
                        .buttonStyle(MoteSecondaryButtonStyle(fullWidth: true))
                        .padding(.horizontal, 16)
                    }
                    }
                    .moteAnimation(MoteMotion.standard, value: model.isLoading, reduceMotion: reduceMotion)
                    .moteAnimation(MoteMotion.standard, value: model.groups.isEmpty, reduceMotion: reduceMotion)
                }
                .padding(.top, 8)
                .padding(.bottom, 24)
                .moteAnimation(MoteMotion.standard, value: model.isMutating, reduceMotion: reduceMotion)
            }
            .background(Theme.groupedBackground)
            .refreshable {
                await model.reload(using: session.apiClient)
            }
            .navigationTitle("nav.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarBackground(AppTheme.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("common.close") { dismiss() }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        groupEditor = NavGroupEditorTarget(group: nil)
                    } label: {
                        Image(systemName: "plus")
                    }
                    .buttonStyle(MoteIconButtonStyle())
                    .accessibilityLabel("nav.group.new")
                }
            }
            .sheet(item: $groupEditor) { target in
                NavGroupEditorView(group: target.group, model: model)
                    .environmentObject(session)
            }
            .sheet(item: $itemEditor) { target in
                NavItemEditorView(group: target.group, item: target.item, model: model)
                    .environmentObject(session)
            }
            .confirmationDialog(
                "nav.delete.title",
                isPresented: Binding(
                    get: { pendingDelete != nil },
                    set: { if !$0 { pendingDelete = nil } }
                ),
                titleVisibility: .visible
            ) {
                Button("common.delete", role: .destructive) {
                    guard let target = pendingDelete else { return }
                    pendingDelete = nil
                    Task {
                        switch target {
                        case .group(let group):
                            _ = await model.deleteGroup(group, using: session.apiClient)
                        case .item(let item):
                            _ = await model.deleteItem(item, using: session.apiClient)
                        }
                    }
                }
                Button("common.cancel", role: .cancel) { pendingDelete = nil }
            } message: {
                Text(pendingDelete?.message ?? "")
            }
            .alert("common.error", isPresented: Binding(
                get: { model.actionError != nil || model.errorMessage != nil },
                set: {
                    if !$0 {
                        model.actionError = nil
                        model.errorMessage = nil
                    }
                }
            )) {
                Button("common.ok") {
                    model.actionError = nil
                    model.errorMessage = nil
                }
            } message: {
                Text(model.actionError ?? model.errorMessage ?? "")
            }
            .task {
                await model.loadIfNeeded(using: session.apiClient)
            }
        }
    }

    private func groupCard(_ group: NavGroup) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .top, spacing: 10) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(group.name)
                        .font(.system(.headline, weight: .semibold))
                        .foregroundStyle(AppTheme.textPrimary)

                    HStack(spacing: 7) {
                        if !group.slug.isEmpty {
                            Text("/\(group.slug)")
                        }
                        Text("·")
                        Text("\(group.safeItems.count) \(String(localized: "nav.items.count"))")
                    }
                    .font(.caption)
                    .foregroundStyle(AppTheme.textSecondary)

                    if !group.description.isEmpty {
                        Text(group.description)
                            .font(.caption)
                            .foregroundStyle(AppTheme.textSecondary)
                            .lineLimit(2)
                    }
                }

                Spacer(minLength: 8)

                Menu {
                    Button {
                        itemEditor = NavItemEditorTarget(group: group, item: nil)
                    } label: {
                        Label("nav.item.new", systemImage: "plus")
                    }
                    Button {
                        groupEditor = NavGroupEditorTarget(group: group)
                    } label: {
                        Label("common.edit", systemImage: "pencil")
                    }
                    Divider()
                    Button {
                        Task { _ = await model.moveGroup(group, by: -1, using: session.apiClient) }
                    } label: {
                        Label("nav.move.up", systemImage: "arrow.up")
                    }
                    .disabled(model.isMutating || model.groups.first?.id == group.id)

                    Button {
                        Task { _ = await model.moveGroup(group, by: 1, using: session.apiClient) }
                    } label: {
                        Label("nav.move.down", systemImage: "arrow.down")
                    }
                    .disabled(model.isMutating || model.groups.last?.id == group.id)
                    Divider()
                    Button(role: .destructive) {
                        pendingDelete = .group(group)
                    } label: {
                        Label("common.delete", systemImage: "trash")
                    }
                } label: {
                    Image(systemName: "ellipsis")
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(AppTheme.textSecondary)
                        .frame(width: 30, height: 30)
                        .contentShape(Circle())
                }
                .disabled(model.isMutating)
            }

            if group.safeItems.isEmpty {
                Text("nav.items.empty")
                    .font(.footnote)
                    .foregroundStyle(AppTheme.textSecondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.vertical, 8)
            } else {
                ForEach(Array(group.safeItems.enumerated()), id: \.element.id) { index, item in
                    Divider()
                        .overlay(Theme.separator)
                    itemRow(item, group: group, index: index)
                }
            }

            Button {
                itemEditor = NavItemEditorTarget(group: group, item: nil)
            } label: {
                Label("nav.item.new", systemImage: "plus")
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(Theme.accent)
                    .contentShape(Rectangle())
            }
            .buttonStyle(MotePressableButtonStyle(pressedScale: 0.94, pressedOpacity: 0.65))
            .padding(.top, 2)
        }
        .moteCard(padding: 14)
        .padding(.horizontal, 16)
    }

    private func itemRow(_ item: NavItem, group: NavGroup, index: Int) -> some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: item.icon.isEmpty ? "link" : item.icon)
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(Theme.accent)
                .frame(width: 20, height: 20)

            VStack(alignment: .leading, spacing: 3) {
                Text(item.name)
                    .font(.subheadline.weight(.medium))
                    .foregroundStyle(AppTheme.textPrimary)
                Text(item.url)
                    .font(.caption)
                    .foregroundStyle(AppTheme.textSecondary)
                    .lineLimit(1)
                if !item.description.isEmpty {
                    Text(item.description)
                        .font(.caption2)
                        .foregroundStyle(AppTheme.textSecondary.opacity(0.85))
                        .lineLimit(1)
                }
            }

            Spacer(minLength: 8)

            Menu {
                Button {
                    itemEditor = NavItemEditorTarget(group: group, item: item)
                } label: {
                    Label("common.edit", systemImage: "pencil")
                }
                Divider()
                Button {
                    Task { _ = await model.moveItem(item, in: group, by: -1, using: session.apiClient) }
                } label: {
                    Label("nav.move.up", systemImage: "arrow.up")
                }
                .disabled(model.isMutating || index == 0)

                Button {
                    Task { _ = await model.moveItem(item, in: group, by: 1, using: session.apiClient) }
                } label: {
                    Label("nav.move.down", systemImage: "arrow.down")
                }
                .disabled(model.isMutating || index == group.safeItems.count - 1)
                Divider()
                Button(role: .destructive) {
                    pendingDelete = .item(item)
                } label: {
                    Label("common.delete", systemImage: "trash")
                }
            } label: {
                Image(systemName: "ellipsis")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(AppTheme.textSecondary)
                    .frame(width: 28, height: 28)
                    .contentShape(Circle())
            }
            .disabled(model.isMutating)
        }
        .padding(.vertical, 3)
    }
}

private struct NavGroupEditorTarget: Identifiable {
    let id = UUID()
    let group: NavGroup?
}

private struct NavItemEditorTarget: Identifiable {
    let id = UUID()
    let group: NavGroup
    let item: NavItem?
}

private enum NavDeleteTarget {
    case group(NavGroup)
    case item(NavItem)

    var message: String {
        switch self {
        case .group(let group):
            return String(localized: "nav.delete.groupMessage") + " \(group.name)"
        case .item(let item):
            return String(localized: "nav.delete.itemMessage") + " \(item.name)"
        }
    }
}

private struct NavGroupEditorView: View {
    let group: NavGroup?
    @ObservedObject var model: NavViewModel
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss

    @State private var name: String
    @State private var slug: String
    @State private var description: String
    @State private var sort: Int
    @State private var collapsed: Bool

    init(group: NavGroup?, model: NavViewModel) {
        self.group = group
        self.model = model
        _name = State(initialValue: group?.name ?? "")
        _slug = State(initialValue: group?.slug ?? "")
        _description = State(initialValue: group?.description ?? "")
        _sort = State(initialValue: group?.sort ?? 0)
        _collapsed = State(initialValue: group?.collapsed ?? false)
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("nav.group.section") {
                    TextField("nav.field.name", text: $name)
                    TextField("nav.field.slug", text: $slug)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    TextField("nav.field.description", text: $description, axis: .vertical)
                        .lineLimit(2...4)
                }
                Section {
                    Stepper(value: $sort, in: 0...9999) {
                        HStack {
                            Text("nav.field.sort")
                            Spacer()
                            Text("\(sort)")
                                .foregroundStyle(AppTheme.textSecondary)
                        }
                    }
                    Toggle("nav.field.collapsed", isOn: $collapsed)
                } footer: {
                    Text("nav.field.sortHint")
                }
            }
            .scrollContentBackground(.hidden)
            .background(Theme.groupedBackground)
            .navigationTitle(group == nil ? "nav.group.new" : "nav.group.edit")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("common.cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button {
                        let input = NavGroupInput(
                            name: name.trimmingCharacters(in: .whitespacesAndNewlines),
                            slug: slug.trimmingCharacters(in: .whitespacesAndNewlines),
                            description: description.trimmingCharacters(in: .whitespacesAndNewlines),
                            sort: sort,
                            collapsed: collapsed
                        )
                        Task {
                            if await model.saveGroup(id: group?.id, input: input, using: session.apiClient) {
                                dismiss()
                            }
                        }
                    } label: {
                        if model.isMutating {
                            ProgressView().controlSize(.small)
                        } else {
                            Text("common.save")
                        }
                    }
                    .disabled(model.isMutating || name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                    .fontWeight(.semibold)
                    .tint(Theme.accent)
                }
            }
            .alert("common.error", isPresented: Binding(
                get: { model.actionError != nil },
                set: { if !$0 { model.actionError = nil } }
            )) {
                Button("common.ok") { model.actionError = nil }
            } message: {
                Text(model.actionError ?? "")
            }
        }
    }
}

private struct NavItemEditorView: View {
    let group: NavGroup
    let item: NavItem?
    @ObservedObject var model: NavViewModel
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.dismiss) private var dismiss

    @State private var name: String
    @State private var url: String
    @State private var icon: String
    @State private var description: String
    @State private var sort: Int

    init(group: NavGroup, item: NavItem?, model: NavViewModel) {
        self.group = group
        self.item = item
        self.model = model
        _name = State(initialValue: item?.name ?? "")
        _url = State(initialValue: item?.url ?? "")
        _icon = State(initialValue: item?.icon ?? "")
        _description = State(initialValue: item?.description ?? "")
        _sort = State(initialValue: item?.sort ?? group.safeItems.count)
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("nav.item.section") {
                    TextField("nav.field.name", text: $name)
                    TextField("nav.field.url", text: $url)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .keyboardType(.URL)
                    TextField("nav.field.icon", text: $icon)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    TextField("nav.field.description", text: $description, axis: .vertical)
                        .lineLimit(2...4)
                }
                Section {
                    Stepper(value: $sort, in: 0...9999) {
                        HStack {
                            Text("nav.field.sort")
                            Spacer()
                            Text("\(sort)")
                                .foregroundStyle(AppTheme.textSecondary)
                        }
                    }
                } footer: {
                    Text("nav.field.iconHint")
                }
            }
            .scrollContentBackground(.hidden)
            .background(Theme.groupedBackground)
            .navigationTitle(item == nil ? "nav.item.new" : "nav.item.edit")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("common.cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button {
                        let input = NavItemInput(
                            groupId: group.id,
                            name: name.trimmingCharacters(in: .whitespacesAndNewlines),
                            url: url.trimmingCharacters(in: .whitespacesAndNewlines),
                            icon: icon.trimmingCharacters(in: .whitespacesAndNewlines),
                            description: description.trimmingCharacters(in: .whitespacesAndNewlines),
                            sort: sort
                        )
                        Task {
                            if await model.saveItem(id: item?.id, input: input, using: session.apiClient) {
                                dismiss()
                            }
                        }
                    } label: {
                        if model.isMutating {
                            ProgressView().controlSize(.small)
                        } else {
                            Text("common.save")
                        }
                    }
                    .disabled(
                        model.isMutating
                            || name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                            || url.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                    )
                    .fontWeight(.semibold)
                    .tint(Theme.accent)
                }
            }
            .alert("common.error", isPresented: Binding(
                get: { model.actionError != nil },
                set: { if !$0 { model.actionError = nil } }
            )) {
                Button("common.ok") { model.actionError = nil }
            } message: {
                Text(model.actionError ?? "")
            }
        }
    }
}
