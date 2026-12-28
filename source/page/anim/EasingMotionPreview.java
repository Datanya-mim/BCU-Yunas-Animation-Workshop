
package page.anim;

import common.system.P;
import common.util.anim.AnimCE;
import common.util.anim.AnimU;
import common.util.anim.EAnimD;
import common.util.anim.EPart;
import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import utilpc.awt.FG2D;

public final class EasingMotionPreview {
    public static final int MODE_ITEM = 0;
    public static final int MODE_PART = 1;
    public static final int MODE_PARENT = 2;
    public static final int MODE_FULL = 3;

    private static Field faField, paraField;
    private static boolean fieldsTried;

    private EasingMotionPreview() {
    }

    public static AnimU.UType typeOf(AnimCE anim, MaAnim ma) {
        if (anim == null || ma == null || anim.types == null)
            return null;
        try {
            Object[] types = anim.types;
            for (int i = 0; i < types.length; ++i) {
                Object t = types[i];
                if (t instanceof AnimU.UType && anim.getMaAnim((AnimU.UType) t) == ma)
                    return (AnimU.UType) t;
            }
        } catch (Throwable th) {
        }
        return null;
    }

    public static boolean canPreview(AnimCE anim, MaAnim ma, Part part) {
        return anim != null && ma != null && part != null && typeOf(anim, ma) != null;
    }

    public static MaAnim animFor(MaAnim source, Part selected, int mode) {
        if (source == null || selected == null)
            return null;
        if (mode == MODE_ITEM) {
            MaAnim only = new MaAnim();
            only.parts = new Part[]{selected.clone()};
            only.n = 1;
            only.validate();
            return only;
        }
        if (mode == MODE_PART) {
            List<Part> list = new ArrayList<Part>();
            if (source.parts != null) {
                for (Part p : source.parts) {
                    if (p != null && p.ints[0] == selected.ints[0])
                        list.add(p.clone());
                }
            }
            if (list.isEmpty())
                return null;
            MaAnim own = new MaAnim();
            own.parts = list.toArray(new Part[0]);
            own.n = own.parts.length;
            own.validate();
            return own;
        }
        return source;
    }

    private static void initFields() {
        if (fieldsTried)
            return;
        fieldsTried = true;
        try {
            faField = EPart.class.getDeclaredField("fa");
            faField.setAccessible(true);
            paraField = EPart.class.getDeclaredField("para");
            paraField.setAccessible(true);
        } catch (Throwable th) {
            faField = null;
            paraField = null;
        }
    }

    private static void detachParent(EAnimD ent, int partId) {
        try {
            initFields();
            if (ent == null || ent.ent == null || partId < 0 || partId >= ent.ent.length)
                return;
            EPart ep = ent.ent[partId];
            if (ep == null)
                return;
            if (faField != null)
                faField.set(ep, null);
            if (paraField != null)
                paraField.set(ep, null);
        } catch (Throwable th) {
        }
    }

    public static boolean draw(Graphics2D g, AnimCE anim, MaAnim ma, Part selected, int mode,
            float frame, int w, int h) {
        if (g == null || w <= 0 || h <= 0 || anim == null || ma == null || selected == null)
            return false;
        AnimU.UType type = typeOf(anim, ma);
        if (type == null)
            return false;
        EAnimD ent = null;
        try {
            MaAnim use = animFor(ma, selected, mode);
            if (use == null)
                return false;
            ent = new EAnimD(anim, anim.mamodel, use, type);
            float len = Math.max(1.0f, (float) Math.max(ma.max, 1));
            /*
             * A part starting at a negative frame has a negative raw start time
             * (Part.off records the shift applied when it was validated). Preview frames
             * are raw frame coordinates, so keep negative times and only clamp the end.
             */
            float f = Math.min(len, frame);
            ent.setTime(f);
            if (mode != MODE_FULL) {
                int pid = selected.ints[0];
                ent.previewSolo = Collections.singleton(Integer.valueOf(pid));
                if (mode == MODE_ITEM || mode == MODE_PART)
                    detachParent(ent, pid);
            }
            int ww = w, hh = h;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0.0f, (float) hh * 0.15f, new Color(0x101b2b),
                    0.0f, (float) hh, new Color(0x1b2a3d)));
            g.fillRect(0, 0, ww, hh);
            g.setColor(new Color(255, 255, 255, 12));
            for (int i = 1; i < 6; ++i)
                g.drawLine(0, hh * i / 6, ww, hh * i / 6);
            for (int i = 1; i < 8; ++i)
                g.drawLine(ww * i / 8, 0, ww * i / 8, hh);

            float base = mode == MODE_FULL ? 0.62f : 1.65f;
            float scale = Math.min(base, Math.min((float) ww / 300.0f, (float) hh / 200.0f));
            if (scale <= 0.0f || Float.isNaN(scale))
                scale = 1.0f;
            Graphics2D gg = (Graphics2D) g.create();
            try {
                gg.setClip(0, 0, ww, hh);
                gg.translate((double) ww * 0.5, (double) hh * 0.72);
                ent.draw(new FG2D(gg), new P(0.0f, 0.0f), scale);
            } finally {
                gg.dispose();
            }
            return true;
        } catch (Throwable th) {
            return false;
        } finally {
            if (ent != null) {
                try {
                    ent.previewSolo = null;
                } catch (Throwable th) {
                }
            }
        }
    }
}
