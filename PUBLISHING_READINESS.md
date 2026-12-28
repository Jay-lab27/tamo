# Publishing Readiness Checklist — TAMO (`dev.jwyet.tamo`)

**Publisher Handle:** `jwyetdev`  
**Version:** `0.12.0` (`versionCode = 14`)  
**Target Google Play Model:** One-time Paid App (**₱49.00 PHP** target — zero subscriptions, zero IAP, zero ads)  
**Verified Release Bundle:** `androidApp/build/outputs/bundle/release/androidApp-release.aab` (`423,046,678` bytes)  
**Audit Date:** 2026-12-24  

---

## 1. Remaining Owner / Legal Prerequisites (Cannot Be Done in Source Code)

All technical privacy, security, consent, deletion, accessibility, and release-bundle checks in the codebase are **resolved and passing**. The remaining prerequisites before commercial release require `jwyetdev` to confirm commercial artwork rights for the restored base character look alongside external legal details, hosting, and store setup:

| Priority | Prerequisite | Why It Blocks Release | Action Required from `jwyetdev` / Legal |
|---|---|---|---|
| **P0 — ARTWORK RIGHTS** | **Confirm Ownership / License for Restored Non-Hair Base Character Look** | Custom base hair layers are confirmed created by `jwyetdev`, and procedural cuts/clothes/`Darkforge`/cosmetics are original repository assets; however, the pre-audit non-hair base character look (`face`, `body`, `arms`, `shirt`, `pants`, `shoes` — restored per user request) previously noted unestablished provenance in `docs/prototype.md`. | Confirm in writing / verify commercial rights or ownership for the restored non-hair base character look prior to paid store release (or regenerate non-hair base layers if unverified). |
| **P0 — LEGAL / CONTACT** | **Registered Developer Identity, Physical Mailing Address & Live Inbox** | Google Play (paid apps), GDPR, CCPA, and Philippine DPA require a monitored support email and accurate developer/controller contact details (often including physical address for paid-app accounts). `feedback@tamo.app` cannot be verified offline. | Confirm `feedback@tamo.app` receives mail; fill remaining `[OWNER_ACTION_REQUIRED]` legal name (if distinct from `jwyetdev`), physical address, effective date, and governing jurisdiction in `PRIVACY_POLICY.md`, `TERMS_OF_SERVICE.md`, `REFUND_POLICY.md`, `docs/play-store/privacy-policy.html`, and Play Console Account Details; review with counsel if needed. |
| **P0 — WEB HOSTING** | **Public HTTPS Privacy Policy URL** | Google Play & Apple App Store require a live, non-404 HTTPS Privacy Policy URL matching in-app disclosures. | Host `docs/play-store/privacy-policy.html` (e.g., GitHub Pages, Cloudflare Pages, Netlify Drop, or custom domain) after updating legal details. |
| **P0 — ANDROID PRICING** | **Set Paid Price (`₱49.00 PHP`) BEFORE Initial Publish** | Google Play permanently prohibits switching a published Free app to Paid later. | In Play Console → **Monetize with Play → App pricing**, configure Paid (**₱49.00 PHP**) *before* publishing any closed/open/production track. |
| **P1 — iOS SIGNING / MACOS** | **Apple Developer Team ID & macOS Xcode Verification (Only If Shipping iOS)** | `iosApp/Configuration/Config.xcconfig` has empty `TEAM_ID=`, and Apple builds/tests (`iosSimulatorArm64Test`, Xcode Archive, `PrivacyInfo.xcprivacy` archive report) cannot run on Windows. *(Unused `NSLocationWhenInUseUsageDescription` & `NSMotionUsageDescription` keys have already been removed from `Info.plist`.)* | Before submitting iOS to App Store Connect: set `TEAM_ID=` in `iosApp/Configuration/Config.xcconfig`, archive & test on macOS Xcode, verify App Privacy Report matches `PrivacyInfo.xcprivacy`, and state clearly in App Store metadata that iOS uses manual step/activity entry while Android provides live GPS & hardware step tracking. |

---

## 2. Verified Fixed & Ready in Code, Assets & Build Outputs

