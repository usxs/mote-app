import Foundation

enum APIError: Error, LocalizedError, Sendable {
    case invalidURL
    case transport
    case invalidResponse
    case http(status: Int, code: String?, message: String?)
    case unauthorized
    case readOnlyKey
    case forbidden
    case decoding
    case unexpectedContent
    case keychain
    case noSite

    var needsRebind: Bool {
        switch self {
        case .unauthorized, .readOnlyKey:
            return true
        default:
            return false
        }
    }

    var userMessage: String {
        switch self {
        case .invalidURL:
            return String(localized: "error.invalidURL")
        case .transport:
            return String(localized: "error.transport")
        case .invalidResponse:
            return String(localized: "error.invalidResponse")
        case .unauthorized:
            return String(localized: "error.unauthorized")
        case .readOnlyKey:
            return String(localized: "error.readOnlyKey")
        case .forbidden:
            return String(localized: "error.forbidden")
        case .decoding:
            return String(localized: "error.decoding")
        case .unexpectedContent:
            return String(localized: "error.unexpectedContent")
        case .keychain:
            return String(localized: "error.keychain")
        case .noSite:
            return String(localized: "error.noSite")
        case let .http(status, _, message):
            if let message, !message.isEmpty {
                return message
            }
            return String(format: String(localized: "error.httpFormat"), status)
        }
    }

    var errorDescription: String? {
        userMessage
    }
}
