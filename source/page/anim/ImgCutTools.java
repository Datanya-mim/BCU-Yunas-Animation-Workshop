package page.anim;

import common.util.anim.ImgCut;
import common.util.anim.MaAnim;
import common.util.anim.MaModel;
import common.util.anim.Part;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

/**
 * Pure helper algorithms behind the image-cut editor tools: automatic box detection,
 * sprite trimming/repacking, cut re-framing, assembled model construction and the
 * bookkeeping needed to keep pivots, image indices and cut identities in sync.
 *
 * <p>Nothing here touches the undo system or the animation loader; callers are expected
 * to record an undo checkpoint before writing the changes back.</p>
 *
 * <p>中文摘要：提供自動框選、去透明邊重排、重新定位切圖、組裝模型及交換切圖時的同步工具；
 * 本類只做資料轉換，不負責存檔或 undo。</p>
 */
public final class ImgCutTools {

    /** Boxes sorted top-to-bottom, then left-to-right. */
    public static final int ORDER_ROW_MAJOR = 0;
    /** Boxes sorted left-to-right, then top-to-bottom. */
    public static final int ORDER_COL_MAJOR = 1;

    private ImgCutTools() {
    }

    // ---------------------------------------------------------------------
    // Automatic box detection
    // ---------------------------------------------------------------------

    /**
     * Finds connected components of pixels with alpha &gt; 0 and returns their tight
     * bounding boxes as {x, y, w, h}. 4-neighbour connectivity is used unless
     * {@code diagonal} is true, in which case diagonal neighbours connect too.
     *
     * <p>Only two bit planes (alpha &gt; 0 and already-visited) plus a scanline seed stack are
     * allocated, so very large sprites do not need a w*h int[] nor boxed point objects. The
     * alpha plane is read in bounded batches with bulk getRGB() calls.</p>
     *
     * <p>Discovery scans the image row-major; the returned list is then sorted by
     * (y, x) for {@link #ORDER_ROW_MAJOR} or by (x, y) for {@link #ORDER_COL_MAJOR}.
     * Any other order value falls back to row-major. minW/minH are clamped to at least 1.</p>
     *
     * <p>R188: the six-argument overload also takes an alpha threshold (0..255). Pixels whose
     * alpha is lower than the threshold are treated as transparent and ignored completely; a
     * threshold of 1 ignores only fully transparent pixels (alpha 0), which is the behaviour of
     * the five-argument overload. Threshold 0 counts every pixel, including the transparent
     * background.</p>
     */
    public static List<int[]> detectBoxes(BufferedImage img, int minW, int minH, int order, boolean diagonal) {
        return detectBoxes(img, minW, minH, order, diagonal, 1);
    }

    public static List<int[]> detectBoxes(BufferedImage img, int minW, int minH, int order, boolean diagonal,
            int minAlpha) {
        final List<int[]> boxes = new ArrayList<int[]>();
        if (img == null) {
            return boxes;
        }
        final int w = img.getWidth();
        final int h = img.getHeight();
        if (w <= 0 || h <= 0) {
            return boxes;
        }
        final int minw = Math.max(1, minW);
        final int minh = Math.max(1, minH);
        final int minA = Math.max(0, Math.min(255, minAlpha));
        final int adj = diagonal ? 1 : 0;
        /*
         * Connected components are accumulated with horizontal runs and a union-find over
         * runs instead of a w*h work array. A sprite row has at most (w+1)/2 runs, so only
         * O(w) row buffers plus one node per opaque run are allocated. This stays small for
         * multi-megapixel sprites while keeping exact 4- or 8-neighbour connectivity.
         */
        final int maxRuns = (w + 1) / 2 + 1;
        int[] prevStart = new int[maxRuns];
        int[] prevEnd = new int[maxRuns];
        int[] prevNode = new int[maxRuns];
        int[] curStart = new int[maxRuns];
        int[] curEnd = new int[maxRuns];
        int[] curNode = new int[maxRuns];
        int prevCount = 0;
        int[] row = new int[w];

        int cap = 256;
        int[] parent = new int[cap];
        int[] rank = new int[cap];
        int[] minX = new int[cap];
        int[] maxX = new int[cap];
        int[] minY = new int[cap];
        int[] maxY = new int[cap];
        int nodes = 0;

        for (int y = 0; y < h; ++y) {
            img.getRGB(0, y, w, 1, row, 0, w);
            int curCount = 0;
            int x = 0;
            while (x < w) {
                while (x < w && (row[x] >>> 24) < minA) {
                    ++x;
                }
                if (x >= w) {
                    break;
                }
                final int sx = x;
                while (x + 1 < w && (row[x + 1] >>> 24) >= minA) {
                    ++x;
                }
                final int ex = x;
                ++x;
                if (nodes == cap) {
                    final int nc = cap << 1;
                    parent = Arrays.copyOf(parent, nc);
                    rank = Arrays.copyOf(rank, nc);
                    minX = Arrays.copyOf(minX, nc);
                    maxX = Arrays.copyOf(maxX, nc);
                    minY = Arrays.copyOf(minY, nc);
                    maxY = Arrays.copyOf(maxY, nc);
                    cap = nc;
                }
                final int id = nodes++;
                parent[id] = id;
                rank[id] = 0;
                minX[id] = sx;
                maxX[id] = ex;
                minY[id] = y;
                maxY[id] = y;
                curStart[curCount] = sx;
                curEnd[curCount] = ex;
                curNode[curCount] = id;
                ++curCount;
                if (prevCount > 0) {
                    int p = 0;
                    while (p < prevCount && prevEnd[p] < sx - adj) {
                        ++p;
                    }
                    while (p < prevCount && prevStart[p] <= ex + adj) {
                        unionFind(parent, rank, minX, maxX, minY, maxY, id, prevNode[p]);
                        ++p;
                    }
                }
            }
            int[] ts = prevStart;
            prevStart = curStart;
            curStart = ts;
            int[] te = prevEnd;
            prevEnd = curEnd;
            curEnd = te;
            int[] tn = prevNode;
            prevNode = curNode;
            curNode = tn;
            prevCount = curCount;
        }

        for (int i = 0; i < nodes; ++i) {
            if (parent[i] != i) {
                continue;
            }
            final int bw = maxX[i] - minX[i] + 1;
            final int bh = maxY[i] - minY[i] + 1;
            if (bw >= minw && bh >= minh) {
                boxes.add(new int[]{minX[i], minY[i], bw, bh});
            }
        }
        if (order == ORDER_COL_MAJOR) {
            Collections.sort(boxes, new Comparator<int[]>() {
                @Override
                public int compare(int[] a, int[] b) {
                    final int c = Integer.compare(a[0], b[0]);
                    return c != 0 ? c : Integer.compare(a[1], b[1]);
                }
            });
        } else {
            Collections.sort(boxes, new Comparator<int[]>() {
                @Override
                public int compare(int[] a, int[] b) {
                    final int c = Integer.compare(a[1], b[1]);
                    return c != 0 ? c : Integer.compare(a[0], b[0]);
                }
            });
        }
        return boxes;
    }

