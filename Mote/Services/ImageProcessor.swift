import Foundation
import UIKit

struct PreparedImage: Sendable {
    let data: Data
    let filename: String
}

enum ImageProcessingError: LocalizedError {
    case invalidImage
    case tooLarge

    var errorDescription: String? {
        switch self {
        case .invalidImage:
            return String(localized: "image.error.invalid")
        case .tooLarge:
            return String(localized: "image.error.tooLarge")
        }
    }
}

enum ImageProcessor {
    static let maximumEdge: CGFloat = 2560
    static let maximumBytes = 25 * 1024 * 1024

    /// Converts any picker result to an upright JPEG no wider or taller than 2560 px.
    static func prepare(data: Data, originalName: String? = nil) throws -> PreparedImage {
        guard let image = UIImage(data: data), image.size.width > 0, image.size.height > 0 else {
            throw ImageProcessingError.invalidImage
        }

        let longestEdge = max(image.size.width, image.size.height)
        let scale = min(1, maximumEdge / longestEdge)
        let targetSize = CGSize(
            width: max(1, (image.size.width * scale).rounded()),
            height: max(1, (image.size.height * scale).rounded())
        )

        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        format.preferredRange = .standard
        let renderer = UIGraphicsImageRenderer(size: targetSize, format: format)
        let resized = renderer.image { context in
            UIColor.white.setFill()
            context.fill(CGRect(origin: .zero, size: targetSize))
            image.draw(in: CGRect(origin: .zero, size: targetSize))
        }

        guard let jpeg = resized.jpegData(compressionQuality: 0.85) else {
            throw ImageProcessingError.invalidImage
        }
        guard jpeg.count <= maximumBytes else {
            throw ImageProcessingError.tooLarge
        }

        return PreparedImage(data: jpeg, filename: makeFilename(originalName: originalName))
    }

    private static func makeFilename(originalName: String?) -> String {
        let base = (originalName as NSString?)?.deletingPathExtension ?? ""
        let safe = base
            .replacingOccurrences(of: "\"", with: "")
            .replacingOccurrences(of: "\n", with: "")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        if !safe.isEmpty {
            return "\(safe).jpg"
        }
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyyMMdd-HHmmss"
        return "mote-\(formatter.string(from: Date())).jpg"
    }
}
