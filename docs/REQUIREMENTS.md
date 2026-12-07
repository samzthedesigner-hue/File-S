# Product Requirements Register

This register is the scope-control reference for development. Requirements are not removed merely because implementation is difficult. Any proposed change must be documented and agreed before the scope is altered.

## 1. Office documents

### Word processor
- Create, open, read, edit, format, save, and export DOC, DOCX, ODT, RTF, and TXT.
- Support fonts, paragraphs, headings, styles, tables, images, headers, footers, page numbers, margins, page orientation, lists, find/replace, spellcheck, word count, and templates.
- Export to PDF and other supported formats.
- Preserve document structure and formatting as far as the chosen format engines allow.

### Spreadsheet editor
- Create, open, read, edit, save, and export XLS, XLSX, CSV, and ODS.
- Support multiple worksheets, rows, columns, cells, formatting, formulas, common functions, sorting, filtering, tables, charts, conditional formatting, merged cells, data validation, freeze panes, and import/export.
- Formula dependencies and recalculation must be tested.
- Investigate named ranges and pivot-table support; do not advertise unsupported functionality.

### Presentation editor
- Create, open, read, edit, save, and export PPT, PPTX, and ODP.
- Support slides, text formatting, images, shapes, tables, charts, backgrounds, layouts, slide reordering, presentation mode, and PDF export.
- Animations and transitions may be phased later, but must remain recorded as future scope rather than silently disappearing.

## 2. PDF workspace and toolkit
- Read, zoom, navigate, search, bookmark, and print PDFs.
- Highlight, annotate, add comments, place signatures, fill forms, and support form creation where feasible.
- Rotate, extract, split, merge, compress, password-protect, and manipulate pages.
- Provide page thumbnails and a visual workspace for inserting, deleting, replacing, reordering, and previewing pages.
- Distinguish deleting a page from removing an embedded image or other page object.
- Add images to existing PDFs as new pages or as placed objects that can be positioned, resized, cropped, and rotated.
- Merge multiple PDFs with page selection, exclusion, ordering, preview, and output renaming.
- Support watermarks, page numbering, metadata editing, bookmarks, and selected-page printing.
- Investigate digital-signature verification, form authoring, document comparison, and secure redaction.
- Redaction must remove underlying content where possible; drawing a black rectangle over text is not secure redaction.
- Password removal is only for documents the user is authorised to modify and can legitimately unlock.

## 3. File management
- Browse internal and user-authorised external storage through Android's Storage Access Framework.
- Create folders; rename, copy, cut, paste, move, delete, search, sort, inspect details, and share files.
- Support sorting by name, size, date, and type.
- Include recent files, favourites, categories, hidden-file visibility, duplicate detection, and storage analysis.
- Include recycle-bin/recovery safeguards where storage permissions and platform rules allow.
- Create and extract ZIP archives; investigate TAR, GZIP, and 7Z.
- Open files received from other Android apps and allow this app to be selected as an opener for supported types.

## 4. Scanner and OCR
- Capture physical documents with the camera.
- Detect page boundaries, correct perspective and rotation, reduce shadows, clean backgrounds, sharpen, and process multiple pages.
- Support a single capture of an open notebook spread containing writing on both visible pages.
- Detect and separate the visible left and right pages from that capture, correct each page independently, and process the pages in the correct reading order.
- Extract printed and handwritten writing into ordinary typed text. Do not imitate or reproduce the writer's handwriting style.
- Preserve wording and meaning. Reconstruct paragraphs, headings, lists, and tables where recognition allows.
- Flag uncertain recognition for user correction; do not silently invent missing words.
- Offer both original scanned-image preservation and editable typed-text output.
- Export extracted content to PDF, DOCX, TXT, RTF, HTML, and the app's notes area; evaluate spreadsheet exports for tabular material.
- Evaluate offline handwriting recognition separately from printed OCR. Digital-ink recognition from touchscreen strokes is not equivalent to OCR of handwriting in camera photographs.

## 5. Images
- View, organise, process, edit, and convert JPG/JPEG, PNG, WEBP, BMP, TIFF, and GIF where supported.
- Convert multiple selected images to PDF.
- Allow image ordering, rotation, cropping, page orientation, page size (including A4, A3, and Letter), margins, and output quality.
- Do not impose an arbitrary image-count limit by default. Use memory-aware batching. If testing proves a cap necessary, make it configurable and initially keep it within the previously discussed 20–25 images per PDF ceiling unless a different limit is agreed.

## 6. Conversion
- Use a shared conversion engine with format detection, validation, local processing adapters, batch handling, progress, output selection, and actionable errors.
- Evaluate at least these routes: DOCX to PDF/TXT/RTF/ODT; PDF to images/TXT and best-effort DOCX; XLSX to PDF/CSV; CSV to XLSX; PPTX to PDF; images to PDF; TXT to DOCX/PDF; HTML to PDF/TXT; scanned notes to DOCX/TXT/PDF; and supported OOXML/OpenDocument conversions.
- Distinguish viewing, editing, and conversion support for every format.
- Clearly disclose where reconstruction or formatting fidelity is approximate.

## 7. Additional file types
Evaluate suitable offline viewing, management, and conversion for EPUB; HTML and MHTML; JSON, XML, and YAML; SVG; MP3, WAV, AAC, and FLAC; MP4, MKV, AVI, and MOV; and supported archive formats.
Full editing is not implied for every additional type.

## 8. Settings and accessibility
- Light, dark, system, and configurable accent themes.
- Configurable home-screen sections and navigation.
- Feature-visibility switches for PDF tools, scanner, conversion, recent files, favourites, storage analysis, templates, and archive manager.
- Hiding a feature must not uninstall it or make it permanently inaccessible; it remains reachable through the app menu or settings.
- Settings for PDF defaults, scanner quality and detection, conversion defaults, file sorting and display, document fonts and page layout, security, cache/storage, accessibility, text size, and notifications.
- Screen-reader support, accessible labels, clear focus order, keyboard navigation where supported, and understandable error messages.

## 9. Security and data integrity
- Local encrypted private vault and app lock.
- Protect password-protected documents and handle untrusted files safely.
- Safe-save and backup strategies to prevent source-file loss.
- Autosave, crash recovery, undo/redo, and recoverable document versions.
- Export and restore app settings where feasible.
- Secure deletion only where the underlying storage and platform make it meaningful.
- Do not require an account, cloud storage, remote database, or network service for core functionality.

## 10. Platform, performance, and delivery
- Native Android application using Java and XML layouts, built with Gradle.
- Establish and document minimum Android API level after dependency and device compatibility review.
- Support phones and tablets, portrait and landscape, external keyboards and mouse input where supported.
- Handle large documents and image batches without avoidable memory exhaustion.
- Use background work for long-running conversions and OCR, with progress and cancellation where safe.
- Test offline operation with network access disabled.
- Use GitHub Actions for build and test automation, APK artifacts, and tagged GitHub Releases.
- Release signing credentials must be supplied and stored as GitHub secrets by the repository owner; never commit keystores or passwords.

## 11. Cross-cutting quality gates
For each advertised format and operation, record:
- Input format and representative test fixture.
- Whether viewing, editing, saving, and conversion are supported.
- Formatting and content preservation results.
- Error handling for corrupt, malformed, encrypted, and unusually large files.
- Offline behaviour.
- Device/API compatibility.
- Dependency licence and required notices.

A build passing is not proof that every product feature works. Each module requires functional tests and representative device testing.
