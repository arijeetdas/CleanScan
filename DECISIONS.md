# DECISIONS.md — Architecture Decision Records (ADR Log)

## ADR-001: Zero-`INTERNET` Merged-Manifest Invariant
- **Context:** Privacy-sensitive KYC documents require verifiable proof that the app cannot exfiltrate bytes.
- **Decision:** Block `android.permission.INTERNET` (plus `CAMERA` and `MANAGE_EXTERNAL_STORAGE`) using `tools:node="remove"` in `:app/src/main/AndroidManifest.xml` and enforce via a mandatory Gradle task `verifyZeroInternetPermission` inspecting every variant's merged manifest.
- **Alternatives Rejected:** Runtime offline toggles (unverifiable by OS permission model).
- **Consequences:** No cloud sync or remote telemetry is possible; all ML Kit models must be bundled or Play Services on-device.

## ADR-002: Kotlin-First Behind Pure Interfaces → Rust (`cargo-ndk` + `UniFFI`) Phase 2
- **Context:** Native Rust + JNI setup can stall an Android MVP if introduced prematurely.
- **Decision:** Implement `:core:engine-media` in pure Kotlin/Android first behind `:core:domain` interfaces, benchmark 12 MP / 48 MP workloads, then add `:core:engine-native` (Rust + UniFFI) in M4 behind a single Hilt `@Binds` swap.
- **Alternatives Rejected:** Hand-rolled C/C++ JNI or blocking M1–M3 on Rust cross-compilation.
- **Consequences:** Faster vertical slices and objective before/after benchmark proof.

## ADR-003: Dual Host `Activity` (`taskAffinity`) + Dual `<activity-alias>`
- **Context:** Users want `CleanScan` (Scanner) and `CleanScan PDF` (PDF Studio) as independent launcher icons and separate Android Recents windows inside one APK.
- **Decision:** Declare `ScannerActivity` (`taskAffinity="com.arijeet.cleanscan.scanner"`) and `PdfStudioActivity` (`taskAffinity="com.arijeet.cleanscan.pdfstudio"`) as separate host activities targeted by toggleable `<activity-alias>` entries (`.LauncherScanner`, `.LauncherPdfStudio`).
- **Alternatives Rejected:** Single Activity with two aliases (cannot split Recents cleanly because `taskAffinity` applies to `<activity>`).
- **Consequences:** Shared Room database must use `JournalMode.WRITE_AHEAD_LOGGING`.

## ADR-004: Persistent `:core:tasks` Queue with Atomic Staging Commits
- **Context:** Multi-page PDF exports and high-MP redactions must survive configuration changes, process death, and cancellation without corrupting user files.
- **Decision:** Isolate all heavy file mutations in `:core:tasks` backed by Room `TaskEntity`, `WorkManager` + `ForegroundInfo`, `cacheDir/staging/<taskId>/` writes, integrity checks, atomic commit, and `CleanupWorker`.
- **Alternatives Rejected:** Running exports inside `ViewModel.viewModelScope` or overwriting source files in place.
- **Consequences:** Slight boilerplate for `TaskSpec` serialization; rock-solid crash safety.

## ADR-005: Irreversible `SolidMask` & `Mosaic` Only (Ban Gaussian Blur)
- **Context:** Gaussian blur can be partially reversed via deconvolution or OCR recovery on high-contrast text.
- **Decision:** Support only `RedactionMode.SolidMask` and heavy block `RedactionMode.Mosaic` pixel baking; explicitly ban Gaussian blur in `RULES.md` and domain models.
- **Alternatives Rejected:** Offering Gaussian blur as a "soft" option.
- **Consequences:** Unambiguous security guarantee for KYC documents.

## ADR-006: Bundled ML Kit Text Recognition v2
- **Context:** Zero-`INTERNET` invariant means unbundled Play Services dynamic downloads cannot be relied upon for first-run offline OCR.
- **Decision:** Bundle `com.google.mlkit:text-recognition:16.0.1` and `com.google.mlkit:barcode-scanning:17.3.0` directly in the APK; evaluate Devanagari add-on size impact separately.
- **Alternatives Rejected:** Unbundled Play Services OCR (fails on Airplane Mode first launch).
- **Consequences:** Slightly larger APK (~4–6 MB), guaranteed offline first-run OCR.

## ADR-007: Dual PDF Redaction Strategy (KYC Flatten + Phase 2 Vector)
- **Context:** Simply drawing black rectangles over a PDF leaves selectable text streams intact underneath.
- **Decision:** Ship Mode 1 (Bulletproof KYC Flatten: rasterize → bake masks/watermarks → strip hidden text/annotations → rebuild clean PDF) in M3; add Mode 2 (Vector Content-Stream Redaction) in M4 with explicit fallback disclosure.
- **Alternatives Rejected:** Annotation-only overlay redaction (leaks underlying text).
- **Consequences:** Mode 1 guarantees `0 hidden chars` verified by the Anti-Leak Verifier.

