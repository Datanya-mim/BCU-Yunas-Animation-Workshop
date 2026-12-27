
package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.AnimU;
import page.JBTN;
import page.Page;

public final class AnimExportUi {
    public static final String KEY_BUTTON = "animexportbtn";
    public static final String FALLBACK_BUTTON = "匯出 PNG／GIF…";
    public static final String KEY_TIP = "animexportbtntip";
    public static final String FALLBACK_TIP =
            "匯出目前動畫：透明底或白底 PNG 單幀、選定幀數或選定區間的 GIF，以及任一狀態（如 WALK）的一個完整週期 GIF。";
    public static final String FALLBACK_TITLE = "匯出 PNG／GIF";

    private AnimExportUi() {
    }

    public static String loc(String key, String fallback) {
        try {
            String s = Page.get(0, key);
            if (s != null && !s.isEmpty() && !key.equals(s))
                return s;
        } catch (Throwable th) {
        }
        return fallback;
    }

    public static void configure(JBTN button) {
        if (button == null)
            return;
        button.setText(loc(KEY_BUTTON, FALLBACK_BUTTON));
        button.setToolTipText(loc(KEY_TIP, FALLBACK_TIP));
    }

    public static String title(AnimCE anim, String fallback) {
        return title((AnimU<?>) anim, fallback);
    }

    public static String title(AnimU<?> anim, String fallback) {
        try {
            if (anim instanceof AnimCE) {
                AnimCE ce = (AnimCE) anim;
                if (ce.id != null && ce.id.id != null && !ce.id.id.trim().isEmpty())
                    return ce.id.id.trim();
            }
            if (anim != null) {
                String s = String.valueOf(anim);
                if (s != null && !s.isEmpty() && !s.equals(anim.getClass().getName()))
                    return s;
            }
        } catch (Throwable th) {
        }
        return fallback == null ? "anim" : fallback;
    }
}
