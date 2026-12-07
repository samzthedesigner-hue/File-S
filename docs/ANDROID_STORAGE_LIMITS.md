# Android Storage Access Framework Constraints

## Chosen access model

The file manager uses Android's Storage Access Framework (SAF) for user-selected files and folders. It uses document/content URIs rather than assuming that every selected item is an ordinary filesystem path.

This approach lets the user grant access to a document or directory through Android's system picker without requesting broad storage permissions for those selected items.

## Supported entry points

- Open one file: ACTION_OPEN_DOCUMENT.
- Choose a directory tree: ACTION_OPEN_DOCUMENT_TREE.
- Retain access after restart: takePersistableUriPermission using only the read/write grant flags actually returned by the picker.
- Enumerate a selected directory: DocumentsContract child-document queries.
- Create, rename, and delete: DocumentsContract operations, subject to the selected provider's capabilities and permissions.

## Important platform restrictions

On Android 11 and later, the system restricts directory-tree selection for certain locations. In particular, ACTION_OPEN_DOCUMENT_TREE cannot grant access to the root of internal shared storage, reliable SD-card roots, or the Download directory. Access to Android/data and Android/obb is also restricted.

The application must therefore not promise unrestricted access to every directory on the device. The UI should explain when Android or a document provider prevents access and offer a valid user-selectable alternative.

## Provider differences

Different document providers expose different operations. Before showing an operation such as write, delete, rename, or move, query the document's flags and handle unsupported operations gracefully. A provider may also have different query and sorting behaviour, so sorting should be performed locally after retrieving the returned entries rather than relying on provider-specific SQL sort syntax.

Large directory listings should be loaded in a way that avoids blocking the UI. The initial implementation is a functional foundation; pagination, background loading, provider capability checks, thumbnails, search, copy/move, and bulk operations remain planned work.

## Source

Android Developers, "Access documents and other files from shared storage":
https://developer.android.com/training/data-storage/shared/documents-files

The documented restrictions and permission model should be rechecked against the target Android version during release testing.
