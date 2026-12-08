import Foundation

struct NavGroup: Decodable, Sendable, Identifiable {
    let id: Int64
    let name: String
    let slug: String
    let description: String
    let sort: Int
    let collapsed: Bool
    let items: [NavItem]?
    let itemCount: Int?
    let createdAt: Int64
    let updatedAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, name, slug, description, sort, collapsed, items
        case itemCount = "item_count"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
    }

    var safeItems: [NavItem] { items ?? [] }
}

struct NavItem: Decodable, Sendable, Identifiable {
    let id: Int64
    let groupId: Int64
    let name: String
    let url: String
    let icon: String
    let description: String
    let sort: Int
    let createdAt: Int64
    let updatedAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, name, url, icon, description, sort
        case groupId = "group_id"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
    }
}

/// `sort` is supplied so the same shape can be used for create and update.
struct NavGroupInput: Encodable, Sendable {
    let name: String
    let slug: String
    let description: String
    let sort: Int
    let collapsed: Bool
}

/// `group_id` is required by the backend for both create and update.
struct NavItemInput: Encodable, Sendable {
    let groupId: Int64
    let name: String
    let url: String
    let icon: String
    let description: String
    let sort: Int

    enum CodingKeys: String, CodingKey {
        case name, url, icon, description, sort
        case groupId = "group_id"
    }
}

struct NavReorderInput: Encodable, Sendable {
    let groupIds: [Int64]
    let itemIds: [Int64]

    enum CodingKeys: String, CodingKey {
        case groupIds = "group_ids"
        case itemIds = "item_ids"
    }
}

struct NavReorderResult: Decodable, Sendable {
    let reordered: Bool
}
