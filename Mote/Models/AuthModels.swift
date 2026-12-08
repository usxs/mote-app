import Foundation

struct MeResponse: Decodable, Sendable {
    let authenticated: Bool
    let kind: String?
    let username: String?
    let scope: String?
    let modules: [String: Bool]?
    let admin: AdminUser?
}

struct AdminUser: Decodable, Sendable {
    let id: Int64
    let username: String
}
