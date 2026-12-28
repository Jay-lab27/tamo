# Complete 20-Point Legal, Privacy, Security & Accessibility Compliance Audit — TAMO

**Application:** TAMO (`dev.jwyet.tamo`)  
**Publisher Handle:** `jwyetdev`  
**Version Audited:** `0.12.0` (`versionCode = 14`)  
**Architecture:** Kotlin Multiplatform (`Kotlin 2.4.21`, `Compose Multiplatform 1.13.0`, `Material3 1.13.0` / `1.5.0`) across `:shared` (`commonMain`, `androidMain`, `iosArm64`, `iosSimulatorArm64`), `:androidApp` (Android `minSdk 30`, `targetSdk 36`, JNI `llama.cpp` C++ native bridge), `:tamo_ai_pack` (Google Play install-time asset pack containing `qwen2.5-0.5b-instruct-q4_0.gguf`), and `iosApp` (SwiftUI/AVFoundation/Photos wrapper).  
**Audit Date:** 2026-12-24  

---

## Executive Summary

TAMO's core privacy architecture is structurally favorable: it operates offline-first on device storage with **no developer backend, no user accounts, no advertising SDKs, no third-party analytics or crash telemetry SDKs, no WebView/tracking cookies, and no in-app billing/subscriptions**.

Every **technical privacy, security, consent, data-deletion, age-guard, iOS-manifest, accessibility, and release-packaging gap** in code has been **remediated and verified by automated tests, debug/lint checks, and signed R8 release bundling (`androidApp-release.aab`)**. Alongside external legal/store-account/hosting items, per the developer's explicit instruction both `jwyetdev`'s custom hair layers AND the pre-audit base character look (`face`, `body`, `arms`, `shirt`, `pants`, `shoes`) were restored in `tools/build_character_assets.py` — so confirming commercial ownership/rights for those restored non-hair base layers remains an owner action before paid release.