    private static int findRoot(int[] parent, int a) {
        while (parent[a] != a) {
            parent[a] = parent[parent[a]];
            a = parent[a];
        }
        return a;
    }

    private static void unionFind(int[] parent, int[] rank, int[] minX, int[] maxX,
            int[] minY, int[] maxY, int a, int b) {
        a = findRoot(parent, a);
        b = findRoot(parent, b);
        if (a == b) {
            return;
        }
        if (rank[a] < rank[b]) {
            final int t = a;
            a = b;
            b = t;
        }
        parent[b] = a;
        if (minX[b] < minX[a]) {
            minX[a] = minX[b];
        }
        if (maxX[b] > maxX[a]) {
            maxX[a] = maxX[b];
        }
        if (minY[b] < minY[a]) {
            minY[a] = minY[b];
        }
        if (maxY[b] > maxY[a]) {
            maxY[a] = maxY[b];
        }
        if (rank[a] == rank[b]) {
            ++rank[a];
        }
    }

    // ---------------------------------------------------------------------
    // Sprite repacking
    // ---------------------------------------------------------------------

    /** Result of {@link #repack(BufferedImage, int[][], boolean, int)}. */
    public static final class PackResult {
        /** Newly packed RGBA sheet. */
        public final BufferedImage image;
        /** New cut rectangles {x, y, w, h} in the new sheet, in the original cut order. */
        public final int[][] cuts;
        /** Offset {dx, dy} of each kept content piece relative to its original cut. */
        public final int[][] trimOffset;
        /** Tight width of the packed content. */
        public final int width;
        /** Tight height of the packed content. */
        public final int height;

        public PackResult(BufferedImage image, int[][] cuts, int[][] trimOffset, int width, int height) {
            this.image = image;
            this.cuts = cuts;
            this.trimOffset = trimOffset;
            this.width = width;
            this.height = height;
        }
    }

    /** One cut after clamping/trimming and before it has been placed in the new sheet. */
    private static final class Piece {
        final int id;
        final int srcX;
        final int srcY;
        final int w;
        final int h;
        final int trimX;
        final int trimY;
        final boolean empty;

        Piece(int id, int srcX, int srcY, int w, int h, int trimX, int trimY, boolean empty) {
            this.id = id;
            this.srcX = srcX;
            this.srcY = srcY;
            this.w = w;
            this.h = h;
            this.trimX = trimX;
            this.trimY = trimY;
            this.empty = empty;
        }
    }

    /**
     * Trims and repacks every cut into a new RGBA sheet, keeping the cut count and cut order.
     *
     * <p>Each old cut is clamped to the sprite (at least 1x1). With {@code trim} the tight
     * alpha &gt; 0 bounding box inside that crop becomes the piece; a fully transparent crop
     * becomes a 1x1 transparent piece. Without {@code trim} the whole clamped crop is kept.
     * Pieces are never rotated or scaled. They are placed with a MaxRects Best-Short-Side-Fit
     * packer, trying a series of bin widths derived from total area and the widest piece, and
     * the layout with the smallest tight bounding area (then lower height) wins.</p>
     *
     * <p>Every piece is packed as (width + gap) x (height + gap) so any two content rectangles
     * are at least {@code gap} pixels apart; the reported width/height and image are cropped
     * to the content extents, so no trailing gap remains. gap is clamped to 0..64. The result
     * is deterministic for the same input.</p>
     *
     * <p>An empty/null oldCuts list yields a 1x1 transparent image with width = height = 0 and
     * empty arrays. A null/zero-size sprite is treated as fully transparent.</p>
     */
    public static PackResult repack(BufferedImage sprite, int[][] oldCuts, boolean trim, int gapIn) {
        final int count = oldCuts == null ? 0 : oldCuts.length;
        if (count == 0) {
            return new PackResult(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB),
                    new int[0][], new int[0][], 0, 0);
        }
        final int gap = Math.max(0, Math.min(64, gapIn));
        final int spriteW = sprite == null ? 0 : sprite.getWidth();
        final int spriteH = sprite == null ? 0 : sprite.getHeight();

