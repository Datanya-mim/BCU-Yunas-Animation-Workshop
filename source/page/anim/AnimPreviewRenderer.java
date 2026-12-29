
package page.anim;

import common.CommonStatic;
import common.system.P;
import common.util.anim.EAnimD;
import common.util.anim.EAnimI;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Stroke;
import java.awt.TexturePaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;
import utilpc.awt.FG2D;

public final class AnimPreviewRenderer {

    public static final float BASE_SCALE = 1.0f;
    public static final float MIN_ZOOM = 0.25f;
    public static final float MAX_ZOOM = 4.0f;

    public static final float ORIGIN_X_RATIO = 0.5f;
    public static final float ORIGIN_Y_RATIO = 0.75f;
    private static final Color GRADIENT_TOP = new Color(70, 140, 160);
    private static final Color GRADIENT_BOTTOM = new Color(85, 185, 205);
    private static final int PROBE_CHROMA = 0xFF00FF;
    private static final int PROBE_MASK = 0xFFFFFF;

    private static final int BOUNDS_CACHE_LIMIT = 256;
    private static final Map<String, int[]> BOUNDS_CACHE = new LinkedHashMap<String, int[]>(64, 0.75f, true);
    private static BufferedImage probeBuf;
    private static int probeW;
    private static int probeH;
    private static int boundsCacheHits;
    private static int boundsCacheMisses;

    private static BufferedImage checkerTile;
    private static TexturePaint checkerPaint;

    public enum Background {
        GRADIENT,
        DARK,
        LIGHT,
        CHECKER,
        VIEWER
    }

    public static final class Options {
        public Background background = Background.GRADIENT;
        public float zoom = 1.0f;
        public boolean onion = false;
        public int onionPrev = 1;
        public int onionNext = 1;
        public float onionPrevAlpha = 0.22f;
        public float onionNextAlpha = 0.34f;
        public boolean axis = false;
        public boolean bounds = false;

        public boolean transparent = false;

        public float originX = Float.NaN;
        public float originY = Float.NaN;

        public boolean clampZoom = true;
    }

    private AnimPreviewRenderer() {
    }

    public static BufferedImage render(EAnimI anim, float time, int width, int height, Options options) {
        int w = Math.max(1, width);
        int h = Math.max(1, height);
        BufferedImage img = new BufferedImage(w, h,
                options != null && options.transparent ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            render(g, anim, time, w, h, options);
        } finally {
            g.dispose();
        }
        return img;
    }

    public static BufferedImage render(EAnimI anim, float time, int width, int height) {
        return render(anim, time, width, height, null);
    }

    public static BufferedImage renderTransparent(EAnimI anim, float time, int width, int height, float zoom) {
        Options opt = new Options();
        opt.transparent = true;
        opt.zoom = zoom;
        return render(anim, time, width, height, opt);
    }

