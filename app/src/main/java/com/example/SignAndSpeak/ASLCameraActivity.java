package com.example.SignAndSpeak;

import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.os.Bundle;
import android.Manifest;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ASLCameraActivity extends BaseActivity {

    private static final int REQUEST_CAMERA_PERMISSION = 200;
    private static final String TAG = "ASLCameraActivity";
    private static final long TTS_DEBOUNCE_MS = 2000;
    private static final int CONFIRM_FRAMES = 22;

    private PreviewView previewView;
    private TextView tvResult, tvResultSub, tvHoldTip, tvAccumulated, tvAccumulatedHint;
    private ProgressBar progressConfirm;
    private Button btnToggleCamera, btnSwitchCamera, btnBack, btnSpeak, btnAutoSpeak, btnClearText, btnModeToggle;

    private HandLandmarker handLandmarker;
    private boolean detectionRunning = true;
    private boolean autoSpeakEnabled = true;
    private boolean modeLettersOnly = false; // false = Letters+Words, true = Letters only
    private int cameraFacing = CameraSelector.LENS_FACING_FRONT;
    private String lastDetectedText = "";
    private String lastSpokenText = "";
    private long lastSpeakTime = 0;

    private ExecutorService cameraExecutor;
    private ASLAlphabetClassifier aslClassifier;
    private TextToSpeech tts;
    private boolean ttsReady = false;

    private HorizontalScrollView suggestionScrollView;
    private LinearLayout suggestionChipsLayout;

    private final StringBuilder translatedBuffer = new StringBuilder();
    private final List<String> gestureHistory = new ArrayList<>();
    private String holdingSign = "";
    private int holdFrameCount = 0;
    private boolean justConfirmed = false;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    // Common English words for AI-style prefix suggestions
    private static final String[] WORD_DICT = {
        "ABLE","ABOUT","ABOVE","ACROSS","AFTER","AGAIN","AGO","AGREE","ALL",
        "ALSO","ALWAYS","AND","ANGRY","ANIMAL","ANY","APPLE","ARE","AROUND",
        "ASK","AT","BABY","BACK","BALL","BATH","BE","BEAUTIFUL","BECAUSE",
        "BEEN","BEFORE","BEGIN","BETWEEN","BIG","BIRD","BOOK","BOTH","BOY",
        "BREAD","BUT","BUY","BY","CALL","CALM","CAN","CAR","CARE","CARRY",
        "CAT","CHANGE","CHILD","CHILDREN","CLEAN","CLOSE","COLOR","COME",
        "COOK","COULD","CRY","CUP","DAD","DAY","DINNER","DO","DOG","DONE",
        "DOOR","DOWN","DRAW","DRINK","DRIVE","EAR","EAT","EACH","EVERY",
        "EYE","FACE","FALL","FAMILY","FAST","FATHER","FEEL","FIND","FINE",
        "FINISH","FIRE","FIRST","FLOWER","FOOD","FOR","FRIEND","FROM",
        "FUN","GAME","GET","GIRL","GIVE","GO","GOOD","GREAT","GROW",
        "HAND","HAPPY","HARD","HAVE","HE","HEART","HELLO","HELP","HERE",
        "HIM","HIS","HOME","HOT","HOW","HURT","IF","IN","INTO","IS","IT",
        "ITS","JOB","JOIN","JUST","KEEP","KIND","KNOW","LARGE","LAST",
        "LATER","LAUGH","LEARN","LEFT","LETTER","LIGHT","LIKE","LITTLE",
        "LIVE","LONG","LOOK","LOVE","LUNCH","MAKE","MAN","MANY","MAY","ME",
        "MEET","MILK","MISS","MOM","MONEY","MORE","MORNING","MOTHER","MOVE",
        "MY","NAME","NEAR","NEED","NEW","NICE","NIGHT","NO","NOT","NOW",
        "OF","OFF","ON","ONE","OPEN","OR","OTHER","OUR","OUT","OVER",
        "PAIN","PAPA","PARK","PEOPLE","PLAY","PLEASE","PRETTY","PUT",
        "QUIET","READ","READY","REALLY","RED","RIGHT","RUN","SAD","SAY",
        "SCHOOL","SEE","SHARE","SHE","SICK","SIGN","SING","SLEEP","SLOW",
        "SMALL","SO","SOME","SORRY","SPEAK","STAND","START","STOP","STORY",
        "STUDY","SWIM","TAKE","TALK","TALL","TEACH","THAN","THANK","THAT",
        "THE","THEIR","THEM","THERE","THESE","THEY","THING","THINK","THIS",
        "TIME","TO","TODAY","TOGETHER","TOO","TOUCH","TREE","TRY","UNDER",
        "UP","US","USE","VERY","WAIT","WALK","WANT","WARM","WAS","WATCH",
        "WATER","WE","WERE","WHAT","WHEN","WHERE","WHICH","WHO","WHY",
        "WITH","WORD","WORK","WORLD","WOULD","WRITE","YEAR","YES","YOU","YOUR"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_asl_camera);

        previewView        = findViewById(R.id.previewView);
        tvResult           = findViewById(R.id.tvResult);
        tvResultSub        = findViewById(R.id.tvResultSub);
        tvHoldTip          = findViewById(R.id.tvHoldTip);
        tvAccumulated      = findViewById(R.id.tvAccumulated);
        tvAccumulatedHint  = findViewById(R.id.tvAccumulatedHint);
        progressConfirm    = findViewById(R.id.progressConfirm);
        btnToggleCamera    = findViewById(R.id.btnToggleCamera);
        btnSwitchCamera    = findViewById(R.id.btnSwitchCamera);
        btnBack            = findViewById(R.id.btnBack);
        btnSpeak           = findViewById(R.id.btnSpeak);
        btnAutoSpeak       = findViewById(R.id.btnAutoSpeak);
        btnClearText       = findViewById(R.id.btnClearText);
        btnModeToggle      = findViewById(R.id.btnModeToggle);
        suggestionScrollView  = findViewById(R.id.suggestionScrollView);
        suggestionChipsLayout = findViewById(R.id.suggestionChipsLayout);

        cameraExecutor = Executors.newSingleThreadExecutor();
        aslClassifier  = new ASLAlphabetClassifier();

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(Locale.US);
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA
                        && result != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
        } else {
            setupHandLandmarker();
            startCamera();
        }

        btnToggleCamera.setOnClickListener(v -> {
            detectionRunning = !detectionRunning;
            btnToggleCamera.setText(detectionRunning ? "⏸  Pause" : "▶  Resume");
            if (!detectionRunning) tvResult.setText("Detection paused");
        });

        btnSwitchCamera.setOnClickListener(v -> {
            cameraFacing = cameraFacing == CameraSelector.LENS_FACING_FRONT
                    ? CameraSelector.LENS_FACING_BACK
                    : CameraSelector.LENS_FACING_FRONT;
            startCamera();
        });

        btnSpeak.setOnClickListener(v -> speakAccumulated());

        btnAutoSpeak.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF4CAF50));
        btnAutoSpeak.setOnClickListener(v -> {
            autoSpeakEnabled = !autoSpeakEnabled;
            btnAutoSpeak.setText("Auto-Speak: " + (autoSpeakEnabled ? "ON" : "OFF"));
            btnAutoSpeak.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            autoSpeakEnabled ? 0xFF4CAF50 : 0xFF888888));
        });

        btnClearText.setOnClickListener(v -> deleteLastGesture());
        btnClearText.setOnLongClickListener(v -> { clearAll(); return true; });
        btnBack.setOnClickListener(v -> finish());
        btnModeToggle.setOnClickListener(v -> {
            modeLettersOnly = !modeLettersOnly;
            btnModeToggle.setText(modeLettersOnly
                    ? getString(R.string.mode_letters)
                    : getString(R.string.mode_words));
            btnModeToggle.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            modeLettersOnly ? 0xCC7B52AB : 0xCC334155));
            // Clear buffered text and reset when mode changes mid-session
            holdingSign    = "";
            holdFrameCount = 0;
            justConfirmed  = false;
            progressConfirm.setProgress(0);
            tvHoldTip.setText(modeLettersOnly
                    ? "Letters mode: only A–Z letters are recognized"
                    : "Letters + Words mode: recognizes A–Z and words like HELLO");
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                setupHandLandmarker();
                startCamera();
            } else {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void setupHandLandmarker() {
        try {
            BaseOptions baseOptions = BaseOptions.builder()
                    .setModelAssetPath("hand_landmarker.task")
                    .build();

            HandLandmarker.HandLandmarkerOptions options =
                    HandLandmarker.HandLandmarkerOptions.builder()
                            .setBaseOptions(baseOptions)
                            .setRunningMode(RunningMode.LIVE_STREAM)
                            .setNumHands(2)
                            .setMinHandDetectionConfidence(0.5f)
                            .setMinHandPresenceConfidence(0.5f)
                            .setMinTrackingConfidence(0.5f)
                            .setResultListener(this::onHandLandmarkerResult)
                            .setErrorListener(error -> runOnUiThread(() ->
                                    Log.e(TAG, "HandLandmarker error: " + error.getMessage())))
                            .build();

            handLandmarker = HandLandmarker.createFromOptions(this, options);
        } catch (Exception e) {
            Log.e(TAG, "Error initializing HandLandmarker", e);
            Toast.makeText(this, "Hand detection init failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void onHandLandmarkerResult(HandLandmarkerResult result, MPImage mpImage) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;

            String detected = "";
            if (result != null && result.landmarks() != null && !result.landmarks().isEmpty()) {
                detected = aslClassifier.classifyHandLandmarks(result.landmarks());
            }

            lastDetectedText = detected;

            // In letters-only mode, reject any result longer than 1 character
            if (modeLettersOnly && detected.length() > 1 && !detected.equals("No hand detected")) {
                detected = "?";
            }

            boolean isValid = !detected.isEmpty()
                    && !detected.equals("?")
                    && !detected.contains("|");

            if (detected.isEmpty()) {
                tvResult.setText("No hand");
                tvResultSub.setText("Frame your hand in the center · keep all fingers visible");
                tvHoldTip.setTextColor(0x88FFFFFF);
                tvHoldTip.setText("Point your hand at the camera — A–Z letters or words like HELLO");
            } else if (!isValid) {
                tvResult.setText(detected);
                tvResultSub.setText("Sign not recognized — try spreading your fingers more clearly");
                tvHoldTip.setTextColor(0xAAFFD180);
                tvHoldTip.setText("Adjust your hand: face your palm toward the camera and spread fingers");
            }

            if (isValid) {
                if (detected.equals(holdingSign)) {
                    if (!justConfirmed) {
                        holdFrameCount++;
                    }
                    int prog = (int) (holdFrameCount * 100.0f / CONFIRM_FRAMES);
                    progressConfirm.setProgress(Math.min(prog, 100));

                    if (!justConfirmed && holdFrameCount >= CONFIRM_FRAMES) {
                        justConfirmed = true;
                        appendToBuffer(detected);
                    } else if (!justConfirmed) {
                        tvResult.setText(detected);
                        tvResultSub.setText("Keep your wrist still — don't rotate or move your hand");
                        tvHoldTip.setTextColor(0xFFFFB74D);
                        tvHoldTip.setText("Locking in «" + detected + "»… " + Math.min(prog, 100) + "% — almost there!");
                    }
                } else {
                    holdingSign    = detected;
                    holdFrameCount = 1;
                    justConfirmed  = false;
                    progressConfirm.setProgress(0);
                    tvResult.setText(detected);
                    tvResultSub.setText("Hold this position without rotating your wrist");
                    tvHoldTip.setTextColor(0xFFFFE082);
                    tvHoldTip.setText("Sign «" + detected + "» detected — hold it still for ~1 second");
                }
            } else {
                holdingSign    = "";
                holdFrameCount = 0;
                justConfirmed  = false;
                progressConfirm.setProgress(0);
            }

            if (!detected.isEmpty() && autoSpeakEnabled && !detected.equals(lastSpokenText)) {
                long now = SystemClock.elapsedRealtime();
                if (now - lastSpeakTime >= TTS_DEBOUNCE_MS) {
                    lastSpokenText = detected;
                    lastSpeakTime  = now;
                    speakText(detected);
                }
            }
        });
    }

    private void appendToBuffer(String sign) {
        gestureHistory.add(sign);
        if (sign.length() == 1) {
            translatedBuffer.append(sign);
        } else {
            if (translatedBuffer.length() > 0
                    && translatedBuffer.charAt(translatedBuffer.length() - 1) != ' ') {
                translatedBuffer.append(' ');
            }
            translatedBuffer.append(sign).append(' ');
        }

        String display = translatedBuffer.toString().trim();
        tvAccumulated.setText(display);
        tvAccumulatedHint.setVisibility(View.GONE);
        tvAccumulated.setVisibility(View.VISIBLE);

        tvAccumulated.animate().scaleX(1.22f).scaleY(1.22f).setDuration(85).withEndAction(() ->
                tvAccumulated.animate().scaleX(1f).scaleY(1f).setDuration(170).start()
        ).start();

        tvResultSub.setText("Added! Sign the next letter or tap ⌫ to undo this one");
        tvHoldTip.setTextColor(0xFF81C784);
        tvHoldTip.setText("✓ «" + sign + "» locked in! Keep signing or tap ⌫ to undo");

        uiHandler.postDelayed(() -> {
            tvResultSub.setText("Frame your hand in the center · keep all fingers visible");
            tvHoldTip.setTextColor(0x88FFFFFF);
            tvHoldTip.setText("Show the next sign, or tap 🔊 Speak to hear your text");
        }, 1500);

        progressConfirm.setProgress(0);
        updateSuggestions();
    }

    /** Remove only the last confirmed gesture from the buffer. Long-press = clear all. */
    private void deleteLastGesture() {
        if (gestureHistory.isEmpty()) return;
        gestureHistory.remove(gestureHistory.size() - 1);
        rebuildBuffer();
        String display = translatedBuffer.toString().trim();
        if (display.isEmpty()) {
            tvAccumulated.setVisibility(View.GONE);
            tvAccumulatedHint.setVisibility(View.VISIBLE);
            clearSuggestions();
        } else {
            tvAccumulated.setText(display);
            updateSuggestions();
        }
    }

    /** Clear all signed text (long-press on ⌫). */
    private void clearAll() {
        gestureHistory.clear();
        translatedBuffer.setLength(0);
        tvAccumulated.setText("");
        tvAccumulated.setVisibility(View.GONE);
        tvAccumulatedHint.setVisibility(View.VISIBLE);
        clearSuggestions();
        holdingSign    = "";
        holdFrameCount = 0;
        justConfirmed  = false;
        progressConfirm.setProgress(0);
        tvResult.setText("ASL Camera");
        tvResultSub.setText("Show your hand to start");
        tvHoldTip.setTextColor(0x88FFFFFF);
        tvHoldTip.setText("Point your hand at the camera — A–Z letters or words like HELLO");
    }

    /** Rebuild translatedBuffer from gestureHistory (used after delete/suggestion). */
    private void rebuildBuffer() {
        translatedBuffer.setLength(0);
        for (String g : gestureHistory) {
            if (g.length() == 1) {
                translatedBuffer.append(g);
            } else {
                if (translatedBuffer.length() > 0
                        && translatedBuffer.charAt(translatedBuffer.length() - 1) != ' ') {
                    translatedBuffer.append(' ');
                }
                translatedBuffer.append(g).append(' ');
            }
        }
    }

    // ── AI Word Suggestions ───────────────────────────────────────────────────

    private void updateSuggestions() {
        String text = translatedBuffer.toString();
        int lastSpace = text.lastIndexOf(' ');
        String prefix = (lastSpace >= 0 ? text.substring(lastSpace + 1) : text).trim();

        if (prefix.isEmpty()) { clearSuggestions(); return; }

        List<String> suggestions = getSuggestions(prefix.toUpperCase(Locale.US));
        if (suggestions.isEmpty()) { clearSuggestions(); return; }

        suggestionScrollView.setVisibility(View.VISIBLE);
        suggestionChipsLayout.removeAllViews();
        for (String word : suggestions) {
            suggestionChipsLayout.addView(makeChip(word));
        }
    }

    private Button makeChip(String word) {
        Button chip = new Button(this);
        chip.setText(word);
        chip.setTextSize(12f);
        chip.setTextColor(0xFFFFFFFF);
        chip.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xCC334155));
        chip.setStateListAnimator(null);
        int hPad = dp(14), vPad = dp(6);
        chip.setPadding(hPad, vPad, hPad, vPad);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 0, dp(8), 0);
        chip.setLayoutParams(p);
        chip.setOnClickListener(v -> applySuggestion(word));
        return chip;
    }

    private void applySuggestion(String word) {
        // Remove trailing single-letter gestures (the partial word being spelled)
        while (!gestureHistory.isEmpty()
                && gestureHistory.get(gestureHistory.size() - 1).length() == 1) {
            gestureHistory.remove(gestureHistory.size() - 1);
        }
        gestureHistory.add(word);
        rebuildBuffer();
        tvAccumulated.setText(translatedBuffer.toString().trim());
        tvAccumulated.setVisibility(View.VISIBLE);
        tvAccumulatedHint.setVisibility(View.GONE);
        clearSuggestions();
    }

    private List<String> getSuggestions(String prefix) {
        List<String> out = new ArrayList<>();
        for (String w : WORD_DICT) {
            if (w.startsWith(prefix) && !w.equals(prefix)) {
                out.add(w);
                if (out.size() >= 4) break;
            }
        }
        return out;
    }

    private void clearSuggestions() {
        suggestionScrollView.setVisibility(View.GONE);
        suggestionChipsLayout.removeAllViews();
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void speakAccumulated() {
        String text = translatedBuffer.toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, "Sign some letters first to build text", Toast.LENGTH_SHORT).show();
            return;
        }
        speakText(text);
    }

    private void speakText(String text) {
        if (!ttsReady || text == null || text.trim().isEmpty()) return;
        String cleanText = text.replaceAll("[^\\p{L}\\p{N}\\s]", "").trim();
        if (!cleanText.isEmpty()) {
            tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "asl_result");
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, image -> {
                    if (detectionRunning && handLandmarker != null) {
                        try {
                            Bitmap bitmap = imageProxyToBitmap(image);
                            if (bitmap != null) {
                                MPImage mpImage = new BitmapImageBuilder(bitmap).build();
                                handLandmarker.detectAsync(mpImage,
                                        image.getImageInfo().getTimestamp());
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error processing image", e);
                        }
                    }
                    image.close();
                });

                CameraSelector cameraSelector = new CameraSelector.Builder()
                        .requireLensFacing(cameraFacing)
                        .build();

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);

            } catch (Exception e) {
                Log.e(TAG, "Failed to start camera", e);
                runOnUiThread(() -> Toast.makeText(this, "Failed to start camera", Toast.LENGTH_SHORT).show());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private Bitmap imageProxyToBitmap(ImageProxy image) {
        try {
            ImageProxy.PlaneProxy[] planes = image.getPlanes();
            ByteBuffer yBuffer = planes[0].getBuffer();
            ByteBuffer uBuffer = planes[1].getBuffer();
            ByteBuffer vBuffer = planes[2].getBuffer();

            int ySize = yBuffer.remaining();
            int uSize = uBuffer.remaining();
            int vSize = vBuffer.remaining();

            byte[] nv21 = new byte[ySize + uSize + vSize];
            yBuffer.get(nv21, 0, ySize);
            vBuffer.get(nv21, ySize, vSize);
            uBuffer.get(nv21, ySize + vSize, uSize);

            YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21,
                    image.getWidth(), image.getHeight(), null);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            yuvImage.compressToJpeg(
                    new Rect(0, 0, image.getWidth(), image.getHeight()), 90, out);
            byte[] imageBytes = out.toByteArray();

            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);

            int rotation = image.getImageInfo().getRotationDegrees();
            if (bitmap != null && rotation != 0) {
                Matrix matrix = new Matrix();
                matrix.postRotate(rotation);
                bitmap = Bitmap.createBitmap(bitmap, 0, 0,
                        bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            }
            return bitmap;
        } catch (Exception e) {
            Log.e(TAG, "Error converting image", e);
            return null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        uiHandler.removeCallbacksAndMessages(null);
        if (handLandmarker != null) handLandmarker.close();
        if (cameraExecutor != null) cameraExecutor.shutdown();
        if (tts != null) { tts.stop(); tts.shutdown(); }
    }
}
