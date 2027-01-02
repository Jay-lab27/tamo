# Privacy Policy — TAMO

**Effective Date:** `[OWNER_ACTION_REQUIRED: Set publication date before release]`  
**Application Name:** TAMO  
**Package / Bundle Identifier:** `dev.jwyet.tamo`  
**Version Audited:** `0.12.0` (`versionCode = 14`)  
**Developer / Publisher:** `jwyetdev` (`[OWNER_ACTION_REQUIRED: Insert legal full name/entity name if different from jwyetdev for billing/tax disclosures]`)  
**Business / Mailing Address:** `[OWNER_ACTION_REQUIRED: Insert developer physical postal address required under GDPR / CCPA / Play Store / Philippine DPA disclosures]`  
**Privacy & Support Contact:** `bitdevwork@gmail.com`  
**Hosted Web URL (Play Console / App Store):** `https://jay-lab27.github.io/tamo/privacy-policy.html`  
**Official Feedback Portal:** `https://jay-lab27.github.io/tamo/`

> [!IMPORTANT]
> This Privacy Policy has been prepared to match TAMO's actual implementation in source code as of version `0.12.0`. Before commercial distribution on Google Play or the Apple App Store, replace all `[OWNER_ACTION_REQUIRED: ...]` placeholders and have qualified legal counsel review compliance for your target jurisdictions (including the Philippine Data Privacy Act of 2012, GDPR/UK GDPR, and US state privacy laws such as CCPA/CPRA).

---

## 1. Summary of How TAMO Works (Local-First, Zero Trackers)

TAMO is an **offline-first personal fitness companion** designed to store training records directly on your device:

- **No TAMO user accounts or cloud servers:** TAMO does not create accounts, operate remote user databases, or upload your training logs to developer servers.
- **No advertisements and no ad IDs:** TAMO integrates zero advertising SDKs and does not access Google Play Advertising ID or Apple IDFA.
- **No third-party analytics SDKs:** TAMO contains zero crash-reporting SDKs, behavioral telemetry SDKs, or cross-app tracking tools.
- **No tracking cookies:** TAMO does not render a web view with cookies and sets zero browser or HTTP tracking cookies.

---

## 2. Information You Enter or Record (Stored Locally on Device)

All personal and fitness records below are stored exclusively in app-private storage on your device (and are **not** collected on developer servers):

| Category | Examples Stored Locally | Purpose | Required vs Optional |
|---|---|---|---|
| **Profile & Body Metrics** | Display name, age (13+), height, weight, goal weight (optional), gender selection (`Male`/`Female` for biometric formula baseline), unit preference, activity level | Personalize starter workouts, weight/distance display, and approximate calorie-burn calculations | Required during guided onboarding (except goal weight, which is optional); editable or erasable anytime |
| **Workout & Nutrition Logs** | Routines, custom exercises, completed sets/weights/reps/RPE, session timestamps, workout notes, manual measurement notes, local food logs (meal name, calories, macros) | Track workouts, personal records (PRs), estimated calorie/protein guidance, and training history | User-entered when logging workouts/meals |
| **Steps & Activity / GPS Tracks** | Daily step goal, manual step entries, Android hardware step-counter deltas (`tamo_steps`), workout durations, distances, and GPS latitude/longitude route tracks | Track cardio/outdoor workouts, calculate distance/pace, auto-pause when stopped, and render share cards | Activity tracking is optional; live GPS requires explicit Location permission and user opt-in per activity |
| **Local Progress Photos & Share Media** | Progress photos captured or picked in-app (`progress_photos/`), temporary share card renders (`cacheDir/share-cards/`) | Compare training progress privately or create shareable recap cards at your request | Optional; progress photos are kept private from share recaps by default (`photoPrivate = true`) and share endpoints trim 200 m by default (`hideRouteEnds = true`) |
| **On-Device AI Coach History & Memory** | Coach chat threads, user prompts, Coach replies, explicit remembered preferences (`coachMemoryEntries`), sore-muscle/fatigue timestamps | Provide personalized offline workout suggestions and remember preferences across sessions | Stored locally only when you use TAMO Coach; individual memories and threads can be edited/forgotten/deleted |
| **App Settings & Reminders** | Theme, reduced motion, sound/haptics, local reminder schedules, workout reminders, virtual coin/XP/cosmetic progression | Persist preferences and trigger local device reminder notifications | Optional; reminder notifications require permission on Android 13+ |

