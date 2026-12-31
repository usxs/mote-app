import SwiftUI
import UIKit

@MainActor
final class ImageMemoryCache {
    static let shared = ImageMemoryCache()

    private let cache = NSCache<NSURL, UIImage>()

    private init() {
        cache.countLimit = 80
        cache.totalCostLimit = 64 * 1024 * 1024
    }

    func image(for url: URL) -> UIImage? {
        cache.object(forKey: url as NSURL)
    }

    func insert(_ image: UIImage, for url: URL) {
        let pixels = image.size.width * image.scale * image.size.height * image.scale
        cache.setObject(image, forKey: url as NSURL, cost: Int(pixels * 4))
    }
}

struct AuthorizedAsyncImage<Placeholder: View>: View {
    @EnvironmentObject private var session: SiteSessionStore
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private let path: String?
    private let contentMode: ContentMode
    private let placeholder: () -> Placeholder

    @State private var image: UIImage?
    @State private var isLoading = false
    @State private var didFail = false

    init(
        path: String?,
        contentMode: ContentMode = .fill,
        @ViewBuilder placeholder: @escaping () -> Placeholder
    ) {
        self.path = path
        self.contentMode = contentMode
        self.placeholder = placeholder
    }

    private var requestURL: URL? {
        session.mediaURL(for: path)
    }

    var body: some View {
        Group {
            if let image {
                Image(uiImage: image)
                    .resizable()
                    .aspectRatio(contentMode: contentMode)
                    .moteTransition(.opacity, reduceMotion: reduceMotion)
            } else {
                placeholder()
                    .overlay {
                        if isLoading {
                            ProgressView()
                                .controlSize(.small)
                                .tint(Theme.accent)
                                .moteTransition(.opacity, reduceMotion: reduceMotion)
                        }
                    }
            }
        }
        .moteAnimation(MoteMotion.quick, value: image != nil, reduceMotion: reduceMotion)
        .moteAnimation(MoteMotion.quick, value: isLoading, reduceMotion: reduceMotion)
        .task(id: requestURL) {
            await load()
        }
    }

    private func load() async {
        image = nil
        didFail = false

        guard let url = requestURL else {
            didFail = true
            return
        }

        if let cached = ImageMemoryCache.shared.image(for: url) {
            image = cached
            return
        }

        guard let client = session.apiClient else {
            didFail = true
            return
        }

        isLoading = true
        defer { isLoading = false }

        do {
            let data = try await client.imageData(from: url)
            guard !Task.isCancelled, let loaded = UIImage(data: data) else {
                if !Task.isCancelled {
                    didFail = true
                }
                return
            }
            ImageMemoryCache.shared.insert(loaded, for: url)
            image = loaded
        } catch is CancellationError {
            return
        } catch {
            guard !Task.isCancelled else { return }
            didFail = true
        }
    }
}
