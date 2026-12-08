import Combine
import Foundation

@MainActor
final class BindViewModel: ObservableObject {
    @Published var isBusy = false
    @Published var errorMessage: String?
    @Published var manualURL = ""
    @Published var manualKey = ""
    @Published private(set) var didBind = false

    var canSubmitManual: Bool {
        !isBusy
            && !manualURL.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
            && !manualKey.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    func bind(rawPayload: String, session: SiteSessionStore) async -> String? {
        guard !isBusy else { return errorMessage }
        isBusy = true
        errorMessage = nil
        defer { isBusy = false }

        do {
            let payload = try QRCodeParser.parse(rawPayload)
            try await session.bind(payload)
            didBind = true
            return nil
        } catch {
            let message = message(for: error)
            errorMessage = message
            return message
        }
    }

    func bindManually(session: SiteSessionStore) async -> String? {
        guard !isBusy else { return errorMessage }
        isBusy = true
        errorMessage = nil
        defer { isBusy = false }

        do {
            let payload = try QRCodeParser.makePayload(urlString: manualURL, apiKey: manualKey)
            try await session.bind(payload)
            didBind = true
            return nil
        } catch {
            let message = message(for: error)
            errorMessage = message
            return message
        }
    }

    func clearError() {
        errorMessage = nil
    }

    private func message(for error: Error) -> String {
        if let apiError = error as? APIError {
            return apiError.userMessage
        }
        if let localized = error as? LocalizedError, let description = localized.errorDescription {
            return description
        }
        return error.localizedDescription
    }
}
