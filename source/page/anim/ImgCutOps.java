/*
 * R187 imgcut advanced operations.
 *
 * Non-UI entry points shared by the Advanced dialog and the ID up/down buttons. Every operation
 * snapshots the current sprite lazily for AnimCE undo/redo, mutates only imgcut/mamodel/maanim
 * through ImgCutTools, refreshes the cut parts and records one history entry. Files are written
 * only by the normal save buttons, so undo/redo keeps working until the user saves.
 */
package page.anim;

import common.system.fake.FakeImage;
import common.util.anim.AnimCE;
import common.util.anim.ImgCut;
import common.util.anim.MaModel;
import java.awt.image.BufferedImage;
import java.util.List;
import main.MainBCU;

public final class ImgCutOps {
    public static final int ORDER_ROW_MAJOR = ImgCutTools.ORDER_ROW_MAJOR;
    public static final int ORDER_COL_MAJOR = ImgCutTools.ORDER_COL_MAJOR;

    private ImgCutOps() {
    }

    /**
     * Auto-frame parts from the current sprite and replace the imgcut with the detected boxes.
     * Names become auto_0000..; model parts and animations are left untouched.
     *
     * @return number of installed cuts, or 0 when nothing was detected (imgcut unchanged)
     */
    public static int autoFrame(AnimCE anim, int minW, int minH, int order) {
        return autoFrame(anim, minW, minH, order, 1);
    }

    /**
     * R188 overload with an alpha threshold (0..255) passed to the auto-frame detector.
     * Threshold 1 keeps the original "alpha &gt; 0" behaviour.
     */
    public static int autoFrame(AnimCE anim, int minW, int minH, int order, int minAlpha) {
        if (anim == null || anim.imgcut == null)
            return 0;
        anim.check();
        BufferedImage img = spriteImage(anim);
        if (img == null)
            return 0;
        List<int[]> boxes = ImgCutTools.detectBoxes(img, Math.max(1, minW), Math.max(1, minH), order, false,
                clampAlpha(minAlpha));
        if (boxes == null || boxes.isEmpty())
            return 0;
        anim.captureCurrentSpriteForHistory();
        int n = boxes.size();
        int[][] cuts = new int[n][];
        String[] names = new String[n];
        for (int i = 0; i < n; ++i) {
            cuts[i] = boxes.get(i).clone();
            names[i] = String.format("auto_%04d", i);
        }
        ImgCut ic = anim.imgcut;
        ic.n = n;
        ic.cuts = cuts;
        ic.strs = names;
        anim.ICedited();
        anim.unSave("imgcut auto frame");
        return n;
    }

    /**
     * Repack the current cuts densely into a new sprite (optional transparent-edge trim, gap px).
     * Cut count, order, names and model part IDs stay the same; trim offsets are subtracted from
     * the pivots of every model part that references the cut.
     *
     * @return {newWidth, newHeight, syncedPivots, cutCount} or null on failure
     */
    public static int[] repack(AnimCE anim, boolean trim, int gap) {
        if (anim == null || anim.imgcut == null)
            return null;
        anim.check();
        ImgCut ic = anim.imgcut;
        int n = ic.n;
        if (n <= 0 || ic.cuts == null)
            return null;
        BufferedImage img = spriteImage(anim);
        if (img == null)
            return null;
        int[][] old = cloneCuts(ic.cuts, n);
        ImgCutTools.PackResult pr = ImgCutTools.repack(img, old, trim, Math.max(0, gap));
        if (pr == null || pr.image == null || pr.cuts == null || pr.cuts.length != n)
            return null;
        int[][] newCuts = cloneCuts(pr.cuts, n);
        anim.captureCurrentSpriteForHistory();
        int pivots = ImgCutTools.applyRepack(ic, anim.mamodel, pr);
        for (int i = 0; i < n; ++i) {
            if (newCuts[i] != null)
                ic.cuts[i] = newCuts[i];
        }
        FakeImage newNum = MainBCU.builder.build(pr.image);
        anim.setNum(newNum);
        anim.ICedited();
        anim.unSave("imgcut dense repack");
        return new int[]{pr.image.getWidth(), pr.image.getHeight(), pivots, n};
    }

    /**
     * Rebuild a layout-assembled mamodel from the current imgcut: root + one child per cut placed at
     * the cut's original sprite position with its center as pivot. Existing animations are not
     * rewritten; the dialog hint tells the user to use keep-ID reframe to keep animations.
     *
     * @return number of model rows (parts including root), or 0 on failure
     */
    public static int rebuildModel(AnimCE anim) {
        if (anim == null || anim.imgcut == null)
            return 0;
        anim.check();
        ImgCut ic = anim.imgcut;
        if (ic.n <= 0)
            return 0;
        BufferedImage img = spriteImage(anim);
        if (img == null)
            return 0;
        MaModel mm = ImgCutTools.buildAssembledModel(ic, img.getWidth(), img.getHeight());
        if (mm == null || mm.parts == null || mm.parts.length == 0)
            return 0;
        anim.captureCurrentSpriteForHistory();
        anim.mamodel = mm;
        anim.ICedited();
        anim.unSave("imgcut rebuild mamodel");
        return mm.parts.length;
    }

