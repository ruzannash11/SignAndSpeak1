package com.example.menu1;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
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
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.widget.Button;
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
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ASLCameraActivity extends AppCompatActivity {

    private static final int REQUEST_CAMERA_PERMISSION = 200;
    private static final String TAG = "ASLCameraActivity";
    private static final long TTS_DEBOUNCE_MS = 2000;

    private PreviewView previewView;
    private TextView tvResult;
    private Button btnToggleCamera, btnSwitchCamera, btnBack, btnSpeak, btnAutoSpeak;

    private HandLandmarker handLandmarker;
    private boolean detectionRunning = true;
    private boolean autoSpeakEnabled = true;
    private int cameraFacing = CameraSelector.LENS_FACING_FRONT;
    private String lastDetectedText = "";
    private String lastSpokenText = "";
    private long lastSpeakTime = 0;

    private ExecutorService cameraExecutor;
    private ASLAlphabetClassifier aslClassifier;
    private TextToSpeech tts;
    private boolean ttsReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_asl_camera);

        previewView = findViewById(R.id.previewView);
        tvResult = findViewById(R.id.tvResult);
        btnToggleCamera = findViewById(R.id.btnToggleCamera);
        btnSwitchCamera = findViewById(R.id.btnSwitchCamera);
        btnBack = findViewById(R.id.btnBack);
        btnSpeak = findViewById(R.id.btnSpeak);
        btnAutoSpeak = findViewById(R.id.btnAutoSpeak);

        cameraExecutor = Executors.newSingleThreadExecutor();
        aslClassifier = new ASLAlphabetClassifier();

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
            btnToggleCamera.setText(detectionRunning ? "Pause" : "Resume");
            if (!detectionRunning) tvResult.setText("Detection paused");
        });

        btnSwitchCamera.setOnClickListener(v -> {
            cameraFacing = cameraFacing == CameraSelector.LENS_FACING_FRONT
                    ? CameraSelector.LENS_FACING_BACK
                    : CameraSelector.LENS_FACING_FRONT;
            startCamera();
        });

        btnSpeak.setOnClickListener(v -> speakText(lastDetectedText));

        btnAutoSpeak.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(0xFF4CAF50));

        btnAutoSpeak.setOnClickListener(v -> {
            autoSpeakEnabled = !autoSpeakEnabled;
            btnAutoSpeak.setText("Auto-Speak: " + (autoSpeakEnabled ? "ON" : "OFF"));
            btnAutoSpeak.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                    autoSpeakEnabled ? 0xFF4CAF50 : 0xFF888888));
        });

        btnBack.setOnClickListener(v -> finish());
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
            if (result != null && result.landmarks() != null && !result.landmarks().isEmpty()) {
                String detected = aslClassifier.classifyHandLandmarks(result.landmarks());
                lastDetectedText = detected;
                tvResult.setText(detected);

                if (autoSpeakEnabled && !detected.equals(lastSpokenText)) {
                    long now = SystemClock.elapsedRealtime();
                    if (now - lastSpeakTime >= TTS_DEBOUNCE_MS) {
                        lastSpokenText = detected;
                        lastSpeakTime = now;
                        speakText(detected);
                    }
                }
            } else {
                tvResult.setText("No hand detected — show hand to camera");
                lastDetectedText = "";
            }
        });
    }

    private void speakText(String text) {
        if (!ttsReady || text == null || text.trim().isEmpty()) return;
        // Strip emojis for cleaner speech output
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
        if (handLandmarker != null) handLandmarker.close();
        if (cameraExecutor != null) cameraExecutor.shutdown();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
    }
}
