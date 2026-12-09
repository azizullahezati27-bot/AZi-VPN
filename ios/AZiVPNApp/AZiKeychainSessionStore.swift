import Foundation
import Security

enum AZiKeychainError: Error {
    case unexpectedStatus(OSStatus)
    case invalidData
}

/// Stores the Supabase session as one generic-password Keychain item.
final class AZiKeychainSessionStore {
    private let service = "com.azi.vpn.auth"
    private let account = "supabase.session"

    func save(_ session: AZiAuthSession) throws {
        let data = try JSONEncoder().encode(session)
        let base: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account
        ]
        SecItemDelete(base as CFDictionary)
        var item = base
        item[kSecValueData as String] = data
        item[kSecAttrAccessible as String] = kSecAttrAccessibleWhenUnlockedThisDeviceOnly
        let status = SecItemAdd(item as CFDictionary, nil)
        guard status == errSecSuccess else { throw AZiKeychainError.unexpectedStatus(status) }
    }

    func load() throws -> AZiAuthSession? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var result: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &result)
        if status == errSecItemNotFound { return nil }
        guard status == errSecSuccess else { throw AZiKeychainError.unexpectedStatus(status) }
        guard let data = result as? Data else { throw AZiKeychainError.invalidData }
        return try JSONDecoder().decode(AZiAuthSession.self, from: data)
    }

    func clear() throws {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account
        ]
        let status = SecItemDelete(query as CFDictionary)
        guard status == errSecSuccess || status == errSecItemNotFound else {
            throw AZiKeychainError.unexpectedStatus(status)
        }
    }
}
