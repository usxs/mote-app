import SwiftUI

enum AdminContentStatus {
    static func key(_ status: String) -> LocalizedStringKey {
        status == "published" ? "common.published" : "common.draft"
    }

    static func color(_ status: String) -> Color {
        status == "published" ? Theme.success : Theme.warning
    }
}

enum AdminCommentStatus {
    static func key(_ status: String) -> LocalizedStringKey {
        switch status {
        case "approved":
            return "common.approved"
        case "spam":
            return "common.spam"
        case "rejected":
            return "common.rejected"
        default:
            return "common.pending"
        }
    }

    static func color(_ status: String) -> Color {
        switch status {
        case "approved":
            return Theme.success
        case "pending":
            return Theme.warning
        case "spam":
            return .secondary
        default:
            return AppTheme.accent
        }
    }
}

extension Int64 {
    var adminDate: Date? {
        guard self > 0 else { return nil }
        return Date(timeIntervalSince1970: TimeInterval(self))
    }

    func adminDateText(time: Bool = false) -> String {
        guard let date = adminDate else {
            return String(localized: "common.notAvailable")
        }
        return time
            ? date.formatted(date: .abbreviated, time: .shortened)
            : date.formatted(date: .abbreviated, time: .omitted)
    }
}

struct AdminLoadingCard: View {
    var body: some View {
        HStack(spacing: 10) {
            ProgressView()
                .controlSize(.small)
                .tint(Theme.accent)
            Text("common.loading")
                .font(.footnote)
                .foregroundStyle(AppTheme.textSecondary)
            Spacer(minLength: 0)
        }
        .moteCard()
    }
}

struct AdminErrorCard: View {
    let message: String
    var retry: (() -> Void)?

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .top, spacing: 10) {
                Image(systemName: "exclamationmark.triangle.fill")
                    .foregroundStyle(Theme.warning)
                Text(message)
                    .font(.footnote)
                    .fixedSize(horizontal: false, vertical: true)
                Spacer(minLength: 0)
            }

            if let retry {
                Button("common.retry", action: retry)
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(Theme.accent)
                    .buttonStyle(MotePressableButtonStyle(pressedScale: 0.94, pressedOpacity: 0.68))
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(14)
        .background(Theme.warning.opacity(0.09), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
    }
}

struct AdminEmptyCard: View {
    let icon: String
    let title: LocalizedStringKey
    let message: LocalizedStringKey

    var body: some View {
        VStack(spacing: 10) {
            Image(systemName: icon)
                .font(.system(size: 24, weight: .medium))
                .foregroundStyle(Theme.accent)
                .frame(width: 52, height: 52)
                .background(Theme.accentSoft, in: RoundedRectangle(cornerRadius: 15, style: .continuous))

            Text(title)
                .font(.system(.subheadline, weight: .semibold))
            Text(message)
                .font(.footnote)
                .foregroundStyle(AppTheme.textSecondary)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 24)
        .moteCard()
    }
}

struct AdminFilterPill: View {
    let title: LocalizedStringKey
    let isSelected: Bool
    let action: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(isSelected ? AppTheme.onAccent : AppTheme.textPrimary)
                .padding(.horizontal, 12)
                .padding(.vertical, 7)
                .background(isSelected ? Theme.accent : Theme.raisedFill, in: Capsule())
                .contentShape(Capsule())
                .animation(reduceMotion ? nil : MoteMotion.quick, value: isSelected)
        }
        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.95, pressedOpacity: 0.85))
    }
}

struct AdminLoadMoreButton: View {
    let isLoading: Bool
    let action: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        Button(action: action) {
            HStack(spacing: 7) {
                if isLoading {
                    ProgressView()
                        .controlSize(.small)
                        .tint(Theme.accent)
                        .moteTransition(.opacity, reduceMotion: reduceMotion)
                }
                Text("common.loadMore")
            }
            .font(.system(.footnote, weight: .semibold))
            .foregroundStyle(Theme.accent)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 11)
            .contentShape(Rectangle())
            .moteAnimation(MoteMotion.quick, value: isLoading, reduceMotion: reduceMotion)
        }
        .buttonStyle(MotePressableButtonStyle(pressedScale: 0.99, pressedOpacity: 0.7))
        .disabled(isLoading)
    }
}
