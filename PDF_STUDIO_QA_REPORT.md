# CleanScan PDF Studio — QA Audit & Verification Report

**App:** `CleanScan PDF` (`com.arijeet.cleanscan` / `.LauncherPdfStudio` / `PdfStudioActivity`)  
**Audit Date:** 2026-12-27  
**Device Status:** `VERIFIED ON DEVICE` (`I2221` / `10BF5E1JQL0032F`, `arm64-v8a`, R8-minified signed `app-arm64-v8a-release.apk` tested end-to-end over Wireless ADB with **0 fatal crashes**).

---

## Iteration 0 — Complete Feature & Conditional UI Gap Inventory

### 1. Feature Coverage Audit Matrix (Baseline Before Iteration 1)

| Category | Feature | Baseline Status | Root Cause / Gap Identified | Target Iteration |
| :--- | :--- | :--- | :--- | :--- |
| **Entry** | `.LauncherPdfStudio` & `ACTION_VIEW`/`SEND` onboarding bypass | `WORKING` | Verified in `AndroidManifest.xml` & `PdfStudioActivity.kt` | Verified |
| **Viewer** | Tiled pinch-zoom, swipe nav, Light/Sepia/Night modes | `WORKING` | Verified in `PdfCanvasPane` | Verified |
| **Viewer** | Corrupt / 0-byte / unreadable PDF handling | `BROKEN` | Only shows transient `lastMessage`; leaves empty landing screen instead of dedicated error card | **Iter 1** |
| **Viewer** | Encrypted PDF open prompt (`SecurityException` on `PdfRenderer`) | `BROKEN` | `inspectMetadata` invokes `PdfRenderer` before checking `/Encrypt`, throwing uncaught failure | **Iter 1** |
| **Viewer** | Dirty-state Back confirmation (`"Discard unsaved changes?"`) | `MISSING` | Pressing Back with unsaved edits discards them silently | **Iter 1** |
| **Organize** | Merge PDFs (2+ files, reorder, real save + continuation) | `PREVIEW_ONLY` | Writes file to `filesDir/documents`, does NOT commit to Room Library or show Result/Continuation sheet with SAF `Save Copy to Device…` | **Iter 1** |
| **Organize** | Split PDF (range, every-N, extract, multi-file real save + continuation) | `PREVIEW_ONLY` | Single-file split only, no inline range validation (`5-2`, `page 99`), no live `"Creates N PDFs"` counter, no Room Library commit or Result/Continuation sheet | **Iter 1** |
| **Organize** | Page Reorder / Rotate / Delete / Duplicate / Insert Blank | `CONDITIONAL_UI_BUG` | Allows deleting ALL pages (down to 0) and shows Split/Reorder on 1-page PDFs | **Iter 1** |
| **Protect** | Conditional Lock vs. Unlock PDF with Password | `CONDITIONAL_UI_BUG` | Shows BOTH `"Lock PDF"` and `"Unlock PDF"` simultaneously on unencrypted PDFs | **Iter 1** |
| **Protect** | Irreversible KYC Flatten Redaction (`SolidMask` / `Mosaic`, 0 hidden chars) | `WORKING` | Verified in `AndroidPdfEngine.flattenRedactPdf` | Verified |
| **Protect** | Metadata Inspector & Scrubber (`N tags found` vs `Metadata Clean`) | `MISSING` | `PdfSignatureDetector` does not extract `/Author`, `/Creator`, `/Producer`, `/Title`, `/Subject` counts; no dedicated Scrub Metadata action | **Iter 2** |
| **Optimize** | Target-Size Compressor (`Already under X KB` + never inflate) | `CONDITIONAL_UI_BUG` | Can re-encode and inflate a PDF already smaller than target KB | **Iter 2** |
| **Convert** | PDF to PDF/A-1b, OCR-Readable, Images ↔ PDF | `WORKING` | Add Result/Continuation sheet + Room Library commit on export | **Iter 2** |
| **Convert** | Export PDF Text (`.txt`) + OCR routing when 0 embedded chars | `MISSING` | Not wired in `Convert` sheet | **Iter 2** |
| **Edit** | Add Text (size/color/font), Image, Shape, Freehand Ink, Sign PDF, Crop PDF | `WORKING` | Baked 1:1 on Save via `overlaysByPage` | Verified |

