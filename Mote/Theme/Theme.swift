import SwiftUI
import UIKit

enum Theme {
    static let accent = AppTheme.accent
    static let accentDeep = AppTheme.accent
    static let accentSoft = AppTheme.accentSoft
    static let warning = Color.orange
    static let success = Color.green

    static var groupedBackground: Color {
        AppTheme.background
    }

    static var card: Color {
        AppTheme.surface
    }

    static var separator: Color {
        AppTheme.divider
    }

    static var raisedFill: Color {
        AppTheme.raisedFill
    }

    static let cardRadius: CGFloat = 14
}

struct MoteCardModifier: ViewModifier {
    var padding: CGFloat = 16

    @Environment(\.colorScheme) private var colorScheme

    func body(content: Content) -> some View {
        content
            .padding(padding)
            .background(Theme.card, in: RoundedRectangle(cornerRadius: Theme.cardRadius, style: .continuous))
            .overlay {
                RoundedRectangle(cornerRadius: Theme.cardRadius, style: .continuous)
                    .strokeBorder(Theme.separator, lineWidth: 0.5)
            }
            .shadow(
                color: colorScheme == .dark ? .clear : .black.opacity(0.035),
                radius: 12,
                x: 0,
                y: 4
            )
    }
}

extension View {
    func moteCard(padding: CGFloat = 16) -> some View {
        modifier(MoteCardModifier(padding: padding))
    }
}


struct MoteCompactToggleStyle: ToggleStyle {
    func makeBody(configuration: Configuration) -> some View {
        Button {
            withAnimation(.easeInOut(duration: 0.16)) {
                configuration.isOn.toggle()
            }
        } label: {
            HStack(spacing: 10) {
                configuration.label
                    .font(.subheadline)
                    .foregroundStyle(AppTheme.textPrimary)
                    .multilineTextAlignment(.leading)

                Spacer(minLength: 8)

                Capsule()
                    .fill(configuration.isOn ? Theme.accent : Theme.separator.opacity(0.8))
                    .frame(width: 38, height: 22)
                    .overlay(alignment: configuration.isOn ? .trailing : .leading) {
                        Circle()
                            .fill(Color.white)
                            .frame(width: 18, height: 18)
                            .shadow(color: .black.opacity(0.12), radius: 1, y: 1)
                            .padding(2)
                    }
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityValue(configuration.isOn ? Text("common.on") : Text("common.off"))
    }
}

struct MotePrimaryButtonStyle: ButtonStyle {
    var fullWidth = false

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.system(.subheadline, design: .rounded, weight: .semibold))
            .foregroundStyle(AppTheme.onAccent)
            .padding(.horizontal, 18)
            .padding(.vertical, 11)
            .frame(maxWidth: fullWidth ? .infinity : nil)
            .background(
                Theme.accent.opacity(configuration.isPressed ? 0.82 : 1),
                in: Capsule()
            )
            .contentShape(Capsule())
    }
}

struct MoteSecondaryButtonStyle: ButtonStyle {
    var fullWidth = false
    var tint: Color = AppTheme.textPrimary

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.system(.subheadline, design: .rounded, weight: .semibold))
            .foregroundStyle(tint)
            .padding(.horizontal, 18)
            .padding(.vertical, 11)
            .frame(maxWidth: fullWidth ? .infinity : nil)
            .background(
                Theme.raisedFill.opacity(configuration.isPressed ? 0.72 : 1),
                in: Capsule()
            )
            .contentShape(Capsule())
    }
}

struct MoteIconButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.system(size: 15, weight: .semibold))
            .foregroundStyle(AppTheme.textPrimary)
            .frame(width: 36, height: 36)
            .background(
                Theme.raisedFill.opacity(configuration.isPressed ? 0.7 : 1),
                in: Circle()
            )
            .contentShape(Circle())
    }
}

struct MoteSectionTitle: View {
    let title: LocalizedStringKey
    var subtitle: LocalizedStringKey?

    var body: some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(title)
                .font(.system(.headline, design: .serif, weight: .semibold))
                .foregroundStyle(AppTheme.textPrimary)
            if let subtitle {
                Text(subtitle)
                    .font(.footnote)
                    .foregroundStyle(AppTheme.textSecondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct MoteStatusPill: View {
    let text: LocalizedStringKey
    var color: Color = Theme.success

    var body: some View {
        HStack(spacing: 5) {
            Circle()
                .fill(color)
                .frame(width: 6, height: 6)
            Text(text)
                .font(.system(size: 11, weight: .semibold, design: .rounded))
        }
        .foregroundStyle(color)
        .padding(.horizontal, 9)
        .padding(.vertical, 5)
        .background(color.opacity(0.11), in: Capsule())
    }
}
