package com.example.menu1;

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import java.util.List;

public class ASLAlphabetClassifier {

    public String classifyHandLandmarks(List<List<NormalizedLandmark>> hands) {
        if (hands == null || hands.isEmpty()) return "No hand detected";

        StringBuilder result = new StringBuilder();
        for (int h = 0; h < hands.size(); h++) {
            List<NormalizedLandmark> hand = hands.get(h);
            if (hand.size() >= 21) {
                if (result.length() > 0) result.append("  |  ");
                result.append(recognizeASLSign(hand));
            }
        }
        return result.length() > 0 ? result.toString() : "?";
    }

    private String recognizeASLSign(List<NormalizedLandmark> hand) {
        NormalizedLandmark wrist      = hand.get(0);
        NormalizedLandmark thumbMCP   = hand.get(2);
        NormalizedLandmark thumbTip   = hand.get(4);
        NormalizedLandmark indexMCP   = hand.get(5);
        NormalizedLandmark indexPIP   = hand.get(6);
        NormalizedLandmark indexDIP   = hand.get(7);
        NormalizedLandmark indexTip   = hand.get(8);
        NormalizedLandmark middleMCP  = hand.get(9);
        NormalizedLandmark middlePIP  = hand.get(10);
        NormalizedLandmark middleDIP  = hand.get(11);
        NormalizedLandmark middleTip  = hand.get(12);
        NormalizedLandmark ringMCP    = hand.get(13);
        NormalizedLandmark ringDIP    = hand.get(15);
        NormalizedLandmark ringTip    = hand.get(16);
        NormalizedLandmark pinkyMCP   = hand.get(17);
        NormalizedLandmark pinkyDIP   = hand.get(19);
        NormalizedLandmark pinkyTip   = hand.get(20);

        // Finger extension: tip above MCP in Y (smaller Y = higher on screen)
        boolean indexUp  = indexTip.y()  < indexMCP.y();
        boolean middleUp = middleTip.y() < middleMCP.y();
        boolean ringUp   = ringTip.y()   < ringMCP.y();
        boolean pinkyUp  = pinkyTip.y()  < pinkyMCP.y();

        // Finger curling: tip below DIP
        boolean indexCurled  = indexTip.y()  > indexDIP.y();
        boolean middleCurled = middleTip.y() > middleDIP.y();
        boolean ringCurled   = ringTip.y()   > ringDIP.y();
        boolean pinkyCurled  = pinkyTip.y()  > pinkyDIP.y();

        boolean allUp       = indexUp && middleUp && ringUp && pinkyUp;
        boolean allCurled   = !indexUp && !middleUp && !ringUp && !pinkyUp;

        boolean thumbUp    = thumbTip.y() < thumbMCP.y();
        boolean thumbDown  = thumbTip.y() > wrist.y();
        // Thumb extended sideways (right of MCP for right hand)
        boolean thumbSide  = Math.abs(thumbTip.x() - thumbMCP.x()) > 0.08f;
        boolean thumbTouch = Math.abs(thumbTip.x() - indexTip.x()) < 0.06f
                          && Math.abs(thumbTip.y() - indexTip.y()) < 0.06f;
        boolean handHigh   = indexTip.y() < wrist.y() - 0.12f;

        // ── WORD GESTURES (checked first, distinct conditions) ────────────────

        // HELLO: all 5 fingers open, thumb out sideways, hand high
        if (allUp && thumbSide && handHigh) return "HELLO";

        // THANK YOU: all 4 fingers up, thumb NOT extended sideways (near palm), hand not forced high
        if (allUp && !thumbSide && !handHigh) return "THANK YOU";

        // I LOVE YOU: thumb + index + pinky up, middle + ring curled
        if (thumbSide && indexUp && pinkyUp && middleCurled && ringCurled) return "I LOVE YOU";

        // GOOD: only thumb up, all fingers curled, thumbs-up shape
        if (thumbUp && allCurled && !thumbDown) return "GOOD";

        // BAD: thumb pointing down, all fingers curled
        if (thumbDown && allCurled && !thumbUp) return "BAD";

        // NO: index + middle up, others curled, no thumb side
        if (indexUp && middleUp && !ringUp && !pinkyUp && !thumbSide) return "NO";

        // HELP: all fingers up, thumb up
        if (allUp && thumbUp) return "HELP";

        // SORRY: closed fist, all curled, thumb wraps (no thumb side)
        if (allCurled && !thumbSide && !thumbUp) return "SORRY";

        // YES: fist nodding (all curled, thumb side) — closed fist variant
        if (allCurled && thumbSide) return "YES";

        // PLEASE: 4 fingers up, thumb near palm (overlaps THANK YOU at different height)
        if (allUp && !thumbSide && handHigh) return "PLEASE";

        // ── ASL LETTERS A – Z ────────────────────────────────────────────────

        // A: closed fist, thumb rests on side of index
        if (allCurled && thumbSide) return "A";

        // B: 4 fingers straight up, thumb folded across palm
        if (allUp && !thumbSide) return "B";

        // C: all fingers curved in C shape (tips near thumb level)
        if (!allCurled && !allUp
                && Math.abs(indexTip.y() - thumbTip.y()) < 0.18f
                && indexTip.x() > thumbTip.x() + 0.05f) return "C";

        // D: index up, others form O with thumb
        if (indexUp && !middleUp && !ringUp && !pinkyUp && thumbTouch) return "D";

        // E: all fingers bent into palm (tips at mid-palm height)
        if (indexCurled && middleCurled && ringCurled && pinkyCurled && !thumbSide) return "E";

        // F: thumb touches index tip, other 3 fingers up
        if (thumbTouch && middleUp && ringUp && pinkyUp) return "F";

        // G: index + thumb pointing sideways (horizontal)
        if (indexUp && !middleUp && !ringUp && !pinkyUp && thumbSide
                && Math.abs(indexTip.y() - thumbTip.y()) < 0.1f) return "G";

        // H: index + middle pointing sideways together
        if (indexUp && middleUp && !ringUp && !pinkyUp
                && Math.abs(indexTip.x() - middleTip.x()) < 0.06f) return "H";

        // I: only pinky up
        if (!indexUp && !middleUp && !ringUp && pinkyUp && !thumbSide) return "I";

        // K: index + middle up, thumb between them
        if (indexUp && middleUp && !ringUp && !pinkyUp
                && thumbTip.y() < indexMCP.y()) return "K";

        // L: index up + thumb sideways (L shape)
        if (indexUp && !middleUp && !ringUp && !pinkyUp && thumbSide) return "L";

        // M: three fingers folded over thumb (index+middle+ring curled)
        if (indexCurled && middleCurled && ringCurled && !pinkyUp && !thumbSide) return "M";

        // N: two fingers folded over thumb (index+middle curled)
        if (indexCurled && middleCurled && !ringUp && !pinkyUp && !thumbSide) return "N";

        // O: all fingers and thumb curve to form O
        if (!allUp && !allCurled && thumbTouch
                && Math.abs(indexTip.y() - middleTip.y()) < 0.08f) return "O";

        // R: index + middle crossed (close together)
        if (indexUp && middleUp && !ringUp && !pinkyUp
                && Math.abs(indexTip.x() - middleTip.x()) > 0.05f) return "V";  // treated as V here

        // U: index + middle up, close together
        if (indexUp && middleUp && !ringUp && !pinkyUp
                && Math.abs(indexTip.x() - middleTip.x()) <= 0.05f
                && Math.abs(indexTip.x() - middleTip.x()) > 0.02f) return "U";

        // V / Peace: index + middle spread apart
        if (indexUp && middleUp && !ringUp && !pinkyUp
                && Math.abs(indexTip.x() - middleTip.x()) > 0.08f) return "V";

        // W: index + middle + ring up
        if (indexUp && middleUp && ringUp && !pinkyUp) return "W";

        // X: index hooked / partially curled
        if (indexCurled && !indexUp && !middleUp && !ringUp && !pinkyUp && !thumbSide) return "X";

        // Y: thumb + pinky out, others curled
        if (thumbSide && pinkyUp && !indexUp && !middleUp && !ringUp) return "Y";

        // Z: index pointing (motion sign — approximate with D)
        if (indexUp && !middleUp && !ringUp && !pinkyUp && !thumbSide) return "Z";

        return "?";
    }
}
