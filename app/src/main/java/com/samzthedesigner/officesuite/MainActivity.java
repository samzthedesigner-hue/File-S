package com.samzthedesigner.officesuite;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQUEST_OPEN_FILE = 4201;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        findViewById(R.id.createDocumentButton).setOnClickListener(v ->
                startActivity(new Intent(this, DocumentEditorActivity.class)));
        findViewById(R.id.createSpreadsheetButton).setOnClickListener(v -> startActivity(new Intent(this, SpreadsheetActivity.class)));
        showPlannedModule(R.id.createPresentationButton, "Presentation editor");
        findViewById(R.id.openFileButton).setOnClickListener(v -> openFilePicker());
        findViewById(R.id.pdfToolsButton).setOnClickListener(v -> startActivity(new Intent(this, PdfViewerActivity.class)));
        findViewById(R.id.fileManagerButton).setOnClickListener(v ->
                startActivity(new Intent(this, FileManagerActivity.class)));
        showPlannedModule(R.id.scannerButton, "Scanner and OCR");
        showPlannedModule(R.id.converterButton, "Conversion tools");
        findViewById(R.id.imagesButton).setOnClickListener(v -> startActivity(new Intent(this, ImageToolsActivity.class)));
        findViewById(R.id.settingsButton).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.archiveButton).setOnClickListener(v -> startActivity(new Intent(this, ArchiveActivity.class)));
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_OPEN_FILE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_OPEN_FILE || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) { }
        String name = queryDisplayName(uri);
        String mime = getContentResolver().getType(uri);
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        if ((mime != null && (mime.startsWith("text/") || mime.equals("application/json")
                || mime.equals("application/xml"))) || lower.endsWith(".txt") || lower.endsWith(".csv")) {
            Intent edit = new Intent(this, DocumentEditorActivity.class);
            edit.setAction("com.samzthedesigner.officesuite.OPEN_DOCUMENT");
            edit.setData(uri);
            edit.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(edit);
        } else {
            Intent view = new Intent(Intent.ACTION_VIEW);
            view.setDataAndType(uri, mime == null ? "*/*" : mime);
            view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try { startActivity(view); }
            catch (Exception e) { Toast.makeText(this, "No compatible viewer is installed for this file yet.", Toast.LENGTH_LONG).show(); }
        }
    }

    private String queryDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return cursor.getString(index);
            }
        } catch (Exception ignored) { }
        return "document";
    }

    private void showPlannedModule(int viewId, String moduleName) {
        findViewById(viewId).setOnClickListener(view -> Toast.makeText(
                this, moduleName + " is not implemented yet.", Toast.LENGTH_SHORT).show());
    }
}
