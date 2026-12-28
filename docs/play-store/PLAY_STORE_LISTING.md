# Google Play Store Publishing Guide — TAMO (`dev.jwyet.tamo`)

**Target Price:** **₱49.00 PHP** (One-time paid app — no ads, no subscriptions, no IAP)  
**Upload Bundle:** `androidApp/build/outputs/bundle/release/androidApp-release.aab`  
**Version:** `0.12.0` (`versionCode = 14`)

---

## 1. Pricing Setup (CRITICAL — Do This First!)
> [!CAUTION]
> Google Play **does NOT allow changing a Free app to Paid** after it is published. Set the app as **Paid** at **₱49.00 PHP** before creating or rolling out your first release.

1. Open **Google Play Console** → **Monetize with Play** → **App pricing**.
2. Click **Make app paid** (or set price).
3. Enter **₱49.00** for **Philippines (PHP)** (Google Play minimum in PH is ₱15.00, so ₱49.00 is valid).
4. Choose auto-converted prices for other countries (or restrict distribution to the Philippines / selected countries if desired).
5. **Service fee:** Enroll in Google Play's **15% service fee tier** (*Play Console → Settings → Developer account → Associated developer accounts / 15% service fee enrollment*) so Google takes **15%** instead of 30% on your first \$1M/year.

---

## 2. Store Listing Copy (Ready to Paste)

### App Name (max 30 chars)
`TAMO: Offline Gym & AI Coach` *(28 chars)*

### Short Description (max 80 chars)
`Offline workout logger, 3D form guides, GPS route tracker & private on-device AI.` *(80 chars)*

### Full Description (max 4,000 chars)
```text
Train. Grow. Repeat.

TAMO is an offline-first fitness instrument built for lifters, runners, and anyone building a steady training habit — with zero accounts, zero subscriptions, and zero ads.

WHY TAMO?
Pay once (₱49) and own your complete training toolkit on your device:

• 156 Exercises with 3D Form Demonstrations
  Browse strength, calisthenics, dumbbell, barbell, cable, machine, warm-up, and cooldown movements with shaded 3D demonstrations, playback speed/angle controls, primary/supporting muscle highlights, and setup notes.

• 91 Structured Routines & Custom Workout Builder
  Train at Home (no equipment, dumbbells, bands, kettlebell, jump rope), at a Budget/Full Gym, or Calisthenics. Log working sets, warm-up sets, RPE, rest timers, plate math, and session notes.

• Live Outdoor GPS & 15 Activity Types
  Track outdoor runs, walks, rides, and hikes with live GPS distance, pace, auto-pause, and optional Esri online or offline-cached maps (offline-only by default) — or log swimming, rowing, jump rope, stairs, HIIT, and yoga.

• On-Device Tamo AI Coach (Runs 100% Locally)
  Offline rule-based fitness coaching plus local Qwen2.5-0.5B inference via llama.cpp on Android, with no cloud tracking. Build routines, swap movements, ask exercise form questions, log meals, and remember preferences privately on your device.

• Hardware Step Counter & Weekly Planner
  Sync daily steps from your phone's pedometer, plan training/rest days, review strength PRs, muscle distribution, and progress photos stored privately on your phone.

• Flex Share Cards & Local Backups
  Turn finished workouts, GPX routes, or progress photos into clean shareable cards, and export full .tamo backups, CSV logs, or GPX files anytime.

• Gamified Companion & Earned Wardrobe
  Level up your pixel companion and unlock 91 cosmetics strictly through real completed workouts — never pay-to-win.

PRIVACY BY DESIGN
• No account or sign-up required.
• Workout logs, progress photos, and preferences stay on your device.
• No ads and no third-party analytics trackers.

Note: TAMO provides general fitness tracking and exercise guidance and is not a medical device. Consult a qualified professional before starting demanding new training.
```

### Release Notes (`0.12.0` / `14`)
```text
Initial Google Play release (v0.12.0):
• 156 exercises with shaded 3D demonstrations and anatomical muscle highlights
• Built-in offline Tamo AI coach (on-device Qwen2.5-0.5B runtime)
• Live GPS activity tracking with cached offline maps and foreground service support
• Persistent local storage for workouts, routines, step goals, preferences, and private progress photos
• CSV, GPX, and full .tamo backup/restore support
```

### Store Contact Details
- **Email:** `bitdevwork@gmail.com`
- **Website:** `https://jay-lab27.github.io/tamo/`
- **Privacy Policy URL:** `https://jay-lab27.github.io/tamo/privacy-policy.html`
- **App Category:** `Health & Fitness`
- **Tags:** `Fitness`, `Workout`, `Gym`, `Running`