### Storage Locations
- **Optional form analysis on Android and iOS:** Camera frames are processed on the device. Saving an analysis stores its feedback and a compact representative joint diagram in the workout record. A silent video is retained in app-private storage only when you choose to keep it. Saved videos are excluded from app backups and can be deleted from workout history.
- **Android:** App-private internal files (`filesDir/training-state-v1.txt`, `filesDir/progress_photos/`, `filesDir/osmdroid/`, `filesDir/models/`) and private `SharedPreferences` (`tamo_steps`, `tamo_reminder_rules`, `tamo_osmdroid_prefs`). On Android, `training-state-v1.txt`, `sharedpref`, `progress_photos/`, `osmdroid/`, `models/`, and `tamo_shares/` are explicitly excluded from Google Cloud Auto Backup and device-to-device transfer (`backup_rules.xml` and `data_extraction_rules.xml`).
- **iOS:** App-private `NSDocumentDirectory` (`training-state-v1.txt`, `progress_photos/`). Any legacy entry under `NSUserDefaults` (`tamo_training_state_v1`) is migrated/removed on write and cleared during local data erasure.

---

## 3. Device Permissions Used

Permissions are requested only when needed for the feature you choose to run:

| Permission | Platform | Purpose & Scope |
|---|---|---|
| **Location (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `FOREGROUND_SERVICE_LOCATION`)** | Android | Measures outdoor GPS distance, pace, auto-pause, and route polyline during active outdoor sessions, continuing via a visible foreground notification (`LocationTrackingService`) if you lock your screen. *(Unused location permission keys are omitted from iOS `Info.plist` while iOS live GPS is inactive.)* |
| **Activity Recognition (`ACTIVITY_RECOGNITION`)** | Android | Reads your device's hardware step counter/detector sensor locally for daily step tracking. *(iOS uses manual step entry; unused motion permission keys are omitted from iOS `Info.plist`.)* |
| **Camera (`CAMERA`) / Photo Picker** | Android & iOS | Captures progress photos (`StudioCamera` / `LiveCamera`) or imports existing images via the OS picker (`PickVisualMedia` on Android / Photos picker on iOS) for progress comparison or Flex share cards. |
| **Notifications & Boot Completed (`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`)** | Android | Delivers local training/workout reminders you configure and milestone alerts (when enabled), and re-arms scheduled local alarms after device reboot or time changes. |
| **Network (`INTERNET`, `ACCESS_NETWORK_STATE`)** | Android (Opt-In Features) | Used **only** if you explicitly enable online Esri map tiles or trigger an optional Hugging Face AI model download. |

---

## 4. Optional Third-Party Connections

TAMO runs offline by default. External network connections occur **only** in these cases:

1. **Online Map Tiles — Esri ArcGIS (`server.arcgisonline.com`):**
   - **Default State:** **OFF by default** (`onlineMapTiles = false`). GPS recording and route overlays work offline without map tile downloads.
   - **When You Opt In:** Enabling *Online map tiles (Esri)* in *Settings → Privacy*, *Settings → Activity preferences*, or *Activity Prep* allows Android `MapView` / tile prewarming to fetch street/topo tiles from Esri ArcGIS servers. That request transmits the requested map tile coordinates, app User-Agent (`TaMoFitness/1.0`), and your device's IP address directly to Esri (governed by Esri's privacy terms). Tiles are cached locally under `filesDir/osmdroid/`.
