import SwiftUI

struct AppInfoView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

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
                    versionCheckRow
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
                await checkForUpdates()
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

            Text("appInfo.name")
                .font(.system(.headline, weight: .semibold))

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

    private var versionCheckRow: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 10) {
                Text("appInfo.versionCheck")
                    .font(.subheadline)
                    .foregroundStyle(AppTheme.textSecondary)
                Spacer(minLength: 8)
                updateStatus
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
            }
            .moteAnimation(MoteMotion.quick, value: updateState, reduceMotion: reduceMotion)

            if case .available(let tag) = updateState, let latestReleaseURL {
                Link(destination: latestReleaseURL) {
                    HStack(spacing: 6) {
                        Image(systemName: "arrow.down.circle.fill")
                        Text("appInfo.updateDownload \(tag)")
                        Spacer(minLength: 0)
                        Image(systemName: "arrow.up.right")
                    }
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(Theme.accent)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 10)
                    .background(Theme.accentSoft, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                    .contentShape(Rectangle())
                }
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.98, pressedOpacity: 0.8))
            }
        }
        .padding(16)
    }

    @ViewBuilder
    private var updateStatus: some View {
        switch updateState {
        case .idle:
            EmptyView()
        case .checking:
            HStack(spacing: 5) {
                ProgressView()
                    .controlSize(.mini)
                Text("appInfo.checking")
                    .font(.caption)
                    .foregroundStyle(AppTheme.textSecondary)
            }
        case .upToDate:
            Label("appInfo.upToDate", systemImage: "checkmark.circle")
                .font(.caption.weight(.medium))
                .foregroundStyle(Theme.success)
        case .available:
            Text("appInfo.updateAvailable")
                .font(.caption.weight(.medium))
                .foregroundStyle(Theme.accent)
        case .failed:
            Button {
                Task { await checkForUpdates() }
            } label: {
                Text("appInfo.checkFailed")
                    .font(.caption.weight(.medium))
                    .foregroundStyle(Theme.accent)
                    .contentShape(Rectangle())
            }
            .buttonStyle(MotePressableButtonStyle(pressedScale: 0.9, pressedOpacity: 0.6))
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
        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.985, pressedOpacity: 0.75))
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

    private var currentVersion: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1.0.0"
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
            updateState = isDifferentVersion(release.tagName) ? .available(release.tagName) : .upToDate
        } catch {
            updateState = .failed
        }
    }

    private func isDifferentVersion(_ tag: String) -> Bool {
        let remote = versionComponents(tag)
        let current = versionComponents(currentVersion)
        let count = max(remote.count, current.count)
        for index in 0..<count {
            let lhs = index < remote.count ? remote[index] : 0
            let rhs = index < current.count ? current[index] : 0
            if lhs != rhs {
                return true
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