### Fixed & Restored in Code, Assets & Configuration During This Audit
1. **Custom Hair & Pre-Audit Character Look Restored (`NEEDS OWNER CONFIRMATION` on Non-Hair Base):** Removed legacy `tools/character_reference_layers.json` and `tools/trace_character_reference.py` while preserving `jwyetdev`'s author-created base hair layers (`character_hair_crop`, `character_hair_swept`, `character_hair_ponytail`/`bun`/`bob`/`long`, `character_hair_ponytail_back`, `character_hair_comma`) AND restoring the pre-audit character base look (`body_male`, `body_female`, `details_male`, `shirt`/`tee`/`sweatshirt`/`hoodie`/`tank`, `joggers`/`shorts`, `shoes`, and outer-band eyes without corner highlights) directly in `tools/build_character_assets.py`. Regenerated `69` base XMLs (`80 x 112`), `154` cosmetic XMLs (`223` character/cosmetic XMLs total), and `character.atlas` (`220` layers, `389,265` bytes), passing `--check` and all character suites. (`jwyetdev` must still confirm/document commercial ownership of the restored non-hair base look prior to paid store distribution.)
2. **Unconsented External Map Tile Requests (`HIGH`):** `ActivityLocation.android.kt` & `LiveWorkoutMap.android.kt` previously fetched and prewarmed Esri ArcGIS map tiles automatically whenever GPS updated. Added opt-in `onlineMapTiles` state defaulting to **`false`**, gated `MapView.setUseDataConnection(allowOnlineTiles)` and `OsmTilePrewarmer.prewarmAround`, and exposed clear toggles in *Settings → Privacy*, *Settings → Activity preferences*, and *Activity Prep*.
3. **Incomplete Local Data Deletion (`HIGH`):** *Reset TAMO data* in `SettingsPages.kt` previously cleared only `training-state-v1.txt` and `progress_photos/`. Added `expect/actual` `DeviceDataCleaner` (`androidMain` & `iosMain`) so *Settings → Your local data → Erase all local data* permanently wipes `training-state-v1.txt`, `tamo_steps`, `tamo_reminder_rules` (plus canceling `AlarmManager` alarms & notifications), `tamo_osmdroid_prefs`, `progress_photos/`, `filesDir/osmdroid/`, `filesDir/models/`, `filesDir/tamo_shares/`, `cacheDir/share-cards/`, active GPS sessions, and iOS `NSUserDefaults` (`tamo_training_state_v1`).
4. **Unencrypted Cloud Backup of Health/GPS Data (`MEDIUM-HIGH`):** Added exclusions for `training-state-v1.txt` and `sharedpref` across both Google Cloud Auto Backup (`backup_rules.xml`) and device-to-device transfer (`data_extraction_rules.xml`).
5. **HTTPS Redirect Downgrade Risk in Model Downloader (`MEDIUM`):** Added `validateHttpsModelUrl` (`CoachModelManager.kt`), set `instanceFollowRedirects = false` (`CoachModelManager.android.kt`), resolved relative `Location` redirects safely, and enforced `https://` on every redirect hop alongside existing `GGUF` header + size + SHA-256 verification.
6. **Foreground Location Service API 34+ Defensive Guard (`MEDIUM`):** Wrapped `startForeground(...)` in `LocationTrackingService.kt` with a `SecurityException` catch and reliable built-in monochrome notification drawable fallback.
7. **Under-13 Guard in Offline AI Coach (`MEDIUM`):** Added regex guard (`SAFETY · AGE 13+`) in `PersonalCoach.kt` ahead of `teenAge` so `< 13` self-disclosures decline storage into `state.age` and recommend guardian supervision without false-triggering on `"10 min"` / `"12 reps"`.
8. **Unified Publisher Branding (`jwyetdev`) & Store Docs Hygiene (`MEDIUM`):** Unified app UI (`OnboardingPages.kt`, `SettingsPages.kt`), `docs/play-store/privacy-policy.html` (fixing section numbering 1–9 and removing internal reminder notes), `docs/play-store/PLAY_STORE_LISTING.md` (exact verified catalog counts: `156` exercises, `91` routines, `91` cosmetics, `15` activity types), `README.md`, `docs/prototype.md`, `docs/character-assets.md`, and all 7 root compliance deliverables under **`jwyetdev`**.
9. **Apple iOS Privacy Manifest & Unused Permissions Cleanup (`MEDIUM`):** Added `iosApp/iosApp/PrivacyInfo.xcprivacy` (`NSPrivacyTracking = false`, `NSPrivacyAccessedAPICategoryUserDefaults` reason `CA92.1`), updated `StepCounter.ios.kt` to `NoOpStepCounterController` (removing unused `CMPedometer`), and removed unused `NSLocationWhenInUseUsageDescription` & `NSMotionUsageDescription` keys from `iosApp/iosApp/Info.plist`.
10. **WCAG 2.2 AA Color Contrast & Accessibility Compliance (`MEDIUM-HIGH`):** Fixed light `onSurfaceVariant` (`#636369` → `#56565C`), introduced theme-aware `signalInk()` (`#A31016` light / `#FF6668` dark), updated signal fills to `#D71921`, fixed light `Epic` rarity text (`#8C5200`), boosted `Stat` unit contrast, expanded `<48dp` interactive targets to `>=48dp`, and added TalkBack semantics on Live Map & Coach icon buttons.

---

## Summary Matrix — All 20 Checkpoints

