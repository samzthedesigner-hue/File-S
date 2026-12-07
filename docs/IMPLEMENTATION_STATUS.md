# Implementation Status

Last updated: 2026-12-07

This document separates code that has been committed from features that have been tested. A committed implementation is not automatically considered verified.

## Repository and build foundation

| Item | Status | Notes |
|---|---|---|
| Android Java/XML project | Committed | Initial native Android application structure |
| Gradle configuration | Committed | AGP 9.5.0, Gradle 9.6.0, Java 17, compile SDK 36 |
| GitHub Actions CI workflow | Committed | Debug APK build and unit-test tasks configured |
| Successful CI run | Verified by GitHub Actions | Run #39, commit `6dcd17c43738b3c98b0c2f295af81b86b48f0ea0`; all build and test steps succeeded |
| Debug APK artifact | Built and uploaded | Artifact `office-suite-debug-apk`, 900,473 bytes; expires 2026-12-21; SHA-256 `6a64e1f73f013bafe5f560bce15109536064fe358ce6dbf7c92298be572e1f48` |
| Release signing | Not configured | Requires owner-provided signing credentials stored as GitHub secrets |

## Home screen and navigation

| Item | Status | Notes |
|---|---|---|
| Initial workspace screen | Committed | Native XML layout |
| File Manager navigation | Connected | Opens FileManagerActivity |
| System Open File picker | Connected | Selection can be handed to another installed viewer |
| Word, spreadsheet, presentation, PDF, scanner, converter, image and settings screens | Not implemented | Home buttons remain placeholders |

## File manager

| Capability | Status | Notes |
|---|---|---|
| Select a folder using SAF | Implemented, unverified on device | User grants access through Android picker |
| Persist selected folder permission | Implemented, unverified on device | Uses persistable URI grants |
| Browse subfolders | Implemented, unverified on device | Uses DocumentsContract |
| Create folder | Implemented, unverified on device | Provider permissions may restrict operation |
| Rename item | Implemented, unverified on device | Provider-dependent |
| Delete item | Implemented, unverified on device | Confirmation shown; provider-dependent |
| Open file in another installed app | Implemented, unverified on device | Uses ACTION_VIEW and URI grant |
| Search current folder | Implemented, unverified on device | In-memory name filter |
| Sort by name, size, date, type | Implemented, unverified on device | Local sorting; folders remain grouped first |
| Copy file/folder | Implemented, unverified on device | Uses provider-native copy when supported, stream-copy fallback otherwise |
| Multi-select and bulk delete | Implemented, unverified on device | Selection mode and confirmed bulk deletion |
| Cut/move file/folder | Implemented, unverified on device | Uses provider-native move when supported, copy/delete fallback otherwise |
| Background directory listing and copy/move | Implemented, unverified on device | Single background executor; progress dialog for paste |
| Multi-select copy/move | Not implemented | Current copy/move clipboard handles one item at a time |
| File details/properties | Implemented in code, unverified on device | Name, type, size, modified date, location and URI shown in item action sheet |
| Recent files and favourites | Not implemented | Remains required |
| Duplicate detection and storage analysis | Not implemented | Remains required |
| Recycle bin and recovery | Not implemented | Provider/platform limitations need design |
| ZIP create/extract | Not implemented | Remains required |
| Thumbnails and preview | Not implemented | Remains required |

## Current technical caveats

- SAF access is limited to locations and operations permitted by Android and each selected document provider.
- Some providers do not support rename, delete, copy, move, or reliable metadata queries.
- The stream-copy fallback currently copies file bytes and recursively copies directory contents. It does not promise preservation of provider-specific metadata.
- If a provider fails midway through a multi-file directory copy, rollback is best-effort and must be tested against real providers.
- Copying large folders and very large files needs cancellation, progress reporting, free-space checks, and more robust recovery before release.
- Current search is limited to the open directory; recursive search and content indexing are not implemented.
- No on-device functional test has yet been recorded.

## Next work

1. Add multi-select copy/move and bulk-operation safeguards.
2. Add file details, recent items, favourites, and improved empty/error states.
3. Add archive handling after library and licence review.
4. Verify the CI workflow and obtain the first debug APK.
5. Build the internal document open/read abstraction.
6. Start the PDF viewer and page workspace after renderer/processor proof of concept.

## Verification rule

Before marking a capability as verified, record the Android version/device, provider used, test input, operation performed, outcome, and any known limitation. CI success alone does not prove SAF behaviour on a physical phone.
