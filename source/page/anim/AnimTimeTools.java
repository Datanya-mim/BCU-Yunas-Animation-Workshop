/*
 * BCU University fork - exact helpers for the two maanim time converters.
 *
 * reverse():          plays the whole maanim backwards. Tracks that affect the same
 *                     (part id, modifier) are combined first so BCU's ensureLast() cannot
 *                     leak an earlier track's final value over a later one. Clean tracks are
 *                     reversed analytically (easing steps, exponential/sinusoid parameter
 *                     sign, polynomial chains and pre/post holds are preserved); tracks with
 *                     looping, overlaps, duplicate/unsorted keys or unsupported easing fall
 *                     back to frame sampling with the real Part/MaAnim arithmetic.
 * unrollLoopMinus1(): expands every loop=-1 track into an equivalent loop=1 track up to
 *                     targetMax. Tracks starting at frame 0 keep their easing cycles; tracks
 *                     whose loaded Part.off is non-zero (negative/positive raw start) or whose
 *                     keys are duplicated/unsorted are baked from the actual loop=-1 phase.
 *                     This fixes the HTML tool's wrong phase for negative first frames and
 *                     its loss of the extra Part header columns/names.
 * collapseLoopsToMinus1(): finite loop tracks (loop != -1) are converted to loop=-1 as full-
 *                     length cycles ending at the current animation end frame E, so every
 *                     converted part loops with the same period E and parts with different key
 *                     counts stay in sync from the second cycle onward. Tracks that already cover
 *                     0..E keep their keys (only loop changes); shorter loop=1 tracks get an end
 *                     pin at E; everything that cannot be padded safely is baked to step keys
 *                     over 0..E. Repeated cycles are never folded to a shorter period.
 * rawValueAt():      raw keyframe value of a track at an effective frame, using the same wrap,
 *                     repeat and interpolation rules as MaAnim.update/Part.update. Right-drag
 *                     editing must use this instead of EPart.getValRaw (which returns the final
 *                     transformed EPart value and therefore jumps when a base transform exists).
 *
 * Only keyframe frames/values/eases are rewritten; no model, image cut or other animation
 * track is touched. Callers record AnimCE.unSave() and refresh the editor afterwards.
 */
package page.anim;