    /**
     * Re-frame the existing cuts from auto-detected boxes while keeping every part ID: each box is
     * assigned to the old cut with the largest overlap, overlapping boxes are merged, unmatched cuts
     * stay unchanged. Only cut rectangles and the pivots of referencing model parts change.
     *
     * @return {changedCuts, syncedPivots, assignedBoxes} or null when no boxes were detected
     */
    public static int[] reframeExisting(AnimCE anim, int minW, int minH, int order) {
        return reframeExisting(anim, minW, minH, order, 1);
    }

    /**
     * R188 overload with an alpha threshold (0..255) passed to the auto-frame detector used as the
     * basis for re-framing; threshold 1 keeps the original behaviour.
     */
    public static int[] reframeExisting(AnimCE anim, int minW, int minH, int order, int minAlpha) {
        if (anim == null || anim.imgcut == null)
            return null;
        anim.check();
        ImgCut ic = anim.imgcut;
        int n = ic.n;
        if (n <= 0 || ic.cuts == null)
            return null;
        BufferedImage img = spriteImage(anim);
        if (img == null)
            return null;
        List<int[]> boxes = ImgCutTools.detectBoxes(img, Math.max(1, minW), Math.max(1, minH), order, false,
                clampAlpha(minAlpha));
        if (boxes == null || boxes.isEmpty())
            return null;
        int[][] old = cloneCuts(ic.cuts, n);
        ImgCutTools.ReframeResult rr = ImgCutTools.reframe(old, boxes);
        if (rr == null || rr.cuts == null || rr.cuts.length != n
                || rr.cropOffset == null || rr.cropOffset.length != n)
            return null;
        int[][] newCuts = cloneCuts(rr.cuts, n);
        anim.captureCurrentSpriteForHistory();
        int[][] oldPivots = snapshotPivots(anim.mamodel);
        ImgCutTools.applyReframe(ic, anim.mamodel, rr);
        int pivots = countChangedPivots(oldPivots, anim.mamodel);
        int changed = 0;
        for (int i = 0; i < n; ++i) {
            if (newCuts[i] == null)
                continue;
            if (!sameRect(old[i], newCuts[i]))
                ++changed;
            ic.cuts[i] = newCuts[i];
        }
        anim.ICedited();
        anim.unSave("imgcut reframe keep ids");
        return new int[]{changed, pivots, rr.assigned};
    }

    /**
     * Move the imgcut with the given index up (delta -1) or down (delta +1) by one adjacent row.
     * Cut rows/names are swapped, model part img indices and every maanim "sprite" move value are
     * remapped so references keep pointing at the same part image.
     *
     * @return true when the row was moved and one history entry was recorded
     */
    public static boolean moveCutId(AnimCE anim, int index, int delta) {
        if (anim == null || anim.imgcut == null)
            return false;
        anim.check();
        ImgCut ic = anim.imgcut;
        int n = ic.n;
        if (delta != 1 && delta != -1)
            return false;
        if (index < 0 || index >= n || index + delta < 0 || index + delta >= n)
            return false;
        anim.captureCurrentSpriteForHistory();
        int moved = ImgCutTools.moveCut(ic, anim.mamodel, anim.anims, index, delta);
        if (moved != index + delta)
            return false;
        anim.ICedited();
        anim.unSave(delta < 0 ? "imgcut id up" : "imgcut id down");
        return true;
    }

    static BufferedImage spriteImage(AnimCE anim) {
        if (anim == null)
            return null;
        FakeImage num = anim.getNum();
        if (num == null)
            return null;
        try {
            Object b = num.bimg();
            if (b instanceof BufferedImage)
                return (BufferedImage)b;
        } catch (Throwable t) {
        }
        return null;
    }

    /** R188: alpha thresholds outside 0..255 are clamped to the valid alpha range. */
    static int clampAlpha(int minAlpha) {
        return Math.max(0, Math.min(255, minAlpha));
    }

    static int[][] cloneCuts(int[][] src, int n) {
        int[][] out = new int[n][];
        for (int i = 0; i < n; ++i)
            out[i] = src != null && i < src.length && src[i] != null ? src[i].clone() : null;
        return out;
    }

    static boolean sameRect(int[] a, int[] b) {
        if (a == null || b == null)
            return a == b;
        if (a.length != b.length)
            return false;
        for (int i = 0; i < a.length; ++i)
            if (a[i] != b[i])
                return false;
        return true;
    }

    private static int[][] snapshotPivots(MaModel mm) {
        if (mm == null || mm.parts == null)
            return new int[0][];
        int[][] out = new int[mm.parts.length][];
        for (int i = 0; i < mm.parts.length; ++i) {
            int[] p = mm.parts[i];
            out[i] = p != null && p.length > 7 ? new int[]{p[6], p[7]} : null;
        }
        return out;
    }

    private static int countChangedPivots(int[][] before, MaModel mm) {
        if (before == null || mm == null || mm.parts == null)
            return 0;
        int n = Math.min(before.length, mm.parts.length);
        int changed = 0;
        for (int i = 0; i < n; ++i) {
            int[] p = mm.parts[i];
            if (before[i] != null && p != null && p.length > 7
                    && (p[6] != before[i][0] || p[7] != before[i][1]))
                ++changed;
        }
        return changed;
    }
}
