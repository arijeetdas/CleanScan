<div align="center">
  <p align="center">
    <img src="docs/assets/app_icon.png" width="96" alt="CleanScan app icon" />
    &nbsp;&nbsp;&nbsp;&nbsp;
    <img src="docs/assets/app_icon_pdf.png" width="96" alt="CleanScan PDF app icon" />
  </p>

  <p align="center">
    <img src="docs/assets/hero_banner.svg" width="100%" alt="CleanScan and CleanScan PDF animated offline privacy banner" />
  </p>

  <p align="center">
    <b>A 100% Native Android document scanner, irreversible KYC redactor, and complete offline PDF toolkit — completely free, open source, and built with zero <code>INTERNET</code> and zero runtime permissions.</b>
  </p>

  <p align="center">
    <img src="https://img.shields.io/badge/Native_Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Native Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Material_3_Expressive-Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Material 3 Expressive Compose" />
    <img src="https://img.shields.io/badge/Monet-Dynamic_Color-006A60?style=for-the-badge" alt="Monet Dynamic Color" />
    <img src="https://img.shields.io/badge/Native-Rust_16KB_Aligned-DEA584?style=for-the-badge&logo=rust&logoColor=black" alt="Rust 16KB Aligned" />
    <img src="https://img.shields.io/badge/Privacy-0_Permissions_%C2%B7_0_INTERNET-1B8755?style=for-the-badge" alt="0 Permissions and 0 INTERNET" />
  </p>

  <p align="center">
    <a href="#-live-app-walkthrough--screenshots"><b>Demo &amp; Screenshots</b></a> &nbsp;·&nbsp;
    <a href="#-feature-cards"><b>Features</b></a> &nbsp;·&nbsp;
    <a href="#-downloads--which-apk-should-i-install"><b>Downloads</b></a> &nbsp;·&nbsp;
    <a href="#-report-bugs--request-features"><b>Bugs &amp; Ideas</b></a> &nbsp;·&nbsp;
    <a href="#-engineering--architecture"><b>Architecture</b></a> &nbsp;·&nbsp;
    <a href="#-build-locally"><b>Build &amp; Fork</b></a>
  </p>
</div>

<p align="center">
  <img src="docs/assets/scan_divider.svg" width="100%" alt="" />
</p>

## ✨ Why CleanScan?

<table>
  <tr>
    <td width="110" align="center" valign="middle">
      <img src="docs/assets/android_3d_head.svg" width="88" alt="3D Android Bot Head" />
    </td>
    <td valign="middle">
      <b>Built 100% Native for Android</b><br />
      Most PDF utilities and document scanners force cloud uploads, paywalls, watermarks, or intrusive permissions. <b>CleanScan</b> is a native Kotlin + Jetpack Compose + Rust Android project built to give everyone a <b>complete, fast, and genuinely free PDF toolkit &amp; document scanner</b> that never touches the internet.
    </td>
  </tr>
</table>

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🛡️ 0 Permissions · 0 <code>INTERNET</code></h3>
      <p><b>Zero runtime permissions</b> and <b>zero <code>INTERNET</code> permission</b> in every merged manifest (audited automatically by Gradle &amp; CI). No Internet, Camera, Storage, or Notification permissions — uses Android's system Document Scanner, Photo Picker, SAF, and <code>MediaStore</code>.</p>
    </td>
    <td width="50%" valign="top">
      <h3>📄 Complete Free PDF Toolkit</h3>
      <p>Edit, gallery-crop, sign with encrypted presets, <b>upscale via offline Rust Super-Resolution</b>, organize, split, merge, compress with toggleable target max size, password-lock/unlock on disk, convert to archival <b>PDF/A-1b</b>, and export to <b>TXT / PNG / JPG / JPEG</b> — 100% free and offline.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🧱 Irreversible KYC Redaction &amp; Vault</h3>
      <p>No reversible overlays and <b>zero Gaussian blur</b>. Bakes permanent <code>SolidMask</code> &amp; <code>Mosaic</code> pixels, strips metadata, proves <b><code>0 hidden chars</code></b>, and locks private PDFs in an AES-256-GCM <code>FLAG_SECURE</code> Biometric Vault.</p>
    </td>
    <td width="50%" valign="top">
      <h3>🎨 Material 3 Expressive · Android 17</h3>
      <p>Shape-morphing buttons, connected button groups, ✓/✕ switches, squiggly progress indicators, smooth animated transitions across <b>Monet Dynamic Color</b>, <b>8 custom Accent Palettes</b>, and <b>AMOLED True Black</b>, plus adaptive floating NavBar &amp; tablet NavRails.</p>
    </td>
  </tr>
