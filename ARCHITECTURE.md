# ARCHITECTURE.md — CleanScan Technical Blueprint

## 1. Multi-Module Dependency Graph

```mermaid
flowchart TD
    APP[":app (DI, Manifest, Dual Activities)"]
    ONB[":feature:onboarding"]
    SCAN[":feature:scanner"]
    PDFUI[":feature:pdf-studio"]
    DS[":core:designsystem"]
    DOM[":core:domain (Pure Kotlin JVM)"]
    TASK[":core:tasks (WorkManager + Staging)"]
    DATA[":core:data (Room WAL + FTS4 + DataStore)"]
    MEDIA[":core:engine-media (ML Kit + Kotlin Image)"]
    PDFENG[":core:engine-pdf (PdfRenderer + Vector PDF)"]
    RUST[":core:engine-native (Phase 2 Rust + UniFFI)"]

    APP --> ONB & SCAN & PDFUI & TASK & DATA & MEDIA & PDFENG
    APP -. "Phase 2 @Binds swap" .-> RUST
    ONB & SCAN & PDFUI --> DS & DOM & TASK
    TASK --> DOM & DATA
    DATA --> DOM
    MEDIA --> DOM
    PDFENG --> DOM
    RUST --> DOM
```

## 2. Unidirectional Data Flow (UDF)

```mermaid
flowchart LR
    UI["Compose UI (Compact / Medium / Expanded)"] -- "User Intent" --> VM["ViewModel"]
    VM -- "Enqueue TaskSpec / Query" --> UC["Domain UseCase / TaskOrchestrator"]
    UC --> ENG["Engine / Repository"]
    ENG -- "Flow<State>" --> VM
    VM -- "StateFlow<UiState>" --> UI
```

## 3. Dual-Host Activities, `<activity-alias>`, & Room WAL Concurrency

```mermaid
flowchart TD
    L1[".LauncherScanner (CleanScan)"] --> A1["ScannerActivity\ntaskAffinity: .scanner\nlaunchMode: singleTop"]
    L2[".LauncherPdfStudio (CleanScan PDF)"] --> A2["PdfStudioActivity\ntaskAffinity: .pdfstudio\ndocumentLaunchMode: intoExisting"]
    EXT["External ACTION_VIEW / ACTION_SEND PDF"] -- "Bypasses Onboarding" --> A2
    A1 --> DB["Singleton Room DB\n(JournalMode.WRITE_AHEAD_LOGGING)"]
    A2 --> DB
    WM["WorkManager (:core:tasks)"] --> DB
```

## 4. Room Database Schema & `@Fts4` Search

```mermaid
erDiagram
    DOCUMENTS ||--o{ DOCUMENT_PAGES : contains
    DOCUMENTS ||--o| DOCUMENT_OCR_FTS : indexed_by
    DOCUMENTS {
        string id PK
        string title
        string doc_type
        string folder
        string file_path
        long size_bytes
        int page_count
        boolean is_vault_locked
        boolean is_digitally_signed
        long created_at
        long updated_at
    }
    DOCUMENT_PAGES {
        string id PK
        string document_id FK
        int page_index
        string source_path
        string recipe_json
        string ocr_text
    }
    DOCUMENT_OCR_FTS {
        string document_id
        string title
        string ocr_text
    }
    TASKS {
        string task_id PK
        string task_type
        string payload_json
        string status
        int progress
        string current_step_label
        int attempt_count
        string error_code
        string error_message
        string output_document_id
        string staging_path
        long created_at
        long updated_at
    }
```

## 5. `:core:tasks` State Machine & Atomic Staging Commit

```mermaid
stateDiagram-v2
    [*] --> QUEUED : taskOrchestrator.enqueue(spec)
    QUEUED --> RUNNING : WorkManager picks up + ForegroundInfo
    RUNNING --> RUNNING : Page-by-page write to cacheDir/staging/<taskId>/
    RUNNING --> SUCCEEDED : Verify bytes + magic header + page count -> Atomic move -> Delete staging
    RUNNING --> FAILED : Unrecoverable error -> Cleanup staging
    QUEUED --> CANCELLED : User cancel
    RUNNING --> CANCELLED : Cooperative per-page cancel -> Cleanup staging
```

## 6. Normalized `0f..1f` Redaction Coordinate Math

All redaction rectangles are stored as resolution-independent normalized fractions `NormalizedRect(left, top, right, bottom)` in `[0f, 1f]`.

- **Viewport / Zoomed Tile → Document Space:**
  Given page rendered size $(W_p, H_p)$, zoom scale $s$, and pan offset $(t_x, t_y)$, a screen touch point $(x_s, y_s)$ maps to:
  $$x_n = \text{clamp}\left(\frac{x_s - t_x}{W_p \cdot s}, 0, 1\right), \quad y_n = \text{clamp}\left(\frac{y_s - t_y}{H_p \cdot s}, 0, 1\right)$$
- **Document Space → Export Bitmap Space:**
  When baking onto an export bitmap of dimensions $(W_e, H_e)$ (e.g., 300 DPI or 48 MP source), pixel coordinates are computed as:
  $$L = \lfloor x_1 \cdot W_e \rfloor,\; T = \lfloor y_1 \cdot H_e \rfloor,\; R = \lceil x_2 \cdot W_e \rceil,\; B = \lceil y_2 \cdot H_e \rceil$$
  This guarantees pixel-exact alignment across screen preview, tiled `PdfRenderer` zoom, and full-resolution export.

## 7. Kotlin-First → Rust (`cargo-ndk` + `UniFFI`) Swap Seam

Both `KotlinImageEngine` / `KotlinRedactionEngine` (`:core:engine-media`) and the Phase 2 `RustImageEngine` / `RustRedactionEngine` (`:core:engine-native`) implement the exact same `:core:domain` interfaces. Switching engines requires changing a single `@Binds` declaration in `:app`.
