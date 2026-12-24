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
    let alt: String?
    let groupId: Int64?
    let groupUuid: String?
    let createdAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, path, filename, mime, size, width, height, variants, thumbnail, alt
        case groupId = "group_id"
        case groupUuid = "group_uuid"
        case createdAt = "created_at"
    }

    var previewPath: String { thumbnail ?? path }
    var altText: String { alt ?? "" }
}

struct MediaGroup: Decodable, Sendable, Identifiable, Hashable {
    let id: Int64
    let name: String
    let uuid: String
    let isDefault: Bool
    let count: Int64
    let createdAt: Int64
    let updatedAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, name, uuid, count
        case isDefault = "is_default"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
    }
}

struct MediaMoveResult: Decodable, Sendable {
    let moved: Int
    let skipped: Int
}

struct ContentRevision: Decodable, Sendable, Identifiable {
    let id: Int64
    let targetType: String
    let targetId: Int64
    let title: String
    let createdAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, title
        case targetType = "target_type"
        case targetId = "target_id"
        case createdAt = "created_at"
    }
}

struct ContentRevisionDetail: Decodable, Sendable {
    let id: Int64
    let targetType: String
    let targetId: Int64
    let title: String
    let createdAt: Int64
    let data: ContentRevisionData

    enum CodingKeys: String, CodingKey {
        case id, title, data
        case targetType = "target_type"
        case targetId = "target_id"
        case createdAt = "created_at"
    }
}

struct ContentRevisionData: Decodable, Sendable {
    let title: String?
    let excerpt: String?
    let content: String?
    let slug: String?
    let status: String?
    let categoryId: Int64?
    let tags: [String]
    let pinned: Bool?
    let hidden: Bool?

    enum CodingKeys: String, CodingKey {
        case title, excerpt, content, slug, status, tags, pinned, hidden
        case categoryId = "category_id"
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        title = try? container.decode(String.self, forKey: .title)
        excerpt = try? container.decode(String.self, forKey: .excerpt)
        content = try? container.decode(String.self, forKey: .content)
        slug = try? container.decode(String.self, forKey: .slug)
        status = try? container.decode(String.self, forKey: .status)
        categoryId = try? container.decode(Int64.self, forKey: .categoryId)
        tags = (try? container.decode([String].self, forKey: .tags)) ?? []
        pinned = try? container.decode(Bool.self, forKey: .pinned)
        hidden = try? container.decode(Bool.self, forKey: .hidden)
    }
}

struct ContentRevisionRestoreResult: Decodable, Sendable {
    let restored: Bool
}

struct RecycleItem: Decodable, Sendable, Identifiable, Hashable {
    let kind: String
    let id: Int64
    let title: String
    let slug: String
    let status: String
    let deletedAt: Int64
    let updatedAt: Int64

    var identity: String { "\(kind)-\(id)" }

    enum CodingKeys: String, CodingKey {
        case kind, id, title, slug, status
        case deletedAt = "deleted_at"
        case updatedAt = "updated_at"
    }
}

struct RecyclePayload: Decodable, Sendable {
    let items: [RecycleItem]
    let retentionDays: Int

    enum CodingKeys: String, CodingKey {
        case items
        case retentionDays = "retention_days"
    }
}

struct RecyclePage: Sendable {
    let payload: RecyclePayload
    let pagination: Pagination?

    var items: [RecycleItem] { payload.items }
}

struct ContentTarget: Encodable, Sendable {
    let kind: String
    let id: Int64
}

struct RecycleBulkInput: Encodable, Sendable {
    let action: String
    let items: [ContentTarget]
}

struct RecycleBulkResult: Decodable, Sendable {
    let action: String?
    let applied: Int
    let skipped: Int
}

struct RecycleClearInput: Encodable, Sendable {
    let confirm: Bool
}

struct RecycleClearResult: Decodable, Sendable {
    let purged: Int
    let skipped: Int
}

struct MediaGroupInput: Encodable, Sendable {
    let name: String
}

struct MediaMoveInput: Encodable, Sendable {
    let ids: [Int64]
    let groupId: Int64

    enum CodingKeys: String, CodingKey {
        case ids
        case groupId = "group_id"
    }
}

struct MediaAltInput: Encodable, Sendable {
    let alt: String
}
