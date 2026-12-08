import SwiftUI

/// The app mark used inside the app. It is the same artwork as the AppIcon,
/// so the launch/setup screens and the Home Screen icon stay visually identical.
struct LogoMark: View {
    var size: CGFloat = 48

    private var cornerRadius: CGFloat { size * 0.225 }

    var body: some View {
        Image("MoteLogo")
            .resizable()
            .scaledToFit()
            .frame(width: size, height: size)
            .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
            .overlay {
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .strokeBorder(Color.black.opacity(0.08), lineWidth: max(0.5, size * 0.01))
            }
            .shadow(color: Color.black.opacity(0.08), radius: size * 0.08, y: size * 0.025)
            .accessibilityHidden(true)
    }
}
