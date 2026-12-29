/*
 * BCU University fork - multi-lane keyframe timeline for the animation editors.
 *
 * The original timeline only showed the keyframes of the selected part and used clicks to seek.
 * This version keeps that legacy API (setData / getPart / getLen / frameAt / render) for older
 * callers and adds a multi-lane editing mode:
 *   - one lane per MaAnim part, all keyframes visible
 *   - click / drag the ruler or empty space to seek
 *   - click a diamond to select; Shift/Ctrl toggles multi-selection
 *   - drag selected diamonds horizontally to retime them in one step (one undo entry)
 *   - Shift+drag the ruler to mark a time range; stretchRange() extends or shortens only
 *     that range and shifts the following keys (one undo entry)
 *   - Delete / Ctrl+C / Ctrl+X / Ctrl+V / Ctrl+A / arrow nudge / reverse / time-scale / easing
 *   - Ctrl+wheel zoom, Shift+wheel pan, zoom buttons in the window
 *
 * All mutations go through MaAnim/Part and call anim.unSave(description), so the normal undo /
 * redo buttons keep working. Rendering is pure AWT; no game assets are needed.
 */
package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;

public class AnimTimeline extends JComponent implements Scrollable {
    private static final long serialVersionUID = 1L;

    private static final Color BG = new Color(24, 26, 34);
    private static final Color LANE_A = new Color(29, 32, 42);
    private static final Color LANE_B = new Color(34, 38, 50);
    private static final Color LANE_CUR = new Color(38, 48, 66);
    private static final Color GRID = new Color(56, 62, 78);
    private static final Color RULER = new Color(170, 185, 210);
    private static final Color KEY = new Color(255, 205, 90);
    private static final Color KEY_SEL = new Color(130, 235, 255);
    private static final Color KEY_DRAG = new Color(255, 255, 255);
    private static final Color PLAY = new Color(120, 230, 255);
    private static final Color TEXT = new Color(190, 202, 222);
    private static final Color TEXT_DIM = new Color(128, 140, 162);
    private static final Color MARK = new Color(255, 120, 180);
    private static final Color BORDER = new Color(80, 88, 108);
    private static final Color RANGE_FILL = new Color(100, 160, 255, 44);
    private static final Color RANGE_EDGE = new Color(130, 185, 255, 210);

    private static final int LABEL_W = 168;
    private static final int RULER_H = 24;
    private static final int LANE_H = 22;
    private static final int PAD = 8;
    private static final int KEY_R = 6;

    private final java.util.function.IntConsumer seek;
    private Runnable onEdited;
    private java.util.function.Consumer<String> statusSink;

    /* legacy single-part display (kept for TimelineCheck and old callers) */
    private Part part;
    private Part[] laneParts = new Part[0];
    private MaAnim ma;
    private AnimCE anim;

    private int len = 1;
    private float time = 0.0f;
    private int mark = -1;
    private int[] marks = new int[0];
    private int currentPart = -1;

    /* keyframe bookkeeping for legacy dirty detection */
    private int lastN = -1;
    private int lastMoves = -1;
    private int lastSig = 0;
    private int selfSig = 0;

    /* view transform (multi-lane) */
    private double viewStart = 0.0;
    private double viewLen = 0.0;

    /* selection and drag state */
    private final LinkedHashSet<Long> selected = new LinkedHashSet<Long>();
    private boolean dragging = false;
    private boolean scrubbing = false;
    private boolean dragMoved = false;
    private boolean rangeDragging = false;
    private boolean rangeMoved = false;
    private int rangeAnchor = 0;
    private double dragStartFrame = 0.0;
    private double dragStartX = 0.0;
    private int dragDelta = 0;
    private long dragHitKey = -1L;
    private int lastKeyPart = -1;
    private int rangeStart = -1;
    private int rangeEnd = -1;
    private Runnable onSelectionChanged;
    private Runnable onRangeChanged;

    public AnimTimeline(java.util.function.IntConsumer seek) {
        this.seek = seek;
        this.init();
    }

