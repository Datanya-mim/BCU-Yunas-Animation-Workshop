/*
 * BCU University fork - whole-track time operations used by the batch animation tools.
 *
 * These helpers only rewrite keyframe frame numbers in an existing MaAnim track (the animation
 * data format is untouched). They return the number of parts changed, 0 when there was nothing
 * to do, or -1 when the operation was skipped because it would produce invalid/overlapping
 * keyframes. Callers are responsible for AnimCE.unSave() and refreshing the editor.
 */
package page.anim;

import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.util.Arrays;
import java.util.HashSet;

public final class AnimBatchOps {
    private AnimBatchOps() {
    }

    /**
     * Shifts every keyframe of every part by delta frames. For a positive delta, a part that starts
     * at frame 0 keeps a startup key at 0 (same rule as the single-animation shift button), so the
     * initial pose is held before the shifted motion begins. A negative delta that would move any
     * key below frame 0 is rejected (-1) rather than silently clamping the timing.
     */
    public static int shift(MaAnim ma, int delta) {
        if (ma == null || ma.parts == null)
            return 0;
        if (delta == 0)
            return 0;
        /* keep frame arithmetic inside int and reject absurd user input (e.g. 2147483647) */
        if (delta > 1000000 || delta < -1000000)
            return -1;
        if (delta < 0) {
            for (int i = 0; i < ma.n; ++i) {
                Part p = ma.parts[i];
                if (p == null || p.moves == null)
                    continue;
                for (int r = 0; r < p.n && r < p.moves.length; ++r) {
                    if (p.moves[r] == null)
                        continue;
                    int eff = p.moves[r][0] - p.off;
                    if (eff + delta < 0)
                        return -1;
                }
            }
        }
        int changed = 0;
        for (int i = 0; i < ma.n; ++i) {
            Part p = ma.parts[i];
            if (p == null || p.moves == null)
                continue;
            if (p.n <= 0) {
                continue;
            }
            int lim = Math.min(p.n, p.moves.length);
            int firstEff = p.moves[0][0] - p.off;
            if (delta > 0 && firstEff == 0) {
                int[][] nm = new int[lim + 1][];
                nm[0] = p.moves[0].clone();
                nm[0][0] = 0 + p.off;
                for (int r = 0; r < lim; ++r) {
                    nm[r + 1] = p.moves[r].clone();
                    nm[r + 1][0] += delta;
                }
                p.moves = nm;
                p.n = nm.length;
            } else {
                for (int r = 0; r < lim; ++r)
                    p.moves[r][0] += delta;
            }
            Arrays.sort(p.moves, (a, b) -> Integer.compare(a[0], b[0]));
            p.validate();
            ++changed;
        }
        if (changed > 0)
            ma.validate();
        return changed;
    }

    /**
     * Reverses the whole track in time: every keyframe at effective frame f moves to end - f, where
     * end is the latest effective keyframe in the track. Values/easing stay attached to their keys.
     */
    public static int reverse(MaAnim ma) {
        if (ma == null || ma.parts == null)
            return 0;
        int end = 0;
        for (int i = 0; i < ma.n; ++i) {
            Part p = ma.parts[i];
            if (p == null || p.moves == null)
                continue;
            for (int r = 0; r < p.n && r < p.moves.length; ++r)
                if (p.moves[r] != null)
                    end = Math.max(end, p.moves[r][0] - p.off);
        }
        if (end <= 0)
            return 0;
        int changed = 0;
        for (int i = 0; i < ma.n; ++i) {
            Part p = ma.parts[i];
            if (p == null || p.moves == null || p.n <= 0)
                continue;
            int lim = Math.min(p.n, p.moves.length);
            for (int r = 0; r < lim; ++r) {
                if (p.moves[r] == null)
                    continue;
                int eff = p.moves[r][0] - p.off;
                p.moves[r][0] = (end - eff) + p.off;
            }
            Arrays.sort(p.moves, (a, b) -> Integer.compare(a[0], b[0]));
            p.validate();
            ++changed;
        }
        if (changed > 0)
            ma.validate();
        return changed;
    }

