package com.samzthedesigner.officesuite.storage;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;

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
        try (Cursor cursor = resolver.query(childrenUri, projection, null, null,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME + " COLLATE NOCASE ASC")) {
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

        Collections.sort(entries, Comparator
                .comparing(StorageEntry::isDirectory).reversed()
                .thenComparing(StorageEntry::getName, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    public static Uri createFolder(Context context, Uri treeUri, Uri parentUri, String name)
            throws Exception {
        return DocumentsContract.createDocument(
                context.getContentResolver(), parentUri,
                DocumentsContract.Document.MIME_TYPE_DIR, name);
    }

    public static boolean rename(Context context, Uri documentUri, String newName) throws Exception {
        return DocumentsContract.renameDocument(context.getContentResolver(), documentUri, newName) != null;
    }

    public static boolean delete(Context context, Uri documentUri) throws Exception {
        return DocumentsContract.deleteDocument(context.getContentResolver(), documentUri);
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
