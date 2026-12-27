
package page.anim;

import common.CommonStatic;
import common.util.anim.AnimD;
import common.util.anim.AnimU;
import common.util.anim.EAnimI;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import javax.imageio.ImageIO;
import res.AnimatedGifEncoder;

public final class AnimGifExporter {
    public static final int DEFAULT_WIDTH = 480;
    public static final int DEFAULT_HEIGHT = 360;
    public static final int LOW_WIDTH = 320;
    public static final int LOW_HEIGHT = 240;
    public static final int DEFAULT_FPS = 30;
    public static final int MAX_FRAMES = 300;

    public static final int MAX_ALL_STATES_FRAMES = 1200;
    public static final int MIN_FPS = 1;
    public static final int MAX_FPS = 60;

    public static final int MIN_CANVAS = 32;
    public static final int MAX_CANVAS = 1920;
    public static final int MIN_MANUAL_ZOOM_PCT = 10;
    public static final int MAX_MANUAL_ZOOM_PCT = 800;
    public static final int MIN_AUTO_ZOOM_PCT = 2;
    public static final int MAX_AUTO_ZOOM_PCT = 800;

    public static final int LOOP_FOREVER = 0xFFFF;

    public static final float AUTO_FIT_MARGIN_RATIO = 0.04f;
    private static final Map<String, float[]> STATE_BOUNDS_CACHE =
            new LinkedHashMap<String, float[]>(16, 0.75f, true) {
                private static final long serialVersionUID = 1L;

                @Override
                protected boolean removeEldestEntry(Map.Entry<String, float[]> eldest) {
                    return size() > 24;
                }
            };

