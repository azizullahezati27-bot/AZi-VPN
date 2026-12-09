import Foundation

struct AZiAuthSession: Codable {
    let accessToken: String
    let refreshToken: String
    let email: String

    enum CodingKeys: String, CodingKey {
        case accessToken = "access_token"
        case refreshToken = "refresh_token"
        case email
        case user
    }

    enum UserKeys: String, CodingKey {
        case email
    }

    init(accessToken: String, refreshToken: String, email: String) {
        self.accessToken = accessToken
        self.refreshToken = refreshToken
        self.email = email
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        accessToken = try container.decode(String.self, forKey: .accessToken)
        refreshToken = try container.decode(String.self, forKey: .refreshToken)
        if let directEmail = try container.decodeIfPresent(String.self, forKey: .email) {
            email = directEmail
        } else if container.contains(.user),
                  let user = try? container.nestedContainer(keyedBy: UserKeys.self, forKey: .user) {
            email = try user.decodeIfPresent(String.self, forKey: .email) ?? ""
        } else {
            email = ""
        }
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(accessToken, forKey: .accessToken)
        try container.encode(refreshToken, forKey: .refreshToken)
        try container.encode(email, forKey: .email)
    }
}

/// Supabase email OTP client. Configure the project URL and publishable key
/// through the app's build configuration; never put a service-role key here.
final class AZiSupabaseAuthClient {
    private let projectURL: URL
    private let publishableKey: String
    private let urlSession: URLSession

    init(projectURL: URL, publishableKey: String, urlSession: URLSession = .shared) {
        self.projectURL = projectURL
        self.publishableKey = publishableKey
        self.urlSession = urlSession
    }

    func sendEmailCode(to email: String) async throws {
        let normalized = email.trimmingCharacters(in: .whitespacesAndNewlines)
        guard normalized.contains("@"), normalized.contains(".") else {
            throw AZiAuthError.invalidEmail
        }
        var request = makeRequest(path: "/auth/v1/otp")
        request.httpBody = try JSONSerialization.data(withJSONObject: [
            "email": normalized,
            "create_user": true
        ])
        let (_, response) = try await urlSession.data(for: request)
        try validate(response)
    }

    func verifyEmailCode(email: String, code: String) async throws -> AZiAuthSession {
        guard code.range(of: #"^\\d{6}$"#, options: .regularExpression) != nil else {
            throw AZiAuthError.invalidCode
        }
        var request = makeRequest(path: "/auth/v1/verify")
        request.httpBody = try JSONSerialization.data(withJSONObject: [
            "type": "email",
            "email": email.trimmingCharacters(in: .whitespacesAndNewlines),
            "token": code
        ])
        let (data, response) = try await urlSession.data(for: request)
        try validate(response)
        return try JSONDecoder().decode(AZiAuthSession.self, from: data)
    }

    func refresh(_ session: AZiAuthSession) async throws -> AZiAuthSession {
        var request = makeRequest(path: "/auth/v1/token?grant_type=refresh_token")
        request.httpBody = try JSONSerialization.data(withJSONObject: [
            "refresh_token": session.refreshToken
        ])
        let (data, response) = try await urlSession.data(for: request)
        try validate(response)
        let refreshed = try JSONDecoder().decode(AZiAuthSession.self, from: data)
        return AZiAuthSession(
            accessToken: refreshed.accessToken,
            refreshToken: refreshed.refreshToken,
            email: refreshed.email.isEmpty ? session.email : refreshed.email
        )
    }

    private func makeRequest(path: String) -> URLRequest {
        var request = URLRequest(url: projectURL.appending(path: path))
        request.httpMethod = "POST"
        request.setValue(publishableKey, forHTTPHeaderField: "apikey")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.timeoutInterval = 20
        return request
    }

    private func validate(_ response: URLResponse) throws {
        guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
            throw AZiAuthError.requestFailed
        }
    }
}

enum AZiAuthError: Error {
    case invalidEmail
    case invalidCode
    case requestFailed
}