import common.util.anim.MaAnim;
import common.util.anim.MaModel;
import common.util.anim.Part;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AnimTimeTools {
    /** Hard cap for an interactive unroll; much larger than any shipped animation. */
    public static final int MAX_UNROLL_FRAMES = 100000;
    /** Hard cap for an interactive range stretch. */
    public static final int MAX_RANGE_FRAMES = 1000000;
    /** Largest multiplier accepted by the range toolbar (extend xN or shorten 1/N). */
    public static final double MAX_RANGE_FACTOR = 1000.0;

    private AnimTimeTools() {
    }

    /**
     * Outcome of {@link #stretchRange(MaAnim, int, int, double)}. Frames are effective
     * frames (moves[r][0] - Part.off), the same coordinates the timeline draws.
     */
    public static final class RangeResult {
        public static final int OK = 1;
        public static final int NO_CHANGE = 0;
        public static final int BAD_INPUT = -1;
        public static final int OVERLAP = -2;

        public final int status;
        public final int start;
        public final int end;
        public final int newStart;
        public final int newEnd;
        public final int changedParts;
        public final double factor;

        private RangeResult(int status, int start, int end, int newStart, int newEnd, int changedParts,
                double factor) {
            this.status = status;
            this.start = start;
            this.end = end;
            this.newStart = newStart;
            this.newEnd = newEnd;
            this.changedParts = changedParts;
            this.factor = factor;
        }

        public boolean ok() {
            return this.status == OK;
        }
    }

    /**
     * Stretches only the effective time interval [start, end] by factor: factor &gt; 1 extends
     * it, 0 &lt; factor &lt; 1 shortens it. Keys before start stay put; keys from start through
     * end are remapped inside the new interval; keys after end move by the same duration
     * delta. The interval always changes by at least one frame, so a tiny factor still has an
     * effect on very short ranges. Values, easing, loop counts, part names and unrelated
     * tracks are untouched. Rounding collisions inside the interval reject the whole edit
     * (OVERLAP) before anything is modified; when no key moves, the data is left as is
     * (NO_CHANGE). For loop tracks with an explicit repeat count the count is preserved, so
     * their played length follows the changed cycle length.
     */
    public static RangeResult stretchRange(MaAnim ma, int start, int end, double factor) {
        if (ma == null || ma.parts == null || Double.isNaN(factor) || Double.isInfinite(factor)
                || factor <= 0.0 || factor == 1.0 || factor > MAX_RANGE_FACTOR
                || factor < 1.0 / MAX_RANGE_FACTOR)
            return new RangeResult(RangeResult.BAD_INPUT, start, end, start, end, 0, factor);
        ma.validate();
        if (ma.n <= 0 || start < 0 || end <= start || end > ma.max)
            return new RangeResult(RangeResult.BAD_INPUT, start, end, start, end, 0, factor);
        int plen = Math.min(ma.n, ma.parts.length);
        boolean anyKeys = false;
        for (int i = 0; i < plen; ++i) {
            Part p = ma.parts[i];
            if (p != null && p.moves != null && p.n > 0 && Math.min(p.n, p.moves.length) > 0) {
                anyKeys = true;
                break;
            }
        }
        if (!anyKeys)
            return new RangeResult(RangeResult.NO_CHANGE, start, end, start, end, 0, factor);
        long dur = end - start;
        long scaled = Math.round((double)dur * factor);
        long nd = factor > 1.0 ? Math.max(dur + 1, scaled) : Math.min(dur - 1, Math.max(1L, scaled));
        if (nd < 1 || nd > MAX_RANGE_FRAMES - start)
            return new RangeResult(RangeResult.BAD_INPUT, start, end, start, end, 0, factor);
        int newEnd = (int)(start + nd);
        int[][] newFrames = new int[plen][];
        int changed = 0;
        for (int i = 0; i < plen; ++i) {
            Part p = ma.parts[i];
            if (p == null || p.moves == null || p.n <= 0)
                continue;
            int lim = Math.min(p.n, p.moves.length);
            if (lim <= 0)
                continue;
            int[] nf = new int[lim];
            HashSet<Integer> inside = new HashSet<Integer>();
            boolean partChanged = false;
            for (int r = 0; r < lim; ++r) {
                int[] mv = p.moves[r];
                if (mv == null || mv.length <= 0)
                    return new RangeResult(RangeResult.BAD_INPUT, start, end, start, end, 0, factor);
                int eff = mv[0] - p.off;
                int ne;
                if (eff < start) {
                    ne = eff;
                } else if (eff > end) {
                    ne = eff + (newEnd - end);
                } else {
                    ne = start + (int)Math.round((double)(eff - start) * (double)nd / (double)dur);
                    if (!inside.add(Integer.valueOf(ne)))
                        return new RangeResult(RangeResult.OVERLAP, start, end, start, end, 0, factor);
                }
                if (ne > MAX_RANGE_FRAMES)
                    return new RangeResult(RangeResult.BAD_INPUT, start, end, start, end, 0, factor);
                if (ne != eff)
                    partChanged = true;
                nf[r] = ne;
            }
            if (partChanged) {
                newFrames[i] = nf;
                ++changed;
            }
        }
        if (changed == 0)
            return new RangeResult(RangeResult.NO_CHANGE, start, end, start, end, 0, factor);
        for (int i = 0; i < plen; ++i) {
            if (newFrames[i] == null)
                continue;
            Part p = ma.parts[i];
            int[] nf = newFrames[i];
            for (int r = 0; r < nf.length; ++r)
                if (p.moves[r] != null)
                    p.moves[r][0] = nf[r] + p.off;
            Arrays.sort(p.moves, (a, b) -> Integer.compare(a[0], b[0]));
            p.validate();
        }
        ma.validate();
        return new RangeResult(RangeResult.OK, start, end, start, newEnd, changed, factor);
    }

    public static int reverse(MaAnim ma) {
        return reverse(ma, null);
    }

    /**
     * Reverses the whole maanim in place. Returns the number of non-empty target groups
     * produced (0 when the animation has no keyframes). Empty source parts are preserved.
     */
    public static int reverse(MaAnim ma, MaModel model) {
        if (ma == null || ma.parts == null || ma.n <= 0)
            return 0;
        ma.validate();
        final int T = Math.max(1, ma.max);
        LinkedHashMap<Long, List<Part>> groups = new LinkedHashMap<Long, List<Part>>();
        List<Part> empties = new ArrayList<Part>();
        int plen = Math.min(ma.n, ma.parts.length);
        for (int i = 0; i < plen; ++i) {
            Part p = ma.parts[i];
            if (p == null)
                continue;
            int lim = p.moves == null ? 0 : Math.min(p.n, p.moves.length);
            if (lim <= 0) {
                try {
                    empties.add(p.clone());
                } catch (Throwable th) {
                }
                continue;
            }
            long key = key(p);
            List<Part> list = groups.get(Long.valueOf(key));
            if (list == null) {
                list = new ArrayList<Part>();
                groups.put(Long.valueOf(key), list);
            }
            list.add(p);
        }
        if (groups.isEmpty())
            return 0;
        List<Part> out = new ArrayList<Part>();
        int changed = 0;
        for (Map.Entry<Long, List<Part>> en : groups.entrySet()) {
            List<Part> tracks = en.getValue();
            Part first = tracks.get(0);
            List<int[]> merged = mergeForReverse(tracks, T);
            int def = defaultValue(first, model, merged);
            /*
             * Integer-frame rounding in Part.update (trunc for ascending values, ceil for
             * descending 2/4/5 tracks, fractional ease curves, ...) is not symmetric. The
             * analytical reversal is kept only when its integer-frame samples really equal
             * the original played backwards; otherwise the sampled step reversal is used.
             */
            int[] fwd = sampleGroup(tracks, T, def);
            int[][] newMoves = null;
            if (merged != null) {
                List<int[]> rev = reverseTrackAnalytical(first.ints[1], merged, T, def);
                if (rev != null && validMoves(rev, T, false)) {
                    Part cand = makePart(first, toArray(rev));
                    int[] got = sampleGroup(java.util.Collections.singletonList(cand), T, def);
                    if (matchesReversed(got, fwd, T))
                        newMoves = cand.moves;
                }
            }
            if (newMoves == null)
                newMoves = reverseSteps(fwd, T);
            if (newMoves == null)
                newMoves = new int[0][];
            out.add(makePart(first, newMoves));
            ++changed;
        }
        for (Part e : empties)
            out.add(e);
        ma.parts = out.toArray(new Part[out.size()]);
        ma.n = ma.parts.length;
        ma.validate();
        return changed;
    }

    /**
     * Expands every loop=-1 track of the maanim in place into a loop=1 track up to targetMax.
     * Other tracks and the extra header columns/names are left intact. Returns the number of
     * loop=-1 tracks converted, 0 when there is none or targetMax is out of range.
     */
    public static int unrollLoopMinus1(MaAnim ma, int targetMax) {
        return unrollLoopMinus1(ma, targetMax, null);
    }

    public static int unrollLoopMinus1(MaAnim ma, int targetMax, MaModel model) {
        if (ma == null || ma.parts == null || ma.n <= 0 || targetMax <= 0
                || targetMax > MAX_UNROLL_FRAMES)
            return 0;
        ma.validate();
        int plen = Math.min(ma.n, ma.parts.length);
        int converted = 0;
        Part[] out = ma.parts.clone();
        for (int i = 0; i < plen; ++i) {
            Part p = ma.parts[i];
            if (p == null || p.ints == null || p.ints.length < 3 || p.ints[2] != -1)
                continue;
            out[i] = unrollPart(p, targetMax, model);
            ++converted;
        }
        if (converted == 0)
            return 0;
        ma.parts = out;
        ma.n = out.length;
        ma.validate();
        return converted;
    }

    private static Part makePart(Part template, int[][] moves) {
        Part np = new Part(template.ints[0], template.ints[1]);
        np.ints = template.ints.clone();
        np.ints[2] = 1;
        np.name = template.name;
        np.moves = moves;
        np.n = moves.length;
        np.validate();
        return np;
    }

    /** Number of tracks currently using loop=-1. */
    public static int countLoopMinus1(MaAnim ma) {
        if (ma == null || ma.parts == null)
            return 0;
        int c = 0;
        int lim = Math.min(ma.n, ma.parts.length);
        for (int i = 0; i < lim; ++i)
            if (ma.parts[i] != null && ma.parts[i].ints != null && ma.parts[i].ints.length > 2
                    && ma.parts[i].ints[2] == -1)
                ++c;
        return c;
    }

    /**
     * Converts an effective frame (what the keyframe table, timeline and dragFrame use:
     * moves[r][0] - part.off) to the raw frame stored in Part.moves.
     */
    public static int rawFrameFor(Part p, int effFrame) {
        return effFrame + (p == null ? 0 : p.off);
    }

    /**
     * Number of finite-loop tracks (loop != -1) in the supplied part rows (all tracks when
     * partRows is null or empty).
     */
    public static int countFiniteLoops(MaAnim ma, int[] partRows) {
        if (ma == null || ma.parts == null)
            return 0;
        int plen = Math.min(ma.n, ma.parts.length);
        boolean[] target = new boolean[plen];
        if (partRows == null || partRows.length == 0) {
            for (int i = 0; i < plen; ++i)
                target[i] = true;
        } else {
            for (int r : partRows)
                if (r >= 0 && r < plen)
                    target[r] = true;
        }
        int c = 0;
        for (int i = 0; i < plen; ++i) {
            Part p = ma.parts[i];
            if (target[i] && p != null && p.ints != null && p.ints.length > 2 && p.ints[2] != -1)
                ++c;
        }
        return c;
    }

    /**
     * Converts finite-loop tracks (loop != -1) to loop=-1 as full-length cycles that all share
     * the same period. When partRows is null/empty every finite track of the animation is
     * converted; otherwise only the listed part rows. The common end frame E is the current
     * animation length ({@code ma.max} after validate). Every converted track covers effective
     * frames 0..E and ends with a key at E, so its loop=-1 period is E instead of its own
     * possibly shorter or longer key span; parts with different key counts therefore stay in
     * sync from the second cycle onward. Playback over 0..E-1 is kept identical to the original
     * finite playback and repeated cycles are never folded or shortened.
     * <p>
     * Normal loop=1 or loop=0 tracks starting at effective 0 with off=0 and strictly increasing
     * keys keep their keys/easing unchanged: tracks already ending at E only change loop, shorter
     * ones get a terminal key at E holding the last value. (loop=0 and loop=1 behave identically
     * in MaAnim.update for a finite track: no repeat, hold after the last key, same getMax.)
     * Everything else (loop&gt;1, off!=0, first key after 0, negative loops other than -1,
     * duplicate/unsorted keys, or a mod&gt;1 ease=3 tail that an appended key
     * would change) is baked into step keys from effective 0 through E with off normalized to 0,
     * sampled frame by frame from the original finite MaAnim.update/Part.update playback
     * (rawValueAt's mapping and interpolation rules). Tracks already at loop=-1 and tracks
     * outside the selected rows are untouched; header columns/names are preserved. Returns the
     * number of converted tracks, so a second call on the converted tracks is a no-op.
     */
    public static int collapseLoopsToMinus1(MaAnim ma, int[] partRows, MaModel model) {
        if (ma == null || ma.parts == null || ma.n <= 0)
            return 0;
        ma.validate();
        int plen = Math.min(ma.n, ma.parts.length);
        boolean[] target = new boolean[plen];
        if (partRows == null || partRows.length == 0) {
            for (int i = 0; i < plen; ++i)
                target[i] = true;
        } else {
            for (int r : partRows)
                if (r >= 0 && r < plen)
                    target[r] = true;
        }
        final int end = ma.max;
        Part[] out = ma.parts.clone();
        int converted = 0;
        for (int i = 0; i < plen; ++i) {
            Part p = ma.parts[i];
            if (!target[i] || p == null || p.ints == null || p.ints.length < 3 || p.ints[2] == -1)
                continue;
            Part np = toFullLengthLoop(p, end, model);
            if (np == null)
                continue;
            out[i] = np;
            ++converted;
        }
        if (converted == 0)
            return 0;
        ma.parts = out;
        ma.n = out.length;
        ma.validate();
        return converted;
    }

    /**
     * Converts one finite track into a loop=-1 track covering effective frames 0..E whose last
     * key sits at E. For loop=-1 Part.validate normalizes the first raw key to 0, so the played
     * period (Part.max) is lastKey - firstKey; a key at effective 0 is therefore required, not
     * just an end pin at E, or the track would loop with a shorter period than the animation.
     */
    private static Part toFullLengthLoop(Part p, int end, MaModel model) {
        int lim = p.moves == null ? 0 : Math.min(p.n, p.moves.length);
        if (lim <= 0) {
            /* An empty finite track has no playback to pad; flipping its loop changes nothing. */
            Part np = p.clone();
            np.ints[2] = -1;
            np.validate();
            return np;
        }
        int firstEff = p.moves[0] == null ? Integer.MIN_VALUE : p.moves[0][0] - p.off;
        int lastEff = p.moves[lim - 1] == null ? Integer.MIN_VALUE : p.moves[lim - 1][0] - p.off;
        /* loop=0 and loop=1 are both one-shot finite tracks here: MaAnim.update skips the repeat
         * block for loop<=0 and maps frames identically to loop=1 within 0..E, holding after the
         * last key. They can share the keep-keys/easing fast path. */
        if ((p.ints[2] == 1 || p.ints[2] == 0) && p.off == 0 && firstEff == 0 && lim == p.n && lastEff <= end
                && strictlyIncreasing(p, lim) && canPadTail(p, lim, end))
            return padFiniteTrack(p, end);
        return bakeFullCycle(p, end, model);
    }

    private static boolean strictlyIncreasing(Part p, int lim) {
        int prev = Integer.MIN_VALUE;
        for (int i = 0; i < lim; ++i) {
            int[] m = p.moves[i];
            if (m == null || m.length < 4 || m[0] <= prev)
                return false;
            prev = m[0];
        }
        return true;
    }

    /**
     * Whether appending keys at the end is invisible to frames before E. A last key with ease=3
     * participates in Part.ease3's interpolation chain; adding a key extends that chain and
     * changes earlier frames, so such tracks are baked instead. For mod 0/1 and the discrete
     * flips 13/14 Part.update never calls ease3 and the last value is simply held.
     */
    private static boolean canPadTail(Part p, int lim, int end) {
        int lastEff = p.moves[lim - 1][0] - p.off;
        if (lastEff >= end)
            return true;
        int mod = p.ints[1];
        int ease = p.moves[lim - 1][2];
        return ease != 3 || mod <= 1 || mod == 13 || mod == 14;
    }

    /**
     * Fast path: keep every original key/ease and pin the cycle end at E. Tracks already ending
     * at E only flip loop. mod=1 (part id) applies only on exact key frames, so its hold tail is
     * filled with keys holding the last value (this keeps rawValueAt's hold identical as well).
     */
    private static Part padFiniteTrack(Part p, int end) {
        int lim = p.n;
        int lastEff = p.moves[lim - 1][0] - p.off;
        Part np = p.clone();
        np.off = 0;
        if (lastEff < end) {
            int value = p.moves[lim - 1][1];
            if (p.ints[1] == 1) {
                int add = end - lastEff;
                int[][] moves = new int[lim + add][];
                for (int i = 0; i < lim; ++i)
                    moves[i] = np.moves[i];
                for (int f = lastEff + 1; f <= end; ++f)
                    moves[lim + (f - lastEff - 1)] = new int[]{f, value, 0, 0};
                np.moves = moves;
                np.n = moves.length;
            } else {
                int[][] moves = new int[lim + 1][];
                for (int i = 0; i < lim; ++i)
                    moves[i] = np.moves[i];
                /* Between the old last key and E both endpoints hold the same value, so the old
                 * last key's easing keeps the hold constant; the appended key is the end pin. */
                moves[lim] = new int[]{end, value, 0, 0};
                np.moves = moves;
                np.n = moves.length;
            }
        }
        np.ints[2] = -1;
        np.validate();
        return np;
    }

    /**
     * Bake path: sample the original finite playback at effective frames 0..E, then emit step
     * keys (ease=1, param=0) at every value change, a key at 0 (period start) and a key at E
     * (period end). The sampler mirrors MaAnim.update (rotate=true) + Part.update, so loop&gt;1
     * repeats, off!=0 phase and loop=0/negative-loop holds are reproduced exactly. mod=1 keeps
     * its stateful hold because it only alters on key frames.
     */
    private static Part bakeFullCycle(Part p, int end, MaModel model) {
        int loop = p.ints[2];
        int mod = p.ints[1];
        int smax = p.max;
        int fir = p.fir;
        int lmax = smax - fir;
        long mf = (long) end + 1L;
        int state = untouchedRawValue(p, model);
        /* mod=1 (part id) only alters on exact key frames; rawValueAt reports the default in
         * gaps and the last value after the final key. Mirror those key frames and the hold
         * tail with explicit step keys so both Part.update and rawValueAt stay identical. */
        int lastKeyEff = Integer.MAX_VALUE;
        java.util.HashSet<Integer> keyFrames = null;
        if (mod == 1 && p.moves != null) {
            int lim = Math.min(p.n, p.moves.length);
            keyFrames = new java.util.HashSet<Integer>();
            for (int k = 0; k < lim; ++k) {
                if (p.moves[k] == null)
                    continue;
                int ef = p.moves[k][0] - p.off;
                if (ef >= 0 && ef <= end)
                    keyFrames.add(Integer.valueOf(ef));
            }
            if (lim > 0 && p.moves[lim - 1] != null)
                lastKeyEff = p.moves[lim - 1][0] - p.off;
        }
        List<int[]> keys = new ArrayList<int[]>();
        int prev = 0;
        boolean[] applied = new boolean[1];
        for (int f = 0; f <= end; ++f) {
            int ff = (int) (f % mf);
            int frame = (int) (((long) ff + p.off) % mf);
            boolean held = false;
            if (loop > 0 && lmax != 0) {
                long limit = (long) fir + (long) loop * lmax;
                if (frame > limit) {
                    state = lastValue(p, state);
                    held = true;
                } else if (frame > fir) {
                    frame = frame < limit ? fir + (int) ((frame - fir) % lmax) : smax;
                }
            }
            if (!held) {
                applied[0] = false;
                state = applyPartAtFrame(p, frame, state, applied);
            }
            if (f == 0 || state != prev || mod == 1 && (f > lastKeyEff || keyFrames.contains(Integer.valueOf(f)))) {
                keys.add(new int[]{f, state, 1, 0});
                prev = state;
            }
        }
        if (keys.get(keys.size() - 1)[0] != end)
            keys.add(new int[]{end, state, 1, 0});
        Part np = p.clone();
        np.off = 0;
        np.moves = toArray(keys);
        np.n = np.moves.length;
        np.ints[2] = -1;
        np.validate();
        return np;
    }

    /**
     * Raw value that leaves the part in its untouched default state before a track's first key
     * applies. Absolute modifiers (parent/id/image/z) use the model part header; relative
     * modifiers use the model global scale/opacity defaults like defaultRawValue. With no model
     * this equals defaultRawValue, so rawValueAt comparisons stay consistent.
     */
    private static int untouchedRawValue(Part p, MaModel model) {
        int mod = p.ints == null || p.ints.length < 2 ? 0 : p.ints[1];
        if (model != null && model.parts != null && p.ints != null && p.ints.length > 0) {
            int id = p.ints[0];
            if (id >= 0 && id < model.parts.length && model.parts[id] != null) {
                int[] a = model.parts[id];
                switch (mod) {
                    case 0:
                        return a.length > 0 && a[0] >= 0 ? a[0] : 0;
                    case 1:
                        return a.length > 1 ? a[1] : 0;
                    case 2:
                        return a.length > 2 ? a[2] : 0;
                    case 3:
                        return a.length > 3 ? a[3] : 0;
                    default:
                        break;
                }
            }
        }
        return (int) defaultRawValue(mod, model);
    }

    /**
     * Raw modifier value of a track at an effective global frame. Replicates the wrap/repeat
     * mapping of MaAnim.update (rotate=true, as used by EAnimD.setTime/update in the editors) and
     * the interpolation/rounding of Part.update. Returns the value that belongs in a keyframe,
     * never the final EPart value (base angle/position/scale and the model global scale are not
     * applied here). Falls back to the model default before the first key of a track.
     */
    public static float rawValueAt(MaAnim ma, Part p, float effFrame, MaModel model) {
        if (p == null || p.ints == null || p.ints.length < 2)
            return 0.0f;
        int mod = p.ints[1];
        int lim = p.moves == null ? 0 : Math.min(p.n, p.moves.length);
        if (lim <= 0 || p.moves[0] == null)
            return defaultRawValue(mod, model);
        int loop = p.ints.length > 2 ? p.ints[2] : 1;
        int smax = p.max;
        int fir = p.fir;
        int lmax = smax - fir;
        int mf = loop == -1 ? smax : (ma == null ? smax + 1 : ma.max + 1);
        float frame = mf == 0 ? 0.0f : (effFrame + (float)p.off) % (float)mf;
        if (loop > 0 && lmax != 0) {
            if (frame > (float)(fir + loop * lmax))
                return lastValue(p, lim, mod, model);
            if (frame > (float)fir) {
                frame = frame < (float)(fir + loop * lmax)
                        ? (float)fir + (frame - (float)fir) % (float)lmax
                        : (float)smax;
            }
        }
        if (frame < (float)p.moves[0][0])
            return defaultRawValue(mod, model);
        for (int i = 0; i < lim; ++i) {
            int[] mv = p.moves[i];
            if (mv == null)
                continue;
            if (frame == (float)mv[0])
                return mv[1];
            if (i < lim - 1 && p.moves[i + 1] != null
                    && frame > (float)mv[0] && frame < (float)p.moves[i + 1][0]) {
                if (mod > 1)
                    return interpolateAt(p, i, frame);
                if (mod == 0)
                    return mv[1];
                break;
            }
        }
        int[] last = p.moves[lim - 1];
        if (last != null && frame > (float)last[0])
            return last[1];
        return defaultRawValue(mod, model);
    }

    private static float lastValue(Part p, int lim, int mod, MaModel model) {
        int[] last = p.moves[lim - 1];
        return last == null ? defaultRawValue(mod, model) : last[1];
    }

    /** Raw value that reproduces the untouched EPart default pose when no key applies. */
    private static float defaultRawValue(int mod, MaModel model) {
        if (mod == 8 || mod == 9 || mod == 10 || mod == 53) {
            if (model != null && model.ints != null && model.ints.length > 0 && model.ints[0] != 0)
                return model.ints[0];
            return 1000.0f;
        }
        if (mod == 12) {
            if (model != null && model.ints != null && model.ints.length > 2 && model.ints[2] != 0)
                return model.ints[2];
            return 1000.0f;
        }
        return 0.0f;
    }

    /**
     * Same arithmetic as Part.update for an interpolated frame (float frame included), with the
     * final cast to int done exactly like Part.update.
     */
    private static float interpolateAt(Part p, int i, float frame) {
        int[] a = p.moves[i];
        int[] b = p.moves[i + 1];
        int mod = p.ints[1];
        int f0 = a[0], v0 = a[1], f1 = b[0], v1 = b[1];
        float realFrame = frame;
        if (f1 - f0 == 1)
            realFrame = (int)frame;
        float raw = (realFrame - (float)f0) / (float)(f1 - f0);
        int et = a[2];
        int param = a[3];
        float ti;
        if (mod == 13 || mod == 14) {
            ti = 0.0f;
        } else if (et == 1) {
            if (param == 0)
                ti = 0.0f;
            else
                ti = (float)(Math.floor((double)raw * (double)param) / (double)param);
        } else if (et == 0) {
            ti = raw;
        } else if (et == 2) {
            ti = raw;
            float power = param != 0 ? (float)param : 1.0f;
            float clamp = Math.min(1.0f, Math.max(0.0f, ti));
            float factor = power >= 0.0f
                    ? (float)(1.0 - Math.sqrt(1.0 - Math.pow(clamp, power)))
                    : (float)Math.sqrt(1.0 - Math.pow(1.0 - (double)clamp, -power));
            if (!Float.isNaN(factor))
                ti = factor;
        } else if (et == 3) {
            return ease3(p, i, realFrame);
        } else if (et == 4) {
            ti = raw;
            if (param > 0)
                ti = (float)(1.0 - Math.cos((double)ti * Math.PI / 2.0));
            else if (param < 0)
                ti = (float)Math.sin((double)ti * Math.PI / 2.0);
            else
                ti = (float)((1.0 - Math.cos((double)ti * Math.PI)) / 2.0);
        } else {
            ti = 1.0f;
        }
        if ((mod == 2 || mod == 4 || mod == 5) && v1 < v0)
            return (float)Math.ceil((float)(v1 - v0) * ti + (float)v0);
        return (float)(v0 + (int)((float)(v1 - v0) * ti));
    }

    // ------------------------------------------------------------------ reverse: merge/analytic

    private static long key(Part p) {
        return ((long) p.ints[0] << 32) | (p.ints[1] & 0xffffffffL);
    }

    private static boolean discrete(int mod) {
        return mod == 0 || mod == 1 || mod == 13 || mod == 14;
    }

    private static boolean analyticEase(int mod, int ease, int param) {
        if (discrete(mod))
            return true;
        if (ease == 0 || ease == 2 || ease == 3 || ease == 4)
            return true;
        return ease == 1 && param == 0;
    }

    /** Combines sequential non-looping tracks of one (part, modifier) into effective keyframes. */
    private static List<int[]> mergeForReverse(List<Part> tracks, int T) {
        List<int[]> merged = new ArrayList<int[]>();
        for (Part p : tracks) {
            int loop = p.ints[2];
            if (loop != 0 && loop != 1)
                return null;
            int lim = p.moves == null ? 0 : Math.min(p.n, p.moves.length);
            if (lim <= 0)
                continue;
            List<int[]> tm = new ArrayList<int[]>(lim);
            int prev = Integer.MIN_VALUE;
            for (int r = 0; r < lim; ++r) {
                int[] mv = p.moves[r];
                if (mv == null)
                    return null;
                int f = mv[0] - p.off;
                if (f <= prev || f < 0 || f > T)
                    return null;
                if (!analyticEase(p.ints[1], mv[2], mv[3]))
                    return null;
                tm.add(new int[]{f, mv[1], mv[2], mv[3]});
                prev = f;
            }
            if (merged.isEmpty()) {
                merged.addAll(tm);
                continue;
            }
            int[] last = merged.get(merged.size() - 1);
            int f0 = tm.get(0)[0];
            if (f0 > last[0]) {
                last[2] = 1;
                last[3] = 0;
                merged.addAll(tm);
            } else if (f0 == last[0]) {
                merged.set(merged.size() - 1, tm.get(0));
                for (int r = 1; r < tm.size(); ++r)
                    merged.add(tm.get(r));
            } else {
                return null;
            }
        }
        for (int i = 1; i < merged.size(); ++i)
            if (merged.get(i)[0] <= merged.get(i - 1)[0])
                return null;
        return merged.isEmpty() ? null : merged;
    }

    /**
     * HTML 倒放妙妙工具's analytical reversal, ported to effective frames. The pre-start
     * resting value is supplied by the model when available (the HTML heuristic is only a
     * fallback); both ends are anchored so Part.validate never introduces an off-set.
     */
    private static List<int[]> reverseTrackAnalytical(int mod, List<int[]> src, int T, int defVal) {
        List<int[]> moves = new ArrayList<int[]>(src.size() + 2);
        for (int[] m : src)
            moves.add(m.clone());
        if (moves.get(0)[0] > 0)
            moves.add(0, new int[]{0, defVal, 1, 0});
        int lastIdx = moves.size() - 1;
        if (moves.get(lastIdx)[0] < T)
            moves.add(new int[]{T, moves.get(lastIdx)[1], 1, 0});
        List<int[]> rev = new ArrayList<int[]>();
        int m = moves.size();
        for (int i = m - 2; i >= 0; --i) {
            int[] a = moves.get(i);
            int[] b = moves.get(i + 1);
            int nfStart = T - b[0];
            int nfEnd = T - a[0];
            boolean isStep = a[2] == 1 || discrete(mod);
            if (isStep) {
                if (nfEnd - nfStart > 1) {
                    pushKf(rev, nfStart, b[1], 1, 0);
                    pushKf(rev, nfStart + 1, a[1], 1, 0);
                } else {
                    pushKf(rev, nfStart, b[1], 1, 0);
                }
            } else {
                int e = a[2];
                int p = (e == 2 || e == 4) ? -a[3] : a[3];
                pushKf(rev, nfStart, b[1], e, p);
            }
        }
        pushKf(rev, T - moves.get(0)[0], moves.get(0)[1], 0, 0);
        return rev;
    }

    private static void pushKf(List<int[]> list, int f, int v, int e, int p) {
        if (!list.isEmpty()) {
            int[] last = list.get(list.size() - 1);
            if (last[0] == f && last[1] == v) {
                last[2] = e;
                last[3] = p;
                return;
            }
        }
        list.add(new int[]{f, v, e, p});
    }

    private static int[][] toArray(List<int[]> list) {
        return list.toArray(new int[list.size()][]);
    }

    private static boolean validMoves(List<int[]> moves, int T, boolean allowEmpty) {
        if (moves == null || moves.isEmpty())
            return allowEmpty;
        int prev = Integer.MIN_VALUE;
        for (int[] m : moves) {
            if (m == null || m[0] < 0 || m[0] > T)
                return false;
            if (m[0] < prev)
                return false;
            prev = m[0];
        }
        return true;
    }

    // ------------------------------------------------------------------ reverse: fallback sampling

    private static int[] sampleGroup(List<Part> tracks, int T, int def) {
        int[] fwd = new int[T + 1];
        int state = def;
        for (int f = 0; f <= T; ++f) {
            /*
             * Normal animation playback keeps the EPart state between ticks (EAnimD.update).
             * Frame 0 starts with the reset/setup pass, exactly like EAnimD.setTime(0).
             */
            if (f == 0)
                state = applyGroup(tracks, 0, false, T, state);
            state = applyGroup(tracks, f, true, T, state);
            fwd[f] = state;
        }
        return fwd;
    }

    private static boolean matchesReversed(int[] got, int[] fwd, int T) {
        for (int f = 0; f <= T; ++f)
            if (got[f] != fwd[T - f])
                return false;
        return true;
    }

    private static int[][] reverseSteps(int[] fwd, int T) {
        List<int[]> rev = new ArrayList<int[]>();
        rev.add(new int[]{0, fwd[T], 1, 0});
        for (int f = 1; f <= T; ++f) {
            int v = fwd[T - f];
            if (v != rev.get(rev.size() - 1)[1])
                rev.add(new int[]{f, v, 1, 0});
        }
        if (rev.get(rev.size() - 1)[0] != T)
            rev.add(new int[]{T, rev.get(rev.size() - 1)[1], 1, 0});
        return toArray(rev);
    }

    /** Applies all tracks of one target group in MaAnim.update/Part.update order. */
    private static int applyGroup(List<Part> tracks, int globalF, boolean rotate, int T, int state) {
        int f = globalF;
        if (rotate)
            f %= T + 1;
        for (Part p : tracks) {
            if (p == null || p.moves == null || p.n <= 0)
                continue;
            int loop = p.ints[2];
            int smax = p.max;
            int fir = p.fir;
            int lmax = smax - fir;
            boolean prot = rotate || loop == -1;
            int frame;
            if (prot) {
                int mf = loop == -1 ? smax : T + 1;
                frame = mf == 0 ? 0 : (f + p.off) % mf;
            } else {
                frame = f + p.off;
            }
            boolean skip = false;
            if (loop > 0 && lmax != 0) {
                if (frame > fir + loop * lmax) {
                    state = lastValue(p, state);
                    skip = true;
                } else if (frame > fir) {
                    frame = frame < fir + loop * lmax ? fir + (frame - fir) % lmax : smax;
                }
            }
            if (!skip)
                state = applyPartAtFrame(p, frame, state, null);
        }
        return state;
    }

    private static int lastValue(Part p, int fallback) {
        int lim = p.moves == null ? 0 : Math.min(p.n, p.moves.length);
        return lim > 0 ? p.moves[lim - 1][1] : fallback;
    }

    /**
     * Scalar equivalent of Part.update(frame, EPart[]) for one (part, modifier): returns the
     * value last assigned to that modifier. If applied is non-null, applied[0] reports whether
     * an assignment happened at this frame.
     */
    private static int applyPartAtFrame(Part p, int frame, int state, boolean[] applied) {
        int lim = p.moves == null ? 0 : Math.min(p.n, p.moves.length);
        if (lim <= 0)
            return state;
        int mod = p.ints[1];
        int val = state;
        boolean set = false;
        for (int i = 0; i < lim; ++i) {
            int[] mv = p.moves[i];
            if (mv == null)
                continue;
            if (frame == mv[0]) {
                val = mv[1];
                set = true;
            } else if (i < lim - 1 && p.moves[i + 1] != null
                    && frame > mv[0] && frame < p.moves[i + 1][0]) {
                if (mod > 1) {
                    val = interpolate(p, i, frame);
                    set = true;
                    break;
                }
                if (mod == 0) {
                    val = mv[1];
                    set = true;
                }
            }
        }
        if (p.moves[lim - 1] != null && frame > p.moves[lim - 1][0]) {
            val = p.moves[lim - 1][1];
            set = true;
        }
        if (set) {
            if (applied != null)
                applied[0] = true;
            return val;
        }
        return state;
    }

    /** Exact Part.update interpolation for an interior integer frame. */
    private static int interpolate(Part p, int i, int frame) {
        int[] a = p.moves[i];
        int[] b = p.moves[i + 1];
        int mod = p.ints[1];
        int f0 = a[0], v0 = a[1], f1 = b[0], v1 = b[1];
        float realFrame = frame;
        if (f1 - f0 == 1)
            realFrame = (int) realFrame;
        float raw = (realFrame - (float) f0) / (float) (f1 - f0);
        int et = a[2];
        int param = a[3];
        float ti;
        if (mod == 13 || mod == 14) {
            ti = 0.0f;
        } else if (et == 1) {
            if (param == 0)
                ti = 0.0f;
            else
                ti = (float) (Math.floor((double) raw * (double) param) / (double) param);
        } else if (et == 0) {
            ti = raw;
        } else if (et == 2) {
            ti = raw;
            float power = param != 0 ? (float) param : 1.0f;
            float clamp = Math.min(1.0f, Math.max(0.0f, ti));
            float factor = power >= 0.0f
                    ? (float) (1.0 - Math.sqrt(1.0 - Math.pow(clamp, power)))
                    : (float) Math.sqrt(1.0 - Math.pow(1.0 - (double) clamp, -power));
            if (!Float.isNaN(factor))
                ti = factor;
        } else if (et == 3) {
            return ease3(p, i, realFrame);
        } else if (et == 4) {
            ti = raw;
            if (param > 0)
                ti = (float) (1.0 - Math.cos((double) ti * Math.PI / 2.0));
            else if (param < 0)
                ti = (float) Math.sin((double) ti * Math.PI / 2.0);
            else
                ti = (float) ((1.0 - Math.cos((double) ti * Math.PI)) / 2.0);
        } else {
            /* This BCU's Part.update treats every unsupported ease code (5, 7, ...) as ti=1. */
            ti = 1.0f;
        }
        if ((mod == 2 || mod == 4 || mod == 5) && v1 < v0)
            return (int) Math.ceil((float) (v1 - v0) * ti + (float) v0);
        return v0 + (int) ((float) (v1 - v0) * ti);
    }

    private static int ease3(Part p, int i, float frame) {
        int lim = Math.min(p.n, p.moves.length);
        int low = i;
        int high = i;
        int j = i - 1;
        while (j >= 0) {
            if (p.moves[j] == null || p.moves[j][2] != 3)
                break;
            low = j--;
        }
        j = i + 1;
        while (j < lim) {
            high = j;
            if (p.moves[high][2] != 3)
                break;
            ++j;
        }
        double sum = 0.0;
        for (int j2 = low; j2 <= high; ++j2) {
            if (p.moves[j2] == null)
                continue;
            double val = (double) p.moves[j2][1] * 4096.0;
            for (int k = low; k <= high; ++k) {
                if (j2 != k && p.moves[k] != null)
                    val *= (double) (frame - (float) p.moves[k][0])
                            / (double) (p.moves[j2][0] - p.moves[k][0]);
            }
            sum += val;
        }
        return (int) (sum / 4096.0);
    }

    /**
     * Raw modifier value that leaves the model part in its untouched/default state. Used at
     * reversed endpoints before the first original key. Falls back to the HTML tool's mod-type
     * heuristic when no model is available.
     */
    private static int defaultValue(Part first, MaModel model, List<int[]> merged) {
        int mod = first == null ? 0 : first.ints[1];
        if (first != null && model != null && model.parts != null && model.ints != null
                && first.ints[0] >= 0 && first.ints[0] < model.parts.length) {
            int[] a = model.parts[first.ints[0]];
            if (a != null) {
                switch (mod) {
                    case 0:
                        return a.length > 0 && a[0] >= 0 ? a[0] : 0;
                    case 1:
                        return a.length > 1 ? a[1] : 0;
                    case 2:
                        return a.length > 2 ? a[2] : 0;
                    case 3:
                        return a.length > 3 ? a[3] : 0;
                    case 4:
                    case 5:
                    case 6:
                    case 7:
                    case 11:
                    case 13:
                    case 14:
                    case 50:
                    case 51:
                    case 52:
                    case 54:
                        return 0;
                    case 8:
                    case 9:
                    case 10:
                    case 53:
                        return model.ints.length > 0 && model.ints[0] != 0 ? model.ints[0] : 1000;
                    case 12:
                        return model.ints.length > 2 && model.ints[2] != 0 ? model.ints[2] : 1000;
                    default:
                        break;
                }
            }
        }
        if (merged != null && !merged.isEmpty()) {
            int firstVal = merged.get(0)[1];
            int lastVal = merged.get(merged.size() - 1)[1];
            if (mod == 4 || mod == 5 || mod == 6 || mod == 7 || mod == 11 || mod == 13 || mod == 14
                    || mod == 50 || mod == 51 || mod == 52)
                return 0;
            if (merged.size() == 1) {
                if (mod == 8 || mod == 9 || mod == 10 || mod == 12)
                    return firstVal == 0 ? 1000 : 0;
                if (mod == 1)
                    return firstVal < 0 ? 0 : -1;
                return 0;
            }
            return lastVal;
        }
        /* no merged list (fallback path): try the single/first track's values */
        int lim = first == null || first.moves == null ? 0 : Math.min(first.n, first.moves.length);
        if (lim > 0) {
            int firstVal = first.moves[0][1];
            int lastVal = first.moves[lim - 1][1];
            if (mod == 4 || mod == 5 || mod == 6 || mod == 7 || mod == 11 || mod == 13 || mod == 14
                    || mod == 50 || mod == 51 || mod == 52)
                return 0;
            if (lim == 1) {
                if (mod == 8 || mod == 9 || mod == 10 || mod == 12)
                    return firstVal == 0 ? 1000 : 0;
                if (mod == 1)
                    return firstVal < 0 ? 0 : -1;
                return 0;
            }
            return lastVal;
        }
        return 0;
    }

    // ------------------------------------------------------------------ unroll loop=-1 -> 1

    private static Part unrollPart(Part p, int targetMax, MaModel model) {
        Part np = new Part(p.ints[0], p.ints[1]);
        np.ints = p.ints.clone();
        np.ints[2] = 1;
        np.name = p.name;
        int lim = p.moves == null ? 0 : Math.min(p.n, p.moves.length);
        if (lim <= 0) {
            np.moves = new int[0][];
            np.n = 0;
            np.validate();
            return np;
        }
        int[][] moves = null;
        if (p.off == 0 && p.max > 0 && strictlyIncreasingFromZero(p, lim) && supportedUnrollEase(p, lim))
            moves = unrollClean(p, targetMax);
        if (moves == null)
            moves = unrollByBake(p, targetMax, model);
        np.moves = moves;
        np.n = moves.length;
        np.validate();
        return np;
    }

    private static boolean strictlyIncreasingFromZero(Part p, int lim) {
        if (lim <= 0 || p.moves[0] == null || p.moves[0][0] != 0)
            return false;
        int prev = Integer.MIN_VALUE;
        for (int i = 0; i < lim; ++i) {
            int[] m = p.moves[i];
            if (m == null || m[0] <= prev)
                return false;
            prev = m[0];
        }
        return true;
    }

    private static boolean supportedUnrollEase(Part p, int lim) {
        for (int i = 0; i < lim; ++i) {
            int e = p.moves[i][2];
            if (e < 0 || e > 4)
                return false;
        }
        return true;
    }

    /**
     * Port of the HTML Loop -1 -> 1 cycle expansion for clean tracks that start at frame 0
     * (Part.off == 0). Handles ease=3 cycle barriers/baking, sawtooth wraps, truncated final
     * cycles and 1-key tracks. Non-zero Part.off and irregular key lists use unrollByBake().
     */
    private static int[][] unrollClean(Part p, int targetMax) {
        int lim = Math.min(p.n, p.moves.length);
        int smax = p.max;
        int mod = p.ints[1];
        boolean hasEase3 = false;
        for (int i = 0; i + 1 < lim; ++i)
            if (p.moves[i][2] == 3) {
                hasEase3 = true;
                break;
            }
        int vStart = p.moves[0][1];
        int vEnd = p.moves[lim - 1][1];
        List<int[]> out = new ArrayList<int[]>();

        if (hasEase3 && vEnd != vStart) {
            for (int f = 0; f <= targetMax; ++f)
                out.add(new int[]{f, evalLoop(p, f, 0, null), 0, 0});
            return finishClean(p, targetMax, out);
        }

        int k = 0;
        while (true) {
            int cycleBase = k * smax;
            if (cycleBase > targetMax)
                break;
            if (hasEase3 && cycleBase + smax > targetMax) {
                for (int sf = cycleBase; sf <= targetMax; ++sf) {
                    int v = evalLoop(p, sf, 0, null);
                    if (!out.isEmpty()) {
                        int[] last = out.get(out.size() - 1);
                        if (last[0] == sf && last[1] == v && last[2] != 3) {
                            last[2] = 0;
                            last[3] = 0;
                            continue;
                        }
                    }
                    out.add(new int[]{sf, v, 0, 0});
                }
                break;
            }
            for (int i = 0; i < lim; ++i) {
                int[] src = p.moves[i];
                int kfF = cycleBase + src[0];
                if (kfF < 0)
                    continue;
                if (kfF <= targetMax) {
                    if (i == lim - 1) {
                        if (src[1] != vStart) {
                            int prevF = cycleBase + p.moves[i - 1][0];
                            int prevV = p.moves[i - 1][1];
                            int prevE = p.moves[i - 1][2];
                            int fLast = kfF - 1;
                            int vLast = evalLoop(p, fLast, 0, null);
                            boolean canCompress = prevE == 0 && mod > 1 && mod != 13 && mod != 14;
                            if (canCompress) {
                                for (int sf = prevF + 1; sf < fLast; ++sf) {
                                    if (interpLinear(mod, prevF, prevV, fLast, vLast, sf)
                                            != evalLoop(p, sf, 0, null)) {
                                        canCompress = false;
                                        break;
                                    }
                                }
                            }
                            if (canCompress) {
                                if (fLast > prevF)
                                    out.add(new int[]{fLast, vLast, 1, 0});
                                else if (!out.isEmpty() && out.get(out.size() - 1)[0] == prevF) {
                                    int[] last = out.get(out.size() - 1);
                                    last[2] = 1;
                                    last[3] = 0;
                                }
                            } else {
                                for (int sf = prevF + 1; sf <= fLast; ++sf) {
                                    int eMode = sf == fLast ? 1 : 0;
                                    out.add(new int[]{sf, evalLoop(p, sf, 0, null), eMode, 0});
                                }
                                if (!out.isEmpty() && out.get(out.size() - 1)[0] == fLast) {
                                    int[] last = out.get(out.size() - 1);
                                    last[2] = 1;
                                    last[3] = 0;
                                }
                            }
                            if (kfF == targetMax)
                                out.add(new int[]{targetMax, evalLoop(p, targetMax, 0, null), 1, 0});
                        } else {
                            out.add(new int[]{kfF, src[1], 0, 0});
                        }
                    } else {
                        if (!out.isEmpty()) {
                            int[] last = out.get(out.size() - 1);
                            if (last[0] == kfF && last[1] == src[1]) {
                                if (hasEase3 && k > 0 && i == 0) {
                                    out.add(new int[]{kfF, src[1], src[2], src[3]});
                                } else {
                                    last[2] = src[2];
                                    last[3] = src[3];
                                }
                                continue;
                            }
                        }
                        out.add(new int[]{kfF, src[1], src[2], src[3]});
                    }
                } else {
                    int prevF = cycleBase + p.moves[i - 1][0];
                    if (prevF < targetMax) {
                        int prevV = p.moves[i - 1][1];
                        int prevE = p.moves[i - 1][2];
                        int vAtMax = evalLoop(p, targetMax, 0, null);
                        boolean canCompress = prevE == 0 && mod > 1 && mod != 13 && mod != 14;
                        if (canCompress) {
                            for (int sf = prevF + 1; sf < targetMax; ++sf) {
                                if (interpLinear(mod, prevF, prevV, targetMax, vAtMax, sf)
                                        != evalLoop(p, sf, 0, null)) {
                                    canCompress = false;
                                    break;
                                }
                            }
                        }
                        if (canCompress) {
                            out.add(new int[]{targetMax, vAtMax, 0, 0});
                        } else if ((prevE == 1 && p.moves[i - 1][3] == 0) || mod == 0 || mod == 1
                                || mod == 13 || mod == 14) {
                            out.add(new int[]{targetMax, vAtMax, 1, 0});
                        } else {
                            for (int sf = prevF + 1; sf <= targetMax; ++sf)
                                out.add(new int[]{sf, evalLoop(p, sf, 0, null), 0, 0});
                        }
                    }
                    break;
                }
            }
            ++k;
        }
        return finishClean(p, targetMax, out);
    }

    private static int[][] finishClean(Part p, int targetMax, List<int[]> out) {
        if (out.isEmpty())
            return null;
        for (int i = 1; i < out.size(); ++i)
            if (out.get(i)[0] < out.get(i - 1)[0])
                return null;
        if (out.get(0)[0] < 0 || out.get(out.size() - 1)[0] > targetMax)
            return null;
        if (out.get(out.size() - 1)[0] < targetMax)
            out.add(new int[]{targetMax, evalLoop(p, targetMax, 0, null), 1, 0});
        return toArray(out);
    }

    /** Evaluates a clean loop=-1 track (off=0, sorted keys) at global frame f. */
    private static int evalLoop(Part p, int f, int state, boolean[] applied) {
        int smax = p.max;
        int frame;
        if (smax <= 0)
            frame = 0;
        else
            frame = (f + p.off) % smax;
        return applyPartAtFrame(p, frame, state, applied);
    }

    private static int interpLinear(int mod, int f0, int v0, int f1, int v1, int f) {
        float ti = (float) (f - f0) / (float) (f1 - f0);
        if ((mod == 2 || mod == 4 || mod == 5) && v1 - v0 < 0)
            return (int) Math.ceil((float) (v1 - v0) * ti + (float) v0);
        /* Part.update truncates the delta first and then adds v0; keep that rounding. */
        return v0 + (int) ((float) (v1 - v0) * ti);
    }

    /**
     * Frame-sampled unroll for loop=-1 tracks with non-zero Part.off (negative/positive raw
     * start) or irregular key lists. Uses the actual loop phase (f + off) % p.max, starts at
     * the first frame that really applies, and emits exact step keyframes for 0..targetMax.
     */
    private static int[][] unrollByBake(Part p, int targetMax, MaModel model) {
        int lim = Math.min(p.n, p.moves.length);
        int smax = p.max;
        int state = defaultValue(p, model, null);
        int[] vals = new int[targetMax + 1];
        int firstApplied = -1;
        boolean[] ap = new boolean[1];
        for (int f = 0; f <= targetMax; ++f) {
            int frame;
            if (smax == 0)
                frame = 0;
            else
                frame = (f + p.off) % smax;
            ap[0] = false;
            state = applyPartAtFrame(p, frame, state, ap);
            vals[f] = state;
            if (ap[0] && firstApplied < 0)
                firstApplied = f;
        }
        if (firstApplied < 0)
            return new int[0][];
        List<int[]> out = new ArrayList<int[]>();
        int prev = Integer.MIN_VALUE;
        for (int f = firstApplied; f <= targetMax; ++f) {
            if (f == firstApplied || vals[f] != prev)
                out.add(new int[]{f, vals[f], 1, 0});
            prev = vals[f];
        }
        if (out.get(out.size() - 1)[0] != targetMax)
            out.add(new int[]{targetMax, vals[targetMax], 1, 0});
        return toArray(out);
    }
}
