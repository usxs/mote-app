import SwiftUI

struct MomentImageRef: Identifiable {
    let id = UUID()
    let path: String
}

struct MomentImagePreview: View {
    let path: String
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()

            AuthorizedAsyncImage(path: path, contentMode: .fit) {
                ProgressView()
                    .tint(.white)
            }
            .padding(.horizontal, 8)

            VStack {
                HStack {
                    Spacer()
                    Button {
                        dismiss()
                    } label: {
                        Image(systemName: "xmark")
                            .font(.system(size: 14, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(width: 34, height: 34)
                            .background(.black.opacity(0.42), in: Circle())
                    }
                    .accessibilityLabel(Text("common.close"))
                }
                Spacer()
            }
            .padding(18)
        }
    }
}
