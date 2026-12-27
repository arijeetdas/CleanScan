# DESIGN_SYSTEM.md — CleanScan Living UI & Stitch Handoff Contract

> **Source of Truth:** Ingested from Stitch project **CleanScan UI Design System** (`projects/12810711684274881877`), exported in [`docs/design/stitch/DESIGN.md`](docs/design/stitch/DESIGN.md) and [`docs/design/stitch/SCREENS.md`](docs/design/stitch/SCREENS.md).  
> Implemented natively in Jetpack Compose inside `:core:designsystem` — **never** via WebViews or embedded HTML/CSS.

---

## 1. Color System (Monet Dynamic + Deep Mineral Teal Fallback)

### Dynamic Color & Theme Preferences (Persisted in DataStore)
1. **Theme Mode:** `System` | `Light` | `Dark`
2. **Monet Dynamic Color (API 31+):** Default `ON` (`dynamicLightColorScheme` / `dynamicDarkColorScheme`). On API 26–30, displays a graceful note that dynamic wallpaper color requires Android 12+.
3. **AMOLED True Black (Dark Mode only):** Default `OFF` (`#101413` neutral charcoal). When `ON`, overrides `background`, `surface`, and `surfaceContainerLowest` to `#000000`.

### Fallback Seed Palette (API 26–30 or Dynamic Color OFF)
Seed: Deep Mineral Teal `#006A60` · Secondary Slate `#4A635F` · Tertiary Amber-Bronze `#8C5000`.

| Token | Light | Dark |
| :--- | :--- | :--- |
| `primary` / `onPrimary` | `#005048` / `#FFFFFF` | `#84D5C8` / `#003732` |
| `primaryContainer` / `onPrimaryContainer` | `#006A60` / `#95E7DA` | `#006A60` / `#95E7DA` |
| `secondary` / `onSecondary` | `#4A635F` / `#FFFFFF` | `#B1CCC7` / `#1C3531` |
| `secondaryContainer` / `onSecondaryContainer` | `#CAE5E0` / `#4E6763` | `#354E4A` / `#A3BEB9` |
| `tertiary` / `onTertiary` | `#693B00` / `#FFFFFF` | `#FFB873` / `#4A2800` |
| `tertiaryContainer` / `onTertiaryContainer` | `#8B4F00` / `#FFCEA3` | `#8B4F00` / `#FFCEA3` |
| `background` / `surface` | `#F7FAF8` | `#101413` (`#000000` AMOLED) |
| `surfaceContainerLowest` → `Highest` | `#FFFFFF`, `#F1F4F2`, `#EBEFEC`, `#E5E9E7`, `#E0E3E1` | `#0B0F0E`, `#181C1B`, `#1C201F`, `#272B2A`, `#313634` |
| `onSurface` / `onSurfaceVariant` | `#181C1B` / `#3E4947` | `#E0E3E1` / `#BEC9C6` |
| `outline` / `outlineVariant` | `#6E7977` / `#BEC9C6` | `#889390` / `#3E4947` |

### Locked Semantic & Canvas Colors (`LocalCleanScanColors` — Independent of Monet)
| Semantic Role | Light | Dark | Usage |
| :--- | :--- | :--- | :--- |
| `verifiedPrivacy` / `container` | `#1B8755` / `#D1F2E1` (on: `#0B3D26`) | `#4ADE99` / `#0B3D26` (on: `#D1F2E1`) | `0 INTERNET Permission`, `0 hidden chars` badges |
| `caution` / `container` | `#B45309` / `#FEF3C7` (on: `#5C2800`) | `#FBBF24` / `#4A2500` (on: `#FEF3C7`) | Digitally signed PDF warning banners |
| `danger` / `container` | `#BA1A1A` / `#FFDAD6` (on: `#93000A`) | `#FFB4AB` / `#93000A` (on: `#FFDAD6`) | Irreversible delete, detected leak alerts |
| `pdfAccent` | `#C85A3F` | `#E8836B` | `CleanScan PDF` companion branding |
| `redactBlack` / `redactWhite` | `#000000` / `#FFFFFF` | `#000000` / `#FFFFFF` | Irreversible canvas masks (never tinted) |

---

## 2. Typography Scale

- **Display / Headlines / Titles / Labels:** Expressive geometric sans (Plus Jakarta Sans family / Compose `FontFamily.SansSerif` fallback until bundled `.ttf` fonts are added, with crisp tight tracking).
- **Body:** Clean legible sans (Be Vietnam Pro / system fallback, `>= 14sp`).
- **Telemetry / Proofs:** Monospace (`FontFamily.Monospace`) + `fontFeatureSettings = "tnum"` via `CleanScanTypography.tabularMetric`.

---

## 3. Shapes & Motion

- **Organic Shape Scale (`CleanScanShapes`):**
  - `extraSmall = 8dp`, `small = 12dp` (unselected chips/segments), `medium = 16dp` (thumbnails), `large = 24dp` (cards), `extraLarge = 28dp` (sheets/dialogs), `pill = CircleShape` (primary CTAs, floating toolbars, selected chips).
- **Motion Physics:**
  - Root `MaterialExpressiveTheme` (or `MaterialTheme` with `MotionScheme.expressive()` where available in resolved Material 3 version) providing spatial springs with subtle overshoot and damped effects springs.
  - **Reduced Motion Fallback:** `LocalReducedMotion` reads `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` and switches spring animations to fast damped crossfades (`100ms`, zero overshoot).

---

## 4. Adaptive Breakpoints & Onboarding UX Rules

- **`Compact` (`< 600dp`):** Bottom `NavigationBar`, horizontal detached `FloatingToolbar`, 2-column scan grid, modal bottom sheets, `16dp` page margins.
- **`Medium` (`600dp–839dp`):** Left `NavigationRail`, centered max-width containers (`600dp`), 2–3 column grids.
- **`Expanded` (`>= 840dp`):** Persistent `NavigationRail`, two-pane List-Detail on Welcome/Permissions/Home Library, three-pane Supporting Layout (thumbnail rail + canvas + vertical toolbar + inspector) on Redactor & PDF Studio, hardware keyboard shortcuts (`Ctrl+Z`, `Ctrl+Y`, `Ctrl+F`, Arrows, `Esc`).
- **Welcome → Permissions → Home:**
  - Welcome: animated hero, `CleanScan` title, centered tagline, `0 INTERNET Permission` badge, 3-card swipeable carousel, `Get Started` pill CTA.
  - Permissions: `Step 2 of 2`, optional Notifications (API 33+), optional Biometric Vault, `CleanScan PDF` dual-launcher toggle, Zero-Permission Privacy Proof card, pinned `Continue to Home` + `Skip optional` (never blocks).
  - External `ACTION_VIEW` PDF intents bypass onboarding completely.
