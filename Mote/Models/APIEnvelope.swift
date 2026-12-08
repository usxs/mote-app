import Foundation

struct APIEnvelope<Payload: Decodable & Sendable>: Decodable, Sendable {
    let ok: Bool
    let data: Payload?
    let meta: APIMeta?
    let error: APIErrorBody?
}

struct APIMeta: Decodable, Sendable {
    let pagination: Pagination?
}

struct APIErrorEnvelope: Decodable, Sendable {
    let ok: Bool?
    let error: APIErrorBody?
}

struct APIErrorBody: Decodable, Sendable {
    let code: String?
    let message: String?
}
