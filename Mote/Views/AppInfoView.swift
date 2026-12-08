import SwiftUI

struct AppInfoView: View {
    @Environment(\.dismiss) private var dismiss
    @AppStorage("mote.updateReminderEnabled") private var updateReminderEnabled = true

    @State private var updateState: UpdateState = .idle
    @State private var latestReleaseURL: URL?

    private enum UpdateState: Equatable {
        case idle
        case checking
        case upToDate
        case available(String)
        case failed
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 0) {
                    appRow
                    divider
                    versionRow
                    divider
                    updateContentRow
                    divider
                    updateReminderRow
                    divider
                    githubRow
                }
                .moteCard(padding: 0)
                .padding(.horizontal, 20)
                .padding(.top, 14)
                .padding(.bottom, 40)
            }
            .background(Theme.groupedBackground)
            .navigationTitle("appInfo.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarBackground(AppTheme.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("common.close") { dismiss() }
                        .foregroundStyle(Theme.accent)
                }
            }
            .task {
                await checkForUpdatesIfNeeded()
            }
            .onChange(of: updateReminderEnabled) { _, enabled in
                guard enabled else {
                    updateState = .idle
                    return
                }
                Task { await checkForUpdates() }
            }
        }
    }

    private var appRow: some View {
        HStack(alignment: .center, spacing: 12) {
            Image(systemName: "app.badge")
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(Theme.accent)
                .frame(width: 34, height: 34)
                .background(Theme.accentSoft, in: RoundedRectangle(cornerRadius: 10, style: .continuous))

            VStack(alignment: .leading, spacing: 2) {
                Text("appInfo.name")
                    .font(.system(.headline, design: .rounded, weight: .semibold))
                Text("appInfo.nameDescription")
                    .font(.caption)
                    .foregroundStyle(AppTheme.textSecondary)
            }

            Spacer(minLength: 8)

            Text("appInfo.nameValue")
                .font(.footnote)
                .foregroundStyle(AppTheme.textSecondary)
        }
        .padding(16)
    }

    private var versionRow: some View {
        row {
            Text("appInfo.version")
                .font(.subheadline)
                .foregroundStyle(AppTheme.textSecondary)
        } trailing: {
            Text(verbatim: appVersion)
                .font(.subheadline.monospacedDigit())
                .foregroundStyle(AppTheme.textPrimary)
        }
    }

    private var updateContentRow: some View {
        VStack(alignment: .leading, spacing: 7) {
            Label("appInfo.updateContent", systemImage: "sparkles")
                .font(.subheadline.weight(.medium))
                .foregroundStyle(AppTheme.textPrimary)

            Text("appInfo.updateContentBody")
                .font(.footnote)
                .foregroundStyle(AppTheme.textSecondary)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(16)
    }

    private var updateReminderRow: some View {
        VStack(alignment: .leading, spacing: 7) {
            Toggle("appInfo.updateReminder", isOn: $updateReminderEnabled)
                .toggleStyle(MoteCompactToggleStyle())

            updateStatus
        }
        .padding(16)
    }

    @ViewBuilder
    private var updateStatus: some View {
        switch updateState {
        case .idle:
            Text(updateReminderEnabled ? "appInfo.updateReminderCaption" : "appInfo.updateReminderOff")
                .font(.caption2)
                .foregroundStyle(AppTheme.textSecondary)
        case .checking:
            Label("appInfo.checking", systemImage: "arrow.triangle.2.circlepath")
                .font(.caption2)
                .foregroundStyle(AppTheme.textSecondary)
        case .upToDate:
            Label("appInfo.upToDate", systemImage: "checkmark.circle")
                .font(.caption2)
                .foregroundStyle(Theme.success)
        case .available(let tag):
            if let latestReleaseURL {
                Link(destination: latestReleaseURL) {
                    HStack(spacing: 4) {
                        Image(systemName: "arrow.down.circle.fill")
                        Text("appInfo.updateAvailable")
                        Text(verbatim: tag)
                        Image(systemName: "arrow.up.right")
                    }
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(Theme.accent)
                }
            } else {
                Text("appInfo.updateAvailable")
                    .font(.caption2)
                    .foregroundStyle(Theme.accent)
            }
        case .failed:
            Text("appInfo.checkFailed")
                .font(.caption2)
                .foregroundStyle(AppTheme.textSecondary)
        }
    }

    private var githubRow: some View {
        Link(destination: URL(string: "https://github.com/usxs/mote-app")!) {
            HStack(spacing: 10) {
                Image(systemName: "chevron.left.forwardslash.chevron.right")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(Theme.accent)
                    .frame(width: 20)
                Text("appInfo.github")
                    .font(.subheadline)
                    .foregroundStyle(AppTheme.textPrimary)
                Spacer(minLength: 8)
                Text("appInfo.githubValue")
                    .font(.caption)
                    .foregroundStyle(AppTheme.textSecondary)
                Image(systemName: "arrow.up.right")
                    .font(.system(size: 10, weight: .semibold))
                    .foregroundStyle(AppTheme.textSecondary.opacity(0.65))
            }
            .contentShape(Rectangle())
            .padding(16)
        }
        .buttonStyle(.plain)
    }

    private func row<Leading: View, Trailing: View>(
        @ViewBuilder leading: () -> Leading,
        @ViewBuilder trailing: () -> Trailing
    ) -> some View {
        HStack(spacing: 10) {
            leading()
            Spacer(minLength: 8)
            trailing()
        }
        .padding(16)
    }

    private var divider: some View {
        Divider()
            .overlay(Theme.separator.opacity(0.55))
            .padding(.leading, 16)
    }

    private var appVersion: String {
        let version = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1.0.0"
        let build = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "1"
        return "\(version) (\(build))"
    }

    private func checkForUpdatesIfNeeded() async {
        guard updateReminderEnabled else { return }
        await checkForUpdates()
    }

    private func checkForUpdates() async {
        guard updateState != .checking else { return }
        updateState = .checking
        latestReleaseURL = nil

        guard let url = URL(string: "https://api.github.com/repos/usxs/mote-app/releases/latest") else {
            updateState = .failed
            return
        }

        var request = URLRequest(url: url)
        request.setValue("application/vnd.github+json", forHTTPHeaderField: "Accept")
        request.setValue("Mote-iOS/\(appVersion)", forHTTPHeaderField: "User-Agent")

        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, http.statusCode == 200 else {
                updateState = .failed
                return
            }
            let release = try JSONDecoder().decode(GitHubRelease.self, from: data)
            latestReleaseURL = URL(string: release.htmlURL)
            updateState = isNewer(release.tagName) ? .available(release.tagName) : .upToDate
        } catch {
            updateState = .failed
        }
    }

    private func isNewer(_ tag: String) -> Bool {
        let remote = versionComponents(tag)
        let current = versionComponents(
            Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1.0.0"
        )
        let count = max(remote.count, current.count)
        for index in 0..<count {
            let lhs = index < remote.count ? remote[index] : 0
            let rhs = index < current.count ? current[index] : 0
            if lhs != rhs {
                return lhs > rhs
            }
        }
        return false
    }

    private func versionComponents(_ value: String) -> [Int] {
        let cleaned = value.trimmingCharacters(in: CharacterSet(charactersIn: "vV"))
        return cleaned.split(separator: ".").map { component in
            Int(component.prefix { $0.isNumber }) ?? 0
        }
    }
}

private struct GitHubRelease: Decodable {
    let tagName: String
    let htmlURL: String

    enum CodingKeys: String, CodingKey {
        case tagName = "tag_name"
        case htmlURL = "html_url"
    }
}
