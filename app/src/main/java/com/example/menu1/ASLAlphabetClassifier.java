package com.example.menu1;

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import java.util.List;

/**
 * Classifies ASL hand signs from MediaPipe landmarks.
 *
 * All distance/position thresholds are normalised to hand scale
 * (wrist-to-middle-MCP distance) so detection is robust at any
 * distance from the camera.
 *
 * Rule ordering: most-specific / most-distinctive first so a
 * general rule cannot shadow a more precise one below it.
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
        NormalizedLandmark thumbMCP  = hand.get(2);
        NormalizedLandmark thumbTip  = hand.get(4);
        NormalizedLandmark indexMCP  = hand.get(5);
        NormalizedLandmark indexPIP  = hand.get(6);
        NormalizedLandmark indexDIP  = hand.get(7);
        NormalizedLandmark indexTip  = hand.get(8);
        NormalizedLandmark middleMCP = hand.get(9);
        NormalizedLandmark middlePIP = hand.get(10);
        NormalizedLandmark middleTip = hand.get(12);
        NormalizedLandmark ringMCP   = hand.get(13);
        NormalizedLandmark ringPIP   = hand.get(14);
        NormalizedLandmark ringTip   = hand.get(16);
        NormalizedLandmark pinkyMCP  = hand.get(17);
        NormalizedLandmark pinkyPIP  = hand.get(18);
        NormalizedLandmark pinkyTip  = hand.get(20);

        // ── Scale: wrist-to-middle-MCP, normalises every threshold ─────────
        float scale = dist(wrist, middleMCP);
        if (scale < 0.01f) return "?";

        // Extension amount per finger: positive → finger pointing UP (tip above MCP)
        float iExt = indexMCP.y()  - indexTip.y();
        float mExt = middleMCP.y() - middleTip.y();
        float rExt = ringMCP.y()   - ringTip.y();
        float pExt = pinkyMCP.y()  - pinkyTip.y();

        float th = scale * 0.18f;   // minimum extension to call a finger "up"

        boolean iUp = iExt > th;
        boolean mUp = mExt > th;
        boolean rUp = rExt > th;
        boolean pUp = pExt > th;

        // Curled: tip has fallen below its PIP joint
        boolean iCurl = indexTip.y()  > indexPIP.y();
        boolean mCurl = middleTip.y() > middlePIP.y();
        boolean rCurl = ringTip.y()   > ringPIP.y();
        boolean pCurl = pinkyTip.y()  > pinkyPIP.y();

        // Bent: between extended and curled (used for X hook, P/Q direction)
        boolean iBent  = !iUp && !iCurl;

        // Horizontal: finger tip near-level with its MCP (pointing sideways, not up)
        boolean iHoriz = Math.abs(iExt) < scale * 0.10f;
        boolean mHoriz = Math.abs(mExt) < scale * 0.10f;

        boolean allUp   = iUp   && mUp   && rUp   && pUp;
        boolean allCurl = iCurl && mCurl && rCurl && pCurl;

        // ── Thumb ──────────────────────────────────────────────────────────
        float tExt = thumbMCP.y() - thumbTip.y();
        boolean tUp   = tExt > scale * 0.22f;          // thumb pointing clearly upward
        boolean tDown = thumbTip.y() > wrist.y() + scale * 0.08f;  // past wrist = thumbs-down
        boolean tOut  = dist(thumbTip, indexMCP) > scale * 0.52f;  // thumb spread away from palm

        // Thumb touching another fingertip
        boolean tTouchIdx = dist(thumbTip, indexTip)  < scale * 0.30f;
        boolean tTouchMid = dist(thumbTip, middleTip) < scale * 0.36f;

        // ── Position helpers ───────────────────────────────────────────────
        boolean handHigh = indexTip.y() < wrist.y() - scale * 0.50f;
        float   imDist   = Math.abs(indexTip.x() - middleTip.x());   // index-middle x-spread
        float   palmY    = (indexMCP.y() + middleMCP.y()
                          + ringMCP.y()  + pinkyMCP.y()) * 0.25f;

        // ══════════════════════════════════════════════════════════════════
        //  WORD SIGNS — only shapes that are truly visually distinct
        // ══════════════════════════════════════════════════════════════════

        // HELLO: all 5 open, thumb spread, hand raised
        if (allUp && tOut && handHigh) return "HELLO";

        // I LOVE YOU: thumb + index + pinky out, middle + ring curled
        if (tOut && iUp && pUp && mCurl && rCurl) return "I LOVE YOU";

        // GOOD (thumbs-up): tight fist + thumb pointing clearly upward
        if (tUp && !tDown && iCurl && mCurl && rCurl && pCurl) return "GOOD";

        // BAD (thumbs-down): tight fist + thumb pointing past wrist
        if (tDown && !tUp && iCurl && mCurl && rCurl && pCurl) return "BAD";

        // ══════════════════════════════════════════════════════════════════
        //  LETTERS  — ordered most-specific first
        // ══════════════════════════════════════════════════════════════════

        // ── Single-extended-finger group ───────────────────────────────────

        // Y  thumb + pinky, middle three curled
        if (tOut && pUp && !iUp && !mUp && !rUp) return "Y";

        // L  index up + thumb out sideways (clear L-shape, thumb NOT pointing up)
        if (iUp && !mUp && !rUp && !pUp && tOut && !tUp) return "L";

        // I  only pinky up, no thumb extension
        if (!iUp && !mUp && !rUp && pUp && !tOut) return "I";

        // ── Two-finger-up group (index + middle) ───────────────────────────

        // K  index + middle up, thumb pointing up between them
        if (iUp && mUp && !rUp && !pUp && tUp && !tOut) return "K";

        // V  index + middle widely spread
        if (iUp && mUp && !rUp && !pUp && imDist > scale * 0.25f) return "V";

        // R  index + middle up, nearly touching/crossing (crossed fingers)
        if (iUp && mUp && !rUp && !pUp && imDist < scale * 0.07f) return "R";

        // U  index + middle up, close together (not crossed)
        if (iUp && mUp && !rUp && !pUp && imDist < scale * 0.20f) return "U";

        // H  index + middle HORIZONTAL (pointing sideways, tips at MCP level)
        //    Checked SEPARATELY from the up-group so iUp=false fingers can still match
        if (iHoriz && mHoriz && !rUp && !pUp && !tOut
                && Math.abs(indexTip.y() - middleTip.y()) < scale * 0.10f) return "H";

        // NO  two-finger tap — index + middle both extended but neither clearly horizontal
        //     (any remaining case after V/R/U — avoids being swallowed by H)
        if (iUp && mUp && !rUp && !pUp) return "NO";

        // ── Three-finger-up group ──────────────────────────────────────────

        // W  index + middle + ring all up
        if (iUp && mUp && rUp && !pUp) return "W";

        // ── Pointing / single-index group ──────────────────────────────────

        // F  thumb + index form OK ring, middle + ring + pinky up
        if (tTouchIdx && !iUp && mUp && rUp && pUp) return "F";

        // D  index pointing up, thumb touching middle (others curl to form O-ring)
        if (iUp && !mUp && !rUp && !pUp && tTouchMid) return "D";

        // Z  index up only, no thumb contact or extension (traces Z in air)
        if (iUp && !mUp && !rUp && !pUp && !tOut && !tTouchMid) return "Z";

        // G  index HORIZONTAL + thumb out sideways (both pointing sideways)
        if (iHoriz && !mUp && !rUp && !pUp && tOut) return "G";

        // P  like K but tilted: index bent forward-downward, thumb out
        if (!iUp && !mUp && !rUp && !pUp && tOut
                && indexTip.y() > indexMCP.y() + scale * 0.10f) return "P";

        // ── Open-hand group ────────────────────────────────────────────────

        // B  all 4 fingers up, thumb folded across palm (NOT spread out)
        if (allUp && !tOut) return "B";

        // ── Rounded / O-shape group ────────────────────────────────────────

        // O  thumb + index form circle; none fully up or curled
        if (!allUp && !allCurl && tTouchIdx
                && Math.abs(indexTip.y() - middleTip.y()) < scale * 0.28f) return "O";

        // C  C-curve arc: not closed into O, fingers in visible arc
        if (!allUp && !allCurl && !tTouchIdx
                && indexTip.x() > thumbTip.x() + scale * 0.15f
                && Math.abs(indexTip.y() - thumbTip.y()) < scale * 0.52f) return "C";

        // ── Closed-fist variants — ordered by thumb position ───────────────

        // S  fist + thumb OVER finger tops (thumbTip higher/lower-Y than fingertips)
        if (allCurl && !tOut
                && thumbTip.y() < indexTip.y()  - scale * 0.04f
                && thumbTip.y() < middleTip.y() - scale * 0.04f) return "S";

        // T  fist + thumb UP poking between index and middle fingers
        if (allCurl && tUp && !tOut) return "T";

        // E  all fingers curled with tips close to palm centre (hooked, not tight fist)
        if (iCurl && mCurl && rCurl && pCurl && !tOut && !tUp
                && Math.abs(indexTip.y() - palmY) < scale * 0.28f) return "E";

        // A  compact fist, thumb resting to the side (not over fingers, not pointing up)
        if (allCurl && !tOut && !tUp) return "A";

        // M  index + middle + ring folded over thumb, pinky neutral/curled
        if (iCurl && mCurl && rCurl && !pUp && !tOut) return "M";

        // N  index + middle folded over thumb, ring + pinky neutral
        if (iCurl && mCurl && !rCurl && !tOut) return "N";

        // X  index bent/hooked at mid-flex, all other fingers curled
        if (iBent && mCurl && rCurl && pCurl && !tOut) return "X";

        // Q  like G rotated downward — thumb + index both pointing down
        if (!iUp && !mUp && !rUp && !pUp && tOut
                && thumbTip.y() > wrist.y()) return "Q";

        // ── Fallback word signs (static shape is same as a letter) ─────────

        // HELP  all 4 + thumb up (after B which has !tOut, this adds tUp)
        if (allUp && tUp) return "HELP";

        // THANK YOU / PLEASE  flat-open hand (same static pose as B, reached only with tOut)
        if (allUp && tOut) return "THANK YOU";

        // YES / SORRY  remaining fist that didn't match S, T, E, or A
        if (allCurl) return "YES";

        return "?";
    }
}