## ADR-008: Digitally Signed PDF Detection & Copy-on-Edit Preservation
- **Context:** Modifying a digitally signed PDF invalidates its cryptographic signature.
- **Decision:** Inspect PDFs for signature dictionaries (`/Sig`, `/ByteRange`) on open; display a locked-Amber banner and default to read-only until the user explicitly chooses **Edit a Copy** (leaving original untouched).
- **Alternatives Rejected:** Silent editing that silently breaks signatures.
- **Consequences:** Protects legal/government documents from accidental invalidation.

## ADR-009: Room `@Fts4` Full-Text Search
- **Context:** Offline OCR text search across hundreds of scanned documents must be fast without `LIKE '%...%'` full-table scans.
- **Decision:** Use Room `@Fts4` (`document_ocr_fts`) backed by stable Room SQLite FTS4 support.
- **Alternatives Rejected:** `LIKE '%...%'` queries or external search engines.
- **Consequences:** Instant sub-50ms offline search with zero extra binary size.

## ADR-010: 16 KB ELF Page-Size Compliance
- **Context:** Google Play mandates 16 KB ELF alignment for native `.so` libraries on Android 15+ devices.
- **Decision:** Build Phase 2 Rust `.so` binaries with NDK r28+ / explicit 16 KB linker flags (`-Wl,-z,max-page-size=16384`) and verify via Gradle task `verify16KbAlignment`.
- **Alternatives Rejected:** Ignoring alignment until Play Console rejection.
- **Consequences:** Future-proof native packaging across `arm64-v8a` and `x86_64`.

## ADR-011: Material 3 Expressive + Monet Dynamic Color + Locked Semantic Tokens
- **Context:** App must feel tactile, modern, and native to Android 12+ wallpapers while keeping privacy/caution cues unmistakable.
- **Decision:** Ingest Stitch project `projects/12810711684274881877` tokens into `:core:designsystem`, enable Monet dynamic color by default with Deep Mineral Teal (`#006A60`) fallback, lock semantic status & canvas mask colors outside Monet, and degrade expressive springs when reduced motion is enabled.
- **Alternatives Rejected:** Hardcoded brand-only dark theme or unthemed stock Material 3.
- **Consequences:** Native Android polish with verified accessibility contrast.

## ADR-012: Frictionless Welcome → Optional Permissions with `ACTION_VIEW` Bypass
- **Context:** First-time users need clear privacy trust and optional Notifications/Vault setup, while users opening a PDF from WhatsApp/Files expect instant viewing.
- **Decision:** Persist `onboarding_completed` + `onboarding_version` in DataStore; route cold launches through Welcome → Optional Permissions (always skippable); bypass onboarding completely on external `ACTION_VIEW`/`ACTION_EDIT`/`ACTION_SEND` intents to `PdfStudioActivity`.
- **Alternatives Rejected:** Hard permission walls or forcing onboarding before viewing an external PDF.
- **Consequences:** Zero user friction and high privacy confidence.

## ADR-013: Baseline Toolchain Versions (M0)
- **Context:** Workspace has Android SDK platforms up to `android-37.0`, Build-Tools `36.0.0`, NDK `28.2.13676358` & `29.0.13113456`, OpenJDK 17 LTS, and Gradle `9.3.1` + AGP `9.1.1` cached.
- **Decision:** Target `Gradle 9.3.1`, `AGP 9.1.1` (built-in Kotlin support — no `org.jetbrains.kotlin.android`), `Kotlin 2.3.20` (with KSP2), `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`.
- **Alternatives Rejected:** Legacy AGP 8.x or unverified snapshot toolchains.
- **Consequences:** Fast builds aligned with modern AGP 9.x conventions.

## ADR-014: Zero-Dependency Rust Core Cross-Compiled via NDK r29 with 16 KB Alignment (M4)
- **Context:** `rustc 1.100.1` + Android Rust targets (`aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android`) and NDK r29 are installed locally.
- **Decision:** Implement `native/cleanscan_core` as a zero-external-crate Rust `cdylib` (Magic Color filter, irreversible `SolidMask`/`Mosaic`, lossless JPEG APP1/APP13/COM stripper, FIPS 180-4 SHA-256, JNI bridge), cross-compile directly via NDK r29 clang with `-C link-arg=-Wl,-z,max-page-size=16384`, package into `:core:engine-native`, and verify with `./gradlew verify16KbAlignment`.
- **Alternatives Rejected:** Heavy third-party native crate trees or ignoring 16 KB alignment.
- **Consequences:** Tiny, self-contained `.so` binaries (~307 KB `arm64-v8a`), zero external C/Rust supply-chain bloat, and verified Android 15+ 16 KB page-size compliance.

