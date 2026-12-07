package com.samzthedesigner.officesuite;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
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
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileManagerActivity extends Activity {
    private static final int REQUEST_TREE = 4101;
    private static final String PREFS = "file_manager";
    private static final String KEY_TREE = "tree_uri";
    private static final String KEY_FAVOURITES = "favourite_uris";
    private static final String KEY_RECENTS = "recent_uris";

    private Uri treeUri;
    private Uri currentUri;
    private Uri clipboardUri;
    private Uri clipboardParentUri;
    private boolean clipboardMove;
    private boolean clipboardDirectory;
    private final ArrayDeque<Uri> parents = new ArrayDeque<>();
    private LinearLayout fileList;
    private TextView currentFolder;
    private EditText searchFiles;
    private Spinner sortSpinner;
    private List<StorageEntry> currentEntries = new ArrayList<>();
    private int folderLoadGeneration = 0;
    private boolean selectionMode = false;
    private final List<Uri> selectedUris = new ArrayList<>();
    private final ExecutorService fileExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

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
        findViewById(R.id.favouritesButton).setOnClickListener(v -> showSavedLocations(true));
        findViewById(R.id.recentButton).setOnClickListener(v -> showSavedLocations(false));
        findViewById(R.id.upFolderButton).setOnClickListener(v -> goUp());
        findViewById(R.id.newFolderButton).setOnClickListener(v -> promptNewFolder());
        findViewById(R.id.pasteButton).setOnClickListener(v -> pasteClipboard());
        findViewById(R.id.selectModeButton).setOnClickListener(v -> toggleSelectionMode());
        findViewById(R.id.deleteSelectedButton).setOnClickListener(v -> deleteSelected());
        updateSelectionControls();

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
        final Uri requestedTree = treeUri;
        final Uri requestedFolder = currentUri;
        final int generation = ++folderLoadGeneration;
        currentFolder.setText(SafStorage.displayName(this, requestedFolder));
        searchFiles.setText("");
        fileList.removeAllViews();
        TextView loading = new TextView(this);
        loading.setText("Loading folder…");
        loading.setPadding(12, 24, 12, 24);
        fileList.addView(loading);

        fileExecutor.execute(() -> {
            List<StorageEntry> loaded = SafStorage.listChildren(this, requestedTree, requestedFolder);
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed() || generation != folderLoadGeneration) return;
                currentEntries = loaded;
                renderEntries();
            });
        });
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
            LinearLayout rowContainer = new LinearLayout(this);
            rowContainer.setOrientation(LinearLayout.HORIZONTAL);
            rowContainer.setGravity(Gravity.CENTER_VERTICAL);

            TextView row = new TextView(this);
            String detail = entry.isDirectory() ? "Folder" : formatSize(entry.getSize());
            row.setText((entry.isDirectory() ? "📁  " : "📄  ") + entry.getName()
                    + "\\n      " + detail);
            row.setTextSize(15);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(14, 14, 14, 14);
            row.setBackgroundResource(android.R.drawable.list_selector_background);
            row.setOnClickListener(v -> {
                if (selectionMode) {
                    toggleSelected(entry.getUri());
                } else if (entry.isDirectory()) {
                    parents.push(currentUri);
                    currentUri = entry.getUri();
                    loadFolder();
                } else openEntry(entry);
            });
            row.setOnLongClickListener(v -> {
                if (selectionMode) toggleSelected(entry.getUri());
                else showEntryActions(entry);
                return true;
            });

            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            rowContainer.addView(row, rowParams);
            CheckBox checkBox = new CheckBox(this);
            checkBox.setChecked(selectedUris.contains(entry.getUri()));
            checkBox.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
            checkBox.setOnCheckedChangeListener((button, checked) -> {
                if (checked && !selectedUris.contains(entry.getUri())) selectedUris.add(entry.getUri());
                else if (!checked) selectedUris.remove(entry.getUri());
                updateSelectionControls();
            });
            rowContainer.addView(checkBox);
            fileList.addView(rowContainer);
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

    private void toggleSelectionMode() {
        selectionMode = !selectionMode;
        if (!selectionMode) selectedUris.clear();
        updateSelectionControls();
        renderEntries();
    }

    private void toggleSelected(Uri uri) {
        if (selectedUris.contains(uri)) selectedUris.remove(uri);
        else selectedUris.add(uri);
        updateSelectionControls();
        renderEntries();
    }

    private void updateSelectionControls() {
        if (findViewById(R.id.selectModeButton) == null) return;
        ((android.widget.Button) findViewById(R.id.selectModeButton))
                .setText(selectionMode ? "Cancel" : "Select");
        findViewById(R.id.deleteSelectedButton).setEnabled(!selectedUris.isEmpty());
        ((android.widget.Button) findViewById(R.id.deleteSelectedButton))
                .setText("Delete (" + selectedUris.size() + ")");
    }

    private void deleteSelected() {
        if (selectedUris.isEmpty()) {
            showError("Select at least one item.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Delete selected items?")
                .setMessage("Delete " + selectedUris.size() + " selected item(s)? This may not be reversible.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    List<Uri> targets = new ArrayList<>(selectedUris);
                    ProgressDialog progress = new ProgressDialog(this);
                    progress.setMessage("Deleting selected items…");
                    progress.setCancelable(false);
                    progress.show();
                    findViewById(R.id.deleteSelectedButton).setEnabled(false);
                    fileExecutor.execute(() -> {
                        int deleted = 0;
                        int failed = 0;
                        for (Uri uri : targets) {
                            try {
                                if (SafStorage.delete(this, uri)) deleted++;
                                else failed++;
                            } catch (Exception e) {
                                failed++;
                            }
                        }
                        final int deletedCount = deleted;
                        final int failedCount = failed;
                        mainHandler.post(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            progress.dismiss();
                            selectedUris.clear();
                            selectionMode = false;
                            updateSelectionControls();
                            loadFolder();
                            Toast.makeText(this, "Deleted: " + deletedCount + ", failed: "
                                    + failedCount, Toast.LENGTH_LONG).show();
                        });
                    });
                }).show();
    }


    private void goUp() {
        if (parents.isEmpty()) {
            Toast.makeText(this, "Already at the selected folder.", Toast.LENGTH_SHORT).show();
            return;
        }
        currentUri = parents.pop();
        loadFolder();
    }

    private void promptNewFolder() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Folder name");
        new AlertDialog.Builder(this).setTitle("Create folder").setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Create", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (!isValidName(name)) { showError("Enter a valid folder name."); return; }
                    Uri parent = currentUri;
                    fileExecutor.execute(() -> {
                        Exception failure = null;
                        try { SafStorage.createFolder(this, treeUri, parent, name); }
                        catch (Exception e) { failure = e; }
                        final Exception result = failure;
                        mainHandler.post(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (result == null) loadFolder();
                            else showError("Could not create folder: " + result.getMessage());
                        });
                    });
                }).show();
    }

    private void promptRename(StorageEntry entry) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(entry.getName());
        input.setSelection(input.length());
        new AlertDialog.Builder(this).setTitle("Rename").setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (!isValidName(name)) { showError("Enter a valid name."); return; }
                    fileExecutor.execute(() -> {
                        Exception failure = null;
                        try {
                            if (!SafStorage.rename(this, entry.getUri(), name))
                                throw new IllegalStateException("Storage provider refused the rename.");
                        } catch (Exception e) { failure = e; }
                        final Exception result = failure;
                        mainHandler.post(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (result == null) loadFolder();
                            else showError("Rename failed: " + result.getMessage());
                        });
                    });
                }).show();
    }

    private boolean isValidName(String name) {
        return name != null && !name.trim().isEmpty() && !name.equals(".")
                && !name.equals("..") && !name.contains("/") && !name.contains("\\");
    }

    private void confirmDelete(StorageEntry entry) {
        new AlertDialog.Builder(this).setTitle("Delete item?")
                .setMessage("Delete \"" + entry.getName() + "\"? This may not be reversible.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> fileExecutor.execute(() -> {
                    Exception failure = null;
                    try {
                        if (!SafStorage.delete(this, entry.getUri()))
                            throw new IllegalStateException("Storage provider refused deletion.");
                    } catch (Exception e) { failure = e; }
                    final Exception result = failure;
                    mainHandler.post(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        if (result == null) loadFolder();
                        else showError("Delete failed: " + result.getMessage());
                    });
                })).show();
    }

    private void showError(String message) {
        Toast.makeText(this, message == null ? "Operation failed." : message,
                Toast.LENGTH_LONG).show();
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024L * 1024L)
            return String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0));
        return String.format(Locale.getDefault(), "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    private void openEntry(StorageEntry entry) {
        rememberRecent(entry.getUri());
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(entry.getUri(),
                entry.getMimeType() == null ? "*/*" : entry.getMimeType());
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivity(intent); }
        catch (Exception e) { showError("No installed application can open this file."); }
    }

    private void showEntryDetails(StorageEntry entry) {
        String type = entry.isDirectory() ? "Folder"
                : (entry.getMimeType() == null ? "Unknown" : entry.getMimeType());
        String modified = entry.getModified() > 0
                ? java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(entry.getModified()))
                : "Not provided by storage provider";
        String details = "Name: " + entry.getName()
                + "\nType: " + type
                + "\nSize: " + (entry.isDirectory() ? "—" : formatSize(entry.getSize()))
                + "\nModified: " + modified
                + "\nLocation: " + currentFolder.getText()
                + "\nURI: " + entry.getUri();
        new AlertDialog.Builder(this).setTitle("Item details")
                .setMessage(details).setPositiveButton("Close", null).show();
    }

    private void showEntryActions(StorageEntry entry) {
        String[] actions = {"Details", "Add to favourites", "Copy", "Cut / Move", "Rename", "Delete"};
        new AlertDialog.Builder(this).setTitle(entry.getName()).setItems(actions, (dialog, which) -> {
            if (which == 0) showEntryDetails(entry);
            else if (which == 1) toggleFavourite(entry);
            else if (which == 2 || which == 3) {
                clipboardUri = entry.getUri();
                clipboardParentUri = currentUri;
                clipboardMove = which == 3;
                clipboardDirectory = entry.isDirectory();
                Toast.makeText(this, which == 2 ? "Copied. Navigate to a destination and tap Paste."
                        : "Ready to move. Navigate to a destination and tap Paste.",
                        Toast.LENGTH_LONG).show();
            } else if (which == 4) promptRename(entry);
            else confirmDelete(entry);
        }).show();
    }


    private void toggleFavourite(StorageEntry entry) {
        Set<String> saved = new LinkedHashSet<>(getSharedPreferences(PREFS, MODE_PRIVATE)
                .getStringSet(KEY_FAVOURITES, new LinkedHashSet<>()));
        String key = entry.getUri().toString();
        boolean removed = saved.remove(key);
        if (!removed) saved.add(key);
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putStringSet(KEY_FAVOURITES, saved).apply();
        Toast.makeText(this, removed ? "Removed from favourites." : "Added to favourites.", Toast.LENGTH_SHORT).show();
    }

    private void rememberRecent(Uri uri) {
        android.content.SharedPreferences preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        List<String> recent = new ArrayList<>();
        String stored = preferences.getString(KEY_RECENTS, "");
        if (!stored.isEmpty()) {
            for (String value : stored.split("\\n")) if (!value.isEmpty()) recent.add(value);
        }
        String key = uri.toString();
        recent.remove(key);
        recent.add(0, key);
        while (recent.size() > 30) recent.remove(recent.size() - 1);
        preferences.edit().putString(KEY_RECENTS, android.text.TextUtils.join("\\n", recent)).apply();
    }

    private void showSavedLocations(boolean favourites) {
        List<String> uris;
        if (favourites) {
            Set<String> stored = getSharedPreferences(PREFS, MODE_PRIVATE)
                    .getStringSet(KEY_FAVOURITES, new LinkedHashSet<>());
            uris = new ArrayList<>(stored);
        } else {
            uris = new ArrayList<>();
            String stored = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_RECENTS, "");
            if (!stored.isEmpty()) for (String value : stored.split("\\n")) if (!value.isEmpty()) uris.add(value);
        }
        if (uris.isEmpty()) { showError(favourites ? "No favourites saved yet." : "No recently opened files yet."); return; }
        String[] labels = new String[uris.size()];
        for (int i = 0; i < uris.size(); i++) labels[i] = SafStorage.displayName(this, Uri.parse(uris.get(i)));
        new AlertDialog.Builder(this).setTitle(favourites ? "Favourites" : "Recent files")
                .setItems(labels, (dialog, which) -> openSavedUri(Uri.parse(uris.get(which))))
                .setNegativeButton("Close", null).show();
    }

    private void openSavedUri(Uri uri) {
        String mime = getContentResolver().getType(uri);
        if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
            currentUri = uri; parents.clear(); loadFolder(); return;
        }
        rememberRecent(uri);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, mime == null ? "*/*" : mime);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivity(intent); } catch (Exception e) { showError("No installed application can open this file."); }
    }

    private void pasteClipboard() {
        if (clipboardUri == null || currentUri == null) {
            showError("Copy or cut an item first.");
            return;
        }
        final Uri source = clipboardUri;
        final Uri destination = currentUri;
        final boolean move = clipboardMove;
        try {
            String sourceId = DocumentsContract.getDocumentId(source);
            String destinationId = DocumentsContract.getDocumentId(destination);
            if (sourceId.equals(destinationId)) {
                showError("The source and destination are the same folder.");
                return;
            }
            if (clipboardDirectory && isCurrentFolderInside(sourceId, destinationId)) {
                showError("A folder cannot be copied or moved into itself or one of its subfolders.");
                return;
            }
        } catch (Exception e) {
            showError("Could not validate the selected destination.");
            return;
        }

        ProgressDialog progress = new ProgressDialog(this);
        progress.setMessage(move ? "Moving item…" : "Copying item…");
        progress.setCancelable(false);
        progress.show();
        findViewById(R.id.pasteButton).setEnabled(false);

        fileExecutor.execute(() -> {
            Exception failure = null;
            try {
                SafStorage.copy(this, treeUri, source, clipboardParentUri, treeUri, destination, move);
            } catch (Exception e) {
                failure = e;
            }
            final Exception result = failure;
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                progress.dismiss();
                findViewById(R.id.pasteButton).setEnabled(true);
                if (result == null) {
                    clipboardUri = null;
                    clipboardParentUri = null;
                    clipboardMove = false;
                    clipboardDirectory = false;
                    loadFolder();
                    Toast.makeText(this, move ? "Move completed." : "Copy completed.",
                            Toast.LENGTH_SHORT).show();
                } else {
                    showError("Paste failed: " + (result.getMessage() == null
                            ? "storage provider error" : result.getMessage()));
                    loadFolder();
                }
            });
        });
    }

    private boolean isCurrentFolderInside(String sourceId, String destinationId) {
        if (sourceId.equals(destinationId)) return true;
        for (Uri ancestor : parents) {
            try {
                if (sourceId.equals(DocumentsContract.getDocumentId(ancestor))) return true;
            } catch (Exception ignored) { }
        }
        return false;
    }

    @Override
    protected void onDestroy() {
        folderLoadGeneration++;
        fileExecutor.shutdownNow();
        super.onDestroy();
    }
}
