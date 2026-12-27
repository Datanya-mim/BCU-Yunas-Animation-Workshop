
package page.anim;

import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.util.Arrays;
import java.util.HashSet;

public final class AnimBatchOps {
    private AnimBatchOps() {
    }

    public static int shift(MaAnim ma, int delta) {
        if (ma == null || ma.parts == null)
            return 0;
        if (delta == 0)
            return 0;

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
