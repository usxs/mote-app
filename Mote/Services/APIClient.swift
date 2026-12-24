import Darwin
import Foundation

struct APIClient: Sendable {
    let baseURL: URL
    let apiKey: String

    private let session: URLSession

    init(baseURL: URL, apiKey: String) {
        self.baseURL = baseURL
        self.apiKey = apiKey

        let configuration = URLSessionConfiguration.ephemeral
        configuration.timeoutIntervalForRequest = 20
        configuration.timeoutIntervalForResource = 180
        configuration.httpShouldSetCookies = false
        configuration.urlCache = nil
        configuration.requestCachePolicy = .reloadIgnoringLocalCacheData
        self.session = URLSession(configuration: configuration)
    }

    func me() async throws -> MeResponse {
        try await get(path: "api/auth/me")
    }

    func siteInfo() async throws -> SiteInfoResponse {
        try await get(path: "api/v1/site")
    }

    func stats() async throws -> StatsPayload {
        try await get(path: "api/admin/stats")
    }

    func insights() async throws -> InsightsPayload {
        try await get(path: "api/admin/insights")
    }

    func posts(
        page: Int = 1,
        limit: Int = 20,
        query: String? = nil,
        status: String? = nil,
        category: String? = nil,
        tag: String? = nil
    ) async throws -> Page<PostSummary> {
        var items = [
            URLQueryItem(name: "page", value: String(page)),
            URLQueryItem(name: "limit", value: String(limit))
        ]
        append(items: &items, name: "q", value: query)
        append(items: &items, name: "status", value: status)
        append(items: &items, name: "category", value: category)
        append(items: &items, name: "tag", value: tag)
        return try await getPage(path: "api/admin/posts", queryItems: items)
    }

    func categories() async throws -> [Category] {
        try await get(path: "api/admin/categories")
    }

    func tags() async throws -> [Tag] {
        try await get(path: "api/admin/tags")
    }

    func moments() async throws -> [Moment] {
        try await get(path: "api/admin/moments")
    }

    func comments(
        page: Int = 1,
        limit: Int = 20,
        status: String? = nil,
        target: String? = nil
    ) async throws -> Page<Comment> {
        var items = [
            URLQueryItem(name: "page", value: String(page)),
            URLQueryItem(name: "limit", value: String(limit))
        ]
        append(items: &items, name: "status", value: status)
        append(items: &items, name: "target", value: target)
        return try await getPage(path: "api/admin/comments", queryItems: items)
    }

    // MARK: - Friend links

    func links(status: String? = nil) async throws -> LinkListPayload {
        var items: [URLQueryItem] = []
        append(items: &items, name: "status", value: status)
        return try await get(path: "api/admin/links", queryItems: items)
    }

    func updateLink(id: Int64, input: LinkInput, reason: String = "") async throws -> FriendLink {
        let body = LinkUpdateInput(
            name: input.name,
            url: input.url,
            icon: input.icon,
            email: input.email,
            description: input.description,
            status: input.status,
            sortOrder: input.sortOrder,
            reason: reason
        )
        return try await send(method: "PUT", path: "api/admin/links/\(id)", body: encode(body))
    }

    func deleteLink(id: Int64) async throws {
        let _: DeleteResult = try await send(method: "DELETE", path: "api/admin/links/\(id)")
    }

    func updateComment(id: Int64, status: String) async throws -> CommentUpdateResult {
        try await send(
            method: "PUT",
            path: "api/admin/comments/\(id)",
            body: encode(CommentStatusInput(status: status))
        )
    }

    func momentComments(id: Int64) async throws -> [Comment] {
        try await get(path: "api/admin/moments/\(id)/comments")
    }

    func replyComment(id: Int64, content: String) async throws -> Comment {
        try await send(
            method: "POST",
            path: "api/admin/comments/\(id)/reply",
            body: encode(CommentReplyInput(content: content))
        )
    }

    func replyMoment(id: Int64, content: String) async throws -> Comment {
        try await send(
            method: "POST",
            path: "api/admin/moments/\(id)/reply",
            body: encode(CommentReplyInput(content: content))
        )
    }

    func deleteComment(id: Int64) async throws {
        let _: DeleteResult = try await send(method: "DELETE", path: "api/admin/comments/\(id)")
    }

    // MARK: - Pages

