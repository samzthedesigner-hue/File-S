package com.samzthedesigner.officesuite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.samzthedesigner.officesuite.storage.SafStorage;
import com.samzthedesigner.officesuite.storage.StorageEntry;

import java.util.ArrayDeque;
import java.util.List;

public class FileManagerActivity extends Activity {
    private static final int REQUEST_TREE = 4101;
    private static final String PREFS = "file_manager";
    private static final String KEY_TREE = "tree_uri";

    private Uri treeUri;
    private Uri currentUri;
    private final ArrayDeque<Uri> parents = new ArrayDeque<>();
    private LinearLayout fileList;
    private TextView currentFolder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_file_manager);
        fileList = findViewById(R.id.fileList);
        currentFolder = findViewById(R.id.currentFolder);

        findViewById(R.id.chooseFolderButton).setOnClickListener(v -> chooseFolder());
        findViewById(R.id.upFolderButton).setOnClickListener(v -> goUp());
        findViewById(R.id.newFolderButton).setOnClickListener(v -> promptNewFolder());

        String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_TREE, null);
        if (saved != null) {
            try {
                treeUri = Uri.parse(saved);
                currentUri = DocumentsContract.buildDocumentUriUsingTree(
                        treeUri, DocumentsContract.getTreeDocumentId(treeUri));
                loadFolder();
            } catch (Exception e) {
                chooseFolder();
            }
        } else {
            chooseFolder();
        }
    }

    private void chooseFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_TREE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_TREE && resultCode == RESULT_OK && data != null) {
            Uri selected = data.getData();
            if (selected == null) return;
            int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            try {
                getContentResolver().takePersistableUriPermission(selected, flags);
            } catch (SecurityException ignored) { }
            treeUri = selected;
            currentUri = DocumentsContract.buildDocumentUriUsingTree(
                    treeUri, DocumentsContract.getTreeDocumentId(treeUri));
            parents.clear();
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(KEY_TREE, treeUri.toString()).apply();
            loadFolder();
        }
    }

    private void loadFolder() {
        if (treeUri == null || currentUri == null) return;
        fileList.removeAllViews();
        currentFolder.setText(SafStorage.displayName(this, currentUri));
        List<StorageEntry> entries = SafStorage.listChildren(this, treeUri, currentUri);
        if (entries.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("This folder is empty, or its provider did not return readable items.");
            empty.setPadding(12, 24, 12, 24);
            fileList.addView(empty);
            return;
        }

        for (StorageEntry entry : entries) {
            TextView row = new TextView(this);
            row.setText((entry.isDirectory() ? "📁  " : "📄  ") + entry.getName());
            row.setTextSize(16);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(14, 18, 14, 18);
            row.setBackgroundResource(android.R.drawable.list_selector_background);
            row.setOnClickListener(v -> {
                if (entry.isDirectory()) {
                    parents.push(currentUri);
                    currentUri = entry.getUri();
                    loadFolder();
                } else {
                    openEntry(entry);
                }
            });
            row.setOnLongClickListener(v -> {
                showEntryActions(entry);
                return true;
            });
            fileList.addView(row);
            View divider = new View(this);
            divider.setBackgroundColor(0xFFE2E5E9);
            fileList.addView(divider, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
        }
    }

    private void openEntry(StorageEntry entry) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(entry.getUri(),
                entry.getMimeType() == null ? "*/*" : entry.getMimeType());
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No application can open this file.", Toast.LENGTH_LONG).show();
        }
    }

    private void showEntryActions(StorageEntry entry) {
        String[] actions = {"Rename", "Delete"};
        new AlertDialog.Builder(this)
                .setTitle(entry.getName())
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) promptRename(entry);
                    else confirmDelete(entry);
                }).show();
    }

    private void promptRename(StorageEntry entry) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(entry.getName());
        new AlertDialog.Builder(this)
                .setTitle("Rename")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;
                    try {
                        SafStorage.rename(this, entry.getUri(), name);
                        loadFolder();
                    } catch (Exception e) {
                        showError("Could not rename this item.");
                    }
                }).show();
    }

    private void confirmDelete(StorageEntry entry) {
        new AlertDialog.Builder(this)
                .setTitle("Delete item?")
                .setMessage("Delete " + entry.getName() + "? This action may not be reversible.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    try {
                        if (!SafStorage.delete(this, entry.getUri())) {
                            showError("The storage provider did not delete the item.");
                        }
                        loadFolder();
                    } catch (Exception e) {
                        showError("Could not delete this item.");
                    }
                }).show();
    }

    private void promptNewFolder() {
        if (currentUri == null) {
            showError("Choose a folder first.");
            return;
        }
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Folder name");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        new AlertDialog.Builder(this)
                .setTitle("Create folder")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Create", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;
                    try {
                        SafStorage.createFolder(this, treeUri, currentUri, name);
                        loadFolder();
                    } catch (Exception e) {
                        showError("Could not create the folder.");
                    }
                }).show();
    }

    private void goUp() {
        if (!parents.isEmpty()) {
            currentUri = parents.pop();
            loadFolder();
        } else {
            finish();
        }
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