    public static void render(Graphics2D g, EAnimI anim, float time, int width, int height, Options options) {
        if (g == null || width <= 0 || height <= 0)
            return;
        Options opt = options == null ? new Options() : options;
        float zoom = opt.clampZoom ? clampZoom(opt.zoom) : Math.max(0.01f, Math.min(16.0f, opt.zoom));
        boolean transparent = opt.transparent;
        int onionPrev = opt.onion && !transparent ? Math.max(0, Math.min(3, opt.onionPrev)) : 0;
        int onionNext = opt.onion && !transparent ? Math.max(0, Math.min(3, opt.onionNext)) : 0;

        AffineTransform oldAt = g.getTransform();
        Composite oldComp = g.getComposite();
        Color oldColor = g.getColor();
        Paint oldPaint = g.getPaint();
        Stroke oldStroke = g.getStroke();
        boolean oldRef = CommonStatic.getConfig().ref;
        boolean oldWhite = page.view.ViewBox.Conf.white;
        boolean hasAnim = anim != null;
        float oldTime = 0f;
        int oldSele = -1;
        if (hasAnim) {
            try {
                oldTime = anim.ind();
            } catch (Throwable t) {
                oldTime = 0f;
            }
            oldSele = anim.sele;
        }
        try {

            CommonStatic.getConfig().ref = false;

            page.view.ViewBox.Conf.white = false;
            g.setComposite(AlphaComposite.SrcOver);
            if (!transparent)
                drawBackground(g, width, height, opt.background);
            if (hasAnim) {
                anim.sele = -1;
                float scale = BASE_SCALE * zoom;
                float ox = !Float.isNaN(opt.originX) ? opt.originX : width * ORIGIN_X_RATIO;
                float oy = !Float.isNaN(opt.originY) ? opt.originY : height * ORIGIN_Y_RATIO;
                float len = 1f;
                try {
                    len = Math.max(1f, (float) anim.len());
                } catch (Throwable t) {
                    len = 1f;
                }
                float cur = wrapTime(time, len);
                if (opt.onion) {
                    int steps = Math.max(onionPrev, onionNext);
                    for (int step = steps; step >= 1; --step) {
                        if (step <= onionPrev) {
                            float a = clampAlpha(opt.onionPrevAlpha * falloff(step));
                            drawGhost(g, anim, cur - (float) step, len, width, height, scale, ox, oy, a);
                        }
                        if (step <= onionNext) {
                            float a = clampAlpha(opt.onionNextAlpha * falloff(step));
                            drawGhost(g, anim, cur + (float) step, len, width, height, scale, ox, oy, a);
                        }
                    }
                }
                g.setComposite(AlphaComposite.SrcOver);
                drawFrame(g, anim, cur, width, height, scale, ox, oy);

                g.setTransform(oldAt);
                g.setComposite(AlphaComposite.SrcOver);
                if (opt.bounds && !transparent) {
                    int[] b = probeBounds(anim, cur, width, height, scale);
                    if (b != null)
                        drawBounds(g, b);
                }
                if (opt.axis && !transparent)
                    drawAxis(g, width, height, ox, oy);
            }
        } finally {
            if (hasAnim) {
                try {
                    anim.sele = oldSele;
                } catch (Throwable t) {
                }
                try {
                    restoreTime(anim, oldTime);
                } catch (Throwable t) {
                }
            }
            try {
                CommonStatic.getConfig().ref = oldRef;
            } catch (Throwable t) {
            }
            try {
                page.view.ViewBox.Conf.white = oldWhite;
            } catch (Throwable t) {
            }
            try {
                g.setTransform(oldAt);
            } catch (Throwable t) {
            }
            try {
                g.setComposite(oldComp);
            } catch (Throwable t) {
            }
            try {
                g.setColor(oldColor);
            } catch (Throwable t) {
            }
            try {
                g.setPaint(oldPaint);
            } catch (Throwable t) {
            }
            try {
                g.setStroke(oldStroke);
            } catch (Throwable t) {
            }
        }
    }

    public static float clampZoom(float zoom) {
        if (Float.isNaN(zoom) || zoom <= 0f)
            return 1.0f;
        if (zoom < MIN_ZOOM)
            return MIN_ZOOM;
        if (zoom > MAX_ZOOM)
            return MAX_ZOOM;
        return zoom;
    }

    private static void drawBackground(Graphics2D g, int w, int h, Background bg) {
        Background b = bg == null ? Background.GRADIENT : bg;
        if (b == Background.VIEWER) {
            int c = -1;
            try {
                c = AnimViewerBg.get();
            } catch (Throwable t) {
                c = -1;
            }
            if (c != -1) {
                g.setColor(new Color(c));
                g.fillRect(0, 0, w, h);
                return;
            }
            b = Background.GRADIENT;
        }
        switch (b) {
            case DARK:
                g.setColor(new Color(24, 26, 32));
                g.fillRect(0, 0, w, h);
                return;
            case LIGHT:
                g.setColor(new Color(242, 244, 248));
                g.fillRect(0, 0, w, h);
                return;
            case CHECKER:
                drawChecker(g, w, h);
                return;
            case GRADIENT:
            default:
                Paint p = g.getPaint();
                g.setPaint(new GradientPaint((float) w / 2.0f, 0.0f, GRADIENT_TOP,
                        (float) w / 2.0f, (float) h / 2.0f, GRADIENT_BOTTOM, true));
                g.fillRect(0, 0, w, h);
                g.setPaint(p);
        }
    }

    private static void drawChecker(Graphics2D g, int w, int h) {
        if (checkerPaint == null) {
            final int cell = 20;
            checkerTile = new BufferedImage(cell * 2, cell * 2, BufferedImage.TYPE_INT_RGB);
            Graphics2D tg = checkerTile.createGraphics();
            try {
                Color a = new Color(205, 207, 212);
                Color b = new Color(235, 237, 240);
                tg.setColor(a);
                tg.fillRect(0, 0, cell * 2, cell * 2);
                tg.setColor(b);
                tg.fillRect(cell, 0, cell, cell);
                tg.fillRect(0, cell, cell, cell);
            } finally {
                tg.dispose();
            }
            checkerPaint = new TexturePaint(checkerTile, new Rectangle2D.Float(0, 0, cell * 2, cell * 2));
        }
        Paint old = g.getPaint();
        try {
            g.setPaint(checkerPaint);
            g.fillRect(0, 0, w, h);
        } finally {
            try {
                g.setPaint(old);
            } catch (Throwable t) {
            }
        }
    }

