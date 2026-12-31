import SwiftUI

struct ManualBindView: View {
    @ObservedObject var viewModel: BindViewModel
    let session: SiteSessionStore
    let initialURL: String
    let onBound: () -> Void

    @Environment(\.dismiss) private var dismiss
    @FocusState private var focusedField: Field?
    @State private var isKeyVisible = false

    private enum Field {
        case url
        case key
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    header
                    formCard
                    if let error = viewModel.errorMessage {
                        errorBanner(error)
                    }
                    submitButton
                    securityNote
                }
                .frame(maxWidth: 620, alignment: .leading)
                .padding(.horizontal, 28)
                .padding(.vertical, 24)
                .frame(maxWidth: .infinity)
            }
            .scrollDismissesKeyboard(.interactively)
            .background(Theme.groupedBackground)
            .navigationTitle("bind.manual.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("common.cancel") {
                        dismiss()
                    }
                    .disabled(viewModel.isBusy)
                }
            }
        }
        .interactiveDismissDisabled(viewModel.isBusy)
        .onAppear {
            if viewModel.manualURL.isEmpty, !initialURL.isEmpty {
                viewModel.manualURL = initialURL
            }
        }
    }

    private var header: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: "key.horizontal.fill")
                .font(.system(size: 18, weight: .semibold))
                .foregroundStyle(Theme.accent)
                .frame(width: 42, height: 42)
                .background(Theme.accentSoft, in: RoundedRectangle(cornerRadius: 12, style: .continuous))

            VStack(alignment: .leading, spacing: 4) {
                Text("bind.manual.heading")
                    .font(.system(.title3, weight: .bold))
                Text("bind.manual.description")
                    .font(.footnote)
                    .foregroundStyle(AppTheme.textSecondary)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }

    private var formCard: some View {
        VStack(alignment: .leading, spacing: 16) {
            VStack(alignment: .leading, spacing: 7) {
                Text("bind.manual.urlLabel")
                    .font(.system(.footnote, weight: .semibold))
                    .foregroundStyle(AppTheme.textSecondary)
                TextField("bind.manual.urlPlaceholder", text: $viewModel.manualURL)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .keyboardType(.URL)
                    .submitLabel(.next)
                    .focused($focusedField, equals: .url)
                    .onSubmit { focusedField = .key }
                    .font(.system(.body, design: .monospaced))
                    .padding(.horizontal, 13)
                    .padding(.vertical, 11)
                    .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 11, style: .continuous))
                Text("bind.manual.urlHelp")
                    .font(.caption)
                    .foregroundStyle(AppTheme.textSecondary.opacity(0.68))
            }

            VStack(alignment: .leading, spacing: 7) {
                Text("bind.manual.keyLabel")
                    .font(.system(.footnote, weight: .semibold))
                    .foregroundStyle(AppTheme.textSecondary)

                HStack(spacing: 8) {
                    Group {
                        if isKeyVisible {
                            TextField("bind.manual.keyPlaceholder", text: $viewModel.manualKey)
                        } else {
                            SecureField("bind.manual.keyPlaceholder", text: $viewModel.manualKey)
                        }
                    }
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .textContentType(.password)
                    .submitLabel(.go)
                    .focused($focusedField, equals: .key)
                    .font(.system(.footnote, design: .monospaced))
                    .onSubmit { submit() }

                    Button {
                        isKeyVisible.toggle()
                    } label: {
                        Image(systemName: isKeyVisible ? "eye.slash" : "eye")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundStyle(AppTheme.textSecondary)
                            .frame(width: 32, height: 32)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(MotePressableButtonStyle(pressedScale: 0.85, pressedOpacity: 0.6))
                    .accessibilityLabel(
                        Text(
                            isKeyVisible
                                ? LocalizedStringKey("bind.manual.hideKey")
                                : LocalizedStringKey("bind.manual.showKey")
                        )
                    )
                }
                .padding(.horizontal, 13)
                .padding(.vertical, 11)
                .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 11, style: .continuous))

                Text("bind.manual.keyHelp")
                    .font(.caption)
                    .foregroundStyle(AppTheme.textSecondary.opacity(0.68))
            }

            if !initialURL.isEmpty {
                Text("bind.manual.replaceNote")
                    .font(.caption)
                    .foregroundStyle(Theme.warning)
            }
        }
        .moteCard(padding: 18)
    }

    private var submitButton: some View {
        Button {
            submit()
        } label: {
            HStack(spacing: 8) {
                if viewModel.isBusy {
                    ProgressView()
                        .controlSize(.small)
                        .tint(AppTheme.onAccent)
                }
                Text(
                    viewModel.isBusy
                        ? LocalizedStringKey("bind.manual.verifying")
                        : LocalizedStringKey("bind.manual.submit")
                )
            }
        }
        .buttonStyle(MotePrimaryButtonStyle(fullWidth: true))
        .disabled(!viewModel.canSubmitManual)
        .opacity(viewModel.canSubmitManual ? 1 : 0.55)
    }

    private var securityNote: some View {
        HStack(alignment: .top, spacing: 8) {
            Image(systemName: "lock.shield")
                .foregroundStyle(AppTheme.textSecondary)
            Text("bind.manual.securityNote")
                .font(.caption)
                .foregroundStyle(AppTheme.textSecondary)
                .fixedSize(horizontal: false, vertical: true)
        }
        .padding(.top, 2)
    }

    private func errorBanner(_ message: String) -> some View {
        Label {
            Text(message)
                .fixedSize(horizontal: false, vertical: true)
        } icon: {
            Image(systemName: "exclamationmark.triangle.fill")
        }
        .font(.footnote)
        .foregroundStyle(AppTheme.accent)
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(AppTheme.accentSoft, in: RoundedRectangle(cornerRadius: 11, style: .continuous))
    }

    private func submit() {
        guard viewModel.canSubmitManual else { return }
        focusedField = nil
        Task {
            let error = await viewModel.bindManually(session: session)
            if error == nil {
                dismiss()
                onBound()
            }
        }
    }
}