        final Piece[] pieces = new Piece[count];
        for (int i = 0; i < count; ++i) {
            final int[] c = oldCuts[i];
            final int ox = c != null && c.length > 0 ? c[0] : 0;
            final int oy = c != null && c.length > 1 ? c[1] : 0;
            final int ow = c != null && c.length > 2 ? c[2] : 1;
            final int oh = c != null && c.length > 3 ? c[3] : 1;

            if (spriteW <= 0 || spriteH <= 0) {
                // No pixels exist; every cut still maps to a valid 1x1 transparent piece.
                pieces[i] = new Piece(i, 0, 0, 1, 1, 0, 0, true);
                continue;
            }

            // Same clamping rules as ImgCut.cut(): origin inside the image, crop >= 1x1.
            int cx = ox < 0 ? 0 : (ox > spriteW - 1 ? spriteW - 1 : ox);
            int cy = oy < 0 ? 0 : (oy > spriteH - 1 ? spriteH - 1 : oy);
            int cw = ow <= 0 ? 1 : ow;
            int ch = oh <= 0 ? 1 : oh;
            if (cw > spriteW - cx) {
                cw = spriteW - cx;
            }
            if (ch > spriteH - cy) {
                ch = spriteH - cy;
            }

            if (!trim) {
                // Keep the whole clamped crop; an out-of-bounds cut is shifted by the clamp.
                pieces[i] = new Piece(i, cx, cy, cw, ch, cx - ox, cy - oy, false);
                continue;
            }

            final int[] pix = sprite.getRGB(cx, cy, cw, ch, null, 0, cw);
            int bx0 = cw;
            int by0 = ch;
            int bx1 = -1;
            int by1 = -1;
            for (int yy = 0; yy < ch; ++yy) {
                final int off = yy * cw;
                for (int xx = 0; xx < cw; ++xx) {
                    if ((pix[off + xx] >>> 24) != 0) {
                        if (xx < bx0) {
                            bx0 = xx;
                        }
                        if (xx > bx1) {
                            bx1 = xx;
                        }
                        if (yy < by0) {
                            by0 = yy;
                        }
                        if (yy > by1) {
                            by1 = yy;
                        }
                    }
                }
            }
            if (bx1 < 0) {
                // Fully transparent crop: keep a 1x1 transparent placeholder so the cut index
                // (and therefore every model/name reference) survives.
                pieces[i] = new Piece(i, 0, 0, 1, 1, 0, 0, true);
            } else {
                // trimOffset is measured inside the clamped crop, i.e. relative to the old cut
                // for every in-bounds cut.
                pieces[i] = new Piece(i, cx + bx0, cy + by0, bx1 - bx0 + 1, by1 - by0 + 1,
                        (cx - ox) + bx0, (cy - oy) + by0, false);
            }
        }

        // Candidate bin widths from total expanded area, the widest piece and their multiples.
        int minBinW = 0;
        long sumEW = 0L;
        long sumEH = 0L;
        long totalArea = 0L;
        for (int i = 0; i < count; ++i) {
            final Piece p = pieces[i];
            final int ew = p.w + gap;
            final int eh = p.h + gap;
            if (ew > minBinW) {
                minBinW = ew;
            }
            sumEW += ew;
            sumEH += eh;
            totalArea += (long) ew * (long) eh;
        }
        if (sumEW > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("packed sprite is too wide");
        }
        final int maxBinW = Math.max(minBinW, (int) sumEW);
        final int binH = sumEH > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sumEH;

        int base = 0;
        if (totalArea > 0L) {
            final double root = Math.sqrt((double) totalArea);
            base = root >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.ceil(root);
        }
        final TreeSet<Integer> widthSet = new TreeSet<Integer>();
        widthSet.add(Integer.valueOf(minBinW));
        widthSet.add(Integer.valueOf(maxBinW));
        final double[] factors = {0.75d, 0.9d, 1.0d, 1.15d, 1.3d, 1.5d, 1.75d, 2.0d, 2.5d, 3.0d};
        for (int i = 0; i < factors.length; ++i) {
            final long raw = (long) Math.ceil((double) base * factors[i]);
            final int bw = (int) Math.max((long) minBinW, Math.min((long) maxBinW, raw));
            widthSet.add(Integer.valueOf(bw));
        }
        if (minBinW > base) {
            // One long piece dominates sqrt(area): also try multiples of its own width.
            final int[] mult = {3, 2, 1};
            for (int i = 0; i < mult.length; ++i) {
                final long raw = (long) minBinW * (mult[i] == 3 ? 3L : mult[i] == 2 ? 2L : 3L) / (mult[i] == 3 && i == 0 ? 2L : 1L);
                final int bw = (int) Math.max((long) minBinW, Math.min((long) maxBinW, raw));
                widthSet.add(Integer.valueOf(bw));
            }
        }
        final int[] widths = new int[widthSet.size()];
        int wi = 0;
        for (Integer wv : widthSet) {
            widths[wi++] = wv.intValue();
        }

