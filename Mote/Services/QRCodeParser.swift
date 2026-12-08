import Foundation

struct BindPayload: Equatable, Sendable {
    let baseURL: URL
    let apiKey: String
}

enum BindPayloadError: Error, LocalizedError, Sendable {
    case invalidFormat
    case invalidURL
    case invalidKey

    var errorDescription: String? {
        switch self {
        case .invalidFormat:
            return String(localized: "bind.error.invalidQR")
        case .invalidURL:
            return String(localized: "bind.error.invalidURL")
        case .invalidKey:
            return String(localized: "bind.error.invalidKey")
        }
    }
}

enum QRCodeParser {
    private struct JSONPayload: Decodable {
        let url: String
        let key: String
    }

    static func parse(_ raw: String) throws -> BindPayload {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else {
            throw BindPayloadError.invalidFormat
        }

        if trimmed.hasPrefix("{") {
            guard let data = trimmed.data(using: .utf8),
                  let payload = try? JSONDecoder().decode(JSONPayload.self, from: data) else {
                throw BindPayloadError.invalidFormat
            }
            return try makePayload(urlString: payload.url, apiKey: payload.key)
        }

        guard let components = URLComponents(string: trimmed),
              components.scheme?.lowercased() == "mote",
              components.host?.lowercased() == "bind" else {
            throw BindPayloadError.invalidFormat
        }

        let items = components.queryItems ?? []
        guard let urlValue = items.first(where: { $0.name == "url" })?.value,
              let keyValue = items.first(where: { $0.name == "key" })?.value else {
            throw BindPayloadError.invalidFormat
        }
        return try makePayload(urlString: urlValue, apiKey: keyValue)
    }

    static func makePayload(urlString: String, apiKey: String) throws -> BindPayload {
        let key = apiKey.trimmingCharacters(in: .whitespacesAndNewlines)
        guard key.hasPrefix("msk_"), key.count >= 20 else {
            throw BindPayloadError.invalidKey
        }
        return BindPayload(baseURL: try normalizeBaseURL(urlString), apiKey: key)
    }

    static func normalizeBaseURL(_ raw: String) throws -> URL {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else {
            throw BindPayloadError.invalidURL
        }

        let candidate = trimmed.contains("://") ? trimmed : "https://\(trimmed)"
        guard var components = URLComponents(string: candidate),
              let scheme = components.scheme?.lowercased(),
              scheme == "http" || scheme == "https",
              let host = components.host,
              !host.isEmpty else {
            throw BindPayloadError.invalidURL
        }

        components.scheme = scheme
        components.host = host.lowercased()
        components.path = ""
        components.query = nil
        components.fragment = nil

        guard let url = components.url else {
            throw BindPayloadError.invalidURL
        }
        return url
    }
}
