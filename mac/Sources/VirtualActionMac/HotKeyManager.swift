import AppKit
import Carbon.HIToolbox

private let virtualActionHotKeyID = UInt32(1)

final class HotKeyManager {
    private var eventHandler: EventHandlerRef?
    private var hotKeyRef: EventHotKeyRef?

    func register(owner: AppDelegate) throws {
        unregister()

        var eventSpec = EventTypeSpec(
            eventClass: OSType(kEventClassKeyboard),
            eventKind: UInt32(kEventHotKeyPressed)
        )
        let handlerStatus = InstallEventHandler(
            GetApplicationEventTarget(),
            virtualActionHotKeyCallback,
            1,
            &eventSpec,
            Unmanaged.passUnretained(owner).toOpaque(),
            &eventHandler
        )
        guard handlerStatus == noErr else {
            throw NSError(
                domain: "VirtualAction.HotKey",
                code: Int(handlerStatus),
                userInfo: [NSLocalizedDescriptionKey: "Failed to install F8 hotkey handler (\(handlerStatus))"]
            )
        }

        let hotKeyID = EventHotKeyID(signature: fourCharCode("VACT"), id: virtualActionHotKeyID)
        let registerStatus = RegisterEventHotKey(
            UInt32(kVK_F8),
            0,
            hotKeyID,
            GetApplicationEventTarget(),
            0,
            &hotKeyRef
        )
        guard registerStatus == noErr else {
            unregister()
            throw NSError(
                domain: "VirtualAction.HotKey",
                code: Int(registerStatus),
                userInfo: [NSLocalizedDescriptionKey: "Failed to register F8 hotkey (\(registerStatus))"]
            )
        }
    }

    func unregister() {
        if let hotKeyRef {
            UnregisterEventHotKey(hotKeyRef)
            self.hotKeyRef = nil
        }
        if let eventHandler {
            RemoveEventHandler(eventHandler)
            self.eventHandler = nil
        }
    }

    deinit {
        unregister()
    }
}

private func virtualActionHotKeyCallback(
    _ nextHandler: EventHandlerCallRef?,
    _ event: EventRef?,
    _ userData: UnsafeMutableRawPointer?
) -> OSStatus {
    guard let event, let userData else {
        return noErr
    }

    var hotKeyID = EventHotKeyID()
    let status = GetEventParameter(
        event,
        EventParamName(kEventParamDirectObject),
        EventParamType(typeEventHotKeyID),
        nil,
        MemoryLayout<EventHotKeyID>.size,
        nil,
        &hotKeyID
    )

    guard status == noErr, hotKeyID.id == virtualActionHotKeyID else {
        return noErr
    }

    let owner = Unmanaged<AppDelegate>.fromOpaque(userData).takeUnretainedValue()
    DispatchQueue.main.async {
        owner.triggerTap(source: "F8")
    }
    return noErr
}

private func fourCharCode(_ value: String) -> OSType {
    var result: UInt32 = 0
    for scalar in value.unicodeScalars.prefix(4) {
        result = (result << 8) + UInt32(scalar.value)
    }
    return OSType(result)
}
