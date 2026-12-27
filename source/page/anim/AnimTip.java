
package page.anim;

import javax.swing.JComponent;
import page.MainLocale;

public final class AnimTip {
    private AnimTip() {
    }

    public static void set(JComponent c, String key) {
        if (c == null) {
            return;
        }
        String s = MainLocale.getLoc(0, key);
        if (s == null || s.isEmpty() || s.equals(key)) {
            return;
        }
        c.setToolTipText(s);
    }
}
