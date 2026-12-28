# Third-Party Licenses & Asset Inventory — TAMO (`dev.jwyet.tamo`)

**Audited Codebase Version:** `0.12.0` (`versionCode = 14`)  
**Audit Date:** 2026-12-24

This inventory documents third-party SDKs/libraries, native C/C++ components, AI model weights, fonts, photographs, and bundled artwork present in the TAMO repository (`androidApp`, `shared`, `iosApp`, and `tamo_ai_pack`).

---

## 1. Software Dependencies & SDKs (Gradle & Native)

Verified from `gradle/libs.versions.toml`, `:androidApp:dependencies --configuration releaseRuntimeClasspath` (`152` resolved Gradle artifact entries total), and `androidApp/src/main/cpp/`:

| Component / Group | Version | Platform | License | Purpose in TAMO | Access / Network / Tracking |
|---|---|---|---|---|---|
| **Kotlin & Kotlin Stdlib** (`org.jetbrains.kotlin`) | `2.4.21` | KMP (Android / iOS) | Apache License 2.0 | Programming language & runtime | Local only |
| **kotlinx.coroutines** (`org.jetbrains.kotlinx`) | `1.11.0` | KMP | Apache License 2.0 | Async storage, camera, AI execution, location | Local only |
| **kotlinx.serialization** (`org.jetbrains.kotlinx`) | `1.7.3` | KMP | Apache License 2.0 | Runtime serialization core | Local only |
| **JetBrains Compose Multiplatform** (`org.jetbrains.compose.*`) | `1.13.0` | KMP | Apache License 2.0 | Shared declarative UI framework & resource loader | Local only |
| **JetBrains Lifecycle & SavedState KMP** (`org.jetbrains.androidx.*`) | `2.11.0` / `1.3.6` | KMP | Apache License 2.0 | Multiplatform `ViewModel` & lifecycle utilities | Local only |
| **AndroidX Compose & Material3** (`androidx.compose.*`) | `1.13.0` / `1.5.0` | Android | Apache License 2.0 | UI widgets, drawing, ripple, text, layout | Local only |
| **AndroidX Core / Activity / Lifecycle / SavedState / Window / ProfileInstaller / Startup / Tracing / Emoji2 / Graphics / Collection / Concurrent / Annotation / Autofill / CustomView / Interpolator** (`androidx.*`) | Latest resolved (`core-ktx 1.19.0`, `activity-compose 1.13.0`, `lifecycle 2.11.0`, `window 1.5.0`, `profileinstaller 1.4.0`, etc.) | Android | Apache License 2.0 | Android activity integration, FileProvider, AtomicFile, lifecycle, window insets | Local only |
| **Guava ListenableFuture** (`com.google.guava:listenablefuture`) | `1.0` | Android (transitive) | Apache License 2.0 | Transitive async helper interface (empty stub artifact) | Local only |
| **JetBrains Annotations / JSpecify** (`org.jetbrains:annotations`, `org.jspecify:jspecify`) | `23.0.0` / `1.0.0` | JVM/Android (compile/runtime metadata) | Apache License 2.0 | Nullability & static analysis annotations | Local only |
| **osmdroid-android** (`org.osmdroid:osmdroid-android`) | `6.1.20` | Android | Apache License 2.0 | Outdoor workout map rendering & tile disk cache (`filesDir/osmdroid`) | Connects to Esri tile server **only** when user opts into *Online map tiles* (OFF by default) |
| **llama.cpp & GGML** (`androidApp/src/main/cpp/llama.cpp/`) | Vendored C++ tree | Android (JNI NDK `arm64-v8a` / `x86_64`) | **MIT License** (`androidApp/src/main/cpp/llama.cpp/LICENSE`, Copyright © 2023–2026 The ggml authors) | On-device GGUF model loading and local LLM inference (`tamo_llama_jni.cpp`) | Local only |
| **Apple Foundation / UIKit / AVFoundation / Photos / CoreGraphics** | OS System SDKs | iOS (`iosApp` / `shared iosMain`) | Proprietary (Apple SDK) | Camera preview (`StudioCamera.swift`), image picker/saver (`StudioHost.swift` via `PHPhotoLibrary`), local file storage (`NSDocumentDirectory`) | Local only (unused Location/Motion permission keys removed from `Info.plist`) |

### Analytics, Ads, Crash Reporting & Payment SDKs Check
- **AdMob / Ad SDKs:** None
- **Firebase / Google Analytics / Telemetry / Mixpanel / Amplitude:** None
- **Crashlytics / Sentry / Bugsnag:** None
- **Google Play Billing / RevenueCat / Stripe:** None (app itself is designed as a one-time paid store download handled externally by Google Play / Apple App Store)
- **WebView / Cookie Libraries:** None

---

## 2. Bundled AI Model Weights

| Artifact | Path / Origin | Size & SHA-256 | License | Attribution & Compliance Notes |
|---|---|---|---|---|
| **Qwen2.5-0.5B-Instruct (Q4_0 GGUF)** | `tamo_ai_pack/src/main/assets/models/qwen2.5-0.5b-instruct-q4_0.gguf` (optional download fallback URL `https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_0.gguf`) | `428,730,208` bytes<br>`sha256:7671c0c304e6ce5a7fc577bcb12aba01e2c155cc2efd29b2213c95b18edaf6ed` | **Apache License 2.0** (Alibaba Cloud Qwen Team) | Disclosed in `Settings → About TAMO → Credits` and `Settings → Legal`; preserves Apache 2.0 attribution. Verified by magic bytes (`GGUF`), byte count, and SHA-256 before native loading. |

