import SwiftUI

struct MomentImageRef: Identifiable {
    let id = UUID()
    let path: String
}

struct MomentImagePreview: View {
    let path: String
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @State private var scale: CGFloat = 1
    @State private var baseScale: CGFloat = 1
    @State private var offset: CGSize = .zero
    @State private var panOffset: CGSize = .zero
    @State private var dismissOffset: CGFloat = 0

    private let maximumScale: CGFloat = 4

    private var backgroundOpacity: Double {
        guard scale <= 1.01 else { return 1 }
        return max(0.55, 1 - Double(dismissOffset) / 480)
    }

    var body: some View {
        ZStack {
            Color.black
                .opacity(backgroundOpacity)
                .ignoresSafeArea()

            AuthorizedAsyncImage(path: path, contentMode: .fit) {
                ProgressView()
                    .tint(.white)
            }
            .padding(.horizontal, 8)
            .scaleEffect(scale)
            .offset(
                x: offset.width + panOffset.width,
                y: offset.height + panOffset.height + dismissOffset
            )
            .simultaneousGesture(magnificationGesture)
            .simultaneousGesture(dragGesture)
            .onTapGesture(count: 2) {
                toggleZoom()
            }

            VStack {
                HStack {
                    Spacer()
                    Button {
                        dismiss()
                    } label: {
                        Image(systemName: "xmark")
                            .font(.system(size: 14, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(width: 40, height: 40)
                            .background(.black.opacity(0.42), in: Circle())
                            .contentShape(Circle())
                    }
                    .buttonStyle(MotePressableButtonStyle(pressedScale: 0.9, pressedOpacity: 0.7))
                    .accessibilityLabel(Text("common.close"))
                }
                Spacer()
            }
            .padding(18)
        }
        .presentationBackground(.clear)
    }

    private var magnificationGesture: some Gesture {
        MagnifyGesture()
            .onChanged { value in
                scale = min(max(baseScale * value.magnification, 1), maximumScale)
            }
            .onEnded { _ in
                baseScale = scale
                if scale <= 1.02 {
                    moteAnimate(MoteMotion.quick, reduceMotion: reduceMotion) {
                        scale = 1
                        baseScale = 1
                        offset = .zero
                        panOffset = .zero
                    }
                } else {
                    offset = clamped(offset)
                }
            }
    }

    private var dragGesture: some Gesture {
        DragGesture()
            .onChanged { value in
                if scale > 1.02 {
                    panOffset = value.translation
                } else {
                    dismissOffset = max(0, value.translation.height)
                }
            }
            .onEnded { value in
                if scale > 1.02 {
                    offset = clamped(CGSize(
                        width: offset.width + value.translation.width,
                        height: offset.height + value.translation.height
                    ))
                    panOffset = .zero
                } else if value.translation.height > 120 || value.predictedEndTranslation.height > 240 {
                    dismiss()
                } else {
                    moteAnimate(MoteMotion.quick, reduceMotion: reduceMotion) {
                        dismissOffset = 0
                    }
                }
            }
    }

    private func toggleZoom() {
        moteAnimate(MoteMotion.quick, reduceMotion: reduceMotion) {
            if scale > 1.02 {
                scale = 1
                baseScale = 1
                offset = .zero
                panOffset = .zero
            } else {
                scale = 2.5
                baseScale = 2.5
            }
        }
    }

    private func clamped(_ value: CGSize) -> CGSize {
        let limit = max(0, (scale - 1) * 220)
        return CGSize(
            width: min(max(value.width, -limit), limit),
            height: min(max(value.height, -limit), limit)
        )
    }
}
