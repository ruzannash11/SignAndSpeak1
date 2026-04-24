package com.example.menu1;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class TranslationActivity extends AppCompatActivity {

    private TextView tvTranslation, tvWordDetected;
    private Button btnCopy, btnShare, btnBack;
    private String translationText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_translation);

        tvTranslation = findViewById(R.id.tvTranslation);
        tvWordDetected = findViewById(R.id.tvWordDetected);
        btnCopy = findViewById(R.id.btnCopy);
        btnShare = findViewById(R.id.btnShare);
        btnBack = findViewById(R.id.btnBack);

        translationText = getIntent().getStringExtra("translation");
        String detectedWord = getIntent().getStringExtra("detected_word");

        tvTranslation.setText(translationText != null ? translationText : "No translation");
        tvWordDetected.setText(detectedWord != null ? "Detected: " + detectedWord : "Detected: Unknown");

        btnCopy.setOnClickListener(v -> {
            if (translationText != null && !translationText.isEmpty()) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("ASL", translationText));
                Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
            }
        });

        btnShare.setOnClickListener(v -> {
            if (translationText != null && !translationText.isEmpty()) {
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_TEXT, translationText);
                startActivity(Intent.createChooser(share, "Share"));
            }
        });

        btnBack.setOnClickListener(v -> finish());
    }
}