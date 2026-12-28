# Data Collection, Storage & Sharing Inventory — TAMO (`dev.jwyet.tamo`)

**Audited Codebase Version:** `0.12.0` (`versionCode = 14`)  
**Audit Date:** 2026-12-24  
**Backend / Cloud Servers Operated by Developer:** **None**  
**Analytics / Ad / Tracking SDKs:** **None**  
**Cookies Used:** **None**

---

## 1. Local On-Device Data Categories

All user-entered and sensor-derived data below stays inside the application's private OS sandbox unless the user explicitly triggers an export, share intent, feedback email draft, or opt-in external network feature.

| Data Element | Code Source | Collected? | Purpose | Storage Location | Retention | Third-Party Sharing |
|---|---|---|---|---|---|---|
| **Display Name, Age (13+), Height, Weight, Goal Weight (opt.), Gender selection (`Male`/`Female`)** | `PrototypeState.kt`, `OnboardingPages.kt`, `TrainingStorage.kt` | Stored locally on device only (required in onboarding except optional goal weight) | Personalize workouts, calibrate calorie estimates (`estimatedKcal`), enforce 13+ minimum age | Android: `filesDir/training-state-v1.txt` (excluded from Auto Backup)<br>iOS: `NSDocumentDirectory/training-state-v1.txt` | Until user edits/resets in Settings or uninstalls | **None** |
| **Workout Routines, Exercises, Sets/Weights/Reps/RPE, Timestamps, Notes** | `PrototypeState.kt`, `TrainingPages.kt`, `TrainingStorage.kt` | Stored locally on device only | Log strength training sessions, PR detection, volume charts, progression tracking | Same local training state file | Until user clears history, erases all local data, or uninstalls | **None** (unless user exports CSV / `.tamo`) |
| **Manual Body Measurements & Food Logs (calories/macros)** | `PrototypeState.kt`, `PersonalCoach.kt`, `ProgressEditingPages.kt` | Stored locally on device only (optional) | Body progress tracking and offline coach daily calorie/protein calculations | Same local training state file | Until deleted/reset or uninstall | **None** |
| **Companion Customization, XP, Coins, Cosmetic Ownership** | `PrototypeState.kt`, `CosmeticShop.kt`, `CharacterAppearance.kt` | Stored locally on device only | Gamified progression UI & avatar display | Same local training state file | Until reset or uninstall | **None** |
| **Hardware Step Counter Counts & Daily Goal** | `StepCounter.android.kt`, `PrototypeState.kt` | Read from OS sensor locally (Android only; `ACTIVITY_RECOGNITION`) | Daily step goal tracking & weekly active calorie calculation | Android: `SharedPreferences("tamo_steps")` + `training-state-v1.txt` (`stepPrefs`); excluded from Auto Backup | Until erased in *Erase all local data* or uninstall | **None** |
| **GPS Latitude / Longitude Routes, Distance, Speed, Auto-Pause** | `ActivityLocation.android.kt`, `LocationTrackingService.kt`, `TrainingStorage.kt` | Recorded locally during active user-started outdoor sessions only (`ACCESS_FINE_LOCATION` / `COARSE` / `FOREGROUND_SERVICE_LOCATION`) | Measure route distance/pace, draw route polyline, build share card route previews (`200 m` endpoint trim on by default) | Android: memory session (`AndroidLocationSession`) -> `training-state-v1.txt` (`activityRoute`) upon saving | Until activity deleted, data erased, or uninstall | **None** unless user exports GPX/share card OR enables optional online map tiles (see Section 2) |
| **Progress Photos & Share Card Images** | `PhotoStorage.android.kt`, `PhotoStorage.ios.kt`, `ShareMedia.android.kt`, `ShareMedia.ios.kt` | Captured/selected by user only (`CAMERA` / OS Media Picker) | Private progress tracking (`photoPrivate = true` by default) or exporting PNG Flex share cards | Android: `filesDir/progress_photos/` (excluded from Auto Backup); temp captures/exports in `cacheDir/share-cards/` (auto-pruned >24h & wiped on reset)<br>iOS: `NSDocumentDirectory/progress_photos/` | Until deleted individually, erased via *Erase all local data*, or uninstall | Exported to Gallery (`MediaStore` / `PHPhotoLibrary`) or OS Share Sheet **only** upon explicit user action |
| **Coach Chat Threads, Memory Facts, Soreness/Fatigue Timestamps** | `PersonalCoach.kt`, `TrainingStorage.kt` | Stored locally when user chats with TAMO Coach | Maintain multi-turn context, remember likes/dislikes/injuries, adjust training suggestions | Same local training state file | Until user forgets memory (`Forget`), deletes thread, resets data, or uninstalls | **None** (100% local rule engine & on-device `llama.cpp` inference) |
| **Local Reminder Schedules & Preferences** | `Reminders.android.kt`, `TrainingStorage.kt` | Configured locally by user (`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`) | Fire scheduled workout/training notifications locally via `AlarmManager` | Android: `SharedPreferences("tamo_reminder_rules")` + `training-state-v1.txt`; excluded from Auto Backup | Until disabled/deleted, erased via *Erase all local data*, or uninstall | **None** |
| **Device Platform / OS Info** | `Platform.android.kt`, `Platform.ios.kt` | Read transiently in memory | User-Agent header (`TaMoFitness/1.0 (<package>; Android)`) for osmdroid tile downloads if opted-in; displayed on *About TAMO* | Transient (except osmdroid `tamo_osmdroid_prefs` on Android) | Transient / cleared on data reset | Sent in HTTP `User-Agent` only when Esri map tiles or Hugging Face downloads are opted into |

