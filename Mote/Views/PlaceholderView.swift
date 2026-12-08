import SwiftUI

struct PlaceholderView: View {
    let title: LocalizedStringKey
    let message: LocalizedStringKey
    let symbol: String

    var body: some View {
        NavigationStack {
            ZStack {
                Theme.groupedBackground
                    .ignoresSafeArea()

                VStack(spacing: 16) {
                    Image(systemName: symbol)
                        .font(.system(size: 30, weight: .medium))
                        .foregroundStyle(Theme.accent)
                        .frame(width: 70, height: 70)
                        .background(Theme.accentSoft, in: RoundedRectangle(cornerRadius: 20, style: .continuous))

                    VStack(spacing: 6) {
                        Text(title)
                            .font(.system(.title2, design: .rounded, weight: .bold))
                        Text(message)
                            .font(.subheadline)
                            .foregroundStyle(AppTheme.textSecondary)
                            .multilineTextAlignment(.center)
                            .frame(maxWidth: 360)
                    }

                    Text("common.preparing")
                        .font(.system(size: 11, weight: .semibold, design: .rounded))
                        .foregroundStyle(AppTheme.textSecondary)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 5)
                        .background(Theme.raisedFill, in: Capsule())
                }
                .padding(28)
            }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}
