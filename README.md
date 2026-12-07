# Offline Office Suite and File Toolkit

An Android-first, fully offline application combining office-document creation and editing, PDF tools, file management, scanning, OCR, image processing, and file conversion.

## Development direction

- **Platform:** Android
- **Language:** Java
- **UI:** Native Android XML layouts
- **Build:** Gradle
- **Runtime:** Core features must work without an internet connection or a user account.
- **Delivery:** Automated CI builds and downloadable APK releases through GitHub Actions and GitHub Releases.

## Product scope

The application is intended to include:

1. **Word processing** — create, view, edit, format, save, and export DOC, DOCX, ODT, RTF, and TXT documents.
2. **Spreadsheets** — create and edit XLS, XLSX, CSV, and ODS files, including worksheets, formulas, formatting, sorting, filtering, and charts.
3. **Presentations** — create and edit PPT, PPTX, and ODP presentations, including slides, layouts, text, images, shapes, tables, and charts.
4. **PDF workspace** — read, search, annotate, sign, fill forms, rearrange pages, merge, split, extract, rotate, compress, protect, redact, and export PDFs.
5. **File manager** — browse and manage accessible device storage, folders, files, archives, favourites, and recent items.
6. **Scanner and OCR** — scan documents and open notebook spreads, separate visible left and right pages, correct perspective, and extract printed or handwritten content into ordinary editable typed text.
7. **Image tools** — view, organise, edit, process, convert, and combine images into PDFs.
8. **Conversion engine** — route supported file conversions through local processing components with clear compatibility and error reporting.
9. **Other formats** — provide appropriate viewing, management, and conversion support for e-books, web documents, structured data, vector graphics, audio, video, and archives where feasible.
10. **Security and privacy** — local private vault, app lock, protected files, recovery safeguards, and offline-first data handling.
11. **Customisation and accessibility** — configurable home screen, themes, feature visibility, display settings, accessible controls, and user preferences.

## Engineering principles

- Do not claim a format is supported merely because the app can identify or list it. Viewing, editing, saving, and conversion capabilities must be tested separately.
- Preserve source files during editing and conversion. Use safe-save strategies and protect against accidental overwrites and data loss.
- Be explicit about format fidelity. Some conversions, especially PDF-to-editable-office-document reconstruction, cannot guarantee exact layout preservation.
- Do not silently discard difficult requirements. Record technical constraints, investigate alternatives, and document any agreed implementation trade-offs.
- Keep modules independently testable while sharing common file access, rendering, conversion, image processing, text extraction, storage, search, security, and background-task services.
- Evaluate every dependency, bundled model, and font for Android compatibility, offline behaviour, maintenance, size, and licence obligations before adoption.
- Optimise for real Android phones, including devices with limited memory and storage.

## Current status

Repository foundation started. Technical feasibility research, architecture, dependency selection, implementation, automated testing, and release configuration are to be completed progressively.

No application module should be described as complete until it has been implemented and tested on representative files and devices.
