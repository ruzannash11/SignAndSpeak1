package com.example.menu1;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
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
    private Button btnSpeak, btnToggleTap, btnBackspace;
    private TextView tvTranslation, tvProgress, tvComposed;
    private LinearLayout layoutTapKeyboard, rowTapWords;
    private GridLayout gridTapLetters;
    private ASLCharacterView characterView;

    private List<String> aslSequence;
    private int currentIndex = 0;
    private boolean isPlaying = false;
    private Handler handler;

    private TextToSpeech tts;
    private boolean ttsReady = false;

    private boolean tapKeyboardBuilt = false;
    private final List<String> composedDisplayItems = new ArrayList<>();
    private final List<String> composedSignKeys     = new ArrayList<>();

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
        tvProgress = findViewById(R.id.tvProgress);
        characterView.setSignChangeAnimEnabled(true);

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

        btnSpeak        = findViewById(R.id.btnSpeak);
        btnToggleTap    = findViewById(R.id.btnToggleTap);
        btnBackspace    = findViewById(R.id.btnBackspace);
        tvComposed      = findViewById(R.id.tvComposed);
        layoutTapKeyboard = findViewById(R.id.layoutTapKeyboard);
        rowTapWords     = findViewById(R.id.rowTapWords);
        gridTapLetters  = findViewById(R.id.gridTapLetters);

        btnSpeak.setOnClickListener(v -> speakFullSentence());
        btnToggleTap.setOnClickListener(v -> toggleTapKeyboard());
        btnBackspace.setOnClickListener(v -> tapBackspace());
        characterView.setOnClickListener(v -> tapAdvanceSign());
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
            tvProgress.setText("");
            return;
        }

        String current = aslSequence.get(currentIndex);

        if ("SPACE".equals(current)) {
            currentIndex++;
            handler.postDelayed(this::animateNext, 380);
            return;
        }

        characterView.setSign(current);
        tvTranslation.setText(displayName(current));

        long total = aslSequence.stream().filter(s -> !"SPACE".equals(s)).count();
        long done  = aslSequence.subList(0, currentIndex + 1)
                .stream().filter(s -> !"SPACE".equals(s)).count();
        tvProgress.setText("Sign  " + done + "  /  " + total);

        boolean isWaveSign = "HELLO".equals(current) || "GOODBYE".equals(current)
                || "WELCOME".equals(current) || "THANK YOU".equals(current)
                || "PLEASE".equals(current);
        if (isWaveSign) {
            characterView.startWave();
        } else {
            characterView.stopWave();
            characterView.startIdle();
        }

        int delay = current.length() == 1 ? 1300 : 1800;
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
        tvTranslation.setText("Type text above, then tap Translate →");
        tvProgress.setText("");
        characterView.setSign("?");
        composedDisplayItems.clear();
        composedSignKeys.clear();
        updateComposedDisplay();
    }

    private String displayName(String sign) {
        return "SPACE".equals(sign) ? "[ space ]" : sign;
    }

    // ── Speak full sentence ───────────────────────────────────────────────────

    private void speakFullSentence() {
        String text = etInputText.getText().toString().trim();
        if (text.isEmpty() && !composedDisplayItems.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (String item : composedDisplayItems) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(item);
            }
            text = sb.toString();
        }
        if (text.isEmpty()) {
            Toast.makeText(this, "Nothing to speak", Toast.LENGTH_SHORT).show();
            return;
        }
        if (ttsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "speak_full");
        } else {
            Toast.makeText(this, "Text-to-speech not available", Toast.LENGTH_SHORT).show();
        }
    }

    // ── Tap keyboard toggle ───────────────────────────────────────────────────

    private void toggleTapKeyboard() {
        if (layoutTapKeyboard.getVisibility() == View.GONE) {
            if (!tapKeyboardBuilt) {
                buildTapKeyboard();
                tapKeyboardBuilt = true;
            }
            layoutTapKeyboard.setVisibility(View.VISIBLE);
            btnToggleTap.setText("✕ Close Tap");
        } else {
            layoutTapKeyboard.setVisibility(View.GONE);
            btnToggleTap.setText("⌨ Tap Letters");
        }
    }

    private void buildTapKeyboard() {
        // ── Word chips ──
        String[] tapWords = {
            "HELLO", "GOODBYE", "THANK YOU", "PLEASE", "YES",
            "NO", "HELP", "SORRY", "GOOD", "BAD", "I LOVE YOU", "WELCOME"
        };
        for (String word : tapWords) {
            Button chip = new Button(this);
            chip.setText(word);
            chip.setTextSize(11f);
            chip.setTextColor(0xFFFFFFFF);
            chip.setTypeface(null, android.graphics.Typeface.BOLD);
            chip.setStateListAnimator(null);
            chip.setBackgroundTintList(ColorStateList.valueOf(0xFFE0304A));
            chip.setPadding(dp(12), 0, dp(12), 0);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(40));
            p.setMargins(dp(4), 0, dp(4), 0);
            chip.setLayoutParams(p);
            final String w = word;
            chip.setOnClickListener(v -> tapAppend(w, w));
            rowTapWords.addView(chip);
        }

        // ── Letter grid A–Z ──
        int cols = 6;
        int screenPx = getResources().getDisplayMetrics().widthPixels;
        // account for: input panel padding (14+14) + keyboard padding (10+10) + cell margins (4+4 per col)
        int btnSize = (screenPx - dp(28 + 20 + cols * 8)) / cols;
        btnSize = Math.max(btnSize, dp(40));

        for (char c = 'A'; c <= 'Z'; c++) {
            String letter = String.valueOf(c);
            Button btn = new Button(this);
            btn.setText(letter);
            btn.setTextSize(15f);
            btn.setTextColor(0xFFFFFFFF);
            btn.setTypeface(null, android.graphics.Typeface.BOLD);
            btn.setStateListAnimator(null);
            btn.setBackgroundTintList(ColorStateList.valueOf(0xFF5B3A8A));
            btn.setPadding(0, 0, 0, 0);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width  = btnSize;
            p.height = btnSize;
            p.setMargins(dp(4), dp(4), dp(4), dp(4));
            btn.setLayoutParams(p);
            final String l = letter;
            btn.setOnClickListener(v -> tapAppend(l, l));
            gridTapLetters.addView(btn);
        }
    }

    // ── Tap compose logic ─────────────────────────────────────────────────────

    private void tapAppend(String display, String signKey) {
        if (isPlaying) {
            isPlaying = false;
            handler.removeCallbacksAndMessages(null);
            characterView.stopWave();
        }
        composedDisplayItems.add(display);
        composedSignKeys.add(signKey);
        updateComposedDisplay();
        syncComposedToSequence();
        characterView.setSign(signKey);
        tvTranslation.setText(signKey);
        boolean wave = "HELLO".equals(signKey) || "GOODBYE".equals(signKey)
                || "WELCOME".equals(signKey) || "THANK YOU".equals(signKey)
                || "PLEASE".equals(signKey);
        if (wave) characterView.startWave(); else characterView.startIdle();
        long total = aslSequence.size();
        if (total > 1) tvProgress.setText("Built  " + total + "  sign(s) — tap ▶ Play");
        else tvProgress.setText("");
    }

    private void tapBackspace() {
        if (composedDisplayItems.isEmpty()) return;
        composedDisplayItems.remove(composedDisplayItems.size() - 1);
        composedSignKeys.remove(composedSignKeys.size() - 1);
        updateComposedDisplay();
        syncComposedToSequence();
        if (!composedSignKeys.isEmpty()) {
            String last = composedSignKeys.get(composedSignKeys.size() - 1);
            characterView.setSign(last);
            tvTranslation.setText(last);
            characterView.startIdle();
            long total = aslSequence.size();
            tvProgress.setText(total > 1 ? "Built  " + total + "  sign(s) — tap ▶ Play" : "");
        } else {
            characterView.setSign("?");
            tvTranslation.setText("Type text above, then tap Translate →");
            tvProgress.setText("");
        }
    }

    private void updateComposedDisplay() {
        if (composedDisplayItems.isEmpty()) {
            tvComposed.setText("Tap letters or words below…");
            tvComposed.setTextColor(0xFF666688);
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < composedDisplayItems.size(); i++) {
                if (i > 0) sb.append("  ·  ");
                sb.append(composedDisplayItems.get(i));
            }
            tvComposed.setText(sb.toString());
            tvComposed.setTextColor(0xFFFFFFFF);
        }
    }

    private void syncComposedToSequence() {
        aslSequence.clear();
        currentIndex = 0;
        aslSequence.addAll(composedSignKeys);
    }

    // ── Tap gesture: advance sign ─────────────────────────────────────────────

    private void tapAdvanceSign() {
        if (aslSequence.isEmpty() || isPlaying || aslSequence.size() < 2) return;
        currentIndex++;
        if (currentIndex >= aslSequence.size()) currentIndex = 0;
        // Skip SPACE markers with safety counter
        int guard = aslSequence.size();
        while ("SPACE".equals(aslSequence.get(currentIndex)) && guard-- > 0) {
            currentIndex++;
            if (currentIndex >= aslSequence.size()) currentIndex = 0;
        }
        String sign = aslSequence.get(currentIndex);
        characterView.setSign(sign);
        tvTranslation.setText(displayName(sign));
        characterView.startIdle();
        long total = aslSequence.stream().filter(s -> !"SPACE".equals(s)).count();
        if (total > 1) {
            long done = aslSequence.subList(0, currentIndex + 1)
                    .stream().filter(s -> !"SPACE".equals(s)).count();
            tvProgress.setText("Sign  " + done + "  /  " + total);
        }
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (tts != null) { tts.stop(); tts.shutdown(); }
    }
}
