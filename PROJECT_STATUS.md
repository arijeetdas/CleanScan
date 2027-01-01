# PROJECT_STATUS.md — Living Progress Tracker

**Current Milestone:** `M5 — Complete (v0.1.0 arm64-v8a Signed Release Built & Audited)`  
**Repository Remote:** `https://github.com/arijeetdas/CleanScan`  
**Stitch Design Source:** `projects/12810711684274881877` (*CleanScan UI Design System*, 16 screens exported to `docs/design/stitch/`)

---

## Milestone Checklist

- [x] **M0 — Governance, Design Tokens & Skeleton**
  - [x] Workspace, git remote, Android SDK, and Stitch design system inspection
  - [x] Governance Markdown suite (`AGENTS.md`, `RULES.md`, `DESIGN_SYSTEM.md`, `ARCHITECTURE.md`, `DECISIONS.md`, `PROJECT_STATUS.md`, `ROADMAP.md`, `TEST_PLAN.md`, `CHANGELOG.md`, thin tool pointers)
  - [x] Gradle Version Catalog (`gradle/libs.versions.toml`) & multi-module scaffold
  - [x] `:core:designsystem` (M3 Expressive theme, Monet dynamic color + `#006A60` fallback, AMOLED toggle, locked semantic colors, reduced-motion helper)
  - [x] `verifyZeroInternetPermission` & `verify16KbAlignment` Gradle tasks + `.github/workflows/android-ci.yml`
  - [x] Initial `README.md` + `docs/assets/app_icon.png` + preview assets
  - [x] Verification: `./gradlew test verifyZeroInternetPermission` (BUILD SUCCESSFUL; 0 forbidden permissions across all ABI splits)
- [x] **M1 — Pure Domain + Data + Task Engine**
  - [x] `:core:domain` pure Kotlin models (`DocumentModels`, `RedactionModels`, `OcrModels`, `PdfModels`, `TaskModels`, `PreferencesModels`), engine/repo contracts, and `SensitiveDataDetector` (Aadhaar, PAN, phone, email, Luhn card, QR)
  - [x] `:core:domain` JVM unit tests (`NormalizedRectTest`, `SensitiveDataDetectorTest`, `TaskSpecSerializationTest`)
  - [x] `:core:data` Room DB (`JournalMode.WRITE_AHEAD_LOGGING`, `@Fts4` `document_ocr_fts`, `TaskEntity`) + `RoomDocumentRepository` + `DataStorePreferencesRepository` + Hilt DI
  - [x] `:core:tasks` `AtomicStagingManager`, `TaskHandler` Strategy Registry (`@IntoMap`), `TaskExecutionWorker` (`ForegroundInfo`), `CleanupWorker`, `WorkManagerTaskOrchestrator`, and `AtomicStagingManagerTest`
  - [x] Manual-only GitHub Actions APK build workflow (`workflow_dispatch`), adaptive XML vector + monochrome icons, and real Stitch PNG screenshots + icons in `README.md`
  - [x] Verification: `./gradlew test verifyZeroInternetPermission` (BUILD SUCCESSFUL)
- [x] **M2 — Onboarding (`Welcome → Permissions`) + CleanScan MVP**
  - [x] Release R8 full mode (`android.enableR8.fullMode=true`), Resource Shrinking, ProGuard keep rules, and standard release signing (`keystore.properties` + CI secrets, v1–v4 signing schemes)
  - [x] `:core:engine-media`: `KotlinImageEngine` (filters, perspective warp, ID Front+Back A4 composer, EXIF scrub), `KotlinRedactionEngine` (irreversible `SOLID_MASK` & `MOSAIC` + tiled diagonal watermark), `MlKitOcrEngine` (bundled OCR v2 + QR), `AndroidKeystoreCryptoVault` (AES-256-GCM)
  - [x] `:feature:onboarding`: Adaptive mobile/tablet Welcome carousel → Optional Permissions (Notifications API 33+ w/ `ON_RESUME` refresh, Biometric Vault, `CleanScan PDF` shortcut, Zero-Permission Proof card, never blocks)
  - [x] `:feature:scanner`: Adaptive Home Library (`@Fts4` search, 2-pane tablet List-Detail), KYC Irreversible Redactor (touch-drag `0f..1f` boxes, sensitive-data candidate chips, Solid Mask / Mosaic, tiled watermark, Undo/Redo), Before/After Anti-Leak Verifier sheet, Biometric Vault, Settings & Privacy Proof
  - [x] `:app`: `ScannerActivity` wired with ML Kit Document Scanner (Photo Picker fallback), `BiometricPrompt`, and `LauncherAliasManager`
  - [x] Verification: `./gradlew test :app:assembleDebug verifyZeroInternetPermission` (BUILD SUCCESSFUL; 0 forbidden permissions across all 4 ABI splits)
