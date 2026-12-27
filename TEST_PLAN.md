# TEST_PLAN.md — Verification & Quality Assurance Plan

## 1. Automated Verification Suite

- **Pure JVM Unit Tests (`:core:domain`, `:core:tasks`, `:core:engine-media`):**
  - `SensitiveDataDetectorTest`: Aadhaar-like 12-digit groups, PAN regex, phone, email, Luhn-validated card numbers, false-positive boundaries.
  - `NormalizedRectTest`: clamping to `0f..1f`, viewport-to-document & document-to-bitmap pixel projection accuracy across zoom/pan/rotation.
  - `TaskOrchestratorTest`: Room `QUEUED -> RUNNING -> SUCCEEDED/FAILED/CANCELLED` state transitions, atomic staging commit & orphan cleanup.
  - `RedactionIntegrityTest`: verifies KYC flattened PDF output extracts **0 hidden characters** and strips EXIF/XMP/GPS/producer tags.
- **Database & FTS Tests (`:core:data`):**
  - Room WAL mode verification, `@Fts4` offline OCR query recall, DataStore preference persistence (`onboarding_completed`, theme, Monet, AMOLED, dual-launcher flags).
- **Manifest & Packaging Audits (`:app`):**
  - `./gradlew verifyZeroInternetPermission` — fails build if `INTERNET`, `CAMERA`, or `MANAGE_EXTERNAL_STORAGE` appears in any variant's merged `AndroidManifest.xml`.
  - `./gradlew verify16KbAlignment` — verifies 16 KB ELF LOAD segment alignment on all packaged `.so` libraries.
  - `aapt2 dump permissions <apk>` — independent release APK check.

## 2. Manual Airplane Mode QA Script (Mobile + Tablet)

1. Enable **Airplane Mode** before first launch.
2. Launch **CleanScan**: verify animated Welcome → Permissions (skip optional Notifications) → Home works with zero network errors.
3. Scan a sample ID card (Front + Back A4) and run offline OCR + sensitive-data detection chips.
4. Apply `SolidMask` + `Mosaic` + diagonal purpose watermark; verify Before/After Anti-Leak Verifier reports `0 hidden chars` and stripped EXIF.
5. Open a digitally signed PDF from Files via `ACTION_VIEW`: verify onboarding is bypassed, locked-Amber signed warning appears, and editing creates a copy without modifying the original.
6. Toggle `CleanScan PDF` launcher in Settings and confirm both `CleanScan` and `CleanScan PDF` appear as separate Recents tasks.
7. Repeat layout checks on a Tablet (`>= 840dp` landscape) confirming 2-pane Library, 3-pane Redactor/PDF Studio, and hardware keyboard shortcuts (`Ctrl+Z`, `Ctrl+Y`, `Ctrl+F`, Arrows, `Esc`).
