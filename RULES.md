# RULES.md — Strict Engineering & Anti-Drift Rules

All contributors and AI agents must obey these rules without exception.

---

## 1. Module Dependency Matrix

Dependencies flow strictly **inward**:

- `:app` → all `:feature:*` and `:core:*` modules (wiring & DI only).
- `:feature:*` → `:core:designsystem`, `:core:domain`, `:core:tasks` (orchestration interfaces/observables).
  - **HARD BAN:** `:feature:*` modules MUST NEVER import Room DAOs/entities, `PdfRenderer`, ML Kit, `BitmapFactory` heavy decoders, or Rust JNI/UniFFI bindings directly.
- `:core:designsystem` → Compose / Material 3 / Material 3 Adaptive only (zero domain/data/engine imports).
- `:core:domain` → Kotlin stdlib + Coroutines + Serialization only.
  - **HARD BAN:** Zero `android.*`, `androidx.*`, or JNI imports in `:core:domain`.
- `:core:tasks` → `:core:domain`, `:core:data`, WorkManager.
- `:core:data` → `:core:domain`, Room, DataStore, Android Keystore / Biometric metadata.
- `:core:engine-media`, `:core:engine-pdf`, `:core:engine-native` → `:core:domain` (implement domain interfaces; swapped via Hilt `@Binds` in `:app`).

---

## 2. Material 3 Expressive, Monet & Adaptive UI Rules

- **No Hardcoded UI Hex Colors:** All UI surfaces, text, borders, and containers must read from `MaterialTheme.colorScheme` or `CleanScanExtendedColors` (`LocalCleanScanColors`). Hardcoded hex literals are permitted **only** inside `:core:designsystem` token definitions and canvas redaction mask swatches (`#000000`, `#FFFFFF`, user-selected swatch).
- **Locked Semantic Colors:** Verified privacy (`#1B8755`), digitally signed caution (`#B45309`), danger crimson (`#BA1A1A`), and redaction canvas masks must **never** be tinted by Monet dynamic color.
- **Reduced Motion:** Read system `ANIMATOR_DURATION_SCALE` (or accessibility reduced-motion setting) and degrade spring overshoots to fast damped crossfades when reduced motion is enabled.
- **Touch Targets:** Every interactive control must maintain at least `48dp × 48dp` hit area.
- **Edge-to-Edge:** Call `enableEdgeToEdge()` in every `Activity` and respect `WindowInsets` (`statusBars`, `navigationBars`, `displayCutout`, `ime`).
- **Tabular Numerals:** Apply `fontFeatureSettings = "tnum"` on every live counter, KB estimator, hidden-char count, page indicator, and progress percentage.
- **Adaptive Breakpoints:** Support `Compact` (`< 600dp`), `Medium` (`600dp–839dp`), and `Expanded` (`>= 840dp`) cleanly; never stretch body text edge-to-edge across 1280dp tablets.

---

## 3. Banned Practices

1. **NO Gaussian blur for redaction** — reversible via deconvolution; use `SolidMask` or heavy `Mosaic` only.
2. **NO overwriting source files in place** — always write to `cacheDir/staging/<taskId>/` and commit atomically to a copy or verified destination.
3. **NO raw `Bitmap`s** in Room, WorkManager `Data`, `Bundle`, or `SavedStateHandle`.
4. **NO `Double`/`Float` for exact byte sizes or byte offsets** — use `Long`. (Use `Float` only for normalized `0f..1f` geometry coordinates.)
5. **NO blocking external `ACTION_VIEW` / `ACTION_EDIT` / `ACTION_SEND` PDF intents on onboarding** — route straight into `PdfStudioActivity`.
6. **NO nagging or trapping users who deny optional permissions** — `Continue to Home` must always work.
7. **NO hardcoding `4096` page size** in native/Rust code (16 KB ELF alignment required).
8. **NO committing secrets, keystores, or API keys** to git.
9. **NO `TODO` stubs silently marked complete** in `PROJECT_STATUS.md`.

---

## 4. Memory & OOM Safety Rules

- Decode large images (12 MP–48 MP) with `BitmapFactory.Options.inJustDecodeBounds = true` followed by power-of-two `inSampleSize`.
- Render zoomed PDFs via tiled `PdfRenderer` regions backed by a bounded `LruCache` (never allocate full-page 4× bitmaps).
- Process multi-page PDF exports/compressions **strictly page-by-page** in a streaming pipeline, recycling intermediate bitmaps promptly.

---

## 5. Definition of Done

A milestone or PR is **Done** only when:
1. All affected modules compile cleanly (`./gradlew test :app:assembleDebug`).
2. All JVM unit tests pass.
3. `./gradlew verifyZeroInternetPermission` passes (zero `INTERNET`, `CAMERA`, `MANAGE_EXTERNAL_STORAGE`).
4. `PROJECT_STATUS.md` and `CHANGELOG.md` (and `DECISIONS.md` if applicable) are updated accurately.
