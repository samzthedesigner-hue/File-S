# Technical Feasibility Research — Initial Findings

**Status:** Preliminary research only. No third-party dependency is approved for production use yet.

The objective is to choose components that can run locally on Android, are maintainable, have acceptable APK/storage costs, and have licences compatible with the intended distribution model.

## 1. Word, spreadsheet, and presentation editing

### Candidate: LibreOffice technology through Collabora's Android work
- Collabora Office for Android is based on LibreOffice technology and advertises reading and saving ODF, OOXML, and legacy Microsoft Office formats.
- Its published Android format list includes ODT/ODS/ODP, DOCX/XLSX/PPTX, and legacy DOC/XLS/PPT.
- This is significant evidence that a mature office engine can run on Android; it is more promising for broad document fidelity than attempting to implement every office format from scratch.
- The Android application and related LibreOffice technology have a mixed open-source licensing landscape, including MPL 2.0 and other licences. Every source component, native library, asset, and integration boundary must be audited.
- Research still required: whether the relevant Android engine can be integrated as a reusable embeddable component in this application's architecture; build complexity; native ABI coverage; APK size; rendering/UI integration; accessibility; offline operation; and exact redistribution obligations.

### Candidate: Apache POI
- Apache POI is a pure-Java project for Microsoft OLE2 and Office Open XML formats.
- Its releases are under Apache License 2.0, subject to applicable notices and any component-specific terms.
- It may be useful for structured file inspection, metadata, selective editing, extraction, and conversion support.
- It is not, by itself, a complete office application UI or a full visual layout/rendering engine. A POI-based spreadsheet or document editor would still need substantial rendering, editing, formula, layout, and compatibility work.
- Android compatibility, dependency footprint, memory use, and current-version support must be tested before adoption.

### Initial conclusion
Do not commit to building three complete office-format engines independently until the LibreOffice/Collabora integration path has been investigated. A mature engine may be the most realistic route to broad DOC/DOCX, XLS/XLSX, and PPT/PPTX support, but licensing and integration costs are material. Apache POI remains a possible specialised component, not an assumed complete solution.

## 2. PDF processing

### Candidate: PdfBox-Android
- PdfBox-Android is an Android port of Apache PDFBox and is published under Apache License 2.0, with third-party notices and components requiring review.
- It is a candidate for PDF creation, modification, metadata, text extraction, and document operations.
- It must be evaluated against the exact requirements: rendering performance, annotations, form handling, signatures, page manipulation, encryption, compression, redaction, and compatibility with modern PDF features.
- A PDF processing library does not automatically provide a high-performance reader UI or a complete visual page workspace. Those remain application responsibilities or require a separate renderer/viewer component.

### Initial conclusion
Keep PDF processing behind an internal adapter interface. Select the final renderer and processor only after a feature-by-feature proof of concept and licence review.

## 3. Printed OCR and handwritten text recognition

### Candidate: Google ML Kit Text Recognition
- ML Kit text recognition processes text in images on-device.
- The Android documentation offers bundled model dependencies and Google Play Services-delivered models. A strictly offline, first-launch-ready application should favour bundled model resources if this engine is selected; dynamically downloaded models are not acceptable as a hidden requirement for core offline use.
- Bundled recognition increases application size. Model/script coverage and actual recognition quality must be tested with the languages and document conditions the app intends to support.
- Camera image quality, focus, resolution, lighting, and preprocessing materially affect recognition.

### Important distinction: Digital Ink Recognition is not camera handwriting OCR
- ML Kit Digital Ink Recognition recognises stroke data captured from a touchscreen or stylus.
- Google's documentation explicitly distinguishes this from reading text in camera images, for which Text Recognition is the relevant API.
- Therefore Digital Ink Recognition cannot be treated as the solution to the open-notebook photograph requirement.
- The available documentation establishes offline digital-ink recognition, but does not establish that ordinary image OCR will reliably transcribe arbitrary handwritten notebook photographs.

### Initial conclusion
Printed OCR has a plausible on-device route. Offline handwriting recognition from camera photographs remains a separate high-risk research item. Evaluate dedicated offline handwriting-text-recognition models and engines, including their language coverage, model size, CPU performance, licence, and real-world accuracy. The two-page notebook pipeline must be tested end-to-end: spread detection, left/right segmentation, perspective correction, page ordering, image HTR, uncertainty display, and editable typed-text export.

## 4. Camera and document scanning
- The scanner should be designed as a pipeline rather than a single OCR call: capture, image-quality checks, spread/page boundary detection, page separation, perspective correction, illumination/shadow correction, deskew, OCR/HTR, structure reconstruction, review, and export.
- The open-notebook requirement needs a dedicated spread detector and two independent page transforms. A conventional single-page scanner is not sufficient evidence that this requirement is met.
- Candidate camera and image-processing libraries remain under review. No scanner dependency is approved yet.

## 5. Storage and Android integration
- Android's Storage Access Framework should be the default route for user-selected documents and folders, avoiding broad storage access where possible.
- The application should use content URIs and persistable permissions correctly rather than assuming every document is a normal filesystem path.
- File operations should be transactional where possible, with temporary output and replacement only after validation.
- Android version and target SDK decisions are pending the dependency and device compatibility matrix.

## 6. Mandatory dependency review record
Before a dependency is added to the application, record:
1. Exact project and version.
2. Official repository and documentation.
3. Licence and all transitive/native/model/font licences.
4. Whether the dependency works without network access after installation.
5. Minimum Android API and supported CPU ABIs.
6. APK and installed-size impact.
7. CPU, RAM, battery, and large-file behaviour.
8. Maintenance activity and known security issues.
9. Required notices, source-offer, relinking, or source-disclosure obligations.
10. Proof-of-concept test results against representative files.


## 7. Build toolchain verification

The Android Developers' AGP 9.5.0 release notes specify Gradle 9.6.0, SDK Build Tools 36.0.0, and JDK 17 as the minimum/default compatibility baseline for AGP 9.5.0. The repository's initial pinned versions align with that documented baseline. This confirms version compatibility on paper; it does not prove the current repository compiles or that the GitHub Actions workflow has executed successfully.

Source: https://developer.android.com/build/releases/agp-9-5-0-release-notes

## Sources consulted
- ML Kit overview: https://developers.google.com/ml-kit
- ML Kit Android text recognition: https://developers.google.com/ml-kit/vision/text-recognition/v2/android
- ML Kit Digital Ink Recognition: https://developers.google.com/ml-kit/vision/digital-ink-recognition
- Apache POI components: https://poi.apache.org/components/index
- Apache POI legal information: https://poi.apache.org/legal.html
- PdfBox-Android project: https://github.com/TomRoush/PdfBox-Android
- Collabora Office Android listing and stated supported formats/engine: https://play.google.com/store/apps/details?id=com.collabora.libreoffice

These sources establish candidate capabilities and licensing statements, not final approval or successful integration in this project.
