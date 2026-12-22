# BT Remote

Turn your Android phone into a Bluetooth remote for your TV or PC. BT Remote uses the Bluetooth HID Device profile, so the host sees it as a keyboard, mouse, media remote and gamepad. No companion app or Wi-Fi is needed.

## Features

- **Remote:** D-pad, Home, Back, Menu, Power, volume, channel and media controls
- **Touchpad:** pointer movement, two-finger scrolling, left, middle and right click, adjustable speed
- **Keyboard:** send typed text (US layout), modifier keys and common shortcuts
- **Gamepad:** two analog sticks, D-pad and buttons
- **Devices:** scan, pair, switch between recent devices and auto-reconnect
- **Custom layout:** add, move and resize buttons, and choose your bottom navigation tabs
- **Home screen widgets:** 1x1, 2x1, 3x1, 4x1, 2x2, 3x2 and 3x3, with configurable buttons
- **Themes:** AMOLED Black, Midnight Dark and Light, with accent gradients
- **Options:** haptic feedback, keep screen on, use phone volume keys for TV volume, confirm before Power

## Download

Get the APK from the [latest release](https://github.com/shakeelbirmani/BT_Remote/releases/latest).

## Requirements

- Android 9 (API 28) or later
- A phone that supports the Bluetooth HID Device profile (some manufacturers disable it)
- A TV, PC or other host that accepts Bluetooth keyboards and remotes

Which buttons work depends on the host device.

## Getting started

1. Install the app and grant the **Nearby devices** permission (Location on Android 11 and earlier).
2. Open the **Devices** tab.
3. Tap **Discoverable** and pair from your TV or PC, or tap **Add device** to scan from the phone.
4. Once connected, use the Remote, Touchpad, Keys or Gamepad screens.

If the host was paired before and does not respond, remove the pairing on both devices and pair again.

## Build from source

You need a recent Android Studio that supports Android Gradle Plugin 9.5.3, plus Android SDK 37.

```bash
git clone https://github.com/shakeelbirmani/BT_Remote.git
cd BT_Remote
./gradlew assembleDebug
```

On Windows, use `gradlew.bat assembleDebug`. The APK is written to `app/build/outputs/apk/debug/`.

## Tech stack

- Kotlin and Jetpack Compose (Material 3)
- Android `BluetoothHidDevice` API
- Foreground service (`connectedDevice`)
- App widgets with `RemoteViews`

## Project structure

All source files are in `app/src/main/java/com/shakeelbirmani/btremote/`.

| File | Purpose |
|---|---|
| `MainActivity.kt` | Compose UI: screens, layout editor, settings |
| `HidManager.kt` | Pairing, connection and HID reports |
| `HidService.kt` | Foreground service and notification |
| `QuickButtonWidgetProvider.kt` | Home screen widgets |
| `WidgetActionReceiver.kt` | Handles widget button presses |
| `WidgetConfigActivity.kt` | Widget configuration screen |
| `WidgetIconDraw.kt` | Widget icon drawing |

## Author

Shakeel Ahmed Birmani
