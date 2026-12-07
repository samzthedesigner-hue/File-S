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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        showPlannedModule(R.id.createDocumentButton, "Word processor");
        showPlannedModule(R.id.createSpreadsheetButton, "Spreadsheet editor");
        showPlannedModule(R.id.createPresentationButton, "Presentation editor");
        findViewById(R.id.openFileButton).setOnClickListener(v -> openFilePicker());
        showPlannedModule(R.id.pdfToolsButton, "PDF workspace");
        findViewById(R.id.fileManagerButton).setOnClickListener(v ->
                startActivity(new Intent(this, FileManagerActivity.class)));
        showPlannedModule(R.id.scannerButton, "Scanner and OCR");
        showPlannedModule(R.id.converterButton, "Conversion tools");
        showPlannedModule(R.id.imagesButton, "Image tools");
        showPlannedModule(R.id.settingsButton, "Settings");
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_OPEN_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_OPEN_FILE && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri == null) return;
            try {
                getContentResolver().takePersistableUriPermission(
                        uri, data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException ignored) { }
            String name = queryDisplayName(uri);
            Toast.makeText(this, "Selected: " + name, Toast.LENGTH_LONG).show();
            Intent view = new Intent(Intent.ACTION_VIEW);
            view.setDataAndType(uri, getContentResolver().getType(uri));
            view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                startActivity(view);
            } catch (Exception e) {
                Toast.makeText(this, "The file is selected, but no installed app can open it yet.",
                        Toast.LENGTH_LONG).show();
            }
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
                this, moduleName + " is scheduled for implementation.", Toast.LENGTH_SHORT).show());
    }
}