        // Largest area first, then taller, wider, lower id; stable and deterministic.
        final Piece[] order = pieces.clone();
        Arrays.sort(order, new Comparator<Piece>() {
            @Override
            public int compare(Piece a, Piece b) {
                final long aa = (long) a.w * a.h;
                final long bb = (long) b.w * b.h;
                if (aa != bb) {
                    return aa > bb ? -1 : 1;
                }
                int c = Integer.compare(b.h, a.h);
                if (c != 0) {
                    return c;
                }
                c = Integer.compare(b.w, a.w);
                if (c != 0) {
                    return c;
                }
                return Integer.compare(a.id, b.id);
            }
        });

        final int[] curX = new int[count];
        final int[] curY = new int[count];
        final int[] bestX = new int[count];
        final int[] bestY = new int[count];
        long bestArea = Long.MAX_VALUE;
        long bestSide = Long.MAX_VALUE;
        int bestW = 0;
        int bestH = 0;
        final MaxRects packer = new MaxRects();
        for (int i = 0; i < widths.length; ++i) {
            final int binW = widths[i];
            if (!packer.pack(binW, binH, gap, order, curX, curY)) {
                continue;
            }
            int usedW = 0;
            int usedH = 0;
            for (int j = 0; j < count; ++j) {
                final Piece p = pieces[j];
                final int right = curX[j] + p.w;
                final int bottom = curY[j] + p.h;
                if (right > usedW) {
                    usedW = right;
                }
                if (bottom > usedH) {
                    usedH = bottom;
                }
            }
            final long area = (long) usedW * (long) usedH;
            final long side = Math.max(usedW, usedH);
            /*
             * Prefer the layout with the smallest longer side (compact, square-ish sheet) and
             * only then the smallest area. Pure area minimisation picks extremely thin strips
             * (e.g. 35x2108 for 150 parts), which are hard to edit and can exceed texture limits.
             */
            if (side < bestSide || (side == bestSide
                    && (area < bestArea || (area == bestArea && usedH < bestH)))) {
                bestSide = side;
                bestArea = area;
                bestW = usedW;
                bestH = usedH;
                System.arraycopy(curX, 0, bestX, 0, count);
                System.arraycopy(curY, 0, bestY, 0, count);
            }
        }
        if (bestArea == Long.MAX_VALUE) {
            // Defensive deterministic shelf fallback (MaxRects failing on every candidate is
            // not expected, but the operation must never fail just because of bin fragmentation).
            final int shelfW = Math.max(minBinW, base > 0 ? base : minBinW);
            int sx = 0;
            int sy = 0;
            int rowH = 0;
            for (int oi = 0; oi < order.length; ++oi) {
                final Piece p = order[oi];
                final int ew = p.w + gap;
                final int eh = p.h + gap;
                if (sx > 0 && sx + ew > shelfW) {
                    sx = 0;
                    sy += rowH;
                    rowH = 0;
                }
                curX[p.id] = sx;
                curY[p.id] = sy;
                sx += ew;
                if (eh > rowH) {
                    rowH = eh;
                }
            }
            int usedW = 0;
            int usedH = 0;
            for (int j = 0; j < count; ++j) {
                final Piece p = pieces[j];
                final int right = curX[j] + p.w;
                final int bottom = curY[j] + p.h;
                if (right > usedW) {
                    usedW = right;
                }
                if (bottom > usedH) {
                    usedH = bottom;
                }
            }
            bestArea = (long) usedW * (long) usedH;
            bestSide = Math.max(usedW, usedH);
            bestW = usedW;
            bestH = usedH;
            System.arraycopy(curX, 0, bestX, 0, count);
            System.arraycopy(curY, 0, bestY, 0, count);
        }

