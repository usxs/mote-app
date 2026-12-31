import SwiftUI

struct MoreView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @State private var showRebind = false
    @State private var showUnbindConfirmation = false
    @State private var showAppInfo: Bool
    @State private var showMediaLibrary = false
    @State private var showPages = false
    @State private var showNav = false

    init() {
        #if DEBUG
        _showAppInfo = State(initialValue: ProcessInfo.processInfo.environment["MOTE_DEBUG_ABOUT"] == "1")
        #else
        _showAppInfo = State(initialValue: false)
        #endif
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    header

                    if let notice = session.notice {
                        noticeBanner(notice)
                            .moteTransition(.move(edge: .top).combined(with: .opacity), reduceMotion: reduceMotion)
                    }

                    VStack(alignment: .leading, spacing: 16) {
                        siteCard
                        managementCard
                        appInfoEntry
                        unbindCard
                    }
                }
                .frame(maxWidth: 620, alignment: .leading)
                .padding(.horizontal, 20)
                .padding(.top, 12)
                .padding(.bottom, 92)
                .frame(maxWidth: .infinity)
                .moteAnimation(MoteMotion.standard, value: session.notice, reduceMotion: reduceMotion)
            }
            .background(Theme.groupedBackground)
            .scrollBounceBehavior(.basedOnSize)
            .refreshable {
                await session.refresh()
            }
            .toolbar(.hidden, for: .navigationBar)
            .fullScreenCover(isPresented: $showRebind) {
                BindView(isRebind: true) {
                    showRebind = false
                }
            }
            .fullScreenCover(isPresented: $showMediaLibrary) {
                MediaLibraryView()
                    .environmentObject(session)
            }
            .sheet(isPresented: $showAppInfo) {
                AppInfoView()
            }
            .sheet(isPresented: $showPages) {
                PagesView()
                    .environmentObject(session)
            }
            .sheet(isPresented: $showNav) {
                NavManagementView()
                    .environmentObject(session)
            }
            .confirmationDialog(
                "more.unbindTitle",
                isPresented: $showUnbindConfirmation,
                titleVisibility: .visible
            ) {
                Button("more.unbindConfirm", role: .destructive) {
                    session.unbind()
                }
                Button("common.cancel", role: .cancel) {}
            } message: {
                Text("more.unbindMessage")
            }
            .onReceive(NotificationCenter.default.publisher(for: .moteOpenMedia)) { _ in
                showMediaLibrary = true
            }
            .onReceive(NotificationCenter.default.publisher(for: .moteOpenPages)) { _ in
                showPages = true
            }
            .onReceive(NotificationCenter.default.publisher(for: .moteOpenNav)) { _ in
                showNav = true
            }
            .onChange(of: session.site) { _, _ in
                if showRebind {
                    showRebind = false
                }
            }
        }
    }

    private var header: some View {
        Text("more.title")
            .font(AppTheme.displayFont(size: 34, relativeTo: .largeTitle))
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.bottom, 2)
    }

    private var siteCard: some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack(alignment: .center, spacing: 12) {
                Group {
                    if session.logoPath != nil {
                        AuthorizedAsyncImage(path: session.logoPath) {
                            LogoMark(size: 46)
                        }
                    } else {
                        LogoMark(size: 46)
                    }
                }
                .frame(width: 46, height: 46)
                .clipShape(RoundedRectangle(cornerRadius: 13, style: .continuous))
                .overlay {
                    RoundedRectangle(cornerRadius: 13, style: .continuous)
                        .strokeBorder(Theme.separator.opacity(0.35), lineWidth: 0.5)
                }

                VStack(alignment: .leading, spacing: 3) {
                    Text(session.siteTitle)
                        .font(.system(.title3, weight: .bold))
                        .lineLimit(1)
                    Text(session.domain)
                        .font(.footnote)
                        .foregroundStyle(AppTheme.textSecondary)
                        .lineLimit(1)
                }

                Spacer(minLength: 12)

                MoteStatusPill(text: "more.connected", color: Theme.success)
            }

            Divider()
                .overlay(Theme.separator.opacity(0.55))

            VStack(spacing: 10) {
                detailRow("globe", label: "dashboard.siteURL", value: session.site?.baseURL.absoluteString ?? "-")
                detailRow("key", label: "more.authScope", value: String(localized: "dashboard.scope.write"))
                detailRow(
                    "clock",
                    label: "dashboard.lastSync",
                    value: session.lastRefreshed?.formatted(date: .abbreviated, time: .shortened)
                        ?? String(localized: "dashboard.neverSynced")
                )
            }

            HStack(spacing: 10) {
                Button {
                    showRebind = true
                } label: {
                    Label("more.rebind", systemImage: "qrcode.viewfinder")
                }
                .buttonStyle(MoteSecondaryButtonStyle())

                Button(role: .destructive) {
                    showUnbindConfirmation = true
                } label: {
                    Label("more.unbind", systemImage: "iphone.slash")
                }
                .buttonStyle(MoteSecondaryButtonStyle(tint: AppTheme.accent))
            }
        }
        .moteCard()
    }

    private var managementCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            MoteSectionTitle(title: "more.management", subtitle: "more.managementSubtitle")

            managementRow(
                icon: "photo.on.rectangle.angled",
                title: "more.media",
                detail: "more.mediaDetail"
            ) {
                showMediaLibrary = true
            }
            Divider().overlay(Theme.separator.opacity(0.55))
            managementRow(
                icon: "doc.text",
                title: "pages.title",
                detail: "more.pagesDetail"
            ) {
                showPages = true
            }
            Divider().overlay(Theme.separator.opacity(0.55))
            managementRow(
                icon: "list.bullet",
                title: "nav.title",
                detail: "more.navDetail"
            ) {
                showNav = true
            }
        }
        .moteCard()
    }

    private func managementRow(
        icon: String,
        title: LocalizedStringKey,
        detail: LocalizedStringKey,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack(spacing: 11) {
                Image(systemName: icon)
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(Theme.accent)
                    .frame(width: 30, height: 30)
                    .background(Theme.accentSoft, in: RoundedRectangle(cornerRadius: 9, style: .continuous))

                VStack(alignment: .leading, spacing: 1) {
                    Text(title)
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(AppTheme.textPrimary)
                    Text(detail)
                        .font(.caption2)
                        .foregroundStyle(AppTheme.textSecondary)
                }

                Spacer(minLength: 8)

                Image(systemName: "chevron.right")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(AppTheme.textSecondary.opacity(0.65))
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.985, pressedOpacity: 0.75))
    }

    private var appInfoEntry: some View {
        Button {
            showAppInfo = true
        } label: {
            HStack(spacing: 11) {
                Image(systemName: "info.circle")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(Theme.accent)
                    .frame(width: 30, height: 30)
                    .background(Theme.accentSoft, in: RoundedRectangle(cornerRadius: 9, style: .continuous))

                VStack(alignment: .leading, spacing: 1) {
                    Text("more.appInfo")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(AppTheme.textPrimary)
                    Text("more.appInfoEntrySubtitle")
                        .font(.caption2)
                        .foregroundStyle(AppTheme.textSecondary)
                }

                Spacer(minLength: 8)

                Image(systemName: "chevron.right")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(AppTheme.textSecondary.opacity(0.65))
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.985, pressedOpacity: 0.75))
        .moteCard()
    }

    private var unbindCard: some View {
        HStack(alignment: .top, spacing: 11) {
            Image(systemName: "iphone.slash")
                .font(.system(size: 16, weight: .semibold))
                .foregroundStyle(AppTheme.accent)

            VStack(alignment: .leading, spacing: 3) {
                Text("more.unbindCardTitle")
                    .font(.system(.subheadline, weight: .semibold))
                Text("more.unbindCardBody")
                    .font(.footnote)
                    .foregroundStyle(AppTheme.textSecondary)
                    .fixedSize(horizontal: false, vertical: true)
                Button("more.unbind", role: .destructive) {
                    showUnbindConfirmation = true
                }
                .font(.footnote.weight(.semibold))
                .buttonStyle(MotePressableButtonStyle(pressedScale: 0.94, pressedOpacity: 0.65))
                .padding(.top, 2)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(AppTheme.accentSoft, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
    }

    private func detailRow(_ icon: String, label: LocalizedStringKey, value: String) -> some View {
        HStack(alignment: .top, spacing: 9) {
            Image(systemName: icon)
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(Theme.accent)
                .frame(width: 16)
            Text(label)
                .font(.footnote)
                .foregroundStyle(AppTheme.textSecondary)
            Spacer(minLength: 10)
            Text(value)
                .font(.footnote)
                .multilineTextAlignment(.trailing)
                .lineLimit(2)
                .textSelection(.enabled)
        }
    }

    private func noticeBanner(_ message: String) -> some View {
        HStack(alignment: .top, spacing: 9) {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundStyle(Theme.warning)
            Text(message)
                .font(.footnote)
                .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: 0)
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Theme.warning.opacity(0.1), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
    }
}
