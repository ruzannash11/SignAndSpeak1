package com.example.signandspeak;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.cardview.widget.CardView;
import java.util.Locale;

public class LearnASLActivity extends BaseActivity {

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
        {"HELLO",      "HELLO"},
        {"GOODBYE",    "GOODBYE"},
        {"THANK YOU",  "THANK YOU"},
        {"PLEASE",     "PLEASE"},
        {"YES",        "YES"},
        {"NO",         "NO"},
        {"HELP",       "HELP"},
        {"SORRY",      "SORRY"},
        {"GOOD",       "GOOD"},
        {"BAD",        "BAD"},
        {"I LOVE YOU", "I LOVE YOU"},
        {"WELCOME",    "WELCOME"},
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_learn_asl);

        characterView     = findViewById(R.id.learnCharacterView);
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

        if (ttsReady) tts.speak(sign, TextToSpeech.QUEUE_FLUSH, null, "learn");
    }

    private String descriptionFor(String sign) {
        SharedPreferences prefs = getSharedPreferences("Settings", MODE_PRIVATE);
        boolean isRu = "ru".equals(prefs.getString("Language", "en"));

        switch (sign) {
            // ── Word signs ─────────────────────────────────────────────────
            case "HELLO":
                return isRu
                    ? "Открытая ладонь · машите рукой у головы из стороны в сторону"
                    : "Open palm, fingers together · wave side-to-side near your temple";
            case "GOODBYE":
                return isRu
                    ? "Открытая ладонь · машите рукой в сторону от себя"
                    : "Open palm · wave outward, fingers pointing up, away from your body";
            case "THANK YOU":
                return isRu
                    ? "Плоская ладонь у подбородка · двигайте вперёд от себя"
                    : "Flat hand, fingers together · touch fingertips to chin, then move hand forward";
            case "PLEASE":
                return isRu
                    ? "Плоская ладонь на груди · рисуйте круги по часовой стрелке"
                    : "Flat open hand on chest · rub in a circular clockwise motion";
            case "YES":
                return isRu
                    ? "Сжатый кулак · кивайте кулаком вверх-вниз один раз"
                    : "Closed fist · nod it up and down once at the wrist";
            case "NO":
                return isRu
                    ? "Указательный и средний пальцы вытянуты · резко сгибайте их к большому пальцу дважды"
                    : "Extend index and middle fingers · quickly snap them down to meet your thumb twice";
            case "HELP":
                return isRu
                    ? "Кулак с поднятым большим пальцем · поднимайте кулак снизу вверх на открытой ладони"
                    : "Closed fist, thumb up · place fist on open palm, then lift both hands upward together";
            case "SORRY":
                return isRu
                    ? "Сжатый кулак · потирайте круговыми движениями по груди"
                    : "Closed fist · rub in small circles over your chest / heart area";
            case "GOOD":
                return isRu
                    ? "Кулак с поднятым большим пальцем вверх · держите неподвижно"
                    : "Make a fist · extend thumb upward · hold still (thumbs-up)";
            case "BAD":
                return isRu
                    ? "Кулак с большим пальцем вниз · держите неподвижно"
                    : "Make a fist · extend thumb downward · hold still (thumbs-down)";
            case "I LOVE YOU":
                return isRu
                    ? "Указательный палец, мизинец и большой палец вытянуты · держите неподвижно"
                    : "Extend index finger, pinky, and thumb · fold middle and ring fingers down · hold still";
            case "WELCOME":
                return isRu
                    ? "Открытая ладонь вверх · притяните руку к себе широким движением"
                    : "Open hand, palm up · sweep your arm inward toward your body";

            // ── Letters ────────────────────────────────────────────────────
            case "A":
                return isRu
                    ? "Сожмите кулак · большой палец сбоку (не поверх пальцев) · без движения"
                    : "Closed fist · thumb rests on the side of index finger, NOT over fingers · No motion";
            case "B":
                return isRu
                    ? "Все 4 пальца вместе и прямо вверх · большой палец прижат к ладони · без движения"
                    : "All 4 fingers straight up and pressed together · thumb folds flat across palm · No motion";
            case "C":
                return isRu
                    ? "Изогните все пальцы и большой палец в форме буквы C · как держите стакан"
                    : "Curve all fingers and thumb into a C-curve · like holding a large cup · No motion";
            case "D":
                return isRu
                    ? "Указательный палец вверх · остальные пальцы касаются большого, образуя O · без движения"
                    : "Index finger points straight up · middle, ring, pinky touch thumb forming an O-ring · No motion";
            case "E":
                return isRu
                    ? "Все пальцы согнуты крючком к ладони · большой палец подогнут под них · без движения"
                    : "All fingers hooked downward toward palm (like a claw) · thumb tucked under · No motion";
            case "F":
                return isRu
                    ? "Большой и указательный пальцы образуют кольцо (OK) · средний, безымянный, мизинец вверх"
                    : "Thumb and index tip touch forming an OK circle · middle, ring, pinky point straight up · No motion";
            case "G":
                return isRu
                    ? "Указательный палец и большой смотрят вбок вправо · остальные свёрнуты · без движения"
                    : "Index finger and thumb point sideways to the right (horizontal) · other fingers curled · No motion";
            case "H":
                return isRu
                    ? "Указательный и средний пальцы вместе смотрят вбок · остальные свёрнуты · без движения"
                    : "Index and middle fingers extended sideways together (horizontal) · other fingers curled · No motion";
            case "I":
                return isRu
                    ? "Только мизинец поднят вверх · остальные свёрнуты в кулак · без движения"
                    : "Only pinky finger points straight up · all other fingers form a fist · No motion";
            case "J":
                return isRu
                    ? "Начните как I (мизинец вверх) · нарисуйте букву J в воздухе мизинцем"
                    : "Start with I-hand (pinky up) · trace a J downward then hook left in the air";
            case "K":
                return isRu
                    ? "Указательный и средний пальцы вверх · большой палец поднят между ними · без движения"
                    : "Index and middle fingers point up · thumb points upward between them (not spread) · No motion";
            case "L":
                return isRu
                    ? "Указательный палец вверх · большой палец вбок · остальные свёрнуты · форма буквы L"
                    : "Index finger up + thumb pointing sideways = L-shape · other fingers curled · No motion";
            case "M":
                return isRu
                    ? "Указательный, средний и безымянный пальцы согнуты поверх большого · без движения"
                    : "Index, middle, ring fingers fold down over the thumb · pinky also curled · No motion";
            case "N":
                return isRu
                    ? "Указательный и средний пальцы согнуты поверх большого · без движения"
                    : "Index and middle fingers fold down over the thumb · ring and pinky also curled · No motion";
            case "O":
                return isRu
                    ? "Все пальцы и большой палец изогнуты, образуя форму O · без движения"
                    : "All fingers and thumb curve to meet at tips, forming a round O shape · No motion";
            case "P":
                return isRu
                    ? "Как K, но рука наклонена вниз · указательный и средний смотрят вниз · без движения"
                    : "Like K but rotated 90° downward — index and middle point downward · thumb sticks out · No motion";
            case "Q":
                return isRu
                    ? "Как G, но рука наклонена вниз · указательный и большой смотрят вниз · без движения"
                    : "Like G but rotated downward — index and thumb both point downward · No motion";
            case "R":
                return isRu
                    ? "Указательный и средний пальцы скрещены и смотрят вверх · без движения"
                    : "Index and middle fingers crossed over each other pointing upward · No motion";
            case "S":
                return isRu
                    ? "Сожмите кулак · большой палец перекрывает сверху все пальцы · без движения"
                    : "Closed fist · thumb wraps OVER the top of all four fingers · No motion";
            case "T":
                return isRu
                    ? "Сожмите кулак · большой палец торчит между указательным и средним · без движения"
                    : "Closed fist · thumb pushes UP between index and middle fingers · No motion";
            case "U":
                return isRu
                    ? "Указательный и средний пальцы вместе прямо вверх · без движения"
                    : "Index and middle fingers straight up, pressed together side by side · No motion";
            case "V":
                return isRu
                    ? "Указательный и средний пальцы разведены вверх · как знак мира · без движения"
                    : "Index and middle fingers point up and spread apart · like a peace / victory sign · No motion";
            case "W":
                return isRu
                    ? "Указательный, средний и безымянный пальцы разведены вверх · мизинец держит большой"
                    : "Index, middle, and ring fingers spread and point up · thumb holds down pinky · No motion";
            case "X":
                return isRu
                    ? "Указательный палец согнут крючком · остальные свёрнуты · без движения"
                    : "Index finger bends into a hook shape · all other fingers curled into fist · No motion";
            case "Y":
                return isRu
                    ? "Большой палец и мизинец вытянуты · остальные свёрнуты · как 'позвони мне'"
                    : "Thumb and pinky extend out · middle three fingers curl in · like 'hang loose' or 'call me'";
            case "Z":
                return isRu
                    ? "Указательный палец вытянут · нарисуйте Z в воздухе: вправо, по диагонали влево, вправо"
                    : "Index finger points out · trace Z in the air: right → diagonal down-left → right again";
            default:
                return sign;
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
