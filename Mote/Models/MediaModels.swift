import Foundation

struct MediaVariant: Decodable, Sendable, Identifiable {
    let width: Int
    let height: Int
    let path: String
    let size: Int64

    var id: String { "\(width)x\(height)-\(path)" }
}

struct MediaItem: Decodable, Sendable, Identifiable {
    let id: Int64
    let path: String
    let filename: String
    let mime: String
    let size: Int64
    let width: Int?
    let height: Int?
    let variants: [MediaVariant]?
    let thumbnail: String?
    let createdAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, path, filename, mime, size, width, height, variants, thumbnail
        case createdAt = "created_at"
    }

    var previewPath: String { thumbnail ?? path }
}
