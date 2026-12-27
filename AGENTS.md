# AGENTS.md — CleanScan Universal Agent Entrypoint

> **CleanScan** (`com.arijeet.cleanscan`) & **CleanScan PDF**  
> *Scan Offline. Redact Irreversibly. Edit PDFs Without Uploading a Single Byte.*

---

## 1. Mandatory Start-of-Session Protocol

Before modifying any code or configuration, **every agent/contributor must read**:
1. `AGENTS.md` (this file)
2. `RULES.md` (strict engineering, dependency, privacy, and UI rules)
3. `PROJECT_STATUS.md` (current milestone, blockers, exact next step)
4. `DESIGN_SYSTEM.md` (Material 3 Expressive + Monet + Stitch token contract)
5. `DECISIONS.md` (ADR log — do not contradict settled architectural decisions without an ADR update)

## 2. Mandatory End-of-Session Protocol

Before ending a session or handing off:
1. Update `PROJECT_STATUS.md` (milestone checkboxes, current state, blockers, exact next step, session handoff log).
2. Append user-visible or behavioral changes to `CHANGELOG.md`.
3. Add or update an ADR in `DECISIONS.md` if any architectural or dependency decision changed.
4. Run the verification suite below and ensure all checks pass.

---

## 3. Non-Negotiable Core Invariants

- **Zero `INTERNET` Permission:** The final merged `AndroidManifest.xml` for every build variant MUST NOT contain `android.permission.INTERNET` (block transitive merges via `tools:node="remove"` and enforce via `./gradlew verifyZeroInternetPermission`).
- **Zero `CAMERA` / Legacy Storage Permissions:** Never request `CAMERA`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, or `MANAGE_EXTERNAL_STORAGE`. Use ML Kit Document Scanner, Android Photo Picker (`PickVisualMedia`), SAF (`ACTION_OPEN_DOCUMENT`), and `MediaStore`.
- **Irreversible Redaction Only:** Support `SolidMask` and `Mosaic` pixel baking only. **Never implement Gaussian blur for redaction.**
- **Atomic Staging Commits:** Every file mutation/export runs inside `:core:tasks` writing to `cacheDir/staging/<taskId>/`, verifies integrity (non-zero bytes, valid magic bytes/PDF header, page count), and commits atomically without overwriting source files in place.
- **Pure Kotlin `:core:domain`:** Zero `android.*` or JNI/Rust imports in `:core:domain`.
- **Material 3 Expressive + Monet + Adaptive:** `MotionScheme.expressive()` with reduced-motion fallback, Android 12+ Monet dynamic color + `#006A60` Deep Mineral Teal fallback, locked semantic colors, and Compact/Medium/Expanded phone + tablet layouts.
- **External `ACTION_VIEW` Bypass:** External PDF intents open directly in `PdfStudioActivity` without blocking on onboarding.

---

## 4. Exact Module Map

| Module | Responsibility |
| :--- | :--- |
| `:app` | Hilt DI graph, `AndroidManifest.xml`, `ScannerActivity` + `PdfStudioActivity` (separate `taskAffinity`), toggleable `<activity-alias>` launchers, `FileProvider`, `verifyZeroInternetPermission` & `verify16KbAlignment` tasks |
| `:feature:onboarding` | Welcome → Optional Permissions & Privacy Setup flow (mobile + tablet adaptive) |
| `:feature:scanner` | Home Library, Smart Capture Review, ID Front+Back A4, KYC Irreversible Redactor, Anti-Leak Verifier, Biometric Vault, Settings |
| `:feature:pdf-studio` | Tiled `PdfRenderer` Viewer, Page Organizer, Annotate/Sign, Target-Size Compressor, Security/Redact sheets, Digitally Signed banner |
| `:core:designsystem` | Material 3 Expressive theme, Monet dynamic color + fallback palette, locked semantic colors, `MotionScheme`, adaptive helpers, reusable animated components |
| `:core:domain` | Pure Kotlin (JVM) models, use cases, engine interfaces (`ImageEngine`, `RedactionEngine`, `OcrEngine`, `SensitiveDataDetector`, `PdfEngine`, `CryptoVault`), `TaskSpec` |
| `:core:tasks` | Persistent task queue (Room `TaskEntity`, `TaskOrchestrator`, `WorkManager` + `ForegroundInfo`, Strategy Registry, atomic staging commit, `CleanupWorker`) |
| `:core:data` | Room DB (WAL + `@Fts4`), DAOs, Preferences DataStore, Keystore + `BiometricPrompt` vault metadata, SAF/PhotoPicker repositories |
| `:core:engine-media` | Android implementations: ML Kit Doc Scanner, bundled OCR v2, Barcode/QR, Photo Picker, Kotlin image filters, `KotlinRedactionEngine`, EXIF scrubber |
| `:core:engine-pdf` | Android `PdfRenderer` + `PdfDocument` adapter, LRU tile cache, digital signature detector, lossless vector PDF backend |
| `:core:engine-native` | *(Phase 2 / M4)* Rust core (`native/cleanscan_core`) via `cargo-ndk` + UniFFI, 16 KB page-size aligned |

---

## 5. Exact Build & Verification Commands

```powershell
# Run all JVM unit tests across all modules
./gradlew test

# Verify zero INTERNET, CAMERA, and MANAGE_EXTERNAL_STORAGE in merged manifests
./gradlew verifyZeroInternetPermission

# Verify 16 KB ELF alignment for native .so libraries (active when native libs are packaged)
./gradlew verify16KbAlignment

# Build debug APKs
./gradlew :app:assembleDebug

# Build all 4 release ABI split APKs (universal, arm64-v8a, armeabi-v7a, x86_64)
./gradlew :app:assembleRelease

# Independent manifest permission audit via aapt2
aapt2 dump permissions app/build/outputs/apk/release/CleanScan-v0.1.0-arm64-v8a.apk
```
