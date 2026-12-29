package common.system.fake;

import common.CommonStatic;
import common.system.files.FDFile;
import common.system.files.FileData;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.lang.ref.SoftReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.imageio.ImageIO;

/**
 * fork R171: speed up loading of oversized character/animation sprite sheets.
 *
 * Two independent costs dominated the old path for a 7585x5587 RGBA sprite:
 *  1. ImageIO.read() decodes the PNG (~1.1s);
 *  2. PCIB / GLImage converted the decoded image to TYPE_INT_ARGB_PRE with one getRGB/setRGB
 *     call per pixel (~1.3s). A single Graphics2D drawImage with AlphaComposite.Src produces the
 *     exact same pixels in ~0.2s.
 *
 * This class provides that fast conversion and a bounded cache of decoded large images. Large
 * file-backed images are decoded once and shared by AnimCE / AnimU / every editor and battle view;
 * the file path + mtime + size is the cache key, so saving a modified sprite invalidates it.
 * A low-priority background thread can warm the cache for large workspace animations during
 * startup, which keeps the first editor / Animation Lab / battle open smooth.
 *
 * Only decoded pixels (CPU BufferedImage) are cached. No animation/model data, save format or
 * exported file is changed by this class.
 */
public final class ImageLoadCache {
    private static final long MIN_BYTES = longProp("bcu.imageCacheMinBytes", 4L * 1024L * 1024L);
    private static final long MIN_DECODED_BYTES = longProp("bcu.imageCacheMinDecodedBytes", 16L * 1024L * 1024L);
    private static final long PRELOAD_MIN_BYTES = longProp("bcu.imagePreloadMinBytes", 8L * 1024L * 1024L);
    private static final long PRELOAD_MIN_DECODED_BYTES = longProp("bcu.imagePreloadMinDecodedBytes", 32L * 1024L * 1024L);
    private static final long MAX_BYTES = Math.max(0L, longProp("bcu.imageCacheMB", 256L)) * 1024L * 1024L;
    private static final LinkedHashMap<String, Entry> CACHE = new LinkedHashMap<String, Entry>(8, 0.75f, true);
    private static final ConcurrentHashMap<String, Object> LOCKS = new ConcurrentHashMap<String, Object>();
    private static final AtomicBoolean PRELOAD_STARTED = new AtomicBoolean(false);
    private static long cachedBytes = 0;
    private static long decodeCount = 0;
    private static long hitCount = 0;

    private ImageLoadCache() {
    }

    private static long longProp(String name, long def) {
        try {
            String s = System.getProperty(name);
            if (s != null && !s.isEmpty())
                return Long.parseLong(s.trim());
        } catch (Throwable t) {
        }
        return def;
    }

    private static final class Entry {
        final SoftReference<BufferedImage> ref;
        final long bytes;
        final String path;

        Entry(BufferedImage image, long bytes, String path) {
            this.ref = new SoftReference<BufferedImage>(image);
            this.bytes = bytes;
            this.path = path;
        }
    }

    /** the File behind a file-backed FileData, or null for zip/byte-backed assets */
    public static File fileOf(FileData fd) {
        if (fd instanceof FDFile)
            return ((FDFile) fd).getFile();
        return null;
    }

    public static boolean isLarge(File f) {
        if (f == null || !f.isFile())
            return false;
        return (MIN_BYTES > 0 && f.length() >= MIN_BYTES)
                || (MIN_DECODED_BYTES > 0 && pngDecodedBytes(f) >= MIN_DECODED_BYTES);
    }

    public static boolean isPreloadCandidate(File f) {
        if (f == null || !"sprite.png".equalsIgnoreCase(f.getName()) || !f.isFile())
            return false;
        return (PRELOAD_MIN_BYTES > 0 && f.length() >= PRELOAD_MIN_BYTES)
                || (PRELOAD_MIN_DECODED_BYTES > 0 && pngDecodedBytes(f) >= PRELOAD_MIN_DECODED_BYTES);
    }

    /**
     * Only character sprite sheets are cached. Icons, backgrounds and UI bitmaps keep their normal
     * load path (they are small or may be mutated in place by their owners).
     */
    public static boolean isCacheable(File f) {
        return isLarge(f) && "sprite.png".equalsIgnoreCase(f.getName());
    }