    private static final Map<String, Integer> STATE_CYCLE_CACHE =
            new LinkedHashMap<String, Integer>(16, 0.75f, true) {
                private static final long serialVersionUID = 1L;

                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
                    return size() > 24;
                }
            };
    private static final int CYCLE_PROBE_W = 160;
    private static final int CYCLE_PROBE_H = 120;
    private static final int CYCLE_SAMPLE_STEP = 2;

    private static final int CYCLE_MAX_FRAMES = 600;
    private static final float CYCLE_MAX_MEAN_RATIO = 0.5f;
    private static final float CYCLE_MAX_DIFF_RATIO = 1.35f;
    private static final float CYCLE_MAX_SEAM_RATIO = 1.5f;
    private static final float CYCLE_MIN_MOTION = 1.0f;

    private static final int KEY_RGB = 0xFF00FF;
    private static final Color KEY_COLOR = new Color(KEY_RGB);
    private static final int ALPHA_CUTOFF = 128;

    private AnimGifExporter() {
    }

    public static final class Result {
        public final File file;
        public final int frames;
        public final int width;
        public final int height;
        public final int start;
        public final int end;
        public final int fps;
        public final long bytes;

        public final String format;

        public final int scalePercent;
        public final boolean autoFit;

        Result(File file, int frames, int width, int height, int start, int end, int fps, long bytes) {
            this(file, frames, width, height, start, end, fps, bytes, "GIF");
        }

        Result(File file, int frames, int width, int height, int start, int end, int fps, long bytes,
                String format) {
            this(file, frames, width, height, start, end, fps, bytes, format, 100, false);
        }

        Result(File file, int frames, int width, int height, int start, int end, int fps, long bytes,
                String format, int scalePercent, boolean autoFit) {
            this.file = file;
            this.frames = frames;
            this.width = width;
            this.height = height;
            this.start = start;
            this.end = end;
            this.fps = fps;
            this.bytes = bytes;
            this.format = format == null ? "" : format;
            this.scalePercent = scalePercent;
            this.autoFit = autoFit;
        }
    }

    public static final class Plan {
        public final int width;
        public final int height;
        public final float scale;
        public final float originX;
        public final float originY;
        public final int scalePercent;
        public final boolean autoFit;
        public final float[] modelBounds;

        Plan(int width, int height, float scale, float originX, float originY, int scalePercent,
                boolean autoFit, float[] modelBounds) {
            this.width = width;
            this.height = height;
            this.scale = scale;
            this.originX = originX;
            this.originY = originY;
            this.scalePercent = scalePercent;
            this.autoFit = autoFit;
            this.modelBounds = modelBounds;
        }
    }

    public static int clampCanvas(int value, int fallback) {
        if (value <= 0)
            value = fallback;
        return Math.max(MIN_CANVAS, Math.min(MAX_CANVAS, value));
    }

    public static int clampManualZoomPct(int pct) {
        if (pct <= 0)
            pct = 100;
        return Math.max(MIN_MANUAL_ZOOM_PCT, Math.min(MAX_MANUAL_ZOOM_PCT, pct));
    }

    public static synchronized void clearExportBoundsCache() {
        STATE_BOUNDS_CACHE.clear();
        STATE_CYCLE_CACHE.clear();
    }

    public static Plan plan(AnimU<?> anim, int typeIndex, int width, int height, boolean autoFit,
            int manualZoomPct) {
        int w = clampCanvas(width, DEFAULT_WIDTH);
        int h = clampCanvas(height, DEFAULT_HEIGHT);
        int pct = clampManualZoomPct(manualZoomPct);
        float[] b = null;
        try {
            int n = anim == null ? 0 : stateNames(anim).length;
            int ti = Math.max(0, Math.min(Math.max(0, n - 1), typeIndex));
            b = anim == null ? null : stateBounds(anim, ti);
        } catch (Throwable th) {
            b = null;
        }
        float scale;
        float ox;
        float oy;
        if (b != null && b.length == 4 && b[2] >= b[0] && b[3] >= b[1]) {
            float bw = Math.max(1.0f, b[2] - b[0] + 1.0f);
            float bh = Math.max(1.0f, b[3] - b[1] + 1.0f);
            if (autoFit) {
                float margin = Math.max(2.0f, Math.min((float)w, (float)h) * AUTO_FIT_MARGIN_RATIO);
                float fit = Math.min(Math.max(1.0f, (float)w - 2.0f * margin) / bw,
                        Math.max(1.0f, (float)h - 2.0f * margin) / bh);
                scale = Math.max(MIN_AUTO_ZOOM_PCT / 100.0f,
                        Math.min(MAX_AUTO_ZOOM_PCT / 100.0f, fit));
            } else {
                scale = pct / 100.0f;
            }
            float cx = (b[0] + b[2]) * 0.5f;
            float cy = (b[1] + b[3]) * 0.5f;
            ox = w * 0.5f - cx * scale;
            oy = h * 0.5f - cy * scale;
        } else {
            scale = autoFit ? 1.0f : pct / 100.0f;
            ox = w * 0.5f;
            oy = h * 0.75f;
        }
        int percent = Math.max(1, Math.round(scale * 100.0f));
        return new Plan(w, h, scale, ox, oy, percent, autoFit, b);
    }

    private static synchronized float[] stateBounds(AnimU<?> anim, int typeIndex) {
        if (anim == null)
            return null;
        int ti = Math.max(0, Math.min(Math.max(0, stateNames(anim).length - 1), typeIndex));
        EAnimI e = createEntity(anim, ti);
        if (e == null)
            return null;
        int len = Math.max(0, e.len());
        String key = System.identityHashCode(anim) + ":" + ti + ":" + len;
        if (STATE_BOUNDS_CACHE.containsKey(key))
            return STATE_BOUNDS_CACHE.get(key);
        float[] b = AnimPreviewRenderer.exportContentBounds(e, 0, Math.max(0, len - 1));
        STATE_BOUNDS_CACHE.put(key, b);
        return b;
    }

    public static int cycleLength(AnimCatalog.Entry entry, int typeIndex) {
        if (entry == null)
            return 0;
        return cycleLength(entry.anim, typeIndex);
    }

    public static int cycleLength(AnimU<?> anim, int typeIndex) {
        if (anim == null)
            return 0;
        int ti;
        int len;
        try {
            ti = Math.max(0, Math.min(Math.max(0, stateNames(anim).length - 1), typeIndex));
        } catch (Throwable th) {
            ti = Math.max(0, typeIndex);
        }
        EAnimI probe = createEntity(anim, ti);
        if (probe == null)
            return 0;
        len = Math.max(0, probe.len());
        if (len <= 1)
            return len;
        String key = System.identityHashCode(anim) + ":" + ti + ":" + len;
        synchronized (AnimGifExporter.class) {
            Integer hit = STATE_CYCLE_CACHE.get(key);
            if (hit != null)
                return hit.intValue();
        }
        int cycle = detectCycleLength(anim, ti, probe, len);
        synchronized (AnimGifExporter.class) {
            STATE_CYCLE_CACHE.put(key, Integer.valueOf(cycle));
        }
        return cycle;
    }

    private static int detectCycleLength(AnimU<?> anim, int ti, EAnimI e, int len) {
        try {
            if (len < 4 || len > CYCLE_MAX_FRAMES)
                return len;
            Plan ps = plan(anim, ti, CYCLE_PROBE_W, CYCLE_PROBE_H, true, 100);
            int w = ps.width;
            int h = ps.height;
            int sw = Math.max(8, w / CYCLE_SAMPLE_STEP);
            int sh = Math.max(8, h / CYCLE_SAMPLE_STEP);
            int[][] sig = new int[len][sw * sh];
            AnimPreviewRenderer.Options opt = new AnimPreviewRenderer.Options();
            opt.transparent = true;
            opt.zoom = ps.scale;
            opt.originX = ps.originX;
            opt.originY = ps.originY;
            opt.clampZoom = false;
            for (int i = 0; i < len; ++i) {
                BufferedImage im = AnimPreviewRenderer.render(e, (float) i, w, h, opt);
                int[] s = sig[i];
                int k = 0;
                for (int y = 0; y < sh; ++y) {
                    int iy = Math.min(h - 1, y * CYCLE_SAMPLE_STEP);
                    for (int x = 0; x < sw; ++x) {
                        int rgb = im.getRGB(Math.min(w - 1, x * CYCLE_SAMPLE_STEP), iy);
                        int a = (rgb >>> 24) & 255;
                        int r = (rgb >> 16) & 255;
                        int g = (rgb >> 8) & 255;
                        int b = rgb & 255;

                        s[k++] = ((r * 299 + g * 587 + b * 114) * a) / (1000 * 255);
                    }
                }
            }
            float adjSum = 0.0f;
            int adjMax = 0;
            for (int i = 0; i + 1 < len; ++i) {
                int d = sigDiff(sig[i], sig[i + 1]);
                adjSum += d;
                if (d > adjMax)
                    adjMax = d;
            }
            float adjMean = adjSum / (float) Math.max(1, len - 1);
            if (adjMean < CYCLE_MIN_MOTION || adjMax <= 0)
                return len;
            int limit = len / 2;
            for (int p = 2; p <= limit; ++p) {
                long sum = 0L;
                int mx = 0;
                int pairs = len - p;
                if (pairs < 2)
                    continue;
                for (int i = 0; i < pairs; ++i) {
                    int d = sigDiff(sig[i], sig[i + p]);
                    sum += d;
                    if (d > mx)
                        mx = d;
                }
                float mean = (float) sum / (float) pairs;
                if (mean > adjMean * CYCLE_MAX_MEAN_RATIO)
                    continue;
                if (mx > adjMax * CYCLE_MAX_DIFF_RATIO)
                    continue;
                int seam = sigDiff(sig[p - 1], sig[0]);
                if (seam > adjMax * CYCLE_MAX_SEAM_RATIO)
                    continue;
                return p;
            }
        } catch (Throwable th) {

        }
        return len;
    }

    private static int sigDiff(int[] a, int[] b) {
        int n = Math.min(a.length, b.length);
        long sum = 0L;
        for (int i = 0; i < n; ++i) {
            int d = a[i] - b[i];
            sum += d < 0 ? -d : d;
        }
        return n == 0 ? 0 : (int) (sum / n);
    }

    public static BufferedImage renderPlanFrame(AnimU<?> source, int typeIndex, float time, Plan plan,
            float factor) throws IOException {
        EAnimI e = createEntity(source, typeIndex);
        if (e == null || plan == null)
            throw new IOException("animation unavailable");
        float f = factor > 0.0f ? factor : 1.0f;
        int w = Math.max(1, Math.round(plan.width * f));
        int h = Math.max(1, Math.round(plan.height * f));
        AnimPreviewRenderer.Options opt = new AnimPreviewRenderer.Options();
        opt.transparent = true;
        opt.zoom = plan.scale * f;
        opt.originX = plan.originX * f;
        opt.originY = plan.originY * f;
        opt.clampZoom = false;
        return AnimPreviewRenderer.render(e, time, w, h, opt);
    }

    public static File outputDir() {
        File base = null;
        try {
            if (CommonStatic.ctx != null)
                base = CommonStatic.ctx.getBCUFolder();
        } catch (Throwable th) {
        }
        if (base == null)
            base = new File(".");
        File dir = new File(base, "user/gif_exports");
        if (!dir.exists())
            dir.mkdirs();
        return dir;
    }

    public static String safeName(String s) {
        if (s == null)
            return "anim";
        String out = s.trim().replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
        out = out.replaceAll("_+", "_");
        while (out.startsWith("_"))
            out = out.substring(1);
        while (out.endsWith("_"))
            out = out.substring(0, out.length() - 1);
        if (out.isEmpty())
            out = "anim";
        return out.length() > 60 ? out.substring(0, 60) : out;
    }

    public static String[] stateNames(AnimU<?> anim) {
        if (anim == null)
            return new String[0];
        try {
            anim.check();
            anim.partial();
            AnimU.UType[] types = anim.types();
            if (types == null)
                return new String[0];
            String[] names = null;
            try {
                names = anim.names();
            } catch (Throwable t) {
                names = null;
            }
            String[] out = new String[types.length];
            for (int i = 0; i < types.length; ++i) {
                String n = names != null && i < names.length ? names[i] : null;
                if (n == null || n.isEmpty())
                    n = types[i] == null ? ("?" + i) : types[i].name();
                out[i] = n;
            }
            return out;
        } catch (Throwable t) {
            return new String[0];
        }
    }

    public static int defaultType(AnimU<?> anim) {
        if (anim == null)
            return 0;
        try {
            anim.check();
            anim.partial();
            AnimU.UType[] types = anim.types();
            if (types == null)
                return 0;
            for (int i = 0; i < types.length; ++i)
                if (types[i] == AnimU.UType.WALK)
                    return i;
        } catch (Throwable t) {
        }
        return 0;
    }

    public static int typeIndex(AnimU<?> anim, AnimU.UType type) {
        if (anim == null || type == null)
            return -1;
        try {
            anim.check();
            anim.partial();
            AnimU.UType[] types = anim.types();
            if (types == null)
                return -1;
            for (int i = 0; i < types.length; ++i)
                if (types[i] == type)
                    return i;
        } catch (Throwable t) {
        }
        return -1;
    }

    public static EAnimI createEntity(AnimU<?> anim, int typeIndex) {
        if (anim == null)
            return null;
        try {
            anim.check();
            anim.partial();
            AnimU.UType[] types = anim.types();
            if (types == null || types.length == 0)
                return null;
            int ti = Math.max(0, Math.min(types.length - 1, typeIndex));
            EAnimI e = anim.getEAnim(types[ti]);
            if (e != null) {
                try {
                    e.setTime(0.0f);
                } catch (Throwable t) {
                }
            }
            return e;
        } catch (Throwable t) {
            return null;
        }
    }

    public static Result exportQuickCycle(AnimCatalog.Entry entry, int typeIndex) throws Exception {
        return exportCycle(entry, typeIndex, true, DEFAULT_WIDTH, DEFAULT_HEIGHT, true, 100);
    }

    public static Result exportQuickCycle(AnimU<?> anim, String title, int typeIndex) throws Exception {
        return exportCycle(anim, title, typeIndex, true, DEFAULT_WIDTH, DEFAULT_HEIGHT, true, 100);
    }

    public static Result exportCycle(AnimCatalog.Entry entry, int typeIndex, boolean transparent,
            int width, int height, boolean autoFit, int manualZoomPct) throws Exception {
        if (entry == null)
            throw new IOException("no animation selected");
        return exportCycle(entry.anim, entry.title, typeIndex, transparent, width, height, autoFit,
                manualZoomPct);
    }

    public static Result exportCycle(AnimU<?> anim, String title, int typeIndex, boolean transparent,
            int width, int height, boolean autoFit, int manualZoomPct) throws Exception {
        EAnimI probe = createEntity(anim, typeIndex);
        if (probe == null)
            throw new IOException("animation unavailable");
        int len = Math.max(1, probe.len());
        int cycle = cycleLength(anim, typeIndex);
        if (cycle < 1 || cycle > len)
            cycle = len;
        return exportCore2(anim, title, typeIndex, 0, cycle - 1, 0, DEFAULT_FPS, transparent,
                width, height, autoFit, manualZoomPct, "cycle");
    }

    public static Result exportAllStates(AnimCatalog.Entry entry, boolean transparent, int fps,
            int width, int height, boolean autoFit, int manualZoomPct) throws Exception {
        return exportAllStates(entry, transparent, fps, width, height, autoFit, manualZoomPct, null);
    }

    public static Result exportAllStates(AnimCatalog.Entry entry, boolean transparent, int fps,
            int width, int height, boolean autoFit, int manualZoomPct, IntConsumer progress)
            throws Exception {
        if (entry == null)
            throw new IOException("no animation selected");
        return exportAllStates(entry.anim, entry.title, transparent, fps, width, height, autoFit,
                manualZoomPct, progress);
    }

    public static Result exportAllStates(AnimU<?> anim, String title, boolean transparent, int fps,
            int width, int height, boolean autoFit, int manualZoomPct) throws Exception {
        return exportAllStates(anim, title, transparent, fps, width, height, autoFit,
                manualZoomPct, null);
    }

    public static Result exportAllStates(AnimU<?> anim, String title, boolean transparent, int fps,
            int width, int height, boolean autoFit, int manualZoomPct, IntConsumer progress)
            throws Exception {
        return exportAllStatesCore(anim, title, transparent, fps, width, height, autoFit,
                manualZoomPct, progress);
    }

    private static Result exportAllStatesCore(AnimU<?> source, String title, boolean transparent,
            int fps, int width, int height, boolean autoFit, int manualZoomPct,
            IntConsumer progress) throws Exception {
        if (source == null)
            throw new IOException("no animation selected");
        String[] names = stateNames(source);
        if (names.length == 0)
            throw new IOException("animation has no states");
        List<int[]> blocks = new ArrayList<int[]>();
        List<Plan> plans = new ArrayList<Plan>();
        int total = 0;
        for (int ti = 0; ti < names.length; ++ti) {
            EAnimI e = createEntity(source, ti);
            if (e == null)
                continue;
            int len = e.len();
            if (len <= 0)
                continue;
            int cycle = cycleLength(source, ti);
            if (cycle < 1 || cycle > len)
                cycle = len;
            int out = Math.max(1, Math.min(cycle, MAX_FRAMES));
            blocks.add(new int[]{ti, cycle, out});

            plans.add(plan(source, ti, width, height, autoFit, manualZoomPct));
            total += out;
        }
        if (blocks.isEmpty())
            throw new IOException("animation has no frames");
        if (total > MAX_ALL_STATES_FRAMES) {
            double ratio = (double) MAX_ALL_STATES_FRAMES / (double) total;
            total = 0;
            for (int[] b : blocks) {
                b[2] = Math.max(1, (int) Math.floor((double) b[2] * ratio));
                total += b[2];
            }
            while (total > MAX_ALL_STATES_FRAMES) {
                int largest = -1;
                int best = 1;
                for (int i = 0; i < blocks.size(); ++i) {
                    if (blocks.get(i)[2] > best) {
                        best = blocks.get(i)[2];
                        largest = i;
                    }
                }
                if (largest < 0)
                    break;
                blocks.get(largest)[2]--;
                --total;
            }
        }
        int f = Math.max(MIN_FPS, Math.min(MAX_FPS, fps));
        int w = clampCanvas(width, DEFAULT_WIDTH);
        int h = clampCanvas(height, DEFAULT_HEIGHT);
        Plan first = plans.get(0);
        boolean defaultDims = w == DEFAULT_WIDTH && h == DEFAULT_HEIGHT;
        StringBuilder name = new StringBuilder();
        name.append(safeName(title)).append("_all_cycle");
        if (!defaultDims)
            name.append('_').append(w).append('x').append(h);
        if (!autoFit)
            name.append("_z").append(clampManualZoomPct(manualZoomPct)).append('p');
        name.append(".gif");
        File dir = outputDir();
        if (!dir.exists())
            dir.mkdirs();
        File out = new File(dir, name.toString());
        File tmp = new File(dir, name.toString() + ".tmp");
        try {
            writeAllGif(source, blocks, plans, total, f, transparent, tmp, progress);
            if (out.exists() && !out.delete())
                throw new IOException("cannot replace " + out.getName());
            if (!tmp.renameTo(out))
                throw new IOException("cannot finish " + out.getName());
            return new Result(out, total, w, h, 0, Math.max(0, total - 1), f, out.length(), "GIF",
                    first.scalePercent, autoFit);
        } catch (Exception ex) {
            try {
                if (tmp.exists())
                    tmp.delete();
            } catch (Throwable th) {
            }
            if (ex instanceof IOException)
                throw ex;
            throw new IOException(ex);
        }
    }

    public static Result export(AnimCatalog.Entry entry, int typeIndex, int start, int end, int count,
            int fps, boolean transparent, boolean lowSize) throws Exception {
        if (entry == null)
            throw new IOException("no animation selected");
        return exportCore2(entry.anim, entry.title, typeIndex, start, end, count, fps, transparent,
                lowSize ? LOW_WIDTH : DEFAULT_WIDTH, lowSize ? LOW_HEIGHT : DEFAULT_HEIGHT, true, 100,
                lowSize ? "low" : null);
    }

    public static Result export(AnimU<?> anim, String title, int typeIndex, int start, int end, int count,
            int fps, boolean transparent, boolean lowSize) throws Exception {
        return exportCore2(anim, title, typeIndex, start, end, count, fps, transparent,
                lowSize ? LOW_WIDTH : DEFAULT_WIDTH, lowSize ? LOW_HEIGHT : DEFAULT_HEIGHT, true, 100,
                lowSize ? "low" : null);
    }

    public static Result export(AnimCatalog.Entry entry, int typeIndex, int start, int end, int count,
            int fps, boolean transparent, int width, int height, boolean autoFit, int manualZoomPct)
            throws Exception {
        if (entry == null)
            throw new IOException("no animation selected");
        return exportCore2(entry.anim, entry.title, typeIndex, start, end, count, fps, transparent,
                width, height, autoFit, manualZoomPct, null);
    }

    public static Result export(AnimU<?> anim, String title, int typeIndex, int start, int end, int count,
            int fps, boolean transparent, int width, int height, boolean autoFit, int manualZoomPct)
            throws Exception {
        return exportCore2(anim, title, typeIndex, start, end, count, fps, transparent,
                width, height, autoFit, manualZoomPct, null);
    }

    private static Result exportCore2(AnimU<?> source, String title, int typeIndex, int start, int end,
            int count, int fps, boolean transparent, int width, int height, boolean autoFit,
            int manualZoomPct, String suffix) throws Exception {
        if (source == null)
            throw new IOException("no animation selected");
        String[] names = stateNames(source);
        int ti = Math.max(0, Math.min(Math.max(0, names.length - 1), typeIndex));
        String state = ti < names.length && names[ti] != null ? names[ti] : ("type" + ti);
        EAnimI anim = createEntity(source, ti);
        if (anim == null)
            throw new IOException("animation unavailable");
        int len = anim.len();
        if (len <= 0)
            throw new IOException("animation has no frames");
        int s = Math.max(0, Math.min(len - 1, start));
        int e = Math.max(0, Math.min(len - 1, end));
        if (s > e) {
            int tmp = s;
            s = e;
            e = tmp;
        }
        int span = e - s + 1;
        int outFrames = count <= 0 ? span : Math.min(span, count);
        outFrames = Math.max(1, Math.min(MAX_FRAMES, outFrames));
        int f = Math.max(MIN_FPS, Math.min(MAX_FPS, fps));
        Plan plan = plan(source, ti, width, height, autoFit, manualZoomPct);
        int w = plan.width;
        int h = plan.height;
        boolean defaultDims = w == DEFAULT_WIDTH && h == DEFAULT_HEIGHT;
        boolean lowName = "low".equals(suffix);
        StringBuilder name = new StringBuilder();
        name.append(safeName(title)).append('_').append(safeName(state));
        if (suffix != null && !suffix.isEmpty() && !lowName) {
            name.append('_').append(safeName(suffix));
        } else {
            name.append('_').append(s).append('-').append(e).append('_').append(outFrames)
                    .append("f_").append(f).append("fps");
        }
        if (lowName)
            name.append("_low");
        else if (!defaultDims)
            name.append('_').append(w).append('x').append(h);
        if (!plan.autoFit)
            name.append("_z").append(plan.scalePercent).append('p');
        name.append(".gif");
        File dir = outputDir();
        if (!dir.exists())
            dir.mkdirs();
        File out = new File(dir, name.toString());
        File tmp = new File(dir, name.toString() + ".tmp");
        try {
            writeGif(anim, s, span, outFrames, f, plan, transparent, tmp);
            if (out.exists() && !out.delete())
                throw new IOException("cannot replace " + out.getName());
            if (!tmp.renameTo(out))
                throw new IOException("cannot finish " + out.getName());
            return new Result(out, outFrames, w, h, s, e, f, out.length(), "GIF",
                    plan.scalePercent, plan.autoFit);
        } catch (Exception ex) {
            try {
                if (tmp.exists())
                    tmp.delete();
            } catch (Throwable th) {
            }
            if (ex instanceof IOException)
                throw ex;
            throw new IOException(ex);
        }
    }

    public static Result exportPng(AnimCatalog.Entry entry, int typeIndex, int frame, boolean transparent)
            throws Exception {
        return exportPng(entry, typeIndex, frame, transparent, false);
    }

    public static Result exportPng(AnimCatalog.Entry entry, int typeIndex, int frame, boolean transparent,
            boolean lowSize) throws Exception {
        if (entry == null)
            throw new IOException("no animation selected");
        return exportPng(entry.anim, entry.title, typeIndex, frame, transparent, lowSize);
    }

    public static Result exportPng(AnimU<?> anim, String title, int typeIndex, int frame,
            boolean transparent) throws Exception {
        return exportPng(anim, title, typeIndex, frame, transparent, false);
    }

    public static Result exportPng(AnimU<?> anim, String title, int typeIndex, int frame,
            boolean transparent, boolean lowSize) throws Exception {
        return exportPngCore(anim, title, typeIndex, frame, transparent,
                lowSize ? LOW_WIDTH : DEFAULT_WIDTH, lowSize ? LOW_HEIGHT : DEFAULT_HEIGHT,
                true, 100, lowSize);
    }

    public static Result exportPng(AnimCatalog.Entry entry, int typeIndex, int frame, boolean transparent,
            int width, int height, boolean autoFit, int manualZoomPct) throws Exception {
        if (entry == null)
            throw new IOException("no animation selected");
        return exportPng(entry.anim, entry.title, typeIndex, frame, transparent, width, height, autoFit,
                manualZoomPct);
    }

    public static Result exportPng(AnimU<?> anim, String title, int typeIndex, int frame,
            boolean transparent, int width, int height, boolean autoFit, int manualZoomPct)
            throws Exception {
        return exportPngCore(anim, title, typeIndex, frame, transparent, width, height, autoFit,
                manualZoomPct, false);
    }

    private static Result exportPngCore(AnimU<?> anim, String title, int typeIndex, int frame,
            boolean transparent, int width, int height, boolean autoFit, int manualZoomPct,
            boolean lowName) throws Exception {
        if (anim == null)
            throw new IOException("no animation selected");
        String[] names = stateNames(anim);
        int ti = Math.max(0, Math.min(Math.max(0, names.length - 1), typeIndex));
        String state = ti < names.length && names[ti] != null ? names[ti] : ("type" + ti);
        EAnimI entity = createEntity(anim, ti);
        if (entity == null)
            throw new IOException("animation unavailable");
        int len = entity.len();
        if (len <= 0)
            throw new IOException("animation has no frames");
        int fr = Math.max(0, Math.min(len - 1, frame));
        Plan plan = plan(anim, ti, width, height, autoFit, manualZoomPct);
        int w = plan.width;
        int h = plan.height;
        boolean defaultDims = w == DEFAULT_WIDTH && h == DEFAULT_HEIGHT;
        StringBuilder name = new StringBuilder();
        name.append(safeName(title)).append('_').append(safeName(state)).append('_').append(fr);
        if (lowName)
            name.append("_low");
        else if (!defaultDims)
            name.append('_').append(w).append('x').append(h);
        if (!plan.autoFit)
            name.append("_z").append(plan.scalePercent).append('p');
        name.append(".png");
        File dir = outputDir();
        if (!dir.exists())
            dir.mkdirs();
        File out = new File(dir, name.toString());
        File tmp = new File(dir, name.toString() + ".tmp");
        try {
            writePng(entity, fr, plan, transparent, tmp);
            if (out.exists() && !out.delete())
                throw new IOException("cannot replace " + out.getName());
            if (!tmp.renameTo(out))
                throw new IOException("cannot finish " + out.getName());
            return new Result(out, 1, w, h, fr, fr, 0, out.length(), "PNG", plan.scalePercent,
                    plan.autoFit);
        } catch (Exception ex) {
            try {
                if (tmp.exists())
                    tmp.delete();
            } catch (Throwable th) {
            }
            if (ex instanceof IOException)
                throw ex;
            throw new IOException(ex);
        }
    }

    static void writePng(EAnimI anim, int frame, Plan plan, boolean transparent, File target)
            throws Exception {
        int w = plan.width;
        int h = plan.height;
        AnimPreviewRenderer.Options opt = new AnimPreviewRenderer.Options();
        opt.transparent = true;
        opt.zoom = plan.scale;
        opt.originX = plan.originX;
        opt.originY = plan.originY;
        opt.clampZoom = false;
        BufferedImage argb = AnimPreviewRenderer.render(anim, (float) frame, w, h, opt);
        BufferedImage out;
        if (transparent) {

            out = argb;
        } else {
            out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            int[] row = new int[w];
            for (int y = 0; y < h; ++y) {
                argb.getRGB(0, y, w, 1, row, 0, w);
                for (int x = 0; x < w; ++x) {
                    int p = row[x];
                    int a = (p >>> 24) & 0xFF;
                    int r = (p >> 16) & 0xFF;
                    int g = (p >> 8) & 0xFF;
                    int b = p & 0xFF;
                    if (a < 255) {
                        r = (r * a + 255 * (255 - a)) / 255;
                        g = (g * a + 255 * (255 - a)) / 255;
                        b = (b * a + 255 * (255 - a)) / 255;
                    }
                    row[x] = (r << 16) | (g << 8) | b;
                }
                out.setRGB(0, y, w, 1, row, 0, w);
            }
        }
        if (!ImageIO.write(out, "png", target))
            throw new IOException("PNG writer unavailable");
    }

    static void writeGif(EAnimI anim, int start, int span, int outFrames, int fps, Plan plan,
            boolean transparent, File target) throws Exception {
        int w = plan.width;
        int h = plan.height;
        AnimPreviewRenderer.Options opt = new AnimPreviewRenderer.Options();
        opt.transparent = true;
        opt.zoom = plan.scale;
        opt.originX = plan.originX;
        opt.originY = plan.originY;
        opt.clampZoom = false;
        AnimatedGifEncoder enc = new AnimatedGifEncoder();
        enc.setRepeat(LOOP_FOREVER);
        enc.setDelay(Math.max(20, Math.round(1000.0f / (float) fps)));
        enc.setDispose(2);
        enc.setQuality(10);
        if (transparent)
            enc.setTransparent(KEY_COLOR);
        FileOutputStream fos = new FileOutputStream(target);
        BufferedOutputStream bos = new BufferedOutputStream(fos);
        boolean ok = false;
        try {
            if (!enc.start(bos))
                throw new IOException("GIF encoder failed to start");
            BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            for (int i = 0; i < outFrames; ++i) {
                float time = (float) start + (float) span * (float) i / (float) outFrames;
                BufferedImage argb = AnimPreviewRenderer.render(anim, time, w, h, opt);
                boolean hasKey = convertToGifRgb(argb, rgb, transparent);
                if (transparent) {

                    enc.setTransparent(hasKey ? KEY_COLOR : null);
                }
                if (!enc.addFrame(rgb))
                    throw new IOException("GIF encoder rejected frame " + i);
            }
            if (!enc.finish())
                throw new IOException("GIF encoder failed to finish");
            bos.flush();
            ok = true;
        } finally {
            try {
                bos.close();
            } catch (Throwable th) {
            }
            if (!ok) {
                try {
                    enc.finish();
                } catch (Throwable th) {
                }
            }
        }
    }

    private static void writeAllGif(AnimU<?> source, List<int[]> blocks, List<Plan> plans,
            int total, int fps, boolean transparent, File target, IntConsumer progress)
            throws Exception {
        int w = plans.get(0).width;
        int h = plans.get(0).height;
        AnimatedGifEncoder enc = new AnimatedGifEncoder();
        enc.setRepeat(LOOP_FOREVER);
        enc.setDelay(Math.max(20, Math.round(1000.0f / (float) fps)));
        enc.setDispose(2);
        enc.setQuality(10);
        if (transparent)
            enc.setTransparent(KEY_COLOR);
        if (progress != null)
            progress.accept(0);
        FileOutputStream fos = new FileOutputStream(target);
        BufferedOutputStream bos = new BufferedOutputStream(fos);
        boolean ok = false;
        try {
            if (!enc.start(bos))
                throw new IOException("GIF encoder failed to start");
            BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            int done = 0;
            int tick = Math.max(1, total / 25);
            for (int bi = 0; bi < blocks.size(); ++bi) {
                int[] b = blocks.get(bi);
                int ti = b[0];
                int cycle = b[1];
                int out = b[2];
                Plan bp = plans.get(bi);
                AnimPreviewRenderer.Options opt = new AnimPreviewRenderer.Options();
                opt.transparent = true;
                opt.zoom = bp.scale;
                opt.originX = bp.originX;
                opt.originY = bp.originY;
                opt.clampZoom = false;
                EAnimI e = createEntity(source, ti);
                if (e == null)
                    throw new IOException("animation state unavailable: " + ti);
                for (int i = 0; i < out; ++i) {
                    float time = (float) cycle * (float) i / (float) out;
                    BufferedImage argb = AnimPreviewRenderer.render(e, time, w, h, opt);
                    boolean hasKey = convertToGifRgb(argb, rgb, transparent);
                    if (transparent) {
                        enc.setTransparent(hasKey ? KEY_COLOR : null);
                    }
                    if (!enc.addFrame(rgb))
                        throw new IOException("GIF encoder rejected frame " + done);
                    ++done;
                    if (progress != null && (done == total || done % tick == 0))
                        progress.accept(Math.min(100, done * 100 / total));
                }
            }
            if (!enc.finish())
                throw new IOException("GIF encoder failed to finish");
            bos.flush();
            ok = true;
        } finally {
            try {
                bos.close();
            } catch (Throwable th) {
            }
            if (!ok) {
                try {
                    enc.finish();
                } catch (Throwable th) {
                }
            }
        }
    }

    private static boolean convertToGifRgb(BufferedImage argb, BufferedImage rgb, boolean transparent) {
        int w = rgb.getWidth();
        int h = rgb.getHeight();
        boolean hasKey = false;
        for (int y = 0; y < h; ++y) {
            for (int x = 0; x < w; ++x) {
                int p = argb.getRGB(x, y);
                int a = (p >>> 24) & 0xFF;
                int r = (p >> 16) & 0xFF;
                int g = (p >> 8) & 0xFF;
                int b = p & 0xFF;
                if (transparent) {
                    if (a < ALPHA_CUTOFF) {
                        rgb.setRGB(x, y, KEY_RGB);
                        hasKey = true;
                    } else {
                        int opaque = p & 0xFFFFFF;
                        if (opaque == KEY_RGB)
                            opaque ^= 0x000001;
                        rgb.setRGB(x, y, opaque);
                    }
                } else {
                    if (a < 255) {
                        r = (r * a + 255 * (255 - a)) / 255;
                        g = (g * a + 255 * (255 - a)) / 255;
                        b = (b * a + 255 * (255 - a)) / 255;
                    }
                    rgb.setRGB(x, y, (r << 16) | (g << 8) | b);
                }
            }
        }
        return hasKey;
    }

    public static EAnimI createEffectEntity(AnimD<?, ?> anim, int typeIndex) {
        if (anim == null)
            return null;
        try {
            anim.check();
            Object[] types = anim.types();
            if (types == null || types.length == 0)
                return null;
            int ti = Math.max(0, Math.min(types.length - 1, typeIndex));
            EAnimI e = (EAnimI)((AnimD)anim).getEAnim((Enum)types[ti]);
            if (e != null) {
                try { e.setTime(0.0f); } catch (Throwable t) {}
            }
            return e;
        } catch (Throwable t) {
            return null;
        }
    }

    public static Plan planEntity(EAnimI e, int width, int height, boolean autoFit, int manualZoomPct) {
        int w = clampCanvas(width, DEFAULT_WIDTH);
        int h = clampCanvas(height, DEFAULT_HEIGHT);
        int pct = clampManualZoomPct(manualZoomPct);
        float[] b = null;
        try {
            if (e != null)
                b = AnimPreviewRenderer.exportContentBounds(e, 0, Math.max(0, e.len() - 1));
        } catch (Throwable th) {
            b = null;
        }
        float scale;
        float ox;
        float oy;
        if (b != null && b.length == 4 && b[2] >= b[0] && b[3] >= b[1]) {
            float bw = Math.max(1.0f, b[2] - b[0] + 1.0f);
            float bh = Math.max(1.0f, b[3] - b[1] + 1.0f);
            if (autoFit) {
                float margin = Math.max(2.0f, Math.min((float)w, (float)h) * AUTO_FIT_MARGIN_RATIO);
                float fit = Math.min(Math.max(1.0f, (float)w - 2.0f * margin) / bw,
                        Math.max(1.0f, (float)h - 2.0f * margin) / bh);
                scale = Math.max(MIN_AUTO_ZOOM_PCT / 100.0f,
                        Math.min(MAX_AUTO_ZOOM_PCT / 100.0f, fit));
            } else {
                scale = pct / 100.0f;
            }
            float cx = (b[0] + b[2]) * 0.5f;
            float cy = (b[1] + b[3]) * 0.5f;
            ox = w * 0.5f - cx * scale;
            oy = h * 0.5f - cy * scale;
        } else {
            scale = autoFit ? 1.0f : pct / 100.0f;
            ox = w * 0.5f;
            oy = h * 0.75f;
        }
        int percent = Math.max(1, Math.round(scale * 100.0f));
        return new Plan(w, h, scale, ox, oy, percent, autoFit, b);
    }
}
