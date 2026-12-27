
package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.AnimU;
import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class AnimLint {
    public static final int ERROR = 2;
    public static final int WARN = 1;

    public static final class Issue {
        public final int severity;
        public final int part;
        public final int row;
        public final int frame;
        public final String message;

        public Issue(int severity, int part, int row, int frame, String message) {
            this.severity = severity;
            this.part = part;
            this.row = row;
            this.frame = frame;
            this.message = message;
        }

        public String label() {
            String p = this.part >= 0 ? "P" + this.part : "-";
            String f = this.frame >= 0 ? " @" + this.frame + "f" : "";
            return (this.severity >= ERROR ? "E " : "W ") + p + f + "  " + this.message;
        }

        @Override
        public String toString() {
            return this.label();
        }
    }

    private AnimLint() {
    }

    public static List<Issue> lint(AnimU<?> anim, MaAnim ma) {
        List<Issue> out = new ArrayList<Issue>();
        if (anim == null) {
            out.add(new Issue(ERROR, -1, -1, -1, "沒有動畫資料"));
            return out;
        }
        if (ma == null) {
            out.add(new Issue(ERROR, -1, -1, -1, "沒有 MaAnim 資料"));
            return out;
        }
        if (ma.parts == null || ma.n == 0) {
            out.add(new Issue(ERROR, -1, -1, -1, "動畫沒有任何部件"));
            return out;
        }
        int modelParts = -1;
        int imgParts = -1;
        try {
            if (anim.mamodel != null)
                modelParts = anim.mamodel.n;
        } catch (Throwable t) {
        }
        try {
            if (anim.imgcut != null)
                imgParts = anim.imgcut.n;
        } catch (Throwable t) {
        }
        HashSet<String> seenParts = new HashSet<String>();
        for (int i = 0; i < ma.n; ++i) {
            Part p = ma.parts[i];
            if (p == null) {
                out.add(new Issue(ERROR, i, -1, -1, "部件資料為 null"));
                continue;
            }
            String key = p.ints[0] + ":" + p.ints[1];
            if (!seenParts.add(key)) {
                out.add(new Issue(WARN, i, -1, -1, "部件 " + p.ints[0] + "/" + p.ints[1] + " 重複出現"));
            }
            if (modelParts >= 0 && (p.ints[0] < 0 || p.ints[0] >= modelParts)) {
                out.add(new Issue(ERROR, i, -1, -1, "模型部件索引 " + p.ints[0] + " 超出範圍 (0.." + (modelParts - 1) + ")"));
            }
            if (p.n == 0 || p.moves == null || p.moves.length == 0) {
                out.add(new Issue(WARN, i, -1, -1, "沒有任何關鍵影格（部件可能不會有動作）"));
                continue;
            }
            int lim = Math.min(p.n, p.moves.length);
            HashSet<Integer> seenFrames = new HashSet<Integer>();
            int prevRaw = Integer.MIN_VALUE;
            for (int r = 0; r < lim; ++r) {
                int[] mv = p.moves[r];
                if (mv == null || mv.length < 4) {
                    out.add(new Issue(ERROR, i, r, -1, "關鍵影格資料不完整"));
                    continue;
                }
                int eff = mv[0] - p.off;
                if (eff < 0) {
                    out.add(new Issue(ERROR, i, r, eff, "關鍵影格幀數小於 0"));
                }
                if (!seenFrames.add(eff)) {
                    out.add(new Issue(WARN, i, r, eff, "同一部件在同一幀有多個關鍵影格"));
                }
                if (r > 0 && mv[0] < prevRaw) {
                    out.add(new Issue(WARN, i, r, eff, "關鍵影格未依幀數排序（第 " + (r + 1) + " 列）"));
                }
                prevRaw = mv[0];
                if (p.ints[1] == 2 && imgParts >= 0 && (mv[1] < 0 || mv[1] >= imgParts)) {
                    out.add(new Issue(ERROR, i, r, eff, "圖片索引 " + mv[1] + " 超出範圍 (0.." + (imgParts - 1) + ")"));
                }
            }
            if (p.ints[2] > 0 && lim >= 2) {
                int[] first = p.moves[0];
                int[] last = p.moves[lim - 1];
                if (first != null && last != null && first[1] != last[1]) {
                    out.add(new Issue(WARN, i, lim - 1, last[0] - p.off,
                            "循環部件首尾數值不同 (" + first[1] + " → " + last[1] + ")"));
                }
            }
        }

        return out;
    }

    public static List<Issue> lint(AnimCE anim, MaAnim ma) {
        return lint((AnimU<?>) anim, ma);
    }

    public static String summary(List<Issue> issues) {
        if (issues == null || issues.isEmpty())
            return "語意檢查通過（沒有發現問題）";
        int err = 0;
        for (Issue it : issues)
            if (it.severity >= ERROR)
                ++err;
        return "語意檢查：" + issues.size() + " 個問題（" + err + " 錯誤）";
    }

    public static String report(List<Issue> issues) {
        if (issues == null || issues.isEmpty())
            return "語意檢查通過（沒有發現問題）";
        StringBuilder sb = new StringBuilder(summary(issues)).append('\n');
        for (Issue it : issues)
            sb.append(it.label()).append('\n');
        return sb.toString();
    }
}
