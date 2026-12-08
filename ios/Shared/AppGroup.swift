import Foundation

enum AppGroup {
    static let id = "group.com.thecrasho.voicepak"

    static var defaults: UserDefaults {
        UserDefaults(suiteName: id) ?? .standard
    }
}