---

## 2. External Network Transfers (All Opt-In / User-Triggered)

| Endpoint / Provider | Trigger Condition | Data Transmitted | Default Status | Local Caching & Safeguards |
|---|---|---|---|---|
| **Esri ArcGIS REST Tile Service** (`https://server.arcgisonline.com/...`) | User explicitly turns **ON** *Online map tiles (Esri)* in *Privacy*, *Activity preferences*, or *Activity Prep* AND opens an outdoor map on Android | Requested map tile `(z, x, y)` coordinates (coarse/tile-level area around viewport center), IP address, `User-Agent` (`TaMoFitness/1.0 (dev.jwyet.tamo; Android)`) + optional `tamo_arcgis_token` (currently empty by default) | **OFF by default (`onlineMapTiles = false`)** | Tiles cached up to `150 MB` (`110 MB` trim) in `filesDir/osmdroid/tiles/` (excluded from Auto Backup, wiped on *Erase all local data*) |
| **Hugging Face Model Hub** (`https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/...`) | Only if a build/user initiates HTTP model download (Android Play release bundles the model inside `:tamo_ai_pack` offline asset pack) | HTTP GET request to model URL, IP address, `User-Agent: TaMoFitness/1.0` | **Not contacted during normal release usage** (`:tamo_ai_pack` is local install-time pack) | **HTTPS-only** (`validateHttpsModelUrl`), `instanceFollowRedirects = false`, redirect scheme check, `GGUF` magic header + byte size (`428,730,208`) + SHA-256 verification |
| **Email Composer (`mailto:feedback@tamo.app`)** | User writes message in *Settings → Help & feedback* and taps *Send feedback* | Feedback category & user-typed body passed via `mailto:` URI to OS email client | Manual action only | Fails safely without crash if no mail app exists; offers clipboard copy alternative |

---

## 3. Data Excluded From Cloud Backup

Per `androidApp/src/main/res/xml/backup_rules.xml` and `data_extraction_rules.xml`:
- `filesDir/training-state-v1.txt` (profile, measurements, workouts, routes, AI chats/memory)
- `sharedpref` (`tamo_steps`, `tamo_reminder_rules`, `tamo_osmdroid_prefs`)
- `filesDir/progress_photos/`, `filesDir/osmdroid/`, `filesDir/models/`, `filesDir/tamo_shares/`

Users manage portable backups explicitly via *Settings → Your local data → Save backup (.tamo) / Export CSV / Export GPX*.