        final int outW = Math.max(1, bestW);
        final int outH = Math.max(1, bestH);
        final BufferedImage outImage = new BufferedImage(outW, outH, BufferedImage.TYPE_INT_ARGB);
        final int[][] newCuts = new int[count][4];
        final int[][] trimOffset = new int[count][2];
        for (int i = 0; i < count; ++i) {
            final Piece p = pieces[i];
            final int dx = bestX[i];
            final int dy = bestY[i];
            newCuts[i][0] = dx;
            newCuts[i][1] = dy;
            newCuts[i][2] = p.w;
            newCuts[i][3] = p.h;
            trimOffset[i][0] = p.trimX;
            trimOffset[i][1] = p.trimY;
            if (!p.empty) {
                // Exact ARGB copy, no scaling/interpolation, so transparent holes and
                // semi-transparent pixels survive byte-for-byte.
                final int[] pix = sprite.getRGB(p.srcX, p.srcY, p.w, p.h, null, 0, p.w);
                outImage.setRGB(dx, dy, p.w, p.h, pix, 0, p.w);
            }
        }
        return new PackResult(outImage, newCuts, trimOffset, bestW, bestH);
    }

    /**
     * MaxRects packer using Best-Short-Side-Fit placement. The free rectangle list is kept
     * free of contained duplicates after every split; that is what keeps it small enough for
     * a few thousand pieces while preserving the BSSF guarantee.
     */
    private static final class MaxRects {
        private int gap;
        private int[] fx;
        private int[] fy;
        private int[] fw;
        private int[] fh;
        private int fn;
        private int[] tx;
        private int[] ty;
        private int[] tw;
        private int[] th;
        private int tn;

        MaxRects() {
            final int cap = 64;
            fx = new int[cap];
            fy = new int[cap];
            fw = new int[cap];
            fh = new int[cap];
            tx = new int[cap];
            ty = new int[cap];
            tw = new int[cap];
            th = new int[cap];
        }

        boolean pack(int binW, int binH, int gap, Piece[] order, int[] outX, int[] outY) {
            this.gap = gap;
            fn = 1;
            fx[0] = 0;
            fy[0] = 0;
            fw[0] = binW;
            fh[0] = binH;
            for (int oi = 0; oi < order.length; ++oi) {
                final Piece p = order[oi];
                final int rw = p.w + gap;
                final int rh = p.h + gap;
                if (rw > binW || rh > binH) {
                    return false;
                }
                int best = -1;
                int bestS1 = Integer.MAX_VALUE;
                int bestS2 = Integer.MAX_VALUE;
                int bestX = Integer.MAX_VALUE;
                int bestY = Integer.MAX_VALUE;
                for (int j = 0; j < fn; ++j) {
                    final int w = fw[j];
                    final int h = fh[j];
                    if (w < rw || h < rh) {
                        continue;
                    }
                    final int lw = w - rw;
                    final int lh = h - rh;
                    final int s1 = lw < lh ? lw : lh;
                    final int s2 = lw < lh ? lh : lw;
                    // BSSF: shortest leftover side first, then the longer leftover side;
                    // lower y / lower x break remaining ties deterministically.
                    if (s1 < bestS1
                            || (s1 == bestS1 && (s2 < bestS2
                            || (s2 == bestS2 && (fy[j] < bestY
                            || (fy[j] == bestY && fx[j] < bestX)))))) {
                        best = j;
                        bestS1 = s1;
                        bestS2 = s2;
                        bestX = fx[j];
                        bestY = fy[j];
                    }
                }
                if (best < 0) {
                    return false;
                }
                outX[p.id] = bestX;
                outY[p.id] = bestY;
                split(bestX, bestY, rw, rh);
            }
            return true;
        }

        /**
         * Removes every free rectangle intersecting the newly placed one and replaces it with
         * up to four non-overlapping remainders. New remainders are collected first and then
         * merged into the free list, so list compaction cannot interfere with the split scan.
         */
        private void split(int px, int py, int pw, int ph) {
            final int oldFn = fn;
            tn = 0;
            int keep = 0;
            final int pr = px + pw;
            final int pb = py + ph;
            for (int j = 0; j < oldFn; ++j) {
                final int rx = fx[j];
                final int ry = fy[j];
                final int rw = fw[j];
                final int rh = fh[j];
                if (px >= rx + rw || pr <= rx || py >= ry + rh || pb <= ry) {
                    if (keep != j) {
                        fx[keep] = rx;
                        fy[keep] = ry;
                        fw[keep] = rw;
                        fh[keep] = rh;
                    }
                    ++keep;
                    continue;
                }
                if (px > rx) {
                    addTemp(rx, ry, px - rx, rh);
                }
                if (pr < rx + rw) {
                    addTemp(pr, ry, rx + rw - pr, rh);
                }
                if (py > ry) {
                    addTemp(rx, ry, rw, py - ry);
                }
                if (pb < ry + rh) {
                    addTemp(rx, pb, rw, ry + rh - pb);
                }
            }
            fn = keep;
            for (int k = 0; k < tn; ++k) {
                addFree(tx[k], ty[k], tw[k], th[k]);
            }
        }

        private void addTemp(int x, int y, int w, int h) {
            if (w <= 0 || h <= 0) {
                return;
            }
            if (tn == tx.length) {
                final int nc = tx.length << 1;
                tx = Arrays.copyOf(tx, nc);
                ty = Arrays.copyOf(ty, nc);
                tw = Arrays.copyOf(tw, nc);
                th = Arrays.copyOf(th, nc);
            }
            tx[tn] = x;
            ty[tn] = y;
            tw[tn] = w;
            th[tn] = h;
            ++tn;
        }

        private void addFree(int x, int y, int w, int h) {
            if (w <= 0 || h <= 0) {
                return;
            }
            // Drop a candidate already covered by an existing free rectangle.
            for (int i = 0; i < fn; ++i) {
                if (fx[i] <= x && fy[i] <= y && x + w <= fx[i] + fw[i] && y + h <= fy[i] + fh[i]) {
                    return;
                }
            }
            // Drop existing free rectangles that the new one fully covers.
            for (int i = 0; i < fn; ) {
                if (x <= fx[i] && y <= fy[i] && fx[i] + fw[i] <= x + w && fy[i] + fh[i] <= y + h) {
                    --fn;
                    if (i != fn) {
                        fx[i] = fx[fn];
                        fy[i] = fy[fn];
                        fw[i] = fw[fn];
                        fh[i] = fh[fn];
                    }
                } else {
                    ++i;
                }
            }
            if (fn == fx.length) {
                final int nc = fx.length << 1;
                fx = Arrays.copyOf(fx, nc);
                fy = Arrays.copyOf(fy, nc);
                fw = Arrays.copyOf(fw, nc);
                fh = Arrays.copyOf(fh, nc);
            }
            fx[fn] = x;
            fy[fn] = y;
            fw[fn] = w;
            fh[fn] = h;
            ++fn;
        }
    }

    // ---------------------------------------------------------------------
    // Re-framing existing cuts to detected boxes
    // ---------------------------------------------------------------------

    /** Result of {@link #reframe(int[][], List)}. */
    public static final class ReframeResult {
        /** New cut rectangles {x, y, w, h}, one per old cut. */
        public final int[][] cuts;
        /** Offset {dx, dy} of the new top-left relative to the old cut. */
        public final int[][] cropOffset;
        /** Number of detected boxes that were assigned to a cut. */
        public final int assigned;

        public ReframeResult(int[][] cuts, int[][] cropOffset, int assigned) {
            this.cuts = cuts;
            this.cropOffset = cropOffset;
            this.assigned = assigned;
        }
    }

    /**
     * Re-frames existing cuts using auto-detected boxes. Each box goes to the old cut with the
     * largest positive intersection area (ties go to the lower cut index); boxes overlapping
     * nothing are ignored. Each cut becomes the union of the full rectangles assigned to it,
     * or keeps its old rectangle when none were assigned. cropOffset always describes the
     * top-left movement so callers can shift pivots with {@link #applyReframe}.
     */
    public static ReframeResult reframe(int[][] oldCuts, List<int[]> boxes) {
        final int n = oldCuts == null ? 0 : oldCuts.length;
        final int[][] newCuts = new int[n][4];
        final int[][] cropOffset = new int[n][2];
        final int[] minX = new int[n];
        final int[] minY = new int[n];
        final int[] maxX = new int[n];
        final int[] maxY = new int[n];
        final boolean[] hit = new boolean[n];
        int assigned = 0;

        if (n > 0 && boxes != null) {
            for (int bi = 0; bi < boxes.size(); ++bi) {
                final int[] b = boxes.get(bi);
                if (b == null || b.length < 4) {
                    continue;
                }
                final int bx = b[0];
                final int by = b[1];
                final int bw = b[2];
                final int bh = b[3];
                if (bw <= 0 || bh <= 0) {
                    continue;
                }
                final int br = bx + bw;
                final int bb = by + bh;
                int bestI = -1;
                long bestArea = 0L;
                for (int i = 0; i < n; ++i) {
                    final int[] c = oldCuts[i];
                    final int ox = c != null && c.length > 0 ? c[0] : 0;
                    final int oy = c != null && c.length > 1 ? c[1] : 0;
                    final int ow = c != null && c.length > 2 ? c[2] : 0;
                    final int oh = c != null && c.length > 3 ? c[3] : 0;
                    if (ow <= 0 || oh <= 0) {
                        continue;
                    }
                    final int ix0 = Math.max(ox, bx);
                    final int iy0 = Math.max(oy, by);
                    final int ix1 = Math.min(ox + ow, br);
                    final int iy1 = Math.min(oy + oh, bb);
                    if (ix1 <= ix0 || iy1 <= iy0) {
                        continue;
                    }
                    final long area = (long) (ix1 - ix0) * (long) (iy1 - iy0);
                    // Strict '>' keeps the lower cut index on equal intersection areas.
                    if (area > bestArea) {
                        bestArea = area;
                        bestI = i;
                    }
                }
                if (bestI < 0) {
                    continue;
                }
                ++assigned;
                if (!hit[bestI]) {
                    hit[bestI] = true;
                    minX[bestI] = bx;
                    minY[bestI] = by;
                    maxX[bestI] = br;
                    maxY[bestI] = bb;
                } else {
                    if (bx < minX[bestI]) {
                        minX[bestI] = bx;
                    }
                    if (by < minY[bestI]) {
                        minY[bestI] = by;
                    }
                    if (br > maxX[bestI]) {
                        maxX[bestI] = br;
                    }
                    if (bb > maxY[bestI]) {
                        maxY[bestI] = bb;
                    }
                }
            }
        }

        for (int i = 0; i < n; ++i) {
            final int[] c = oldCuts[i];
            final int ox = c != null && c.length > 0 ? c[0] : 0;
            final int oy = c != null && c.length > 1 ? c[1] : 0;
            final int ow = c != null && c.length > 2 ? c[2] : 0;
            final int oh = c != null && c.length > 3 ? c[3] : 0;
            if (hit[i]) {
                newCuts[i][0] = minX[i];
                newCuts[i][1] = minY[i];
                newCuts[i][2] = maxX[i] - minX[i];
                newCuts[i][3] = maxY[i] - minY[i];
                cropOffset[i][0] = minX[i] - ox;
                cropOffset[i][1] = minY[i] - oy;
            } else {
                newCuts[i][0] = ox;
                newCuts[i][1] = oy;
                newCuts[i][2] = ow;
                newCuts[i][3] = oh;
            }
        }
        return new ReframeResult(newCuts, cropOffset, assigned);
    }

    // ---------------------------------------------------------------------
    // Model assembly and pivot synchronisation
    // ---------------------------------------------------------------------

    /**
     * Builds a fresh model that places every current cut at its original location inside the
     * sprite. Row 0 is the root; cut i becomes row i+1 with the layout
     * {0, i, i, i, posX, posY, w/2, h/2, 1000, 1000, 0, 1000, 0}, so
     * pos - pivot == cutTopLeft - spriteCenter. Every child is parented to row 0 (flat
     * hierarchy); EPart.transform accumulates ancestor positions, so chaining parents would
     * displace every part after the first one. Names default to "part_i" when the cut has no
     * name. Rows are int[14] (the trailing extend field is 0), matching MaModel's in-memory
     * layout and EPart's args[13] access. {@code ic} is only read.
     */
    public static MaModel buildAssembledModel(ImgCut ic, int spriteW, int spriteH) {
        int cutCount = ic == null ? 0 : ic.n;
        if (cutCount <= 0) {
            cutCount = 0;
        } else if (cutCount == Integer.MAX_VALUE) {
            cutCount = Integer.MAX_VALUE - 1; // keep n = cutCount + 1 representable
        }
        final int n = cutCount + 1;
        final int[][] parts = new int[n][14];
        final String[] names = new String[n];

        // Root: 13 text columns + the in-memory extend column (0).
        parts[0] = new int[]{-1, -1, 0, 0, 0, 0, 0, 0, 1000, 1000, 0, 1000, 0, 0};
        names[0] = "root";

        int halfW = spriteW / 2;
        int halfH = spriteH / 2;
        for (int i = 0; i < cutCount; ++i) {
            int x = 0;
            int y = 0;
            int w = 1;
            int h = 1;
            if (ic.cuts != null && i < ic.cuts.length && ic.cuts[i] != null) {
                final int[] c = ic.cuts[i];
                if (c.length > 0) {
                    x = c[0];
                }
                if (c.length > 1) {
                    y = c[1];
                }
                if (c.length > 2) {
                    w = c[2];
                }
                if (c.length > 3) {
                    h = c[3];
                }
            }
            String name = ic.strs != null && i < ic.strs.length ? ic.strs[i] : null;
            if (name == null || name.length() == 0) {
                name = "part_" + i;
            }
            final int posX = x - halfW + w / 2;
            final int posY = y - halfH + h / 2;
            parts[i + 1] = new int[]{0, i, i, i, posX, posY, w / 2, h / 2,
                    1000, 1000, 0, 1000, 0, 0};
            names[i + 1] = name;
        }

        final MaModel mm = new MaModel();
        mm.n = n;
        mm.parts = parts;
        mm.strs0 = names;
        mm.ints = new int[]{1000, 3600, 1000};
        mm.m = 1;
        mm.confs = new int[1][6];
        mm.strs1 = new String[]{"default"};
        return mm;
    }

    /**
     * Writes the re-framed rectangles into {@code ic} and shifts model pivots by
     * -cropOffset so each cut keeps covering the same sprite content. Returns the number of
     * cut rectangles that actually changed; if the counts do not match nothing is written.
     *
     * <p>Only rows that really draw an image are pivot-synchronised: rows with id &lt; 0 are
     * the root or pure transform groups whose p[2] is an unused 0 but whose pivot would move
     * the whole hierarchy. Their p[2] is still swapped by moveCut; it just must not drive a
     * pivot correction.</p>
     */
    public static int applyReframe(ImgCut ic, MaModel mm, ReframeResult rr) {
        if (ic == null || ic.cuts == null || rr == null || rr.cuts == null) {
            return 0;
        }
        final int n = ic.cuts.length;
        if (rr.cuts.length != n) {
            return 0;
        }
        int changed = 0;
        for (int i = 0; i < n; ++i) {
            final int[] nw = rr.cuts[i];
            final int[] old = ic.cuts[i];
            final int nx = nw != null && nw.length > 0 ? nw[0] : 0;
            final int ny = nw != null && nw.length > 1 ? nw[1] : 0;
            final int nwv = nw != null && nw.length > 2 ? nw[2] : 0;
            final int nh = nw != null && nw.length > 3 ? nw[3] : 0;
            final int ox = old != null && old.length > 0 ? old[0] : 0;
            final int oy = old != null && old.length > 1 ? old[1] : 0;
            final int ow = old != null && old.length > 2 ? old[2] : 0;
            final int oh = old != null && old.length > 3 ? old[3] : 0;
            if (nx != ox || ny != oy || nwv != ow || nh != oh) {
                ++changed;
            }
        }
        writeCuts(ic, rr.cuts, n);

        if (mm != null && mm.parts != null && rr.cropOffset != null) {
            final int offCount = Math.min(n, rr.cropOffset.length);
            final int[][] offsets = rr.cropOffset;
            for (int pi = 0; pi < mm.parts.length; ++pi) {
                final int[] p = mm.parts[pi];
                if (!isImagePart(p, offCount)) {
                    continue;
                }
                final int[] off = offsets[p[2]];
                if (off == null || off.length < 2) {
                    continue;
                }
                if (off[0] != 0) {
                    p[6] -= off[0];
                }
                if (off[1] != 0) {
                    p[7] -= off[1];
                }
            }
        }
        return changed;
    }

    /**
     * Writes the repacked rectangles into {@code ic} and shifts model pivots by -trimOffset so
     * each trimmed piece is still drawn where its old cut used to draw the content. Returns the
     * number of image parts whose pivot changed. If the cut counts do not match nothing is
     * written and 0 is returned.
     */
    public static int applyRepack(ImgCut ic, MaModel mm, PackResult pr) {
        if (ic == null || ic.cuts == null || pr == null || pr.cuts == null) {
            return 0;
        }
        final int n = ic.cuts.length;
        if (pr.cuts.length != n) {
            return 0;
        }
        writeCuts(ic, pr.cuts, n);

        int changedParts = 0;
        if (mm != null && mm.parts != null && pr.trimOffset != null) {
            final int offCount = Math.min(n, pr.trimOffset.length);
            final int[][] offsets = pr.trimOffset;
            for (int pi = 0; pi < mm.parts.length; ++pi) {
                final int[] p = mm.parts[pi];
                if (!isImagePart(p, offCount)) {
                    continue;
                }
                final int[] off = offsets[p[2]];
                if (off == null || off.length < 2) {
                    continue;
                }
                if (off[0] != 0 || off[1] != 0) {
                    p[6] -= off[0];
                    p[7] -= off[1];
                    ++changedParts;
                }
            }
        }
        return changedParts;
    }

    /**
     * A row drives an image when it has an image id (id &gt;= 0) and its p[2] points at a cut.
     * Root and pure group rows (id &lt; 0) have p[2] = 0 by convention but never draw that image,
     * so their pivots must not be shifted by a cut's trim/crop offset.
     */
    private static boolean isImagePart(int[] p, int cutCount) {
        return p != null && p.length > 7 && p[1] >= 0 && p[2] >= 0 && p[2] < cutCount;
    }

    /** Copies the first four values of every source row into ic.cuts, in place. */
    private static void writeCuts(ImgCut ic, int[][] src, int n) {
        for (int i = 0; i < n; ++i) {
            final int[] s = src[i];
            if (ic.cuts[i] == null || ic.cuts[i].length < 4) {
                ic.cuts[i] = new int[4];
            }
            final int[] d = ic.cuts[i];
            d[0] = s != null && s.length > 0 ? s[0] : 0;
            d[1] = s != null && s.length > 1 ? s[1] : 0;
            d[2] = s != null && s.length > 2 ? s[2] : 0;
            d[3] = s != null && s.length > 3 ? s[3] : 0;
        }
        ic.n = n;
    }

    // ---------------------------------------------------------------------
    // Cut reordering
    // ---------------------------------------------------------------------

    /**
     * Swaps cut {@code index} with its adjacent cut ({@code delta} = -1 up, +1 down) and keeps
     * all references in sync: cut rectangles, cut names, every model row's image index p[2],
     * and the target indices move[1] of every sprite-modification track (ints[1] == 2) in
     * every animation. No other values are touched.
     *
     * @return the new index of the moved cut, or {@code index} unchanged when the move is
     *         invalid (bad delta, out-of-range index, or missing cut data)
     */
    public static int moveCut(ImgCut ic, MaModel mm, MaAnim[] anims, int index, int delta) {
        if (ic == null || ic.cuts == null) {
            return index;
        }
        if (delta != -1 && delta != 1) {
            return index;
        }
        final int count = ic.cuts.length;
        if (index < 0 || index >= count) {
            return index;
        }
        final int target = index + delta;
        if (target < 0 || target >= count) {
            return index;
        }

        final int[] tmpCut = ic.cuts[index];
        ic.cuts[index] = ic.cuts[target];
        ic.cuts[target] = tmpCut;
        if (ic.strs != null && index < ic.strs.length && target < ic.strs.length) {
            final String tmpName = ic.strs[index];
            ic.strs[index] = ic.strs[target];
            ic.strs[target] = tmpName;
        }

        // ALL model rows, including root/group rows: p[2] is the image index column. Swapping
        // unused indices there is harmless and keeps the mapping consistent if a row starts
        // using the image later.
        if (mm != null && mm.parts != null) {
            for (int i = 0; i < mm.parts.length; ++i) {
                final int[] p = mm.parts[i];
                if (p == null || p.length <= 2) {
                    continue;
                }
                if (p[2] == index) {
                    p[2] = target;
                } else if (p[2] == target) {
                    p[2] = index;
                }
            }
        }

        if (anims != null) {
            for (int ai = 0; ai < anims.length; ++ai) {
                final MaAnim ma = anims[ai];
                if (ma == null || ma.parts == null) {
                    continue;
                }
                for (int pi = 0; pi < ma.parts.length; ++pi) {
                    final Part part = ma.parts[pi];
                    if (part == null || part.ints == null || part.ints.length <= 1 || part.ints[1] != 2) {
                        continue;
                    }
                    if (part.moves == null) {
                        continue;
                    }
                    for (int mi = 0; mi < part.moves.length; ++mi) {
                        final int[] move = part.moves[mi];
                        if (move == null || move.length <= 1) {
                            continue;
                        }
                        if (move[1] == index) {
                            move[1] = target;
                        } else if (move[1] == target) {
                            move[1] = index;
                        }
                    }
                }
            }
        }
        return target;
    }
}