    private static void drawFrame(Graphics2D g, EAnimI anim, float time, int width, int height,
            float scale, float ox, float oy) {
        AffineTransform base = g.getTransform();
        try {
            try {
                anim.setTime(time);
            } catch (Throwable t) {
                return;
            }
            g.translate(ox, oy);
            anim.draw(new FG2D(g), new P(0.0f, 0.0f), scale);
        } catch (Throwable t) {

        } finally {
            try {
                g.setTransform(base);
            } catch (Throwable t) {
            }
        }
    }

    private static void drawGhost(Graphics2D g, EAnimI anim, float frame, float len, int width, int height,
            float scale, float ox, float oy, float alpha) {
        if (alpha <= 0f)
            return;
        try {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            drawFrame(g, anim, wrapTime(frame, len), width, height, scale, ox, oy);
        } catch (Throwable t) {
        } finally {
            try {
                g.setComposite(AlphaComposite.SrcOver);
            } catch (Throwable t) {
            }
        }
    }

    private static void drawAxis(Graphics2D g, int width, int height, float ox, float oy) {
        try {
            g.setComposite(AlphaComposite.SrcOver);
            g.setStroke(new BasicStroke(2.0f));

            g.setColor(new Color(20, 20, 20, 160));
            g.drawLine(0, Math.round(oy), width, Math.round(oy));
            g.setColor(new Color(255, 96, 96));
            g.drawLine(0, Math.round(oy), width, Math.round(oy));

            g.setColor(new Color(20, 20, 20, 160));
            g.drawLine(Math.round(ox), 0, Math.round(ox), height);
            g.setColor(new Color(96, 230, 120));
            g.drawLine(Math.round(ox), 0, Math.round(ox), height);
            int cx = Math.round(ox);
            int cy = Math.round(oy);
            g.setColor(new Color(255, 245, 120));
            g.fillOval(cx - 5, cy - 5, 10, 10);
            g.setColor(new Color(20, 20, 20));
            g.drawOval(cx - 5, cy - 5, 10, 10);
        } catch (Throwable t) {
        }
    }

    private static void drawBounds(Graphics2D g, int[] b) {
        try {
            g.setComposite(AlphaComposite.SrcOver);
            g.setStroke(new BasicStroke(2.0f));
            int x = b[0];
            int y = b[1];
            int w = Math.max(1, b[2] - b[0] + 1);
            int h = Math.max(1, b[3] - b[1] + 1);
            g.setColor(new Color(20, 20, 20, 170));
            g.drawRect(x - 1, y - 1, w + 2, h + 2);
            g.setColor(new Color(255, 214, 64));
            g.drawRect(x, y, w, h);

            int t = Math.min(10, Math.min(w, h) / 3);
            g.drawLine(x, y, x + t, y);
            g.drawLine(x, y, x, y + t);
            g.drawLine(x + w, y, x + w - t, y);
            g.drawLine(x + w, y, x + w, y + t);
            g.drawLine(x, y + h, x + t, y + h);
            g.drawLine(x, y + h, x, y + h - t);
            g.drawLine(x + w, y + h, x + w - t, y + h);
            g.drawLine(x + w, y + h, x + w, y + h - t);
        } catch (Throwable t) {
        }
    }

    private static synchronized int[] probeBounds(EAnimI anim, float time, int width, int height, float scale) {
        String key = System.identityHashCode(anim) + ":" + Float.floatToIntBits(time) + ":"
                + width + "x" + height + "@" + Float.floatToIntBits(scale);
        int[] cached = BOUNDS_CACHE.get(key);
        if (cached != null) {
            ++boundsCacheHits;
            return cached;
        }
        ++boundsCacheMisses;
        if (probeBuf == null || probeW != width || probeH != height) {
            probeBuf = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            probeW = width;
            probeH = height;
        }
        BufferedImage img = probeBuf;
        Graphics2D g = img.createGraphics();
        boolean oldRef = CommonStatic.getConfig().ref;
        try {
            CommonStatic.getConfig().ref = false;
            g.setColor(new Color(PROBE_CHROMA));
            g.fillRect(0, 0, width, height);
            g.translate(width * ORIGIN_X_RATIO, height * ORIGIN_Y_RATIO);
            anim.setTime(time);
            anim.draw(new FG2D(g), new P(0.0f, 0.0f), scale);
        } catch (Throwable t) {
            return null;
        } finally {
            g.dispose();
            try {
                CommonStatic.getConfig().ref = oldRef;
            } catch (Throwable t) {
            }
        }
        int minX = width;
        int minY = height;
        int maxX = -1;
        int maxY = -1;
        int[] row = new int[width];
        try {
            for (int y = 0; y < height; ++y) {
                img.getRGB(0, y, width, 1, row, 0, width);
                for (int x = 0; x < width; ++x) {
                    if ((row[x] & PROBE_MASK) != PROBE_CHROMA) {
                        if (x < minX)
                            minX = x;
                        if (x > maxX)
                            maxX = x;
                        if (y < minY)
                            minY = y;
                        if (y > maxY)
                            maxY = y;
                    }
                }
            }
        } catch (Throwable t) {
            return null;
        }
        if (maxX < minX || maxY < minY)
            return null;
        int[] out = new int[]{minX, minY, maxX, maxY};
        BOUNDS_CACHE.put(key, out);
        if (BOUNDS_CACHE.size() > BOUNDS_CACHE_LIMIT) {
            java.util.Iterator<String> it = BOUNDS_CACHE.keySet().iterator();
            while (it.hasNext() && BOUNDS_CACHE.size() > BOUNDS_CACHE_LIMIT) {
                it.next();
                it.remove();
            }
        }
        return out;
    }

