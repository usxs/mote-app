import SwiftUI

private enum ReviewSegment: String, CaseIterable, Identifiable {
    case comments
    case links

    var id: String { rawValue }

    var titleKey: LocalizedStringKey {
        switch self {
        case .comments: return "review.segment.comments"
        case .links: return "review.segment.links"
        }
    }
}

struct ReviewView: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var segment: ReviewSegment = .comments

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                Picker("review.title", selection: $segment) {
                    ForEach(ReviewSegment.allCases) { item in
                        Text(item.titleKey).tag(item)
                    }
                }
                .pickerStyle(.segmented)
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 8)

                ZStack {
                    switch segment {
                    case .comments:
                        CommentsView(embedded: true)
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                    case .links:
                        LinksView()
                            .moteTransition(.opacity, reduceMotion: reduceMotion)
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .moteAnimation(MoteMotion.standard, value: segment, reduceMotion: reduceMotion)
            }
            .sensoryFeedback(.selection, trigger: segment)
            .background(Theme.groupedBackground)
            .navigationTitle("review.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarBackground(AppTheme.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
        }
    }
}
