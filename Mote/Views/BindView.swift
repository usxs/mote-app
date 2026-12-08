import SwiftUI

struct BindView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @StateObject private var viewModel = BindViewModel()

    @State private var showScanner = false
    @State private var showManualBind = false

    var isRebind = false
    var onBound: (() -> Void)?

    var body: some View {
        ZStack {
            background
            ScrollView {
                VStack(alignment: .leading, spacing: 22) {
                    brandHeader
                    intro
                    warningCard
                    actionColumn

                    VStack(alignment: .leading, spacing: 10) {
                        featureRow(icon: "key.horizontal", text: "bind.feature.keychain")
                        featureRow(icon: "person.badge.key", text: "bind.feature.noPassword")
                        featureRow(icon: "1.circle", text: "bind.feature.singleSite")
                    }
                    .padding(.top, 2)

                    Text("bind.footer")
                        .font(.caption)
                        .foregroundStyle(AppTheme.textSecondary.opacity(0.68))
                        .padding(.top, 4)
                }
                .frame(maxWidth: 560, alignment: .leading)
                .padding(.horizontal, 24)
                .padding(.top, 18)
                .padding(.bottom, 30)
                .frame(maxWidth: .infinity)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .fullScreenCover(isPresented: $showScanner) {
            VisionScannerView { code in
                let error = await viewModel.bind(rawPayload: code, session: session)
                if error == nil {
                    showScanner = false
                    onBound?()
                }
                return error
            }
        }
        .sheet(isPresented: $showManualBind) {
            ManualBindView(
                viewModel: viewModel,
                session: session,
                initialURL: session.site?.baseURL.absoluteString ?? ""
            ) {
                showManualBind = false
                onBound?()
            }
        }
    }

    private var headlineKey: LocalizedStringKey {
        isRebind ? "bind.rebindTitle" : "bind.title"
    }

    private var subtitleKey: LocalizedStringKey {
        isRebind ? "bind.rebindSubtitle" : "bind.subtitle"
    }

    private var background: some View {
        ZStack {
            Theme.groupedBackground
            LinearGradient(
                colors: [Theme.accent.opacity(0.14), Theme.groupedBackground.opacity(0)],
                startPoint: .topLeading,
                endPoint: .center
            )
        }
        .ignoresSafeArea()
    }

    private var brandHeader: some View {
        HStack(spacing: 14) {
            LogoMark(size: 56)
            VStack(alignment: .leading, spacing: 2) {
                Text(verbatim: "Mote")
                    .font(.system(.largeTitle, design: .rounded, weight: .bold))
                Text("bind.appSubtitle")
                    .font(.subheadline)
                    .foregroundStyle(AppTheme.textSecondary)
            }
            Spacer(minLength: 0)
        }
    }

    private var intro: some View {
        VStack(alignment: .leading, spacing: 7) {
            Text(headlineKey)
                .font(.system(.title2, design: .rounded, weight: .bold))
            Text(subtitleKey)
                .font(.callout)
                .foregroundStyle(AppTheme.textSecondary)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    private var actionColumn: some View {
        VStack(alignment: .leading, spacing: 16) {
            if let notice = session.notice {
                noticeBanner(notice)
            }

            VStack(alignment: .leading, spacing: 16) {
                HStack {
                    VStack(alignment: .leading, spacing: 3) {
                        Text("bind.scanTitle")
                            .font(.system(.headline, design: .rounded, weight: .semibold))
                        Text("bind.scanSubtitle")
                            .font(.footnote)
                            .foregroundStyle(AppTheme.textSecondary)
                    }
                    Spacer()
                    Image(systemName: "qrcode.viewfinder")
                        .font(.system(size: 22, weight: .medium))
                        .foregroundStyle(Theme.accent)
                        .frame(width: 46, height: 46)
                        .background(Theme.accentSoft, in: RoundedRectangle(cornerRadius: 13, style: .continuous))
                }

                Button {
                    viewModel.clearError()
                    showScanner = true
                } label: {
                    Label("bind.scanButton", systemImage: "camera.viewfinder")
                }
                .buttonStyle(MotePrimaryButtonStyle(fullWidth: true))
                .disabled(viewModel.isBusy)

                Button {
                    viewModel.clearError()
                    if viewModel.manualURL.isEmpty {
                        viewModel.manualURL = session.site?.baseURL.absoluteString ?? ""
                    }
                    showManualBind = true
                } label: {
                    Label("bind.manualButton", systemImage: "keyboard")
                }
                .buttonStyle(MoteSecondaryButtonStyle(fullWidth: true))
                .disabled(viewModel.isBusy)

                Divider()
                    .overlay(Theme.separator.opacity(0.6))

                HStack(alignment: .top, spacing: 9) {
                    Image(systemName: "info.circle")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(AppTheme.textSecondary)
                    Text("bind.scanHelp")
                        .font(.caption)
                        .foregroundStyle(AppTheme.textSecondary)
                        .fixedSize(horizontal: false, vertical: true)
                }

                if let error = viewModel.errorMessage {
                    inlineError(error)
                }
            }
            .moteCard(padding: 20)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var warningCard: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: "exclamationmark.shield.fill")
                .font(.system(size: 19, weight: .semibold))
                .foregroundStyle(Theme.warning)
            VStack(alignment: .leading, spacing: 5) {
                Text("bind.securityTitle")
                    .font(.system(.subheadline, design: .rounded, weight: .semibold))
                Text("bind.securityWarning")
                    .font(.footnote)
                    .foregroundStyle(AppTheme.textSecondary)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Theme.warning.opacity(0.09), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay {
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .strokeBorder(Theme.warning.opacity(0.22), lineWidth: 0.5)
        }
    }

    private func featureRow(icon: String, text: LocalizedStringKey) -> some View {
        HStack(spacing: 10) {
            Image(systemName: icon)
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(Theme.accent)
                .frame(width: 28, height: 28)
                .background(Theme.accentSoft, in: Circle())
            Text(text)
                .font(.subheadline)
                .foregroundStyle(AppTheme.textSecondary)
        }
    }

    private func noticeBanner(_ message: String) -> some View {
        HStack(alignment: .top, spacing: 9) {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundStyle(Theme.warning)
            Text(message)
                .font(.footnote)
                .foregroundStyle(AppTheme.textPrimary)
                .fixedSize(horizontal: false, vertical: true)
        }
        .padding(13)
        .background(Theme.warning.opacity(0.1), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
    }

    private func inlineError(_ message: String) -> some View {
        Label {
            Text(message)
                .fixedSize(horizontal: false, vertical: true)
        } icon: {
            Image(systemName: "exclamationmark.circle.fill")
        }
        .font(.footnote)
        .foregroundStyle(AppTheme.accent)
    }
}
