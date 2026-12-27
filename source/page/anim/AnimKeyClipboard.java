
package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class AnimKeyClipboard {

    public static final class Item {
        public final int srcPart;
        public final int unit;
        public final int prop;
        public final int relFrame;
        public final int[] move;

        public Item(int srcPart, int unit, int prop, int relFrame, int[] move) {
            this.srcPart = srcPart;
            this.unit = unit;
            this.prop = prop;
            this.relFrame = relFrame;
            this.move = move;
        }
    }

    private static final int MAX_ITEMS = 20000;
    private static final List<Item> ITEMS = new ArrayList<Item>();
    private static int span = 0;

    private AnimKeyClipboard() {
    }

    public static synchronized boolean isEmpty() {
        return ITEMS.isEmpty();
    }

    public static synchronized int size() {
        return ITEMS.size();
    }

    public static synchronized int span() {
        return span;
    }

    public static synchronized void clear() {
        ITEMS.clear();
        span = 0;
    }

    public static synchronized List<Item> snapshot() {
        return new ArrayList<Item>(ITEMS);
    }

    public static synchronized boolean copy(MaAnim ma, Map<Integer, int[]> rowsByPart) {
        ITEMS.clear();
        span = 0;
        if (ma == null || rowsByPart == null || rowsByPart.isEmpty())
            return false;
        List<int[]> raw = new ArrayList<int[]>();
        List<Integer> rawPart = new ArrayList<Integer>();
        List<Integer> rawEff = new ArrayList<Integer>();
        int min = Integer.MAX_VALUE;
        for (Map.Entry<Integer, int[]> en : rowsByPart.entrySet()) {
            int pi = en.getKey() == null ? -1 : en.getKey().intValue();
            if (pi < 0 || pi >= ma.n || ma.parts[pi] == null)
                continue;
            Part p = ma.parts[pi];
            int[] rows = en.getValue();
            if (rows == null)
                continue;
            for (int r : rows) {
                if (r < 0 || r >= p.n || p.moves == null || r >= p.moves.length || p.moves[r] == null)
                    continue;
                int[] mv = p.moves[r].clone();
                int eff = mv[0] - p.off;
                raw.add(mv);
                rawPart.add(pi);
                rawEff.add(eff);
                if (eff < min)
                    min = eff;
                if (raw.size() >= MAX_ITEMS)
                    break;
            }
            if (raw.size() >= MAX_ITEMS)
                break;
        }
        if (raw.isEmpty())
            return false;
        for (int i = 0; i < raw.size(); ++i) {
            int pi = rawPart.get(i);
            Part p = ma.parts[pi];
            int rel = rawEff.get(i) - min;
            int[] mv = raw.get(i);
            mv[0] = rel;
            ITEMS.add(new Item(pi, p.ints[0], p.ints[1], rel, mv));
            if (rel > span)
                span = rel;
        }
        return true;
    }

    public static synchronized boolean copyLane(MaAnim ma, int partIndex) {
        if (ma == null || partIndex < 0 || partIndex >= ma.n || ma.parts[partIndex] == null)
            return false;
        Part p = ma.parts[partIndex];
        int[] rows = new int[p.n];
        for (int i = 0; i < p.n; ++i)
            rows[i] = i;
        Map<Integer, int[]> map = new java.util.LinkedHashMap<Integer, int[]>();
        map.put(partIndex, rows);
        return copy(ma, map);
    }

    public static synchronized boolean copyLanes(MaAnim ma, Collection<Integer> partIndices) {
        if (ma == null || partIndices == null)
            return false;
        Map<Integer, int[]> map = new java.util.LinkedHashMap<Integer, int[]>();
        for (Integer pi : partIndices) {
            if (pi == null || pi < 0 || pi >= ma.n || ma.parts[pi] == null)
                continue;
            Part p = ma.parts[pi];
            int[] rows = new int[p.n];
            for (int i = 0; i < p.n; ++i)
                rows[i] = i;
            map.put(pi, rows);
        }
        return copy(ma, map);
    }

    public static int pasteToPart(MaAnim ma, int targetPart, int startFrame, AnimCE anim) {
        if (ma == null || targetPart < 0 || targetPart >= ma.n || ma.parts[targetPart] == null)
            return 0;
        List<Item> items;
        synchronized (AnimKeyClipboard.class) {
            if (ITEMS.isEmpty())
                return 0;
            items = new ArrayList<Item>(ITEMS);
        }
        return pasteEntries(ma, targetPart, startFrame, items, anim);
    }

    public static int pasteMapped(MaAnim ma, int startFrame, int fallbackPart, AnimCE anim) {
        if (ma == null)
            return 0;
        List<Item> items;
        synchronized (AnimKeyClipboard.class) {
            if (ITEMS.isEmpty())
                return 0;
            items = new ArrayList<Item>(ITEMS);
        }
        java.util.LinkedHashMap<Integer, List<Item>> groups = new java.util.LinkedHashMap<Integer, List<Item>>();
        for (Item it : items) {
            List<Item> g = groups.get(it.srcPart);
            if (g == null) {
                g = new ArrayList<Item>();
                groups.put(it.srcPart, g);
            }
            g.add(it);
        }
        int total = 0;
        for (Map.Entry<Integer, List<Item>> en : groups.entrySet()) {
            List<Item> g = en.getValue();
            if (g.isEmpty())
                continue;
            int unit = g.get(0).unit;
            int prop = g.get(0).prop;
            int target = -1;
            int src = en.getKey() == null ? -1 : en.getKey().intValue();
            if (src >= 0 && src < ma.n && ma.parts[src] != null
                    && ma.parts[src].ints[0] == unit && ma.parts[src].ints[1] == prop) {
                target = src;
            }
            if (target < 0) {
                for (int i = 0; i < ma.n; ++i) {
                    Part p = ma.parts[i];
                    if (p != null && p.ints[0] == unit && p.ints[1] == prop) {
                        target = i;
                        break;
                    }
                }
            }
            if (target < 0)
                target = fallbackPart;
            if (target < 0 || target >= ma.n || ma.parts[target] == null)
                continue;
            total += pasteEntries(ma, target, startFrame, g, anim);
        }
        return total;
    }

    private static int pasteEntries(MaAnim ma, int targetPart, int startFrame, List<Item> items, AnimCE anim) {
        Part target = ma.parts[targetPart];
        List<int[]> moves = new ArrayList<int[]>();
        java.util.HashMap<Integer, Integer> byEff = new java.util.HashMap<Integer, Integer>();
        if (target.moves != null) {
            for (int i = 0; i < target.moves.length; ++i) {
                int[] row = target.moves[i];
                if (row == null)
                    continue;
                int idx = moves.size();
                moves.add(row);
                byEff.put(row[0] - target.off, idx);
            }
        }
        int pasted = 0;
        int off = target.off;
        for (Item it : items) {
            int eff = startFrame + it.relFrame;
            Integer idx = byEff.get(eff);
            if (idx != null) {
                int[] row = moves.get(idx.intValue());
                for (int k = 1; k < row.length && k < it.move.length; ++k)
                    row[k] = it.move[k];
            } else {
                int[] row = it.move.clone();
                row[0] = eff + off;
                moves.add(row);
                byEff.put(eff, moves.size() - 1);
            }
            ++pasted;
        }
        moves.sort((a, b) -> Integer.compare(a[0], b[0]));
        target.moves = moves.toArray(new int[0][]);
        target.n = target.moves.length;
        target.validate();
        if (anim != null) {
            try {
                target.check(anim);
            } catch (Throwable t) {
            }
        }
        ma.validate();
        return pasted;
    }
}
