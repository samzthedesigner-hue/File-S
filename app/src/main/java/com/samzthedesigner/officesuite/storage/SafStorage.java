package com.samzthedesigner.officesuite.storage;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class SafStorage {
    private SafStorage() { }

    public static List<StorageEntry> listChildren(Context context, Uri treeUri, Uri directoryUri) {
        ContentResolver resolver = context.getContentResolver();
        Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri, DocumentsContract.getDocumentId(directoryUri));
        String[] projection = {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
        };
        List<StorageEntry> entries = new ArrayList<>();
        try (Cursor cursor = resolver.query(childrenUri, projection, null, null, null)) {
            if (cursor == null) return entries;
            int idIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID);
            int nameIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME);
            int mimeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE);
            int sizeIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE);
            int modifiedIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED);
            while (cursor.moveToNext()) {
                String id = cursor.getString(idIndex);
                String name = cursor.getString(nameIndex);
                String mime = cursor.getString(mimeIndex);
                boolean directory = DocumentsContract.Document.MIME_TYPE_DIR.equals(mime);
                Uri documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id);
                long size = sizeIndex >= 0 && !cursor.isNull(sizeIndex) ? cursor.getLong(sizeIndex) : 0L;
                long modified = modifiedIndex >= 0 && !cursor.isNull(modifiedIndex)
                        ? cursor.getLong(modifiedIndex) : 0L;
                entries.add(new StorageEntry(name, documentUri, mime, directory, size, modified));
            }
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
        sort(entries, "Name");
        return entries;
    }

    public static void sort(List<StorageEntry> entries, String mode) {
        Collections.sort(entries, new Comparator<StorageEntry>() {
            @Override
            public int compare(StorageEntry first, StorageEntry second) {
                if (first.isDirectory() != second.isDirectory()) {
                    return first.isDirectory() ? -1 : 1;
                }
                if ("Size".equals(mode)) {
                    return Long.compare(first.getSize(), second.getSize());
                }
                if ("Date".equals(mode)) {
                    return Long.compare(second.getModified(), first.getModified());
                }
                if ("Type".equals(mode)) {
                    String firstType = first.isDirectory() ? "folder" : safe(first.getMimeType());
                    String secondType = second.isDirectory() ? "folder" : safe(second.getMimeType());
                    return firstType.compareToIgnoreCase(secondType);
                }
                return first.getName().compareToIgnoreCase(second.getName());
            }
        });
    }

    private static String safe(String value) { return value == null ? "" : value; }

    public static Uri createFolder(Context context, Uri treeUri, Uri parentUri, String name)
            throws Exception {
        return DocumentsContract.createDocument(context.getContentResolver(), parentUri,
                DocumentsContract.Document.MIME_TYPE_DIR, name);
    }

    public static boolean rename(Context context, Uri documentUri, String newName) throws Exception {
        return DocumentsContract.renameDocument(context.getContentResolver(), documentUri, newName) != null;
    }

    public static boolean delete(Context context, Uri documentUri) throws Exception {
        return DocumentsContract.deleteDocument(context.getContentResolver(), documentUri);
    }

    public static Uri copy(Context context, Uri sourceTree, Uri sourceUri, Uri sourceParent,
                           Uri destinationTree, Uri destinationDirectory, boolean move) throws Exception {
        if (Build.VERSION.SDK_INT >= 24) {
            int flags = queryDocumentFlags(context, sourceUri);
            ContentResolver resolver = context.getContentResolver();
            if (move && (flags & DocumentsContract.Document.FLAG_SUPPORTS_MOVE) != 0) {
                Uri moved = DocumentsContract.moveDocument(
                        resolver, sourceUri, sourceParent, destinationDirectory);
                if (moved != null) return moved;
            }
            if (!move && (flags & DocumentsContract.Document.FLAG_SUPPORTS_COPY) != 0) {
                Uri copied = DocumentsContract.copyDocument(resolver, sourceUri, destinationDirectory);
                if (copied != null) return copied;
            }
        }

        Uri copied = copyRecursive(context, sourceTree, sourceUri, destinationTree, destinationDirectory);
        if (move && copied != null && !delete(context, sourceUri)) {
            throw new IllegalStateException("The copy was created, but the original could not be removed. Both copies may now exist.");
        }
        return copied;
    }

    private static int queryDocumentFlags(Context context, Uri uri) {
        try (Cursor cursor = context.getContentResolver().query(uri,
                new String[]{DocumentsContract.Document.COLUMN_FLAGS}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_FLAGS);
                if (index >= 0 && !cursor.isNull(index)) return cursor.getInt(index);
            }
        } catch (Exception ignored) { }
        return 0;
    }

    private static Uri copyRecursive(Context context, Uri sourceTree, Uri sourceUri,
                                     Uri destinationTree, Uri destinationDirectory) throws Exception {
        String name = displayName(context, sourceUri);
        String mime = queryMime(context, sourceUri);
        if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
            Uri newDirectory = DocumentsContract.createDocument(context.getContentResolver(),
                    destinationDirectory, DocumentsContract.Document.MIME_TYPE_DIR, name);
            if (newDirectory == null) throw new IllegalStateException("Could not create destination folder.");
            try {
                for (StorageEntry child : listChildren(context, sourceTree, sourceUri)) {
                    copyRecursive(context, sourceTree, child.getUri(), destinationTree, newDirectory);
                }
                return newDirectory;
            } catch (Exception e) {
                try { DocumentsContract.deleteDocument(context.getContentResolver(), newDirectory); }
                catch (Exception ignored) { }
                throw e;
            }
        }

        Uri destination = DocumentsContract.createDocument(context.getContentResolver(),
                destinationDirectory, mime == null ? "application/octet-stream" : mime, name);
        if (destination == null) throw new IllegalStateException("Could not create destination file.");
        try (InputStream input = context.getContentResolver().openInputStream(sourceUri);
             OutputStream output = context.getContentResolver().openOutputStream(destination, "w")) {
            if (input == null || output == null) throw new IllegalStateException("Storage provider did not open the file.");
            byte[] buffer = new byte[64 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            output.flush();
        } catch (Exception e) {
            try { DocumentsContract.deleteDocument(context.getContentResolver(), destination); }
            catch (Exception ignored) { }
            throw e;
        }
        return destination;
    }

    private static String queryMime(Context context, Uri uri) {
        try (Cursor cursor = context.getContentResolver().query(uri,
                new String[]{DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE);
                if (index >= 0) return cursor.getString(index);
            }
        } catch (Exception ignored) { }
        return context.getContentResolver().getType(uri);
    }

    public static String displayName(Context context, Uri uri) {
        try (Cursor cursor = context.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return cursor.getString(index);
            }
        } catch (Exception ignored) { }
        return uri.getLastPathSegment() == null ? "Selected document" : uri.getLastPathSegment();
    }
}
