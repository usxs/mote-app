import Foundation

struct SiteInfoResponse: Decodable, Sendable {
    let site: SiteConfig
}

struct SiteConfig: Decodable, Sendable {
    let title: String
    let description: String?
    let logo: String?
    let favicon: String?
    let siteURL: String?
    let isPrivate: Bool

    enum CodingKeys: String, CodingKey {
        case title
        case description
        case logo
        case favicon
        case siteURL = "site_url"
        case isPrivate = "private"
    }
}