    private void init() {
        this.setOpaque(true);
        this.setFocusable(true);
        this.setBackground(BG);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                press(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                drag(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                release(e);
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                wheel(e);
            }
        };
        this.addMouseListener(mouse);
        this.addMouseMotionListener(mouse);
        this.addMouseWheelListener(mouse);
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_DELETE, 0), "tlDelete", this::deleteSelected);
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_BACK_SPACE, 0), "tlDelete2", this::deleteSelected);
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_A, java.awt.event.InputEvent.CTRL_DOWN_MASK),
                "tlSelectAll", this::selectAll);
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_C, java.awt.event.InputEvent.CTRL_DOWN_MASK),
                "tlCopy", this::copySelected);
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_X, java.awt.event.InputEvent.CTRL_DOWN_MASK),
                "tlCut", this::cutSelected);
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_V, java.awt.event.InputEvent.CTRL_DOWN_MASK),
                "tlPaste", () -> {
                    pasteAtPlayhead(false);
                });
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_V,
                java.awt.event.InputEvent.CTRL_DOWN_MASK | java.awt.event.InputEvent.SHIFT_DOWN_MASK),
                "tlPasteHere", () -> {
                    pasteAtPlayhead(true);
                });
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_LEFT, 0), "tlLeft",
                () -> retimeSelected(-1));
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_RIGHT, 0), "tlRight",
                () -> retimeSelected(1));
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_LEFT, java.awt.event.InputEvent.SHIFT_DOWN_MASK),
                "tlLeft10", () -> retimeSelected(-10));
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_RIGHT, java.awt.event.InputEvent.SHIFT_DOWN_MASK),
                "tlRight10", () -> retimeSelected(10));
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_R, 0), "tlReverse", this::reverseSelected);
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F, 0), "tlFit", this::fit);
        this.bindKey(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), "tlEsc", this::clearSelection);
    }

    private void bindKey(KeyStroke ks, String name, Runnable action) {
        this.getInputMap(WHEN_FOCUSED).put(ks, name);
        this.getActionMap().put(name, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                action.run();
                AnimTimeline.this.repaint();
            }
        });
    }

    /* ------------------------------------------------------------------ data sync */

    public void setOnEdited(Runnable r) {
        this.onEdited = r;
    }

    /** called whenever the selected keyframes change (including after edits) */
    public void setOnSelectionChanged(Runnable r) {
        this.onSelectionChanged = r;
    }

    /** called when a Shift+drag on the ruler finishes choosing a time range */
    public void setOnRangeChanged(Runnable r) {
        this.onRangeChanged = r;
    }

    public void setStatusSink(java.util.function.Consumer<String> sink) {
        this.statusSink = sink;
    }

    private void status(String s) {
        if (this.statusSink != null)
            this.statusSink.accept(s == null ? "" : s);
    }

    private void notifySelectionChanged() {
        if (this.onSelectionChanged != null) {
            try {
                this.onSelectionChanged.run();
            } catch (Throwable t) {
            }
        }
    }

    private void notifyRangeChanged() {
        if (this.onRangeChanged != null) {
            try {
                this.onRangeChanged.run();
            } catch (Throwable t) {
            }
        }
    }

    /** legacy single-part mode */
    public void setData(Part p, int length, float current) {
        boolean wasMulti = this.ma != null;
        Part oldPart = this.part;
        int oldLen = this.len;
        float oldTime = this.time;
        boolean hadSelection = !this.selected.isEmpty();
        this.ma = null;
        this.anim = null;
        this.laneParts = new Part[0];
        this.selected.clear();
        this.rangeStart = -1;
        this.rangeEnd = -1;
        this.rangeDragging = false;
        this.part = p;
        this.len = Math.max(1, length);
        this.time = current;
        this.dragging = false;
        this.scrubbing = false;
        boolean dirty = wasMulti || p != oldPart || length != oldLen || Math.abs(current - oldTime) > 0.001f || p == null;
        if (p != null) {
            int sig = 17;
            if (p.moves != null) {
                int lim = Math.min(p.n, p.moves.length);
                for (int i = 0; i < lim; ++i) {
                    if (p.moves[i] != null && p.moves[i].length > 0)
                        sig = sig * 31 + p.moves[i][0];
                }
            }
            if (sig != this.lastSig)
                dirty = true;
            this.lastSig = sig;
        }
        if (dirty)
            this.repaint();
        if (hadSelection)
            this.notifySelectionChanged();
    }

    /**
     * multi-lane mode. Rebuilds lanes when the MaAnim structure changes; playhead-only changes
     * cost only a repaint and never lose the selection.
     */
    public void setAnimation(AnimCE anim, MaAnim ma, int length, float current) {
        if (ma == null) {
            this.setData(null, length, current);
            return;
        }
        this.anim = anim;
        this.ma = ma;
        this.part = null;
        this.len = Math.max(1, length);
        this.time = current;
        boolean rebuild = false;
        if (this.laneParts.length != ma.n) {
            rebuild = true;
        } else {
            for (int i = 0; i < ma.n; ++i) {
                if (this.laneParts[i] != ma.parts[i]) {
                    rebuild = true;
                    break;
                }
            }
        }
        int sig = animationSignature(ma);
        if (sig != this.lastSig)
            rebuild = true;
        this.lastSig = sig;
        if (rebuild) {
            this.laneParts = ma.parts == null ? new Part[0] : ma.parts.clone();
            if (sig != this.selfSig)
                this.selected.clear();
            else
                this.pruneSelection();
            this.dragging = false;
            this.scrubbing = false;
            this.dragMoved = false;
            this.dragDelta = 0;
            this.revalidate();
            this.repaint();
            this.notifySelectionChanged();
        } else if (Math.abs(current - this.time) > 0.001f) {
            this.repaint();
        }
        this.time = current;
        if (this.currentPart >= ma.n)
            this.currentPart = ma.n - 1;
    }

    private int animationSignature(MaAnim ma) {
        int sig = 17;
        sig = sig * 31 + ma.n;
        for (int i = 0; i < ma.n; ++i) {
            Part p = ma.parts[i];
            if (p == null) {
                sig = sig * 31 + 7;
                continue;
            }
            sig = sig * 31 + p.n;
            sig = sig * 31 + p.off;
            if (p.moves != null) {
                int lim = Math.min(p.n, p.moves.length);
                for (int j = 0; j < lim; ++j) {
                    int[] mv = p.moves[j];
                    if (mv != null) {
                        sig = sig * 31 + mv[0];
                        sig = sig * 31 + (mv.length > 1 ? mv[1] : 0);
                    }
                }
            }
        }
        return sig;
    }

    public void setCurrentPart(int idx) {
        if (this.currentPart != idx) {
            this.currentPart = idx;
            this.repaint();
        }
    }

    public int getCurrentPart() {
        return this.currentPart;
    }

    /** fork: jump the playhead (used by the lint dialog / timeline toolbar) */
    public void seekTo(int frame) {
        int f = Math.max(0, Math.min(this.len, frame));
        if (this.seek != null)
            this.seek.accept(f);
        this.repaint();
    }

    /** fork: focus a part lane without changing the keyframe selection */
    public void focusPart(int partIndex) {
        if (partIndex >= 0 && partIndex < this.laneParts.length) {
            this.currentPart = partIndex;
            this.repaint();
        }
    }

    public void setMark(int frame) {
        if (this.mark != frame) {
            this.mark = frame;
            this.repaint();
        }
    }

    public int getMark() {
        return this.mark;
    }

    /** fork: multiple hit / reference marks shown on the timeline (the active mark is drawn brighter) */
    public void setMarks(int[] frames) {
        int[] out = new int[0];
        if (frames != null && frames.length > 0) {
            int[] tmp = frames.clone();
            java.util.Arrays.sort(tmp);
            int n = 0;
            for (int f : tmp)
                if (f >= 0 && (n == 0 || tmp[n - 1] != f))
                    tmp[n++] = f;
            out = java.util.Arrays.copyOf(tmp, n);
        }
        if (!java.util.Arrays.equals(out, this.marks)) {
            this.marks = out;
            this.repaint();
        }
    }

    public int[] getMarks() {
        return this.marks.clone();
    }

    public Part getPart() {
        return this.part;
    }

    public int getLen() {
        return this.len;
    }

    public MaAnim getAnim() {
        return this.ma;
    }

    public boolean isMulti() {
        return this.ma != null;
    }

    public int getSelectedCount() {
        return this.selected.size();
    }

    public boolean hasSelection() {
        return !this.selected.isEmpty();
    }

    /** earliest and latest effective frame of the selected keys, or null when nothing is selected */
    public int[] selectionFrameRange() {
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (Long k : this.selected) {
            int pi = (int)(k.longValue() >>> 32);
            int row = (int)(k.longValue() & 0xffffffffL);
            Part p = this.partAt(pi);
            if (p == null || p.moves == null || row < 0 || row >= p.n || row >= p.moves.length
                    || p.moves[row] == null)
                continue;
            int eff = p.moves[row][0] - p.off;
            min = Math.min(min, eff);
            max = Math.max(max, eff);
        }
        return min == Integer.MAX_VALUE ? null : new int[]{min, max};
    }

    /** selected keys in the form partIndex -> row indices (rows are current indices) */
    public Map<Integer, int[]> selectedRowsByPart() {
        LinkedHashMap<Integer, List<Integer>> group = new LinkedHashMap<Integer, List<Integer>>();
        for (Long k : this.selected) {
            int pi = (int)(k.longValue() >>> 32);
            int row = (int)(k.longValue() & 0xffffffffL);
            if (pi < 0 || pi >= this.laneParts.length)
                continue;
            Part p = this.laneParts[pi];
            if (p == null || row < 0 || row >= p.n)
                continue;
            List<Integer> l = group.get(pi);
            if (l == null) {
                l = new ArrayList<Integer>();
                group.put(pi, l);
            }
            l.add(row);
        }
        LinkedHashMap<Integer, int[]> out = new LinkedHashMap<Integer, int[]>();
        for (Map.Entry<Integer, List<Integer>> en : group.entrySet()) {
            List<Integer> l = en.getValue();
            int[] rows = new int[l.size()];
            for (int i = 0; i < rows.length; ++i)
                rows[i] = l.get(i);
            java.util.Arrays.sort(rows);
            out.put(en.getKey(), rows);
        }
        return out;
    }

    /* ------------------------------------------------------------------ range selection */

    /** highest frame that can carry a keyframe (the animation's last effective frame) */
    public int getFrameMax() {
        return this.ma == null ? 0 : Math.max(0, this.ma.max);
    }

    public boolean hasRange() {
        return this.rangeStart >= 0 && this.rangeEnd >= this.rangeStart;
    }

    public int getRangeStart() {
        return this.rangeStart;
    }

    public int getRangeEnd() {
        return this.rangeEnd;
    }

    /** marks an inclusive effective-frame interval; values are clamped to the animation */
    public void setRange(int start, int end) {
        int lo = Math.min(start, end);
        int hi = Math.max(start, end);
        lo = Math.max(0, lo);
        hi = Math.min(this.getFrameMax(), hi);
        if (hi < lo) {
            this.clearRange();
            return;
        }
        if (this.rangeStart != lo || this.rangeEnd != hi) {
            this.rangeStart = lo;
            this.rangeEnd = hi;
            this.repaint();
        }
    }

    public void clearRange() {
        if (this.rangeStart != -1 || this.rangeEnd != -1) {
            this.rangeStart = -1;
            this.rangeEnd = -1;
            this.repaint();
        }
    }

    /* ------------------------------------------------------------------ geometry */

    private int plotLeft() {
        return LABEL_W + PAD;
    }

    private int plotWidth() {
        return Math.max(20, this.getWidth() - this.plotLeft() - PAD);
    }

    private double effectiveLen() {
        if (this.viewLen <= 0.0 || this.viewLen > this.len)
            return Math.max(1, this.len);
        return Math.max(1.0, this.viewLen);
    }

    private double effectiveStart() {
        double v = this.viewLen <= 0.0 ? 0.0 : this.viewStart;
        double maxStart = Math.max(0.0, this.len - this.effectiveLen());
        return Math.max(0.0, Math.min(maxStart, v));
    }

    public void fit() {
        this.viewStart = 0.0;
        this.viewLen = Math.max(1, this.len);
        this.repaint();
    }

    public void zoomBy(double factor, double anchorFrame) {
        double oldLen = this.effectiveLen();
        double newLen = Math.max(8.0, Math.min((double)Math.max(1, this.len), oldLen * factor));
        if (newLen == oldLen)
            return;
        double oldStart = this.effectiveStart();
        double rel = oldLen <= 0.0 ? 0.0 : (anchorFrame - oldStart) / oldLen;
        this.viewLen = newLen;
        this.viewStart = anchorFrame - rel * newLen;
        double maxStart = Math.max(0.0, this.len - newLen);
        this.viewStart = Math.max(0.0, Math.min(maxStart, this.viewStart));
        this.repaint();
    }

    public double getViewStart() {
        return this.effectiveStart();
    }

    public double getViewLen() {
        return this.effectiveLen();
    }

    /** restores a previously captured zoom/pan; clamps to the current length like zoomBy/fit */
    public void setView(double start, double len) {
        int total = Math.max(1, this.len);
        this.viewLen = Math.max(8.0, Math.min((double)total, len <= 0.0 ? total : len));
        double maxStart = Math.max(0.0, (double)total - this.viewLen);
        this.viewStart = Math.max(0.0, Math.min(maxStart, start));
        this.repaint();
    }

    public boolean isZoomed() {
        return this.viewLen > 0.0 && this.viewLen < this.len - 0.001;
    }

    private double frameAtX(double x) {
        double frac = (x - this.plotLeft()) / (double)this.plotWidth();
        return this.effectiveStart() + frac * this.effectiveLen();
    }

    private int xAtFrame(double frame) {
        double frac = (frame - this.effectiveStart()) / this.effectiveLen();
        return (int)Math.round(this.plotLeft() + frac * this.plotWidth());
    }

    /** legacy mapping helper used by TimelineCheck and old callers */
    public int frameAt(int x, int width) {
        if (width <= 0)
            return 0;
        if (this.ma == null) {
            float f = (float)x / (float)width * (float)this.len;
            int fr = Math.round(f);
            return Math.max(0, Math.min(this.len, fr));
        }
        double f = this.frameAtX(x);
        int fr = (int)Math.round(f);
        return Math.max(0, Math.min(this.len, fr));
    }

    private int laneAtY(int y) {
        if (this.ma == null || y < RULER_H)
            return -1;
        int idx = (y - RULER_H) / LANE_H;
        return idx >= 0 && idx < this.laneParts.length ? idx : -1;
    }

    private static long keyOf(int part, int row) {
        return ((long)part << 32) | (row & 0xffffffffL);
    }

    private Part partAt(int pi) {
        return pi >= 0 && pi < this.laneParts.length ? this.laneParts[pi] : null;
    }

    /* ------------------------------------------------------------------ selection helpers */

    private void pruneSelection() {
        ArrayList<Long> dead = new ArrayList<Long>();
        for (Long k : this.selected) {
            int pi = (int)(k.longValue() >>> 32);
            int row = (int)(k.longValue() & 0xffffffffL);
            Part p = this.partAt(pi);
            if (p == null || row < 0 || row >= p.n)
                dead.add(k);
        }
        this.selected.removeAll(dead);
    }

    public void clearSelection() {
        if (!this.selected.isEmpty()) {
            this.selected.clear();
            this.repaint();
            this.notifySelectionChanged();
        }
    }

    public void selectAll() {
        this.selected.clear();
        for (int pi = 0; pi < this.laneParts.length; ++pi) {
            Part p = this.laneParts[pi];
            if (p == null)
                continue;
            for (int r = 0; r < p.n && r < p.moves.length; ++r)
                if (p.moves[r] != null)
                    this.selected.add(keyOf(pi, r));
        }
        this.repaint();
        this.notifySelectionChanged();
    }

    public void selectLane(int pi, boolean add) {
        Part p = this.partAt(pi);
        if (p == null)
            return;
        this.currentPart = pi;
        if (!add)
            this.selected.clear();
        for (int r = 0; r < p.n && r < p.moves.length; ++r)
            if (p.moves[r] != null)
                this.selected.add(keyOf(pi, r));
        this.repaint();
        this.notifySelectionChanged();
    }

    /** test/tool helper: select a single keyframe */
    public void selectKey(int partIndex, int row) {
        Part p = this.partAt(partIndex);
        if (p == null || row < 0 || row >= p.n)
            return;
        this.selected.clear();
        this.selected.add(keyOf(partIndex, row));
        this.repaint();
        this.notifySelectionChanged();
    }

    /** test/tool helper: select several keyframes of one part */
    public void selectKeys(int partIndex, int... rows) {
        Part p = this.partAt(partIndex);
        if (p == null || rows == null)
            return;
        this.selected.clear();
        for (int row : rows)
            if (row >= 0 && row < p.n)
                this.selected.add(keyOf(partIndex, row));
        this.repaint();
        this.notifySelectionChanged();
    }

    private int selectedPartForPaste() {
        if (this.currentPart >= 0 && this.currentPart < this.laneParts.length)
            return this.currentPart;
        for (Long k : this.selected) {
            int pi = (int)(k.longValue() >>> 32);
            if (pi >= 0 && pi < this.laneParts.length)
                return pi;
        }
        return this.laneParts.length > 0 ? 0 : -1;
    }

    /* ------------------------------------------------------------------ editing operations */

    private void commit(String name) {
        if (this.ma != null)
            this.ma.validate();
        this.selfSig = this.ma == null ? 0 : this.animationSignature(this.ma);
        if (this.anim != null) {
            try {
                this.anim.unSave(name);
            } catch (Throwable t) {
            }
        }
        if (this.onEdited != null) {
            try {
                this.onEdited.run();
            } catch (Throwable t) {
            }
        }
        this.repaint();
    }

    private int clampDelta(int requested) {
        int lo = -1000000;
        int hi = 1000000;
        Map<Integer, int[]> sel = this.selectedRowsByPart();
        for (Map.Entry<Integer, int[]> en : sel.entrySet()) {
            Part p = this.partAt(en.getKey());
            if (p == null)
                continue;
            boolean[] isSel = new boolean[p.n];
            int minS = Integer.MAX_VALUE;
            int maxS = Integer.MIN_VALUE;
            for (int r : en.getValue()) {
                if (r >= 0 && r < p.n) {
                    isSel[r] = true;
                    int eff = p.moves[r][0] - p.off;
                    minS = Math.min(minS, eff);
                    maxS = Math.max(maxS, eff);
                }
            }
            if (minS == Integer.MAX_VALUE)
                continue;
            int prev = -1;
            int next = Integer.MAX_VALUE;
            for (int r = 0; r < p.n; ++r) {
                if (isSel[r] || p.moves[r] == null)
                    continue;
                int eff = p.moves[r][0] - p.off;
                if (eff < minS)
                    prev = Math.max(prev, eff);
                else if (eff > maxS)
                    next = Math.min(next, eff);
            }
            lo = Math.max(lo, Math.max(-minS, prev + 1 - minS));
            if (next != Integer.MAX_VALUE)
                hi = Math.min(hi, next - 1 - maxS);
        }
        return Math.max(lo, Math.min(hi, requested));
    }

    /** retimes the selected keyframes by delta frames; one undo entry; selection follows the keys */
    public int retimeSelected(int requestedDelta) {
        if (this.ma == null || this.selected.isEmpty())
            return 0;
        int delta = this.clampDelta(requestedDelta);
        if (delta == 0) {
            this.status(deltaMessage(0));
            return 0;
        }
        Map<Integer, int[]> sel = this.selectedRowsByPart();
        LinkedHashMap<Integer, int[]> moved = new LinkedHashMap<Integer, int[]>();
        for (Map.Entry<Integer, int[]> en : sel.entrySet()) {
            Part p = this.partAt(en.getKey());
            if (p == null)
                continue;
            int[] rows = en.getValue();
            int[] effs = new int[rows.length];
            for (int i = 0; i < rows.length; ++i) {
                int r = rows[i];
                p.moves[r][0] += delta;
                effs[i] = p.moves[r][0] - p.off;
            }
            java.util.Arrays.sort(p.moves, (a, b) -> Integer.compare(a[0], b[0]));
            p.validate();
            moved.put(en.getKey(), effs);
        }
        this.ma.validate();
        /* follow the moved keys to their new row indices */
        LinkedHashSet<Long> next = new LinkedHashSet<Long>();
        for (Map.Entry<Integer, int[]> en : moved.entrySet()) {
            Part p = this.partAt(en.getKey());
            if (p == null)
                continue;
            for (int eff : en.getValue()) {
                for (int r = 0; r < p.n; ++r) {
                    if (p.moves[r] != null && p.moves[r][0] - p.off == eff) {
                        next.add(keyOf(en.getKey(), r));
                        break;
                    }
                }
            }
        }
        this.selected.clear();
        this.selected.addAll(next);
        this.commit("timeline retime " + delta + "f");
        this.notifySelectionChanged();
        this.status(deltaMessage(delta));
        return delta;
    }

    private String deltaMessage(int delta) {
        return (delta > 0 ? "+" : "") + delta + "f";
    }

    public void deleteSelected() {
        if (this.ma == null || this.selected.isEmpty())
            return;
        Map<Integer, int[]> sel = this.selectedRowsByPart();
        for (Map.Entry<Integer, int[]> en : sel.entrySet()) {
            Part p = this.partAt(en.getKey());
            if (p == null)
                continue;
            boolean[] del = new boolean[p.n];
            for (int r : en.getValue())
                if (r >= 0 && r < p.n)
                    del[r] = true;
            List<int[]> keep = new ArrayList<int[]>();
            for (int r = 0; r < p.n; ++r)
                if (!del[r])
                    keep.add(p.moves[r]);
            p.moves = keep.toArray(new int[0][]);
            p.n = p.moves.length;
            p.validate();
        }
        this.selected.clear();
        this.ma.validate();
        this.commit("timeline delete keys");
        this.notifySelectionChanged();
        this.status("deleted " + sel.size() + " part(s)");
    }

    public int copySelected() {
        if (this.ma == null || this.selected.isEmpty())
            return 0;
        boolean ok = AnimKeyClipboard.copy(this.ma, this.selectedRowsByPart());
        if (ok) {
            this.status("copied " + AnimKeyClipboard.size() + " key(s)");
            return AnimKeyClipboard.size();
        }
        return 0;
    }

    public int cutSelected() {
        int n = this.copySelected();
        if (n > 0)
            this.deleteSelected();
        return n;
    }

    /** copy all keys of the current part (whole lane) */
    public int copyCurrentLane() {
        if (this.ma == null)
            return 0;
        int pi = this.singleSelectedPart();
        if (pi < 0)
            pi = this.selectedPartForPaste();
        boolean ok = AnimKeyClipboard.copyLane(this.ma, pi);
        if (ok) {
            this.status("copied lane " + pi + " (" + AnimKeyClipboard.size() + " key(s))");
            return AnimKeyClipboard.size();
        }
        return 0;
    }

    /** the part index when the current selection contains keys from exactly one lane, else -1 */
    private int singleSelectedPart() {
        Map<Integer, int[]> sel = this.selectedRowsByPart();
        if (sel.size() == 1)
            return sel.keySet().iterator().next().intValue();
        return -1;
    }

    public int pasteAtPlayhead(boolean toCurrentPart) {
        if (this.ma == null || AnimKeyClipboard.isEmpty()) {
            this.status("clipboard is empty");
            return 0;
        }
        int start = Math.max(0, Math.round(this.time));
        int total;
        if (toCurrentPart) {
            int target = this.selectedPartForPaste();
            total = AnimKeyClipboard.pasteToPart(this.ma, target, start, this.anim);
        } else {
            total = AnimKeyClipboard.pasteMapped(this.ma, start, this.selectedPartForPaste(), this.anim);
        }
        if (total <= 0) {
            this.status("paste failed: no matching part");
            return 0;
        }
        this.selected.clear();
        this.commit("timeline paste keys");
        this.notifySelectionChanged();
        this.status("pasted " + total + " key(s) at " + start + "f");
        return total;
    }

    /** reverses the frame order of the selected keys (requires a clean selected range per part) */
    public boolean reverseSelected() {
        if (this.ma == null || this.selected.isEmpty())
            return false;
        Map<Integer, int[]> sel = this.selectedRowsByPart();
        for (Map.Entry<Integer, int[]> en : sel.entrySet()) {
            Part p = this.partAt(en.getKey());
            if (p == null)
                continue;
            boolean[] isSel = new boolean[p.n];
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            for (int r : en.getValue()) {
                isSel[r] = true;
                int eff = p.moves[r][0] - p.off;
                min = Math.min(min, eff);
                max = Math.max(max, eff);
            }
            for (int r = 0; r < p.n; ++r) {
                if (p.moves[r] == null || isSel[r])
                    continue;
                int eff = p.moves[r][0] - p.off;
                if (eff >= min && eff <= max) {
                    this.status("reverse needs the whole range selected");
                    return false;
                }
            }
        }
        /* apply; collision between two selected keys cannot happen because frames are just reversed */
        for (Map.Entry<Integer, int[]> en : sel.entrySet()) {
            Part p = this.partAt(en.getKey());
            if (p == null)
                continue;
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            boolean[] isSel = new boolean[p.n];
            for (int r : en.getValue()) {
                if (r < 0 || r >= p.n || p.moves[r] == null)
                    continue;
                isSel[r] = true;
                int eff = p.moves[r][0] - p.off;
                min = Math.min(min, eff);
                max = Math.max(max, eff);
            }
            if (min == Integer.MAX_VALUE)
                continue;
            for (int r = 0; r < p.n; ++r) {
                if (isSel[r] && p.moves[r] != null)
                    p.moves[r][0] = (min + max - (p.moves[r][0] - p.off)) + p.off;
            }
            java.util.Arrays.sort(p.moves, (a, b) -> Integer.compare(a[0], b[0]));
            p.validate();
        }
        this.ma.validate();
        this.selected.clear();
        this.commit("timeline reverse keys");
        this.notifySelectionChanged();
        this.status("time reversed");
        return true;
    }

    /** scales the frame spacing of the selected keys around the earliest selected frame (percent) */
    public boolean scaleSelected(int percent) {
        if (this.ma == null || this.selected.isEmpty() || percent <= 0 || percent > 10000)
            return false;
        Map<Integer, int[]> sel = this.selectedRowsByPart();
        /* validate every part first so a failure changes nothing */
        Map<Integer, int[]> newFrames = new LinkedHashMap<Integer, int[]>();
        for (Map.Entry<Integer, int[]> en : sel.entrySet()) {
            Part p = this.partAt(en.getKey());
            if (p == null)
                continue;
            boolean[] isSel = new boolean[p.n];
            int min = Integer.MAX_VALUE;
            for (int r : en.getValue()) {
                isSel[r] = true;
                int eff = p.moves[r][0] - p.off;
                min = Math.min(min, eff);
            }
            int[] effs = new int[en.getValue().length];
            java.util.HashSet<Integer> seen = new java.util.HashSet<Integer>();
            for (int i = 0; i < en.getValue().length; ++i) {
                int r = en.getValue()[i];
                int oldEff = p.moves[r][0] - p.off;
                int nf = min + (int)Math.round((oldEff - min) * (double)percent / 100.0);
                if (nf < 0 || !seen.add(nf)) {
                    this.status("time scale would overlap keys");
                    return false;
                }
                effs[i] = nf;
            }
            for (int r = 0; r < p.n; ++r) {
                if (isSel[r])
                    continue;
                int eff = p.moves[r][0] - p.off;
                if (seen.contains(eff)) {
                    this.status("time scale would overlap unselected keys");
                    return false;
                }
            }
            newFrames.put(en.getKey(), effs);
        }
        for (Map.Entry<Integer, int[]> en : newFrames.entrySet()) {
            Part p = this.partAt(en.getKey());
            if (p == null)
                continue;
            int[] rows = sel.get(en.getKey());
            int[] effs = en.getValue();
            for (int i = 0; i < rows.length; ++i)
                p.moves[rows[i]][0] = effs[i] + p.off;
            java.util.Arrays.sort(p.moves, (a, b) -> Integer.compare(a[0], b[0]));
            p.validate();
        }
        this.ma.validate();
        this.selected.clear();
        this.commit("timeline scale keys " + percent + "%");
        this.notifySelectionChanged();
        this.status("time scaled to " + percent + "%");
        return true;
    }

    /*
     * fork: stretches only the selected time range by factor (see AnimTimeTools.stretchRange).
     * The keyframe selection is cleared because rows move; the range highlight follows the new
     * interval. One undo entry is recorded through commit().
     */
    public AnimTimeTools.RangeResult stretchRange(int start, int end, double factor) {
        if (this.ma == null)
            return AnimTimeTools.stretchRange(null, start, end, factor);
        AnimTimeTools.RangeResult res = AnimTimeTools.stretchRange(this.ma, start, end, factor);
        if (!res.ok())
            return res;
        this.selected.clear();
        this.len = Math.max(1, this.ma.max + 1);
        if (this.hasRange()) {
            this.rangeStart = res.newStart;
            this.rangeEnd = Math.min(this.getFrameMax(), res.newEnd);
        }
        this.commit("timeline range stretch " + start + "-" + end + " x" + factor);
        this.notifySelectionChanged();
        this.repaint();
        return res;
    }

    /** sets easing type / parameter for every selected keyframe */
    public int setSelectedEasing(int ease, int param) {
        if (this.ma == null || this.selected.isEmpty())
            return 0;
        int n = 0;
        for (Long k : this.selected) {
            int pi = (int)(k.longValue() >>> 32);
            int row = (int)(k.longValue() & 0xffffffffL);
            Part p = this.partAt(pi);
            if (p == null || row < 0 || row >= p.n || p.moves[row] == null)
                continue;
            int[] mv = p.moves[row];
            if (mv.length > 2)
                mv[2] = Math.max(0, Math.min(4, ease));
            if (mv.length > 3)
                mv[3] = param;
            ++n;
        }
        if (n > 0) {
            this.commit("timeline easing");
            this.status("easing applied to " + n + " key(s)");
        }
        return n;
    }

    /* ------------------------------------------------------------------ mouse */

    private Long hitKey(int x, int y) {
        int pi = this.laneAtY(y);
        if (pi < 0)
            return null;
        Part p = this.laneParts[pi];
        if (p == null || p.moves == null)
            return null;
        long best = -1;
        double bestDx = KEY_R + 4.0;
        for (int r = 0; r < p.n && r < p.moves.length; ++r) {
            int[] mv = p.moves[r];
            if (mv == null)
                continue;
            double fx = this.xAtFrame(mv[0] - p.off);
            double dx = Math.abs(fx - x);
            if (dx <= bestDx) {
                bestDx = dx;
                best = keyOf(pi, r);
            }
        }
        return best < 0 ? null : best;
    }

    private void press(MouseEvent e) {
        this.requestFocusInWindow();
        if (this.ma == null) {
            /* legacy behaviour: click/drag seeks */
            this.scrubbing = true;
            this.emitSeek(this.frameAtX(e.getX()));
            return;
        }
        if (e.getY() < RULER_H && e.getX() >= LABEL_W && e.isShiftDown()) {
            this.rangeDragging = true;
            this.rangeMoved = false;
            int cur = (int)Math.round(this.frameAtX(e.getX()));
            this.rangeAnchor = Math.max(0, Math.min(this.getFrameMax(), cur));
            return;
        }
        if (e.getX() < LABEL_W) {
            int pi = this.laneAtY(e.getY());
            if (pi >= 0) {
                boolean add = e.isShiftDown() || e.isControlDown();
                this.selectLane(pi, add);
            }
            return;
        }
        int pi = this.laneAtY(e.getY());
        if (pi < 0 || e.getY() < RULER_H) {
            boolean had = !this.selected.isEmpty();
            this.selected.clear();
            this.scrubbing = true;
            this.emitSeek(this.frameAtX(e.getX()));
            if (had)
                this.notifySelectionChanged();
            return;
        }
        Long hit = this.hitKey(e.getX(), e.getY());
        if (hit != null) {
            long k = hit.longValue();
            boolean mod = e.isShiftDown() || e.isControlDown() || e.isMetaDown();
            boolean selChanged = false;
            if (mod) {
                if (this.selected.contains(k)) {
                    this.selected.remove(k);
                } else {
                    this.selected.add(k);
                }
                selChanged = true;
            } else if (!this.selected.contains(k)) {
                this.selected.clear();
                this.selected.add(k);
                selChanged = true;
            }
            this.dragging = true;
            this.dragMoved = false;
            this.dragHitKey = k;
            this.dragStartX = e.getX();
            Part p = this.partAt(pi);
            int row = (int)(k & 0xffffffffL);
            int eff = p.moves[row][0] - p.off;
            this.dragStartFrame = eff;
            this.dragDelta = 0;
            this.lastKeyPart = pi;
            this.status("selected " + this.selected.size() + " key(s)");
            this.repaint();
            if (selChanged)
                this.notifySelectionChanged();
        } else {
            if (!e.isShiftDown() && !e.isControlDown()) {
                boolean had = !this.selected.isEmpty();
                this.selected.clear();
                if (had)
                    this.notifySelectionChanged();
            }
            this.scrubbing = true;
            this.emitSeek(this.frameAtX(e.getX()));
        }
    }

    private void emitSeek(double frame) {
        int f = (int)Math.round(frame);
        f = Math.max(0, Math.min(this.len, f));
        if (this.seek != null)
            this.seek.accept(f);
        this.repaint();
    }

    private void drag(MouseEvent e) {
        if (this.ma == null) {
            if (this.scrubbing)
                this.emitSeek(this.frameAtX(e.getX()));
            return;
        }
        if (this.rangeDragging) {
            int cur = (int)Math.round(this.frameAtX(e.getX()));
            cur = Math.max(0, Math.min(this.getFrameMax(), cur));
            if (cur != this.rangeAnchor)
                this.rangeMoved = true;
            if (this.rangeMoved) {
                this.setRange(this.rangeAnchor, cur);
                this.status("range " + this.rangeStart + "\u2013" + this.rangeEnd + "f");
                this.repaint();
            }
            return;
        }
        if (this.dragging) {
            if (Math.abs(e.getX() - this.dragStartX) > 3.0)
                this.dragMoved = true;
            double cur = this.frameAtX(e.getX());
            int d = (int)Math.round(cur - this.dragStartFrame);
            d = this.clampDelta(d);
            if (d != this.dragDelta) {
                this.dragDelta = d;
                this.repaint();
            }
            this.status((d > 0 ? "+" : "") + d + "f");
        } else if (this.scrubbing) {
            this.emitSeek(this.frameAtX(e.getX()));
        }
    }

    private void release(MouseEvent e) {
        if (this.rangeDragging) {
            this.rangeDragging = false;
            int cur = (int)Math.round(this.frameAtX(e.getX()));
            cur = Math.max(0, Math.min(this.getFrameMax(), cur));
            boolean moved = this.rangeMoved || cur != this.rangeAnchor;
            this.rangeMoved = false;
            if (moved) {
                this.setRange(this.rangeAnchor, cur);
                this.status("range " + this.rangeStart + "\u2013" + this.rangeEnd + "f");
                this.notifyRangeChanged();
            } else {
                this.emitSeek(this.rangeAnchor);
            }
            this.repaint();
            return;
        }
        if (this.scrubbing) {
            this.scrubbing = false;
            this.emitSeek(this.frameAtX(e.getX()));
            return;
        }
        if (this.dragging) {
            this.dragging = false;
            int d = this.dragDelta;
            this.dragDelta = 0;
            if (this.dragMoved && d != 0)
                this.retimeSelected(d);
            else if (!this.dragMoved && this.dragHitKey >= 0) {
                Part p = this.partAt((int)(this.dragHitKey >>> 32));
                int row = (int)(this.dragHitKey & 0xffffffffL);
                if (p != null && row >= 0 && row < p.n)
                    this.emitSeek(p.moves[row][0] - p.off);
            }
            this.dragHitKey = -1;
            this.dragMoved = false;
            this.repaint();
        }
    }

    private void wheel(MouseWheelEvent e) {
        if (this.ma == null)
            return;
        if (e.isControlDown()) {
            double anchor = this.frameAtX(e.getX());
            this.zoomBy(e.getWheelRotation() > 0 ? 1.25 : 0.8, anchor);
            e.consume();
        } else if (e.isShiftDown()) {
            double step = this.effectiveLen() * 0.15 * (e.getWheelRotation() > 0 ? 1 : -1);
            this.viewLen = this.effectiveLen();
            this.viewStart = this.effectiveStart() + step;
            double maxStart = Math.max(0.0, this.len - this.viewLen);
            this.viewStart = Math.max(0.0, Math.min(maxStart, this.viewStart));
            this.repaint();
            e.consume();
        }
    }

    /* ------------------------------------------------------------------ painting */

    @Override
    public Dimension getPreferredSize() {
        if (this.ma != null) {
            return new Dimension(Math.max(900, this.getWidth()), RULER_H + Math.max(1, this.laneParts.length) * LANE_H + PAD);
        }
        return new Dimension(400, 100);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return this.getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 22;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return Math.max(22, visibleRect.height - 22);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }

    /** legacy render helper (also used by the regression test) */
    public java.awt.image.BufferedImage render(int w, int h) {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(Math.max(1, w), Math.max(1, h),
                java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = img.createGraphics();
        Dimension old = this.getSize();
        try {
            this.setSize(w, h);
            this.paintComponent(g);
        } finally {
            g.dispose();
            this.setSize(old);
        }
        return img;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        int w = this.getWidth();
        int h = this.getHeight();
        if (w <= 0 || h <= 0)
            return;
        Graphics2D g = (Graphics2D)g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(BG);
        g.fillRect(0, 0, w, h);
        if (this.ma != null)
            this.paintMulti(g, w, h);
        else
            this.paintLegacy(g, w, h);
    }

    private void paintLegacy(Graphics2D g, int w, int h) {
        int step = Math.max(1, this.len / 10);
        g.setColor(GRID);
        for (int f = 0; f <= this.len; f += step) {
            int x = Math.round((float)f / (float)this.len * (float)(w - 1));
            g.drawLine(x, 0, x, h);
        }
        Part p = this.part;
        if (p != null && p.moves != null) {
            int midY = h / 2;
            int r = Math.max(3, Math.min(7, h / 8));
            g.setColor(KEY);
            for (int i = 0; i < p.moves.length && i < p.n; ++i) {
                if (p.moves[i] == null || p.moves[i].length == 0)
                    continue;
                int frame = Math.max(0, Math.min(this.len, p.moves[i][0] - p.off));
                int x = Math.round((float)frame / (float)this.len * (float)(w - 1));
                g.fillPolygon(new int[]{x, x + r, x, x - r}, new int[]{midY - r, midY, midY + r, midY}, 4);
            }
        }
        int px = Math.round(this.time / (float)this.len * (float)(w - 1));
        g.setColor(PLAY);
        g.drawLine(px, 0, px, h);
        if (this.mark >= 0) {
            int mx = Math.round((float)this.mark / (float)this.len * (float)(w - 1));
            g.setColor(MARK);
            g.drawLine(mx, 0, mx, h);
            g.fillPolygon(new int[]{mx, mx + 5, mx - 5}, new int[]{0, 10, 10}, 3);
        }
        for (int mk : this.marks) {
            if (mk == this.mark)
                continue;
            int mx = Math.round((float)mk / (float)this.len * (float)(w - 1));
            g.setColor(new Color(190, 120, 165));
            g.drawLine(mx, 0, mx, h);
            g.fillPolygon(new int[]{mx, mx + 4, mx - 4}, new int[]{0, 8, 8}, 3);
        }
        g.setFont(new Font("Dialog", Font.PLAIN, Math.max(10, h / 5)));
        g.setColor(TEXT);
        g.drawString(String.valueOf(this.len), Math.max(0, w - 28), h - 4);
        g.setColor(BORDER);
        g.drawRect(0, 0, w - 1, h - 1);
    }

    private void paintMulti(Graphics2D g, int w, int h) {
        int x0 = this.plotLeft();
        int pw = this.plotWidth();
        int lanes = this.laneParts.length;
        /* ruler */
        g.setColor(new Color(20, 22, 30));
        g.fillRect(0, 0, w, RULER_H);
        g.setColor(GRID);
        g.drawLine(0, RULER_H - 1, w, RULER_H - 1);
        g.drawLine(LABEL_W, 0, LABEL_W, h);
        double vs = this.effectiveStart();
        double vl = this.effectiveLen();
        double step = niceStep(vl, pw);
        g.setFont(new Font("Dialog", Font.PLAIN, 11));
        double f0 = Math.floor(vs / step) * step;
        for (double f = f0; f <= vs + vl + 0.0001; f += step) {
            if (f < 0 || f > this.len + 0.0001)
                continue;
            int x = this.xAtFrame(f);
            if (x < x0 - 1 || x > x0 + pw + 1)
                continue;
            g.setColor(GRID);
            g.drawLine(x, RULER_H, x, Math.min(h, RULER_H + lanes * LANE_H));
            g.setColor(RULER);
            String s = String.valueOf((int)Math.round(f));
            g.drawString(s, x + 2, 16);
        }
        /* lanes */
        for (int i = 0; i < lanes; ++i) {
            int y = RULER_H + i * LANE_H;
            if (y > h)
                break;
            Part p = this.laneParts[i];
            g.setColor(i == this.currentPart ? LANE_CUR : (i % 2 == 0 ? LANE_A : LANE_B));
            g.fillRect(LABEL_W + 1, y, w - LABEL_W - 1, LANE_H);
            if (p == null) {
                g.setColor(TEXT_DIM);
                g.drawString("?", 8, y + LANE_H - 6);
                continue;
            }
            g.setColor(TEXT);
            String label = i + ": " + p.ints[0] + "/" + p.ints[1] + (p.name == null || p.name.isEmpty() ? "" : " " + p.name);
            g.drawString(this.clip(label, g.getFontMetrics(), LABEL_W - 12), 8, y + LANE_H - 6);
            if (p.moves == null)
                continue;
            for (int r = 0; r < p.n && r < p.moves.length; ++r) {
                int[] mv = p.moves[r];
                if (mv == null)
                    continue;
                int eff = mv[0] - p.off;
                long k = keyOf(i, r);
                boolean sel = this.selected.contains(k);
                int drawEff = eff;
                if (this.dragging && sel && this.dragMoved)
                    drawEff = eff + this.dragDelta;
                if (drawEff < vs - step || drawEff > vs + vl + step)
                    continue;
                int x = this.xAtFrame(drawEff);
                int cy = y + LANE_H / 2;
                if (this.dragging && sel && this.dragMoved) {
                    int ox = this.xAtFrame(eff);
                    g.setColor(new Color(255, 205, 90, 90));
                    g.fillPolygon(new int[]{ox, ox + KEY_R - 2, ox, ox - KEY_R + 2},
                            new int[]{cy - KEY_R + 2, cy, cy + KEY_R - 2, cy}, 4);
                    g.setColor(KEY_DRAG);
                } else {
                    g.setColor(sel ? KEY_SEL : KEY);
                }
                g.fillPolygon(new int[]{x, x + KEY_R, x, x - KEY_R},
                        new int[]{cy - KEY_R, cy, cy + KEY_R, cy}, 4);
                g.setColor(sel ? new Color(20, 30, 40) : new Color(50, 38, 8));
                g.drawPolygon(new int[]{x, x + KEY_R, x, x - KEY_R},
                        new int[]{cy - KEY_R, cy, cy + KEY_R, cy}, 4);
            }
        }
        if (lanes == 0) {
            g.setColor(TEXT_DIM);
            g.drawString("no parts", x0 + 4, RULER_H + 16);
        }
        /* selected time range (Shift+drag the ruler or typed in the toolbar) */
        if (this.hasRange()) {
            int bottom = Math.min(h, RULER_H + Math.max(1, lanes) * LANE_H);
            int ra = this.xAtFrame(this.rangeStart);
            int rb = this.xAtFrame(this.rangeEnd);
            if (ra > rb) {
                int tmp = ra;
                ra = rb;
                rb = tmp;
            }
            int fillA = Math.max(x0, ra);
            int fillB = Math.min(x0 + pw, rb);
            if (fillB > fillA) {
                g.setColor(RANGE_FILL);
                g.fillRect(fillA, 0, fillB - fillA, bottom);
            }
            g.setColor(RANGE_EDGE);
            if (ra >= x0 - 1 && ra <= x0 + pw + 1)
                g.drawLine(ra, 0, ra, bottom);
            if (rb >= x0 - 1 && rb <= x0 + pw + 1)
                g.drawLine(rb, 0, rb, bottom);
        }
        /* playhead */
        int px = this.xAtFrame(this.time);
        if (px >= x0 - 1 && px <= x0 + pw + 1) {
            g.setColor(PLAY);
            g.drawLine(px, 0, px, Math.min(h, RULER_H + lanes * LANE_H));
            g.fillPolygon(new int[]{px, px + 5, px - 5}, new int[]{0, 9, 9}, 3);
        }
        if (this.mark >= 0) {
            int mx = this.xAtFrame(this.mark);
            if (mx >= x0 - 1 && mx <= x0 + pw + 1) {
                g.setColor(MARK);
                g.drawLine(mx, 0, mx, Math.min(h, RULER_H + lanes * LANE_H));
                g.fillPolygon(new int[]{mx, mx + 5, mx - 5}, new int[]{0, 9, 9}, 3);
            }
        }
        for (int mk : this.marks) {
            if (mk == this.mark)
                continue;
            int mx = this.xAtFrame(mk);
            if (mx >= x0 - 1 && mx <= x0 + pw + 1) {
                g.setColor(new Color(190, 120, 165));
                g.drawLine(mx, 0, mx, Math.min(h, RULER_H + lanes * LANE_H));
                g.fillPolygon(new int[]{mx, mx + 4, mx - 4}, new int[]{0, 8, 8}, 3);
            }
        }
        g.setColor(BORDER);
        g.drawRect(0, 0, w - 1, h - 1);
    }

    private static double niceStep(double visibleLen, int plotPx) {
        double target = Math.max(1.0, visibleLen / Math.max(4, plotPx / 70.0));
        double[] steps = {1, 2, 5, 10, 20, 25, 50, 100, 200, 250, 500, 1000, 2000, 5000, 10000};
        for (double s : steps)
            if (s >= target)
                return s;
        return 10000;
    }

    private String clip(String s, FontMetrics fm, int max) {
        if (s == null)
            return "";
        if (fm.stringWidth(s) <= max)
            return s;
        String ell = "...";
        int w = fm.stringWidth(ell);
        while (s.length() > 0 && fm.stringWidth(s) + w > max)
            s = s.substring(0, s.length() - 1);
        return s + ell;
    }
}
