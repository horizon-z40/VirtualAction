import AppKit

final class AppDelegate: NSObject, NSApplicationDelegate {
    private let config = ConfigStore.shared
    private let hotKeyManager = HotKeyManager()
    private let statusItem = NSStatusBar.system.statusItem(withLength: NSStatusItem.variableLength)
    private let menu = NSMenu()
    private var statusMenuItem = NSMenuItem(title: "Starting...", action: nil, keyEquivalent: "")
    private var configWindowController: ConfigWindowController?

    func applicationDidFinishLaunching(_ notification: Notification) {
        statusItem.button?.title = "VA"
        statusItem.menu = menu
        rebuildMenu(status: "Ready. Press F8 to tap.")

        do {
            try hotKeyManager.register(owner: self)
        } catch {
            rebuildMenu(status: error.localizedDescription)
        }
    }

    func applicationWillTerminate(_ notification: Notification) {
        hotKeyManager.unregister()
    }

    func triggerTap(source: String) {
        let snapshot = config.snapshot()
        rebuildMenu(status: "\(source): sending tap to \(targetSummary(snapshot))")
        TapClient(config: snapshot).tap { [weak self] result in
            DispatchQueue.main.async {
                switch result {
                case .success:
                    self?.rebuildMenu(status: "\(source): tap sent")
                case let .failure(error):
                    self?.rebuildMenu(status: "\(source): \(error.localizedDescription)")
                }
            }
        }
    }

    private func rebuildMenu(status: String) {
        menu.removeAllItems()
        statusMenuItem = NSMenuItem(title: status, action: nil, keyEquivalent: "")
        statusMenuItem.isEnabled = false
        menu.addItem(statusMenuItem)
        menu.addItem(NSMenuItem.separator())

        let snapshot = config.snapshot()
        let targetItem = NSMenuItem(
            title: "Target: \(targetSummary(snapshot))",
            action: nil,
            keyEquivalent: ""
        )
        targetItem.isEnabled = false
        menu.addItem(targetItem)

        menu.addItem(actionItem(title: "Configure...", action: #selector(openSettings), keyEquivalent: ","))
        menu.addItem(actionItem(title: "Test Tap", action: #selector(testTap), keyEquivalent: "t"))
        menu.addItem(actionItem(title: "Health Check", action: #selector(healthCheck), keyEquivalent: "h"))
        menu.addItem(NSMenuItem.separator())
        menu.addItem(actionItem(title: "Quit VirtualAction", action: #selector(quit), keyEquivalent: "q"))
    }

    private func actionItem(title: String, action: Selector, keyEquivalent: String) -> NSMenuItem {
        let item = NSMenuItem(title: title, action: action, keyEquivalent: keyEquivalent)
        item.target = self
        return item
    }

    private func targetSummary(_ snapshot: AppConfigSnapshot) -> String {
        let host = snapshot.phoneHost.isEmpty ? "not configured" : snapshot.phoneHost
        return "\(host) @ (\(snapshot.x), \(snapshot.y))"
    }

    @objc private func openSettings() {
        let controller = ConfigWindowController(config: config) { [weak self] in
            self?.rebuildMenu(status: "Settings saved")
        }
        configWindowController = controller
        controller.showWindow(nil)
        NSApp.activate(ignoringOtherApps: true)
    }

    @objc private func testTap() {
        triggerTap(source: "Test")
    }

    @objc private func healthCheck() {
        let snapshot = config.snapshot()
        rebuildMenu(status: "Checking \(snapshot.phoneHost)...")
        TapClient(config: snapshot).health { [weak self] result in
            DispatchQueue.main.async {
                switch result {
                case let .success(body):
                    self?.rebuildMenu(status: "Health OK: \(body.truncatedForMenu)")
                case let .failure(error):
                    self?.rebuildMenu(status: "Health failed: \(error.localizedDescription.truncatedForMenu)")
                }
            }
        }
    }

    @objc private func quit() {
        NSApp.terminate(nil)
    }
}

private extension String {
    var truncatedForMenu: String {
        if count <= 160 { return self }
        return "\(prefix(157))..."
    }
}
