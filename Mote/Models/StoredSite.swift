import Foundation

struct StoredSite: Codable, Sendable, Equatable {
    let baseURL: URL
    let apiKey: String
    let boundAt: Date

    var host: String {
        guard let host = baseURL.host else { return baseURL.absoluteString }
        if let port = baseURL.port {
            return "\(host):\(port)"
        }
        return host
    }
}