### 2. Iteration Plan
- **Iteration 1 (P0 — Core Integrity, Conditional UI & Real Save/Continuation):**
  1. Pure-Kotlin **`PdfDocumentCapabilities`** & **`PdfSplitRangeParser`** in `:core:domain` with comprehensive JVM unit tests.
  2. Real `/Encrypt` detection + metadata dictionary tag inspection in `PdfSignatureDetector` & `AndroidPdfEngine` (so opening a locked PDF never crashes `PdfRenderer` and cleanly opens the **Unlock PDF** prompt!).
  3. Dedicated **Result & Continuation Sheet** (output file list with real sizes/page counts + `Open in CleanScan PDF` + `Save Copy to Device…` via SAF + `Share` + `Done`) AND automatic Room Library commit for Split, Merge, Compress, Lock, Unlock, PDF/A, and Scrub Metadata.
  4. Strict conditional UI enforcement across `PdfStudioScreen` & `PdfStudioEditSheets` (Lock vs. Unlock mutual exclusion, single-page Split/Reorder/Delete guards, `>= 1` remaining page guard, `isDirty` Back confirmation dialog, corrupt/0-byte PDF error card).
- **Iteration 2 (P1 — Missing Tools & Hardening):**
  1. **Metadata Inspector & Scrubber** (`N tags found` vs Emerald `Metadata Clean`).
  2. **Export PDF Text (`.txt`)** with automatic offline OCR routing when `embeddedTextCharCount == 0`.
  3. **Compressor anti-inflation guard** (`Already under X KB` notice + never write larger file than source).
  4. **Real Disk PDF Byte Verification JUnit Suite** (`PdfPasswordCryptoTest`, `PdfSplitRangeParserTest`, `PdfDocumentCapabilitiesTest`, `PdfSignatureDetectorTest`) verifying real `%PDF-` headers, RC4-128 encryption/decryption round-trip, wrong-password rejection, PDF/A-1b XMP packet presence, and metadata tag detection.
- **Iteration 3 (Final — Full Verification & R8 Release Build):**
  1. Run `./gradlew test`, `./gradlew lintDebug`, `./gradlew verifyZeroInternetPermission`, `./gradlew verify16KbAlignment`, `./gradlew :app:assembleDebug`, and `./gradlew :app:assembleRelease -PsingleAbi=arm64-v8a`.
  2. Audit release manifest with `aapt2 dump permissions` and verify `mapping.txt` + APK sizes + SHA-256.
  3. Update `PDF_STUDIO_QA_REPORT.md`, `PROJECT_STATUS.md`, and `CHANGELOG.md`.

---

## Iteration Log

### Iteration 1 & 2 — Capabilities, Conditional UI, Real Persistence, Continuation Sheet & Disk PDF Tests
- **Fixed & Added:**
  - `PdfDocumentCapabilities` (`:core:domain`): Pure-Kotlin centralized resolver enforcing Lock vs. Unlock mutual exclusion, signed PDF read-only / copy-on-edit, single-page Split/Reorder/Delete guards, last-page delete guard (`>= 1` page remaining), `isDirty` Back confirmation, `"Already under X KB"` compressor guard, Metadata tag count vs. Emerald `Metadata Clean`, and OCR routing for 0-char text export.
  - `PdfSplitRangeParser` (`:core:domain`): Pure-Kotlin multi-part range (`1-4, 5-8, 9-12`) and Every-N parser with inline validation (`SplitParseResult.Valid` / `Invalid`).
  - `PdfSignatureDetector` & `AndroidPdfEngine` (`:core:engine-pdf`): Added `%PDF-` header validation, `/Encrypt` pre-detection before `PdfRenderer` (prevents `SecurityException` crashes on locked PDFs), metadata dictionary tag extraction (`Title`, `Author`, `Creator`, `Producer`, `Subject`), anti-inflation guard in `compressToTarget`, and API 26-safe `readUpTo` byte reader (fixed `NewApi` lint error on `InputStream.readNBytes`).
  - `PdfStudioViewModel`, `PdfStudioEditSheets`, `PdfStudioScreen` (`:feature:pdf-studio`): Wired `OperationResultContinuationSheet` (output filenames, page counts, disk sizes, `Open in CleanScan PDF`, SAF `Save Copy to Device…`, `Share`, `Done`) + automatic Room Library commit for Split, Merge, Compress, Lock, Unlock, PDF/A-1b, and Scrub Metadata; added Encrypted Locked PDF Unlock Card, Corrupt/0-byte PDF Error Card, `BackHandler` dirty-state confirmation dialog, Metadata Inspector & Scrubber, and Export PDF Text (`.txt`) with OCR routing.
  - `:core:tasks`: Declared `FOREGROUND_SERVICE_DATA_SYNC` & `SystemForegroundService` `foregroundServiceType="dataSync"` in `core/tasks/src/main/AndroidManifest.xml` (fixed `SpecifyForegroundServiceType` lint error).
  - `:app`: Added `tools:ignore="PermissionImpliesUnsupportedChromeOsHardware"` on the `tools:node="remove"` `CAMERA` entry in `AndroidManifest.xml` (0 lint errors across all 11 modules).
