# Application Architecture

## 1. Architectural direction

Build one integrated Android application with independently testable feature modules and shared local services. The first implementation remains a native Java application with XML layouts. Native or cross-language engines may be evaluated where they materially improve format compatibility, but their integration and licence costs must be recorded.

The architecture must not assume that one library can handle every document format or operation.

## 2. Proposed layers

### Presentation layer
- Home/workspace and configurable navigation.
- Word, spreadsheet, presentation, PDF, scanner, file manager, image, conversion, vault, and settings screens.
- Shared design resources, accessibility helpers, and reusable editing controls.
- Feature visibility preferences affect navigation only; they do not uninstall modules.

### Application/use-case layer
- Open, create, edit, save, export, import, share, scan, convert, protect, recover, and search workflows.
- Coordinates long-running work, progress, cancellation, and error presentation.
- Enforces safe-save and source-preservation rules.

### Domain layer
- Document, page, slide, worksheet, cell, image, archive, file, conversion-job, scan-job, and vault models.
- Capability descriptions distinguish view, edit, save, and convert operations.
- Format support is represented explicitly instead of inferred from filename extensions.

### Infrastructure/adapters
- Office document engine adapter.
- PDF rendering and processing adapters.
- OCR and handwriting-recognition adapters.
- Camera and image-processing adapters.
- Archive and media adapters.
- Android Storage Access Framework adapter.
- Local database, encrypted storage, and preferences adapters.

## 3. Shared services

| Service | Responsibility |
|---|---|
| File Access | SAF/content URI access, metadata, permissions, safe writes |
| Format Detection | Inspect content and file signatures; do not trust extension alone |
| Rendering | Display pages, office layouts, slides, images, and previews |
| Conversion | Validate inputs and route to local format-specific processors |
| Image Processing | Decode, resize, crop, rotate, deskew, perspective correction, compression |
| Text Extraction | OCR, text extraction, structure reconstruction, confidence reporting |
| Storage | Recent items, favourites, recovery records, settings, local indexes |
| Search | Search names and supported document text locally |
| Security | Vault encryption, key handling, app lock, protected temporary files |
| Background Work | Queue, progress, cancellation, retry-safe operations |
| Diagnostics | Local error records and exportable diagnostics without uploading user documents |

## 4. File safety rules

1. Never modify a user source file in place while an operation is still running.
2. Write to a temporary destination first.
3. Validate that the output can be reopened or parsed before replacing an existing destination.
4. Preserve the original when conversion or save validation fails.
5. Ask before overwriting an existing file.
6. Keep recoverable working copies for autosave and crash recovery.
7. Treat external documents and archives as untrusted input.
8. Do not log document contents, passwords, vault keys, or sensitive file paths.

## 5. Capability model

Every format adapter must report capabilities independently:
- VIEW
- CREATE
- EDIT
- SAVE
- CONVERT
- TEXT_EXTRACT
- PRINT

A feature is exposed in the UI only when the active adapter supports that operation. A capability matrix and tests must accompany each adapter.

## 6. Scanner pipeline

The notebook-spread scanner is a distinct workflow:

1. Capture a high-resolution image.
2. Assess blur, exposure, glare, and framing.
3. Detect the notebook spread and central gutter.
4. Detect left and right page boundaries independently.
5. Split the spread into two page images.
6. Correct perspective, curvature as far as possible, rotation, shadows, and background.
7. Determine reading order and allow user correction.
8. Run printed OCR and/or camera-image handwriting recognition.
9. Reconstruct paragraphs, headings, lists, and tables where supported.
10. Show uncertain words and allow manual correction.
11. Export ordinary typed text and optionally retain the original scan.

Digital-ink recognition from touchscreen strokes is a separate feature and is not a substitute for camera-image handwriting recognition.

## 7. Implementation sequence

1. Repository and build foundation.
2. Navigation, settings foundation, theme resources, and shared UI components.
3. SAF file access, file metadata, safe writes, and file manager.
4. Dependency proofs of concept and capability matrix.
5. PDF reader and page workspace.
6. Office engine proof of concept, followed by Word, spreadsheet, and presentation editing.
7. Conversion adapters and image-to-PDF.
8. Scanner pipeline, printed OCR, and offline handwriting recognition evaluation.
9. Vault, recovery, search, archives, and additional formats.
10. Accessibility, performance, compatibility, security, and release hardening.

This order may be adjusted when proof-of-concept results justify it, but no approved requirement may be silently removed.

## 8. Build constraints

- Java source and native XML layouts are the baseline.
- Use a stable, pinned Android Gradle Plugin and Gradle version.
- Keep dependencies explicit and version-pinned.
- No runtime network dependency for core features.
- Build-time dependency downloads are allowed.
- Keep release signing keys and passwords out of the repository.