2. **Optional AI Model Download — Hugging Face (`huggingface.co`):**
   - Android release bundles include the offline model (`qwen2.5-0.5b-instruct-q4_0.gguf`, 428,730,208 bytes) inside the `:tamo_ai_pack` install-time asset pack.
   - If you trigger an in-app model download (for builds/configurations fetching over HTTPS), TAMO connects exclusively over **HTTPS** (rejecting non-HTTPS redirects) to Hugging Face and verifies file byte size and SHA-256 checksum before loading. AI inference runs **100% locally on your device**; prompts and answers are never sent to Hugging Face or any external AI API.
3. **User-Initiated Exports & Feedback:**
   - Exporting `.tamo` backups, `.csv` logs, `.gpx` routes, saving share images, invoking the OS share sheet, or opening a `mailto:bitdevwork@gmail.com` feedback draft transfers data only to the app, destination folder, or mail client you select.

---

## 5. Data Retention & Deletion Rights

- **Retention:** Because TAMO stores data locally on your device with no developer cloud servers, your data remains on your device only until you modify it, delete it, erase all local data, or uninstall the app.
- **Granular Controls:** You can delete individual workout/activity sessions, edit measurements, delete individual progress photos, forget individual Coach memories (`Forget`), delete Coach chat threads, or use *Settings → Your local data → Clear history*.
- **Full Device Erasure:** Going to *Settings → Your local data → Erase all local data* permanently deletes:
  - Profile, routines, custom exercises, workout/activity logs, food logs, step logs, and virtual shop progress (`training-state-v1.txt`)
  - Step-sensor `SharedPreferences` (`tamo_steps`), reminder `SharedPreferences` (`tamo_reminder_rules`) + scheduled `AlarmManager` alarms/notifications, and map preferences (`tamo_osmdroid_prefs`)
  - Stored progress photos (`progress_photos/`)
  - Cached map tiles (`osmdroid/`), temporary share/capture images (`share-cards/`, `tamo_shares/`), and downloaded AI model files (`models/`)
  - Active GPS location tracking state and iOS `NSUserDefaults` (`tamo_training_state_v1`)
- **Regional Rights (Philippine DPA of 2012, GDPR/UK GDPR, CCPA/CPRA):** Depending on your jurisdiction, you have rights to access, rectify, export/port, restrict, or erase your personal data. Because all data resides locally on your device, TAMO fulfills access, portability (`.tamo` / `.csv` / `.gpx` export), rectification, and erasure directly on-device with no server delay. For questions or support requests, email `bitdevwork@gmail.com`.

---

## 6. Children's Privacy

- TAMO is intended strictly for users **aged 13 and older** (or the higher minimum digital consent age in your country if applicable).
- Onboarding input validation rejects ages below **13** (`13..120`), and the Coach safety filter declines storing personal details for users who indicate they are under **13**.
- TAMO does not knowingly collect personal information from children under 13.

---

## 7. Security Safeguards

- All primary user data stays within OS-enforced app-private sandboxes.
- Personal training state files and preference files are excluded from Android Auto Backup and unencrypted device-to-device cloud transfer.
- Model downloads enforce HTTPS-only transport (with `instanceFollowRedirects = false` and scheme validation per redirect hop) plus GGUF magic-header, byte-length, and SHA-256 verification before native `llama.cpp` loading.
- File sharing uses scoped `FileProvider` URIs (`${applicationId}.sharefiles`) and bounded input sizes (`<= 16 MB` state files, `<= 5 MB` GPX imports).

---

## 8. Changes to This Policy & Contact

Material updates to this Privacy Policy will be reflected inside the app (`Settings → About TAMO → Privacy policy`) and at the published web Privacy Policy URL before release.

**Contact:** `bitdevwork@gmail.com` · Portal: <https://jay-lab27.github.io/tamo/> (`[OWNER_ACTION_REQUIRED: Insert legal entity postal address if required]`)