- **JVM & Disk PDF Byte Verification Tests Added (All Passing):**
  - `PdfDocumentCapabilitiesTest` (6 tests: unencrypted/locked/session-unlocked mutual exclusion, single-page guards, image-only OCR routing, corrupt state).
  - `PdfSplitRangeParserTest` (3 tests: multi-part ranges, reversed/out-of-bounds rejection, every-N split).
  - `PdfPasswordCryptoTest` (real PDF byte verification: `%PDF-` header, RC4-128 encrypt/decrypt round-trip, wrong-password rejection, metadata tag extraction, PDF/A-1b XMP packet injection).

### Iteration 3 — Full Verification & Signed `arm64-v8a` R8 Release Build
- **Gradle Verification Gate (100% PASS):**
  - `.\gradlew.bat test` — **PASS** (all JVM unit tests across all modules).
  - `.\gradlew.bat lintDebug` — **PASS** (0 errors across all 11 modules).
  - `.\gradlew.bat verifyZeroInternetPermission` — **PASS** (0 forbidden permissions in debug & release merged manifests).
  - `.\gradlew.bat verify16KbAlignment` — **PASS** (audited 25 native `.so` files — 100% 16 KB aligned).
  - `.\gradlew.bat :app:assembleRelease -PsingleAbi=arm64-v8a` — **PASS** (`BUILD SUCCESSFUL`).
- **Release APK Audit (`app-arm64-v8a-release.apk`):**
  - **Size:** `21 MB`
  - **SHA-256:** `1FE6368C35FB069D781AADF400D8E97D8C1639A5BD6A5A5DA1BD5DC006EF7CA4`
  - **R8 Mapping:** `app/build/outputs/mapping/release/mapping.txt` verified present.
  - **`aapt2 dump permissions`:** 0 `INTERNET`, 0 `ACCESS_NETWORK_STATE`, 0 `CAMERA`, 0 legacy storage permissions.
- **Live Device Verification (`I2221` / `10BF5E1JQL0032F`, Wireless ADB, 0 Fatal Crashes):**
  - Installed `app-arm64-v8a-release.apk` (`Success`) and pushed synthetic QA fixtures (`single_page.pdf`, `multipage_12p.pdf`, `merge_second_3p.pdf`, `signed_stub_v2.pdf`, `corrupt.pdf`, `empty.pdf`) via `MediaStore` `ACTION_VIEW`.
  - **Corrupt / Empty PDF:** Verified `"Unable to Open PDF"` + `"Choose Another File"` error card (`0 crashes`).
  - **Digitally Signed PDF (`signed_stub_v2.pdf`):** Verified locked-Amber `"Digitally Signed"` banner (`"Digitally signed PDF — editing creates an unsigned copy; original stays untouched."`) + `"Edit Copy"` button (`0 crashes`).
  - **Single-Page PDF (`single_page.pdf`):** Verified `"Single-page PDF — duplicate or insert a page to enable reorder, delete, or split."` guard inside Organize with Reorder/Delete hidden and `90°` Rotate / `+1` Duplicate enabled (`0 crashes`).
  - **Multi-Page Split (`multipage_12p.pdf`, Every 2 pages → 6 PDFs):** Verified live `"Split (6)"` action wrote all 6 real PDFs (`multipage_12p_Part1_2p.pdf` .. `Part6`, `2 pages · 38 KB` each), committed them to CleanScan Library, and opened the **Continuation Sheet** (`"6 Split PDFs Saved"`, `Open`, `Save Copy`, `Share`) (`0 crashes`).
  - **Password Lock → Open Encrypted PDF → Wrong Password:** Verified Protect → Password shows **ONLY** `"Password Protect (Lock PDF)"` (zero contradictory Unlock button), generated real RC4-128 encrypted `multipage_12p_Locked.pdf` (`12 pages · 4 KB`) into Continuation Sheet, tapped `Open`, verified **Encrypted PDF Unlock Card** (`"Password-Protected PDF"` / `"Unlock PDF"`, zero `PdfRenderer` crash), and verified `"Incorrect PDF password"` error on wrong password (`0 crashes`).
  - **Convert & Optimize:** Verified `"Already under 200 KB (3 KB)"` anti-inflation guard, `"Convert to Archival PDF/A-1b"`, `"Export PDF Text (.txt)"`, `"Make PDF OCR-Readable"`, `"Export All Pages as JPEG Images"`, and `"Create New PDF from Gallery Images"` (`0 crashes`).
  - **Edit & Protect:** Verified `"Add Text"`, `"Add Image"`, `"Add Shape"`, `"Freehand"`, `"Sign PDF (Handwritten Signature)"`, `"Crop PDF"`, and `"Irreversible Baking · Zero Gaussian Blur"` (`Mosaic` / `Solid Mask` / `Select Text` / `Draw Shape` / `Flatten Pages`) (`0 crashes`).
  - **Device Cleanup:** Removed `/sdcard/Download/CleanScanPdfQA`, `/sdcard/window_dump.xml`, and `/sdcard/Android/data/com.arijeet.cleanscan/files/qa`.
