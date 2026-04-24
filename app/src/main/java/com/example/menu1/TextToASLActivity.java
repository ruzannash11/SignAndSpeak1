package com.example.menu1;  // Make sure this matches your package name

import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TextToASLActivity extends AppCompatActivity {

    private EditText etInputText;
    private Button btnTranslate, btnPlay, btnPause, btnClear, btnBack;
    private TextView tvTranslation;
    private ASLCharacterView characterView;

    private List<String> aslSequence;
    private int currentIndex = 0;
    private boolean isAnimating = false;
    private Handler handler;

    private static final Map<String, String> WORD_MAP = new HashMap<>();
    static {
        WORD_MAP.put("HELLO", "HELLO");
        WORD_MAP.put("HI", "HELLO");
        WORD_MAP.put("GOODBYE", "GOODBYE");
        WORD_MAP.put("BYE", "GOODBYE");
        WORD_MAP.put("THANK YOU", "THANK YOU");
        WORD_MAP.put("THANKS", "THANK YOU");
        WORD_MAP.put("PLEASE", "PLEASE");
        WORD_MAP.put("YES", "YES");
        WORD_MAP.put("NO", "NO");
        WORD_MAP.put("HELP", "HELP");
        WORD_MAP.put("LOVE", "LOVE");
        WORD_MAP.put("SORRY", "SORRY");
        WORD_MAP.put("WELCOME", "WELCOME");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_text_to_asl);

        etInputText = findViewById(R.id.etInputText);
        btnTranslate = findViewById(R.id.btnTranslate);
        btnPlay = findViewById(R.id.btnPlay);
        btnPause = findViewById(R.id.btnPause);
        btnClear = findViewById(R.id.btnClear);
        btnBack = findViewById(R.id.btnBack);
        tvTranslation = findViewById(R.id.tvTranslation);
        characterView = findViewById(R.id.characterView);

        handler = new Handler();
        aslSequence = new ArrayList<>();

        btnTranslate.setOnClickListener(v -> translateText());
        btnPlay.setOnClickListener(v -> startAnimation());
        btnPause.setOnClickListener(v -> pauseAnimation());
        btnClear.setOnClickListener(v -> clearAll());
        btnBack.setOnClickListener(v -> finish());
    }

    private void translateText() {
        String inputText = etInputText.getText().toString().trim().toUpperCase();

        if (TextUtils.isEmpty(inputText)) {
            Toast.makeText(this, "Please enter text to translate", Toast.LENGTH_SHORT).show();
            return;
        }

        aslSequence.clear();

        if (WORD_MAP.containsKey(inputText)) {
            String sign = WORD_MAP.get(inputText);
            aslSequence.add(sign);
            tvTranslation.setText(sign);
        } else {
            for (char c : inputText.toCharArray()) {
                String letter = String.valueOf(c);
                if (letter.matches("[A-Z]")) {
                    aslSequence.add(letter);
                }
            }
            tvTranslation.setText("Spelling: " + inputText);
        }

        if (aslSequence.isEmpty()) {
            Toast.makeText(this, "No valid letters found", Toast.LENGTH_SHORT).show();
        } else {
            characterView.setSign(aslSequence.get(0));
            Toast.makeText(this, "Tap PLAY to see animation", Toast.LENGTH_SHORT).show();
        }
    }

    private void startAnimation() {
        if (aslSequence.isEmpty()) {
            Toast.makeText(this, "Translate text first", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isAnimating) {
            pauseAnimation();
        }

        isAnimating = true;
        currentIndex = 0;
        characterView.startWave();
        animateNext();
    }

    private void animateNext() {
        if (!isAnimating || currentIndex >= aslSequence.size()) {
            stopAnimation();
            return;
        }

        String current = aslSequence.get(currentIndex);
        characterView.setSign(current);
        tvTranslation.setText(current);

        handler.postDelayed(() -> {
            currentIndex++;
            animateNext();
        }, 1500);
    }

    private void pauseAnimation() {
        isAnimating = false;
        characterView.stopWave();
        handler.removeCallbacksAndMessages(null);
        Toast.makeText(this, "Animation paused", Toast.LENGTH_SHORT).show();
    }

    private void stopAnimation() {
        isAnimating = false;
        characterView.stopWave();
        Toast.makeText(this, "Animation complete!", Toast.LENGTH_SHORT).show();
    }

    private void clearAll() {
        pauseAnimation();
        aslSequence.clear();
        currentIndex = 0;
        etInputText.setText("");
        tvTranslation.setText("Enter text above");
        characterView.setSign("?");
        Toast.makeText(this, "Cleared", Toast.LENGTH_SHORT).show();
    }
}