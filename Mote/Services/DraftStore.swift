import Foundation

struct DraftSnapshot: Codable, Sendable, Equatable {
    var title: String
    var slug: String
    var excerpt: String
    var content: String
    var cover: String
    var categoryID: Int64?
    var tags: [String]
    var status: String
    var pinned: Bool
    var allowComments: Bool
    var hidden: Bool
    var encrypted: Bool
    var encHint: String
    var publishedAt: Int64
    var scheduleEnabled: Bool
    var scheduledAt: Int64
    var savedAt: Int64
    var serverUpdatedAt: Int64
}

/// Local, best-effort draft cache. Passwords are intentionally never stored.
actor DraftStore {
    static let shared = DraftStore()

    private let directory: URL

    private init() {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        directory = base.appendingPathComponent("MoteDrafts", isDirectory: true)
        try? FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
    }

    func load(key: String) -> DraftSnapshot? {
        guard let url = fileURL(for: key),
              let data = try? Data(contentsOf: url) else {
            return nil
        }
        return try? JSONDecoder().decode(DraftSnapshot.self, from: data)
    }

    func save(_ snapshot: DraftSnapshot, key: String) {
        guard let url = fileURL(for: key),
              let data = try? JSONEncoder().encode(snapshot) else {
            return
        }
        try? data.write(to: url, options: .atomic)
    }

    func remove(key: String) {
        guard let url = fileURL(for: key) else { return }
        try? FileManager.default.removeItem(at: url)
    }

    private func fileURL(for key: String) -> URL? {
        let allowed = CharacterSet.alphanumerics.union(CharacterSet(charactersIn: "-_"))
        let name = key.unicodeScalars
            .map { allowed.contains($0) ? String($0) : "-" }
            .joined()
        guard !name.isEmpty else { return nil }
        return directory.appendingPathComponent("\(name).json")
    }
}