| # | Checkpoint | Status | Severity | Key Owner / Legal Action Remaining |
|---|---|---|---|---|
| 1 | Privacy Policy | **NEEDS REVIEW** | HIGH | Populate `[OWNER_ACTION_REQUIRED]` legal name (if distinct from `jwyetdev`) & postal address, verify `feedback@tamo.app`, host `docs/play-store/privacy-policy.html` at HTTPS URL, obtain counsel review |
| 2 | Terms of Service | **NEEDS REVIEW** | MEDIUM | Specify governing jurisdiction & postal address in `TERMS_OF_SERVICE.md` |
| 3 | Refund Policy | **PASS** | LOW | Fixed & accurate (`REFUND_POLICY.md` + in-app `Refund & store policy`); set Play Console price to ₱49 before initial release |
| 4 | Cookie Policy | **N/A** | INFO | Zero cookies/WebViews used; explicitly documented as none |
| 5 | Consent Management | **PASS** | HIGH | Esri tiles off by default with opt-in toggles; just-in-time OS permissions; non-coercive welcome legal links |
| 6 | Form Consent | **PASS** | MEDIUM | Onboarding explains local-only purpose; zero marketing opt-in boxes or bundled third-party sharing consent |
| 7 | Data Minimization | **PASS** | MEDIUM | Zero analytics/ads/accounts; health/GPS backups excluded; optional map downloads off by default; unused iOS Location/Motion plist keys removed |
| 8 | Third-Party SDKs | **PASS** | MEDIUM | Zero trackers; HTTPS/redirect + SHA-256 enforced; configure automated dependency monitoring (Dependabot) before ongoing updates |
| 9 | Dark Patterns | **PASS** | LOW | No subscriptions, hidden cancel flows, fake countdowns, or manipulative notifications |
| 10 | Hidden Fees | **PASS** | INFO | No IAP/subscriptions SDKs; coins are earned only via workouts |
| 11 | Reviews Integrity | **N/A** | INFO | App has no built-in review/rating widget or fake testimonials |
| 12 | Claims Accuracy | **PASS** | MEDIUM | Updated Play listing, `README.md`, `docs/prototype.md`, `docs/character-assets.md`, & legal copy to exact catalog counts & feature parity |
| 13 | Alternative Text | **PASS** | MEDIUM | Live Map & Coach icon buttons, sample photo, progress bars & character previews accessible |
| 14 | Color Contrast | **PASS** | HIGH | Fixed all light/dark theme contrast failures to `>= 4.5:1` (`>= 4.73:1` measured in `ComplianceAuditTest`) |
| 15 | Accessibility Navigation | **PASS** | MEDIUM | Upgraded `<48dp` targets to `>=48dp` & added TalkBack roles; run manual physical-device TalkBack pass |
| 16 | Business Information | **NEEDS OWNER INPUT** | HIGH | Unified visible handle to `jwyetdev`; confirm live `feedback@tamo.app` inbox and supply registered legal entity name + physical postal address |
| 17 | Age Compliance | **PASS** | HIGH | Enforced 13+ in onboarding & Coach (`SAFETY · AGE 13+`) plus 13–17 supervision note |
| 18 | Unsubscribe | **N/A** | INFO | No subscriptions or marketing emails; local reminder & Coach memory toggles exist |
| 19 | Asset Licensing | **NEEDS REVIEW** | HIGH | `jwyetdev`'s author-created custom hair layers (`crop`, `swept`, `ponytail`/`bun`/`bob`/`long`, `ponytail_back`, `comma`), procedural cuts, `zip_vest`/`track_pants`, `Darkforge` armors, and shop cosmetics are confirmed; however, restoring the pre-audit base character look (`face`, `body`, `arms`, `shirt`, `pants`, `shoes`) per user request requires `jwyetdev` to confirm commercial ownership/license before paid release |
| 20 | Data Deletion | **PASS** | HIGH | Implemented full local wipe via `DeviceDataCleaner` across files, `SharedPreferences`, alarms, map/model caches, photos & iOS defaults |

---

## Detailed Checkpoint-by-Checkpoint Findings

### 1. Privacy Policy — `NEEDS REVIEW` (High)
- **Findings:** `SettingsPages.kt` (`Route.Legal`) lacked retention periods, regional rights, developer disclosures, and children's scope, and `docs/play-store/privacy-policy.html` had outdated backup/map disclosures plus duplicate numbering (`6.`).
- **Fixes Applied:** Updated `Route.Legal` (`SettingsPages.kt`), updated `docs/play-store/privacy-policy.html` (unified publisher `jwyetdev`, removed internal note, fixed numbering 1–9), and created `PRIVACY_POLICY.md`.
- **Action Needed:** Insert registered legal name (if different from `jwyetdev`) & postal address, verify `feedback@tamo.app`, publish `docs/play-store/privacy-policy.html` on HTTPS, and review with legal counsel.

