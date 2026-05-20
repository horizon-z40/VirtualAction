import Foundation

struct AppConfigSnapshot {
    let phoneHost: String
    let token: String
    let x: Int
    let y: Int
    let durationMs: Int

    func endpoint(path: String) -> URL? {
        let trimmed = phoneHost.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }

        var base = trimmed
        if !base.lowercased().hasPrefix("http://") && !base.lowercased().hasPrefix("https://") {
            base = "http://\(base)"
        }
        if !base.contains(":8765") {
            if var components = URLComponents(string: base), components.port == nil {
                components.port = 8765
                base = components.string ?? base
            }
        }
        return URL(string: base)?.appendingPathComponent(path.trimmingCharacters(in: CharacterSet(charactersIn: "/")))
    }
}

final class ConfigStore {
    static let shared = ConfigStore()

    private enum Key {
        static let phoneHost = "phoneHost"
        static let token = "token"
        static let x = "x"
        static let y = "y"
        static let durationMs = "durationMs"
    }

    private let defaults: UserDefaults

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        defaults.register(defaults: [
            Key.phoneHost: "",
            Key.token: "",
            Key.x: 500,
            Key.y: 1200,
            Key.durationMs: 50
        ])
    }

    var phoneHost: String {
        get { defaults.string(forKey: Key.phoneHost) ?? "" }
        set { defaults.set(newValue, forKey: Key.phoneHost) }
    }

    var token: String {
        get { defaults.string(forKey: Key.token) ?? "" }
        set { defaults.set(newValue, forKey: Key.token) }
    }

    var x: Int {
        get { defaults.integer(forKey: Key.x) }
        set { defaults.set(newValue, forKey: Key.x) }
    }

    var y: Int {
        get { defaults.integer(forKey: Key.y) }
        set { defaults.set(newValue, forKey: Key.y) }
    }

    var durationMs: Int {
        get { defaults.integer(forKey: Key.durationMs) }
        set { defaults.set(newValue, forKey: Key.durationMs) }
    }

    func snapshot() -> AppConfigSnapshot {
        AppConfigSnapshot(
            phoneHost: phoneHost,
            token: token,
            x: x,
            y: y,
            durationMs: durationMs
        )
    }
}
