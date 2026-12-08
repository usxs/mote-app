import SwiftUI
import WebKit

struct MarkdownPreviewView: View {
    let client: APIClient
    let markdown: String

    @Environment(\.dismiss) private var dismiss
    @Environment(\.colorScheme) private var colorScheme

    @State private var html: String?
    @State private var errorMessage: String?
    @State private var isLoading = true

    var body: some View {
        NavigationStack {
            Group {
                if isLoading {
                    ProgressView(String(localized: "preview.loading"))
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .background(AppTheme.background)
                } else if let errorMessage {
                    ContentUnavailableView {
                        Label(String(localized: "preview.failed"), systemImage: "doc.text.magnifyingglass")
                    } description: {
                        Text(errorMessage)
                    } actions: {
                        Button(String(localized: "common.retry")) {
                            Task { await load() }
                        }
                        .buttonStyle(MoteSecondaryButtonStyle())
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(AppTheme.background)
                } else if let html {
                    ZStack {
                        MarkdownWebView(
                            html: authorizedHTML(wrap(html)),
                            baseURL: client.baseURL,
                            apiKey: client.apiKey
                        )
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                            .background(AppTheme.background)
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .ignoresSafeArea(edges: .bottom)
                }
            }
            .navigationTitle(String(localized: "preview.title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(String(localized: "common.close")) { dismiss() }
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(AppTheme.accent)
                }
            }
            .toolbarBackground(AppTheme.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
        }
        .task { await load() }
    }

    private func load() async {
        isLoading = true
        errorMessage = nil
        do {
            html = try await client.preview(content: markdown)
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
        isLoading = false
    }

    private func authorizedHTML(_ html: String) -> String {
        let pattern = #"(<img\b[^>]*?\bsrc\s*=\s*["'])([^"']+)(["'])"#
        guard let regex = try? NSRegularExpression(pattern: pattern, options: [.caseInsensitive]) else {
            return html
        }
        let source = html as NSString
        let result = NSMutableString(string: html)
        let matches = regex.matches(in: html, range: NSRange(location: 0, length: source.length))
        for match in matches.reversed() {
            let src = source.substring(with: match.range(at: 2))
            guard let local = authorizedMediaURL(for: src) else { continue }
            result.replaceCharacters(in: match.range(at: 2), with: local)
        }
        return result as String
    }

    private func authorizedMediaURL(for src: String) -> String? {
        if src.hasPrefix("/media/") {
            return "mote-preview://site" + src
        }
        if let url = URL(string: src),
           url.host == client.baseURL.host,
           url.path.hasPrefix("/media/") {
            var components = URLComponents()
            components.scheme = "mote-preview"
            components.host = "site"
            components.path = url.path
            components.query = url.query
            return components.string
        }
        return nil
    }

    private func wrap(_ body: String) -> String {
        """
        <!doctype html>
        <html>
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
          <style>\(AppTheme.webPreviewCSS(dark: colorScheme == .dark))</style>
        </head>
        <body>\(body)</body>
        </html>
        """
    }
}

private struct MarkdownWebView: UIViewRepresentable {
    let html: String
    let baseURL: URL
    let apiKey: String

    func makeUIView(context: Context) -> WKWebView {
        let configuration = WKWebViewConfiguration()
        configuration.defaultWebpagePreferences.allowsContentJavaScript = true
        configuration.setURLSchemeHandler(
            AuthorizedMediaSchemeHandler(baseURL: baseURL, apiKey: apiKey),
            forURLScheme: "mote-preview"
        )
        let webView = WKWebView(frame: .zero, configuration: configuration)
        webView.isOpaque = false
        webView.backgroundColor = AppTheme.backgroundUIColor
        webView.scrollView.backgroundColor = AppTheme.backgroundUIColor
        webView.scrollView.contentInsetAdjustmentBehavior = .automatic
        webView.navigationDelegate = context.coordinator
        webView.loadHTMLString(html, baseURL: baseURL)
        context.coordinator.lastHTML = html
        return webView
    }

    func updateUIView(_ webView: WKWebView, context: Context) {
        guard context.coordinator.lastHTML != html else { return }
        context.coordinator.lastHTML = html
        webView.loadHTMLString(html, baseURL: baseURL)
    }

    func makeCoordinator() -> Coordinator {
        Coordinator()
    }

    final class Coordinator: NSObject, WKNavigationDelegate {
        var lastHTML: String?

        @MainActor
        func webView(
            _ webView: WKWebView,
            decidePolicyFor navigationAction: WKNavigationAction,
            preferences: WKWebpagePreferences
        ) async -> (WKNavigationActionPolicy, WKWebpagePreferences) {
            guard let url = navigationAction.request.url else {
                return (.allow, preferences)
            }
            if navigationAction.navigationType == .linkActivated {
                await UIApplication.shared.open(url)
                return (.cancel, preferences)
            }
            return (.allow, preferences)
        }
    }
}


@MainActor
private final class AuthorizedMediaSchemeHandler: NSObject, WKURLSchemeHandler {
    private let baseURL: URL
    private let apiKey: String
    private var tasks: [ObjectIdentifier: Task<Void, Never>] = [:]

    init(baseURL: URL, apiKey: String) {
        self.baseURL = baseURL
        self.apiKey = apiKey
    }

    func webView(_ webView: WKWebView, start urlSchemeTask: WKURLSchemeTask) {
        guard let url = urlSchemeTask.request.url, url.host == "site" else {
            urlSchemeTask.didFailWithError(APIError.invalidURL)
            return
        }
        guard var components = URLComponents(url: baseURL, resolvingAgainstBaseURL: false) else {
            urlSchemeTask.didFailWithError(APIError.invalidURL)
            return
        }
        components.path = url.path
        components.query = url.query
        guard let remoteURL = components.url else {
            urlSchemeTask.didFailWithError(APIError.invalidURL)
            return
        }

        var request = URLRequest(url: remoteURL)
        request.timeoutInterval = 25
        request.cachePolicy = .reloadIgnoringLocalCacheData
        request.setValue("image/*", forHTTPHeaderField: "Accept")
        request.setValue(apiKey, forHTTPHeaderField: "X-API-Key")

        let id = ObjectIdentifier(urlSchemeTask as AnyObject)
        let task = Task { @MainActor [weak self] in
            do {
                let (data, response) = try await URLSession.shared.data(for: request)
                try Task.checkCancellation()
                guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
                    throw APIError.http(
                        status: (response as? HTTPURLResponse)?.statusCode ?? 0,
                        code: "media_failed",
                        message: nil
                    )
                }
                let headers = [
                    "Content-Type": http.mimeType ?? "application/octet-stream",
                    "Content-Length": String(data.count)
                ]
                guard let localResponse = HTTPURLResponse(
                    url: url,
                    statusCode: http.statusCode,
                    httpVersion: "HTTP/1.1",
                    headerFields: headers
                ) else {
                    throw APIError.invalidResponse
                }
                urlSchemeTask.didReceive(localResponse)
                urlSchemeTask.didReceive(data)
                urlSchemeTask.didFinish()
            } catch {
                if !Task.isCancelled {
                    urlSchemeTask.didFailWithError(error)
                }
            }
            self?.tasks[id] = nil
        }
        tasks[id] = task
    }

    func webView(_ webView: WKWebView, stop urlSchemeTask: WKURLSchemeTask) {
        let id = ObjectIdentifier(urlSchemeTask as AnyObject)
        tasks[id]?.cancel()
        tasks[id] = nil
    }
}