---

## 3. Hosting Your Privacy Policy (Required Before Publishing)
You have a synced copy at `docs/play-store/privacy-policy.html` and `website/privacy-policy.html`, published via GitHub Pages at **`https://jay-lab27.github.io/tamo/privacy-policy.html`** (`Jay-lab27/tamo`), ready to paste into **Play Console → App content → Privacy policy**.

---

## 4. Play Console App Content Declarations

### A. Data Safety Form
- **Does your app collect or share any of the required user data types?**
  - **No** user data is collected or stored on developer servers (no account, no backend, no analytics).
  - *Optional third-party connections:* **Online map tiles (Esri ArcGIS)** are **OFF by default**. If a user enables *Online map tiles (Esri)* in Settings or Activity Prep, tile coordinates and IP address are sent ephemerally to Esri to fetch street/topo imagery. Disclose this accurately in Play Console Data Safety / Privacy Policy if applicable. Optional AI model downloads connect over HTTPS to Hugging Face when triggered by the user.
- **Data deletion:** Users can erase all local data in *Settings → Your local data → Erase all local data*. Personal state and preferences are excluded from Android cloud Auto Backup.

### B. Foreground Service Permission (`FOREGROUND_SERVICE_LOCATION`)
In **Play Console → App content → Foreground service permissions**:
- **Service:** `com.example.tamo.ui.LocationTrackingService`
- **Use case:** User-initiated outdoor fitness activity tracking (Running, Walking, Cycling, Hiking) so GPS distance and route recording continue accurately when the user locks their screen or switches apps.
- **Demo video requirement:** Play Console usually requires a short unlisted YouTube video link showing:
  1. Opening **Move → Start outdoor activity**
  2. Granting location permission
  3. Seeing the persistent *"TAMO · Activity active — Recording outdoor GPS route and pace"* notification while screen/app is backgrounded
  4. Stopping/finishing the activity to dismiss the notification.

### C. Health & Fitness App Declaration
- Select: **Activity and fitness** (workout logging, step tracking, outdoor route tracking).
- Confirm the app is **not** a medical device or clinical diagnostic tool.

### D. Content Rating (IARC)
- Category: **Utility, Productivity, Communication, or Other** (Fitness).
- No violence, no gambling, no user-generated public social feed, no unrestricted web browser, no ads, no IAP. Expected rating: **Everyone / PEGI 3** (target age **13+** per onboarding validation).

### E. Ads
- **"Does your app contain ads?"** → **No**.

---

## 5. Personal Developer Account Closed Testing (12 Testers / 14 Days)
If your Google Play Developer account is a **Personal** account created after November 2023:
1. Upload `androidApp-release.aab` to **Testing → Closed testing** first (price already set to **₱49.00** — note testers can be added via promo codes or license testers so they don't pay ₱49!).
2. Have **at least 12 testers** opt in and keep the app installed/tested for **14 continuous days**.
3. After 14 days, click **Apply for production** in Play Console.

---

## 6. Before Scaling Paid Users: Map API Key & Keystore Backup
1. **Esri ArcGIS Free-Tier API Key (Security Note):** If configuring an ArcGIS Location Platform key via `local.properties` / `TAMO_ARCGIS_TOKEN` before rebuilding `.aab`, apply strict Esri API key restrictions (quota caps / allowed origins where supported) because values compiled into Android resources can be inspected from a release APK.
2. **Artwork & Assets ([THIRD_PARTY_LICENSES.md](file:///d:/Development/BIT%20DevWork/Mobile%20App/IOS%20and%20Android%20Compatibility/Tamo/THIRD_PARTY_LICENSES.md)):** Author-created custom hair layers, Darkforge armors, shop cosmetics, and 3D exercise models belong to `jwyetdev`; confirm commercial rights/ownership of the restored pre-audit base character look (`face`, `body`, `shirt`, `pants`, `shoes`) before commercial release. *(Also recapture `docs/play-store/screenshots/` from the latest debug build if you want store screenshots to show the updated `BY JWYETDEV` welcome branding and privacy controls.)*
3. **Keystore Backup:** Back up `androidApp/tamo-release.jks` and `keystore.properties` in a secure password manager/offline drive.

---

## 7. Ready Store Assets in This Folder
- **App Icon (512×512 PNG):** `docs/play-store/assets/play-store-icon-512.png`
- **Feature Graphic (1024×500 PNG):** `docs/play-store/assets/feature-graphic-1024x500.png`
- **Phone Screenshots (1080×2400 PNG):** `docs/play-store/screenshots/`