---

## 3. Typography (Bundled Fonts)

Verified against `docs/licenses/fonts/sources.json`, `docs/licenses/fonts/*-OFL.txt`, and `shared/src/commonMain/composeResources/files/licenses/`:

| Font Family | File Path | SHA-256 | License | Status |
|---|---|---|---|---|
| **Inter** | `shared/src/commonMain/composeResources/font/inter.ttf` | `29160a80ff49ddcab2c97711247e08b1fab27a484a329ce8b813d820dc559031` | SIL Open Font License 1.1 | Bundled (`inter-OFL.txt`) & displayed in-app (*Settings → Credits → Font licenses*) |
| **Space Grotesk** | `shared/src/commonMain/composeResources/font/space_grotesk.ttf` | `acad6de1fc93436f5c0f1f4137751ef04f1aea3063e7036535970ffcfbd79f72` | SIL Open Font License 1.1 | Bundled (`space_grotesk-OFL.txt`) & displayed in-app |
| **Doto** | `shared/src/commonMain/composeResources/font/doto.ttf` | `6f4fe7d37853b91df3698daa84cde2dbe1c9695d88c986e6510134910337d426` | SIL Open Font License 1.1 | Bundled (`doto-OFL.txt`) & displayed in-app |
| **IBM Plex Mono** | `shared/src/commonMain/composeResources/font/plex_mono.ttf` | `6a3412f058c7d8dfd9170c41e85ade48e5156ecb89356110ca57a0a27734af46` | SIL Open Font License 1.1 | Bundled (`plex_mono-OFL.txt`) & displayed in-app |

*(OFL 1.1 obligation check: Full license texts are bundled and accessible in-app; ensure any license notices shipped with distributions include copyright/reserved font names as reproduced in `files/licenses/`.)*

---

## 4. Images, Maps, Icons & Artwork Assets

| Asset | File / Resource Location | Size / Count | License / Provenance | Compliance Status & Action Required |
|---|---|---|---|---|
| **Sample Gym Photograph** | `shared/src/commonMain/composeResources/drawable/sample_gym.jpg` | `179,029` bytes | **Unsplash License** — Photographer: Victor Freitas (`@victorfreitas`), sourced `2026-12-06` (`docs/licenses/sample-photograph.txt`) | **COMPLIANT** (commercial & modification use permitted under Unsplash License; non-standalone sample backdrop only; photographer credited in-app in *Credits* and accessible `contentDescription`) |
| **Online Map Tiles** *(Optional)* | Requested at runtime when user enables *Online map tiles (Esri)* | Cached up to `120 MB` locally (`osmdroid`) | **Esri ArcGIS World Street Map / World Topo Map** (`© Esri, OpenStreetMap contributors`) | **ACTION REQUIRED BEFORE SCALING PAID USERS:** Attribution is displayed cleanly on live map & Credits screens. Register/configure an Esri ArcGIS Location Platform commercial/free-tier API key (`tamo_arcgis_token` / Esri terms) if exceeding unauthenticated tile allowances or distributing paid volume. Note OpenStreetMap data requires `© OpenStreetMap contributors` (present). |
| **2D Layered Pixel Character & Costume Vectors** | `shared/src/commonMain/composeResources/drawable/tamo_character*.xml`, `character_*.xml`, `cos_*.xml` (`224` files total in `drawable/` incl. `sample_gym.jpg`) + `shared/src/commonMain/composeResources/files/character.atlas` | `223` XML character/cosmetic drawables + `1` `.atlas` (`389,265` bytes) | Built in Python (`tools/build_character_assets.py`, `tools/build_cosmetic_assets.py`, `tools/darkforge_assets.py`, `tools/build_character_atlas.py`): preserves `jwyetdev`'s author-created base hair layers (`crop`, `swept`, `ponytail`/`bun`/`bob`/`long`, `ponytail_back`, `comma`), procedural cuts/clothes (`Darkforge`, shop outfits, `zip_vest`, `track_pants`), and the restored pre-audit base character look (`face`, `body`, `arms`, `shirt`, `pants`, `shoes`), whose earlier reference provenance was noted as unestablished (`docs/prototype.md`) | **NEEDS REVIEW (`HIGH`):** `[OWNER_ACTION_REQUIRED: Custom hair layers are confirmed owned by jwyetdev; confirm in writing whether the restored pre-audit base character look (face/body/arms/shirt/pants/shoes) is also author-created or cleared for commercial distribution before paid release.]` |
| **TAMO App Icon, Wordmark & 3D Exercise Models** | `androidApp/src/main/res/drawable/ic_tamo_mark.xml`, `ic_launcher_foreground.xml`, `mipmaps`, `Components.kt` (`Tamaraw`), `FacetedAthlete.kt`, `BakedBlenderAthletes.kt` | Code-generated / bundled | Original repository assets (`jwyetdev`) | Document ownership under publisher entity `jwyetdev` |
| **Open-Source License Texts Compliance Check** | `androidApp/src/main/cpp/llama.cpp/LICENSE` (MIT) & Apache 2.0 libraries | — | MIT License requires retaining copyright & permission notice in distributions; Apache 2.0 requires `NOTICE`/license retention in binary/documentation (`Settings → Credits`) | **IN PLACE** (`Credits` screen lists Apache 2.0 & MIT attributions; also retain MIT/Apache-2.0 summary in distributed APK/store notes/documentation via this file). |
