package com.example.menu1;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

public class ASLCharacterView extends View {

    private float sc = 1f;
    private float cx, cy;

    // Core body paints
    private final Paint skinP    = aa(new Paint());
    private final Paint skinDkP  = aa(new Paint());
    private final Paint hairP    = aa(new Paint());
    private final Paint eyeWP    = aa(new Paint());
    private final Paint pupilP   = aa(new Paint());
    private final Paint lashP    = aa(new Paint());
    private final Paint browP    = aa(new Paint());
    private final Paint lipP     = aa(new Paint());
    private final Paint neckP    = aa(new Paint());
    private final Paint bodyP    = aa(new Paint());
    private final Paint pantsP   = aa(new Paint());
    private final Paint handP    = aa(new Paint());
    private final Paint jointP   = aa(new Paint());
    private final Paint nailP    = aa(new Paint());
    private final Paint shadowP  = aa(new Paint());
    private final Paint labelP   = aa(new Paint());

    private final Paint handGlowP = aa(new Paint()); // spotlight behind signing hand
    private final Paint motionP   = aa(new Paint()); // motion-path indicator for J, Z, YES, SORRY…

    // Previously-inline paints (now class fields to avoid per-frame allocation)
    private final Paint strandP     = aa(new Paint());
    private final Paint goldP       = aa(new Paint());
    private final Paint shineP      = aa(new Paint());
    private final Paint noseLinesP  = aa(new Paint());
    private final Paint nostrilP    = aa(new Paint());
    private final Paint upperLipP   = aa(new Paint());
    private final Paint teethP      = aa(new Paint());
    private final Paint vNeckP      = aa(new Paint());
    private final Paint beltP       = aa(new Paint());
    private final Paint beltBuckleP = aa(new Paint());
    private final Paint shoeP       = aa(new Paint());
    private final Paint shoeHlP     = aa(new Paint());
    private final Paint armP        = aa(new Paint());
    private final Paint palmCreaseP = aa(new Paint());
    private final Paint nailOutlineP= aa(new Paint());
    // Gradient paints — shader rebuilt in onSizeChanged
    private final Paint faceShadowP = aa(new Paint());
    private final Paint irisGP      = aa(new Paint());
    // Arc-stroke paints for C/O shapes and X hook — stroke width set in onSizeChanged
    private final Paint cArcP       = aa(new Paint());
    private final Paint oArcP       = aa(new Paint());
    private final Paint xHookP      = aa(new Paint());

    // Arm/hand base positions (set in onSizeChanged, never mutated during draw)
    private float lShX, lShY, rShX, rShY;
    private float lElX, lElY, rElX, rElY;
    private float lHaX, lHaY, rHaX, rHaY;
    // Draw-time right-hand position (wave-offset applied per frame, not stored back)
    private float rHaXDraw, rHaYDraw;

    private float waveAng = 0, headTilt = 0, blinkT = 0;
    private boolean isAnimating = false;
    private ValueAnimator waveAnim, blinkAnim, idleAnim;
    private long lastBlink = 0;

    private String currentSign = "?";
    private boolean signChangeAnimEnabled = false;

    public ASLCharacterView(Context context) { super(context); init(); }
    public ASLCharacterView(Context context, AttributeSet attrs) { super(context, attrs); init(); }

    private static Paint aa(Paint p) { p.setAntiAlias(true); return p; }

    private void init() {
        skinP.setColor(0xFFFFCBA4);    skinP.setStyle(Paint.Style.FILL);
        skinDkP.setColor(0xFFE8A07A);  skinDkP.setStyle(Paint.Style.FILL);
        hairP.setColor(0xFF3D1F0D);    hairP.setStyle(Paint.Style.FILL);

        eyeWP.setColor(Color.WHITE);   eyeWP.setStyle(Paint.Style.FILL);
        pupilP.setColor(0xFF0D0D1A);   pupilP.setStyle(Paint.Style.FILL);
        lashP.setColor(0xFF1A1A2E);    lashP.setStyle(Paint.Style.STROKE);
        lashP.setStrokeCap(Paint.Cap.ROUND);
        browP.setColor(0xFF3D1F0D);    browP.setStyle(Paint.Style.STROKE);
        browP.setStrokeCap(Paint.Cap.ROUND);

        lipP.setColor(0xFFE8607A);     lipP.setStyle(Paint.Style.FILL);
        neckP.setColor(0xFFFFCBA4);    neckP.setStyle(Paint.Style.FILL);
        bodyP.setStyle(Paint.Style.FILL);
        pantsP.setColor(0xFF1E2A3A);   pantsP.setStyle(Paint.Style.FILL);

        handP.setColor(0xFFFFCBA4);    handP.setStyle(Paint.Style.FILL);
        jointP.setColor(0x66C87040);   jointP.setStyle(Paint.Style.STROKE);
        nailP.setColor(0xFFFFE8D6);    nailP.setStyle(Paint.Style.FILL);

        shadowP.setColor(0x33000000);  shadowP.setStyle(Paint.Style.FILL);

        labelP.setColor(Color.WHITE);
        labelP.setTextAlign(Paint.Align.CENTER);
        labelP.setShadowLayer(6f, 2f, 2f, 0xFF000000);

        strandP.setColor(0xFF6B442A);
        strandP.setStyle(Paint.Style.STROKE);
        strandP.setStrokeCap(Paint.Cap.ROUND);

        goldP.setColor(0xFFFFD700);    goldP.setStyle(Paint.Style.FILL);
        shineP.setColor(Color.WHITE);  shineP.setStyle(Paint.Style.FILL);

        noseLinesP.setColor(0xFFD49570); noseLinesP.setStyle(Paint.Style.STROKE);
        noseLinesP.setStrokeCap(Paint.Cap.ROUND);
        nostrilP.setColor(0xFFD49570);   nostrilP.setStyle(Paint.Style.FILL);

        upperLipP.setColor(0xFFD04060);  upperLipP.setStyle(Paint.Style.STROKE);
        teethP.setColor(0x55FFFFFF);     teethP.setStyle(Paint.Style.FILL);

        vNeckP.setColor(0xFFF2F2F2);   vNeckP.setStyle(Paint.Style.FILL);
        beltP.setColor(0xFF15202E);    beltP.setStyle(Paint.Style.FILL);
        beltBuckleP.setColor(0xFFFFD700); beltBuckleP.setStyle(Paint.Style.FILL);

        shoeP.setColor(0xFF121820);    shoeP.setStyle(Paint.Style.FILL);
        shoeHlP.setColor(0xFF2A3040);  shoeHlP.setStyle(Paint.Style.FILL);

        armP.setColor(0xFFFF6878);
        armP.setStyle(Paint.Style.STROKE);
        armP.setStrokeCap(Paint.Cap.ROUND);

        palmCreaseP.setColor(0x44C87040);
        palmCreaseP.setStyle(Paint.Style.STROKE);
        palmCreaseP.setStrokeCap(Paint.Cap.ROUND);

        nailOutlineP.setColor(0x55D49570);
        nailOutlineP.setStyle(Paint.Style.STROKE);

        faceShadowP.setStyle(Paint.Style.FILL);
        irisGP.setStyle(Paint.Style.FILL);

        cArcP.setColor(0xFFFFCBA4);  cArcP.setStyle(Paint.Style.STROKE);  cArcP.setStrokeCap(Paint.Cap.ROUND);
        oArcP.setColor(0xFFFFCBA4);  oArcP.setStyle(Paint.Style.STROKE);  oArcP.setStrokeCap(Paint.Cap.ROUND);
        xHookP.setColor(0xFFFFCBA4); xHookP.setStyle(Paint.Style.STROKE); xHookP.setStrokeCap(Paint.Cap.ROUND);

        handGlowP.setColor(0x1AFFFFFF);
        handGlowP.setStyle(Paint.Style.FILL);

        motionP.setColor(0xCCFFD700);
        motionP.setStyle(Paint.Style.STROKE);
        motionP.setStrokeCap(Paint.Cap.ROUND);
        motionP.setStrokeJoin(Paint.Join.ROUND);

        setupAnimations();
    }

