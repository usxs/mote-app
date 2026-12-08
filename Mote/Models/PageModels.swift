import Foundation

/// Page list rows do not include the Markdown body. Fetch `PageDetail` before
/// editing so the full-replacement PUT can preserve the current content.
struct PageSummary: Decodable, Sendable, Identifiable {
    let id: Int64
    let slug: String
    let title: String
    let status: String
    let createdAt: Int64
    let updatedAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, slug, title, status
        case createdAt = "created_at"
        case updatedAt = "updated_at"
    }
}

struct PageDetail: Decodable, Sendable, Identifiable {
    let id: Int64
    let slug: String
    let title: String
    let content: String
    let contentHTML: String?
    let status: String
    let createdAt: Int64
    let updatedAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, slug, title, content, status
        case contentHTML = "content_html"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
    }
}

/// Only the writable page fields. Every PUT replaces the whole page, so status
/// must always be sent explicitly.
struct PageInput: Encodable, Sendable {
    let slug: String
    let title: String
    let content: String
    let status: String
}
