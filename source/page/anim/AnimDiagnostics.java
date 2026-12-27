
package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.EAnimI;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public final class AnimDiagnostics {

    public static final class CacheInfo {
        public final int battleHp;
        public final int numStrips;
        public final int battleText;
        public final int workspaceAnims;

        CacheInfo(int battleHp, int numStrips, int battleText, int workspaceAnims) {
            this.battleHp = battleHp;
            this.numStrips = numStrips;
            this.battleText = battleText;
            this.workspaceAnims = workspaceAnims;
        }

        public int total() {
            return this.battleHp + this.numStrips + this.battleText;
        }
    }

    public static final class ProfileResult {
        public final int frames;
        public final int width;
        public final int height;
        public final int parts;
        public final int animationFrames;
        public final double avgMs;
        public final double peakMs;
        public final double totalMs;

        ProfileResult(int frames, int width, int height, int parts, int animationFrames, double avgMs,
                double peakMs, double totalMs) {
            this.frames = frames;
            this.width = width;
            this.height = height;
            this.parts = parts;
            this.animationFrames = animationFrames;
            this.avgMs = avgMs;
            this.peakMs = peakMs;
            this.totalMs = totalMs;
        }
    }

    private AnimDiagnostics() {
    }

    public static CacheInfo caches() {
        int battleHp = 0;
        int numStrips = 0;
        int battleText = 0;
        int workspace = 0;
        try {
            java.util.Map<String, AnimCE> map = AnimCE.map();
            workspace = map == null ? 0 : map.size();
        } catch (Throwable t) {
        }
        return new CacheInfo(battleHp, numStrips, battleText, workspace);
    }

    public static void clearCaches() {
        try {
            AnimPreviewRenderer.clearBoundsCache();
        } catch (Throwable t) {
        }
    }

    public static ProfileResult profile(EAnimI anim, int frames, int width, int height,
            AnimPreviewRenderer.Options options) {
        int n = Math.max(1, Math.min(120, frames));
        int w = Math.max(64, Math.min(1280, width <= 0 ? 480 : width));
        int h = Math.max(64, Math.min(960, height <= 0 ? 360 : height));
        if (anim == null)
            return new ProfileResult(0, w, h, 0, 0, 0.0, 0.0, 0.0);
        int parts = 0;
        int len = 1;
        try {
            parts = anim.ent == null ? 0 : anim.ent.length;
        } catch (Throwable t) {
        }
        try {
            len = Math.max(1, anim.len());
        } catch (Throwable t) {
        }
        long total = 0L;
        long peak = 0L;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            for (int i = 0; i < n; ++i) {
                float t = ((float) i * (float) len) / (float) n;
                long t0 = System.nanoTime();
                boolean ok = true;
                try {
                    AnimPreviewRenderer.render(g, anim, t, w, h, options);
                } catch (Throwable th) {
                    ok = false;
                }
                long dt = System.nanoTime() - t0;
                if (!ok)
                    dt = 0L;
                total += dt;
                if (dt > peak)
                    peak = dt;
            }
        } finally {
            g.dispose();
        }
        double avgMs = (double) total / 1000000.0 / (double) n;
        double peakMs = (double) peak / 1000000.0;
        double totalMs = (double) total / 1000000.0;
        return new ProfileResult(n, w, h, parts, len, avgMs, peakMs, totalMs);
    }

    public static ProfileResult profile(EAnimI anim) {
        return profile(anim, 16, 480, 360, null);
    }

    public static String describe(CacheInfo c) {
        if (c == null)
            return "";
        return "num " + c.numStrips + " / workspace " + c.workspaceAnims;
    }
}