    /**
     * Single-editor batch "Add Start Frames" / "Add to Values". keyRows empty means every key of
     * each selected part; otherwise those row indices are used for every selected part (the
     * behaviour of the keyframe table selection). Returns the number of parts processed.
     */
    public static int addStartFrames(MaAnim ma, int[] partRows, int[] keyRows, int delta) {
        return addKeyColumn(ma, partRows, keyRows, 0, delta);
    }

    public static int addToValues(MaAnim ma, int[] partRows, int[] keyRows, int delta) {
        return addKeyColumn(ma, partRows, keyRows, 1, delta);
    }

    private static int addKeyColumn(MaAnim ma, int[] partRows, int[] keyRows, int col, int delta) {
        if (ma == null || ma.parts == null || partRows == null || delta == 0)
            return 0;
        int changed = 0;
        for (int row : partRows) {
            if (row < 0 || row >= ma.n || row >= ma.parts.length)
                continue;
            Part p = ma.parts[row];
            if (p == null || p.moves == null || p.n <= 0)
                continue;
            if (keyRows == null || keyRows.length == 0) {
                int lim = Math.min(p.n, p.moves.length);
                for (int k = 0; k < lim; ++k)
                    if (p.moves[k] != null && p.moves[k].length > col)
                        p.moves[k][col] += delta;
            } else {
                for (int kr : keyRows) {
                    if (kr >= 0 && kr < p.n && kr < p.moves.length && p.moves[kr] != null
                            && p.moves[kr].length > col)
                        p.moves[kr][col] += delta;
                }
            }
            p.validate();
            ++changed;
        }
        if (changed > 0)
            ma.validate();
        return changed;
    }

    /**
     * R183 "First = Last": copies the first keyframe's value into the last keyframe of every
     * selected part track (all tracks when partRows is null/empty). Only the value column of the
     * last row changes: its frame position, easing, In/Out and the first keyframe stay untouched.
     * Tracks with fewer than two keyframes or with an already matching last value are skipped.
     * Returns the number of tracks whose value changed (0 when there is nothing to do).
     */
    public static int matchLastKeyToFirst(MaAnim ma, int[] partRows) {
        if (ma == null || ma.parts == null || ma.n <= 0)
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
        int changed = 0;
        for (int i = 0; i < plen; ++i) {
            if (!target[i])
                continue;
            Part p = ma.parts[i];
            if (p == null || p.moves == null || p.n < 2)
                continue;
            int lim = Math.min(p.n, p.moves.length);
            if (lim < 2)
                continue;
            int[] first = p.moves[0];
            int[] last = p.moves[lim - 1];
            if (first == null || last == null || first.length < 2 || last.length < 2)
                continue;
            if (last[1] == first[1])
                continue;
            last[1] = first[1];
            ++changed;
        }
        if (changed > 0)
            ma.validate();
        return changed;
    }

    /**
     * Single-editor batch Trim. A positive trim keeps keyframes at or before that raw frame; a
     * negative trim keeps keyframes at or after its absolute value. The startup-key guard and
     * raw-frame rules mirror the animation editor's Trim field.
     */
    public static int trim(MaAnim ma, int[] partRows, int trim) {
        if (ma == null || ma.parts == null || partRows == null || trim == 0)
            return 0;
        int changed = 0;
        for (int row : partRows) {
            if (row < 0 || row >= ma.n || row >= ma.parts.length)
                continue;
            Part p = ma.parts[row];
            if (p == null || p.moves == null)
                continue;
            if (trim > 0) {
                int k = p.n - 1;
                while (k >= 0) {
                    if (k >= p.moves.length) {
                        --k;
                        continue;
                    }
                    if (p.moves[k][0] <= trim || k == 0 && p.moves[0][0] > Math.abs(trim)) {
                        p.n = k + 1;
                        break;
                    }
                    --k;
                }
                if (p.n < p.moves.length)
                    p.moves = (int[][])Arrays.copyOf(p.moves, p.n);
            } else {
                int v = -1;
                int k = 0;
                while (k < p.n && k < p.moves.length) {
                    if (p.moves[k][0] >= Math.abs(trim)
                            || k == p.n - 1 && p.moves[k][0] < Math.abs(trim)) {
                        v = k;
                        break;
                    }
                    ++k;
                }
                if (v > 0) {
                    int[][] moovs = new int[p.moves.length - v][];
                    System.arraycopy(p.moves, v, moovs, 0, moovs.length);
                    p.moves = moovs;
                    p.n = moovs.length;
                }
            }
            p.validate();
            ++changed;
        }
        if (changed > 0)
            ma.validate();
        return changed;
    }