    public static synchronized int boundsCacheSize() {
        return BOUNDS_CACHE.size();
    }

    /** R167: probe the current frame's bounds for the live JOGL preview (same probe/cache as exports). */
    public static synchronized int[] boundsFor(EAnimI anim, float time, int width, int height, float scale) {
        if (anim == null)
            return null;
        return probeBounds(anim, time, width, height, scale);
    }

    public static synchronized int boundsCacheHits() {
        return boundsCacheHits;
    }

    public static synchronized int boundsCacheMisses() {
        return boundsCacheMisses;
    }

    public static synchronized void clearBoundsCache() {
        BOUNDS_CACHE.clear();
        boundsCacheHits = 0;
        boundsCacheMisses = 0;
        probeBuf = null;
        probeW = 0;
        probeH = 0;
    }

    public static float[] exportContentBounds(EAnimI anim, int start, int end) {
        if (anim == null)
            return null;
        try {
            int len = anim.len();
            if (len <= 0)
                return null;
            int s = Math.max(0, Math.min(len - 1, start));
            int e = Math.max(0, Math.min(len - 1, end));
            if (s > e) {
                int tmp = s;
                s = e;
                e = tmp;
            }
            int span = e - s + 1;
            int samples = Math.min(300, span);
            final int pw = 320;
            final int ph = 240;
            float ox = pw * 0.5f;
            float oy = ph * 0.5f;
            float ps = 1.0f;
            for (int iter = 0; iter < 11; ++iter) {
                float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
                float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
                boolean any = false;
                boolean touch = false;
                for (int i = 0; i < samples; ++i) {
                    float time = samples == span ? (float)(s + i)
                            : (float)s + (float)(span - 1) * (float)i / (float)Math.max(1, samples - 1);
                    Options opt = new Options();
                    opt.transparent = true;
                    opt.zoom = ps;
                    opt.originX = ox;
                    opt.originY = oy;
                    opt.clampZoom = false;
                    BufferedImage img = render(anim, time, pw, ph, opt);
                    int[] row = new int[pw];
                    for (int y = 0; y < ph; ++y) {
                        img.getRGB(0, y, pw, 1, row, 0, pw);
                        for (int x = 0; x < pw; ++x) {
                            if (((row[x] >>> 24) & 0xFF) != 0) {
                                any = true;
                                if (x < minX) minX = x;
                                if (x > maxX) maxX = x;
                                if (y < minY) minY = y;
                                if (y > maxY) maxY = y;
                                if (x <= 1 || x >= pw - 2 || y <= 1 || y >= ph - 2)
                                    touch = true;
                            }
                        }
                        if (touch)
                            break;
                    }
                    if (touch)
                        break;
                }
                if (any && !touch) {
                    float pad = 2.0f / ps;
                    return new float[]{(minX - ox) / ps - pad, (minY - oy) / ps - pad,
                            (maxX - ox) / ps + pad, (maxY - oy) / ps + pad};
                }
                ps *= 0.5f;
            }
        } catch (Throwable th) {
        }
        return null;
    }

    private static float falloff(int distance) {
        if (distance <= 1)
            return 1.0f;
        return (float) Math.pow(0.72, (double) (distance - 1));
    }

    private static float clampAlpha(float a) {
        if (Float.isNaN(a) || a < 0f)
            return 0f;
        if (a > 1f)
            return 1f;
        return a;
    }

    private static float wrapTime(float t, float len) {
        if (Float.isNaN(t) || Float.isInfinite(t) || len <= 0f)
            return 0f;
        float f = t % len;
        if (f < 0f)
            f += len;
        if (f >= len)
            f = 0f;
        return f;
    }

    private static void restoreTime(EAnimI anim, float oldTime) {
        if (anim == null)
            return;
        float t = Float.isNaN(oldTime) ? 0f : oldTime;
        if (t < 0f && anim instanceof EAnimD) {
            ((EAnimD<?>) anim).f = t;
            return;
        }
        anim.setTime(t);
    }
}
