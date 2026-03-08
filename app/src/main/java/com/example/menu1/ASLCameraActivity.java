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
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.os.Bundle;
import android.Manifest;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ASLCameraActivity extends AppCompatActivity {

    private static final int REQUEST_CAMERA_PERMISSION = 200;

    private PreviewView previewView;
    private TextView tvResult;
    private Button btnToggleCamera;
    private Button btnSwitchCamera;
    private Button btnTranslate; // Add translate button

    private HandLandmarker handLandmarker;
    private boolean detectionRunning = true;
    private int cameraFacing = CameraSelector.LENS_FACING_FRONT;
    private String lastDetectedText = "No hands detected";

    private ExecutorService cameraExecutor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_asl_camera);

        previewView = findViewById(R.id.previewView);
        tvResult = findViewById(R.id.tvResult);
        btnToggleCamera = findViewById(R.id.btnToggleCamera);
        btnSwitchCamera = findViewById(R.id.btnSwitchCamera);
        btnTranslate = findViewById(R.id.btnTranslate); // Initialize translate button

        cameraExecutor = Executors.newSingleThreadExecutor();

        // Check camera permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    REQUEST_CAMERA_PERMISSION);
        } else {
            setupHandLandmarker();
            startCamera();
        }

        btnToggleCamera.setOnClickListener(v -> {
            detectionRunning = !detectionRunning;
            btnToggleCamera.setText(detectionRunning ? "Pause Detection" : "Resume Detection");
        });

        btnSwitchCamera.setOnClickListener(v -> {
            cameraFacing = cameraFacing == CameraSelector.LENS_FACING_FRONT
                    ? CameraSelector.LENS_FACING_BACK
                    : CameraSelector.LENS_FACING_FRONT;
            startCamera();
        });

        // Add translate button click listener
        btnTranslate.setOnClickListener(v -> {
            // Show translation dialog
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("ASL Translation")
                    .setMessage(lastDetectedText)
                    .setPositiveButton("OK", null)
                    .show();
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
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
                            .setResultListener((result, mpImage) -> {
                                runOnUiThread(() -> {
                                    if (result != null && result.landmarks() != null && !result.landmarks().isEmpty()) {
                                        int handCount = result.landmarks().size();
                                        String detectedText = "Hands detected: " + handCount;
                                        tvResult.setText(detectedText);
                                        lastDetectedText = detectedText;

                                        // Here you would add ASL letter recognition logic
                                        // For now, it just shows hand count
                                    } else {
                                        tvResult.setText("No hands detected");
                                        lastDetectedText = "No hands detected";
                                    }
                                });
                            })
                            .setErrorListener(error -> runOnUiThread(() ->
                                    Toast.makeText(this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show()
                            ))
                            .build();

            handLandmarker = HandLandmarker.createFromOptions(this, options);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error initializing HandLandmarker: " + e.getMessage(), Toast.LENGTH_LONG).show();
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
                        Bitmap bitmap = imageProxyToBitmap(image);
                        if (bitmap != null) {
                            try {
                                // Convert Bitmap to MPImage (MediaPipe Image format)
                                MPImage mpImage = new BitmapImageBuilder(bitmap).build();
                                // Use detectAsync for LIVE_STREAM mode
                                handLandmarker.detectAsync(mpImage, image.getImageInfo().getTimestamp());
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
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
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this, "Failed to start camera: " + e.getMessage(), Toast.LENGTH_SHORT).show());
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

            YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21, image.getWidth(), image.getHeight(), null);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            yuvImage.compressToJpeg(new Rect(0, 0, image.getWidth(), image.getHeight()), 100, out);
            byte[] imageBytes = out.toByteArray();

            return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handLandmarker != null) {
            handLandmarker.close();
        }
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
    }
}