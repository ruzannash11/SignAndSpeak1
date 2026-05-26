package com.example.SignAndSpeak;

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import java.util.List;

/**
 * Classifies ASL hand signs from 21 MediaPipe landmarks.
 *
 * All thresholds are normalised to the wrist→middle-MCP span so the
 * classifier is scale-independent.  Rules are ordered most-specific first
 * to prevent a general pattern shadowing a precise one.
 */
public class ASLAlphabetClassifier {

    // ── Helpers ───────────────────────────────────────────────────────────────

    private float dist(NormalizedLandmark a, NormalizedLandmark b) {
        float dx = a.x() - b.x(), dy = a.y() - b.y();
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    // ── Public entry point ────────────────────────────────────────────────────

    public String classifyHandLandmarks(List<List<NormalizedLandmark>> hands) {
        if (hands == null || hands.isEmpty()) return "No hand detected";
        StringBuilder result = new StringBuilder();
        for (List<NormalizedLandmark> hand : hands) {
            if (hand.size() >= 21) {
                if (result.length() > 0) result.append("  |  ");
                result.append(recognizeASLSign(hand));
            }
        }
        return result.length() > 0 ? result.toString() : "?";
    }

    // ── Core classifier ───────────────────────────────────────────────────────

    private String recognizeASLSign(List<NormalizedLandmark> hand) {

        // ── Landmarks ──────────────────────────────────────────────────────
        NormalizedLandmark wrist     = hand.get(0);
        NormalizedLandmark thumbCMC  = hand.get(1);
        NormalizedLandmark thumbMCP  = hand.get(2);
        NormalizedLandmark thumbIP   = hand.get(3);
        NormalizedLandmark thumbTip  = hand.get(4);
        NormalizedLandmark indexMCP  = hand.get(5);
        NormalizedLandmark indexPIP  = hand.get(6);
        NormalizedLandmark indexDIP  = hand.get(7);
        NormalizedLandmark indexTip  = hand.get(8);
        NormalizedLandmark middleMCP = hand.get(9);
        NormalizedLandmark middlePIP = hand.get(10);
        NormalizedLandmark middleDIP = hand.get(11);
        NormalizedLandmark middleTip = hand.get(12);
        NormalizedLandmark ringMCP   = hand.get(13);
        NormalizedLandmark ringPIP   = hand.get(14);
        NormalizedLandmark ringDIP   = hand.get(15);
        NormalizedLandmark ringTip   = hand.get(16);
        NormalizedLandmark pinkyMCP  = hand.get(17);
        NormalizedLandmark pinkyPIP  = hand.get(18);
        NormalizedLandmark pinkyDIP  = hand.get(19);
        NormalizedLandmark pinkyTip  = hand.get(20);

        // ── Scale ──────────────────────────────────────────────────────────
        float scale = dist(wrist, middleMCP);
        if (scale < 0.01f) return "?";

        // ── Finger extension: positive = tip above MCP (pointing up) ───────
        float iExt = indexMCP.y()  - indexTip.y();
        float mExt = middleMCP.y() - middleTip.y();
        float rExt = ringMCP.y()   - ringTip.y();
        float pExt = pinkyMCP.y()  - pinkyTip.y();

        float extTh = scale * 0.20f;   // minimum extension for "up"

        boolean iUp = iExt > extTh;
        boolean mUp = mExt > extTh;
        boolean rUp = rExt > extTh;
        boolean pUp = pExt > extTh;

        // ── Curl: tip below PIP = finger tightly curled ────────────────────
        boolean iCurl = indexTip.y()  > indexPIP.y()  + scale * 0.04f;
        boolean mCurl = middleTip.y() > middlePIP.y() + scale * 0.04f;
        boolean rCurl = ringTip.y()   > ringPIP.y()   + scale * 0.04f;
        boolean pCurl = pinkyTip.y()  > pinkyPIP.y()  + scale * 0.04f;

        // ── Hook: DIP bent significantly below PIP (E-shape) ───────────────
        boolean iHook = indexDIP.y()  > indexPIP.y()  + scale * 0.06f;
        boolean mHook = middleDIP.y() > middlePIP.y() + scale * 0.06f;
        boolean rHook = ringDIP.y()   > ringPIP.y()   + scale * 0.06f;
        boolean pHook = pinkyDIP.y()  > pinkyPIP.y()  + scale * 0.06f;

        // ── Bent-but-not-curled (X hook position) ──────────────────────────
        boolean iBent = !iUp && !iCurl;

        // ── Horizontal: tip near MCP height, pointing sideways ─────────────
        boolean iHoriz = Math.abs(iExt) < scale * 0.12f;
        boolean mHoriz = Math.abs(mExt) < scale * 0.12f;

        boolean allUp   = iUp   && mUp   && rUp   && pUp;
        boolean allCurl = iCurl && mCurl && rCurl && pCurl;

        // ── Thumb state ────────────────────────────────────────────────────
        float tExt   = thumbMCP.y() - thumbTip.y();
        boolean tUp   = tExt > scale * 0.22f;
        boolean tDown = thumbTip.y() > wrist.y() + scale * 0.10f;
        boolean tOut  = dist(thumbTip, indexMCP) > scale * 0.55f;

        // Thumb touching fingertips
        boolean tTouchIdx = dist(thumbTip, indexTip)  < scale * 0.28f;
        boolean tTouchMid = dist(thumbTip, middleTip) < scale * 0.32f;
        boolean tTouchRing= dist(thumbTip, ringTip)   < scale * 0.32f;

        // Thumb tip is in front of (above) the index finger's PIP — used for S vs A
        boolean thumbOverFingers = thumbTip.y() < indexPIP.y() - scale * 0.04f
                                && thumbTip.y() < middlePIP.y() - scale * 0.04f;

        // ── Position helpers ───────────────────────────────────────────────
        boolean handHigh = indexTip.y() < wrist.y() - scale * 0.55f;
        float   imDist   = Math.abs(indexTip.x() - middleTip.x());
        float   palmY    = (indexMCP.y() + middleMCP.y()
                          + ringMCP.y()  + pinkyMCP.y()) * 0.25f;

        // ── Index tip height relative to MCP knuckle line ──────────────────
        boolean indexTipNearPalm = Math.abs(indexTip.y() - palmY) < scale * 0.22f;

        // ══════════════════════════════════════════════════════════════════
        //  WORD SIGNS — visually distinct shapes, checked first
        // ══════════════════════════════════════════════════════════════════

        // HELLO: all 5 open, thumb spread, hand raised above ear level
        if (allUp && tOut && handHigh) return "HELLO";

        // I LOVE YOU: thumb + index + pinky out, middle + ring curled
        if (tOut && iUp && pUp && mCurl && rCurl) return "I LOVE YOU";

        // GOOD (thumbs-up): tight fist + thumb clearly up
        if (tUp && !tDown && iCurl && mCurl && rCurl && pCurl) return "GOOD";

        // BAD (thumbs-down): tight fist + thumb clearly down past wrist
        if (tDown && !tUp && iCurl && mCurl && rCurl && pCurl) return "BAD";

        // ══════════════════════════════════════════════════════════════════
        //  LETTERS — ordered most-specific / most-distinctive first
        // ══════════════════════════════════════════════════════════════════

        // ── Y: thumb + pinky out, middle three fingers curled ──────────────
        if (tOut && pUp && !iUp && !mUp && !rUp) return "Y";

        // ── L: index clearly up + thumb spread out sideways (not up) ───────
        if (iUp && !mUp && !rUp && !pUp && tOut && !tUp) return "L";

        // ── K: index + middle up, thumb pointing upward between them ────────
        if (iUp && mUp && !rUp && !pUp && tUp && !tOut) return "K";

        // ── Three-finger group ─────────────────────────────────────────────

        // W: index + middle + ring all clearly up
        if (iUp && mUp && rUp && !pUp && !tOut) return "W";

        // F: thumb + index tip touch (OK ring), middle + ring + pinky up
        if (tTouchIdx && !iUp && mUp && rUp && pUp) return "F";

        // ── V / R / U group (index + middle up) ────────────────────────────

        // R: index + middle crossed — tips very close in x (< 6% scale)
        if (iUp && mUp && !rUp && !pUp && imDist < scale * 0.06f) return "R";

        // V: index + middle widely spread apart (> 22% scale)
        if (iUp && mUp && !rUp && !pUp && imDist > scale * 0.22f) return "V";

        // U: index + middle up and close together (between R and V thresholds)
        if (iUp && mUp && !rUp && !pUp && imDist < scale * 0.18f) return "U";

        // H: index + middle HORIZONTAL (pointing sideways, not up)
        if (iHoriz && mHoriz && !rUp && !pUp && !tOut
                && Math.abs(indexTip.y() - middleTip.y()) < scale * 0.10f) return "H";

        // NO: index + middle extended (remaining two-up case)
        if (iUp && mUp && !rUp && !pUp) return "NO";

        // ── D: index pointing up, thumb touching middle tip ─────────────────
        // Check index clearly extended and middle/ring/pinky not extended
        if (iUp && !mUp && !rUp && !pUp && tTouchMid && !tOut) return "D";

        // ── G: index horizontal + thumb out sideways ────────────────────────
        if (iHoriz && !mHoriz && !mUp && !rUp && !pUp && tOut) return "G";

        // ── B: all 4 fingers clearly up, thumb folded (not spread) ──────────
        if (allUp && !tOut) return "B";

        // ── Open-hand word signs (after B so they don't shadow it) ──────────
        if (allUp && tUp)  return "HELP";
        if (allUp && tOut) return "THANK YOU";

        // ── I: only pinky up, no thumb extension ────────────────────────────
        if (!iUp && !mUp && !rUp && pUp && !tOut) return "I";

        // ── Z: index pointing up only, no thumb out or contact ───────────────
        if (iUp && !mUp && !rUp && !pUp && !tOut && !tTouchMid) return "Z";

        // ── O: thumb + index tips form a circle, others curve in ─────────────
        if (!allUp && !allCurl && tTouchIdx
                && dist(thumbTip, middleTip) < scale * 0.50f
                && Math.abs(indexTip.y() - middleTip.y()) < scale * 0.30f) return "O";

        // ── C: clear C-curve, fingers in arc, not closed ─────────────────────
        if (!allUp && !allCurl && !tTouchIdx
                && indexTip.x() > thumbTip.x() + scale * 0.18f
                && Math.abs(indexTip.y() - thumbTip.y()) < scale * 0.55f
                && !allCurl) return "C";

        // ── P: like K angled downward ─────────────────────────────────────────
        if (iUp && mUp && !rUp && !pUp && tOut
                && indexTip.y() > indexMCP.y() + scale * 0.08f) return "P";

        // ── Q: index + thumb both pointing downward ───────────────────────────
        if (!iUp && !mUp && !rUp && !pUp && tOut
                && thumbTip.y() > wrist.y()
                && indexTip.y() > indexMCP.y()) return "Q";

        // ── Closed-fist cluster — ordered by thumb placement ─────────────────

        // S: tight fist + thumb wraps OVER the finger tops (thumb tip above PIP line)
        if (allCurl && !tOut && thumbOverFingers) return "S";

        // T: tight fist + thumb UP poking between index and middle
        if (allCurl && tUp && !tOut) return "T";

        // E: all 4 fingers hooked (DIP bent forward), tips near palm, thumb tucked
        // Distinguished from A/S by the hook at DIP joints
        if (iHook && mHook && rHook && pHook && !tOut && !tUp
                && indexTipNearPalm) return "E";

        // M: index + middle + ring curled over thumb, pinky also curled
        // Thumb tucked under 3 fingers (thumb tip deeper/below index+middle+ring tips)
        if (iCurl && mCurl && rCurl && pCurl && !tOut && !tUp
                && thumbTip.y() > indexTip.y() - scale * 0.10f
                && thumbTip.y() > middleTip.y() - scale * 0.10f
                && thumbTip.y() > ringTip.y()   - scale * 0.10f) return "M";

        // N: index + middle curled over thumb, ring and pinky also curled
        // Thumb under first two fingers (not as deep as M)
        if (iCurl && mCurl && rCurl && pCurl && !tOut && !tUp
                && thumbTip.y() > indexTip.y() - scale * 0.10f
                && thumbTip.y() > middleTip.y() - scale * 0.10f) return "N";

        // A: compact fist, thumb beside fingers (not over them, not pointing up)
        if (allCurl && !tOut && !tUp && !thumbOverFingers) return "A";

        // X: index bent/hooked, all other fingers curled
        if (iBent && mCurl && rCurl && pCurl && !tOut) return "X";

        // ── Fallback word signs for remaining fist shapes ─────────────────────
        if (allCurl) return "YES";

        // SORRY / PLEASE — fist with circular motion (same static pose — last resort)
        return "SORRY";
    }
}
