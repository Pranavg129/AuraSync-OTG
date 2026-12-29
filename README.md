# AuraSync OTG

**Developed by Pranav Goyal** • [GitHub](https://github.com/Pranavg129)

A production-ready Android USB OTG backup vault built with **Kotlin**, **Jetpack Compose (Material 3)**, **iOS-inspired Glassmorphism**, **Room**, **DataStore**, **Android SAF**, and **`libaums`**.

---

## Key Features
- **Plug-and-Play USB OTG Detection:** Manifest + dynamic `BroadcastReceiver` (`UsbManager.ACTION_USB_DEVICE_ATTACHED`, `ACTION_USB_DEVICE_DETACHED`, `Intent.ACTION_MEDIA_MOUNTED`) with `res/xml/device_filter.xml` targeting USB Mass Storage class `8`.
- **Universal Drive Support:**
  - **SAF Engine (`SafStorageBackend`):** Uses `ACTION_OPEN_DOCUMENT_TREE` + `takePersistableUriPermission` for **exFAT**, **FAT32**, and OS-mounted **NTFS** drives.
  - **Direct USB Host Engine (`LibaumsStorageBackend`):** Uses `me.jahnen.libaums:core:0.10.0` with `chunkSize`-aligned buffered streams and `length` pre-allocation for direct **FAT32** access without root.
  - **NTFS Detection & Native Bridge (`NtfsBridge`):** Detects MBR/VBR filesystem OEM signatures (`NTFS`, `EXFAT`, `FAT32`) and conditionally loads `libaurasync_ntfs.so` (optional `ntfs-3g` JNI bridge) if bundled in `app/src/main/jniLibs/`.
- **Smart Incremental Sync & Dual Checksum Verification:** Single-pass streaming **SHA-256 + CRC32** copy followed by full read-back verification before marking any file as verified in Room.
- **Free Up Phone Storage (Safe Delete):** Enforces a strict safety lock—never deletes a source file unless its checksum matches **and** the destination file still exists with exact size on the connected drive. Displays a confirmation bottom sheet with exact GB/MB space & folder breakdown.
- **Foreground Service & WakeLock:** Runs inside `BackupForegroundService` (`dataSync` type) with `PARTIAL_WAKE_LOCK`, live progress notification (speed, percentage, file index, Cancel button), Android 15 `onTimeout()` handling, and a **Safely Eject** reminder upon completion.
- **Edge-Case Safety:** Catches mid-transfer USB unplug `IOException`, discards partial corrupt target files, warns below **15% battery** before spinning up external HDDs, and handles duplicate filenames (`Keep Both` / `Skip`).
- **iOS Glassmorphism UI:** Off-white/ice-blue mesh gradient (`#F4F7FB` → `#E8F0FE`), blurred ambient pastel orbs (`Modifier.blur()` on API 31+ with translucent fallback on API 26–30), frosted white cards (`0.65f` alpha + 1dp inner borders), rounded corners (`24.dp` cards, `16.dp` buttons, `CircleShape` pills & toggles), floating blurred bottom nav pill, and prominent **Pranav Goyal** attribution across Splash, Footer, and About dialog.

---

## Requirements & Build
- **Android Studio:** Ladybug (2024.2+) or newer
- **JDK:** 17
- **AGP:** 8.7.2 | **Kotlin:** 2.0.21 | **KSP:** 2.0.21-1.0.27
- **Min SDK:** API 26 (Android 8.0) | **Target / Compile SDK:** API 35 (Android 15)

### Open & Run
1. Open the `AuraSyncOTG` folder in **Android Studio**.
2. Wait for Gradle Sync to download dependencies from Google Maven and Maven Central.
3. Connect a physical Android device with USB OTG support (API 26–35) and press **Run**.

### Optional: Bundling Native `ntfs-3g` for Unmounted NTFS Drives
`libaums:core:0.10.0` supports **FAT32** out of the box (Apache 2.0 license). Most modern Android 12+ phones (Samsung, Xiaomi, OnePlus, Pixel) mount NTFS/exFAT drives natively via SAF, which AuraSync OTG supports automatically.
To add direct user-space NTFS read/write on older phones without native kernel mounting:
1. Compile `ntfs-3g` via Android NDK/CMake into `libaurasync_ntfs.so` for `arm64-v8a` / `armeabi-v7a`.
2. Place the `.so` binaries in `app/src/main/jniLibs/<abi>/`.
3. `NtfsBridge.isNativeLibraryLoaded` will automatically detect and bind them at runtime without changing the Gradle build.

---

## Architecture Overview
```text
com.pranavgoyal.aurasyncotg
├── AuraSyncApp.kt                 # Application singleton (DB, Prefs, Repository, USB Monitor)
├── MainActivity.kt                # Edge-to-edge host, permissions, SAF launchers, Floating nav
├── core/
│   ├── storage/                   # StorageBackend, SafStorageBackend, LibaumsStorageBackend, NtfsBridge, LocalSourceScanner
│   ├── sync/                      # ChecksumUtils (SHA-256 + CRC32), BackupEngine, SafeDeleteManager
│   ├── usb/                       # UsbDeviceMonitor, UsbOtgReceiver
│   └── util/                      # BatteryMonitor, FormatUtils, PermissionHelper
├── data/
│   ├── db/                        # Room Entities, DAOs, AuraSyncDatabase
│   ├── model/                     # Immutable domain models & enums
│   ├── prefs/                     # DataStore Preferences
│   └── repository/                # BackupRepository
├── service/                       # BackupForegroundService (dataSync + WakeLock), NotificationHelper
└── ui/
    ├── theme/                     # Light iOS Glassmorphism Color/Type/Shape/Theme
    ├── components/                # AuraMeshBackground, GlassCard, GlassPill, ProgressRing, SafeDeleteSheet, AboutDialog, SplashOverlay
    ├── viewmodel/                 # MainUiState, MainViewModel (MVVM + Coroutines/StateFlow)
    └── screens/                   # HomeScreen, FoldersRulesScreen, HistoryLogsScreen
```

---

**Crafted by Pranav Goyal**
