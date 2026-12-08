import Combine
import Foundation

@MainActor
final class SiteSessionStore: ObservableObject {
    enum Phase: Equatable {
        case loading
        case unbound
        case bound
    }

    @Published private(set) var phase: Phase = .loading
    @Published private(set) var site: StoredSite?
    @Published private(set) var me: MeResponse?
    @Published private(set) var siteInfo: SiteConfig?
    @Published private(set) var notice: String?
    @Published private(set) var lastRefreshed: Date?
    @Published private(set) var isRefreshing = false

    private var didBootstrap = false

    var siteTitle: String {
        if let title = siteInfo?.title.trimmingCharacters(in: .whitespacesAndNewlines), !title.isEmpty {
            return title
        }
        return site?.host ?? String(localized: "common.siteFallback")
    }

    var siteDescription: String? {
        guard let description = siteInfo?.description?.trimmingCharacters(in: .whitespacesAndNewlines),
              !description.isEmpty else {
            return nil
        }
        return description
    }

    var domain: String {
        site?.host ?? ""
    }

    var boundAt: Date? {
        site?.boundAt
    }

    var enabledModuleKeys: [String] {
        (me?.modules ?? [:])
            .filter(\.value)
            .map(\.key)
            .sorted()
    }

    var apiClient: APIClient? {
        guard let site else { return nil }
        return APIClient(baseURL: site.baseURL, apiKey: site.apiKey)
    }

    var logoPath: String? {
        siteInfo?.logo
    }

    func bootstrap() async {
        guard !didBootstrap else { return }
        didBootstrap = true

        guard let stored = KeychainService.loadSite() else {
            phase = .unbound
            return
        }

        let client = APIClient(baseURL: stored.baseURL, apiKey: stored.apiKey)
        do {
            let identity = try await client.me()
            try validate(identity)
            site = stored
            me = identity
            phase = .bound
            await loadSiteInfo(using: client)
        } catch let error as APIError where error.needsRebind {
            clearBinding(message: error.userMessage)
        } catch {
            site = stored
            phase = .bound
            notice = error.localizedDescription
        }
    }

    func bind(_ payload: BindPayload) async throws {
        let client = APIClient(baseURL: payload.baseURL, apiKey: payload.apiKey)
        let identity = try await client.me()
        try validate(identity)

        let stored = StoredSite(baseURL: payload.baseURL, apiKey: payload.apiKey, boundAt: Date())
        do {
            try KeychainService.saveSite(stored)
        } catch {
            throw APIError.keychain
        }

        site = stored
        me = identity
        siteInfo = nil
        notice = nil
        phase = .bound
        lastRefreshed = Date()

        await loadSiteInfo(using: client)
    }

    func refresh() async {
        guard let site, !isRefreshing else { return }
        isRefreshing = true
        defer { isRefreshing = false }

        let client = APIClient(baseURL: site.baseURL, apiKey: site.apiKey)
        do {
            let identity = try await client.me()
            try validate(identity)
            let info = try await client.siteInfo()
            me = identity
            siteInfo = info.site
            notice = nil
            lastRefreshed = Date()
        } catch let error as APIError where error.needsRebind {
            clearBinding(message: error.userMessage)
        } catch {
            notice = error.localizedDescription
        }
    }

    func unbind() {
        clearBinding(message: nil)
    }

    func mediaURL(for rawPath: String?) -> URL? {
        guard let site,
              let rawPath = rawPath?.trimmingCharacters(in: .whitespacesAndNewlines),
              !rawPath.isEmpty else {
            return nil
        }

        if let absolute = URL(string: rawPath), let scheme = absolute.scheme?.lowercased(),
           scheme == "http" || scheme == "https" {
            return absolute
        }

        let relative = rawPath.hasPrefix("/") ? String(rawPath.dropFirst()) : rawPath
        return site.baseURL.appendingPathComponent(relative)
    }

    func moduleName(for key: String) -> String {
        switch key {
        case "links":
            return String(localized: "module.links")
        case "probe":
            return String(localized: "module.probe")
        case "monitor":
            return String(localized: "module.monitor")
        case "stats":
            return String(localized: "module.stats")
        case "comments":
            return String(localized: "module.comments")
        default:
            return key
        }
    }

    private func validate(_ identity: MeResponse) throws {
        guard identity.authenticated else {
            throw APIError.unauthorized
        }
        guard identity.scope == "write" else {
            throw APIError.readOnlyKey
        }
    }

    private func loadSiteInfo(using client: APIClient) async {
        do {
            let info = try await client.siteInfo()
            siteInfo = info.site
            notice = nil
            lastRefreshed = Date()
        } catch let error as APIError where error.needsRebind {
            clearBinding(message: error.userMessage)
        } catch {
            notice = error.localizedDescription
        }
    }

    private func clearBinding(message: String?) {
        KeychainService.deleteSite()
        site = nil
        me = nil
        siteInfo = nil
        lastRefreshed = nil
        phase = .unbound
        notice = message
    }
}