- [x] **M3 — `CleanScan PDF` Studio & Dual Launchers**
  - [x] `:core:engine-pdf`: `PdfTileCache` (bounded `LruCache`), `PdfSignatureDetector` (signed PDF & text-stream inspection + `PdfSignatureDetectorTest`), `AndroidPdfEngine` (streaming page-by-page merge, split, images→PDF, iterative target-size KYC compressor, Mode 1 KYC flatten-redaction w/ `0 hidden chars` & SHA-256)
  - [x] `:feature:pdf-studio`: `PdfStudioViewModel` + `PdfStudioScreen` with Light/Sepia/Night reading modes, pinch-zoom, locked-Amber Digitally Signed banner (*Edit a Copy*), detached floating toolbar on mobile, 3-pane Supporting Layout on tablets (thumbnail rail + canvas + inspector), and hardware keyboard shortcuts (Arrows, `Esc`)
  - [x] `:app`: `PdfStudioActivity` wired with external `ACTION_VIEW` / `ACTION_EDIT` / `ACTION_SEND` onboarding bypass (ADR-012) and live Monet/AMOLED theme sync
  - [x] Verification: `./gradlew test :app:assembleDebug verifyZeroInternetPermission` (BUILD SUCCESSFUL; 0 forbidden permissions across all 4 ABI splits)
- [x] **M4 — Benchmarks, Optional Rust Core (`:core:engine-native`) & Vector PDF**
  - [x] Repeatable Kotlin JVM baseline benchmark (`KotlinKernelBenchmarkTest`) measured at 12 MP & 48 MP
  - [x] Built `native/cleanscan_core` Rust crate (zero external crates: Magic Color filter, irreversible `SolidMask` & `Mosaic` baker, lossless JPEG APP1/APP13/COM metadata stripper, FIPS 180-4 SHA-256, JNI bridge)
  - [x] Cross-compiled `libcleanscan_core.so` for `arm64-v8a`, `armeabi-v7a`, and `x86_64` via NDK r29 with `-Wl,-z,max-page-size=16384`
  - [x] Added `:core:engine-native` module wired into `:app`
  - [x] Verification: `./gradlew test :app:assembleDebug verifyZeroInternetPermission verify16KbAlignment` (BUILD SUCCESSFUL; audited 16 native `.so` files across 4 APKs — 100% 16 KB aligned)
- [x] **M5 — Release Hardening & Final README Polish**
  - [x] Added `-PsingleAbi=<abi>` optional Gradle property in `:app/build.gradle.kts` (preserves 4-ABI default for CI/full releases)
  - [x] Built signed `arm64-v8a` release APK with R8 full mode + Resource Shrinking (`20.98 MB`, SHA-256 `9fbc10fb5468513c51abda7e48562b115b4143c3218e06dd7b6a9af6ec5d9f64`)
  - [x] Live on-device QA (`I2221` / `10BF5E1JQL0032F`): verified Welcome → Permissions → Library → Scan (ML Kit Document Scanner live!) → KYC Redactor → Settings → `CleanScan PDF` with 0 crashes in `logcat`
  - [x] Independently audited via `aapt2 dump permissions` (0 `INTERNET`, 0 `CAMERA`, 0 legacy storage), `apksigner verify --print-certs` (signed by `CN=Arijeet Das`), and `verify16KbAlignment`
  - [x] Finalized `README.md` (real `arm64-v8a` size, SHA-256, audit commands, `:core:engine-native` & `native/cleanscan_core/` in file tree) and updated `PROJECT_STATUS.md` & `CHANGELOG.md`

---

## Blockers & Open Notes

- None currently.

---

## Kotlin vs. Rust Benchmark Log *(Measured on JVM Host — 2026-12-27)*

| Workload | Resolution | Kotlin Baseline (Measured ms) | Rust Native (Device Benchmark) | Notes |
| :--- | :--- | :--- | :--- | :--- |
| Magic Color Filter | 12 MP (4000×3000) | **154 ms** | *Pending device run* | `KotlinKernelBenchmarkTest` |
| Magic Color Filter | 48 MP (8000×6000) | **402 ms** | *Pending device run* | `KotlinKernelBenchmarkTest` |
| Irreversible Mosaic (24 px) | 12 MP (25% KYC region) | **23 ms** | *Pending device run* | `KotlinKernelBenchmarkTest` |
| SHA-256 Digest | 12 MB buffer | **41 ms** | **50 ms** *(host release)* | `KotlinKernelBenchmarkTest` / `cargo test --release` |
| Document Super-Resolution (`upscale_document_argb`) | 1146×1684 → 2292×3368 (7.7 MP) | *N/A* | **495 ms** *(host)* / **6.9 s for 5 pages** *(on-device `I2221`)* | 3-pass Rust SR + lossless `FlateDecode` |

