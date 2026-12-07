package com.samzthedesigner.officesuite;

import android.app.Activity;
import android.os.Bundle;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {
    private static final String PREFS = "file_s_preferences";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_settings);
        findViewById(R.id.settingsBack).setOnClickListener(v -> finish());
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        bindToggle(R.id.showRecentSwitch, "show_recent", true, prefs);
        bindToggle(R.id.showPdfSwitch, "show_pdf", true, prefs);
        bindToggle(R.id.showScannerSwitch, "show_scanner", true, prefs);
        bindToggle(R.id.showConverterSwitch, "show_converter", true, prefs);
        bindToggle(R.id.showImagesSwitch, "show_images", true, prefs);
        bindToggle(R.id.showFileManagerSwitch, "show_file_manager", true, prefs);
        Switch dark = findViewById(R.id.darkModeSwitch);
        dark.setChecked(prefs.getBoolean("dark_mode", false));
        dark.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean("dark_mode", checked).apply();
            Toast.makeText(this, "Theme preference saved. Restart the app to apply it.", Toast.LENGTH_LONG).show();
        });
        SeekBar textSize = findViewById(R.id.textSizeSeek);
        TextView sizeValue = findViewById(R.id.textSizeValue);
        int size = prefs.getInt("text_size", 16);
        textSize.setMax(10);
        textSize.setProgress(size - 12);
        sizeValue.setText(size + " sp");
        textSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int value = progress + 12;
                sizeValue.setText(value + " sp");
                if (fromUser) prefs.edit().putInt("text_size", value).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        findViewById(R.id.clearRecentButton).setOnClickListener(v -> {
            getSharedPreferences("file_manager", MODE_PRIVATE).edit().remove("recent_uris").apply();
            Toast.makeText(this, "Recent file history cleared.", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.aboutButton).setOnClickListener(v ->
                new android.app.AlertDialog.Builder(this).setTitle("File-S")
                        .setMessage("Offline Office Suite and File Toolkit\nVersion 0.1.0")
                        .setPositiveButton("Close", null).show());
    }

    private void bindToggle(int id, String key, boolean defaultValue,
                            android.content.SharedPreferences prefs) {
        Switch control = findViewById(id);
        control.setChecked(prefs.getBoolean(key, defaultValue));
        control.setOnCheckedChangeListener((button, checked) -> prefs.edit().putBoolean(key, checked).apply());
    }
}