    /** read width/height from a PNG IHDR without decoding the pixels; 0 for other formats */
    public static long pngDecodedBytes(File f) {
        if (f == null || !f.isFile())
            return 0L;
        String n = f.getName().toLowerCase(java.util.Locale.ROOT);
        if (!n.endsWith(".png"))
            return 0L;
        byte[] h = new byte[24];
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            int got = 0;
            while (got < h.length) {
                int r = in.read(h, got, h.length - got);
                if (r < 0)
                    break;
                got += r;
            }
            if (got < 24 || (h[0] & 255) != 0x89 || h[1] != 'P' || h[2] != 'N' || h[3] != 'G')
                return 0L;
            long w = ((long) (h[16] & 255) << 24) | ((long) (h[17] & 255) << 16)
                    | ((long) (h[18] & 255) << 8) | (long) (h[19] & 255);
            long hh = ((long) (h[20] & 255) << 24) | ((long) (h[21] & 255) << 16)
                    | ((long) (h[22] & 255) << 8) | (long) (h[23] & 255);
            if (w <= 0 || hh <= 0 || w > 100000L || hh > 100000L)
                return 0L;
            return w * hh * 4L;
        } catch (Throwable t) {
            return 0L;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable t) {
                }
            }
        }
    }

    private static long sizeScore(File f) {
        long file = f.length();
        long decoded = pngDecodedBytes(f);
        return Math.max(file, decoded);
    }

    /**
     * Convert to the TYPE_INT_ARGB_PRE layout the rest of BCU expects. For a source that is already
     * TYPE_INT_ARGB_PRE this returns the same object. The Graphics2D Src blit is pixel-identical to
     * the old per-pixel setRGB loop but avoids tens of millions of JNI-ish calls.
     */
    public static BufferedImage toArgbPre(BufferedImage src) {
        if (src == null || src.getType() == BufferedImage.TYPE_INT_ARGB_PRE)
            return src;
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= 0 || h <= 0)
            return src;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        int type = src.getType();
        boolean directBlit = type == BufferedImage.TYPE_INT_ARGB || type == BufferedImage.TYPE_INT_RGB
                || type == BufferedImage.TYPE_3BYTE_BGR || type == BufferedImage.TYPE_4BYTE_ABGR
                || type == BufferedImage.TYPE_4BYTE_ABGR_PRE;
        if (directBlit) {
            Graphics2D g = out.createGraphics();
            try {
                g.setComposite(AlphaComposite.Src);
                g.drawImage(src, 0, 0, null);
            } finally {
                g.dispose();
            }
        } else {
            /*
             * Grayscale / indexed / custom colour models can colour-convert slightly differently
             * through Graphics2D. Use bulk rows of getRGB/setRGB there: still far faster than the
             * old per-pixel loop and exactly matches the original conversion.
             */
            int rows = Math.max(1, 1048576 / Math.max(1, w));
            int[] buf = new int[w * rows];
            for (int y = 0; y < h; y += rows) {
                int n = Math.min(rows, h - y);
                src.getRGB(0, y, w, n, buf, 0, w);
                out.setRGB(0, y, w, n, buf, 0, w);
            }
        }
        return out;
    }

    private static String pathOf(File f) {
        String path;
        try {
            path = f.getCanonicalPath();
        } catch (Throwable t) {
            path = f.getAbsolutePath();
        }
        return path;
    }

    private static String key(File f) {
        return pathOf(f) + '|' + f.lastModified() + '|' + f.length();
    }

    private static BufferedImage lookup(String key) {
        synchronized (CACHE) {
            Entry e = CACHE.get(key);
            if (e == null)
                return null;
            BufferedImage img = e.ref.get();
            if (img == null) {
                CACHE.remove(key);
                cachedBytes -= e.bytes;
                return null;
            }
            ++hitCount;
            return img;
        }
    }

    private static void store(String key, String path, BufferedImage img) {
        long bytes = (long) img.getWidth() * (long) img.getHeight() * 4L;
        synchronized (CACHE) {
            Entry old = CACHE.remove(key);
            if (old != null)
                cachedBytes -= old.bytes;
            if (MAX_BYTES <= 0 || bytes > MAX_BYTES)
                return;
            Iterator<Map.Entry<String, Entry>> it = CACHE.entrySet().iterator();
            while (cachedBytes + bytes > MAX_BYTES && it.hasNext()) {
                Map.Entry<String, Entry> en = it.next();
                cachedBytes -= en.getValue().bytes;
                it.remove();
            }
            CACHE.put(key, new Entry(img, bytes, path));
            cachedBytes += bytes;
        }
    }

    /**
     * Decode a file-backed image, reusing the cached decoded pixels when the path+mtime+size matches.
     * Returns null when the file cannot be decoded; callers then fall back to the normal path.
     */
    public static BufferedImage loadCachedImage(File f) {
        if (f == null || !f.isFile())
            return null;
        String key = key(f);
        String path = pathOf(f);
        BufferedImage hit = lookup(key);
        if (hit != null)
            return hit;
        Object lock = LOCKS.get(key);
        if (lock == null) {
            Object made = new Object();
            Object prev = LOCKS.putIfAbsent(key, made);
            lock = prev == null ? made : prev;
        }
        synchronized (lock) {
            hit = lookup(key);
            if (hit != null)
                return hit;
            BufferedImage src = null;
            try {
                src = ImageIO.read(f);
                if (src == null)
                    return null;
                BufferedImage img = toArgbPre(src);
                synchronized (CACHE) {
                    ++decodeCount;
                }
                /*
                 * If the file was being rewritten while we decoded it, do not store the result
                 * under the old key; the caller still gets the decoded pixels it asked for.
                 */
                if (!key.equals(key(f)))
                    return img;
                store(key, path, img);
                return img;
            } catch (Throwable t) {
                return null;
            }
        }
    }

    /**
     * Called for FakeImage.read(File/FileData). Returns a fresh FakeImage wrapper around the cached
     * decoded pixels for large files, or null when the normal decode path should be used.
     */
    public static FakeImage readLarge(File f) {
        if (!isCacheable(f))
            return null;
        BufferedImage img = loadCachedImage(f);
        if (img == null)
            return null;
        try {
            ImageBuilder raw = ImageBuilder.builder;
            return (FakeImage) raw.build((Object) img);
        } catch (Throwable t) {
            return null;
        }
    }

    public static FakeImage readLarge(FileData fd) {
        return readLarge(fileOf(fd));
    }

    /** clear cached images; intended for diagnostics/tests (not called during normal play) */
    public static void clearCache() {
        synchronized (CACHE) {
            CACHE.clear();
            cachedBytes = 0;
            decodeCount = 0;
            hitCount = 0;
        }
        PRELOAD_STARTED.set(false);
    }

    /** drop every cached entry for this file, regardless of its old mtime/size stamp */
    public static void invalidate(File f) {
        if (f == null)
            return;
        String path = pathOf(f);
        synchronized (CACHE) {
            Iterator<Map.Entry<String, Entry>> it = CACHE.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Entry> en = it.next();
                if (path.equals(en.getValue().path)) {
                    cachedBytes -= en.getValue().bytes;
                    it.remove();
                }
            }
        }
    }

    public static void invalidate(FileData fd) {
        File f = fileOf(fd);
        if (f != null)
            invalidate(f);
    }

    public static long decodeCount() {
        synchronized (CACHE) {
            return decodeCount;
        }
    }

    public static long hitCount() {
        synchronized (CACHE) {
            return hitCount;
        }
    }

    public static long cachedBytes() {
        synchronized (CACHE) {
            return cachedBytes;
        }
    }

    public static long maxBytes() {
        return MAX_BYTES;
    }

    public static long minBytes() {
        return MIN_BYTES;
    }

    /**
     * Warm large workspace sprite sheets on a low-priority daemon thread. Called after the workspace
     * animation catalog has been read; it only decodes the PNG pixels, never creates textures or
     * touches animation data, so it is safe to run while the rest of startup continues.
     */
    public static void preloadWorkspaceInBackground() {
        if (!PRELOAD_STARTED.compareAndSet(false, true))
            return;
        Thread t = new Thread(() -> {
            try {
                List<File> files = findLargeWorkspaceSprites();
                for (int i = 0; i < files.size(); ++i) {
                    if (Thread.currentThread().isInterrupted())
                        return;
                    if (i > 0 && MAX_BYTES > 0 && cachedBytes() * 2 >= MAX_BYTES)
                        return;
                    try {
                        loadCachedImage(files.get(i));
                    } catch (Throwable th) {
                    }
                    Thread.yield();
                }
            } catch (Throwable th) {
            }
        }, "bcu-anim-image-preload");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    public static List<File> findLargeWorkspaceSprites() {
        List<File> out = new ArrayList<File>();
        Set<String> seen = new HashSet<String>();
        try {
            File ws = CommonStatic.ctx.getWorkspaceFile("./");
            if (ws != null && ws.isDirectory()) {
                File local = new File(ws, "_local");
                scanAnimDir(new File(local, "animations"), out, seen);
                scanAnimDir(new File(local, "souls"), out, seen);
                File[] subs = ws.listFiles();
                if (subs != null) {
                    for (int i = 0; i < subs.length; ++i) {
                        File sub = subs[i];
                        if (!sub.isDirectory())
                            continue;
                        String n = sub.getName();
                        if (n.equals("_local") || n.startsWith("_") || n.equals("anim_backup")
                                || n.equals("anim_fix_backup"))
                            continue;
                        scanAnimDir(new File(sub, "animations"), out, seen);
                        scanAnimDir(new File(sub, "souls"), out, seen);
                    }
                }
            }
        } catch (Throwable t) {
        }
        Collections.sort(out, (a, b) -> Long.compare(sizeScore(b), sizeScore(a)));
        return out;
    }

    private static void scanAnimDir(File dir, List<File> out, Set<String> seen) {
        if (dir == null || !dir.isDirectory())
            return;
        File[] subs = dir.listFiles();
        if (subs == null)
            return;
        for (int i = 0; i < subs.length; ++i) {
            File sub = subs[i];
            if (!sub.isDirectory())
                continue;
            File sp = new File(sub, "sprite.png");
            if (isPreloadCandidate(sp)) {
                String key;
                try {
                    key = sp.getCanonicalPath();
                } catch (Throwable t) {
                    key = sp.getAbsolutePath();
                }
                if (seen.add(key))
                    out.add(sp);
            }
        }
    }
}
