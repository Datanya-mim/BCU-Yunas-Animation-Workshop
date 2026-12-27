
package page.anim;

import javax.swing.JOptionPane;
import javax.swing.JLabel;
import page.MainLocale;
import page.Page;

public final class AnimKeys {
    private AnimKeys() {
    }

    public static void show(Page parent) {
        String title = loc("animkeys", "Animation editor shortcuts");
        String body = loc("animkeytext", null);
        if (body == null || body.isEmpty() || body.equals("animkeytext"))
            body = defaultText();
        String[] parts = body.split("\\|");
        StringBuilder sb = new StringBuilder("<html>");
        for (String s : parts) {
            if (sb.length() > 6)
                sb.append("<br>");
            sb.append(s);
        }
        JLabel lab = new JLabel(sb.toString());
        JOptionPane.showMessageDialog(null, lab, title,
                JOptionPane.INFORMATION_MESSAGE);
    }

    private static String loc(String key, String fallback) {
        try {
            String s = MainLocale.getLoc(0, key);
            if (s == null || s.isEmpty() || s.equals(key))
                return fallback;
            return s;
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static String defaultText() {
        return "F1  -  this help<br>"
                + "mouse wheel  -  zoom the preview | Ctrl+wheel  -  timeline zoom<br>"
                + "drag  -  pan the preview / move the selected part<br>"
                + "Multi-lane timeline button  -  edit all parts, drag diamonds to retime, Ctrl+C/X/V, Delete<br>"
                + "M / Shift+M  -  add / remove a hit mark; J / Shift+J  -  jump to active / next mark<br>"
                + "Onion skin  -  adjacent frames or keyframes, M mark as reference ghost<br>"
                + "Right-click part rows (anim/model editor)  -  hide / solo / lock in the preview<br>"
                + "Undo / redo  -  keeps selected parts, playhead, zoom and timeline view<br>"
                + "Ctrl+arrows  -  nudge parts (Ctrl+Shift = 10)<br>"
                + "&times;0.25 ... &times;4  -  playback speed button<br>"
                + "undo / redo  -  header buttons (each edit is recorded, capped at 80 steps)<br>"
                + "save  -  writes the animation (same bytes as the original; auto-save also runs)";
    }
}