---

## Session Handoff Log

- **2027-01-02 (Session 4 — v0.2.0 M3E, Android 17, Sign Presets & Rust Document Super-Resolution):** Upgraded to Android 17 (`compileSdk`/`targetSdk = 37`), Compose BOM `2026.12.00`, Material 3 Expressive `1.5.0`; added isolated AES-256-GCM Signature Presets, `FileSizeFormatter` (`MB` when `>= 1024 KB`), Name → Location → Save flow for Optimize/Upscale, universal onboarding enforcement (`ADR-018`), and the 3-pass **Rust Document Super-Resolution** kernel (`native/cleanscan_core/src/upscale.rs` + JNI `NativeKernelBridge.nativeUpscaleDocumentArgb` + 1:1 source-DPI detection + lossless `FlateDecode` PDF embed + Bayer 2×2 gradient anti-banding + lossless PNG previews). Cross-compiled 16 KB-aligned `.so`s for `arm64-v8a`, `armeabi-v7a`, `x86_64`, verified 8/8 Rust tests, JVM tests, `lintDebug`, `verify16KbAlignment`, `verifyZeroInternetPermission`, and live-verified on `I2221` over wireless ADB using the 5-page reference PDF (`1190×1684 → 2380×3368` lossless `FlateDecode` in `6.9 s`, `0` crashes).

- **2026-12-27 (Session 1 — M5 Complete):** Built signed `arm64-v8a` release APK (`app-arm64-v8a-release.apk`, `20.59 MB`, SHA-256 `4e5f594a386d76c220ff69a5657fc934b90b461cf700332e1946ec4367d47fc9`) with R8 full mode + Resource Shrinking. Independently verified zero `INTERNET`/`CAMERA`/legacy storage via `aapt2 dump permissions`, valid v1–v4 release signature via `apksigner verify --print-certs`, and 16 KB ELF alignment via `verify16KbAlignment`. Finalized `README.md` with real release size, SHA-256, and full module structure.
- **2026-12-27 (Session 2 — CleanScan & PDF Studio Overhaul):** Reorganized **CleanScan PDF Studio** into 4 zero-clutter grouped bottom dock categories (**Edit** [Add Text with font/size/color, Add Image, Add Shape, Freehand Draw, Handwritten Signature Pad, Live Crop PDF], **Organize** [Pages | Split PDF | Merge], **Protect** [Redact | Stamp/Watermark | Lock/Unlock PDF with Password], **Convert** [Compress | PDF to PDF/A-1b | OCR-Readable | Images↔PDF | Reading Mode & Vault]); hid disabled Undo/Redo/Save header buttons on empty landing screen; upgraded **Secure Vault** with real RAM-only PDF thumbnails, strict read-only `FLAG_SECURE` CleanScan PDF viewing, and full-width Restore/Delete pill buttons. Rebuilt signed `arm64-v8a` release APK (`20.98 MB`, SHA-256 `9fbc10fb5468513c51abda7e48562b115b4143c3218e06dd7b6a9af6ec5d9f64`), passed `verifyZeroInternetPermission`, and installed on device `10BF5E1JQL0032F` with 0 crashes.
- **2026-12-27 (Session 3 — PDF Studio Audit, Conditional UI & Live Release QA):** Completed `PDF_STUDIO_QA_REPORT.md` audit and implemented `PdfDocumentCapabilities`, `PdfSplitRangeParser`, real `/Encrypt` pre-detection before `PdfRenderer`, Metadata Inspector & Scrubber, Export Text (`.txt`) with OCR routing, compressor anti-inflation guard, `OperationResultContinuationSheet` (with SAF `Save Copy to Device…`, `Share`, `Open`, Room Library sync), `BackHandler` dirty-state prompt, Corrupt/Empty PDF Error Card, and Encrypted PDF Unlock Card. Fixed all `lintDebug` errors (`SpecifyForegroundServiceType`, `NewApi` `readNBytes`, `PermissionImpliesUnsupportedChromeOsHardware`). Passed all JVM unit tests (`PdfDocumentCapabilitiesTest`, `PdfSplitRangeParserTest`, `PdfPasswordCryptoTest`), `lintDebug`, `verifyZeroInternetPermission`, `verify16KbAlignment`, and signed R8 `arm64-v8a` release build (`21 MB`, SHA-256 `1FE6368C35FB069D781AADF400D8E97D8C1639A5BD6A5A5DA1BD5DC006EF7CA4`). Live-verified all CleanScan PDF Studio flows on `I2221` via Wireless ADB with **0 fatal crashes**.