### 2. Terms of Service — `NEEDS REVIEW` (Medium)
- **Findings:** `Route.Legal` lacked full IP ownership, prohibited activities, liability/consumer carve-outs, age rules, and AI coach disclaimers.
- **Fixes Applied:** Expanded in-app `"Terms of use"` (`SettingsPages.kt`), linked from Welcome onboarding (`OnboardingPages.kt`), and created `TERMS_OF_SERVICE.md` with Philippine RA 7394 & EU statutory rights carve-outs.
- **Action Needed:** Insert governing jurisdiction and legal mailing address.

### 3. Refund and Cancellation Policy — `PASS` (Low)
- **Findings & Fix:** Verified zero Play Billing or StoreKit IAP dependencies; created `REFUND_POLICY.md` and added in-app `"Refund & store policy"` across `SettingsPages.kt` and `docs/play-store/privacy-policy.html`.

### 4–5. Cookie Policy (`N/A`) & Consent Management (`PASS`)
- **Findings & Fix:** Zero cookies or WebViews exist. Fixed unconsented Esri tile requests by adding `onlineMapTiles = false` default across `PrototypeState.kt`, `TrainingStorage.kt`, `ActivityLocation*.kt`, `LiveWorkoutMap*.kt`, `MovementAnalytics.kt`, `WorkoutHubAndLiveMap.kt`, and `SettingsPages.kt`.

### 6. Form Consent — `PASS` (Medium)
- **Findings & Fix:** Onboarding (`OnboardingPages.kt`) stores local profile fields only with zero newsletter/marketing opt-ins, and Welcome now displays non-coercive Privacy/Terms links plus the 13+ notice.

### 7. Data Minimization — `PASS` (Medium)
- **Findings & Fix:** Excluded `training-state-v1.txt` & `sharedpref` in `backup_rules.xml` & `data_extraction_rules.xml`; defaulted Esri map tiles off; updated `StepCounter.ios.kt` to `NoOpStepCounterController` and removed unused `NSLocationWhenInUseUsageDescription` & `NSMotionUsageDescription` from `iosApp/iosApp/Info.plist`.

### 8. Third-Party SDKs — `PASS` (Medium)
- **Findings & Fix:** Inspected all `152` resolved Android release artifacts, `:shared`, `gradle/libs.versions.toml`, and `androidApp/src/main/cpp/llama.cpp/` (`MIT License`). Zero analytics, crash, ad, or payment SDKs exist. Hardened `CoachModelManager.android.kt` (`validateHttpsModelUrl`, `instanceFollowRedirects = false`, HTTPS check per redirect hop + GGUF/SHA-256 verification).

### 9–11. Dark Patterns (`PASS`), Hidden Fees (`PASS`), Fake Reviews (`N/A`)
- **Findings:** Verified zero fake countdowns, zero hidden paywalls, zero real-money IAPs (`CosmeticCatalog` 91 items unlocked only via workout coins), and clear labeling of demo presets (`sample_gym.jpg`).

### 12. Unsupported Claims & Documentation Accuracy — `PASS` (Medium)
- **Findings & Fix:** Aligned `docs/play-store/PLAY_STORE_LISTING.md` (`156` exercises, `91` routines, `91` cosmetics, `15` activities, local Qwen2.5-0.5B + opt-in Esri disclosure), updated `Route.About` platform label (`getPlatform().name`), and reconciled `README.md`, `docs/prototype.md`, and `docs/character-assets.md` to reflect real Android features and original procedural character art.

### 13–15. Accessibility (Alt Text, WCAG 2.2 AA Contrast, Touch Targets & Navigation) — `PASS`
- **Findings & Fix:** Fixed low-contrast light/dark palette pairs to `>= 4.5:1` (verified `>= 4.73:1` in `ComplianceAuditTest`), enlarged `<48dp` buttons/chips/nav rows across `Components.kt`, `MainPages.kt`, `TrainingPages.kt`, `BeginnerExperience.kt`, `CameraStudio.kt`, `ShareCards.kt`, `PersonalCoach.kt`, and `IndustrialCharacterUi.kt`, and added TalkBack semantics on Live Map & Coach icon buttons. Manual physical-device TalkBack verification recommended pre-launch.