</table>

<p align="center">
  <img src="docs/assets/scan_divider.svg" width="100%" alt="" />
</p>

## 🎬 Live App Walkthrough & Screenshots

> *100% real screenshots and animated walkthrough captured directly from the signed `arm64-v8a` release build running on an Android device — showing the actual current app with zero misleading mockups.*

<p align="center">
  <img src="docs/assets/demo.gif" width="280" alt="CleanScan real app walkthrough GIF" />
</p>

<table>
  <tr>
    <td align="center" width="33%">
      <b>Library &amp; Floating NavBar</b><br /><br />
      <img src="docs/assets/screenshots/real/library_real.png" width="220" alt="CleanScan M3E Library with floating pill navbar" />
    </td>
    <td align="center" width="33%">
      <b>Item Actions &amp; Save Sheet</b><br /><br />
      <img src="docs/assets/screenshots/real/library_actions_real.png" width="220" alt="CleanScan Library bottom-up item menu with Save, Rename, Vault, Share, Delete" />
    </td>
    <td align="center" width="33%">
      <b>M3E Settings &amp; Accent Grid</b><br /><br />
      <img src="docs/assets/screenshots/real/settings_real.png" width="220" alt="CleanScan Material 3 Expressive Settings with Royal Indigo accent theme" />
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <b>CleanScan PDF Studio</b><br /><br />
      <img src="docs/assets/screenshots/real/pdf_studio_real.png" width="220" alt="CleanScan PDF Studio viewer and floating tool dock" />
    </td>
    <td align="center" width="33%">
      <b>Protect &amp; Irreversible Redact</b><br /><br />
      <img src="docs/assets/screenshots/real/pdf_protect_real.png" width="220" alt="CleanScan PDF Protect and Irreversible Redact sheet" />
    </td>
    <td align="center" width="33%">
      <b>Live Crop PDF Preview</b><br /><br />
      <img src="docs/assets/screenshots/real/pdf_live_crop_real.png" width="220" alt="CleanScan PDF Live Crop preview sheet" />
    </td>
  </tr>
</table>

<p align="center">
  <b>Adaptive Landscape &amp; Tablet Floating Navigation Rail</b><br /><br />
  <img src="docs/assets/screenshots/real/landscape_rail_real.png" width="760" alt="CleanScan landscape adaptive floating navigation rail" />
</p>

---

