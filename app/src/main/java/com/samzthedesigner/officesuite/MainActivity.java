package com.samzthedesigner.officesuite;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Initial workspace entry point.
 *
 * Feature navigation is intentionally connected in later module commits.
 * No file-format capability is claimed by this shell screen.
 */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        showPlannedModule(R.id.createDocumentButton, "Word processor");
        showPlannedModule(R.id.createSpreadsheetButton, "Spreadsheet editor");
        showPlannedModule(R.id.createPresentationButton, "Presentation editor");
        showPlannedModule(R.id.openFileButton, "Open file");
        showPlannedModule(R.id.pdfToolsButton, "PDF workspace");
        showPlannedModule(R.id.fileManagerButton, "File manager");
        showPlannedModule(R.id.scannerButton, "Scanner and OCR");
        showPlannedModule(R.id.converterButton, "Conversion tools");
        showPlannedModule(R.id.imagesButton, "Image tools");
        showPlannedModule(R.id.settingsButton, "Settings");
    }

    private void showPlannedModule(int viewId, String moduleName) {
        findViewById(viewId).setOnClickListener(
                view -> Toast.makeText(
                        this,
                        moduleName + " is scheduled for implementation.",
                        Toast.LENGTH_SHORT
                ).show()
        );
    }
}
