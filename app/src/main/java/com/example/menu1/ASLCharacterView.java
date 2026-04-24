package com.example.menu1;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class ASLCharacterView extends View {

    // Paints for different body parts
    private Paint skinPaint, skinShadowPaint;
    private Paint shirtPaint, shirtShadowPaint;
    private Paint pantsPaint, pantsShadowPaint;
    private Paint hairPaint, hairHighlightPaint;
    private Paint eyeWhitePaint, eyeIrisPaint, eyePupilPaint;
    private Paint eyebrowPaint, mouthPaint, teethPaint;
    private Paint nosePaint, cheekPaint;
    private Paint palmPaint, fingerPaint;
    private Paint armPaint, neckPaint;
    private Paint textPaint;

    // Position variables
    private float centerX, centerY;
    private float headSize = 220;
    private float bodyHeight = 280;
    private float armLength = 200;

    // Joint positions
    private float leftShoulderX, leftShoulderY;
    private float rightShoulderX, rightShoulderY;
    private float leftElbowX, leftElbowY;
    private float rightElbowX, rightElbowY;
    private float leftHandX, leftHandY;
    private float rightHandX, rightHandY;

    // Animation
    private float waveAngle = 0;
    private float headTilt = 0;
    private float blinkState = 0;
    private boolean isAnimating = false;
    private ValueAnimator waveAnimator, blinkAnimator, headAnimator;

    private String currentSign = "A";
    private long lastBlinkTime = 0;

    public ASLCharacterView(Context context) {
        super(context);
        init();
    }

    public ASLCharacterView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        // Skin with gradient
        skinPaint = new Paint();
        skinPaint.setColor(Color.parseColor("#FDBCB4"));
        skinPaint.setStyle(Paint.Style.FILL);
        skinPaint.setAntiAlias(true);

        skinShadowPaint = new Paint();
        skinShadowPaint.setColor(Color.parseColor("#E8A598"));
        skinShadowPaint.setStyle(Paint.Style.FILL);
        skinShadowPaint.setAntiAlias(true);

        // Shirt
        shirtPaint = new Paint();
        shirtPaint.setColor(Color.parseColor("#4A90D9"));
        shirtPaint.setStyle(Paint.Style.FILL);
        shirtPaint.setAntiAlias(true);

        shirtShadowPaint = new Paint();
        shirtShadowPaint.setColor(Color.parseColor("#3A7BC8"));
        shirtShadowPaint.setStyle(Paint.Style.FILL);
        shirtShadowPaint.setAntiAlias(true);

        // Pants
        pantsPaint = new Paint();
        pantsPaint.setColor(Color.parseColor("#2C3E50"));
        pantsPaint.setStyle(Paint.Style.FILL);
        pantsPaint.setAntiAlias(true);

        pantsShadowPaint = new Paint();
        pantsShadowPaint.setColor(Color.parseColor("#1A2530"));
        pantsShadowPaint.setStyle(Paint.Style.FILL);
        pantsShadowPaint.setAntiAlias(true);

        // Hair
        hairPaint = new Paint();
        hairPaint.setColor(Color.parseColor("#4A2F1D"));
        hairPaint.setStyle(Paint.Style.FILL);
        hairPaint.setAntiAlias(true);

        hairHighlightPaint = new Paint();
        hairHighlightPaint.setColor(Color.parseColor("#6B442A"));
        hairHighlightPaint.setStyle(Paint.Style.FILL);
        hairHighlightPaint.setAntiAlias(true);

        // Eyes
        eyeWhitePaint = new Paint();
        eyeWhitePaint.setColor(Color.WHITE);
        eyeWhitePaint.setStyle(Paint.Style.FILL);
        eyeWhitePaint.setAntiAlias(true);

        eyeIrisPaint = new Paint();
        eyeIrisPaint.setColor(Color.parseColor("#5D4037"));
        eyeIrisPaint.setStyle(Paint.Style.FILL);
        eyeIrisPaint.setAntiAlias(true);

        eyePupilPaint = new Paint();
        eyePupilPaint.setColor(Color.BLACK);
        eyePupilPaint.setStyle(Paint.Style.FILL);
        eyePupilPaint.setAntiAlias(true);

        // Eyebrows
        eyebrowPaint = new Paint();
        eyebrowPaint.setColor(Color.parseColor("#4A2F1D"));
        eyebrowPaint.setStyle(Paint.Style.STROKE);
        eyebrowPaint.setStrokeWidth(8f);
        eyebrowPaint.setAntiAlias(true);

        // Mouth
        mouthPaint = new Paint();
        mouthPaint.setColor(Color.parseColor("#C0392B"));
        mouthPaint.setStyle(Paint.Style.FILL);
        mouthPaint.setAntiAlias(true);

        teethPaint = new Paint();
        teethPaint.setColor(Color.WHITE);
        teethPaint.setStyle(Paint.Style.FILL);
        teethPaint.setAntiAlias(true);

        // Nose
        nosePaint = new Paint();
        nosePaint.setColor(Color.parseColor("#E8A598"));
        nosePaint.setStyle(Paint.Style.FILL);
        nosePaint.setAntiAlias(true);

        // Cheeks
        cheekPaint = new Paint();
        cheekPaint.setColor(Color.parseColor("#FFB6C1"));
        cheekPaint.setStyle(Paint.Style.FILL);
        cheekPaint.setAntiAlias(true);

        // Hands
        palmPaint = new Paint();
        palmPaint.setColor(Color.parseColor("#FDBCB4"));
        palmPaint.setStyle(Paint.Style.FILL);
        palmPaint.setAntiAlias(true);

        fingerPaint = new Paint();
        fingerPaint.setColor(Color.parseColor("#FDBCB4"));
        fingerPaint.setStyle(Paint.Style.FILL);
        fingerPaint.setAntiAlias(true);

        // Arms and neck
        armPaint = new Paint();
        armPaint.setColor(Color.parseColor("#4A90D9"));
        armPaint.setStyle(Paint.Style.STROKE);
        armPaint.setStrokeWidth(65f);
        armPaint.setStrokeCap(Paint.Cap.ROUND);
        armPaint.setAntiAlias(true);

        neckPaint = new Paint();
        neckPaint.setColor(Color.parseColor("#FDBCB4"));
        neckPaint.setStyle(Paint.Style.FILL);
        neckPaint.setAntiAlias(true);

        // Text
        textPaint = new Paint();
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(55f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setShadowLayer(8, 3, 3, Color.BLACK);

        setupAnimations();
    }

    private void setupAnimations() {
        // Wave animation
        waveAnimator = ValueAnimator.ofFloat(-50f, 50f);
        waveAnimator.setDuration(500);
        waveAnimator.setRepeatMode(ValueAnimator.REVERSE);
        waveAnimator.setRepeatCount(-1);
        waveAnimator.addUpdateListener(a -> {
            waveAngle = (float) a.getAnimatedValue();
            if (isAnimating) invalidate();
        });

        // Blink animation
        blinkAnimator = ValueAnimator.ofFloat(0f, 1f);
        blinkAnimator.setDuration(150);
        blinkAnimator.setRepeatCount(0);
        blinkAnimator.addUpdateListener(a -> {
            blinkState = (float) a.getAnimatedValue();
            invalidate();
        });

        // Head tilt animation
        headAnimator = ValueAnimator.ofFloat(-5f, 5f);
        headAnimator.setDuration(2000);
        headAnimator.setRepeatMode(ValueAnimator.REVERSE);
        headAnimator.setRepeatCount(-1);
        headAnimator.addUpdateListener(a -> {
            headTilt = (float) a.getAnimatedValue();
            invalidate();
        });
    }

    private void triggerBlink() {
        if (blinkAnimator.isRunning()) return;
        blinkAnimator.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        centerX = w / 2f;
        centerY = h * 0.32f;

        leftShoulderX = centerX - 130;
        leftShoulderY = centerY + 150;
        rightShoulderX = centerX + 130;
        rightShoulderY = centerY + 150;

        leftElbowX = leftShoulderX - 100;
        leftElbowY = leftShoulderY + 140;
        rightElbowX = rightShoulderX + 100;
        rightElbowY = rightShoulderY + 100;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        drawBody(canvas);
        drawLegs(canvas);
        drawArms(canvas);
        drawNeck(canvas);
        drawHead(canvas);
        drawFace(canvas);
        drawHair(canvas);
        drawHands(canvas);
        drawSignText(canvas);

        // Auto blink every 3 seconds
        long now = System.currentTimeMillis();
        if (now - lastBlinkTime > 3000) {
            lastBlinkTime = now;
            triggerBlink();
        }
    }

    private void drawBody(Canvas canvas) {
        float bodyTop = centerY + 95;
        float bodyBottom = centerY + 350;
        float bodyLeft = centerX - 130;
        float bodyRight = centerX + 130;

        // Main body
        RectF body = new RectF(bodyLeft, bodyTop, bodyRight, bodyBottom);
        canvas.drawRoundRect(body, 80, 80, shirtPaint);

        // Shadow on right side
        RectF shadow = new RectF(bodyRight - 60, bodyTop, bodyRight, bodyBottom);
        canvas.drawRoundRect(shadow, 80, 80, shirtShadowPaint);

        // Collar
        Path collar = new Path();
        collar.moveTo(centerX - 60, bodyTop);
        collar.lineTo(centerX, bodyTop + 50);
        collar.lineTo(centerX + 60, bodyTop);
        canvas.drawPath(collar, shirtShadowPaint);

        // Belt
        Paint beltPaint = new Paint();
        beltPaint.setColor(Color.parseColor("#1A1A2E"));
        beltPaint.setStyle(Paint.Style.FILL);
        RectF belt = new RectF(bodyLeft + 20, bodyBottom - 35, bodyRight - 20, bodyBottom - 15);
        canvas.drawRoundRect(belt, 10, 10, beltPaint);
    }

    private void drawLegs(Canvas canvas) {
        float legStartY = centerY + 340;
        float legEndY = centerY + 490;

        // Left leg
        RectF leftLeg = new RectF(centerX - 110, legStartY, centerX - 30, legEndY);
        canvas.drawRoundRect(leftLeg, 40, 40, pantsPaint);

        // Right leg
        RectF rightLeg = new RectF(centerX + 30, legStartY, centerX + 110, legEndY);
        canvas.drawRoundRect(rightLeg, 40, 40, pantsPaint);

        // Shoes
        Paint shoePaint = new Paint();
        shoePaint.setColor(Color.parseColor("#1A1A2E"));
        shoePaint.setStyle(Paint.Style.FILL);

        canvas.drawOval(centerX - 120, legEndY - 20, centerX - 20, legEndY + 10, shoePaint);
        canvas.drawOval(centerX + 20, legEndY - 20, centerX + 120, legEndY + 10, shoePaint);
    }

    private void drawArms(Canvas canvas) {
        float wave = isAnimating ? waveAngle : 0;

        // Left arm
        canvas.drawLine(leftShoulderX, leftShoulderY, leftElbowX, leftElbowY, armPaint);
        canvas.drawLine(leftElbowX, leftElbowY, leftHandX, leftHandY, armPaint);

        // Right arm with wave
        float rightHandWaveX = rightShoulderX + 180 + wave;
        float rightHandWaveY = rightShoulderY + 80;
        rightHandX = rightHandWaveX;
        rightHandY = rightHandWaveY;

        canvas.drawLine(rightShoulderX, rightShoulderY, rightElbowX + wave * 0.3f, rightElbowY, armPaint);
        canvas.drawLine(rightElbowX + wave * 0.3f, rightElbowY, rightHandX, rightHandY, armPaint);

        leftHandX = leftElbowX - 80;
        leftHandY = leftElbowY + 40;
    }

    private void drawNeck(Canvas canvas) {
        RectF neck = new RectF(centerX - 30, centerY + 65, centerX + 30, centerY + 100);
        canvas.drawRoundRect(neck, 20, 20, neckPaint);
    }

    private void drawHead(Canvas canvas) {
        float headY = centerY + headTilt;
        canvas.drawCircle(centerX, headY, headSize, skinPaint);

        // Head shadow
        RadialGradient gradient = new RadialGradient(
                centerX + 50, headY - 50, headSize,
                new int[]{0x00000000, 0x22000000},
                null, Shader.TileMode.CLAMP
        );
        Paint shadowPaint = new Paint();
        shadowPaint.setShader(gradient);
        canvas.drawCircle(centerX, headY, headSize, shadowPaint);
    }

    private void drawFace(Canvas canvas) {
        float headY = centerY + headTilt;
        float eyeY = headY - 25;
        float blink = blinkState > 0.5f ? 0 : 1;

        // Eyebrows
        canvas.drawLine(centerX - 85, eyeY - 35, centerX - 45, eyeY - 45, eyebrowPaint);
        canvas.drawLine(centerX + 45, eyeY - 45, centerX + 85, eyeY - 35, eyebrowPaint);

        // Eye whites
        canvas.drawCircle(centerX - 70, eyeY, 28, eyeWhitePaint);
        canvas.drawCircle(centerX + 70, eyeY, 28, eyeWhitePaint);

        // Iris
        canvas.drawCircle(centerX - 70, eyeY, 18, eyeIrisPaint);
        canvas.drawCircle(centerX + 70, eyeY, 18, eyeIrisPaint);

        // Pupils
        canvas.drawCircle(centerX - 70, eyeY, 10, eyePupilPaint);
        canvas.drawCircle(centerX + 70, eyeY, 10, eyePupilPaint);

        // Eye shine
        Paint shinePaint = new Paint();
        shinePaint.setColor(Color.WHITE);
        shinePaint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(centerX - 78, eyeY - 8, 6, shinePaint);
        canvas.drawCircle(centerX + 62, eyeY - 8, 6, shinePaint);

        // Blink effect
        if (blink < 1) {
            Paint blinkPaint = new Paint();
            blinkPaint.setColor(Color.parseColor("#FDBCB4"));
            blinkPaint.setStyle(Paint.Style.FILL);
            canvas.drawRect(centerX - 98, eyeY - 30, centerX - 42, eyeY + 30, blinkPaint);
            canvas.drawRect(centerX + 42, eyeY - 30, centerX + 98, eyeY + 30, blinkPaint);
        }

        // Nose
        Path nose = new Path();
        nose.moveTo(centerX, headY + 5);
        nose.lineTo(centerX - 20, headY + 28);
        nose.lineTo(centerX + 20, headY + 28);
        canvas.drawPath(nose, nosePaint);

        // Cheeks
        canvas.drawCircle(centerX - 100, headY + 20, 25, cheekPaint);
        canvas.drawCircle(centerX + 100, headY + 20, 25, cheekPaint);

        // Mouth
        Path mouth = new Path();
        mouth.moveTo(centerX - 55, headY + 45);
        mouth.quadTo(centerX, headY + 85, centerX + 55, headY + 45);
        canvas.drawPath(mouth, mouthPaint);

        // Teeth
        RectF teeth = new RectF(centerX - 30, headY + 48, centerX + 30, headY + 68);
        canvas.drawRoundRect(teeth, 10, 10, teethPaint);
    }

    private void drawHair(Canvas canvas) {
        float headY = centerY + headTilt;

        // Main hair
        Path hair = new Path();
        hair.addArc(centerX - headSize - 10, headY - headSize - 15,
                centerX + headSize + 10, headY + headSize * 0.2f, 0, 180);
        canvas.drawPath(hair, hairPaint);

        // Hair strands
        Paint strandPaint = new Paint();
        strandPaint.setColor(Color.parseColor("#6B442A"));
        strandPaint.setStyle(Paint.Style.STROKE);
        strandPaint.setStrokeWidth(4f);

        for (int i = -60; i <= 60; i += 20) {
            canvas.drawLine(centerX + i, headY - headSize + 20,
                    centerX + i + 10, headY - headSize + 50, strandPaint);
        }
    }

    private void drawHands(Canvas canvas) {
        // Draw palms
        canvas.drawCircle(leftHandX, leftHandY, 55, palmPaint);
        canvas.drawCircle(rightHandX, rightHandY, 55, palmPaint);

        float x = rightHandX;
        float y = rightHandY;

        // Draw fingers based on sign
        switch (currentSign) {
            case "A":
                drawFist(canvas, x, y);
                break;
            case "B":
                drawOpenHand(canvas, x, y);
                break;
            case "C":
                drawCHand(canvas, x, y);
                break;
            case "D":
                drawPointingHand(canvas, x, y);
                break;
            case "L":
                drawLHand(canvas, x, y);
                break;
            case "V":
                drawVHand(canvas, x, y);
                break;
            case "Y":
                drawYHand(canvas, x, y);
                break;
            case "HELLO":
            case "GOODBYE":
                drawWavingHand(canvas, x, y);
                break;
            case "THANK YOU":
                drawFlatHand(canvas, x, y);
                break;
            case "PLEASE":
                drawFlatHand(canvas, x, y);
                break;
            case "YES":
                drawFist(canvas, x, y);
                break;
            case "NO":
                drawTwoFingers(canvas, x, y);
                break;
            case "HELP":
                drawHelpHand(canvas, x, y);
                break;
            default:
                drawOpenHand(canvas, x, y);
                break;
        }
    }

    private void drawFist(Canvas canvas, float x, float y) {
        drawFinger(canvas, x - 35, y - 55, 45, true);
        drawFinger(canvas, x - 15, y - 65, 50, true);
        drawFinger(canvas, x + 5, y - 65, 50, true);
        drawFinger(canvas, x + 25, y - 55, 45, true);
        drawThumb(canvas, x - 45, y - 25, 40, 300);
    }

    private void drawOpenHand(Canvas canvas, float x, float y) {
        drawFinger(canvas, x - 45, y - 95, 85, false);
        drawFinger(canvas, x - 20, y - 110, 95, false);
        drawFinger(canvas, x + 5, y - 115, 100, false);
        drawFinger(canvas, x + 30, y - 110, 95, false);
        drawFinger(canvas, x + 55, y - 95, 85, false);
        drawThumb(canvas, x - 65, y - 45, 50, 320);
    }

    private void drawCHand(Canvas canvas, float x, float y) {
        Path cPath = new Path();
        cPath.addArc(x - 90, y - 65, x + 30, y + 45, 20, 320);
        canvas.drawPath(cPath, fingerPaint);
    }

    private void drawPointingHand(Canvas canvas, float x, float y) {
        drawFinger(canvas, x, y - 115, 105, false);
        drawFinger(canvas, x - 25, y - 55, 45, true);
        drawFinger(canvas, x + 20, y - 55, 45, true);
        drawFinger(canvas, x + 45, y - 50, 40, true);
        drawThumb(canvas, x - 40, y - 30, 40, 330);
    }

    private void drawLHand(Canvas canvas, float x, float y) {
        drawFinger(canvas, x - 35, y - 85, 75, false);
        drawFinger(canvas, x + 25, y - 25, 55, false);
        drawFinger(canvas, x - 10, y - 45, 35, true);
        drawFinger(canvas, x + 15, y - 45, 35, true);
        drawThumb(canvas, x - 55, y - 55, 50, 290);
    }

    private void drawVHand(Canvas canvas, float x, float y) {
        drawFinger(canvas, x - 25, y - 100, 90, false);
        drawFinger(canvas, x + 15, y - 100, 90, false);
        drawFinger(canvas, x - 45, y - 45, 35, true);
        drawFinger(canvas, x + 35, y - 45, 35, true);
        drawThumb(canvas, x - 55, y - 35, 40, 310);
    }

    private void drawYHand(Canvas canvas, float x, float y) {
        drawFinger(canvas, x - 60, y - 55, 50, false);
        drawFinger(canvas, x + 40, y - 45, 45, false);
        drawFinger(canvas, x - 20, y - 45, 35, true);
        drawFinger(canvas, x + 5, y - 45, 35, true);
        drawThumb(canvas, x - 70, y - 25, 45, 280);
    }

    private void drawWavingHand(Canvas canvas, float x, float y) {
        float offset = isAnimating ? (float)Math.sin(waveAngle * 0.15) * 25 : 0;
        drawFinger(canvas, x - 50, y - 80 + offset, 70, false);
        drawFinger(canvas, x - 25, y - 90 + offset, 80, false);
        drawFinger(canvas, x, y - 95 + offset, 85, false);
        drawFinger(canvas, x + 25, y - 90 + offset, 80, false);
        drawFinger(canvas, x + 50, y - 80 + offset, 70, false);
        drawThumb(canvas, x - 70, y - 40 + offset, 50, 320);
    }

    private void drawFlatHand(Canvas canvas, float x, float y) {
        drawFinger(canvas, x - 45, y - 75, 65, false);
        drawFinger(canvas, x - 20, y - 85, 75, false);
        drawFinger(canvas, x + 5, y - 90, 80, false);
        drawFinger(canvas, x + 30, y - 85, 75, false);
        drawFinger(canvas, x + 55, y - 75, 65, false);
        drawThumb(canvas, x - 65, y - 35, 45, 310);
    }

    private void drawTwoFingers(Canvas canvas, float x, float y) {
        drawFinger(canvas, x - 20, y - 95, 85, false);
        drawFinger(canvas, x + 15, y - 95, 85, false);
        drawFinger(canvas, x - 45, y - 45, 35, true);
        drawFinger(canvas, x + 40, y - 45, 35, true);
        drawThumb(canvas, x - 55, y - 35, 40, 320);
    }

    private void drawHelpHand(Canvas canvas, float x, float y) {
        drawFinger(canvas, x - 35, y - 65, 55, false);
        drawFinger(canvas, x - 10, y - 75, 65, false);
        drawFinger(canvas, x + 15, y - 75, 65, false);
        drawFinger(canvas, x + 40, y - 65, 55, false);
        drawThumbUp(canvas, x, y - 85, 50);
    }

    private void drawFinger(Canvas canvas, float x, float y, float length, boolean curled) {
        Path finger = new Path();
        if (curled) {
            RectF rect = new RectF(x - 12, y - 35, x + 12, y);
            finger.addRoundRect(rect, 10, 10, Path.Direction.CW);
            canvas.drawPath(finger, fingerPaint);
            canvas.drawCircle(x, y - 40, 14, fingerPaint);
        } else {
            RectF rect = new RectF(x - 12, y - length, x + 12, y);
            finger.addRoundRect(rect, 10, 10, Path.Direction.CW);
            canvas.drawPath(finger, fingerPaint);
            canvas.drawCircle(x, y - length, 14, fingerPaint);
        }
    }

    private void drawThumb(Canvas canvas, float x, float y, float length, float angle) {
        Path thumb = new Path();
        RectF rect = new RectF(x - 10, y - length, x + 10, y);
        thumb.addRoundRect(rect, 8, 8, Path.Direction.CW);
        canvas.save();
        canvas.rotate(angle, x, y);
        canvas.drawPath(thumb, fingerPaint);
        canvas.drawCircle(x, y - length, 12, fingerPaint);
        canvas.restore();
    }

    private void drawThumbUp(Canvas canvas, float x, float y, float length) {
        Path thumb = new Path();
        RectF rect = new RectF(x - 10, y - length, x + 10, y);
        thumb.addRoundRect(rect, 8, 8, Path.Direction.CW);
        canvas.drawPath(thumb, fingerPaint);
        canvas.drawCircle(x, y - length, 12, fingerPaint);
    }

    private void drawSignText(Canvas canvas) {
        String displayText = getSignName();
        canvas.drawText(displayText, centerX, getHeight() - 35, textPaint);
    }

    private String getSignName() {
        switch (currentSign) {
            case "A": return "🖐️ A - Fist with thumb on side";
            case "B": return "🖐️ B - All fingers extended";
            case "C": return "🖐️ C - Curved hand shape";
            case "D": return "🖐️ D - Index finger pointing up";
            case "L": return "🖐️ L - L shape with thumb and index";
            case "V": return "🖐️ V - Victory sign";
            case "Y": return "🖐️ Y - Thumb and pinky extended";
            case "HELLO": return "👋 HELLO - Wave your hand";
            case "GOODBYE": return "👋 GOODBYE - Wave goodbye";
            case "THANK YOU": return "🙏 THANK YOU - Flat hand from chin";
            case "PLEASE": return "🙏 PLEASE - Flat hand on chest";
            case "YES": return "👍 YES - Nodding fist";
            case "NO": return "👎 NO - Two fingers tapping thumb";
            case "HELP": return "🆘 HELP - Thumb up on open palm";
            default: return currentSign;
        }
    }

    public void setSign(String sign) {
        this.currentSign = sign;
        invalidate();
    }

    public void startWave() {
        isAnimating = true;
        waveAnimator.start();
        headAnimator.start();
    }

    public void stopWave() {
        isAnimating = false;
        waveAnimator.cancel();
        headAnimator.cancel();
        waveAngle = 0;
        headTilt = 0;
        invalidate();
    }
}