# DropAPK

> **⚠️ Note:** DropAPK is currently in active development. You may encounter bugs or incomplete features. Feedback and bug reports are welcome!

DropAPK is a lightweight, open-source Android application for extracting, backing up, sharing, and managing installed APKs. 

Built entirely with Jetpack Compose, DropAPK provides a fast, local-first experience with no ads, no trackers, and no cloud telemetry. Whether you need to back up a system app or share an APK with a friend, DropAPK handles it directly on your device.

## Features

- **Extract & Share:** Pull production APKs directly from your device and share them via Quick Share, WhatsApp, or standard system targets.
- **Local Backups:** Save extracted APK files directly to your `Downloads/DropAPK` folder with 1-tap installation.
- **Search & Filters:** Quickly find apps and filter by User Apps, System Apps, Games, or Backups.
- **Batch Operations:** Select multiple apps at once to extract, share, or uninstall them in bulk.
- **Safety First:** Built-in warning dialogs prevent accidental uninstallation of critical system apps.
- **External Installer:** Install external `.apk` files directly from local storage via the built-in file picker.
- **OLED Dark Mode:** A true-black, high-contrast UI designed to look clean and run smoothly on modern Android devices.

## Technical Details

DropAPK is built to be fast and not hog your battery.

- **UI:** 100% Jetpack Compose with Material 3. Includes custom shape tokens, pixel-perfect density snapping, and dynamic fading edges.
- **Tactile Haptics:** A custom `Modifier.pressFeel` engine that applies two-phase spring scaling and multi-API vibration fallbacks without breaking scroll gestures.
- **Threading:** All package scanning and APK extraction runs on `Dispatchers.IO` to prevent UI jank or ANRs.
- **Security:** Uses `FileProvider` to securely share URIs with other apps on Android 7.0+ (API 24+).
- **No Background Services:** The app does no background polling, no analytics, and requires no internet connection to function.

## Installation

1. Go to the [Releases](https://github.com/samykwj/DropAPK/releases) page.
2. Download the latest `DropAPK-v1.0.0.apk`.
3. Install it on your Android device (Android 7.0 / API 24 or higher required). You may need to enable "Install from unknown sources."

## Building from Source

1. Clone the repo:
   ```bash
   git clone https://github.com/samykwj/DropAPK.git

Developed by Samy Kahwaji
