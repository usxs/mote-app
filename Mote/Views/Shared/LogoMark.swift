import SwiftUI

struct LogoMark: View {
    var size: CGFloat = 48

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.27, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [Theme.accent, Theme.accentDeep],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )

            Circle()
                .fill(AppTheme.onAccent.opacity(0.94))
                .frame(width: size * 0.21)
                .offset(x: -size * 0.15, y: -size * 0.13)

            Circle()
                .fill(AppTheme.onAccent.opacity(0.76))
                .frame(width: size * 0.16)
                .offset(x: size * 0.14, y: -size * 0.01)

            Circle()
                .fill(AppTheme.onAccent.opacity(0.56))
                .frame(width: size * 0.11)
                .offset(x: -size * 0.01, y: size * 0.19)
        }
        .frame(width: size, height: size)
        .accessibilityHidden(true)
    }
}
