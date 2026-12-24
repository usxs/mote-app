import Combine
import Foundation

@MainActor
final class SiteSessionStore: ObservableObject {
    enum Phase: Equatable {
        case loading
        case unbound
        case bound
        case failed(String)
    }

    @Published private(set) var phase: Phase = .loading
    @Published private(set) var site: StoredSite?
    @Published private(set) var me: MeResponse?
    @Published private(set) var siteInfo: SiteConfig?
    @Published private(set) var notice: String?
    @Published private(set) var lastRefreshed: Date?
    @Published private(set) var isRefreshing = false
    @Published private(set) var isOffline = false
    @Published private(set) var offlineMessage: String?
    @Published private(set) var bindingAlert: String?

    private var didBootstrap = false
    private var generation = 0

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

    private func debugStoredSite() -> StoredSite? {
        #if DEBUG
        let env = ProcessInfo.processInfo.environment
        guard let rawURL = env["MOTE_DEBUG_BIND_URL"],
              let key = env["MOTE_DEBUG_BIND_KEY"],
              let payload = try? QRCodeParser.makePayload(urlString: rawURL, apiKey: key) else {
            return nil
        }
        let stored = StoredSite(baseURL: payload.baseURL, apiKey: payload.apiKey, boundAt: Date())
        try? KeychainService.saveSite(stored)
        return stored
        #else
        return nil
        #endif
    }

    func bootstrap(force: Bool = false) async {
        guard force || !didBootstrap else { return }
        didBootstrap = true
        generation += 1
        let generationAtStart = generation
        phase = .loading
        notice = nil
        bindingAlert = nil
        isOffline = false
        offlineMessage = nil

        guard let stored = KeychainService.loadSite() ?? debugStoredSite() else {
            site = nil
            me = nil
            siteInfo = nil
            phase = .unbound
            return
        }

        let client = APIClient(baseURL: stored.baseURL, apiKey: stored.apiKey)
        for attempt in 1...3 {
            do {
                // Publish `.bound` only after both identity and site metadata
                // are available. The dashboard is mounted after this phase
                // change, so it never renders a host-name fallback first.
                let identity = try await client.me()
                try validate(identity)
                let info = try await client.siteInfo()
                guard generationAtStart == generation else { return }

                site = stored
                me = identity
                siteInfo = info.site
                lastRefreshed = Date()
                notice = nil
                bindingAlert = nil
                isOffline = false
                offlineMessage = nil
                phase = .bound
                return
            } catch let error as APIError where error.needsRebind {
                // A transient auth failure should not immediately destroy a
                // working binding. Give the server three chances, then assume
                // the key was removed from the site and return to pairing.
                if attempt < 3 {
                    try? await Task.sleep(for: .milliseconds(700))
                } else {
                    guard generationAtStart == generation else { return }
                    clearBinding(
                        message: nil,
                        alert: String(localized: "bind.authFailed")
                    )
                    return
                }
            } catch {
                guard generationAtStart == generation else { return }
                site = stored
                me = nil
                siteInfo = nil
                phase = .failed(Self.message(for: error))
                return
            }
        }
    }

    func bind(_ payload: BindPayload) async throws {
        let client = APIClient(baseURL: payload.baseURL, apiKey: payload.apiKey)
        let identity = try await client.me()
        try validate(identity)
        let info = try await client.siteInfo()

        let stored = StoredSite(baseURL: payload.baseURL, apiKey: payload.apiKey, boundAt: Date())
        do {
            try KeychainService.saveSite(stored)
        } catch {
            throw APIError.keychain
        }

        generation += 1
        site = stored
        me = identity
        siteInfo = info.site
        notice = nil
        bindingAlert = nil
        isOffline = false
        offlineMessage = nil
        lastRefreshed = Date()

        // BindView stays on screen until the site metadata is ready. The root
        // view then gates the dashboard on its own first snapshot.
        phase = .bound
    }

    func refresh() async {
        guard let site, !isRefreshing else { return }
        isRefreshing = true
        defer { isRefreshing = false }

        generation += 1
        let generationAtStart = generation
        let client = APIClient(baseURL: site.baseURL, apiKey: site.apiKey)

        for attempt in 1...3 {
            do {
                let identity = try await client.me()
                try validate(identity)
                let info = try await client.siteInfo()
                guard generationAtStart == generation else { return }

                me = identity
                siteInfo = info.site
                notice = nil
                isOffline = false
                offlineMessage = nil
                lastRefreshed = Date()
                return
            } catch let error as APIError where error.needsRebind {
                if attempt < 3 {
                    try? await Task.sleep(for: .milliseconds(700))
                } else {
                    guard generationAtStart == generation else { return }
                    clearBinding(
                        message: nil,
                        alert: String(localized: "bind.authFailed")
                    )
                    return
                }
            } catch {
                guard generationAtStart == generation else { return }
                isOffline = true
                offlineMessage = error.localizedDescription
                return
            }
        }
    }

    /// Retry a stored binding without tearing down the tab shell. Used by the
    /// offline banner after a launch timeout or a dropped connection.
    func reconnect() async {
        guard let stored = site, !isRefreshing else { return }
        isRefreshing = true
        defer { isRefreshing = false }

        generation += 1
        let generationAtStart = generation
        let client = APIClient(baseURL: stored.baseURL, apiKey: stored.apiKey)

        for attempt in 1...3 {
            do {
                let identity = try await client.me()
                try validate(identity)
                let info = try await client.siteInfo()
                guard generationAtStart == generation else { return }

                me = identity
                siteInfo = info.site
                phase = .bound
                notice = nil
                isOffline = false
                offlineMessage = nil
                lastRefreshed = Date()
                return
            } catch let error as APIError where error.needsRebind {
                if attempt < 3 {
                    try? await Task.sleep(for: .milliseconds(700))
                } else {
                    guard generationAtStart == generation else { return }
                    clearBinding(
                        message: nil,
                        alert: String(localized: "bind.authFailed")
                    )
                    return
                }
            } catch {
                guard generationAtStart == generation else { return }
                isOffline = true
                offlineMessage = Self.message(for: error)
                return
            }
        }
    }

    /// Called when launch hits its deadline. The stored site remains enough to
    /// mount the shell; individual screens surface their own errors.
    func enterOffline(message: String) {
        if site == nil {
            site = KeychainService.loadSite()
        }
        guard site != nil else { return }
        generation += 1
        phase = .bound
        isOffline = true
        offlineMessage = message
    }

    func dismissBindingAlert() {
        bindingAlert = nil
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

    private static func message(for error: Error) -> String {
        if let apiError = error as? APIError {
            return apiError.userMessage
        }
        return error.localizedDescription
    }

    private func clearBinding(message: String?, alert: String? = nil) {
        generation += 1
        KeychainService.deleteSite()
        site = nil
        me = nil
        siteInfo = nil
        lastRefreshed = nil
        isOffline = false
        offlineMessage = nil
        phase = .unbound
        notice = message
        bindingAlert = alert
    }
}
