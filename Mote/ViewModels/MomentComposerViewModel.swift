import Foundation

@MainActor
final class MomentComposerViewModel: ObservableObject {
    let momentID: Int64?

    @Published var content = ""
    @Published var images: [String] = []
    @Published var status = "published"
    @Published var pinned = false
    @Published var hidden = false
    @Published var isSaving = false
    @Published var isUploading = false
    @Published var errorMessage: String?
    @Published var didSave = false

    init(moment: Moment? = nil) {
        let id = moment?.id
        momentID = (id == 0) ? nil : id
        content = moment?.content ?? ""
        images = moment?.images ?? []
        status = moment?.status ?? "published"
        pinned = moment?.pinned ?? false
        hidden = moment?.hidden ?? false
    }

    var isEditing: Bool { momentID != nil }
    var canAddMore: Bool { images.count < 9 }
    var remainingCharacters: Int { 2000 - content.count }

    func addImage(data: Data, originalName: String?, using client: APIClient) async {
        guard canAddMore else {
            errorMessage = String(localized: "moment.images.limit")
            return
        }
        isUploading = true
        errorMessage = nil
        defer { isUploading = false }
        do {
            let prepared = try ImageProcessor.prepare(data: data, originalName: originalName)
            let item = try await client.uploadMedia(data: prepared.data, filename: prepared.filename)
            images.append(item.path)
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch let error as ImageProcessingError {
            errorMessage = error.errorDescription
        } catch {
            errorMessage = String(localized: "editor.upload.failed")
        }
    }

    func removeImage(at index: Int) {
        guard images.indices.contains(index) else { return }
        images.remove(at: index)
    }

    func save(using client: APIClient) async -> Moment? {
        let trimmed = content.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty || !images.isEmpty else {
            errorMessage = String(localized: "moment.validation.empty")
            return nil
        }
        guard trimmed.count <= 2000 else {
            errorMessage = String(localized: "moment.validation.tooLong")
            return nil
        }
        guard images.count <= 9 else {
            errorMessage = String(localized: "moment.images.limit")
            return nil
        }

        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        let input = MomentInput(content: trimmed, images: images, status: status, pinned: pinned, hidden: hidden)
        do {
            let saved: Moment
            if let momentID {
                saved = try await client.updateMoment(id: momentID, input: input)
            } else {
                saved = try await client.createMoment(input)
            }
            didSave = true
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
            return saved
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
        return nil
    }

    func reset() {
        content = ""
        images = []
        status = "published"
        pinned = false
        hidden = false
        errorMessage = nil
        didSave = false
    }
}
