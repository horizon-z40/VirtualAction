# VirtualAction

VirtualAction lets a Mac global hotkey trigger a system-level tap on an Android device over the local network.

The first version has two native components:

- `android/`: a Kotlin Android app with an `AccessibilityService` and a lightweight HTTP server on port `8765`.
- `mac/`: a Swift/AppKit menu-bar app that registers `F8` and sends the tap request to Android.

## How it Works

1. Open the Android app.
2. Enable **VirtualAction Tap Service** in Android Accessibility settings.
3. Keep the Android device and Mac on the same LAN.
4. Copy the Android app's IP address and token into the Mac menu-bar app.
5. Configure one fixed raw Android screen coordinate.
6. Press `F8` on the Mac to send `POST /tap` to the Android device.

Android performs the tap with `AccessibilityService.dispatchGesture`, so no ADB or root access is required.

## Build

### Android

Open `android/` in Android Studio, or build from a machine with Android SDK + Gradle:

```sh
cd android
gradle :app:assembleDebug
```

This repository currently does not include a Gradle wrapper because this environment has no working Java/Gradle runtime to generate one safely.

### Mac

Build and wrap the menu-bar app:

```sh
./scripts/build-mac-app.sh
open mac/dist/VirtualAction.app
```

For quick development you can also run:

```sh
cd mac
swift run VirtualActionMac
```

## API

See [docs/protocol.md](docs/protocol.md).

## Limitations

- v1 supports one configured coordinate only.
- Coordinates are raw current Android screen pixels.
- Android must have the accessibility service enabled by the user.
- LAN firewalls, VPNs, guest Wi-Fi isolation, and device sleep policies can block Mac-to-phone HTTP traffic.