    func pages() async throws -> [PageSummary] {
        try await get(path: "api/admin/pages")
    }

    func page(id: Int64) async throws -> PageDetail {
        try await get(path: "api/admin/pages/\(id)")
    }

    func createPage(_ input: PageInput) async throws -> PageDetail {
        try await send(method: "POST", path: "api/admin/pages", body: encode(input))
    }

    func updatePage(id: Int64, input: PageInput) async throws -> PageDetail {
        try await send(method: "PUT", path: "api/admin/pages/\(id)", body: encode(input))
    }

    func deletePage(id: Int64) async throws {
        let _: DeleteResult = try await send(method: "DELETE", path: "api/admin/pages/\(id)")
    }

    // MARK: - Navigation

    func navGroups() async throws -> [NavGroup] {
        try await get(path: "api/admin/nav")
    }

    func createNavGroup(_ input: NavGroupInput) async throws -> NavGroup {
        try await send(method: "POST", path: "api/admin/nav/groups", body: encode(input))
    }

    func updateNavGroup(id: Int64, input: NavGroupInput) async throws -> NavGroup {
        try await send(method: "PUT", path: "api/admin/nav/groups/\(id)", body: encode(input))
    }

    func deleteNavGroup(id: Int64) async throws {
        let _: DeleteResult = try await send(method: "DELETE", path: "api/admin/nav/groups/\(id)")
    }

    func createNavItem(_ input: NavItemInput) async throws -> NavItem {
        try await send(method: "POST", path: "api/admin/nav/items", body: encode(input))
    }

    func updateNavItem(id: Int64, input: NavItemInput) async throws -> NavItem {
        try await send(method: "PUT", path: "api/admin/nav/items/\(id)", body: encode(input))
    }

    func deleteNavItem(id: Int64) async throws {
        let _: DeleteResult = try await send(method: "DELETE", path: "api/admin/nav/items/\(id)")
    }

    func reorderNav(_ input: NavReorderInput) async throws {
        let _: NavReorderResult = try await send(
            method: "POST",
            path: "api/admin/nav/reorder",
            body: encode(input)
        )
    }

    // MARK: - Posts

    func post(id: Int64) async throws -> PostDetail {
        try await get(path: "api/admin/posts/\(id)")
    }

    func createPost(_ input: PostInput) async throws -> PostDetail {
        try await send(method: "POST", path: "api/admin/posts", body: encode(input))
    }

    func updatePost(id: Int64, input: PostInput) async throws -> PostDetail {
        try await send(method: "PUT", path: "api/admin/posts/\(id)", body: encode(input))
    }

    func deletePost(id: Int64) async throws {
        let _: DeleteResult = try await send(method: "DELETE", path: "api/admin/posts/\(id)")
    }

    func unlockPost(id: Int64, password: String) async throws -> String {
        let payload: UnlockPayload = try await send(
            method: "POST",
            path: "api/admin/posts/\(id)/unlock",
            body: encode(UnlockRequest(password: password))
        )
        return payload.content
    }

    func preview(content: String) async throws -> String {
        let payload: PreviewPayload = try await send(
            method: "POST",
            path: "api/admin/preview",
            body: encode(PreviewRequest(content: content))
        )
        return payload.html
    }

    // MARK: - Moments

    func createMoment(_ input: MomentInput) async throws -> Moment {
        try await send(method: "POST", path: "api/admin/moments", body: encode(input))
    }

    func updateMoment(id: Int64, input: MomentInput) async throws -> Moment {
        try await send(method: "PUT", path: "api/admin/moments/\(id)", body: encode(input))
    }

    func deleteMoment(id: Int64) async throws {
        let _: DeleteResult = try await send(method: "DELETE", path: "api/admin/moments/\(id)")
    }

    // MARK: - Media

    func media(
        page: Int = 1,
        limit: Int = 30,
        query: String? = nil,
        groupId: Int64? = nil
    ) async throws -> Page<MediaItem> {
        var items = [
            URLQueryItem(name: "page", value: String(page)),
            URLQueryItem(name: "limit", value: String(limit))
        ]
        append(items: &items, name: "q", value: query)
        if let groupId {
            items.append(URLQueryItem(name: "group_id", value: String(groupId)))
        }
        return try await getPage(path: "api/admin/media", queryItems: items)
    }

