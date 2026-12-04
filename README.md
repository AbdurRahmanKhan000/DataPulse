<div align="center">

# 📡 DataPulse

### A lightweight, on-device Android utility for tracking per-app Mobile and Wi-Fi data usage in real time.

![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge)
![Room](https://img.shields.io/badge/Storage-Room%20%2B%20DataStore-2ea44f?style=for-the-badge)
![WorkManager](https://img.shields.io/badge/Sync-WorkManager-1f6feb?style=for-the-badge)
![Android](https://img.shields.io/badge/Android-API%2024%2B-3DDC84?style=for-the-badge)

</div>

---

## 📋 Table of Contents

- [About The Project](#-about-the-project)
- [Key Features](#-key-features)
- [How It Works](#-how-it-works)
- [Tech Stack](#-tech-stack)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
- [Security & Privacy Decisions](#-security--privacy-decisions)
- [Known Limitations](#-known-limitations)
- [License](#-license)
- [Contact](#-contact)

---

## 🎯 About The Project

Most built-in data monitors only show coarse monthly totals and rarely give immediate feedback on background traffic spikes. **DataPulse** reads Android's hardware network counters through `NetworkStatsManager` to break down Mobile and Wi-Fi consumption per application, persist historical snapshots locally, and alert you before daily or billing-cycle limits are crossed.

Everything runs strictly on the device with no `INTERNET` permission, no cloud sync, and no external tracking.

---

## ✨ Key Features

| Module | What It Does |
|---|---|
| 🔐 **Guided Usage Access Flow** | Checks `PACKAGE_USAGE_STATS` via `AppOpsManager`, opens system Usage Access settings, and unlocks the dashboard automatically on resume |
| ⚡ **Real-Time Telemetry** | Polls active counters every 3 seconds while open and highlights the active network (`WI-FI`, `CELL`, or `OFF`) |
| 📊 **Interactive Stacked Charts** | Custom Compose `Canvas` bar charts for **Today (Hourly)**, **7 Days**, and **30 Days** with tap-to-inspect bucket readouts |
| 📱 **Per-App Breakdown & Detail Sheet** | Searchable, sortable app list with RX (download) / TX (upload) metrics and a modal detail sheet showing per-app hourly and 14-day history |
| ⏱️ **Background WorkManager Sync** | Persists hourly, daily, and per-app snapshots to a local Room database every 15 minutes |
| 🔔 **Threshold Push Alerts** | Evaluates daily and cycle Mobile/Wi-Fi limits with early-warning triggers and deduplicated notifications |

---

## 🔬 How It Works

```mermaid
flowchart LR
    A["System NetworkStatsManager"] --> B["NetworkStatsDataSource"]
    B --> C["UsageRepository"]
    D["WorkManager (15m Periodic)"] --> C
    E["Foreground Ticker (3s)"] --> C
    C --> F["Room Database + DataStore"]
    C --> G["ThresholdEvaluator"]
    G --> H["Push Notification Alerts"]
    F --> I["Dashboard & Settings ViewModels"]
    I --> J["Jetpack Compose UI"]
```

---

## 🛠️ Tech Stack

| Category | Technology | Role |
|---|---|---|
| **Language** | Kotlin | Application, background worker, and unit tests |
| **UI Framework** | Jetpack Compose + Material 3 | Dark telemetry interface, custom `Canvas` charts, adaptive layouts |
| **System Telemetry** | `NetworkStatsManager`, `AppOpsManager`, `ConnectivityManager` | Device and per-UID RX/TX byte queries |
| **Local Persistence** | Room (KSP) + Jetpack DataStore | Historical hourly/daily/app records and validated threshold preferences |
| **Background Execution** | WorkManager (`CoroutineWorker`) | Periodic 15-minute and on-demand snapshot persistence |
| **Navigation** | Navigation Compose + Kotlin Serialization | Type-safe route management |

---

## 📂 Project Structure

```text
app/src/main/java/com/example/
├── DataPulseApplication.kt       # App container & periodic sync scheduling
├── MainActivity.kt               # Edge-to-edge host, lifecycle observer, nav rail/bar
├── data/
│   ├── local/                    # Room database, entities, and parameterized DAO
│   ├── preferences/              # DataStore settings with read/write sanitization
│   ├── repository/               # UsageRepository merging live counters & Room flows
│   └── system/                   # NetworkStatsManager, PackageResolver, AppOps checker
├── model/                        # Domain models for buckets, apps, filters, settings
├── notifications/                # NotificationHelper & ThresholdEvaluator
├── worker/                       # DataSyncWorker (15m periodic + immediate sync)
└── ui/
    ├── components/               # Stacked Canvas bar charts, hero cards, icon badges
    ├── screens/                  # Dashboard, Permission onboarding, App detail, Settings
    ├── theme/                    # Dark telemetry color tokens, shapes, local fonts
    └── viewmodel/                # DashboardViewModel & SettingsViewModel
```

---

## 🚀 Getting Started

### Prerequisites

- Android Studio (latest stable) with **JDK 11+**
- Android SDK **API 36** (minimum supported device: **API 24 / Android 7.0**)

### Build & Run

```bash
# Clone the repository
git clone https://github.com/AbdurRahmanKhan000/DataPulse.git
cd DataPulse

# Build debug APK
gradle :app:assembleDebug

# Run unit tests
gradle :app:testDebugUnitTest
```

On first launch, tap **Grant Usage Access**, enable **DataPulse** under system Usage Access settings, and return to the app.

---

## 🔎 Security & Privacy Decisions

| Decision | Reasoning |
|---|---|
| **Zero `INTERNET` permission** | DataPulse has no network client; telemetry cannot leave the device |
| **Backup & transfer disabled** | `allowBackup="false"` and explicit XML exclusions prevent local usage history from syncing to backups |
| **Read & write preference sanitization** | Settings clamp numeric bounds and reject non-finite values on both reads and writes |
| **Input & cache bounds** | App search strips control characters and caps length; app icon drawables are held in a bounded `LruCache` |
| **Parameterized Room queries** | All SQLite queries use compile-time Room bindings rather than dynamic string concatenation |

---

## 🗺️ Known Limitations

- **Usage Access dependency**: Android restricts `NetworkStatsManager` queries until the user manually enables `PACKAGE_USAGE_STATS` in system settings.
- **System bucket granularity**: Android's `NetworkStatsManager` aggregates hardware counters into system-defined intervals (commonly 15–120 minutes depending on OS version), so hourly bar precision reflects OS bucket boundaries.
- **WorkManager minimum interval**: Android enforces a 15-minute minimum period for background `PeriodicWorkRequest` jobs; sub-minute updates run only while the app is in the foreground.

---

## 📄 License

No license has been specified yet for this repository. Until one is added, all rights are reserved by the author.

---

## 📬 Contact

<div align="center">

**Abdur Rahman Khan**
Computer Science Undergraduate — UET Peshawar

[![Email](https://img.shields.io/badge/Email-D14836?style=for-the-badge&logo=maildotru&logoColor=white)](mailto:abdurrehman200khan@gmail.com)
[![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=for-the-badge&logo=linkedin&logoColor=white)](https://www.linkedin.com/in/abdur-rahman-khan-a51ba33ab/)
[![GitHub](https://img.shields.io/badge/GitHub-100000?style=for-the-badge&logo=github&logoColor=white)](https://github.com/AbdurRahmanKhan000)

If this project is useful to you, consider giving it a ⭐ — it helps others find it too.

</div>
