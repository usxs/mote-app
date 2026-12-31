import SwiftUI
import UIKit

enum Theme {
    static let accent = AppTheme.accent
    static let accentDeep = AppTheme.accent
    static let accentSoft = AppTheme.accentSoft
    static let warning = AppTheme.warning
    static let success = AppTheme.success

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

    static let cardRadius: CGFloat = 16
}

// MARK: - Motion

/// 统一动效规范：所有界面动效复用此处的时长与曲线，不散落魔法数字。
enum MoteMotion {
    /// 短反馈：按压、开关、浮层收起、即时状态变化。
    static let quick = Animation.easeOut(duration: quickDuration)
    /// 常规：内容出现/消失、列表增删、筛选切换、提示条。
    static let standard = Animation.easeOut(duration: standardDuration)
    /// 轻量弹性：面板、内容展开、页面级切换。
    static let spring = Animation.spring(response: 0.34, dampingFraction: 0.82)
    /// 紧凑弹性：按压缩放。
    static let press = Animation.spring(response: 0.22, dampingFraction: 0.72)
    static let pulse = Animation.easeInOut(duration: 0.9).repeatForever(autoreverses: true)

    static let quickDuration: Double = 0.15
    static let standardDuration: Double = 0.25
}

/// 在「减弱动态效果」开启时跳过动画，直接落到终态。
@MainActor
func moteAnimate(
    _ animation: Animation? = MoteMotion.standard,
    reduceMotion: Bool,
    _ body: () -> Void
) {
    withAnimation(reduceMotion ? nil : animation, body)
}

extension View {
    /// 绑定到状态值的动画，尊重「减弱动态效果」。
    func moteAnimation<V: Equatable>(
        _ animation: Animation?,
        value: V,
        reduceMotion: Bool
    ) -> some View {
        self.animation(reduceMotion ? nil : animation, value: value)
    }

    /// 内容出现/消失过渡；减弱动态效果时仅保留透明度变化，不产生位移或缩放。
    func moteTransition(_ transition: AnyTransition, reduceMotion: Bool) -> some View {
        self.transition(reduceMotion ? .opacity : transition)
    }
}

/// 按钮按压视觉反馈：轻微缩放 + 透明度，不改变点击区域。
private struct MotePressFeedback<Label: View>: View {
    let isPressed: Bool
    let label: Label
    var scale: CGFloat = 0.98
    var opacity: Double = 1

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        label
            .scaleEffect(reduceMotion || !isPressed ? 1 : scale)
            .opacity(isPressed ? opacity : 1)
            .animation(reduceMotion ? nil : MoteMotion.press, value: isPressed)
    }
}

/// 卡片 / 行级按钮的统一按压反馈。
struct MotePressableButtonStyle: ButtonStyle {
    var pressedScale: CGFloat = 0.98
    var pressedOpacity: Double = 0.86

    func makeBody(configuration: Configuration) -> some View {
        MotePressFeedback(
            isPressed: configuration.isPressed,
            label: configuration.label,
            scale: pressedScale,
            opacity: pressedOpacity
        )
    }
}

struct MoteCardModifier: ViewModifier {
    var padding: CGFloat = 16

    func body(content: Content) -> some View {
        content
            .padding(padding)
            .background(Theme.card, in: RoundedRectangle(cornerRadius: Theme.cardRadius, style: .continuous))
            .overlay {
                RoundedRectangle(cornerRadius: Theme.cardRadius, style: .continuous)
                    .strokeBorder(Theme.separator.opacity(0.5), lineWidth: 0.5)
            }
    }
}

extension View {
    func moteCard(padding: CGFloat = 16) -> some View {
        modifier(MoteCardModifier(padding: padding))
    }
}


struct MoteCompactToggleStyle: ToggleStyle {
    func makeBody(configuration: Configuration) -> some View {
        MoteCompactToggleBody(configuration: configuration)
    }

    private struct MoteCompactToggleBody: View {
        let configuration: ToggleStyleConfiguration
        @Environment(\.accessibilityReduceMotion) private var reduceMotion

        var body: some View {
            Button {
                moteAnimate(MoteMotion.quick, reduceMotion: reduceMotion) {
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
                        .fill(configuration.isOn ? Theme.accent : Theme.separator.opacity(0.45))
                        .frame(width: 51, height: 31)
                        .overlay(alignment: configuration.isOn ? .trailing : .leading) {
                            Circle()
                                .fill(Color.white)
                                .frame(width: 27, height: 27)
                                .padding(2)
                        }
                        .animation(reduceMotion ? nil : MoteMotion.quick, value: configuration.isOn)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(MotePressableButtonStyle(pressedScale: 0.99, pressedOpacity: 0.8))
            .accessibilityValue(configuration.isOn ? Text("common.on") : Text("common.off"))
        }
    }
}

struct MotePrimaryButtonStyle: ButtonStyle {
    var fullWidth = false

    func makeBody(configuration: Configuration) -> some View {
        MotePressFeedback(
            isPressed: configuration.isPressed,
            label: configuration.label
                .font(.system(.subheadline, weight: .semibold))
                .foregroundStyle(AppTheme.onAccent)
                .padding(.horizontal, 18)
                .padding(.vertical, 12)
                .frame(maxWidth: fullWidth ? .infinity : nil)
                .background(
                    Theme.accent.opacity(configuration.isPressed ? 0.82 : 1),
                    in: RoundedRectangle(cornerRadius: 12, style: .continuous)
                )
                .contentShape(RoundedRectangle(cornerRadius: 12, style: .continuous)),
            scale: 0.97
        )
    }
}

struct MoteSecondaryButtonStyle: ButtonStyle {
    var fullWidth = false
    var tint: Color = AppTheme.textPrimary

    func makeBody(configuration: Configuration) -> some View {
        MotePressFeedback(
            isPressed: configuration.isPressed,
            label: configuration.label
                .font(.system(.subheadline, weight: .semibold))
                .foregroundStyle(tint)
                .padding(.horizontal, 18)
                .padding(.vertical, 12)
                .frame(maxWidth: fullWidth ? .infinity : nil)
                .background(
                    Theme.raisedFill.opacity(configuration.isPressed ? 0.72 : 1),
                    in: RoundedRectangle(cornerRadius: 12, style: .continuous)
                )
                .contentShape(RoundedRectangle(cornerRadius: 12, style: .continuous)),
            scale: 0.97
        )
    }
}

struct MoteIconButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        MotePressFeedback(
            isPressed: configuration.isPressed,
            label: configuration.label
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(AppTheme.textPrimary)
                .frame(width: 36, height: 36)
                .background(
                    Theme.raisedFill.opacity(configuration.isPressed ? 0.7 : 1),
                    in: Circle()
                )
                .contentShape(Circle()),
            scale: 0.92
        )
    }
}

struct MoteSectionTitle: View {
    let title: LocalizedStringKey
    var subtitle: LocalizedStringKey?

    var body: some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(title)
                .font(AppTheme.displayFont(size: 17, relativeTo: .headline))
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
                .font(.system(.caption2, weight: .semibold))
        }
        .foregroundStyle(color)
        .padding(.horizontal, 9)
        .padding(.vertical, 4)
        .background(color.opacity(0.12), in: Capsule())
    }
}