    func mediaGroups() async throws -> [MediaGroup] {
        try await get(path: "api/admin/media/groups")
    }

    func createMediaGroup(name: String) async throws -> MediaGroup {
        try await send(method: "POST", path: "api/admin/media/groups", body: encode(MediaGroupInput(name: name)))
    }

    func updateMediaGroup(id: Int64, name: String) async throws -> MediaGroup {
        try await send(method: "PUT", path: "api/admin/media/groups/\(id)", body: encode(MediaGroupInput(name: name)))
    }

    func deleteMediaGroup(id: Int64) async throws {
        let _: DeleteResult = try await send(method: "DELETE", path: "api/admin/media/groups/\(id)")
    }

    func moveMedia(ids: [Int64], groupId: Int64) async throws -> MediaMoveResult {
        try await send(
            method: "POST",
            path: "api/admin/media/move",
            body: encode(MediaMoveInput(ids: ids, groupId: groupId))
        )
    }

    func updateMediaAlt(id: Int64, alt: String) async throws -> MediaItem {
        try await send(method: "PATCH", path: "api/admin/media/\(id)/alt", body: encode(MediaAltInput(alt: alt)))
    }

    func deleteMedia(id: Int64) async throws {
        let _: DeleteResult = try await send(method: "DELETE", path: "api/admin/media/\(id)")
    }

    func uploadMedia(
        data: Data,
        filename: String,
        mime: String = "image/jpeg",
        groupId: Int64? = nil
    ) async throws -> MediaItem {
        let boundary = "MoteBoundary-\(UUID().uuidString)"
        var body = Data()
        appendMultipart("--\(boundary)\r\n", to: &body)
        appendMultipart("Content-Disposition: form-data; name=\"file\"; filename=\"\(filename)\"\r\n", to: &body)
        appendMultipart("Content-Type: \(mime)\r\n\r\n", to: &body)
        body.append(data)
        if let groupId {
            appendMultipart("\r\n--\(boundary)\r\n", to: &body)
            appendMultipart("Content-Disposition: form-data; name=\"group_id\"\r\n\r\n", to: &body)
            appendMultipart("\(groupId)", to: &body)
        }
        appendMultipart("\r\n--\(boundary)--\r\n", to: &body)
        return try await send(
            method: "POST",
            path: "api/admin/media",
            body: body,
            contentType: "multipart/form-data; boundary=\(boundary)",
            timeout: 120
        )
    }

    // MARK: - Revisions and recycle bin

    func postRevisions(id: Int64) async throws -> [ContentRevision] {
        try await get(path: "api/admin/posts/\(id)/revisions")
    }

    func pageRevisions(id: Int64) async throws -> [ContentRevision] {
        try await get(path: "api/admin/pages/\(id)/revisions")
    }

    func revision(id: Int64) async throws -> ContentRevisionDetail {
        try await get(path: "api/admin/revisions/\(id)")
    }

    func restoreRevision(id: Int64) async throws -> ContentRevisionRestoreResult {
        try await send(method: "POST", path: "api/admin/revisions/\(id)/restore")
    }

    func recycle(kind: String? = nil, query: String? = nil, page: Int = 1, limit: Int = 20) async throws -> RecyclePage {
        var items = [
            URLQueryItem(name: "page", value: String(page)),
            URLQueryItem(name: "limit", value: String(limit))
        ]
        append(items: &items, name: "kind", value: kind)
        append(items: &items, name: "q", value: query)
        let envelope: APIEnvelope<RecyclePayload> = try await getEnvelope(path: "api/admin/recycle", queryItems: items)
        guard envelope.ok, let payload = envelope.data else {
            throw APIError.http(status: 200, code: envelope.error?.code, message: envelope.error?.message)
        }
        return RecyclePage(payload: payload, pagination: envelope.meta?.pagination)
    }

    func bulkRecycle(action: String, items: [ContentTarget]) async throws -> RecycleBulkResult {
        try await send(
            method: "POST",
            path: "api/admin/recycle/bulk",
            body: encode(RecycleBulkInput(action: action, items: items))
        )
    }

    func clearRecycle() async throws -> RecycleClearResult {
        try await send(
            method: "POST",
            path: "api/admin/recycle/clear",
            body: encode(RecycleClearInput(confirm: true))
        )
    }