- [x] **Restored Original Character Look & Author-Created Hair (`jwyetdev`):** Removed legacy `tools/character_reference_layers.json` & `tools/trace_character_reference.py`; restored `jwyetdev`'s custom base hair layers (`character_hair_crop`, `character_hair_swept`, `character_hair_ponytail`/`bun`/`bob`/`long`, `character_hair_ponytail_back`, `character_hair_comma`) AND the pre-audit base character look (`body_male`, `body_female`, `details_male`, `shirt`/`tee`/`sweatshirt`/`hoodie`/`tank`, `joggers`/`shorts`, `shoes`, outer-band eyes without corner highlights) directly in `tools/build_character_assets.py`; regenerated `69` base XMLs (`80 x 112`), `154` cosmetic XMLs (`223` character/cosmetic XMLs total), and `character.atlas` (`220` layers, `389,265` bytes); verified via `--check` flags, `0` pixel diffs against pre-audit renders, and passing character suites. *(Confirm commercial rights on non-hair base look in Section 1 before paid launch.)*
- [x] **Unified Publisher Branding (`jwyetdev`):** Replaced legacy `LIKHA` references across `OnboardingPages.kt`, `SettingsPages.kt`, `docs/play-store/privacy-policy.html` (section numbering 1–9 fixed), `README.md`, `docs/prototype.md`, `docs/character-assets.md`, and all 7 root compliance deliverables.
- [x] **Local-First Architecture Verified:** Zero developer backend, zero user accounts, zero ad SDKs, zero analytics/telemetry/crash SDKs, zero WebViews/cookies, and zero billing/IAP SDKs.
- [x] **External Esri Map Tiles Opt-In (`OFF` by Default):** `onlineMapTiles = false` in `PrototypeState` & `TrainingStorage`; gated in `ActivityLocation.android.kt` & `LiveWorkoutMap.android.kt`; toggles exposed in *Settings → Privacy*, *Settings → Activity preferences*, and *Activity Prep*.
- [x] **Complete Device Data Erasure:** *Settings → Your local data → Erase all local data* invokes `DeviceDataCleaner` (`androidMain` & `iosMain`) to wipe `training-state-v1.txt`, `tamo_steps`, `tamo_reminder_rules` + scheduled alarms/notifications, `tamo_osmdroid_prefs`, `progress_photos/`, `osmdroid/`, `models/`, `share-cards/`, `tamo_shares/`, active GPS state, and iOS `NSUserDefaults`.
- [x] **Android Auto Backup & Device Transfer Hardened:** `backup_rules.xml` & `data_extraction_rules.xml` exclude `training-state-v1.txt`, `sharedpref`, `progress_photos/`, `osmdroid/`, `models/`, and `tamo_shares/`.
- [x] **HTTPS & GGUF Integrity Enforced:** `CoachModelManager.android.kt` validates HTTPS via `validateHttpsModelUrl`, sets `instanceFollowRedirects = false`, checks `https://` on redirect hops, and verifies GGUF magic header, byte length (`428,730,208`), and SHA-256 (`7671c0c3...`).
- [x] **Foreground Service Safety:** `LocationTrackingService` catches `SecurityException` cleanly and uses a safe monochrome notification icon fallback.
- [x] **Children's Privacy (13+ Safeguards):** Onboarding blocks `<13`, PersonalCoach declines saving child ages `<13` (`SAFETY · AGE 13+`), and welcome/legal views disclose 13+ target audience.
- [x] **Apple Privacy Manifest & Minimal iOS Permissions:** Created `iosApp/iosApp/PrivacyInfo.xcprivacy` (`NSPrivacyTracking = false`, `NSPrivacyAccessedAPICategoryUserDefaults` reason `CA92.1`), set `StepCounter.ios.kt` to `NoOpStepCounterController`, and removed unused `NSLocationWhenInUseUsageDescription` & `NSMotionUsageDescription` from `iosApp/iosApp/Info.plist`.
- [x] **WCAG 2.2 AA Contrast & Accessibility:** Updated theme/text tokens (`>= 4.5:1`), expanded `<48dp` interactive controls to `>= 48dp`, and added TalkBack semantics on Live Map & Coach icon buttons.
- [x] **Verification Passed After All Code & Asset Edits:**
  - `.\gradlew.bat :shared:testAndroidHostTest --tests "com.example.tamo.CharacterPipelineTest" --tests "com.example.tamo.PixelCharacterTest" --tests "com.example.tamo.IndustrialAthleteTest" --tests "com.example.tamo.CharacterAppearanceTest" --tests "com.example.tamo.DarkforgeTest" --tests "com.example.tamo.CharacterPerformanceTest" :androidApp:assembleDebug :androidApp:lintDebug :androidApp:bundleRelease :androidApp:lintVitalRelease --no-daemon`: **BUILD SUCCESSFUL in 3m 51s**, **`6` suites / `43` tests passed (`0` failures, `0` errors, `0` skipped)** after final restoration of custom hair & pre-audit base character look; generated `androidApp-debug.apk` (`57,954,967` bytes) and signed R8-minified **`androidApp-release.aab` (`423,046,678` bytes)** with `:tamo_ai_pack`; `lint-results-debug.sarif` reported **`0` errors, `0` warnings** (`12` informational `[none]` hints).
  - Full Kotlin/compliance test suite (`45` suites / `273` tests, `0` failures, `0` errors, `0` skipped) passed prior to final character asset-only updates (zero Kotlin source edits occurred afterward).
