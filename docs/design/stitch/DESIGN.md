---
name: "CleanScan — Material 3 Expressive"
description: "Offline-first Material 3 Expressive design system for CleanScan and CleanScan PDF, balancing Swiss precision with warm human craft."
source_stitch_project: "projects/12810711684274881877"
source_design_system: "assets/canvas_node_node_8232474338554359555"
---

# CleanScan — Material 3 Expressive Design System (Stitch Export)

Exported from Google Stitch project **CleanScan UI Design System** (`projects/12810711684274881877`).

## Overview

CleanScan and its companion launcher view CleanScan PDF embody a **Material 3 Expressive** visual language: confident, calm, tactile, and unmistakably modern. The aesthetic pairs **Swiss precision**—crisp whitespace, tabular metrics, and disciplined typographic hierarchy—with **warm human craft**, expressed through organic morphing shapes, tonal surface layering, and detached floating toolbars.

## Colors

- **Fallback Seed:** Deep Mineral Teal (`#006A60`) with Cool Slate Blue-Grey (`#4A635F`) secondary and Warm Signal Amber-Bronze (`#8C5000`) tertiary.
- **Monet Dynamic Color:** Default ON on Android 12+ (API 31+).
- **Locked Semantic Status Colors (never tinted by Monet):**
  - `verified-privacy`: `#1B8755` / `on-verified-privacy`: `#FFFFFF` / `verified-privacy-container`: `#D1F2E1` / `on-verified-privacy-container`: `#0B3D26`
  - `caution`: `#B45309` / `on-caution`: `#FFFFFF` / `caution-container`: `#FEF3C7` / `on-caution-container`: `#5C2800`
  - `pdf-accent`: `#C85A3F` / `on-pdf-accent`: `#101010`
  - `redact-black`: `#000000` / `redact-white`: `#FFFFFF`
- **Light Surface & Brand Tokens:**
  - `primary`: `#005048`, `on-primary`: `#FFFFFF`, `primary-container`: `#006A60`, `on-primary-container`: `#95E7DA`
  - `secondary`: `#4A635F`, `on-secondary`: `#FFFFFF`, `secondary-container`: `#CAE5E0`, `on-secondary-container`: `#4E6763`
  - `tertiary`: `#693B00`, `on-tertiary`: `#FFFFFF`, `tertiary-container`: `#8B4F00`, `on-tertiary-container`: `#FFCEA3`
  - `error`: `#BA1A1A`, `on-error`: `#FFFFFF`, `error-container`: `#FFDAD6`, `on-error-container`: `#93000A`
  - `background`/`surface`: `#F7FAF8`, `on-surface`: `#181C1B`, `surface-variant`: `#DAE5E2`, `on-surface-variant`: `#3E4947`
  - `surface-container-lowest`: `#FFFFFF`, `low`: `#F1F4F2`, `default`: `#EBEFEC`, `high`: `#E5E9E7`, `highest`: `#E0E3E1`
  - `outline`: `#6E7977`, `outline-variant`: `#BEC9C6`, `inverse-surface`: `#2D3130`, `inverse-on-surface`: `#EEF1EF`, `inverse-primary`: `#84D5C8`
- **Dark Surface & Brand Tokens:**
  - `primary`: `#84D5C8`, `on-primary`: `#003732`, `primary-container`: `#006A60`, `on-primary-container`: `#95E7DA`
  - `secondary`: `#B1CCC7`, `on-secondary`: `#1C3531`, `secondary-container`: `#354E4A`, `on-secondary-container`: `#A3BEB9`
  - `tertiary`: `#FFB873`, `on-tertiary`: `#4A2800`, `tertiary-container`: `#8B4F00`, `on-tertiary-container`: `#FFCEA3`
  - `error`: `#FFB4AB`, `on-error`: `#690005`, `error-container`: `#93000A`, `on-error-container`: `#FFDAD6`
  - `background`/`surface`: `#101413` (AMOLED override: `#000000`), `on-surface`: `#E0E3E1`, `surface-variant`: `#3E4947`, `on-surface-variant`: `#BEC9C6`
  - `surface-container-lowest`: `#0B0F0E`, `low`: `#181C1B`, `default`: `#1C201F`, `high`: `#272B2A`, `highest`: `#313634`
  - `outline`: `#889390`, `outline-variant`: `#3E4947`, `inverse-surface`: `#E0E3E1`, `inverse-on-surface`: `#2D3130`, `inverse-primary`: `#016A60`

## Typography

- **Display & Headlines:** Plus Jakarta Sans (Bold 700 / SemiBold 600)
- **Body Copy:** Be Vietnam Pro (Regular 400)
- **Technical Metadata & Telemetry:** Fragment Mono (Regular 400) + `tnum` tabular numerals

## Spacing, Shapes & Motion

- **Spacing:** `4dp`, `8dp`, `12dp`, `16dp`, `24dp`, `32dp`; mobile page margin `16dp`, tablet margin `24dp`; min touch target `48dp × 48dp`.
- **Shapes:** `sm = 8dp`, `md = 12dp`, `lg = 16dp`, `xl = 24dp`, `2xl = 28dp`, `full = 9999dp` (pill).
- **Motion:** Material 3 Expressive springs (`MotionScheme.expressive()`) with reduced-motion fallback.
