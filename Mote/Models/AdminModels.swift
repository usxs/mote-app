import Foundation

// MARK: - Dashboard

struct StatsPayload: Decodable, Sendable {
    let stats: SiteStats
    let version: VersionPayload?
    let system: SystemPayload?
}

struct SiteStats: Decodable, Sendable {
    let posts: Int64
    let drafts: Int64
    let moments: Int64
    let pages: Int64
    let categories: Int64
    let tags: Int64
    let navGroups: Int64
    let navItems: Int64
    let commentsPending: Int64
    let comments: Int64
    let media: Int64

    enum CodingKeys: String, CodingKey {
        case posts, drafts, moments, pages, categories, tags, comments, media
        case navGroups = "nav_groups"
        case navItems = "nav_items"
        case commentsPending = "comments_pending"
    }
}

struct VersionPayload: Decodable, Sendable {
    let version: String?
    let commit: String?
    let buildDate: String?
    let display: String?
    let repo: String?

    enum CodingKeys: String, CodingKey {
        case version, commit, display, repo
        case buildDate = "build_date"
    }
}

struct SystemPayload: Decodable, Sendable {
    let version: String?
    let commit: String?
    let buildDate: String?
    let goVersion: String?
    let database: String?
    let dataDir: String?
    let serverTime: Int64?
    let timezone: String?

    enum CodingKeys: String, CodingKey {
        case version, commit, database, timezone
        case buildDate = "build_date"
        case goVersion = "go_version"
        case dataDir = "data_dir"
        case serverTime = "server_time"
    }
}

struct InsightsPayload: Decodable, Sendable {
    let insights: Insights
}

struct Insights: Decodable, Sendable {
    let totals: InsightTotals
    let monthly: [MonthCount]
    let yearly: [YearCount]
    let categories: [NameCount]
    let tags: [NameCount]
    let topPosts: [TopPost]
    let topCommented: [TopPost]
    let topCommenters: [TopCommenter]

    enum CodingKeys: String, CodingKey {
        case totals, monthly, yearly, categories, tags
        case topPosts = "top_posts"
        case topCommented = "top_commented"
        case topCommenters = "top_commenters"
    }
}

struct InsightTotals: Decodable, Sendable {
    let posts: Int64
    let words: Int64
    let categories: Int64
    let tags: Int64
    let comments: Int64
    let links: Int64
    let views: Int64
    let drafts: Int64
    let media: Int64
    let monitorUp: Int64
    let monitorDown: Int64

    enum CodingKeys: String, CodingKey {
        case posts, words, categories, tags, comments, links, views, drafts, media
        case monitorUp = "monitor_up"
        case monitorDown = "monitor_down"
    }
}

struct MonthCount: Decodable, Sendable, Identifiable {
    let month: String
    let count: Int64

    var id: String { month }
}

struct YearCount: Decodable, Sendable, Identifiable {
    let year: Int
    let count: Int64

    var id: Int { year }
}

struct NameCount: Decodable, Sendable, Identifiable {
    let name: String
    let count: Int64

    var id: String { name }
}

struct TopPost: Decodable, Sendable, Identifiable {
    let id: Int64
    let title: String
    let slug: String
    let views: Int64
    let comments: Int64
}

struct TopCommenter: Decodable, Sendable, Identifiable {
    let name: String
    let count: Int64

    var id: String { name }
}

// MARK: - Friend links

struct FriendLink: Decodable, Sendable, Identifiable {
    let id: Int64
    let name: String
    let url: String
    let icon: String
    let email: String
    let description: String
    let status: String
    let sortOrder: Int
    let createdAt: Int64
    let updatedAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, name, url, icon, email, description, status
        case sortOrder = "sort_order"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
    }
}

struct LinkInput: Encodable, Sendable {
    let name: String
    let url: String
    let icon: String
    let email: String
    let description: String
    let status: String
    let sortOrder: Int

    enum CodingKeys: String, CodingKey {
        case name, url, icon, email, description, status
        case sortOrder = "sort_order"
    }
}

struct LinkUpdateInput: Encodable, Sendable {
    let name: String
    let url: String
    let icon: String
    let email: String
    let description: String
    let status: String
    let sortOrder: Int
    let reason: String

    enum CodingKeys: String, CodingKey {
        case name, url, icon, email, description, status, reason
        case sortOrder = "sort_order"
    }
}

struct LinkListPayload: Decodable, Sendable {
    let links: [FriendLink]
    let counts: [String: Int]?
}

// MARK: - Pagination

struct Pagination: Decodable, Sendable {
    let page: Int
    let limit: Int
    let total: Int
    let totalPages: Int

    enum CodingKeys: String, CodingKey {
        case page, limit, total
        case totalPages = "total_pages"
    }
}

struct Page<Item: Sendable>: Sendable {
    let items: [Item]
    let pagination: Pagination?
}