    private void setupAnimations() {
        waveAnim = ValueAnimator.ofFloat(-42f, 42f);
        waveAnim.setDuration(560);
        waveAnim.setRepeatMode(ValueAnimator.REVERSE);
        waveAnim.setRepeatCount(ValueAnimator.INFINITE);
        waveAnim.addUpdateListener(a -> { waveAng = (float) a.getAnimatedValue(); invalidate(); });

        blinkAnim = ValueAnimator.ofFloat(0f, 1f);
        blinkAnim.setDuration(110);
        blinkAnim.setRepeatCount(0);
        blinkAnim.addUpdateListener(a -> { blinkT = (float) a.getAnimatedValue(); invalidate(); });
        // FIX: reset blinkT so eyes re-open after each blink
        blinkAnim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                blinkT = 0f;
                invalidate();
            }
        });

        idleAnim = ValueAnimator.ofFloat(-4f, 4f);
        idleAnim.setDuration(2600);
        idleAnim.setRepeatMode(ValueAnimator.REVERSE);
        idleAnim.setRepeatCount(ValueAnimator.INFINITE);
        idleAnim.addUpdateListener(a -> { headTilt = (float) a.getAnimatedValue(); invalidate(); });
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        // w/560 instead of w/280 prevents the signing hand from going off-screen on tall views
        sc = Math.min(h / 700f, w / 560f);
        cx = w * 0.46f;  // slightly left so right signing hand sits near view center
        cy = h * 0.23f;

        lShX = cx -  80*sc; lShY = cy + 148*sc;
        rShX = cx +  90*sc; rShY = cy + 148*sc;
        lElX = lShX - 60*sc; lElY = lShY + 110*sc;
        rElX = rShX + 68*sc; rElY = rShY +  85*sc;
        lHaX = lElX - 40*sc; lHaY = lElY +  40*sc;
        rHaX = rElX + 58*sc; rHaY = rElY +   8*sc;
        rHaXDraw = rHaX;
        rHaYDraw  = rHaY;

        // Scale-dependent stroke widths — set once here, not per-frame
        strandP.setStrokeWidth(3.5f * sc);
        noseLinesP.setStrokeWidth(2.5f * sc);
        upperLipP.setStrokeWidth(2f * sc);
        armP.setStrokeWidth(50f * sc);
        palmCreaseP.setStrokeWidth(1.6f * sc);
        nailOutlineP.setStrokeWidth(1.2f * sc);
        browP.setStrokeWidth(8f * sc);
        lashP.setStrokeWidth(4f * sc);
        jointP.setStrokeWidth(1.8f * sc);
        cArcP.setStrokeWidth(20f * sc);
        oArcP.setStrokeWidth(22f * sc);
        xHookP.setStrokeWidth(18f * sc);
        motionP.setStrokeWidth(4.5f * sc);

        // Rebuild gradient shaders that depend on layout positions
        float hr = 102 * sc;
        faceShadowP.setShader(new RadialGradient(
                cx + hr * 0.52f, cy, hr,
                new int[]{0x00000000, 0x14000000}, null, Shader.TileMode.CLAMP));

        float eyeOx = 58 * sc;
        irisGP.setShader(new RadialGradient(
                cx - eyeOx - 3*sc, cy - 26*sc - 3*sc, 14*sc,
                new int[]{0xFF8DC6F0, 0xFF5B9BD5, 0xFF2E6DA4},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float hy = cy + headTilt;

        // Compute animated right-hand position WITHOUT mutating rHaX
        float waveOffset = isAnimating ? waveAng * sc * 0.55f : 0f;
        rHaXDraw = rHaX + waveOffset;
        rHaYDraw  = rHaY;

        canvas.drawOval(cx - 100*sc, cy + 468*sc, cx + 100*sc, cy + 490*sc, shadowP);

        drawLegs(canvas, hy);
        drawBody(canvas, hy);
        drawArms(canvas, hy, waveOffset);
        drawNeck(canvas, hy);
        drawHair(canvas, hy);
        drawHead(canvas, hy);
        drawFace(canvas, hy);
        drawHairFringe(canvas, hy);
        drawHands(canvas);
        drawLabel(canvas);

        long now = System.currentTimeMillis();
        if (now - lastBlink > 3200 && !blinkAnim.isRunning()) {
            lastBlink = now;
            blinkAnim.start();
        }
    }

    // ── HAIR ──────────────────────────────────────────────────────────────────

    private void drawHair(Canvas canvas, float hy) {
        float hr = 102 * sc;
        Path cap = new Path();
        cap.addArc(new RectF(cx - hr - 8*sc, hy - hr - 14*sc,
                             cx + hr + 8*sc, hy + hr * 0.22f), 0, 180);
        canvas.drawPath(cap, hairP);

        canvas.drawLine(cx - 28*sc, hy - hr + 2*sc,  cx - 52*sc, hy - hr*0.42f, strandP);
        canvas.drawLine(cx,          hy - hr - 6*sc,  cx - 18*sc, hy - hr*0.5f,  strandP);
        canvas.drawLine(cx + 26*sc, hy - hr + 2*sc,  cx +  8*sc, hy - hr*0.48f, strandP);
    }

    private void drawHairFringe(Canvas canvas, float hy) {
        float hr = 102 * sc;
        Path fringe = new Path();
        fringe.moveTo(cx - hr - 4*sc, hy - 12*sc);
        fringe.cubicTo(cx - hr + 2*sc, hy - hr - 6*sc,
                       cx - hr*0.5f,   hy - hr - 22*sc,
                       cx - 6*sc,      hy - hr - 18*sc);
        fringe.cubicTo(cx + hr*0.35f,  hy - hr - 28*sc,
                       cx + hr - 2*sc, hy - hr - 6*sc,
                       cx + hr + 4*sc, hy - 16*sc);
        fringe.arcTo(new RectF(cx - hr, hy - hr - 6*sc,
                               cx + hr, hy + hr * 0.18f), 8f, -196f, false);
        fringe.close();
        canvas.drawPath(fringe, hairP);
    }

    // ── HEAD ──────────────────────────────────────────────────────────────────

    private void drawHead(Canvas canvas, float hy) {
        float hr = 102 * sc;

        // Ears
        canvas.drawCircle(cx - hr + 8*sc, hy + 8*sc,  22*sc, skinP);
        canvas.drawCircle(cx + hr - 8*sc, hy + 8*sc,  22*sc, skinP);
        canvas.drawCircle(cx - hr + 10*sc, hy + 9*sc, 12*sc, skinDkP);
        canvas.drawCircle(cx + hr - 10*sc, hy + 9*sc, 12*sc, skinDkP);
        // Earrings
        canvas.drawCircle(cx - hr + 10*sc, hy + 28*sc, 5.5f*sc, goldP);
        canvas.drawCircle(cx + hr - 10*sc, hy + 28*sc, 5.5f*sc, goldP);

        RectF head = new RectF(cx - hr, hy - hr - 6*sc, cx + hr, hy + hr * 1.05f);
        canvas.drawOval(head, skinP);

        // Rebuild face shadow with current head position
        faceShadowP.setShader(new RadialGradient(
                cx + hr*0.52f, hy, hr,
                new int[]{0x00000000, 0x14000000}, null, Shader.TileMode.CLAMP));
        canvas.drawOval(head, faceShadowP);
    }

    // ── FACE ──────────────────────────────────────────────────────────────────

    private void drawFace(Canvas canvas, float hy) {
        float eyeY  = hy - 26*sc;
        float eyeOx = 58*sc;
        boolean blinking = blinkT > 0.45f;

        // Eyebrows
        Path lb = new Path();
        lb.moveTo(cx - eyeOx - 26*sc, eyeY - 36*sc);
        lb.quadTo(cx - eyeOx - 2*sc,  eyeY - 48*sc, cx - eyeOx + 22*sc, eyeY - 42*sc);
        canvas.drawPath(lb, browP);
        Path rb = new Path();
        rb.moveTo(cx + eyeOx - 22*sc, eyeY - 42*sc);
        rb.quadTo(cx + eyeOx + 2*sc,  eyeY - 48*sc, cx + eyeOx + 26*sc, eyeY - 36*sc);
        canvas.drawPath(rb, browP);

        if (!blinking) {
            RectF le = new RectF(cx - eyeOx - 26*sc, eyeY - 17*sc, cx - eyeOx + 26*sc, eyeY + 17*sc);
            RectF re = new RectF(cx + eyeOx - 26*sc, eyeY - 17*sc, cx + eyeOx + 26*sc, eyeY + 17*sc);
            canvas.drawOval(le, eyeWP);
            canvas.drawOval(re, eyeWP);

            for (float ox : new float[]{cx - eyeOx, cx + eyeOx}) {
                irisGP.setShader(new RadialGradient(ox - 3*sc, eyeY - 3*sc, 14*sc,
                        new int[]{0xFF8DC6F0, 0xFF5B9BD5, 0xFF2E6DA4},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(ox, eyeY + 1*sc, 14*sc, irisGP);
                canvas.drawCircle(ox, eyeY + 1*sc, 7.5f*sc, pupilP);
                canvas.drawCircle(ox - 5*sc, eyeY - 4*sc, 4*sc, shineP);
                canvas.drawCircle(ox + 5*sc, eyeY + 3*sc, 2*sc, shineP);
            }

            float[] la = {-38f, -20f, 0f, 20f, 38f};
            float ll = 14*sc, ir = 14*sc;
            for (float a : la) {
                double rad = Math.toRadians(a - 90);
                float cos = (float)Math.cos(rad), sin = (float)Math.sin(rad);
                canvas.drawLine(cx - eyeOx + ir*cos, eyeY + ir*sin,
                                cx - eyeOx + (ir+ll)*cos, eyeY + (ir+ll)*sin, lashP);
                canvas.drawLine(cx + eyeOx + ir*cos, eyeY + ir*sin,
                                cx + eyeOx + (ir+ll)*cos, eyeY + (ir+ll)*sin, lashP);
            }
            lashP.setStrokeWidth(2f * sc);
            canvas.drawArc(le, 10f, 160f, false, lashP);
            canvas.drawArc(re, 10f, 160f, false, lashP);
            lashP.setStrokeWidth(4f * sc); // restore
        } else {
            lashP.setStrokeWidth(5*sc);
            canvas.drawLine(cx - eyeOx - 23*sc, eyeY, cx - eyeOx + 23*sc, eyeY, lashP);
            canvas.drawLine(cx + eyeOx - 23*sc, eyeY, cx + eyeOx + 23*sc, eyeY, lashP);
            lashP.setStrokeWidth(4f * sc); // restore
        }

        // Nose
        canvas.drawLine(cx, hy, cx - 9*sc, hy + 22*sc, noseLinesP);
        canvas.drawLine(cx, hy, cx + 9*sc, hy + 22*sc, noseLinesP);
        canvas.drawCircle(cx - 10*sc, hy + 24*sc, 5*sc, nostrilP);
        canvas.drawCircle(cx + 10*sc, hy + 24*sc, 5*sc, nostrilP);

        // Mouth
        Path mouth = new Path();
        mouth.moveTo(cx - 36*sc, hy + 50*sc);
        mouth.quadTo(cx, hy + 80*sc, cx + 36*sc, hy + 50*sc);
        mouth.quadTo(cx, hy + 88*sc, cx - 36*sc, hy + 50*sc);
        canvas.drawPath(mouth, lipP);
        upperLipP.setStrokeWidth(2f * sc);
        canvas.drawLine(cx - 36*sc, hy + 50*sc, cx + 36*sc, hy + 50*sc, upperLipP);
        canvas.drawOval(cx - 20*sc, hy + 52*sc, cx + 20*sc, hy + 66*sc, teethP);
    }

    // ── NECK / BODY / LEGS ────────────────────────────────────────────────────

    private void drawNeck(Canvas canvas, float hy) {
        canvas.drawRoundRect(new RectF(cx - 26*sc, hy + 98*sc, cx + 26*sc, hy + 150*sc),
                18*sc, 18*sc, neckP);
    }

    private void drawBody(Canvas canvas, float hy) {
        float bT = hy + 140*sc, bB = hy + 362*sc;
        float bL = cx - 118*sc,  bR = cx + 118*sc;

        bodyP.setShader(new LinearGradient(bL, bT, bR, bB,
                new int[]{0xFFFF9090, 0xFFFF5070, 0xFFD4304E}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(bL, bT, bR, bB), 55*sc, 55*sc, bodyP);

        Path v = new Path();
        v.moveTo(cx - 48*sc, bT); v.lineTo(cx, bT + 52*sc); v.lineTo(cx + 48*sc, bT);
        canvas.drawPath(v, vNeckP);

        canvas.drawRoundRect(new RectF(bL + 14*sc, bB - 38*sc, bR - 14*sc, bB - 18*sc),
                7*sc, 7*sc, beltP);
        canvas.drawRoundRect(new RectF(cx - 13*sc, bB - 41*sc, cx + 13*sc, bB - 15*sc),
                4*sc, 4*sc, beltBuckleP);
    }

    private void drawLegs(Canvas canvas, float hy) {
        float lT = hy + 355*sc, lB = hy + 488*sc;
        canvas.drawRoundRect(new RectF(cx - 98*sc, lT, cx - 20*sc, lB), 32*sc, 32*sc, pantsP);
        canvas.drawRoundRect(new RectF(cx + 20*sc, lT, cx + 98*sc, lB), 32*sc, 32*sc, pantsP);

        canvas.drawOval(cx - 110*sc, lB - 16*sc, cx - 12*sc, lB + 16*sc, shoeP);
        canvas.drawOval(cx + 12*sc,  lB - 16*sc, cx + 110*sc, lB + 16*sc, shoeP);
        canvas.drawOval(cx - 96*sc, lB - 12*sc, cx - 55*sc, lB + 6*sc, shoeHlP);
        canvas.drawOval(cx + 55*sc, lB - 12*sc, cx + 96*sc, lB + 6*sc, shoeHlP);
    }

    // ── ARMS ─────────────────────────────────────────────────────────────────

    private void drawArms(Canvas canvas, float hy, float waveOffset) {
        canvas.drawLine(lShX, lShY, lElX, lElY, armP);
        canvas.drawLine(lElX, lElY, lHaX, lHaY, armP);

        float rEx = rElX + waveOffset * 0.3f;
        canvas.drawLine(rShX, rShY, rEx, rElY, armP);
        canvas.drawLine(rEx, rElY, rHaXDraw, rHaY, armP); // use draw-position, never mutate rHaX
    }

    // ── HANDS ─────────────────────────────────────────────────────────────────

    private void drawHands(Canvas canvas) {
        palm(canvas, lHaX, lHaY);
        fist(canvas, lHaX, lHaY);

        // Soft spotlight so the signing hand stands out
        canvas.drawCircle(rHaXDraw, rHaYDraw - 40*sc, 90*sc, handGlowP);
        palm(canvas, rHaXDraw, rHaYDraw);
        drawSign(canvas, rHaXDraw, rHaYDraw);
    }

    private void palm(Canvas canvas, float x, float y) {
        float pw = 46*sc, ph = 68*sc;
        Path p = new Path();
        p.moveTo(x - pw*0.88f, y + 26*sc);
        p.cubicTo(x - pw*1.06f, y + 5*sc,   x - pw*1.06f, y - ph*0.5f, x - pw,      y - ph + 18*sc);
        p.cubicTo(x - pw*0.88f, y - ph,      x + pw*0.88f, y - ph,      x + pw,      y - ph + 18*sc);
        p.cubicTo(x + pw*1.06f, y - ph*0.5f, x + pw*1.06f, y + 5*sc,    x + pw*0.88f,y + 26*sc);
        p.quadTo(x, y + 36*sc, x - pw*0.88f, y + 26*sc);
        p.close();
        canvas.drawPath(p, handP);

        canvas.drawLine(x - pw*0.7f, y - 12*sc, x + pw*0.5f, y - 5*sc, palmCreaseP);
        canvas.drawLine(x - pw*0.65f, y + 10*sc, x + pw*0.55f, y + 4*sc, palmCreaseP);
    }

    /** Draw a single finger: straight (len > 0) or curled (curled=true). */
    private void fg(Canvas canvas, float x, float y, float len, boolean curled) {
        float hw = 12 * sc;
        float tw = hw * 0.80f;

        if (curled) {
            float kY = y - 28 * sc;
            Path fp = new Path();
            fp.moveTo(x - hw, y); fp.lineTo(x - hw, kY + hw);
            fp.arcTo(new RectF(x - hw, kY - hw, x + hw, kY + hw), 180, 180, false);
            fp.lineTo(x + hw, y); fp.close();
            canvas.drawPath(fp, handP);
            canvas.drawLine(x - hw*0.72f, y - 14*sc, x + hw*0.72f, y - 14*sc, jointP);
        } else {
            float total = len * sc;
            float tipY  = y - total;

            Path fp = new Path();
            fp.moveTo(x - hw, y);
            fp.lineTo(x - tw, tipY + tw);
            fp.arcTo(new RectF(x - tw, tipY - tw, x + tw, tipY + tw), 180, 180, false);
            fp.lineTo(x + hw, y);
            fp.close();
            canvas.drawPath(fp, handP);

            float j1 = y - total * 0.38f;
            canvas.drawLine(x - hw*0.82f, j1, x + hw*0.82f, j1, jointP);
            canvas.drawCircle(x - hw*0.82f, j1, hw*0.22f, jointP);
            canvas.drawCircle(x + hw*0.82f, j1, hw*0.22f, jointP);

            float j2 = y - total * 0.68f;
            canvas.drawLine(x - hw*0.72f, j2, x + hw*0.72f, j2, jointP);
            canvas.drawCircle(x - hw*0.72f, j2, hw*0.18f, jointP);
            canvas.drawCircle(x + hw*0.72f, j2, hw*0.18f, jointP);

            canvas.drawOval(new RectF(x - tw*0.72f, tipY - tw*0.35f,
                                      x + tw*0.72f, tipY + tw*0.85f), nailP);
            canvas.drawOval(new RectF(x - tw*0.72f, tipY - tw*0.35f,
                                      x + tw*0.72f, tipY + tw*0.85f), nailOutlineP);
        }
    }

    /** Draw a thumb at angle (angleDeg rotated around its base). */
    private void th(Canvas canvas, float x, float y, float len, float angleDeg) {
        canvas.save();
        canvas.rotate(angleDeg, x, y);
        float hw = 11 * sc, tw = hw * 0.80f, l = len * sc, tipY = y - l;

        Path tp = new Path();
        tp.moveTo(x - hw, y); tp.lineTo(x - tw, tipY + tw);
        tp.arcTo(new RectF(x - tw, tipY - tw, x + tw, tipY + tw), 180, 180, false);
        tp.lineTo(x + hw, y); tp.close();
        canvas.drawPath(tp, handP);

        float j1 = y - l * 0.50f;
        canvas.drawLine(x - hw*0.75f, j1, x + hw*0.75f, j1, jointP);
        canvas.drawCircle(x - hw*0.75f, j1, hw*0.2f, jointP);
        canvas.drawCircle(x + hw*0.75f, j1, hw*0.2f, jointP);

        canvas.drawOval(new RectF(x - tw*0.72f, tipY - tw*0.35f,
                                  x + tw*0.72f, tipY + tw*0.85f), nailP);
        canvas.drawOval(new RectF(x - tw*0.72f, tipY - tw*0.35f,
                                  x + tw*0.72f, tipY + tw*0.85f), nailOutlineP);
        canvas.restore();
    }

    // ── HAND SHAPE LIBRARY ────────────────────────────────────────────────────

    private void fist(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 46*sc, 0, true);
        fg(canvas, x -  9*sc, y - 55*sc, 0, true);
        fg(canvas, x + 10*sc, y - 55*sc, 0, true);
        fg(canvas, x + 28*sc, y - 46*sc, 0, true);
        th(canvas, x - 40*sc, y - 18*sc, 34, 310f);
    }

    private void openHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 36*sc, y - 85*sc, 74, false);
        fg(canvas, x - 14*sc, y - 100*sc, 89, false);
        fg(canvas, x +  8*sc, y - 104*sc, 93, false);
        fg(canvas, x + 30*sc, y - 98*sc,  87, false);
        th(canvas, x - 54*sc, y - 40*sc,  42, 320f);
    }

    private void cHand(Canvas canvas, float x, float y) {
        canvas.drawArc(new RectF(x - 78*sc, y - 58*sc, x + 18*sc, y + 38*sc), 12, 336, false, cArcP);
    }

    private void pointing(Canvas canvas, float x, float y) {
        fg(canvas, x,         y - 105*sc, 95, false);
        fg(canvas, x - 22*sc, y - 48*sc,  0, true);
        fg(canvas, x + 18*sc, y - 48*sc,  0, true);
        fg(canvas, x + 38*sc, y - 42*sc,  0, true);
        th(canvas, x - 35*sc, y - 24*sc, 34, 330f);
    }

    private void lHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 88*sc, 78, false);
        fg(canvas, x -  6*sc, y - 48*sc,  0, true);
        fg(canvas, x + 16*sc, y - 46*sc,  0, true);
        fg(canvas, x + 36*sc, y - 42*sc,  0, true);
        th(canvas, x - 50*sc, y - 50*sc, 44, 290f);
    }

    private void vHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 20*sc, y - 98*sc, 88, false);
        fg(canvas, x + 18*sc, y - 98*sc, 88, false);
        fg(canvas, x - 40*sc, y - 42*sc,  0, true);
        fg(canvas, x + 36*sc, y - 42*sc,  0, true);
        th(canvas, x - 50*sc, y - 28*sc, 36, 310f);
    }

    private void yHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 18*sc, y - 42*sc,  0, true);
        fg(canvas, x +  6*sc, y - 42*sc,  0, true);
        fg(canvas, x + 44*sc, y - 48*sc, 38, false); // pinky
        th(canvas, x - 62*sc, y - 18*sc, 40, 278f);  // thumb
        canvas.drawCircle(x - 58*sc, y - 6*sc, 6*sc, handP);
    }

    private void wave(Canvas canvas, float x, float y) {
        float off = isAnimating ? (float) Math.sin(waveAng * Math.PI / 180) * 18*sc : 0;
        fg(canvas, x - 44*sc, y - 80*sc + off, 70, false);
        fg(canvas, x - 20*sc, y - 94*sc + off, 84, false);
        fg(canvas, x +  4*sc, y - 98*sc + off, 88, false);
        fg(canvas, x + 28*sc, y - 94*sc + off, 84, false);
        fg(canvas, x + 52*sc, y - 80*sc + off, 70, false);
        th(canvas, x - 60*sc, y - 36*sc + off, 42, 320f);
    }

    private void flat(Canvas canvas, float x, float y) {
        fg(canvas, x - 40*sc, y - 76*sc, 66, false);
        fg(canvas, x - 16*sc, y - 86*sc, 76, false);
        fg(canvas, x +  8*sc, y - 90*sc, 80, false);
        fg(canvas, x + 32*sc, y - 86*sc, 76, false);
        fg(canvas, x + 56*sc, y - 76*sc, 66, false);
        th(canvas, x - 60*sc, y - 32*sc, 40, 310f);
    }

    private void two(Canvas canvas, float x, float y) {
        fg(canvas, x - 16*sc, y - 94*sc, 84, false);
        fg(canvas, x + 16*sc, y - 94*sc, 84, false);
        fg(canvas, x - 40*sc, y - 42*sc,  0, true);
        fg(canvas, x + 40*sc, y - 42*sc,  0, true);
        th(canvas, x - 50*sc, y - 28*sc, 36, 320f);
    }

    private void help(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 58*sc, 48, false);
        fg(canvas, x -  6*sc, y - 68*sc, 58, false);
        fg(canvas, x + 16*sc, y - 68*sc, 58, false);
        fg(canvas, x + 38*sc, y - 58*sc, 48, false);
        float hw = 11*sc, tw = hw*0.80f, tipY = y - 84*sc;
        Path tp = new Path();
        tp.moveTo(x - hw, y - 32*sc); tp.lineTo(x - tw, tipY + tw);
        tp.arcTo(new RectF(x - tw, tipY - tw, x + tw, tipY + tw), 180, 180, false);
        tp.lineTo(x + hw, y - 32*sc); tp.close();
        canvas.drawPath(tp, handP);
        canvas.drawOval(new RectF(x - tw*0.72f, tipY - tw*0.35f,
                                   x + tw*0.72f, tipY + tw*0.85f), nailP);
    }

    private void iLoveYou(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 90*sc, 80, false);  // index
        fg(canvas, x -  4*sc, y - 46*sc,  0, true);   // middle curled
        fg(canvas, x + 18*sc, y - 44*sc,  0, true);   // ring curled
        fg(canvas, x + 44*sc, y - 80*sc, 70, false);  // pinky
        th(canvas, x - 54*sc, y - 24*sc, 42, 300f);   // thumb out
    }

    private void thumbUp(Canvas canvas, float x, float y) {
        fg(canvas, x - 24*sc, y - 44*sc, 0, true);
        fg(canvas, x -  4*sc, y - 44*sc, 0, true);
        fg(canvas, x + 16*sc, y - 44*sc, 0, true);
        fg(canvas, x + 34*sc, y - 38*sc, 0, true);
        float hw = 11*sc, tw = hw*0.80f, tipY = y - 88*sc;
        Path tp = new Path();
        tp.moveTo(x - hw, y - 32*sc); tp.lineTo(x - tw, tipY + tw);
        tp.arcTo(new RectF(x - tw, tipY - tw, x + tw, tipY + tw), 180, 180, false);
        tp.lineTo(x + hw, y - 32*sc); tp.close();
        canvas.drawPath(tp, handP);
        canvas.drawOval(new RectF(x - tw*0.72f, tipY - tw*0.35f,
                                   x + tw*0.72f, tipY + tw*0.85f), nailP);
    }

    private void thumbDown(Canvas canvas, float x, float y) {
        fg(canvas, x - 24*sc, y - 44*sc, 0, true);
        fg(canvas, x -  4*sc, y - 44*sc, 0, true);
        fg(canvas, x + 16*sc, y - 44*sc, 0, true);
        fg(canvas, x + 34*sc, y - 38*sc, 0, true);
        canvas.save();
        canvas.rotate(180f, x, y - 8*sc);
        float hw = 11*sc, tw = hw*0.80f, tipY = y - 8*sc - 60*sc;
        Path tp = new Path();
        tp.moveTo(x - hw, y - 12*sc); tp.lineTo(x - tw, tipY + tw);
        tp.arcTo(new RectF(x - tw, tipY - tw, x + tw, tipY + tw), 180, 180, false);
        tp.lineTo(x + hw, y - 12*sc); tp.close();
        canvas.drawPath(tp, handP);
        canvas.restore();
    }

    // ── NEW LETTER HAND SHAPES (E–X) ─────────────────────────────────────────

    /** E: all 4 fingers bent (hooks) with tips near thumb */
    private void eHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 40*sc, 0, true);
        fg(canvas, x -  8*sc, y - 50*sc, 0, true);
        fg(canvas, x + 12*sc, y - 50*sc, 0, true);
        fg(canvas, x + 30*sc, y - 42*sc, 0, true);
        // Thumb tucked across at low angle
        th(canvas, x - 44*sc, y - 20*sc, 30, 10f);
    }

    /** F: thumb+index touch (small O), middle+ring+pinky up */
    private void fHand(Canvas canvas, float x, float y) {
        fg(canvas, x -  8*sc, y - 94*sc, 84, false); // middle
        fg(canvas, x + 14*sc, y - 88*sc, 78, false); // ring
        fg(canvas, x + 34*sc, y - 78*sc, 68, false); // pinky
        fg(canvas, x - 28*sc, y - 48*sc,  0, true);  // index curled
        th(canvas, x - 52*sc, y - 32*sc, 34, 345f);  // thumb toward index
    }

    /** G: index + thumb point sideways (horizontal) */
    private void gHand(Canvas canvas, float x, float y) {
        fg(canvas, x -  4*sc, y - 44*sc, 0, true);
        fg(canvas, x + 16*sc, y - 44*sc, 0, true);
        fg(canvas, x + 34*sc, y - 38*sc, 0, true);
        // Index pointing right via canvas rotate
        canvas.save();
        canvas.rotate(-80f, x - 22*sc, y - 50*sc);
        fg(canvas, x - 22*sc, y - 50*sc, 72, false);
        canvas.restore();
        th(canvas, x - 48*sc, y - 18*sc, 38, 265f);
    }

    /** H: index + middle pointing sideways (horizontal) */
    private void hHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 40*sc, y - 38*sc, 0, true); // ring curled
        fg(canvas, x + 28*sc, y - 38*sc, 0, true); // pinky curled
        canvas.save();
        canvas.rotate(-80f, x - 14*sc, y - 50*sc);
        fg(canvas, x - 14*sc, y - 50*sc, 72, false); // index
        fg(canvas, x +  8*sc, y - 52*sc, 72, false); // middle
        canvas.restore();
        th(canvas, x - 50*sc, y - 20*sc, 30, 270f);
    }

    /** I: only pinky up */
    private void iHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 44*sc, 0, true);
        fg(canvas, x -  8*sc, y - 44*sc, 0, true);
        fg(canvas, x + 12*sc, y - 44*sc, 0, true);
        fg(canvas, x + 34*sc, y - 80*sc, 70, false); // pinky up
        th(canvas, x - 44*sc, y - 22*sc, 32, 310f);
    }

    /** K: index + middle up, thumb points between them */
    private void kHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 20*sc, y - 96*sc, 86, false); // index up
        fg(canvas, x + 10*sc, y - 88*sc, 78, false); // middle up (angled)
        fg(canvas, x - 38*sc, y - 42*sc,  0, true);  // ring curled
        fg(canvas, x + 36*sc, y - 40*sc,  0, true);  // pinky curled
        th(canvas, x - 46*sc, y - 50*sc, 42, 295f);  // thumb up between
    }

    /** M: three fingers folded down over thumb */
    private void mHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 40*sc, 0, true);
        fg(canvas, x -  8*sc, y - 48*sc, 0, true);
        fg(canvas, x + 12*sc, y - 48*sc, 0, true);
        fg(canvas, x + 32*sc, y - 38*sc, 0, true); // pinky also curled
        th(canvas, x - 42*sc, y - 16*sc, 28, 20f);  // thumb tucked under
    }

    /** N: two fingers folded down over thumb */
    private void nHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 24*sc, y - 40*sc, 0, true); // index
        fg(canvas, x -  2*sc, y - 48*sc, 0, true); // middle
        fg(canvas, x + 18*sc, y - 42*sc, 0, true); // ring
        fg(canvas, x + 36*sc, y - 38*sc, 0, true); // pinky
        th(canvas, x - 40*sc, y - 16*sc, 28, 20f);  // thumb under index+middle
    }

    /** O: all fingers curve to form O with thumb */
    private void oHand(Canvas canvas, float x, float y) {
        canvas.drawArc(new RectF(x - 68*sc, y - 68*sc, x + 22*sc, y + 10*sc), 20, 320, false, oArcP);
        canvas.drawCircle(x - 46*sc, y - 54*sc, 11*sc, handP);
        canvas.drawCircle(x + 8*sc,  y - 58*sc, 11*sc, handP);
    }

    /** P: like K but angled downward */
    private void pHand(Canvas canvas, float x, float y) {
        canvas.save();
        canvas.rotate(30f, x, y - 40*sc);
        fg(canvas, x - 20*sc, y - 90*sc, 80, false);
        fg(canvas, x + 10*sc, y - 82*sc, 72, false);
        fg(canvas, x - 38*sc, y - 38*sc,  0, true);
        fg(canvas, x + 36*sc, y - 36*sc,  0, true);
        th(canvas, x - 48*sc, y - 46*sc, 40, 300f);
        canvas.restore();
    }

    /** Q: like G but pointing downward */
    private void qHand(Canvas canvas, float x, float y) {
        fg(canvas, x -  4*sc, y - 44*sc, 0, true);
        fg(canvas, x + 16*sc, y - 44*sc, 0, true);
        fg(canvas, x + 34*sc, y - 38*sc, 0, true);
        canvas.save();
        canvas.rotate(100f, x - 22*sc, y - 50*sc);
        fg(canvas, x - 22*sc, y - 50*sc, 72, false);
        canvas.restore();
        th(canvas, x - 44*sc, y - 14*sc, 38, 85f);
    }

    /** S: closed fist, thumb wraps over fingers */
    private void sHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 46*sc, 0, true);
        fg(canvas, x -  9*sc, y - 55*sc, 0, true);
        fg(canvas, x + 10*sc, y - 55*sc, 0, true);
        fg(canvas, x + 28*sc, y - 46*sc, 0, true);
        th(canvas, x - 44*sc, y - 28*sc, 38, 355f); // thumb over fingers
    }

    /** T: thumb pokes between index and middle fingers */
    private void tHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 48*sc, 0, true);
        fg(canvas, x -  9*sc, y - 57*sc, 0, true);
        fg(canvas, x + 10*sc, y - 57*sc, 0, true);
        fg(canvas, x + 28*sc, y - 46*sc, 0, true);
        // Thumb points up between index and middle
        th(canvas, x - 38*sc, y - 36*sc, 36, 315f);
    }

    /** U: index + middle straight up and close together */
    private void uHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 10*sc, y - 96*sc, 86, false); // index
        fg(canvas, x + 12*sc, y - 96*sc, 86, false); // middle (close to index)
        fg(canvas, x - 38*sc, y - 42*sc,  0, true);  // ring curled
        fg(canvas, x + 36*sc, y - 42*sc,  0, true);  // pinky curled
        th(canvas, x - 50*sc, y - 26*sc, 34, 320f);
    }

    /** W: index + middle + ring up */
    private void wHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 88*sc, 78, false); // index
        fg(canvas, x -  4*sc, y - 98*sc, 88, false); // middle
        fg(canvas, x + 20*sc, y - 90*sc, 80, false); // ring
        fg(canvas, x + 42*sc, y - 44*sc,  0, true);  // pinky curled
        th(canvas, x - 48*sc, y - 38*sc, 34, 315f);
    }

    /** X: index hooked/bent like a hook */
    private void xHand(Canvas canvas, float x, float y) {
        fg(canvas, x -  4*sc, y - 44*sc, 0, true);
        fg(canvas, x + 16*sc, y - 44*sc, 0, true);
        fg(canvas, x + 36*sc, y - 40*sc, 0, true);
        // Hooked index — bent at knuckle pointing forward
        float baseY = y - 58*sc;
        Path hook = new Path();
        hook.moveTo(x - 28*sc, y);
        hook.lineTo(x - 28*sc, baseY);
        hook.arcTo(new RectF(x - 40*sc, baseY - 22*sc, x - 16*sc, baseY + 2*sc), 90, -150, false);
        canvas.drawPath(hook, xHookP);
        th(canvas, x - 50*sc, y - 22*sc, 32, 315f);
    }

    // ── MOTION-VARIANT HAND SHAPES ────────────────────────────────────────────

    /** R: index crosses over middle — draw middle first (behind), then rotate index 12° over it */
    private void rHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 4*sc,  y - 96*sc, 86, false); // middle (behind)
        fg(canvas, x - 38*sc, y - 42*sc,  0, true);  // ring curled
        fg(canvas, x + 36*sc, y - 42*sc,  0, true);  // pinky curled
        th(canvas, x - 50*sc, y - 26*sc, 34, 320f);
        canvas.save();
        canvas.rotate(12f, x + 14*sc, y);             // index rotated forward to cross middle
        fg(canvas, x + 14*sc, y - 96*sc, 86, false);
        canvas.restore();
    }

    /** J: I-hand (pinky up) + gold J-curve showing the wrist motion */
    private void jHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 44*sc,  0, true);
        fg(canvas, x -  8*sc, y - 44*sc,  0, true);
        fg(canvas, x + 12*sc, y - 44*sc,  0, true);
        fg(canvas, x + 34*sc, y - 80*sc, 70, false);  // pinky up
        th(canvas, x - 44*sc, y - 22*sc, 32, 310f);
        // J-curve from pinky tip: down then hooks left
        Path jp = new Path();
        jp.moveTo(x + 46*sc, y - 80*sc);
        jp.cubicTo(x + 62*sc, y - 40*sc, x + 62*sc, y - 12*sc, x + 36*sc, y - 4*sc);
        canvas.drawPath(jp, motionP);
        canvas.drawLine(x + 36*sc, y - 4*sc,  x + 26*sc, y - 14*sc, motionP);
        canvas.drawLine(x + 36*sc, y - 4*sc,  x + 32*sc, y + 8*sc,  motionP);
    }

    /** Z: D-hand (index pointing) + gold Z-path traced in the air */
    private void zHand(Canvas canvas, float x, float y) {
        fg(canvas, x,         y - 105*sc, 95, false);
        fg(canvas, x - 22*sc, y - 48*sc,   0, true);
        fg(canvas, x + 18*sc, y - 48*sc,   0, true);
        fg(canvas, x + 38*sc, y - 42*sc,   0, true);
        th(canvas, x - 35*sc, y - 24*sc,  34, 330f);
        // Z-shape drawn above the pointing finger
        float zy  = y - 122*sc;
        float zL  = x - 30*sc, zR = x + 30*sc;
        canvas.drawLine(zL, zy,         zR, zy,         motionP);  // top stroke →
        canvas.drawLine(zR, zy,         zL, zy + 28*sc, motionP);  // diagonal ↙
        canvas.drawLine(zL, zy + 28*sc, zR, zy + 28*sc, motionP);  // bottom stroke →
        canvas.drawLine(zR, zy + 28*sc, zR - 10*sc, zy + 16*sc,   motionP); // arrow tip
    }

    /** YES: A-fist + up/down nod arrows showing the wrist-nod motion */
    private void yesHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 46*sc, 0, true);
        fg(canvas, x -  9*sc, y - 55*sc, 0, true);
        fg(canvas, x + 10*sc, y - 55*sc, 0, true);
        fg(canvas, x + 28*sc, y - 46*sc, 0, true);
        th(canvas, x - 40*sc, y - 18*sc, 34, 310f);
        // Double-headed nod arrow to the right of fist
        float ax = x + 58*sc, aT = y - 58*sc, aB = y - 18*sc;
        canvas.drawLine(ax, aT + 10*sc, ax, aB - 10*sc, motionP);
        canvas.drawLine(ax - 8*sc, aT + 20*sc, ax, aT + 10*sc, motionP); // up arrowhead
        canvas.drawLine(ax + 8*sc, aT + 20*sc, ax, aT + 10*sc, motionP);
        canvas.drawLine(ax - 8*sc, aB - 20*sc, ax, aB - 10*sc, motionP); // down arrowhead
        canvas.drawLine(ax + 8*sc, aB - 20*sc, ax, aB - 10*sc, motionP);
    }

    /** SORRY: A-fist + circular rubbing motion indicator on chest */
    private void sorryHand(Canvas canvas, float x, float y) {
        fg(canvas, x - 28*sc, y - 46*sc, 0, true);
        fg(canvas, x -  9*sc, y - 55*sc, 0, true);
        fg(canvas, x + 10*sc, y - 55*sc, 0, true);
        fg(canvas, x + 28*sc, y - 46*sc, 0, true);
        th(canvas, x - 40*sc, y - 18*sc, 34, 310f);
        // Clockwise circle around the fist center
        float cr = 40*sc, cy2 = y - 40*sc;
        canvas.drawArc(new RectF(x - cr, cy2 - cr, x + cr, cy2 + cr), -40, 300, false, motionP);
        // Arrow at end of arc
        float ex = x + cr * 0.77f, ey = cy2 - cr * 0.64f;
        canvas.drawLine(ex, ey, ex - 12*sc, ey - 4*sc, motionP);
        canvas.drawLine(ex, ey, ex - 4*sc,  ey + 12*sc, motionP);
    }

    /** THANK YOU: flat open hand + forward-motion arrow from chin */
    private void thankYouHand(Canvas canvas, float x, float y) {
        flat(canvas, x, y);
        // Forward arrow above hand
        float ay = y - 104*sc;
        canvas.drawLine(x - 28*sc, ay, x + 24*sc, ay, motionP);
        canvas.drawLine(x + 24*sc, ay, x + 14*sc, ay - 10*sc, motionP);
        canvas.drawLine(x + 24*sc, ay, x + 14*sc, ay + 10*sc, motionP);
    }

    /** PLEASE: flat hand + small clockwise circle (rubbing chest) */
    private void pleaseHand(Canvas canvas, float x, float y) {
        flat(canvas, x, y);
        float cr = 34*sc, cy2 = y - 68*sc;
        canvas.drawArc(new RectF(x - cr, cy2 - cr, x + cr, cy2 + cr), -60, 310, false, motionP);
        float ex = x + cr * 0.5f, ey = cy2 - cr * 0.87f;
        canvas.drawLine(ex, ey, ex + 12*sc, ey + 4*sc,  motionP);
        canvas.drawLine(ex, ey, ex + 4*sc,  ey - 12*sc, motionP);
    }

    // ── SIGN DISPATCH ─────────────────────────────────────────────────────────

    private void drawSign(Canvas canvas, float x, float y) {
        switch (currentSign) {
            // Word signs
            case "HELLO": case "GOODBYE": case "WELCOME": wave(canvas, x, y);          break;
            case "THANK YOU": thankYouHand(canvas, x, y); break;
            case "PLEASE":    pleaseHand(canvas, x, y);   break;
            case "YES":       yesHand(canvas, x, y);      break;
            case "SORRY":     sorryHand(canvas, x, y);    break;
            case "NO":                                     two(canvas, x, y);           break;
            case "HELP":                                   help(canvas, x, y);          break;
            case "I LOVE YOU":                             iLoveYou(canvas, x, y);      break;
            case "GOOD":                                   thumbUp(canvas, x, y);       break;
            case "BAD":                                    thumbDown(canvas, x, y);     break;
            case "OPEN":                                   openHand(canvas, x, y);      break;
            // Letters A–Z (every letter has its own distinct shape)
            case "A":  fist(canvas, x, y);    break;
            case "B":  openHand(canvas, x, y);break;
            case "C":  cHand(canvas, x, y);   break;
            case "D":  pointing(canvas, x, y);break;
            case "E":  eHand(canvas, x, y);   break;
            case "F":  fHand(canvas, x, y);   break;
            case "G":  gHand(canvas, x, y);   break;
            case "H":  hHand(canvas, x, y);   break;
            case "I":  iHand(canvas, x, y);   break;
            case "J":  jHand(canvas, x, y);   break; // distinct: I + J-curve arc
            case "K":  kHand(canvas, x, y);   break;
            case "L":  lHand(canvas, x, y);   break;
            case "M":  mHand(canvas, x, y);   break;
            case "N":  nHand(canvas, x, y);   break;
            case "O":  oHand(canvas, x, y);   break;
            case "P":  pHand(canvas, x, y);   break;
            case "Q":  qHand(canvas, x, y);   break;
            case "R":  rHand(canvas, x, y);   break; // distinct: V with crossed fingers
            case "S":  sHand(canvas, x, y);   break;
            case "T":  tHand(canvas, x, y);   break;
            case "U":  uHand(canvas, x, y);   break;
            case "V":  vHand(canvas, x, y);   break;
            case "W":  wHand(canvas, x, y);   break;
            case "X":  xHand(canvas, x, y);   break;
            case "Y":  yHand(canvas, x, y);   break;
            case "Z":  zHand(canvas, x, y);   break; // distinct: D + Z-path arc
            default:   openHand(canvas, x, y);break;
        }
    }

    // ── LABEL ─────────────────────────────────────────────────────────────────

    private void drawLabel(Canvas canvas) {
        String txt = label();
        if (txt.isEmpty()) return;
        labelP.setTextSize(30f * Math.min(sc, 1.6f));
        // Place label just below the signing hand so it stays close to the action
        float labelY = Math.min(rHaYDraw + 100*sc, getHeight() - 20f);
        canvas.drawText(txt, cx, labelY, labelP);
    }

    private String label() {
        switch (currentSign) {
            case "HELLO":     return "HELLO — wave hand";
            case "GOODBYE":   return "GOODBYE — wave";
            case "THANK YOU": return "THANK YOU — flat hand forward";
            case "PLEASE":    return "PLEASE — flat hand on chest";
            case "YES":       return "YES — nodding fist";
            case "NO":        return "NO — index & middle tap";
            case "HELP":      return "HELP — thumb up on palm";
            case "SORRY":     return "SORRY — fist on chest";
            case "WELCOME":   return "WELCOME — open arm gesture";
            case "GOOD":      return "GOOD — thumbs up";
            case "BAD":       return "BAD — thumbs down";
            case "I LOVE YOU":return "I LOVE YOU";
            case "J":         return "Letter J — pinky traces J downward";
            case "R":         return "Letter R — cross index over middle";
            case "Z":         return "Letter Z — index traces Z in air";
            case "?":         return "";
            default:
                if (currentSign.length() == 1) return "Letter  " + currentSign;
                return currentSign;
        }
    }

    // ── PUBLIC API ────────────────────────────────────────────────────────────

    public void setSign(String sign) {
        String newSign = (sign == null || sign.trim().isEmpty()) ? "?" : sign.trim().toUpperCase();
        if (!newSign.equals(currentSign) && signChangeAnimEnabled) {
            setScaleX(0.82f);
            setScaleY(0.82f);
            animate()
                .scaleX(1f).scaleY(1f)
                .setDuration(280)
                .setInterpolator(new android.view.animation.OvershootInterpolator(2.4f))
                .start();
        }
        currentSign = newSign;
        invalidate();
    }

    public void setSignChangeAnimEnabled(boolean enabled) {
        signChangeAnimEnabled = enabled;
    }

    /** Start waving animation (for HELLO/GOODBYE/WELCOME type signs). */
    public void startWave() {
        isAnimating = true;
        waveAnim.start();
        startIdle();
    }

    /** Start idle head-bob only (no hand wave). Use for static letter/sign display. */
    public void startIdle() {
        if (!idleAnim.isRunning()) idleAnim.start();
    }

    /** Stop wave animation; leave idle running. */
    public void stopWave() {
        isAnimating = false;
        waveAnim.cancel();
        waveAng = 0;
        invalidate();
    }

    /** Stop all animations. */
    public void stopAll() {
        isAnimating = false;
        waveAnim.cancel();
        idleAnim.cancel();
        waveAng = 0;
        headTilt = 0;
        invalidate();
    }
}