    /**
     * Advanced-editor "Shift parts": shifts only the selected parts. For a positive delta a part
     * whose raw first keyframe is 0 gets a held startup key at 0 first, matching the Shift Parts
     * button. The caller confirms and records undo.
     */
    public static int shiftSelection(MaAnim ma, int[] partRows, int delta) {
        if (ma == null || ma.parts == null || partRows == null || delta == 0)
            return 0;
        int changed = 0;
        for (int row : partRows) {
            if (row < 0 || row >= ma.n || row >= ma.parts.length)
                continue;
            Part p = ma.parts[row];
            if (p == null || p.moves == null)
                continue;
            if (delta > 0 && p.n > 0 && p.moves[0] != null && p.moves[0][0] == 0) {
                int[][] moves = new int[p.n + 1][];
                moves[0] = p.moves[0].clone();
                System.arraycopy(p.moves, 0, moves, 1, p.n);
                p.moves = moves;
                ++p.n;
                int i = 1;
                while (i < p.n) {
                    p.moves[i][0] += delta;
                    ++i;
                }
            } else {
                for (int i = 0; i < p.moves.length; ++i)
                    if (p.moves[i] != null)
                        p.moves[i][0] += delta;
            }
            p.validate();
            ++changed;
        }
        if (changed > 0)
            ma.validate();
        return changed;
    }

    /**
     * Scales all keyframe times by percent (100 = unchanged, 50 = half length, 200 = double).
     * If rounding would create two keys at the same frame in any part, or a negative frame, the
     * entire animation is rejected (-1) so a half-applied timing change is never returned.
     */
    public static int scale(MaAnim ma, int percent) {
        if (ma == null || ma.parts == null || percent <= 0 || percent > 10000)
            return 0;
        if (percent == 100)
            return 0;
        int[][] newFrames = new int[ma.n][];
        for (int i = 0; i < ma.n; ++i) {
            Part p = ma.parts[i];
            if (p == null || p.moves == null)
                continue;
            if (p.n <= 0)
                continue;
            int lim = Math.min(p.n, p.moves.length);
            int[] nf = new int[lim];
            HashSet<Integer> seen = new HashSet<Integer>();
            for (int r = 0; r < lim; ++r) {
                if (p.moves[r] == null)
                    continue;
                int eff = p.moves[r][0] - p.off;
                long ne = Math.round(eff * (double)percent / 100.0);
                if (ne < 0 || ne > 1000000 || !seen.add(Integer.valueOf((int)ne)))
                    return -1;
                nf[r] = (int)ne;
            }
            newFrames[i] = nf;
        }
        int changed = 0;
        for (int i = 0; i < ma.n; ++i) {
            Part p = ma.parts[i];
            if (p == null || p.moves == null || newFrames[i] == null)
                continue;
            int lim = Math.min(p.n, p.moves.length);
            for (int r = 0; r < lim; ++r) {
                if (p.moves[r] == null)
                    continue;
                p.moves[r][0] = newFrames[i][r] + p.off;
            }
            Arrays.sort(p.moves, (a, b) -> Integer.compare(a[0], b[0]));
            p.validate();
            ++changed;
        }
        if (changed > 0)
            ma.validate();
        return changed;
    }
}