// MARK: - Posts, categories and tags

struct PostSummary: Decodable, Sendable, Identifiable {
    let id: Int64
    let slug: String
    let title: String
    let excerpt: String
    let cover: String
    let categoryId: Int64?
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
        case id, slug, title, excerpt, cover, tags, status, pinned, hidden, encrypted, locked, views
        case categoryId = "category_id"
        case allowComments = "allow_comments"
        case encHint = "enc_hint"
        case publishedAt = "published_at"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
        case readingMinutes = "reading_minutes"
    }

    var isPublished: Bool { status == "published" }
}

struct Category: Decodable, Sendable, Identifiable {
    let id: Int64
    let name: String
    let slug: String
    let description: String
    let sort: Int
    let postCount: Int
    let createdAt: Int64
    let updatedAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, name, slug, description, sort
        case postCount = "post_count"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
    }
}

struct Tag: Decodable, Sendable, Identifiable {
    let id: Int64
    let name: String
    let slug: String
    let postCount: Int?
    let createdAt: Int64?

    enum CodingKeys: String, CodingKey {
        case id, name, slug
        case postCount = "post_count"
        case createdAt = "created_at"
    }
}

// MARK: - Moments

struct Moment: Decodable, Sendable, Identifiable {
    let id: Int64
    let content: String?
    let contentHTML: String?
    let images: [String]
    let status: String
    let pinned: Bool
    let hidden: Bool
    let createdAt: Int64
    let updatedAt: Int64
    let likeCount: Int
    let commentCount: Int
    let pendingCommentCount: Int

    enum CodingKeys: String, CodingKey {
        case id, content, images, status, pinned, hidden
        case contentHTML = "content_html"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
        case likeCount = "like_count"
        case commentCount = "comment_count"
        case pendingCommentCount = "pending_comment_count"
    }

    init(
        id: Int64,
        content: String?,
        contentHTML: String?,
        images: [String],
        status: String,
        pinned: Bool = false,
        hidden: Bool = false,
        createdAt: Int64,
        updatedAt: Int64,
        likeCount: Int,
        commentCount: Int,
        pendingCommentCount: Int
    ) {
        self.id = id
        self.content = content
        self.contentHTML = contentHTML
        self.images = images
        self.status = status
        self.pinned = pinned
        self.hidden = hidden
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.likeCount = likeCount
        self.commentCount = commentCount
        self.pendingCommentCount = pendingCommentCount
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(Int64.self, forKey: .id)
        content = try container.decodeIfPresent(String.self, forKey: .content)
        contentHTML = try container.decodeIfPresent(String.self, forKey: .contentHTML)
        images = try container.decodeIfPresent([String].self, forKey: .images) ?? []
        status = try container.decodeIfPresent(String.self, forKey: .status) ?? "draft"
        pinned = try container.decodeIfPresent(Bool.self, forKey: .pinned) ?? false
        hidden = try container.decodeIfPresent(Bool.self, forKey: .hidden) ?? false
        createdAt = try container.decodeIfPresent(Int64.self, forKey: .createdAt) ?? 0
        updatedAt = try container.decodeIfPresent(Int64.self, forKey: .updatedAt) ?? 0
        likeCount = try container.decodeIfPresent(Int.self, forKey: .likeCount) ?? 0
        commentCount = try container.decodeIfPresent(Int.self, forKey: .commentCount) ?? 0
        // The server omits pending_comment_count when it is zero (`omitempty`).
        pendingCommentCount = try container.decodeIfPresent(Int.self, forKey: .pendingCommentCount) ?? 0
    }

    var isPublished: Bool { status == "published" }
}

// MARK: - Comments

struct Comment: Decodable, Sendable, Identifiable {
    let id: Int64
    let postId: Int64?
    let momentId: Int64?
    let targetType: String?
    let postTitle: String?
    let postSlug: String?
    let momentPreview: String?
    let parentId: Int64?
    let name: String
    let email: String?
    let content: String
    let status: String
    let ip: String?
    let userAgent: String?
    let isOwner: Bool
    let createdAt: Int64

    enum CodingKeys: String, CodingKey {
        case id, name, email, content, status, ip
        case postId = "post_id"
        case momentId = "moment_id"
        case targetType = "target_type"
        case postTitle = "post_title"
        case postSlug = "post_slug"
        case momentPreview = "moment_preview"
        case parentId = "parent_id"
        case userAgent = "user_agent"
        case isOwner = "is_owner"
        case createdAt = "created_at"
    }

    var isMoment: Bool { targetType == "moment" || momentId != nil }
}

struct CommentStatusInput: Encodable, Sendable {
    let status: String
}

struct CommentReplyInput: Encodable, Sendable {
    let content: String
}

struct CommentUpdateResult: Decodable, Sendable {
    let updated: Bool
    let status: String
}
