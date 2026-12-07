package com.samzthedesigner.officesuite;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class DocumentEditorActivity extends Activity {
    private static final int REQUEST_OPEN = 5101;
    private static final int REQUEST_SAVE_TEXT = 5102;
    private static final int REQUEST_EXPORT_PDF = 5103;

    private EditText editor;
    private TextView documentName;
    private Uri currentUri;
    private String currentName = "Untitled document";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_document_editor);
        editor = findViewById(R.id.documentEditor);
        documentName = findViewById(R.id.documentName);
        findViewById(R.id.editorBack).setOnClickListener(v -> finish());
        findViewById(R.id.editorOpen).setOnClickListener(v -> openDocument());
        findViewById(R.id.editorSave).setOnClickListener(v -> saveText());
        findViewById(R.id.editorExportPdf).setOnClickListener(v -> exportPdf());
        findViewById(R.id.editorWordCount).setOnClickListener(v -> showWordCount());
        String action = getIntent().getAction();
        if (IntentActions.OPEN.equals(action)) {
            Uri uri = getIntent().getData();
            if (uri != null) loadDocument(uri);
        }
    }

    private void openDocument() {
        android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        intent.setType("text/*");
        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                | android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_OPEN);
    }

    private void saveText() {
        if (currentUri == null) {
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            intent.setType("text/plain");
            intent.putExtra(android.content.Intent.EXTRA_TITLE, safeBaseName(currentName) + ".txt");
            startActivityForResult(intent, REQUEST_SAVE_TEXT);
        } else writeText(currentUri);
    }

    private void writeText(Uri uri) {
        try (OutputStream output = getContentResolver().openOutputStream(uri, "wt")) {
            if (output == null) throw new IllegalStateException("Storage provider did not open the file.");
            output.write(editor.getText().toString().getBytes(StandardCharsets.UTF_8));
            output.flush();
            currentUri = uri;
            currentName = com.samzthedesigner.officesuite.storage.SafStorage.displayName(this, uri);
            updateTitle();
            Toast.makeText(this, "Document saved.", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            showError("Could not save document: " + messageOf(e));
        }
    }

    private void loadDocument(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    getIntent().getFlags() & android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) { }
        try (InputStream input = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            if (reader == null) throw new IllegalStateException("Could not open the selected document.");
            StringBuilder text = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (text.length() > 0) text.append('\n');
                text.append(line);
            }
            editor.setText(text.toString());
            currentUri = uri;
            currentName = com.samzthedesigner.officesuite.storage.SafStorage.displayName(this, uri);
            updateTitle();
        } catch (Exception e) {
            showError("Could not read this file as plain text: " + messageOf(e));
        }
    }

    private void exportPdf() {
        android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        intent.setType("application/pdf");
        intent.putExtra(android.content.Intent.EXTRA_TITLE, safeBaseName(currentName) + ".pdf");
        startActivityForResult(intent, REQUEST_EXPORT_PDF);
    }

    private void writePdf(Uri uri) {
        PdfDocument pdf = new PdfDocument();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        paint.setTextSize(11f);
        paint.setColor(android.graphics.Color.BLACK);
        final int pageWidth = 595, pageHeight = 842;
        final float left = 48, right = pageWidth - 48, top = 54, bottom = pageHeight - 48;
        float y = top;
        int pageNumber = 1;
        PdfDocument.Page page = startPage(pdf, pageNumber, pageWidth, pageHeight);
        String content = editor.getText().toString().replace("\r", "");
        String[] paragraphs = content.split("\n", -1);
        try {
            for (String paragraph : paragraphs) {
                if (paragraph.isEmpty()) {
                    y += 16;
                    if (y > bottom) { pdf.finishPage(page); page = startPage(pdf, ++pageNumber, pageWidth, pageHeight); y = top; }
                    continue;
                }
                String remaining = paragraph;
                while (!remaining.isEmpty()) {
                    int count = fittingCharacters(remaining, paint, right - left);
                    if (count <= 0) count = 1;
                    int breakAt = count;
                    if (count < remaining.length()) {
                        int space = remaining.lastIndexOf(' ', count);
                        if (space > 0) breakAt = space;
                    }
                    String line = remaining.substring(0, breakAt).trim();
                    page.getCanvas().drawText(line, left, y, paint);
                    remaining = remaining.substring(breakAt).trim();
                    y += 16;
                    if (y > bottom) {
                        pdf.finishPage(page);
                        page = startPage(pdf, ++pageNumber, pageWidth, pageHeight);
                        y = top;
                    }
                }
            }
            pdf.finishPage(page);
            try (OutputStream output = getContentResolver().openOutputStream(uri, "w")) {
                if (output == null) throw new IllegalStateException("Could not create the PDF file.");
                pdf.writeTo(output);
                output.flush();
            }
            Toast.makeText(this, "PDF exported.", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            showError("PDF export failed: " + messageOf(e));
        } finally {
            pdf.close();
        }
    }

    private PdfDocument.Page startPage(PdfDocument pdf, int number, int width, int height) {
        PdfDocument.Page page = pdf.startPage(new PdfDocument.PageInfo.Builder(width, height, number).create());
        page.getCanvas().drawText(currentName, 48, 30, new Paint(Paint.ANTI_ALIAS_FLAG) {{
            setTextSize(9f); setColor(android.graphics.Color.GRAY);
        }});
        return page;
    }

    private int fittingCharacters(String value, Paint paint, float width) {
        int low = 1, high = value.length(), best = 0;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            if (paint.measureText(value, 0, mid) <= width) { best = mid; low = mid + 1; }
            else high = mid - 1;
        }
        return best;
    }

    private void showWordCount() {
        String value = editor.getText().toString().trim();
        int words = value.isEmpty() ? 0 : value.split("\\s+").length;
        int characters = editor.length();
        new AlertDialog.Builder(this).setTitle("Document statistics")
                .setMessage("Words: " + words + "\nCharacters: " + characters)
                .setPositiveButton("Close", null).show();
    }

    private void updateTitle() { documentName.setText(currentName); }
    private String safeBaseName(String name) {
        if (TextUtils.isEmpty(name)) return "document";
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }
    private String messageOf(Exception e) { return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(); }
    private void showError(String message) {
        new AlertDialog.Builder(this).setTitle("Document error").setMessage(message)
                .setPositiveButton("OK", null).show();
    }

    @Override protected void onActivityResult(int request, int result, android.content.Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (request == REQUEST_OPEN) loadDocument(uri);
        else if (request == REQUEST_SAVE_TEXT) writeText(uri);
        else if (request == REQUEST_EXPORT_PDF) writePdf(uri);
    }

    private static final class IntentActions {
        static final String OPEN = "com.samzthedesigner.officesuite.OPEN_DOCUMENT";
    }
}
