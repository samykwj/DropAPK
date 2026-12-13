# DropAPK - Ultra-Fast Android APK Manager & Sharer

**DropAPK** is a premium, open-source Android APK manager and extraction utility built with modern Jetpack Compose and Material 3. It allows users to extract, back up, share, and manage installed applications with zero cloud telemetry and instant 1-tap operation.

---

## 🌟 Features

- **⚡ Instant APK Extraction & Sharing**: Extract production APK files directly from your device and share via Quick Share, WhatsApp, or standard system targets.
- **📂 Automatic APK Backups**: Save extracted APK files directly to your device's `Downloads/AppShare` directory with 1-tap installation and management.
- **🔍 Fast Search & Smart Category Filters**: Instantly filter installed applications by User Apps, System Apps, Games, and Backups with instant real-time search.
- **📦 Multi-Select Batch Operations**: Select multiple applications simultaneously for batch APK extraction or uninstallation.
- **🛡️ Pre-Installed System App Safeguards**: Prominent warning confirmation dialogs before uninstalling critical pre-installed system applications.
- **➕ External APK File Installer**: Install custom APK files directly from your local storage using the built-in floating action button.
- **🎨 Pure OLED Black & Dynamic Theme**: Premium dark-first glassmorphic user interface supporting System, Light, and Pure OLED Black themes.

---

## 🛠️ Technical Details & Architecture

- **UI & Design**: Declarative Jetpack Compose UI with Material 3, custom squircle shapes, and pixel-perfect density snapping (`toPxSnapped()`).
- **Tactile Haptic Engine**: Custom `Modifier.pressFeel` touch handling with two-phase spring scaling (0.95x down to 1.02x overshoot) and multi-API vibration fallback (`Haptics.kt`).
- **Dynamic Fading Edges**: Hardware-accelerated `Modifier.fadingEdges` using offscreen compositing to fade scroll boundaries dynamically.
- **Asynchronous Coroutines & I/O**: Package scanning and APK extraction executed asynchronously off the main thread on `Dispatchers.IO` to prevent ANRs.
- **Secure File Sharing**: Full `FileProvider` integration for secure inter-app URI sharing on Android 7.0+ (API 24 to 37).

---

## 📥 Installation

1. Clone or download this repository.
2. Open the project in **Android Studio (Ladybug or newer)**.
3. Build the APK using `./gradlew app:assembleRelease` or via **Build > Generate Signed Bundle / APK**.
4. Transfer the `.apk` file to your Android device (API 24+) and tap to install.

---

## 👤 Author

Developed with care by **Samy Kahwaji**.
