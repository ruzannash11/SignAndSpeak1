package com.example.menu1;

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
        "Open hand, fingers together · wave side-to-side near your head",
        "Open hand · wave outward away from you",
        "Flat hand, fingers together · move forward from your chin",
        "Flat hand, fingers together · circle clockwise on your chest",
        "Closed fist · nod it up and down once",
        "Index + middle finger extended · tap fingertips together twice",
        "Closed fist, thumb up · rest on an open palm, then lift upward",
        "Closed fist · rub in small circles over your heart",
        "Make a fist · extend thumb upward · hold still",
        "Make a fist · extend thumb downward · hold still",
        "Extend index finger, pinky, and thumb · hold still — means 'I Love You'",
        "Open hand, palm up · sweep your arm inward toward your body",
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_learn_asl);

        characterView = findViewById(R.id.learnCharacterView);
        tvSignDescription = findViewById(R.id.tvSignDescription);
        characterView.setSignChangeAnimEnabled(true);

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
        if (selectedCard != null && selectedCard != card) {
            selectedCard.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
        }
        selectedCard = card;

        card.animate().scaleX(0.87f).scaleY(0.87f).setDuration(70).withEndAction(() ->
                card.animate().scaleX(1f).scaleY(1f)
                        .setDuration(340)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(2.6f))
                        .start()
        ).start();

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

        tvSignDescription.setText(descriptionFor(sign));

        if (ttsReady) {
            tts.speak(sign, TextToSpeech.QUEUE_FLUSH, null, "learn");
        }
    }

    private String descriptionFor(String sign) {
        // Check word signs first
        for (int i = 0; i < WORDS.length; i++) {
            if (WORDS[i][0].equals(sign)) return WORD_DESCRIPTIONS[i];
        }
        // Letter descriptions: hand shape · motion (if any) · memory tip
        switch (sign) {
            case "A": return "Make a fist · thumb rests on the side, not over fingers · No motion";
            case "B": return "All 4 fingers point straight up, together · thumb folds across palm · No motion";
            case "C": return "Curve all fingers and thumb into a C shape · No motion · Like holding a cup";
            case "D": return "Index finger points up · other fingers touch thumb to form a circle · No motion";
            case "E": return "All fingers curl down toward the palm · thumb tucks under · No motion";
            case "F": return "Thumb and index touch (make an OK circle) · middle, ring, pinky point up · No motion";
            case "G": return "Index finger and thumb point sideways to the right · other fingers curled · No motion";
            case "H": return "Index and middle fingers point sideways together · other fingers curled · No motion";
            case "I": return "Make a fist · extend only the pinky finger upward · No motion";
            case "J": return "Start with pinky up (like I) · draw a J shape in the air downward then curl";
            case "K": return "Index and middle fingers point up (like V) · thumb points up between them · No motion";
            case "L": return "Index finger points up · thumb points sideways · other fingers curl · Makes an L shape";
            case "M": return "Three fingers (index, middle, ring) fold down over the thumb · No motion";
            case "N": return "Two fingers (index, middle) fold down over the thumb · No motion";
            case "O": return "All fingers and thumb curve to touch at tips, forming an O · No motion";
            case "P": return "Like K but rotated downward — index and middle point down · thumb out · No motion";
            case "Q": return "Like G but rotated downward — index and thumb point down · No motion";
            case "R": return "Index and middle fingers cross over each other and point up · No motion";
            case "S": return "Make a fist · thumb wraps over and across the top of all fingers · No motion";
            case "T": return "Make a fist · push thumb up between the index and middle fingers · No motion";
            case "U": return "Index and middle fingers point up and are pressed together · No motion";
            case "V": return "Index and middle fingers point up and spread apart · Like a peace sign";
            case "W": return "Index, middle, and ring fingers spread and point up · thumb holds pinky · No motion";
            case "X": return "Index finger bends into a hook (like a claw) · other fingers curl · No motion";
            case "Y": return "Thumb and pinky extend out · other fingers curl · Like 'hang loose' or 'call me'";
            case "Z": return "Index finger points out · trace a Z shape in the air: right, diagonal left, then right";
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
