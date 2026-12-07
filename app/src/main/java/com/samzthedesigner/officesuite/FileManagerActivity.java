package com.samzthedesigner.officesuite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.samzthedesigner.officesuite.storage.SafStorage;
import com.samzthedesigner.officesuite.storage.StorageEntry;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FileManagerActivity extends Activity {
    private static final int REQUEST_TREE = 4101;
    private static final String PREFS = "file_manager";
    private static final String KEY_TREE = "tree_uri";

    private Uri treeUri;
    private Uri currentUri;
    private Uri clipboardUri;
    private boolean clipboardMove;
    private final ArrayDeque<Uri> parents = new ArrayDeque<>();
    private LinearLayout fileList;
    private TextView currentFolder;
    private EditText searchFiles;
    private Spinner sortSpinner;
    private List<StorageEntry> currentEntries = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_file_manager);
        fileList = findViewById(R.id.fileList);
        currentFolder = findViewById(R.id.currentFolder);
        searchFiles = findViewById(R.id.searchFiles);
        sortSpinner = findViewById(R.id.sortSpinner);

        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, new String[]{"Name", "Size", "Date", "Type"});
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sortSpinner.setAdapter(sortAdapter);
        sortSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view,
                                                  int position, long id) { renderEntries(); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        searchFiles.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderEntries();
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        findViewById(R.id.chooseFolderButton).setOnClickListener(v -> chooseFolder());
        findViewById(R.id.upFolderButton).setOnClickListener(v -> goUp());
        findViewById(R.id.newFolderButton).setOnClickListener(v -> promptNewFolder());
        findViewById(R.id.pasteButton).setOnClickListener(v -> pasteClipboard());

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
            try { getContentResolver().takePersistableUriPermission(selected, flags); }
            catch (SecurityException ignored) { }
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
        currentFolder.setText(SafStorage.displayName(this, currentUri));
        searchFiles.setText("");
        currentEntries = SafStorage.listChildren(this, treeUri, currentUri);
        renderEntries();
    }

    private void renderEntries() {
        if (fileList == null) return;
        fileList.removeAllViews();
        String query = searchFiles == null ? "" : searchFiles.getText().toString()
                .trim().toLowerCase(Locale.ROOT);
        String sort = sortSpinner == null || sortSpinner.getSelectedItem() == null
                ? "Name" : sortSpinner.getSelectedItem().toString();
        SafStorage.sort(currentEntries, sort);
        int shown = 0;
        for (StorageEntry entry : currentEntries) {
            if (!entry.getName().toLowerCase(Locale.ROOT).contains(query)) continue;
            shown++;
            TextView row = new TextView(this);
            String detail = entry.isDirectory() ? "Folder" : formatSize(entry.getSize());
            row.setText((entry.isDirectory() ? "📁  " : "📄  ") + entry.getName()
                    + "\n      " + detail);
            row.setTextSize(15);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(14, 14, 14, 14);
            row.setBackgroundResource(android.R.drawable.list_selector_background);
            row.setOnClickListener(v -> {
                if (entry.isDirectory()) {
                    parents.push(currentUri);
                    currentUri = entry.getUri();
                    loadFolder();
                } else openEntry(entry);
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
        if (shown == 0) {
            TextView empty = new TextView(this);
            empty.setText(query.isEmpty() ? "This folder is empty, or its provider returned no items."
                    : "No matching files or folders.");
            empty.setPadding(12, 24, 12, 24);
            fileList.addView(empty);
        }
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024L * 1024L)
            return String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0));
        return String.format(Locale.getDefault(), "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    private void openEntry(StorageEntry entry) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(entry.getUri(),
                entry.getMimeType() == null ? "*/*" : entry.getMimeType());
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivity(intent); }
        catch (Exception e) { showError("No installed application can open this file."); }
    }

    private void showEntryActions(StorageEntry entry) {
        String[] actions = {"Copy", "Cut / Move", "Rename", "Delete"};
        new AlertDialog.Builder(this).setTitle(entry.getName()).setItems(actions, (dialog, which) -> {
            if (which == 0 || which == 1) {
                clipboardUri = entry.getUri();
                clipboardMove = which == 1;
                Toast.makeText(this, which == 0 ? "Copied. Navigate to a destination and tap Paste."
                        : "Ready to move. Navigate to a destination and tap Paste.",
                        Toast.LENGTH_LONG).show();
            } else if (which == 2) promptRename(entry);
            else confirmDelete(entry);
        }).show();
    }

    private void pasteClipboard() {
        if (clipboardUri == null || currentUri == null) {
            showError("Copy or cut an item first.");
            return;
        }
        try {
            String sourceId = DocumentsContract.getDocumentId(clipboardUri);
            String destinationId = DocumentsContract.getDocumentId(currentUri);
            if (sourceId.equals(destinationId)) {
                showError("The source and destination are the same folder.");
                return;
            }
            SafStorage.copy(this, treeUri, clipboardUri, treeUri, currentUri, clipboardMove);
            clipboardUri = null;
            clipboardMove = false;
            loadFolder();
            Toast.makeText(this, "Paste completed.", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            showError("Paste failed: " + (e.getMessage() == null ? "storage provider error" : e.getMessage()));
            loadFolder();
        }
    }

    private void promptRename(StorageEntry entry) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(entry.getName());
        new AlertDialog.Builder(this).setTitle("Rename").setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;
                    try { SafStorage.rename(this, entry.getUri(), name); loadFolder(); }
                    catch (Exception e) { showError("Could not rename this item."); }
                }).show();
    }

    private void confirmDelete(StorageEntry entry) {
        new AlertDialog.Builder(this).setTitle("Delete item?")
                .setMessage("Delete " + entry.getName() + "? This may not be reversible.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    try {
                        if (!SafStorage.delete(this, entry.getUri()))
                            showError("The storage provider did not delete the item.");
                        loadFolder();
                    } catch (Exception e) { showError("Could not delete this item."); }
                }).show();
    }

    private void promptNewFolder() {
        if (currentUri == null) { showError("Choose a folder first."); return; }
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Folder name");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        new AlertDialog.Builder(this).setTitle("Create folder").setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Create", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;
                    try { SafStorage.createFolder(this, treeUri, currentUri, name); loadFolder(); }
                    catch (Exception e) { showError("Could not create the folder."); }
                }).show();
    }

    private void goUp() {
        if (!parents.isEmpty()) {
            currentUri = parents.pop();
            loadFolder();
        } else finish();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