---

## ADR-017: Android 17 (`API 37`) Target SDK & Material 3 Expressive (`1.5.0`) UI Kit
- **Context:** Keeping CleanScan & CleanScan PDF aligned with Android 17 platform readiness and the stable Material 3 Expressive design language (`androidx.compose:compose-bom:2026.12.00`, `androidx.compose.material3:material3:1.5.0`, `material3-adaptive:1.3.0`).
- **Decision:** Upgrade `compileSdk = 37` and `targetSdk = 37` (with `platforms/android-37.0` + `build-tools/37.0.0`), switch root theming to `MaterialExpressiveTheme` + `MotionScheme.expressive()` (with reduced-motion fallback to `MotionScheme.standard()`), and standardize all toggles (`ExpressiveSwitch` with ✓/✕ thumb icons), connected groups (`ExpressiveConnectedButtonGroup` via `ButtonGroupDefaults.connected*ButtonShapes()`), top PDF processing bars (`LinearWavyProgressIndicator`), filter chips (`ExpressiveMorphingFilterChip`), and primary/dialog/action buttons (`ButtonDefaults.shapes` / `IconButtonDefaults.shapes` pill ↔ rounded-square press morphing) inside `:core:designsystem`.
- **Alternatives Rejected:** Custom ad-hoc animations duplicated per screen or remaining on static Material 3 `1.4.0` segmented buttons and straight progress bars.
- **Consequences:** Zero duplicated M3E boilerplate across feature modules, full Android 17 compatibility, and native spring shape-morphing across all interactive controls.

## ADR-018: Mandatory Full Onboarding Across All Entry Points (Supersedes ADR-012)
- **Context:** Product requirement updated so first-time users always complete CleanScan's Welcome → Privacy/Vault/Shortcut Setup onboarding before executing any task, regardless of entry point.
- **Decision:** Gate `ScannerActivity` (including the `ACTION_QUICK_SCAN` app shortcut) and `PdfStudioActivity` (including CleanScan PDF launcher icon and incoming `ACTION_VIEW` / `ACTION_EDIT` / `ACTION_SEND` PDF intents) on `onboardingCompleted == true` after DataStore loads (`initialValue = null`). Once onboarding finishes, the queued action (Quick Scan or opening the incoming PDF) resumes automatically.
- **Alternatives Rejected:** Bypassing onboarding on external PDF intents or firing Quick Scan over Welcome screen.
- **Consequences:** Consistent first-run privacy & Vault configuration across every launcher, shortcut, and share/view intent without losing the user's intended document or scan task.

---

## ADR-019: Native Rust Document Super-Resolution & Lossless PDF Upscaling
- **Context:** Screenshot/scan-based PDFs often embed native 2× (e.g., `1190×1684`) lossless images inside 72 DPI `595×842` pages. Naive `PdfRenderer` scaling (`page.width * 2.0`) yields 0% pixel upscaling, while JPEG re-encoding introduces 4:2:0 color smudge and text ringing.
- **Decision:** Implement a zero-dependency 3-pass Document Super-Resolution kernel in `native/cleanscan_core/src/upscale.rs` (chroma-safe pre-de-ringing → Scharr 2×2 structure-tensor edge-directed Catmull-Rom bicubic interpolation with 2×2 Bayer sub-LSB gradient anti-banding → 13-tap-diamond two-color RGB sub-pixel contour reconstruction), exposed via JNI `NativeKernelBridge.nativeUpscaleDocumentArgb` (`libcleanscan_core.so`, 16 KB aligned, R8 `-keep` preserved). In `AndroidPdfEngine`, detect embedded image dimensions (`PdfSignatureDetector.detectMaxEmbeddedImageDimensions`), render raster PDFs at exact `1:1` native pixels before upscaling, embed unconstrained upscales directly via lossless `FlateDecode` (skipping JPEG roundtrips), and serve lossless PNG previews up to `2200 px` wide in `CleanScan PDF`.
- **Alternatives Rejected:** Pure Kotlin sharpening on bilinear-scaled `PdfRenderer` bitmaps (slow, amplified pixel staircases); embedding a ~30 MB neural ESRGAN TFLite model (massive APK bloat, OOM on 4+ MP pages, slows offline launch).
- **Trade-offs:** Unconstrained lossless upscaling increases file size (`2.19 MB → 11.65 MB` on a 5-page `2380×3368` study guide), which is explicitly shown to the user in the Name → Location → Save confirmation dialog before writing to storage; constrained mode (`Target Max Size` ON) remains available for strict portal caps.
- **Consequences:** Screenshot/scan PDF text upscales to crisp, vector-like FreeType-grade anti-aliased strokes while preserving tinted cards, colored diagrams, and smooth dark cover gradients without halos or banding (~6.9 s for 5 pages on `arm64-v8a`).