- [x] **7 Required Audit & Legal Deliverables Created & Updated:** `COMPLIANCE_AUDIT.md`, `PRIVACY_POLICY.md`, `TERMS_OF_SERVICE.md`, `REFUND_POLICY.md`, `DATA_COLLECTION_INVENTORY.md`, `THIRD_PARTY_LICENSES.md`, `PUBLISHING_READINESS.md`.

---

## 3. Manual Play Console & Store Launch Checklist (`jwyetdev`)

1. **Refresh Store Screenshots (Recommended):** `docs/play-store/screenshots/01-welcome.png` through `08-flex-share-card.png` were captured before the procedural character replacement and `BY JWYETDEV` welcome branding update. Recapture screenshots on a device/emulator from the current build (`androidApp-debug.apk`) before uploading to Play Console so store visuals match the shipped character sprites and branding 1:1.
2. **Keep Signing Keys Safe:** Back up `androidApp/tamo-release.jks` and `keystore.properties` in a password manager/offline storage and verify neither is tracked in version control.
3. **Play Console Setup & Declarations:**
   - **Upload Bundle:** `androidApp/build/outputs/bundle/release/androidApp-release.aab`.
   - **App Pricing:** **Paid (`₱49.00 PHP`)** + enroll in 15% service fee tier (*Play Console → Settings → Developer account*) if eligible.
   - **Privacy Policy URL:** Paste live HTTPS URL of updated `docs/play-store/privacy-policy.html`.
   - **Data Safety Form:** Declare zero developer server collection; disclose optional location/tile requests sent ephemerally to Esri only when the user enables *Online map tiles (Esri)*, and point to in-app deletion (*Settings → Your local data → Erase all local data*).
   - **Foreground Service (`FOREGROUND_SERVICE_LOCATION`):** Upload unlisted YouTube video demonstrating Move → Start outdoor activity → Location permission grant → Persistent notification (`LocationTrackingService`) → Stop/Finish.
   - **Health & Fitness Declaration:** Select *Activity and fitness* and confirm non-medical status.
   - **Ads & Target Age:** Ads = **No**; Target Age = **13+** (do NOT enroll in Designed for Families).
   - **Closed Testing (If Personal Developer Account):** Minimum 12 opted-in testers (with promo codes/license testers so testers aren't charged ₱49) for 14 continuous days prior to Production release.
4. **Esri ArcGIS Token Note:** `tamo_arcgis_token` in `androidApp/build.gradle.kts` is currently empty. If configuring an ArcGIS API key before high-traffic commercial release, apply strict Esri quota/referrer restrictions because Android string resources can be extracted from APKs.
5. **Physical Device TalkBack & Dependency Monitoring:** Perform a final manual TalkBack walkthrough on an Android device across Welcome, Live GPS Tracking, Workout Logger, Settings Legal/Privacy, and *Erase all local data*; enable automated dependency security alerts (e.g., GitHub Dependabot) for ongoing maintenance.
