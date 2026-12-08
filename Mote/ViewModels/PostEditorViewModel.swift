import Foundation

@MainActor
final class PostEditorViewModel: ObservableObject {
    let postID: Int64?

    @Published var title = ""
    @Published var slug = ""
    @Published var excerpt = ""
    @Published var content = ""
    @Published var cover = ""
    @Published var categoryID: Int64?
    @Published var selectedTags: [String] = []
    @Published var status = "draft"
    @Published var pinned = false
    @Published var allowComments = true
    @Published var hidden = false
    @Published var encrypted = false
    @Published var encHint = ""
    @Published var encPassword = ""
    @Published var contentUnlocked = true
    @Published var scheduleEnabled = false
    @Published var scheduledDate = Date().addingTimeInterval(3600)

    @Published var categories: [Category] = []
    @Published var availableTags: [Tag] = []
    @Published var newTag = ""

    @Published var isLoading = false
    @Published var isSaving = false
    @Published var isUploading = false
    @Published var errorMessage: String?
    @Published var draftSavedAt: Date?
    @Published var didRestoreDraft = false
    @Published var hasUnsavedChanges = false
    @Published var savedPost: PostDetail?

    private var detail: PostDetail?
    private var loadedContent = ""
    private var autosaveTask: Task<Void, Never>?
    private var baselineToken = ""

    init(postID: Int64?) {
        self.postID = postID
        if postID == nil {
            contentUnlocked = true
        }
    }

    var isNew: Bool { postID == nil }
    var isPublished: Bool { status == "published" }
    var existingEncrypted: Bool { detail?.encrypted == true }
    var isEncryptedLocked: Bool { encrypted && existingEncrypted && !contentUnlocked }

    var documentTitleKey: String {
        isNew ? "editor.title.new" : "editor.title.edit"
    }

    var saveButtonKey: String {
        isPublished ? "editor.action.publish" : "editor.action.save"
    }

    var draftKey: String {
        if let postID { return "post-\(postID)" }
        return "new"
    }

    var autosaveToken: String {
        [
            title, slug, excerpt, content, cover, status,
            categoryID.map(String.init) ?? "nil",
            selectedTags.joined(separator: ","),
            pinned ? "1" : "0",
            allowComments ? "1" : "0",
            hidden ? "1" : "0",
            encrypted ? "1" : "0",
            encHint,
            scheduleEnabled ? "1" : "0",
            String(Int64(scheduledDate.timeIntervalSince1970))
        ].joined(separator: "|")
    }

    var selectedCategoryName: String {
        guard let categoryID else { return String(localized: "editor.category.none") }
        return categories.first(where: { $0.id == categoryID })?.name
            ?? String(localized: "editor.category.none")
    }

