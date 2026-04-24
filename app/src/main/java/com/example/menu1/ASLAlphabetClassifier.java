package com.example.menu1;

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import java.util.List;

public class ASLAlphabetClassifier {

    public String classifyHandLandmarks(List<List<NormalizedLandmark>> hands) {
        if (hands == null || hands.isEmpty()) {
            return "No hand detected";
        }

        StringBuilder result = new StringBuilder();

        for (int h = 0; h < hands.size(); h++) {
            List<NormalizedLandmark> hand = hands.get(h);
            if (hand.size() >= 21) {
                String sign = recognizeASLSign(hand);
                result.append(sign);
            }
            if (h < hands.size() - 1) {
                result.append("\n");
            }
        }

        return result.toString();
    }

    private String recognizeASLSign(List<NormalizedLandmark> hand) {
        // Get key landmarks
        NormalizedLandmark wrist = hand.get(0);
        NormalizedLandmark thumbMCP = hand.get(2);
        NormalizedLandmark thumbIP = hand.get(3);
        NormalizedLandmark thumbTip = hand.get(4);

        NormalizedLandmark indexMCP = hand.get(5);
        NormalizedLandmark indexPIP = hand.get(6);
        NormalizedLandmark indexDIP = hand.get(7);
        NormalizedLandmark indexTip = hand.get(8);

        NormalizedLandmark middleMCP = hand.get(9);
        NormalizedLandmark middlePIP = hand.get(10);
        NormalizedLandmark middleDIP = hand.get(11);
        NormalizedLandmark middleTip = hand.get(12);

        NormalizedLandmark ringMCP = hand.get(13);
        NormalizedLandmark ringPIP = hand.get(14);
        NormalizedLandmark ringDIP = hand.get(15);
        NormalizedLandmark ringTip = hand.get(16);

        NormalizedLandmark pinkyMCP = hand.get(17);
        NormalizedLandmark pinkyPIP = hand.get(18);
        NormalizedLandmark pinkyDIP = hand.get(19);
        NormalizedLandmark pinkyTip = hand.get(20);

        // Finger extension
        boolean indexExtended = indexTip.y() < indexMCP.y();
        boolean middleExtended = middleTip.y() < middleMCP.y();
        boolean ringExtended = ringTip.y() < ringMCP.y();
        boolean pinkyExtended = pinkyTip.y() < pinkyMCP.y();
        boolean thumbExtended = thumbTip.x() > thumbMCP.x();
        boolean allFingersExtended = indexExtended && middleExtended && ringExtended && pinkyExtended;
        boolean allFingersCurled = !indexExtended && !middleExtended && !ringExtended && !pinkyExtended;

        // Thumb position
        boolean thumbNearPalm = Math.abs(thumbTip.x() - wrist.x()) < 0.1;
        boolean thumbTouchingFingers = Math.abs(thumbTip.x() - indexTip.x()) < 0.05;
        boolean thumbUp = thumbTip.y() < thumbMCP.y();
        boolean thumbDown = thumbTip.y() > wrist.y();

        // Finger curling
        boolean indexCurled = indexTip.y() > indexDIP.y();
        boolean middleCurled = middleTip.y() > middleDIP.y();
        boolean ringCurled = ringTip.y() > ringDIP.y();
        boolean pinkyCurled = pinkyTip.y() > pinkyDIP.y();

        // Hand position
        boolean handHigh = indexTip.y() < wrist.y() - 0.1f;
        boolean handLow = indexTip.y() > wrist.y() + 0.1f;

        // ============ WORD GESTURES (Distinct conditions) ============

        // HELLO - Open hand, thumb out, wave motion (hand high/neutral)
        if (allFingersExtended && thumbExtended && !thumbNearPalm) {
            return "👋 HELLO";
        }

        // GOODBYE - Open hand wave (same as Hello but detected separately)
        if (allFingersExtended && thumbExtended && !thumbNearPalm) {
            return "👋 GOODBYE";
        }

        // THANK YOU - Flat hand from chin moving forward (fingers together, thumb near palm)
        if (allFingersExtended && !thumbExtended && thumbNearPalm) {
            return "🙏 THANK YOU";
        }

        // PLEASE - Flat hand circling chest (fingers together, thumb near palm, hand on chest level)
        if (allFingersExtended && !thumbExtended && thumbNearPalm && !handHigh) {
            return "🙏 PLEASE";
        }

        // YES - Nodding fist (all fingers curled)
        if (allFingersCurled) {
            return "👍 YES";
        }

        // NO - Two fingers tapping thumb
        if (indexExtended && middleExtended && !ringExtended && !pinkyExtended && !thumbExtended) {
            return "👎 NO";
        }

        // HELP - Thumb up on open palm
        if (allFingersExtended && thumbUp && thumbExtended) {
            return "🆘 HELP";
        }

        // LOVE - Crossed fingers (index and middle crossed)
        if (indexExtended && middleExtended && ringCurled && pinkyCurled && thumbExtended) {
            return "❤️ LOVE";
        }

        // GOOD - Thumbs up only
        if (thumbUp && !indexExtended && !middleExtended && !ringExtended && !pinkyExtended && thumbExtended) {
            return "👍 GOOD";
        }

        // BAD - Thumbs down
        if (thumbDown && !indexExtended && !middleExtended && !ringExtended && !pinkyExtended) {
            return "👎 BAD";
        }

        // HAPPY - Open hand brushing up (fingers up, hand high)
        if (allFingersExtended && handHigh && thumbExtended) {
            return "😊 HAPPY";
        }

        // SAD - Open hand brushing down (fingers up, hand low)
        if (allFingersExtended && handLow && thumbExtended) {
            return "😢 SAD";
        }

        // SORRY - Fist on chest (all fingers curled, thumb near palm)
        if (allFingersCurled && thumbNearPalm) {
            return "😔 SORRY";
        }

        // WELCOME - Open hand moving toward body (fingers together, thumb out)
        if (allFingersExtended && thumbExtended && thumbNearPalm) {
            return "🎉 WELCOME";
        }

        // ============ ASL LETTERS A-Z ============

        if (!indexExtended && !middleExtended && !ringExtended && !pinkyExtended && thumbNearPalm) return "A";
        if (indexExtended && middleExtended && ringExtended && pinkyExtended && !thumbExtended) return "B";
        if (thumbTip.y() < thumbMCP.y() && indexTip.y() < indexMCP.y() && indexTip.x() > indexMCP.x() + 0.1) return "C";
        if (indexExtended && !middleExtended && !ringExtended && !pinkyExtended) return "D";
        if (!indexExtended && !middleExtended && !ringExtended && !pinkyExtended && !thumbExtended) return "E";
        if (thumbTouchingFingers && middleExtended && ringExtended && pinkyExtended) return "F";
        if (indexExtended && thumbExtended && !middleExtended && !ringExtended && !pinkyExtended && Math.abs(indexTip.x() - thumbTip.x()) < 0.1) return "G";
        if (indexExtended && middleExtended && !ringExtended && !pinkyExtended && Math.abs(indexTip.x() - middleTip.x()) < 0.05) return "H";
        if (!indexExtended && !middleExtended && !ringExtended && pinkyExtended) return "I";
        if (!indexExtended && !middleExtended && !ringExtended && pinkyExtended) return "J";
        if (indexExtended && middleExtended && !ringExtended && !pinkyExtended && thumbTip.y() < indexMCP.y() && thumbTip.y() > middleMCP.y()) return "K";
        if (indexExtended && thumbExtended && !middleExtended && !ringExtended && !pinkyExtended) return "L";
        if (indexCurled && middleCurled && ringCurled && !pinkyExtended && !thumbExtended) return "M";
        if (indexCurled && middleCurled && !ringExtended && !pinkyExtended && !thumbExtended) return "N";
        if (thumbTouchingFingers && !middleExtended && !ringExtended && !pinkyExtended) return "O";
        if (!indexExtended && thumbExtended && !middleExtended && !ringExtended && !pinkyExtended) return "P";
        if (!indexExtended && !thumbExtended && !middleExtended && !ringExtended && !pinkyExtended) return "Q";
        if (indexExtended && middleExtended && !ringExtended && !pinkyExtended && Math.abs(indexTip.x() - middleTip.x()) > 0.05) return "R";
        if (!indexExtended && !middleExtended && !ringExtended && !pinkyExtended && !thumbExtended) return "S";
        if (!indexExtended && !middleExtended && !ringExtended && !pinkyExtended && thumbTip.y() < indexMCP.y() && thumbTip.y() > middleMCP.y()) return "T";
        if (indexExtended && middleExtended && !ringExtended && !pinkyExtended && Math.abs(indexTip.x() - middleTip.x()) < 0.05) return "U";
        if (indexExtended && middleExtended && !ringExtended && !pinkyExtended && Math.abs(indexTip.x() - middleTip.x()) > 0.05) return "V";
        if (indexExtended && middleExtended && ringExtended && !pinkyExtended) return "W";
        if (indexCurled && !middleExtended && !ringExtended && !pinkyExtended && !thumbExtended) return "X";
        if (thumbExtended && pinkyExtended && !indexExtended && !middleExtended && !ringExtended) return "Y";
        if (indexExtended && !middleExtended && !ringExtended && !pinkyExtended) return "Z";

        // Count fingers
        int count = 0;
        if (indexExtended) count++;
        if (middleExtended) count++;
        if (ringExtended) count++;
        if (pinkyExtended) count++;

        if (count > 0) return String.valueOf(count);

        return "?";
    }
}