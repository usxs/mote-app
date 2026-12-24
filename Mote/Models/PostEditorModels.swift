import Foundation

struct PostDetail: Decodable, Sendable, Identifiable {
    let id: Int64
    let slug: String
    let title: String
    let excerpt: String
    let content: String?
    let contentHTML: String?
    let cover: String
    let categoryID: Int64?
    let category: Category?
    let tags: [Tag]
    let status: String
    let pinned: Bool
    let allowComments: Bool
    let hidden: Bool
    let encrypted: Bool
    let encHint: String?
    let locked: Bool?
    let views: Int64
    let publishedAt: Int64
    let createdAt: Int64
    let updatedAt: Int64
    let readingMinutes: Int?

    enum CodingKeys: String, CodingKey {
        case id, slug, title, excerpt, content, cover, category, tags, status
        case pinned, hidden, encrypted, locked, views
        case contentHTML = "content_html"
        case categoryID = "category_id"
        case allowComments = "allow_comments"
        case encHint = "enc_hint"
        case publishedAt = "published_at"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
        case readingMinutes = "reading_minutes"
    }

    var isPublished: Bool { status == "published" }
}

/// Writable payload for POST and PUT /api/admin/posts.
/// This is deliberately separate from `PostDetail`: GET-only fields must never
/// be sent back, and every full-replacement field is explicit.
struct PostInput: Encodable, Sendable {
    var slug: String
    var title: String
    var excerpt: String
    var content: String
    var cover: String
    var categoryID: Int64?
    var tags: [String]
    var status: String
    var pinned: Bool
    var allowComments: Bool
    var hidden: Bool
    var encrypted: Bool
    var encHint: String
    var encPassword: String
    var publishedAt: Int64

    enum CodingKeys: String, CodingKey {
        case slug, title, excerpt, content, cover, tags, status
        case pinned, hidden, encrypted
        case categoryID = "category_id"
        case allowComments = "allow_comments"
        case encHint = "enc_hint"
        case encPassword = "enc_password"
        case publishedAt = "published_at"
    }

    static func from(_ detail: PostDetail) -> PostInput {
        PostInput(
            slug: detail.slug,
            title: detail.title,
            excerpt: detail.excerpt,
            content: detail.content ?? "",
            cover: detail.cover,
            categoryID: detail.categoryID,
            tags: detail.tags.map(\.name),
            status: detail.status,
            pinned: detail.pinned,
            allowComments: detail.allowComments,
            hidden: detail.hidden,
            encrypted: detail.encrypted,
            encHint: detail.encHint ?? "",
            encPassword: "",
            publishedAt: detail.publishedAt
        )
    }
}

struct MomentInput: Encodable, Sendable {
    let content: String
    let images: [String]
    let status: String
    let pinned: Bool
    let hidden: Bool
}

struct PreviewRequest: Encodable, Sendable {
    let content: String
}

struct PreviewPayload: Decodable, Sendable {
    let html: String
}

struct UnlockRequest: Encodable, Sendable {
    let password: String
}

struct UnlockPayload: Decodable, Sendable {
    let content: String
}

struct DeleteResult: Decodable, Sendable {
    let deleted: Bool
}