## 🧩 Feature Cards

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>📷 CleanScan — Scanner &amp; Library</h3>
      <ul>
        <li><b>Quick Scan App Shortcut:</b> Long-press the CleanScan icon to jump straight into the on-device ML Kit Document Scanner.</li>
        <li><b>Unlimited Photo-to-PDF &amp; Offline Library:</b> Convert any number of gallery photos into an offline PDF with an M3E shape-morphing <i>"Working on it..."</i> loader transforming into the Save dialog, real <code>PdfRenderer</code> thumbnails, human-readable <code>KB</code>/<code>MB</code> sizes, Room <code>@Fts4</code> OCR search, and storage-backed SAF references.</li>
        <li><b>Expressive Controls &amp; Tablet NavRail:</b> Animated M3E <code>+</code> ↔ <code>×</code> floating menu with full-screen scrim (<i>Scan · Import PDF · Import Image · Select</i>), multi-select bulk Share/Delete, long-press bottom-up sheet (<i>Edit · Save · Rename · Vault · Share · Delete</i>), and a clean tablet NavRail with aligned brand header.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🔒 KYC Redact &amp; Biometric Secure Vault</h3>
      <ul>
        <li><b>Dual Redaction Modes:</b> Select text directly on the canvas to redact <b>or</b> draw draggable, resizable, rotatable redaction shapes.</li>
        <li><b>Irreversible Baking:</b> Permanent <code>SolidMask</code> &amp; <code>Mosaic</code> pixel baking (zero Gaussian blur), diagonal purpose-bound watermarks, custom stamps, and Before/After Anti-Leak verification.</li>
        <li><b>Secure Vault:</b> Android Keystore AES-256-GCM encryption inside private <code>noBackupFilesDir/vault</code>, <code>BiometricPrompt</code> lock, <code>FLAG_SECURE</code> screenshot &amp; screen-recording block while unlocked, RAM-only thumbnails, read-only viewer, and one-tap Restore/Delete.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🛠️ CleanScan PDF — Edit &amp; Organize</h3>
      <ul>
        <li><b>Edit PDF &amp; Visual Crop:</b> Add/edit Text (font, size, color), Images, Shapes (Rect, Oval, Line, Arrow), Freehand Ink, and a <b>Gallery-Style Visual Crop PDF</b> editor directly on the page canvas (<i>No Crop · Trim 5% · Trim 10% · Apply to All Pages</i>).</li>
        <li><b>Sign PDF &amp; Encrypted Presets:</b> Unified <b>Crop &amp; Move Image + Draw Ink</b> signature canvas (<code>FLAG_SECURE</code>), <b>Apply on all pages</b>, and reusable <b>Android Keystore AES-256-GCM Signature Presets</b> (isolated from Vault PDFs) with instant <i>Use from Presets</i> loading.</li>
        <li><b>Organize PDF:</b> Dedicated page cards with <b><code>+ Add Page ▾</code></b> (<i>Blank Page</i> &amp; <i>From Image</i>), separate <b>90° CCW &amp; 90° CW</b> rotation, reorder, compact <code>+1</code> duplicate, and animated red <i>"Deleted"</i> page removal.</li>
        <li><b>Split, Merge &amp; Live Undo/Redo:</b> Multi-range (<code>1-4, 5-8, 9-12</code>) &amp; Every-N Split + Multi-file Merge with a <b>Result &amp; Continuation Sheet</b> (<i>Open · Save Copy via SAF · Share · Library sync</i>), live Undo/Redo/Save, and dirty-state Back confirmation.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>⚙️ CleanScan PDF — Optimize, Protect &amp; Convert</h3>
      <ul>
        <li><b>Rust Document Super-Resolution (Upscale PDF):</b> Native 3-pass offline super-resolution (structure-tensor edge-directed bicubic + two-color sub-pixel text/diagram contour reconstruction + Bayer anti-banding + lossless <code>FlateDecode</code> output, up to <code>3.0x</code>) paired with a toggleable <b>Target Max Size</b> limit, Grayscale ink saver, and Name → Folder Save flow.</li>
        <li><b>Password Protect &amp; Unlock:</b> Real on-disk PDF encryption &amp; decryption with strict conditional UI (Lock vs. Unlock mutual exclusion + dedicated Unlock Card).</li>
        <li><b>Metadata &amp; Digital Signatures:</b> Metadata Inspector &amp; Scrubber and locked-Amber <b>Digitally Signed PDF</b> copy-on-edit banner.</li>
        <li><b>Convert &amp; Adaptive Studio:</b> Archival <b>PDF/A-1b</b>, <b>Make PDF OCR-Readable</b>, separate <b><code>.txt</code> Export</b> &amp; <b>PNG / JPG / JPEG Image Export</b> flows, lossless PNG viewer previews, floating left <b>Tool NavRail</b> on tablets, optional dual <code>CleanScan PDF</code> launcher (<code>taskAffinity</code>), and Light / Sepia / Night reading modes.</li>
      </ul>
    </td>
  </tr>
