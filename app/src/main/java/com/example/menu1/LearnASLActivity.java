package com.example.menu1;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import java.util.Locale;

public class LearnASLActivity extends AppCompatActivity {

    private ASLCharacterView characterView;
    private TextView tvSignDescription;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private View selectedCard = null;

    private static final String[] ALPHABET = {
        "A","B","C","D","E","F","G","H","I","J",
        "K","L","M","N","O","P","Q","R","S","T",
        "U","V","W","X","Y","Z"
    };

    private static final String[][] WORDS = {
        {"HELLO",     "HELLO"},
        {"GOODBYE",   "GOODBYE"},
        {"THANK YOU", "THANK YOU"},
        {"PLEASE",    "PLEASE"},
        {"YES",       "YES"},
        {"NO",        "NO"},
        {"HELP",      "HELP"},
        {"SORRY",     "SORRY"},
        {"GOOD",      "GOOD"},
        {"BAD",       "BAD"},
        {"I LOVE YOU","I LOVE YOU"},
        {"WELCOME",   "WELCOME"},
    };

    private static final String[] WORD_DESCRIPTIONS = {
        "Wave open hand near head",
        "Wave hand outward",
        "Flat hand moves forward from chin",
        "Flat hand circles on chest",
        "Nod closed fist",
        "Index + middle tap together",
        "Thumb up on open palm",
        "Closed fist circles on chest",
        "Thumb up",
        "Thumb down",
        "Index + pinky + thumb extend",
        "Open arm sweeps inward",
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_learn_asl);

        characterView = findViewById(R.id.learnCharacterView);
        tvSignDescription = findViewById(R.id.tvSignDescription);

        characterView.setSign("HELLO");
        characterView.startWave();

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(Locale.US);
                ttsReady = r != TextToSpeech.LANG_MISSING_DATA
                        && r != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        buildAlphabetGrid();
        buildWordGrid();
    }

    private void buildAlphabetGrid() {
        GridLayout grid = findViewById(R.id.gridAlphabet);
        int cols = 5;
        int colW = (getResources().getDisplayMetrics().widthPixels - dp(32)) / cols;

        for (String letter : ALPHABET) {
            CardView card = makeCard(letter, letter, 0xFF5B3A8A, colW, colW);
            grid.addView(card);
        }
    }

    private void buildWordGrid() {
        GridLayout grid = findViewById(R.id.gridWords);
        int cols = 3;
        int colW = (getResources().getDisplayMetrics().widthPixels - dp(32)) / cols;

        for (String[] w : WORDS) {
            CardView card = makeCard(w[0], w[1], 0xFFE0304A, colW, colW * 3 / 4);
            grid.addView(card);
        }
    }

    private CardView makeCard(String sign, String label, int color, int width, int height) {
        CardView card = new CardView(this);
        card.setRadius(dp(16));
        card.setCardElevation(dp(5));
        card.setCardBackgroundColor(color);
        card.setClickable(true);
        card.setFocusable(true);

        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width  = width;
        params.height = height;
        params.setMargins(dp(4), dp(4), dp(4), dp(4));
        card.setLayoutParams(params);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(label.length() <= 2 ? 26f : label.length() <= 6 ? 14f : 11f);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setLayoutParams(new CardView.LayoutParams(
                CardView.LayoutParams.MATCH_PARENT,
                CardView.LayoutParams.MATCH_PARENT));
        card.addView(tv);

        card.setOnClickListener(v -> onSignSelected(v, sign, color));
        return card;
    }

    private void onSignSelected(View card, String sign, int baseColor) {
        // Animate previous card back to normal scale
        if (selectedCard != null && selectedCard != card) {
            animateCardScale(selectedCard, 1.0f);
            selectedCard.setAlpha(1f);
        }
        selectedCard = card;
        // Pop the selected card with a quick scale bounce
        animateCardScale(card, 0.92f);

        characterView.stopWave();
        characterView.setSign(sign);

        boolean isWaveSign = sign.equals("HELLO") || sign.equals("GOODBYE")
                || sign.equals("WELCOME") || sign.equals("THANK YOU")
                || sign.equals("PLEASE");

        if (isWaveSign) {
            characterView.startWave();
        } else {
            characterView.startIdle();
        }

        // Update description label
        tvSignDescription.setText(descriptionFor(sign));

        if (ttsReady) {
            tts.speak(sign, TextToSpeech.QUEUE_FLUSH, null, "learn");
        }
    }

    private void animateCardScale(View card, float toScale) {
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(card, "scaleX", toScale);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(card, "scaleY", toScale);
        scaleX.setDuration(120);
        scaleY.setDuration(120);
        scaleX.start();
        scaleY.start();
    }

    private String descriptionFor(String sign) {
        // Check word signs first
        for (int i = 0; i < WORDS.length; i++) {
            if (WORDS[i][0].equals(sign)) return WORD_DESCRIPTIONS[i];
        }
        // Letter descriptions
        switch (sign) {
            case "A": return "Closed fist, thumb to side";
            case "B": return "4 fingers up, thumb folded";
            case "C": return "Curved C shape";
            case "D": return "Index up, others form O";
            case "E": return "Fingers bent over thumb";
            case "F": return "Thumb+index touch, 3 up";
            case "G": return "Index+thumb point sideways";
            case "H": return "Index+middle point sideways";
            case "I": return "Only pinky up";
            case "J": return "Pinky up, draw J curve";
            case "K": return "Index+middle up, thumb between";
            case "L": return "Index up + thumb out";
            case "M": return "3 fingers fold over thumb";
            case "N": return "2 fingers fold over thumb";
            case "O": return "All fingers curve to O";
            case "P": return "K shape pointed down";
            case "Q": return "G shape pointed down";
            case "R": return "Index+middle crossed";
            case "S": return "Fist, thumb over fingers";
            case "T": return "Thumb between index+middle";
            case "U": return "Index+middle up, together";
            case "V": return "Index+middle up, spread";
            case "W": return "Index+middle+ring up";
            case "X": return "Index finger hooked";
            case "Y": return "Thumb+pinky out";
            case "Z": return "Index points, draws Z";
            default:  return sign;
        }
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        characterView.stopAll();
        if (tts != null) { tts.stop(); tts.shutdown(); }
    }
}