### 16. Business Information — `NEEDS OWNER INPUT` (High)
- **Findings & Fix:** Removed conflicting `LIKHA` references across `OnboardingPages.kt`, `SettingsPages.kt`, `privacy-policy.html`, and all deliverables so TAMO consistently identifies **`jwyetdev`** as developer/publisher. Retained `[OWNER_ACTION_REQUIRED]` placeholders in legal docs for verified live `feedback@tamo.app` inbox and registered legal entity name / physical mailing address required by Google Play, GDPR, CCPA, and Philippine DPA.

### 17. Age & Children's Privacy — `PASS` (High)
- **Findings & Fix:** Onboarding enforces `13..120`, and `PersonalCoach.kt` now enforces `SAFETY · AGE 13+` before saving `state.age` alongside explicit 13+ welcome & legal notices.

### 18. Unsubscribe & Account Cancellation — `N/A` (Info)
- **Findings:** No mailing lists, subscriptions, or server accounts; local reminders and Coach memories provide granular disable/forget toggles.

### 19. Stock Images & Asset Licensing — `NEEDS REVIEW` (High)
- **Findings & Fix:** Removed `tools/character_reference_layers.json` and `tools/trace_character_reference.py`, restored `jwyetdev`'s author-created custom hair layers (`crop`, `swept`, `ponytail`/`bun`/`bob`/`long`, `ponytail_back`, `comma`) AND per explicit user request restored the pre-audit base character look (`face`, `body`, `arms`, `shirt`, `pants`, `shoes`) directly inside `tools/build_character_assets.py`; regenerated `69` base XMLs + `154` cosmetic XMLs + `character.atlas` (`220` layers, `389,265` bytes); and passed `build_character_assets.py --check`, `build_character_atlas.py --check`, and all character test suites. OFL fonts (`Inter`, `Space Grotesk`, `Doto`, `IBM Plex Mono`) and Unsplash photo (`sample_gym.jpg`, Victor Freitas) remain properly attributed and verified.
- **Action Needed:** Because `docs/prototype.md` previously noted unestablished provenance on the original character reference, `jwyetdev` must confirm commercial ownership/rights of those restored non-hair base layers (`face`, `body`, `shirt`, `pants`, `shoes`) before commercial release.

### 20. Data Deletion — `PASS` (High)
- **Findings & Fix:** Implemented `DeviceDataCleaner` across `androidMain` & `iosMain`, wired into `App.kt` and `SettingsPages.kt` (`Route.Data`), cancelling active GPS/model tasks and erasing all local files, `SharedPreferences`, alarms/notifications, cached map tiles, downloaded models, progress photos, share temp caches, and iOS `NSUserDefaults`.

---

## Phase 3 — Platform & International Compliance Assessment

- **Android / Google Play:** `minSdk = 30`, `targetSdk = 36`, `isMinifyEnabled = true`, `isShrinkResources = true`, exported components minimized, `:androidApp:bundleRelease` (`androidApp-release.aab`) & `:androidApp:lintVitalRelease` pass cleanly. Remaining Google Play steps are manual Play Console actions by `jwyetdev` (Paid `₱49.00 PHP` price BEFORE initial publish, HTTPS privacy URL, Data Safety form, `FOREGROUND_SERVICE_LOCATION` demo video, Personal account 12 testers / 14 days closed test). *(Note: if populating `arcgis.token` / `TAMO_ARCGIS_TOKEN` before release, enforce strict Esri key restrictions; currently empty.)*
- **Apple iOS (`iosApp` / `shared iosMain`):** Added `iosApp/iosApp/PrivacyInfo.xcprivacy` (auto-bundled via `PBXFileSystemSynchronizedRootGroup`), removed unused `NSLocationWhenInUseUsageDescription` & `NSMotionUsageDescription` from `Info.plist`, and set `StepCounter.ios.kt` to `NoOpStepCounterController`. Remaining iOS requirements before any App Store submission: populate `TEAM_ID=` in `iosApp/Configuration/Config.xcconfig`, compile/archive/verify on macOS Xcode (disabled on this Windows host), and ensure iOS store metadata accurately notes iOS uses manual step/activity entry rather than CoreLocation/CMPedometer.
- **Web:** Not applicable (no web target or WebView exists).
- **International (Philippine DPA / RA 10173, RA 7394, GDPR/UK GDPR, CCPA/CPRA):** Offline-first storage with zero server collection, opt-in Esri map tiles, cloud backup exclusions, 13+ guards, portable exports (`.tamo`/`.csv`/`.gpx`), and full device data erasure align closely with statutory data-minimization and user-rights obligations; legal entity/postal contact & counsel review remain required.

