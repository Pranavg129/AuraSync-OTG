<div align="center">

<img src="docs/banner.png" alt="AuraSync OTG Hero Banner" width="100%" />

<br />

<img src="docs/logo.png" alt="AuraSync OTG Logo" width="84" />

# AuraSync OTG

**Checksum-verified USB OTG backup vault for Android — built with Kotlin, Jetpack Compose & iOS-inspired Glassmorphism.**

**Developed by [Pranav Goyal](https://github.com/Pranavg129)**

<br />

[![Release](https://img.shields.io/github/v/release/Pranavg129/AuraSync-OTG?color=007AFF&style=for-the-badge&logo=github)](https://github.com/Pranavg129/AuraSync-OTG/releases/tag/v1.0.0)
[![API](https://img.shields.io/badge/API-26%E2%80%9335-34C759?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Downloads](https://img.shields.io/github/downloads/Pranavg129/AuraSync-OTG/total?color=5856D6&style=for-the-badge)](https://github.com/Pranavg129/AuraSync-OTG/releases/latest)

<br />

**[⬇️ Download Latest APK (v1.0.0)](https://github.com/Pranavg129/AuraSync-OTG/releases/tag/v1.0.0)** &nbsp;•&nbsp; **[🐞 Report Issue](https://github.com/Pranavg129/AuraSync-OTG/issues)** &nbsp;•&nbsp; **[👤 Developer Profile](https://github.com/Pranavg129)**

</div>

---

## ✨ Verified Transfer Flow

<div align="center">
  <img src="docs/sync-flow.png" alt="Phone to USB-C OTG External SSD Verified Backup Flow" width="92%" />
  <br />
  <sub><i>Single-pass streaming copy → dual SHA-256 + CRC32 read-back verification → optional Safe Delete lock</i></sub>
</div>

---

## 📱 App Preview & Features

<table>
  <tr>
    <td width="38%" align="center" valign="top">
      <img src="docs/screenshots/dashboard.png" alt="AuraSync OTG Dashboard Screenshot" width="280" />
      <br />
      <sub><i>Real device capture (early v1.0.0 build — header logo, footer clearance & GitHub pill included in the latest APK release)</i></sub>
    </td>
    <td width="62%" valign="top">

### Why AuraSync OTG?

- **🔌 Plug-and-Play Auto-Detection** — Manifest + dynamic `BroadcastReceiver` for `ACTION_USB_DEVICE_ATTACHED`, `DETACHED`, and `MEDIA_MOUNTED` automatically wakes up and starts syncing when **Auto-Start on OTG Connect** is enabled.
- **💾 Universal Drive Compatibility** — Works with **exFAT**, **FAT32**, and OS-mounted **NTFS** via Android SAF (`ACTION_OPEN_DOCUMENT_TREE` + persisted URI), plus direct USB Host Mass Storage fallback via **`libaums:core:0.10.0`**.
- **🔐 Dual Checksum Verification** — Computes **SHA-256 + CRC32** in a single streaming pass during copy, then reads back the destination file from disk to verify byte-for-byte integrity before marking it **Verified**.
- **🧹 Safe Delete ("Free Up Phone Storage")** — Enforces a strict safety lock: never deletes a phone copy unless its SHA-256 metadata matches **and** the destination file still exists with the exact size on the connected drive. Shows a confirmation sheet with exact GB/MB space to be freed.
- **⚡ Uninterrupted Background Transfers** — Runs inside a `dataSync` Foreground Service with `PARTIAL_WAKE_LOCK`, live progress notification (speed in MB/s, percentage, file count, **Cancel** action), Android 15 `onTimeout()` handling, and a **Safely Eject** reminder.
- **🛡️ Production Edge-Case Protection** — Gracefully handles mid-transfer USB unplug `IOException` (deletes partial corrupt target file), warns below **15% battery** before spinning up high-power HDDs, and supports collision-safe duplicate handling (`Keep Both` / `Skip`).
- **🧊 Light iOS-Inspired Glassmorphism** — Soft off-white/ice-blue mesh gradient (`#F4F7FB` → `#E8F0FE`), blurred ambient pastel orbs (`Modifier.blur()` on API 31+), frosted translucent cards with crisp `1dp` inner borders, circular animated progress ring, and floating blurred bottom navigation pill.

    </td>
  </tr>
</table>

---

## 💽 Universal Drive Support

| Filesystem | Engine | Notes |
| :--- | :--- | :--- |
| **exFAT** | Android SAF (`SafStorageBackend`) | Full read/write with persisted URI permission |
| **FAT32** | Android SAF **or** `libaums:core:0.10.0` | Works both OS-mounted and via direct USB Host API without root |
| **NTFS** | Android SAF / Optional `ntfs-3g` JNI (`NtfsBridge`) | Native mount on modern Android 12+ devices; MBR/VBR signature detector + hook for bundling `libaurasync_ntfs.so` |

---

## 🏗️ Architecture

```mermaid
flowchart LR
    USB["USB OTG Drive (exFAT / FAT32 / NTFS)"] --> REC["UsbOtgReceiver & UsbDeviceMonitor"]
    REC --> SVC["BackupForegroundService (dataSync + WakeLock)"]
    SVC --> ENG["BackupEngine"]
    SRC["LocalSourceScanner (DCIM, Pictures, Movies, Downloads, SAF)"] --> ENG
    ENG --> CHK["ChecksumUtils (SHA-256 + CRC32)"]
    ENG --> BE["StorageBackend (SAF / libaums / NTFS Bridge)"]
    ENG --> DB["Room DB + DataStore Prefs"]
    DB --> SDM["SafeDeleteManager (Strict Checksum Lock)"]
    DB --> VM["MainViewModel (MVVM + StateFlow)"]
    VM --> UI["Jetpack Compose Glassmorphism UI"]
```

---

## 📥 Install APK (Recommended)

1. Go to the **[v1.0.0 Release Page](https://github.com/Pranavg129/AuraSync-OTG/releases/tag/v1.0.0)**.
2. Download **`AuraSyncOTG-v1.0.0-debug.apk`** (`17.96 MB`).
   - **SHA-256:** `CD1BF19EC1041E6CCE8148F39EEAA578E9A0086F2476C48236D6AC4F816F7BDB`
3. Install on any Android phone running **Android 8.0 – 15 (API 26–35)**.
4. Grant **Notifications** and **Media / All-Files Access** on first launch.

---

## 🛠️ Build From Source

### Prerequisites
- **Android Studio:** Ladybug (2024.2+) or newer
- **JDK:** 17
- **AGP:** `8.7.2` | **Kotlin:** `2.0.21` | **KSP:** `2.0.21-1.0.27`
- **Min SDK:** API 26 | **Target / Compile SDK:** API 35

### Steps
```bash
git clone https://github.com/Pranavg129/AuraSync-OTG.git
cd AuraSync-OTG
./gradlew assembleDebug
```
The compiled APK will be generated at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### Optional: Bundling Native `ntfs-3g` for Unmounted NTFS Drives
`libaums:core:0.10.0` natively handles **FAT32** (Apache 2.0). Most Android 12+ phones mount NTFS/exFAT natively through SAF, which AuraSync OTG supports automatically. To enable direct user-space NTFS read/write on older devices without kernel NTFS drivers:
1. Compile `ntfs-3g` via Android NDK/CMake into `libaurasync_ntfs.so` (`arm64-v8a`, `armeabi-v7a`).
2. Place the compiled `.so` files into `app/src/main/jniLibs/<abi>/`.
3. `NtfsBridge.isNativeLibraryLoaded` detects and binds them automatically at runtime.

---

## 📂 Project Structure

```text
com.pranavgoyal.aurasyncotg
├── AuraSyncApp.kt                 # Application singleton (DB, Prefs, Repository, USB Monitor)
├── MainActivity.kt                # Edge-to-edge host, permissions, SAF launchers, floating nav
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
    ├── theme/                     # Light iOS Glassmorphism Color / Type / Shape / Theme
    ├── components/                # AuraMeshBackground, GlassCard, GlassPill, ProgressRing, SafeDeleteSheet, AboutDialog, SplashOverlay
    ├── viewmodel/                 # MainUiState, MainViewModel (MVVM + Coroutines/StateFlow)
    └── screens/                   # HomeScreen, FoldersRulesScreen, HistoryLogsScreen
```

---

<div align="center">

<img src="docs/logo.png" alt="AuraSync OTG" width="48" />

**Crafted with precision by [Pranav Goyal](https://github.com/Pranavg129)**

[![GitHub](https://img.shields.io/badge/GitHub-Pranavg129-181717?style=flat-square&logo=github)](https://github.com/Pranavg129)

</div>
