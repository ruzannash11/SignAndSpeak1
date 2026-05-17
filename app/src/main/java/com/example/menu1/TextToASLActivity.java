package com.example.menu1;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TextToASLActivity extends AppCompatActivity {

    private EditText etInputText;
    private Button btnTranslate, btnPlay, btnPause, btnClear, btnBack, btnVoiceInput;
    private TextView tvTranslation;
    private ASLCharacterView characterView;

    private List<String> aslSequence;
    private int currentIndex = 0;
    private boolean isPlaying = false;
    private Handler handler;

    private TextToSpeech tts;
    private boolean ttsReady = false;

    // Maps spoken/typed words to ASL sign keys that drawSign handles
    private static final Map<String, String> WORD_MAP = new HashMap<>();
    static {
        WORD_MAP.put("HELLO",     "HELLO");
        WORD_MAP.put("HI",        "HELLO");
        WORD_MAP.put("HEY",       "HELLO");
        WORD_MAP.put("GOODBYE",   "GOODBYE");
        WORD_MAP.put("BYE",       "GOODBYE");
        WORD_MAP.put("THANK",     "THANK YOU");
        WORD_MAP.put("THANK YOU", "THANK YOU");
        WORD_MAP.put("THANKS",    "THANK YOU");
        WORD_MAP.put("PLEASE",    "PLEASE");
        WORD_MAP.put("YES",       "YES");
        WORD_MAP.put("NO",        "NO");
        WORD_MAP.put("HELP",      "HELP");
        WORD_MAP.put("LOVE",      "I LOVE YOU");
        WORD_MAP.put("I LOVE YOU","I LOVE YOU");
        WORD_MAP.put("SORRY",     "SORRY");
        WORD_MAP.put("WELCOME",   "WELCOME");
        WORD_MAP.put("GOOD",      "GOOD");
        WORD_MAP.put("BAD",       "BAD");
        WORD_MAP.put("HAPPY",     "GOOD");
        WORD_MAP.put("SAD",       "BAD");
        WORD_MAP.put("OK",        "GOOD");
        WORD_MAP.put("OKAY",      "GOOD");
    }

    private final ActivityResultLauncher<Intent> voiceInputLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                ArrayList<String> results = result.getData()
                        .getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (results != null && !results.isEmpty()) {
                    etInputText.setText(results.get(0));
                    translateText();
                }
            }
        }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_text_to_asl);

        etInputText    = findViewById(R.id.etInputText);
        btnTranslate   = findViewById(R.id.btnTranslate);
        btnPlay        = findViewById(R.id.btnPlay);
        btnPause       = findViewById(R.id.btnPause);
        btnClear       = findViewById(R.id.btnClear);
        btnBack        = findViewById(R.id.btnBack);
        btnVoiceInput  = findViewById(R.id.btnVoiceInput);
        tvTranslation  = findViewById(R.id.tvTranslation);
        characterView  = findViewById(R.id.characterView);

        handler = new Handler(Looper.getMainLooper());
        aslSequence = new ArrayList<>();

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(Locale.US);
                ttsReady = r != TextToSpeech.LANG_MISSING_DATA
                        && r != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });

        btnTranslate.setOnClickListener(v -> translateText());
        btnPlay.setOnClickListener(v -> startAnimation());
        btnPause.setOnClickListener(v -> pauseAnimation());
        btnClear.setOnClickListener(v -> clearAll());
        btnBack.setOnClickListener(v -> finish());
        btnVoiceInput.setOnClickListener(v -> startVoiceInput());
    }

    private void startVoiceInput() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a word or phrase to translate to ASL");
        try {
            voiceInputLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Voice input not available on this device", Toast.LENGTH_SHORT).show();
        }
    }

    private void translateText() {
        String raw = etInputText.getText().toString().trim().toUpperCase(Locale.US);
        if (TextUtils.isEmpty(raw)) {
            Toast.makeText(this, "Please enter text or use the microphone", Toast.LENGTH_SHORT).show();
            return;
        }

        aslSequence.clear();
        currentIndex = 0;

        // Try whole input as one sign first
        if (WORD_MAP.containsKey(raw)) {
            aslSequence.add(WORD_MAP.get(raw));
        } else {
            // Word-by-word: try each word as a sign, fall back to letters
            String[] tokens = raw.split("\\s+");
            // Try two-word phrase first (e.g. "THANK YOU", "I LOVE YOU")
            if (tokens.length >= 2) {
                String twoWord = tokens[0] + " " + tokens[1];
                if (WORD_MAP.containsKey(twoWord)) {
                    aslSequence.add(WORD_MAP.get(twoWord));
                    for (int i = 2; i < tokens.length; i++) {
                        addTokenToSequence(tokens[i]);
                    }
                } else {
                    for (String token : tokens) {
                        addTokenToSequence(token);
                    }
                }
            } else {
                for (String token : tokens) {
                    addTokenToSequence(token);
                }
            }
        }

        if (aslSequence.isEmpty()) {
            Toast.makeText(this, "No valid signs or letters found", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show first sign immediately
        String first = aslSequence.get(0);
        characterView.setSign(first);
        characterView.startIdle();
        tvTranslation.setText(displayName(first));

        if (ttsReady) tts.speak(raw, TextToSpeech.QUEUE_FLUSH, null, "tts_translate");

        Toast.makeText(this, aslSequence.size() + " sign(s) — tap Play to animate",
                Toast.LENGTH_SHORT).show();
    }

    private void addTokenToSequence(String token) {
        if (WORD_MAP.containsKey(token)) {
            aslSequence.add(WORD_MAP.get(token));
        } else {
            // Letter-by-letter for unknown words
            for (char c : token.toCharArray()) {
                if (c >= 'A' && c <= 'Z') aslSequence.add(String.valueOf(c));
            }
        }
        // Add a brief pause marker between words
        aslSequence.add("SPACE");
    }

    private void startAnimation() {
        if (aslSequence.isEmpty()) {
            Toast.makeText(this, "Translate text first", Toast.LENGTH_SHORT).show();
            return;
        }
        handler.removeCallbacksAndMessages(null);
        isPlaying = true;
        currentIndex = 0;
        characterView.startIdle();
        animateNext();
    }

    private void animateNext() {
        if (!isPlaying || currentIndex >= aslSequence.size()) {
            isPlaying = false;
            characterView.stopWave();
            return;
        }

        String current = aslSequence.get(currentIndex);

        if ("SPACE".equals(current)) {
            // Brief pause between words — no visual change
            currentIndex++;
            handler.postDelayed(this::animateNext, 400);
            return;
        }

        characterView.setSign(current);
        tvTranslation.setText(displayName(current));

        // Use wave animation only for signs that have it
        boolean isWaveSign = "HELLO".equals(current) || "GOODBYE".equals(current)
                || "WELCOME".equals(current) || "THANK YOU".equals(current)
                || "PLEASE".equals(current);
        if (isWaveSign) {
            characterView.startWave();
        } else {
            characterView.stopWave();
            characterView.startIdle();
        }

        // Letters display faster than full word signs
        int delay = current.length() == 1 ? 900 : 1400;
        handler.postDelayed(() -> {
            currentIndex++;
            animateNext();
        }, delay);
    }

    private void pauseAnimation() {
        isPlaying = false;
        characterView.stopWave();
        handler.removeCallbacksAndMessages(null);
        Toast.makeText(this, "Paused", Toast.LENGTH_SHORT).show();
    }

    private void clearAll() {
        isPlaying = false;
        handler.removeCallbacksAndMessages(null);
        characterView.stopAll();
        aslSequence.clear();
        currentIndex = 0;
        etInputText.setText("");
        tvTranslation.setText("Enter text or tap 🎤");
        characterView.setSign("?");
    }

    private String displayName(String sign) {
        return "SPACE".equals(sign) ? "[ space ]" : sign;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (tts != null) { tts.stop(); tts.shutdown(); }
    }
}