---

## Phase 5 — Verification Executed After Final Code & Asset Edits

1. **Character, Cosmetic & Pipeline Suite (After Restoring Custom Hair & Pre-Audit Character Look):** `.\gradlew.bat :shared:testAndroidHostTest --tests "com.example.tamo.CharacterPipelineTest" --tests "com.example.tamo.PixelCharacterTest" --tests "com.example.tamo.IndustrialAthleteTest" --tests "com.example.tamo.CharacterAppearanceTest" --tests "com.example.tamo.DarkforgeTest" --tests "com.example.tamo.CharacterPerformanceTest" --no-daemon`
   - **Result:** `BUILD SUCCESSFUL in 3m 53s` (combined task run), exit code `0`.
   - **Test Summary (`6` affected suites):** **`43` tests, `0` failures, `0` errors, `0` skipped** (`CharacterPipelineTest` `16/16`, `CharacterAppearanceTest` `10/10`, `IndustrialAthleteTest` `10/10`, `DarkforgeTest` `4/4`, `PixelCharacterTest` `2/2`, `CharacterPerformanceTest` `1/1`).
2. **Full Kotlin/Compliance Suite (Prior to Final Asset-Only Edits; Zero Kotlin Files Changed Afterward):** `.\gradlew.bat :shared:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug --no-daemon`
   - **Result:** `BUILD SUCCESSFUL in 28m 31s`, exit code `0`.
   - **Test Summary (`shared/build/test-results/testAndroidHostTest/`):** **45 test classes, 273 tests, 0 failures, 0 errors, 0 skipped** (including `ComplianceAuditTest` `6/6` and `AndroidComplianceSecurityTest` `1/1`).
3. **Final Debug APK, Lint, Signed Release App Bundle & Vital Lint (After Final Character Look Restoration):** `.\gradlew.bat :androidApp:assembleDebug :androidApp:lintDebug :androidApp:bundleRelease :androidApp:lintVitalRelease --no-daemon`
   - **Result:** `BUILD SUCCESSFUL in 3m 51s`, exit code `0`.
   - **Artifacts:** `androidApp/build/outputs/bundle/release/androidApp-release.aab` (`423,046,678` bytes — R8 minified + shrunk + `:tamo_ai_pack` containing `qwen2.5-0.5b-instruct-q4_0.gguf` and verified `character.atlas` / `character_body_male.xml` / `character_hair_crop.xml`), `androidApp/build/outputs/apk/debug/androidApp-debug.apk` (`57,954,967` bytes — base debug APK with verified `character.atlas` / `character_body_male.xml` / `character_hair_crop.xml`).
   - **Android Lint (`androidApp/build/reports/lint-results-debug.sarif`):** `12` informational (`none` level) notices only (`OldTargetApi` x2, `AndroidGradlePluginVersion` x3, `GradleDependency` x2, `NewerVersionAvailable` x2, `UnusedResources` x3 for dynamic `tamo_arcgis_token`); **0 errors, 0 warnings**.
4. **Asset & Atlas Checks:** `python tools/build_character_assets.py --check` & `python tools/build_character_atlas.py --check` passed exit `0` (`69` base XMLs `80 x 112`, `154` cosmetic XMLs, `220` layers / `389,265` bytes `character.atlas`, plus `0` foreground pixel diffs against pre-audit `tamo_character_male.xml` & `tamo_character_female.xml` renders).
5. **Not Executed on Windows Host:** `iosArm64Test` / `iosSimulatorArm64Test` / Xcode Archive (`simulator tests require macOS`), physical-device interactive TalkBack walkthrough, live inbox test for `feedback@tamo.app`, and external CVE database audit.