    func load(using client: APIClient) async {
        guard !isLoading else { return }
        isLoading = true
        errorMessage = nil

        do {
            async let categoriesTask = client.categories()
            async let tagsTask = client.tags()
            let loadedCategories = try await categoriesTask
            let loadedTags = try await tagsTask
            categories = loadedCategories
            availableTags = loadedTags

            if let postID {
                let loaded = try await client.post(id: postID)
                detail = loaded
                apply(detail: loaded)
                let draft = await DraftStore.shared.load(key: draftKey)
                if let draft, draft.serverUpdatedAt == loaded.updatedAt {
                    apply(draft: draft)
                    didRestoreDraft = true
                } else if draft != nil {
                    await DraftStore.shared.remove(key: draftKey)
                }
                contentUnlocked = !loaded.encrypted || !(loaded.content ?? "").isEmpty
            } else {
                let draft = await DraftStore.shared.load(key: draftKey)
                if let draft, !draft.encrypted {
                    apply(draft: draft)
                    didRestoreDraft = true
                }
            }

            baselineToken = autosaveToken
            hasUnsavedChanges = false
        } catch is CancellationError {
            // The sheet was dismissed while loading.
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
        isLoading = false
    }

    func noteChange() {
        guard !isLoading else { return }
        guard autosaveToken != baselineToken else {
            hasUnsavedChanges = false
            return
        }
        hasUnsavedChanges = true
        scheduleAutosave()
    }

    func scheduleAutosave() {
        guard !isLoading, !encrypted else { return }
        autosaveTask?.cancel()
        let snapshot = makeSnapshot()
        let key = draftKey
        autosaveTask = Task { [weak self] in
            try? await Task.sleep(for: .milliseconds(900))
            guard !Task.isCancelled else { return }
            await DraftStore.shared.save(snapshot, key: key)
            guard !Task.isCancelled else { return }
            guard let self else { return }
            self.draftSavedAt = Date()
            self.didRestoreDraft = false
        }
    }

    func addTag(_ raw: String) {
        let name = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !name.isEmpty else { return }
        guard !selectedTags.contains(where: { $0.caseInsensitiveCompare(name) == .orderedSame }) else {
            newTag = ""
            return
        }
        guard selectedTags.count < 12 else {
            errorMessage = String(localized: "editor.tags.limit")
            return
        }
        selectedTags.append(name)
        newTag = ""
        noteChange()
    }

    func toggleTag(_ name: String) {
        if let index = selectedTags.firstIndex(where: { $0.caseInsensitiveCompare(name) == .orderedSame }) {
            selectedTags.remove(at: index)
        } else {
            guard selectedTags.count < 12 else {
                errorMessage = String(localized: "editor.tags.limit")
                return
            }
            selectedTags.append(name)
        }
        noteChange()
    }

    func unlock(using client: APIClient, password: String) async {
        guard let postID else { return }
        guard !password.isEmpty else {
            errorMessage = String(localized: "editor.encryption.passwordRequired")
            return
        }
        isSaving = true
        errorMessage = nil
        do {
            let loaded = try await client.unlockPost(id: postID, password: password)
            content = loaded
            loadedContent = loaded
            encPassword = password
            contentUnlocked = true
            hasUnsavedChanges = true
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
        isSaving = false
    }

    func uploadCover(data: Data, originalName: String?, using client: APIClient) async {
        guard let path = await upload(data: data, originalName: originalName, using: client) else { return }
        cover = path
        noteChange()
    }

    func uploadBodyImage(data: Data, originalName: String?, using client: APIClient) async -> String? {
        guard let path = await upload(data: data, originalName: originalName, using: client) else {
            return nil
        }
        return path
    }

    private func upload(data: Data, originalName: String?, using client: APIClient) async -> String? {
        isUploading = true
        errorMessage = nil
        defer { isUploading = false }
        do {
            let prepared = try ImageProcessor.prepare(data: data, originalName: originalName)
            let item = try await client.uploadMedia(data: prepared.data, filename: prepared.filename)
            return item.path
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch let error as ImageProcessingError {
            errorMessage = error.errorDescription
        } catch {
            errorMessage = String(localized: "editor.upload.failed")
        }
        return nil
    }

    func save(using client: APIClient) async -> Bool {
        errorMessage = nil
        let trimmedTitle = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedTitle.isEmpty else {
            errorMessage = String(localized: "editor.validation.title")
            return false
        }
        guard selectedTags.count <= 12 else {
            errorMessage = String(localized: "editor.tags.limit")
            return false
        }
        if encrypted {
            if !existingEncrypted || contentUnlocked {
                guard !encPassword.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
                    errorMessage = String(localized: "editor.validation.password")
                    return false
                }
            }
        } else if existingEncrypted {
            guard !encPassword.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
                errorMessage = String(localized: "editor.validation.oldPassword")
                return false
            }
        }
        if scheduleEnabled && isPublished {
            guard scheduledDate.timeIntervalSince1970 > Date().timeIntervalSince1970 else {
                errorMessage = String(localized: "editor.validation.schedule")
                return false
            }
        }

        isSaving = true
        defer { isSaving = false }

        var input: PostInput
        if let detail {
            input = PostInput.from(detail)
        } else {
            input = PostInput(
                slug: "",
                title: "",
                excerpt: "",
                content: "",
                cover: "",
                categoryID: nil,
                tags: [],
                status: "draft",
                pinned: false,
                allowComments: true,
                hidden: false,
                encrypted: false,
                encHint: "",
                encPassword: "",
                publishedAt: 0
            )
        }

        input.title = trimmedTitle
        input.slug = slug.trimmingCharacters(in: .whitespacesAndNewlines)
        input.excerpt = excerpt.trimmingCharacters(in: .whitespacesAndNewlines)
        let canPreserveCiphertext = encrypted && existingEncrypted && content == loadedContent
        input.content = canPreserveCiphertext ? "" : content
        input.cover = cover.trimmingCharacters(in: .whitespacesAndNewlines)
        input.categoryID = categoryID
        input.tags = selectedTags
        input.status = status
        input.pinned = pinned
        input.allowComments = allowComments
        input.hidden = hidden
        input.encrypted = encrypted
        input.encHint = encHint.trimmingCharacters(in: .whitespacesAndNewlines)
        input.encPassword = canPreserveCiphertext ? "" : encPassword
        if scheduleEnabled && isPublished {
            input.publishedAt = Int64(scheduledDate.timeIntervalSince1970)
        } else if isPublished, let existing = detail?.publishedAt,
                  existing <= Int64(Date().timeIntervalSince1970) {
            input.publishedAt = existing
        } else {
            input.publishedAt = 0
        }

        do {
            let saved: PostDetail
            if let postID {
                saved = try await client.updatePost(id: postID, input: input)
            } else {
                saved = try await client.createPost(input)
            }
            detail = saved
            savedPost = saved
            loadedContent = content
            baselineToken = autosaveToken
            hasUnsavedChanges = false
            autosaveTask?.cancel()
            await DraftStore.shared.remove(key: draftKey)
            draftSavedAt = nil
            NotificationCenter.default.post(name: .moteAdminDataChanged, object: nil)
            return true
        } catch let error as APIError {
            errorMessage = error.userMessage
        } catch {
            errorMessage = String(localized: "error.invalidResponse")
        }
        return false
    }

    private func apply(detail: PostDetail) {
        title = detail.title
        slug = detail.slug
        excerpt = detail.excerpt
        content = detail.content ?? ""
        loadedContent = content
        cover = detail.cover
        categoryID = detail.categoryID
        selectedTags = detail.tags.map(\.name)
        status = detail.status
        pinned = detail.pinned
        allowComments = detail.allowComments
        hidden = detail.hidden
        encrypted = detail.encrypted
        encHint = detail.encHint ?? ""
        encPassword = ""
        if detail.encrypted {
            contentUnlocked = !(detail.content ?? "").isEmpty
        } else {
            contentUnlocked = true
        }
        let now = Int64(Date().timeIntervalSince1970)
        if detail.publishedAt > now {
            scheduleEnabled = true
            scheduledDate = Date(timeIntervalSince1970: TimeInterval(detail.publishedAt))
        } else {
            scheduleEnabled = false
            scheduledDate = Date().addingTimeInterval(3600)
        }
    }

    private func apply(draft: DraftSnapshot) {
        title = draft.title
        slug = draft.slug
        excerpt = draft.excerpt
        content = draft.content
        cover = draft.cover
        categoryID = draft.categoryID
        selectedTags = draft.tags
        status = draft.status
        pinned = draft.pinned
        allowComments = draft.allowComments
        hidden = draft.hidden
        if !draft.encrypted {
            encrypted = false
        }
        encHint = draft.encHint
        scheduleEnabled = draft.scheduleEnabled
        if draft.scheduledAt > 0 {
            scheduledDate = Date(timeIntervalSince1970: TimeInterval(draft.scheduledAt))
        }
    }

    private func makeSnapshot() -> DraftSnapshot {
        DraftSnapshot(
            title: title,
            slug: slug,
            excerpt: excerpt,
            content: content,
            cover: cover,
            categoryID: categoryID,
            tags: selectedTags,
            status: status,
            pinned: pinned,
            allowComments: allowComments,
            hidden: hidden,
            encrypted: encrypted,
            encHint: encHint,
            publishedAt: 0,
            scheduleEnabled: scheduleEnabled,
            scheduledAt: Int64(scheduledDate.timeIntervalSince1970),
            savedAt: Int64(Date().timeIntervalSince1970),
            serverUpdatedAt: detail?.updatedAt ?? 0
        )
    }
}
