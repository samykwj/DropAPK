# DropAPK

> **⚠️ Note:** DropAPK is currently in active development and experimental. You may encounter bugs or incomplete features. Jumps between builds/versions are expected due to ongoing testing and features under development. Feedback and bug reports are welcome!

DropAPK is a lightweight, open-source Android application for extracting, backing up, sharing, and managing installed APKs.

Built entirely with Jetpack Compose, DropAPK provides a fast, local-first experience with no ads, no trackers, and no cloud telemetry. Whether you need to back up a system app, inspect its manifest, or share an APK with a friend, DropAPK handles it directly on your device.

## Features

- **Extract & Share:** Pull production APKs directly from your device and share them via Quick Share, WhatsApp, or standard system targets.
- **Local Backups:** Save extracted APK files directly to your `Downloads/AppShare` folder with 1-tap installation.
- **APK Manifest Inspector:** View requested permissions and declared activities inside the App Info bottom sheet.
- **Search & Filters:** Quickly find apps and filter by User Apps, System Apps, Games, or Backups.
- **Batch Operations:** Select multiple apps at once to extract, share, or uninstall them in bulk.
- **Safety First:** "Hide System Apps" is enabled by default with warning dialogs before removing critical system apps.
- **Swipe Gestures & Collapsible Cards:** Swipe left/right between tabs and expand/collapse What's New, Diagnostics, and App Info cards.
- **Expandable Privacy Policy:** Clear breakdown of local processing, permissions, and GitHub-only update checks.
- **In-App Updates (In Development):** Built-in GitHub update checker is currently being stabilized.
- **External Installer:** Install external `.apk` files directly from local storage via the built-in file picker.
- **OLED Dark Mode:** A true-black, high-contrast UI with neutral grey switches and 28dp grouped glass cards.

## Technical Details

DropAPK is built to be fast and not hog your battery.

- **UI & Design:** 100% Jetpack Compose with Material 3. Includes custom shape tokens, neutral semantic colors, pixel-perfect density snapping, and dynamic fading edges.
- **Tactile Haptics:** A custom `Modifier.pressFeel` / `pressableItem` engine that applies two-phase spring scaling (0.95x down to 1.02x overshoot) and multi-API vibration fallbacks without breaking scroll gestures.
- **Threading:** All package scanning, manifest inspection, and APK extraction runs on `Dispatchers.IO` to prevent UI jank or ANRs.
- **Security:** Uses `FileProvider` to securely share URIs with other apps on Android 7.0+ (API 24+).
- **No Background Services:** The app does no background polling, no analytics, and requires no internet connection (except for the GitHub update checker) to function.

## Installation

1. Go to the [Releases](https://github.com/samykwj/DropAPK/releases) page.
2. Download the latest `DropAPK-v1.2.5.apk`.
3. Install it on your Android device (Android 7.0 / API 24 or higher required). You may need to enable "Install from unknown sources."

## Building from Source

1. Clone the repo:
   ```bash
   git clone https://github.com/samykwj/DropAPK.git

Developed by Samy Kahwaji
1. Clone the repo:
   ```bash
   git clone https://github.com/samykwj/DropAPK.git
