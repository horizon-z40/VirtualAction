import AppKit

final class ConfigWindowController: NSWindowController {
    private let config: ConfigStore
    private let onSave: () -> Void

    private let hostField = NSTextField()
    private let tokenField = NSTextField()
    private let xField = NSTextField()
    private let yField = NSTextField()
    private let durationField = NSTextField()
    private let statusLabel = NSTextField(labelWithString: "")

    init(config: ConfigStore, onSave: @escaping () -> Void) {
        self.config = config
        self.onSave = onSave

        let window = NSWindow(
            contentRect: NSRect(x: 0, y: 0, width: 480, height: 300),
            styleMask: [.titled, .closable],
            backing: .buffered,
            defer: false
        )
        window.title = "VirtualAction Settings"
        window.center()
        super.init(window: window)
        buildContent()
        loadValues()
    }

    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    private func buildContent() {
        guard let contentView = window?.contentView else { return }

        let container = NSStackView()
        container.orientation = .vertical
        container.alignment = .leading
        container.spacing = 14
        container.translatesAutoresizingMaskIntoConstraints = false
        contentView.addSubview(container)

        NSLayoutConstraint.activate([
            container.leadingAnchor.constraint(equalTo: contentView.leadingAnchor, constant: 24),
            container.trailingAnchor.constraint(equalTo: contentView.trailingAnchor, constant: -24),
            container.topAnchor.constraint(equalTo: contentView.topAnchor, constant: 22),
            container.bottomAnchor.constraint(lessThanOrEqualTo: contentView.bottomAnchor, constant: -20)
        ])

        let intro = NSTextField(labelWithString: "Configure the Android device and one raw screen coordinate.")
        intro.font = .systemFont(ofSize: 13)
        intro.textColor = .secondaryLabelColor
        container.addArrangedSubview(intro)

        let grid = NSGridView(views: [
            [label("Phone host"), hostField],
            [label("Token"), tokenField],
            [label("X"), xField],
            [label("Y"), yField],
            [label("Duration ms"), durationField]
        ])
        grid.column(at: 0).xPlacement = .trailing
        grid.column(at: 1).width = 320
        grid.rowSpacing = 10
        grid.columnSpacing = 10
        container.addArrangedSubview(grid)

        hostField.placeholderString = "192.168.1.42:8765"
        tokenField.placeholderString = "Token from Android app"
        xField.placeholderString = "500"
        yField.placeholderString = "1200"
        durationField.placeholderString = "50"

        let buttons = NSStackView()
        buttons.orientation = .horizontal
        buttons.spacing = 10
        buttons.alignment = .centerY

        let saveButton = NSButton(title: "Save", target: self, action: #selector(save))
        saveButton.keyEquivalent = "\r"
        let cancelButton = NSButton(title: "Cancel", target: self, action: #selector(cancel))
        buttons.addArrangedSubview(saveButton)
        buttons.addArrangedSubview(cancelButton)
        container.addArrangedSubview(buttons)

        statusLabel.textColor = .systemRed
        statusLabel.font = .systemFont(ofSize: 12)
        statusLabel.lineBreakMode = .byWordWrapping
        statusLabel.maximumNumberOfLines = 2
        container.addArrangedSubview(statusLabel)
    }

    private func loadValues() {
        hostField.stringValue = config.phoneHost
        tokenField.stringValue = config.token
        xField.stringValue = "\(config.x)"
        yField.stringValue = "\(config.y)"
        durationField.stringValue = "\(config.durationMs)"
    }

    @objc private func save() {
        guard let x = Int(xField.stringValue), x >= 0 else {
            statusLabel.stringValue = "X must be a non-negative integer."
            return
        }
        guard let y = Int(yField.stringValue), y >= 0 else {
            statusLabel.stringValue = "Y must be a non-negative integer."
            return
        }
        guard let duration = Int(durationField.stringValue), duration > 0, duration <= 5_000 else {
            statusLabel.stringValue = "Duration must be between 1 and 5000 ms."
            return
        }

        config.phoneHost = hostField.stringValue.trimmingCharacters(in: .whitespacesAndNewlines)
        config.token = tokenField.stringValue.trimmingCharacters(in: .whitespacesAndNewlines)
        config.x = x
        config.y = y
        config.durationMs = duration
        onSave()
        close()
    }

    @objc private func cancel() {
        close()
    }

    private func label(_ text: String) -> NSTextField {
        let label = NSTextField(labelWithString: text)
        label.alignment = .right
        return label
    }
}