    func imageData(from url: URL) async throws -> Data {
        guard let scheme = url.scheme?.lowercased(),
              ["http", "https"].contains(scheme),
              url.host != nil else {
            throw APIError.invalidURL
        }

        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.timeoutInterval = 25
        request.cachePolicy = .reloadIgnoringLocalCacheData
        request.setValue("image/*", forHTTPHeaderField: "Accept")
        request.setValue("Mote-iOS/0.1", forHTTPHeaderField: "User-Agent")
        if isSameOrigin(url) {
            request.setValue(apiKey, forHTTPHeaderField: "X-API-Key")
            request.setValue(DeviceInfo.header, forHTTPHeaderField: "X-Mote-Device")
        }

        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await session.data(for: request)
        } catch is CancellationError {
            throw CancellationError()
        } catch {
            throw APIError.transport
        }

        guard let http = response as? HTTPURLResponse else {
            throw APIError.invalidResponse
        }
        let contentType = http.value(forHTTPHeaderField: "Content-Type") ?? ""

        guard (200 ... 299).contains(http.statusCode) else {
            throw serverError(data: data, status: http.statusCode, contentType: contentType)
        }
        guard contentType.isEmpty || contentType.localizedCaseInsensitiveContains("image/") else {
            throw APIError.unexpectedContent
        }
        guard !data.isEmpty else {
            throw APIError.decoding
        }
        return data
    }

    private func get<Payload: Decodable & Sendable>(
        path: String,
        queryItems: [URLQueryItem] = []
    ) async throws -> Payload {
        let envelope: APIEnvelope<Payload> = try await getEnvelope(path: path, queryItems: queryItems)
        guard envelope.ok, let payload = envelope.data else {
            throw APIError.http(
                status: 200,
                code: envelope.error?.code,
                message: envelope.error?.message
            )
        }
        return payload
    }

    private func send<Payload: Decodable & Sendable>(
        method: String,
        path: String,
        body: Data? = nil,
        contentType: String? = nil,
        timeout: TimeInterval = 30
    ) async throws -> Payload {
        var request = URLRequest(url: try endpoint(path: path))
        request.httpMethod = method
        request.timeoutInterval = timeout
        request.cachePolicy = .reloadIgnoringLocalCacheData
        request.setValue(apiKey, forHTTPHeaderField: "X-API-Key")
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue("Mote-iOS/0.1", forHTTPHeaderField: "User-Agent")
        request.setValue(DeviceInfo.header, forHTTPHeaderField: "X-Mote-Device")
        if let body {
            request.httpBody = body
            request.setValue(contentType ?? "application/json", forHTTPHeaderField: "Content-Type")
        }

        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await session.data(for: request)
        } catch is CancellationError {
            throw CancellationError()
        } catch {
            throw APIError.transport
        }

        guard let http = response as? HTTPURLResponse else {
            throw APIError.invalidResponse
        }
        let responseContentType = http.value(forHTTPHeaderField: "Content-Type") ?? ""

        guard (200 ... 299).contains(http.statusCode) else {
            throw serverError(data: data, status: http.statusCode, contentType: responseContentType)
        }
        guard responseContentType.localizedCaseInsensitiveContains("application/json") else {
            throw APIError.unexpectedContent
        }

        do {
            let envelope = try makeDecoder().decode(APIEnvelope<Payload>.self, from: data)
            guard envelope.ok, let payload = envelope.data else {
                throw APIError.http(
                    status: http.statusCode,
                    code: envelope.error?.code,
                    message: envelope.error?.message
                )
            }
            return payload
        } catch let error as APIError {
            throw error
        } catch {
            throw APIError.decoding
        }
    }

    private func encode<Body: Encodable>(_ body: Body) throws -> Data {
        do {
            return try JSONEncoder().encode(body)
        } catch {
            throw APIError.invalidResponse
        }
    }

    private func appendMultipart(_ string: String, to data: inout Data) {
        data.append(Data(string.utf8))
    }

    private func getPage<Item: Decodable & Sendable>(
        path: String,
        queryItems: [URLQueryItem] = []
    ) async throws -> Page<Item> {
        let envelope: APIEnvelope<[Item]> = try await getEnvelope(path: path, queryItems: queryItems)
        guard envelope.ok, let items = envelope.data else {
            throw APIError.http(
                status: 200,
                code: envelope.error?.code,
                message: envelope.error?.message
            )
        }
        return Page(items: items, pagination: envelope.meta?.pagination)
    }

    private func getEnvelope<Payload: Decodable & Sendable>(
        path: String,
        queryItems: [URLQueryItem] = []
    ) async throws -> APIEnvelope<Payload> {
        var request = URLRequest(url: try endpoint(path: path, queryItems: queryItems))
        request.httpMethod = "GET"
        request.timeoutInterval = 20
        request.cachePolicy = .reloadIgnoringLocalCacheData
        request.setValue(apiKey, forHTTPHeaderField: "X-API-Key")
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue("Mote-iOS/0.1", forHTTPHeaderField: "User-Agent")
        request.setValue(DeviceInfo.header, forHTTPHeaderField: "X-Mote-Device")

        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await session.data(for: request)
        } catch is CancellationError {
            throw CancellationError()
        } catch {
            throw APIError.transport
        }

        guard let http = response as? HTTPURLResponse else {
            throw APIError.invalidResponse
        }
        let contentType = http.value(forHTTPHeaderField: "Content-Type") ?? ""

        guard (200 ... 299).contains(http.statusCode) else {
            throw serverError(data: data, status: http.statusCode, contentType: contentType)
        }

        guard contentType.localizedCaseInsensitiveContains("application/json") else {
            throw APIError.unexpectedContent
        }

        do {
            return try makeDecoder().decode(APIEnvelope<Payload>.self, from: data)
        } catch {
            throw APIError.decoding
        }
    }

    private func append(items: inout [URLQueryItem], name: String, value: String?) {
        guard let value, !value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            return
        }
        items.append(URLQueryItem(name: name, value: value))
    }

    private func serverError(data: Data, status: Int, contentType: String) -> APIError {
        var body: APIErrorBody?
        if contentType.localizedCaseInsensitiveContains("application/json") {
            body = (try? makeDecoder().decode(APIErrorEnvelope.self, from: data))?.error
        }

        if status == 401 {
            return .unauthorized
        }
        if status == 403 {
            if body?.code == "read_only_key" {
                return .readOnlyKey
            }
            return .forbidden
        }
        return .http(status: status, code: body?.code, message: body?.message)
    }

    private func endpoint(path: String, queryItems: [URLQueryItem] = []) throws -> URL {
        let trimmed = path.hasPrefix("/") ? String(path.dropFirst()) : path
        guard !trimmed.isEmpty else {
            throw APIError.invalidURL
        }
        let url = baseURL.appendingPathComponent(trimmed)
        guard let scheme = url.scheme?.lowercased(), ["http", "https"].contains(scheme), url.host != nil else {
            throw APIError.invalidURL
        }

        guard !queryItems.isEmpty else {
            return url
        }

        guard var components = URLComponents(url: url, resolvingAgainstBaseURL: false) else {
            throw APIError.invalidURL
        }
        components.queryItems = queryItems
        guard let result = components.url else {
            throw APIError.invalidURL
        }
        return result
    }

    private func isSameOrigin(_ url: URL) -> Bool {
        url.scheme?.lowercased() == baseURL.scheme?.lowercased()
            && url.host?.lowercased() == baseURL.host?.lowercased()
            && url.port == baseURL.port
    }

    private func makeDecoder() -> JSONDecoder {
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .secondsSince1970
        return decoder
    }
}

/// Human-readable device identity sent with authenticated requests so the
/// admin console can show which phone last used a pairing key.
enum DeviceInfo {
    static let header: String = {
        let model = simulatedModel ?? machineIdentifier
        let version = ProcessInfo.processInfo.operatingSystemVersion
        let versionText = [version.majorVersion, version.minorVersion, version.patchVersion]
            .map(String.init)
            .joined(separator: ".")
        return "\(model) (iOS \(versionText))"
    }()

    private static var simulatedModel: String? {
        guard let value = ProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"],
              !value.isEmpty else { return nil }
        return value
    }

    private static var machineIdentifier: String {
        var systemInfo = utsname()
        uname(&systemInfo)
        let identifier = Mirror(reflecting: systemInfo.machine).children.reduce(into: "") { result, element in
            guard let value = element.value as? Int8, value != 0 else { return }
            result.append(Character(UnicodeScalar(UInt8(bitPattern: value))))
        }
        return identifier.isEmpty ? "iOS" : identifier
    }
}
