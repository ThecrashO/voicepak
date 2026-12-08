import Foundation

enum Prefs {
    private static let apiKeyKey = "gemini_api_key"
    private static let polishKey = "polish"

    static var apiKey: String {
        get { (AppGroup.defaults.string(forKey: apiKeyKey) ?? "").trimmingCharacters(in: .whitespacesAndNewlines) }
        set { AppGroup.defaults.set(newValue.trimmingCharacters(in: .whitespacesAndNewlines), forKey: apiKeyKey) }
    }

    static var polish: Bool {
        get { AppGroup.defaults.bool(forKey: polishKey) }
        set { AppGroup.defaults.set(newValue, forKey: polishKey) }
    }

    static var hasApiKey: Bool { !apiKey.isEmpty }
}