</table>

---

## 📦 Downloads — Which APK Should I Install?

Download the latest signed APK and verify its release-specific **file size** and **SHA-256 checksum** from the [**GitHub Releases**](https://github.com/arijeetdas/CleanScan/releases) page:

| APK Variant | Filename Pattern | Target Devices / Use Case | Recommended? |
| :--- | :--- | :--- | :--- |
| **Universal** | `CleanScan-<version>-universal.apk` | Bundles all ABIs in one file. Pick this if unsure about CPU architecture or archiving for any device. | Safest fallback |
| **arm64-v8a** | `CleanScan-<version>-arm64-v8a.apk` | Modern 64-bit ARM phones & tablets (vast majority of recent Android devices). | **Best for most phones** |
| **armeabi-v7a** | `CleanScan-<version>-armeabi-v7a.apk` | Older 32-bit ARM budget or legacy Android devices. | Older devices only |
| **x86_64** | `CleanScan-<version>-x86_64.apk` | Android Studio emulators, Chromebooks/ChromeOS, and x86_64 virtualization (Waydroid/WSA). | Emulators & PCs |

> **Verify Zero-Permission Privacy Yourself on Any Downloaded APK:**
> ```bash
> aapt2 dump permissions <downloaded-apk>.apk
> apksigner verify --print-certs <downloaded-apk>.apk
> ```
> Confirm that `android.permission.INTERNET`, `CAMERA`, `POST_NOTIFICATIONS`, and legacy external storage permissions are completely absent.

---

## 🐛 Report Bugs & Request Features

CleanScan is actively maintained and built for the community. Found an edge case on a tricky PDF, a UI glitch, or have an idea for a new offline PDF tool?

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🐞 Found a Bug?</h3>
      <p>Share your Android version, device model, and steps to reproduce (please avoid attaching private/personal documents).</p>
      <p><a href="https://github.com/arijeetdas/CleanScan/issues/new?labels=bug"><img src="https://img.shields.io/badge/Report_a_Bug-BA1A1A?style=for-the-badge&logo=github&logoColor=white" alt="Report a Bug" /></a></p>
    </td>
    <td width="50%" valign="top">
      <h3>💡 Have a Feature Idea?</h3>
      <p>Suggest new offline PDF utilities, scanner presets, or Material 3 Expressive improvements to make CleanScan even better.</p>
      <p><a href="https://github.com/arijeetdas/CleanScan/issues/new?labels=enhancement"><img src="https://img.shields.io/badge/Request_a_Feature-006A60?style=for-the-badge&logo=github&logoColor=white" alt="Request a Feature" /></a></p>
    </td>
  </tr>
</table>

<p align="center">
  <img src="docs/assets/scan_divider.svg" width="100%" alt="" />
</p>

## 🏗️ Engineering & Architecture

```mermaid
flowchart TD
    APP[":app (Hilt DI, Dual Activities, Shortcuts, Manifest & 16KB Audits)"]
    ONB[":feature:onboarding"]
    SCAN[":feature:scanner"]
    PDFUI[":feature:pdf-studio"]
    DS[":core:designsystem (M3 Expressive + Smooth Monet)"]
    DOM[":core:domain (Pure Kotlin JVM)"]
    TASK[":core:tasks (WorkManager + Atomic Staging)"]
    DATA[":core:data (Room WAL + FTS4 + DataStore)"]
    MEDIA[":core:engine-media (ML Kit + Image/Redaction)"]
    PDFENG[":core:engine-pdf (PdfRenderer + Rust SR + Crypto + PDF/A)"]
    NAT[":core:engine-native (Rust 16KB ELF Core)"]

    APP --> ONB & SCAN & PDFUI & TASK & DATA & MEDIA & PDFENG & NAT
    ONB & SCAN & PDFUI --> DS & DOM & TASK
    TASK --> DOM & DATA
    DATA --> DOM
    MEDIA --> DOM
    PDFENG --> DOM & NAT
    NAT --> DOM
```

<details>
<summary><b>Architecture Decision Records (ADRs) &amp; Project File Structure</b></summary>

| ADR | Decision Summary |
| :--- | :--- |
| [ADR-001](DECISIONS.md#adr-001-zero-internet-merged-manifest-invariant) | Hard zero-`INTERNET` merged-manifest invariant enforced in Gradle & CI |
| [ADR-002](DECISIONS.md#adr-002-kotlin-first-behind-pure-interfaces--rust-cargo-ndk--uniffi-phase-2) | Kotlin-first engines behind `:core:domain` interfaces + 16 KB aligned Rust native core |
| [ADR-003](DECISIONS.md#adr-003-dual-host-activity-taskaffinity--dual-activity-alias) | Dual host Activities (`taskAffinity`) + toggleable `<activity-alias>` launchers + Room WAL |
| [ADR-004](DECISIONS.md#adr-004-persistent-coretasks-queue-with-atomic-staging-commits) | Persistent `:core:tasks` WorkManager queue with atomic staging commits |
| [ADR-005](DECISIONS.md#adr-005-irreversible-solidmask--mosaic-only-ban-gaussian-blur) | Irreversible `SolidMask` & `Mosaic` baking only (Gaussian blur banned) |
| [ADR-008](DECISIONS.md#adr-008-digitally-signed-pdf-detection--copy-on-edit-preservation) | Digitally signed PDF detection with locked-Amber copy-on-edit protection |
| [ADR-011](DECISIONS.md#adr-011-material-3-expressive--monet-dynamic-color--locked-semantic-tokens) | Material 3 Expressive + Monet dynamic color + locked semantic colors + reduced motion |
| [ADR-018](DECISIONS.md#adr-018-universal-first-run-onboarding-enforcement-across-all-entry-points) | Universal first-run onboarding across main launcher, Quick Scan shortcut, and PDF Studio intents |
| [ADR-019](DECISIONS.md#adr-019-native-rust-document-super-resolution--lossless-pdf-upscaling) | Native 3-pass Rust Document Super-Resolution + 1:1 source-DPI detection + lossless `FlateDecode` upscaling |

```text
CleanScan/
├── app/                         # Hilt DI, dual host Activities, Scan shortcut, CleanScan Beta suffix, manifest & 16 KB audits
├── feature/
│   ├── onboarding/              # Adaptive Welcome → Illustrated Zero-Permission Setup
│   ├── scanner/                 # M3E Library, Unlimited Photo-to-PDF, KYC Redactor, FLAG_SECURE Vault, Settings & About
│   └── pdf-studio/              # Tiled PDF Viewer, Visual Crop, Sign & Encrypted Presets, Organize, Rust SR Upscale, Protect, Convert
├── core/
│   ├── designsystem/            # Material 3 Expressive kit (✓/✕ switches, morphing buttons, wavy bars, Monet + 8 accents, NavBar/Rails)
│   ├── domain/                  # Pure Kotlin JVM models, capabilities resolver, upscale budget, signature preset rules, split parser
│   ├── tasks/                   # Room-backed WorkManager task orchestrator, atomic staging commits
│   ├── data/                    # Room DB (WAL + @Fts4), DataStore preferences, Keystore Vault & isolated Signature Preset storage
│   ├── engine-media/            # ML Kit Doc Scanner, bundled OCR v2, Barcode/QR, image filters, EXIF scrub
│   ├── engine-pdf/              # PdfRenderer/PdfDocument adapter, source-DPI detection, Rust SR upscale, RC4-128 & PDF/A-1b
│   └── engine-native/           # 16 KB ELF-aligned Rust native kernel bridge (libcleanscan_core.so)
├── native/cleanscan_core/       # Zero-dependency Rust crate (3-pass Document SR, Magic Color, SolidMask/Mosaic, JPEG scrub, SHA-256)
├── docs/assets/                 # App icons, 3D Android icon, animated hero/dividers, real screenshots & demo.gif
└── AGENTS.md / RULES.md / DESIGN_SYSTEM.md / ARCHITECTURE.md / DECISIONS.md / PROJECT_STATUS.md
```

</details>

---

## 🔧 Build Locally

**Prerequisites:** JDK 17+, Android SDK (`compileSdk 37` / Android 17, Build-Tools `37.0.0`), Gradle wrapper. Debug builds use the `com.arijeet.cleanscan.beta` (`CleanScan Beta`) application ID so they install side-by-side with release builds.

```powershell
# Run all JVM unit tests & Android lint checks
./gradlew test lintDebug

# Audit merged manifests for zero INTERNET, CAMERA, and legacy storage permissions
./gradlew verifyZeroInternetPermission

# Verify 16 KB ELF alignment on packaged native .so libraries
./gradlew verify16KbAlignment

# Build debug APK
./gradlew :app:assembleDebug

# Build all 4 release ABI split APKs (universal, arm64-v8a, armeabi-v7a, x86_64)
./gradlew :app:assembleRelease

# Or build a single ABI release APK (e.g. arm64-v8a)
./gradlew :app:assembleRelease -PsingleAbi=arm64-v8a
```

---

## 👨‍💻 Developer

<table>
  <tr>
    <td>
      <b>Arijeet Das</b> · Kolkata, India<br />
      <a href="https://arijeetdas.in"><img src="https://img.shields.io/badge/Portfolio-arijeetdas.in-006A60?style=flat-square&logo=googlechrome&logoColor=white" alt="Portfolio" /></a>
      <a href="https://github.arijeet.in"><img src="https://img.shields.io/badge/GitHub-github.arijeet.in-181717?style=flat-square&logo=github&logoColor=white" alt="GitHub" /></a>
      <a href="https://linkedin.arijeet.in"><img src="https://img.shields.io/badge/LinkedIn-linkedin.arijeet.in-0A66C2?style=flat-square&logo=linkedin&logoColor=white" alt="LinkedIn" /></a>
      <a href="mailto:contact@arijeet.in"><img src="https://img.shields.io/badge/Email-contact@arijeet.in-D14836?style=flat-square&logo=gmail&logoColor=white" alt="Email" /></a>
    </td>
  </tr>
</table>

---

## 🤝 Forking & Contributing

1. **Fork** the repository at [`https://github.com/arijeetdas/CleanScan`](https://github.com/arijeetdas/CleanScan).
2. **Clone** your fork: `git clone https://github.com/<your-username>/CleanScan.git`
3. **Add `upstream`:** `git remote add upstream https://github.com/arijeetdas/CleanScan.git`
4. **Create a feature branch:** `git checkout -b feat/your-feature-name`
5. **Read the governance docs first:** [`AGENTS.md`](AGENTS.md), [`RULES.md`](RULES.md), [`DESIGN_SYSTEM.md`](DESIGN_SYSTEM.md), and [`PROJECT_STATUS.md`](PROJECT_STATUS.md).
6. **Verify before pushing:** `./gradlew test lintDebug verifyZeroInternetPermission`
7. **Commit with Conventional Commits** (e.g., `feat(pdf-studio): add live crop preview`), push, and open a Pull Request.

*Privacy Verification Note: Always verify release APKs independently using `aapt2 dump permissions` to confirm zero `INTERNET` and zero runtime permissions.*
