package page.anim;

import common.util.anim.MaAnim;
import common.util.anim.AnimCE;
import common.util.anim.Part;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.geom.Path2D;
import javax.swing.JPanel;
import page.Page;

public class MaanimEasingCanvas extends JPanel implements MouseListener, MouseMotionListener {
    private static final long serialVersionUID = 1L;
    private static final Color BG = new Color(0x0d1219);
    private static final Color CARD = new Color(0x151c27);
    private static final Color CARD_EDGE = new Color(0x29364a);
    private static final Color TEXT = new Color(0xe6edf7);
    private static final Color MUTED = new Color(0x8fa2ba);
    private static final Color GRID = new Color(0x243145);
    private static final Color ACCENT = new Color(0xc0a6ff);
    private static final Color CYAN = new Color(0x7fe7ff);
    private static final Color GOLD = new Color(0xffcf6a);

    private final MaanimEasingPage page;
    private int ease = MaanimEasingPage.EASE_EXP;
    private int param = 1;
    private int frames = 30;
    private int startValue = 0;
    private int endValue = 100;
    private int variant = 0;
    private boolean invertHyp = false;
    private boolean applied = false;
    private String sourceAnim = "";
    private MaAnim sourceMa;

    private AnimCE sourceAE;
    private Part sourcePart;
    private int sourceRow = -1;
    private int sourceF0 = 0;
    private int sourceFrames = 0;

    private float previewPos = 0.0f;

    private int previewMode = 0;
    private int scrubZone = 0;
    private final Rectangle[] sweepHit = new Rectangle[0];
    private final Rectangle[] hypoHit = new Rectangle[8];

    public MaanimEasingCanvas(MaanimEasingPage page) {
        this.page = page;
        this.setOpaque(true);
        this.setPreferredSize(new Dimension(1620, 1140));
        this.addMouseListener(this);
        this.addMouseMotionListener(this);
    }

    public void setPreviewPos(float pos) {
        this.previewPos = Math.max(0.0f, Math.min((float)Math.max(1, this.frames), pos));
        this.repaint();
    }

    public float getPreviewPos() {
        return this.previewPos;
    }

    public void setPreviewMode(int mode) {
        this.previewMode = Math.max(0, Math.min(3, mode));
        this.repaint();
    }

    public int getPreviewMode() {
        return this.previewMode;
    }

    public void setAnimCE(AnimCE anim) {
        this.sourceAE = anim;
    }

    public void setState(int ease, int param, int frames, int startValue, int endValue, boolean sourceApplied) {
        this.setState(ease, param, frames, startValue, endValue, sourceApplied, 0, false);
    }

    public void setState(int ease, int param, int frames, int startValue, int endValue, boolean sourceApplied,
            int variant, boolean invertHyp) {
        this.ease = ease;
        this.param = param;
        this.frames = Math.max(1, frames);
        this.startValue = startValue;
        this.endValue = endValue;
        this.applied = sourceApplied;
        this.variant = variant;
        this.invertHyp = invertHyp;
        this.previewPos = Math.max(0.0f, Math.min((float)this.frames, this.previewPos));
        this.repaint();
    }

    public void setSource(String animName, MaAnim ma, Part part, int row) {
        this.sourceAnim = animName == null ? "" : animName;
        this.sourceMa = ma;
        this.sourcePart = part;
        this.sourceRow = row;
        this.sourceF0 = 0;
        this.sourceFrames = 0;
        try {
            if (part != null && part.moves != null && row >= 0 && row + 1 < part.moves.length) {
                this.sourceF0 = part.moves[row][0];
                this.sourceFrames = Math.max(1, part.moves[row + 1][0] - this.sourceF0);
            }
        } catch (Throwable th) {
        }
        this.applied = part != null && row >= 0;
        this.repaint();
    }

    private static String str(String key, String fallback) {
        try {
            String s = Page.get(0, key);
            if (s != null && !s.isEmpty() && !key.equals(s))
                return s;
        } catch (Throwable th) {
        }
        return fallback;
    }

    private int valueAt(int localFrame) {

        if (localFrame <= 0)
            return this.startValue;
        if (localFrame >= this.frames)
            return this.endValue;
        int track = this.sourcePart != null && this.sourceRow >= 0 ? this.sourcePart.ints[1] : 4;
        if (this.ease == MaanimEasingPage.EASE_POLY) {
            if (this.sourcePart != null && this.sourceRow >= 0
                    && this.sourceRow + 1 < this.sourcePart.moves.length
                    && this.sourcePart.moves[this.sourceRow][2] == MaanimEasingPage.EASE_POLY) {
                int actual = this.sourceF0
                        + Math.round((float)localFrame * (float)this.sourceFrames / (float)Math.max(1, this.frames));
                return MaanimEasingPage.ease3Value(this.sourcePart, this.sourceRow, actual);
            }
            float[] xs = new float[]{0.0f, this.frames * 0.28f, this.frames * 0.62f, (float)this.frames};
            int d = this.endValue - this.startValue;
            int[] ys = new int[]{this.startValue, this.startValue + Math.round(d * 0.58f),
                    this.startValue + Math.round(d * 0.86f), this.endValue};
            return MaanimEasingPage.polyEval(xs, ys, (float)localFrame);
        }
        float raw = (float)localFrame / (float)Math.max(1, this.frames);
        return MaanimEasingPage.evalValue(track, this.startValue, this.endValue, this.ease, this.param, raw);
    }

    private static int[] sweepValues(int ease) {
        switch (ease) {
            case MaanimEasingPage.EASE_NONE:
                return new int[]{0};
            case MaanimEasingPage.EASE_INSTANT:
                return new int[]{0, 1, 2, 3, 4, 6, 8, 12};
            case MaanimEasingPage.EASE_EXP:
                return new int[]{-8, -4, -2, -1, 0, 1, 2, 4, 8};
            case MaanimEasingPage.EASE_SIN:
                return new int[]{-1, 0, 1};
            default:
                return null;
        }
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D)g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int cw = this.getWidth();
        int ch = this.getHeight();
        if (cw <= 0 || ch <= 0)
            return;

        g.scale((double)cw / 1620.0, (double)ch / 1140.0);
        g.setColor(BG);
        g.fillRect(0, 0, 1620, 1140);
        this.paintNormalized(g, 14, 14, 920, 420);
        this.paintInfo(g, 948, 14, 658, 420);
        this.paintValue(g, 14, 448, 920, 376);
        this.paintSweep(g, 14, 838, 920, 288);

        this.paintMotionView(g, 948, 448, 658, 360);
        this.paintSource(g, 948, 820, 658, 306);
    }

    private void card(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(CARD);
        g.fillRoundRect(x, y, w, h, 16, 16);
        g.setColor(CARD_EDGE);
        g.drawRoundRect(x, y, w, h, 16, 16);
    }

    private void title(Graphics2D g, String text, int x, int y) {
        g.setFont(new Font("SansSerif", Font.BOLD, 17));
        g.setColor(TEXT);
        g.drawString(text, x, y);
    }

    private void paintNormalized(Graphics2D g, int x, int y, int w, int h) {
        this.card(g, x, y, w, h);
        this.title(g, str("easevisnorm", "Normalized easing f(t)"), x + 22, y + 32);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g.setColor(MUTED);
        g.drawString(MaanimEasingPage.easeName(this.ease) + "   p = " + this.param, x + 22, y + 54);
        int px = x + 74;
        int py = y + 76;
        int pw = w - 112;
        int ph = h - 132;
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        for (int i = 0; i <= 10; ++i) {
            int gx = px + pw * i / 10;
            int gy = py + ph * i / 10;
            g.setColor(GRID);
            g.drawLine(gx, py, gx, py + ph);
            g.drawLine(px, gy, px + pw, gy);
            g.setColor(MUTED);
            if ((i & 1) == 0) {
                String labX = String.format(java.util.Locale.ROOT, "%.1f", i / 10.0);
                String labY = String.format(java.util.Locale.ROOT, "%.1f", (10 - i) / 10.0);
                g.drawString(labX, gx - 10, py + ph + 20);
                g.drawString(labY, px - 36, gy + 4);
            }
        }
        g.setColor(CARD_EDGE);
        g.drawLine(px, py, px, py + ph);
        g.drawLine(px, py + ph, px + pw, py + ph);
        g.setColor(MUTED);
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.drawString("t", px + pw - 2, py + ph + 42);
        g.drawString("f(t)", px - 56, py + 12);
        if (this.ease == MaanimEasingPage.EASE_POLY) {
            this.wrap(g, str("easevispolynote",
                    "Polynomial 以整段 ease=3 關鍵影格做 Lagrange 插值（parameter 不使用）；實際數值請看下方圖表。"),
                    px + 18, py + 40, pw - 36, 24, TEXT, 15);
            this.drawHypothesis(g, px, py, pw, ph);
            this.paintNormalizedPlayhead(g, px, py, pw, ph, true);
            return;
        }

        this.reference(g, px, py, pw, ph, -1, 0, new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                1.0f, new float[]{5.0f, 5.0f}, 0.0f), new Color(0x62738c));
        this.reference(g, px, py, pw, ph, MaanimEasingPage.EASE_SIN, 0,
                new BasicStroke(1.2f), new Color(0x4f6d7d));
        Path2D.Float path = new Path2D.Float();
        for (int i = 0; i <= 240; ++i) {
            float t = i / 240.0f;
            float v = MaanimEasingPage.clamp01(MaanimEasingPage.easeT(this.ease, t, this.param));
            float sx = px + t * pw;
            float sy = py + ph - v * ph;
            if (i == 0)
                path.moveTo(sx, sy);
            else
                path.lineTo(sx, sy);
        }
        g.setColor(ACCENT);
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
        g.setColor(TEXT);
        g.fillOval(px - 5, py + ph - 5, 10, 10);
        g.fillOval(px + pw - 5, py - 5, 10, 10);
        this.drawHypothesis(g, px, py, pw, ph);
        this.paintNormalizedPlayhead(g, px, py, pw, ph, false);
    }

    private void paintNormalizedPlayhead(Graphics2D g, int px, int py, int pw, int ph, boolean poly) {
        try {
            int fr = Math.max(1, this.frames);
            float pos = Math.max(0.0f, Math.min((float)fr, this.previewPos));
            float t = MaanimEasingPage.clamp01(pos / (float)fr);
            int sx = px + Math.round(t * (float)pw);
            g.setColor(new Color(0xc0a6ff));
            g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1.0f,
                    new float[]{4.0f, 4.0f}, 0.0f));
            g.drawLine(sx, py, sx, py + ph);
            String badge;
            if (poly) {
                badge = "t " + String.format(java.util.Locale.ROOT, "%.3f", t) + "   f " + Math.round(pos) + " / " + fr;
            } else {
                float v = MaanimEasingPage.clamp01(MaanimEasingPage.easeT(this.ease, t, this.param));
                int sy = py + ph - Math.round(v * (float)ph);
                g.setColor(new Color(255, 207, 106, 36));
                g.setStroke(new BasicStroke(1.0f));
                g.drawLine(px, sy, sx, sy);
                g.fillOval(sx - 13, sy - 13, 26, 26);
                g.setColor(new Color(255, 207, 106, 90));
                g.fillOval(sx - 9, sy - 9, 18, 18);
                g.setColor(GOLD);
                g.fillOval(sx - 5, sy - 5, 10, 10);
                g.setColor(new Color(255, 252, 235));
                g.fillOval(sx - 2, sy - 2, 4, 4);
                badge = "t " + String.format(java.util.Locale.ROOT, "%.3f", t) + "   f(t) "
                        + String.format(java.util.Locale.ROOT, "%.3f", v)
                        + "   f " + Math.round(pos) + " / " + fr;
            }
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            java.awt.FontMetrics fm = g.getFontMetrics();
            int bw = fm.stringWidth(badge) + 18;
            int bx = px + pw - bw - 8;
            int by = py + 8;
            g.setColor(new Color(13, 18, 25, 222));
            g.fillRoundRect(bx, by, bw, 24, 9, 9);
            g.setColor(new Color(0x3c4d68));
            g.drawRoundRect(bx, by, bw, 24, 9, 9);
            g.setColor(GOLD);
            g.drawString(badge, bx + 9, by + 17);
        } catch (Throwable th) {
        }
    }

    private void drawHypothesis(Graphics2D g, int px, int py, int pw, int ph) {
        try {
            if (this.variant <= 0)
                return;
            String[] names = MaanimEasingPage.variantNames(this.ease);
            if (this.variant >= names.length)
                return;
            Path2D.Float path = new Path2D.Float();
            for (int i = 0; i <= 240; ++i) {
                float t = i / 240.0f;
                float v = MaanimEasingPage.clamp01(
                        MaanimEasingPage.variantAt(this.ease, this.variant, t, this.param, this.invertHyp));
                float sx = px + t * pw;
                float sy = py + ph - v * ph;
                if (i == 0)
                    path.moveTo(sx, sy);
                else
                    path.lineTo(sx, sy);
            }
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1.0f,
                    new float[]{7.0f, 5.0f}, 0.0f));
            g.draw(path);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            String lab = "◇ " + names[this.variant];
            int lw = g.getFontMetrics().stringWidth(lab);
            g.setColor(GOLD);
            g.drawString(lab, px + pw - lw, py + 14);
        } catch (Throwable th) {
        }
    }

    private void reference(Graphics2D g, int px, int py, int pw, int ph, int e, int p, BasicStroke st, Color col) {
        Path2D.Float path = new Path2D.Float();
        for (int i = 0; i <= 120; ++i) {
            float t = i / 120.0f;
            float v = e < 0 ? t : MaanimEasingPage.clamp01(MaanimEasingPage.easeT(e, t, p));
            float sx = px + t * pw;
            float sy = py + ph - v * ph;
            if (i == 0)
                path.moveTo(sx, sy);
            else
                path.lineTo(sx, sy);
        }
        g.setColor(col);
        g.setStroke(st);
        g.draw(path);
    }

    private void paintValue(Graphics2D g, int x, int y, int w, int h) {
        this.card(g, x, y, w, h);
        this.title(g, str("easevisvalue", "Value over frames (BCU output)"), x + 22, y + 32);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g.setColor(MUTED);
        g.drawString(this.startValue + " → " + this.endValue + "   ·   " + this.frames + " f", x + 22, y + 54);
        int px = x + 86;
        int py = y + 76;
        int pw = w - 122;
        int ph = h - 128;
        int steps = Math.min(this.frames, 180);
        int[] val = new int[steps + 1];
        int lo = Math.min(this.startValue, this.endValue);
        int hi = Math.max(this.startValue, this.endValue);
        for (int i = 0; i <= steps; ++i) {
            int f = Math.round((float)i * (float)this.frames / (float)Math.max(1, steps));
            val[i] = this.valueAt(f);
            lo = Math.min(lo, val[i]);
            hi = Math.max(hi, val[i]);
        }
        if (lo == hi) {
            lo -= 1;
            hi += 1;
        }
        int pad = Math.max(1, (hi - lo) / 12);
        lo -= pad;
        hi += pad;
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        for (int i = 0; i <= 5; ++i) {
            int gy = py + ph * i / 5;
            g.setColor(GRID);
            g.drawLine(px, gy, px + pw, gy);
            g.setColor(MUTED);
            int lab = hi - (hi - lo) * i / 5;
            String s = String.valueOf(lab);
            g.drawString(s, px - 10 - g.getFontMetrics().stringWidth(s), gy + 4);
        }
        for (int i = 0; i <= 4; ++i) {
            int gx = px + pw * i / 4;
            g.setColor(GRID);
            g.drawLine(gx, py, gx, py + ph);
            g.setColor(MUTED);
            int base = this.sourcePart != null && this.sourceRow >= 0
                    ? this.sourceF0 - this.sourcePart.off : 0;
            String s = String.valueOf(base + Math.round((float)this.frames * i / 4.0f));
            g.drawString(s, gx - g.getFontMetrics().stringWidth(s) / 2, py + ph + 20);
        }
        g.setColor(CARD_EDGE);
        g.drawLine(px, py, px, py + ph);
        g.drawLine(px, py + ph, px + pw, py + ph);
        Path2D.Float path = new Path2D.Float();
        for (int i = 0; i <= steps; ++i) {
            float sx = px + (float)i * pw / (float)Math.max(1, steps);
            float sy = py + ph - (float)(val[i] - lo) / (float)(hi - lo) * ph;
            if (i == 0)
                path.moveTo(sx, sy);
            else
                path.lineTo(sx, sy);
        }
        g.setColor(CYAN);
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
        if (steps <= 90) {
            g.setColor(GOLD);
            for (int i = 0; i <= steps; ++i) {
                float sx = px + (float)i * pw / (float)Math.max(1, steps);
                float sy = py + ph - (float)(val[i] - lo) / (float)(hi - lo) * ph;
                g.fillOval(Math.round(sx) - 2, Math.round(sy) - 2, 4, 4);
            }
        }

        try {
            int lim = Math.min(this.frames, 5000);
            int prev = this.valueAt(0);
            int maxDelta = 0;
            int maxAt = 0;
            for (int f = 1; f <= lim; ++f) {
                int cur = this.valueAt(f);
                int d = Math.abs(cur - prev);
                if (d > maxDelta) {
                    maxDelta = d;
                    maxAt = f;
                }
                prev = cur;
            }
            int base = this.sourcePart != null && this.sourceRow >= 0
                    ? this.sourceF0 - this.sourcePart.off : 0;
            float range = Math.abs((float) this.endValue - (float) this.startValue);
            float pct = range > 0.001f ? 100.0f * (float) maxDelta / range : 0.0f;
            if (maxDelta > 0 && this.frames > 0) {
                float sx = px + pw * (float) Math.max(0, maxAt - 1) / (float) this.frames;
                g.setColor(new Color(0x9d7d40));
                g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1.0f,
                        new float[]{4.0f, 4.0f}, 0.0f));
                g.drawLine(Math.round(sx), py, Math.round(sx), py + ph);
            }
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(maxDelta > 0 ? GOLD : MUTED);
            String foot = str("easevisdelta", "Largest single-frame change") + ": " + maxDelta
                    + " (" + String.format(java.util.Locale.ROOT, "%.1f%%", pct) + " of range)"
                    + (maxDelta > 0 ? " @ frame " + (base + maxAt) : "");
            g.drawString(foot, px, y + h - 12);
        } catch (Throwable th) {
        }
        this.paintValuePlayhead(g, px, py, pw, ph, lo, hi);
    }

    private void paintValuePlayhead(Graphics2D g, int px, int py, int pw, int ph, int lo, int hi) {
        try {
            int fr = Math.max(1, this.frames);
            int cur = Math.max(0, Math.min(fr, Math.round(this.previewPos)));
            int val = this.valueAt(cur);
            int prev = this.valueAt(Math.max(0, cur - 1));
            int delta = val - prev;
            int sx = px + Math.round((float)pw * (float)cur / (float)fr);
            float frac = (float)(val - lo) / (float)Math.max(1, hi - lo);
            int sy = py + ph - Math.round(frac * (float)ph);
            g.setColor(new Color(127, 231, 255));
            g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1.0f,
                    new float[]{4.0f, 4.0f}, 0.0f));
            g.drawLine(sx, py, sx, py + ph);
            g.setColor(new Color(127, 231, 255, 40));
            g.fillRect(Math.min(px + pw, sx - 7), py, 14, ph);
            g.setStroke(new BasicStroke(1.0f));
            g.setColor(new Color(127, 231, 255, 70));
            g.drawLine(px, sy, sx, sy);
            g.setColor(new Color(127, 231, 255, 36));
            g.fillOval(sx - 14, sy - 14, 28, 28);
            g.setColor(new Color(127, 231, 255, 95));
            g.fillOval(sx - 9, sy - 9, 18, 18);
            g.setColor(new Color(230, 252, 255));
            g.fillOval(sx - 5, sy - 5, 10, 10);
            g.setColor(CYAN);
            g.fillOval(sx - 2, sy - 2, 4, 4);
            String badge = "f " + cur + " / " + fr + "   v " + val
                    + "   Δ " + (delta > 0 ? "+" : "") + delta;
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            java.awt.FontMetrics fm = g.getFontMetrics();
            int bw = fm.stringWidth(badge) + 20;
            int bx = px + 8;
            int by = py + 8;
            g.setColor(new Color(13, 18, 25, 225));
            g.fillRoundRect(bx, by, bw, 25, 9, 9);
            g.setColor(new Color(0x3c4d68));
            g.drawRoundRect(bx, by, bw, 25, 9, 9);
            g.setColor(CYAN);
            g.drawString(badge, bx + 10, by + 18);
        } catch (Throwable th) {
        }
    }

    private void paintSweep(Graphics2D g, int x, int y, int w, int h) {
        this.card(g, x, y, w, h);
        this.title(g, str("easevissweep", "Parameter sweep (click to apply)"), x + 22, y + 32);
        int[] vals = sweepValues(this.ease);
        if (vals == null) {
            this.wrap(g, str("easevissweepna", "Polynomial 的形狀由整段 ease=3 關鍵影格決定，沒有可調 parameter。"),
                    x + 24, y + 70, w - 48, 24, MUTED, 15);
            return;
        }
        int gap = 8;
        int cw = (w - 28 - gap * (vals.length - 1)) / vals.length;
        int top = y + 46;
        int ch = h - 70;
        for (int i = 0; i < vals.length; ++i) {
            int cx = x + 14 + i * (cw + gap);
            boolean sel = vals[i] == this.param;
            g.setColor(sel ? new Color(0x2a2446) : new Color(0x101722));
            g.fillRoundRect(cx, top, cw, ch, 10, 10);
            g.setColor(sel ? ACCENT : CARD_EDGE);
            g.setStroke(new BasicStroke(sel ? 2.0f : 1.0f));
            g.drawRoundRect(cx, top, cw, ch, 10, 10);
            int mx = cx + 6;
            int my = top + 8;
            int mw = cw - 12;
            int mh = ch - 34;
            g.setColor(GRID);
            g.drawLine(mx, my + mh, mx + mw, my + mh);
            Path2D.Float path = new Path2D.Float();
            for (int k = 0; k <= 60; ++k) {
                float t = k / 60.0f;
                float v = MaanimEasingPage.clamp01(MaanimEasingPage.easeT(this.ease, t, vals[i]));
                float sx = mx + t * mw;
                float sy = my + mh - v * mh;
                if (k == 0)
                    path.moveTo(sx, sy);
                else
                    path.lineTo(sx, sy);
            }
            g.setColor(sel ? ACCENT : new Color(0xa9b9cf));
            g.setStroke(new BasicStroke(sel ? 2.2f : 1.5f));
            g.draw(path);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(sel ? TEXT : MUTED);
            String lab = "p=" + vals[i];
            g.drawString(lab, cx + (cw - g.getFontMetrics().stringWidth(lab)) / 2, top + ch - 10);
        }
    }

    private void paintInfo(Graphics2D g, int x, int y, int w, int h) {
        this.card(g, x, y, w, h);
        this.title(g, str("easevisinfo", "Formula & notes"), x + 22, y + 32);
        int yy = this.wrap(g, str("easevisinfo" + this.ease, ""), x + 22, y + 60, w - 44, 22, TEXT, 14);
        yy += 2;
        yy = this.wrap(g, str("easevisnote", ""), x + 22, yy, w - 44, 20, MUTED, 13);
        yy += 10;

        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.setColor(TEXT);
        g.drawString(str("easevishypo", "Formula hypotheses (click a row)"), x + 22, yy + 12);
        yy += 24;
        String[] names = MaanimEasingPage.variantNames(this.ease);
        int col1 = x + w - 236;
        int col2 = x + w - 160;
        int col3 = x + w - 84;
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g.setColor(MUTED);
        g.drawString("f(0.25)", col1 - 22, yy);
        g.drawString("f(0.50)", col2 - 22, yy);
        g.drawString("f(0.75)", col3 - 22, yy);
        yy += 10;
        for (int i = 0; i < this.hypoHit.length; ++i)
            this.hypoHit[i] = null;
        for (int i = 0; i < names.length && i < this.hypoHit.length; ++i) {
            boolean sel = i == this.variant;
            int rowTop = yy;
            if (sel) {
                g.setColor(new Color(0x243247));
                g.fillRoundRect(x + 16, rowTop - 17, w - 32, 26, 8, 8);
            }
            this.hypoHit[i] = new Rectangle(x + 16, rowTop - 18, w - 32, 28);
            g.setFont(new Font("SansSerif", sel ? Font.BOLD : Font.PLAIN, 12));
            g.setColor(sel ? ACCENT : TEXT);
            String nm = names[i];
            if (nm.length() > 42)
                nm = nm.substring(0, 41) + "…";
            g.drawString(nm, x + 28, rowTop);
            float[] ts = {0.25f, 0.50f, 0.75f};
            int[] cols = {col1, col2, col3};
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(sel ? GOLD : MUTED);
            for (int k = 0; k < 3; ++k) {
                String vs;
                if (this.ease == MaanimEasingPage.EASE_POLY && i == 0) {
                    vs = "—";
                } else {
                    float vv = MaanimEasingPage.clamp01(MaanimEasingPage.variantAt(
                            this.ease, i, ts[k], this.param, this.invertHyp));
                    vs = String.format(java.util.Locale.ROOT, "%.3f", vv);
                }
                g.drawString(vs, cols[k] - g.getFontMetrics().stringWidth(vs) / 2, rowTop);
            }
            yy += 25;
        }
        yy += 2;
        this.wrap(g, str("easevishyponote", "Row 0 = verified BCU arithmetic; other rows are comparison only. 'Invert p' affects hypothesis rows, never BCU output."),
                x + 22, yy, w - 44, 18, MUTED, 12);
    }

    private void paintSource(Graphics2D g, int x, int y, int w, int h) {
        this.card(g, x, y, w, h);
        this.title(g, str("easevissource", "Current maanim segment"), x + 22, y + 32);
        int yy = y + 64;
        if (this.sourcePart != null && this.sourceRow >= 0) {
            int e = this.sourcePart.moves[this.sourceRow][2];
            int p = this.sourcePart.moves[this.sourceRow][3];
            int sv = this.sourcePart.moves[this.sourceRow][1];
            int ev = this.sourcePart.moves[this.sourceRow + 1][1];
            int off = this.sourcePart.off;
            boolean same = e == this.ease && sv == this.startValue && ev == this.endValue
                    && (e == 0 || e == 3 || p == this.param)
                    && this.frames == this.sourceFrames;
            String name = this.sourceAnim.isEmpty() ? "maanim" : this.sourceAnim;
            String pn = this.sourcePart.name == null || this.sourcePart.name.isEmpty()
                    ? "part " + this.sourcePart.ints[0] : this.sourcePart.name;
            pn = pn.replaceAll("<[^>]*>", "").replaceAll("\\s+", " ").trim();
            if (pn.isEmpty())
                pn = "part " + this.sourcePart.ints[0];
            name = name.replaceAll("<[^>]*>", "").replaceAll("\\s+", " ").trim();
            yy = this.wrap(g, name + "  /  " + pn, x + 22, yy, w - 44, 24, TEXT, 16);
            yy = this.wrap(g, "track: " + MaanimEasingPage.trackName(this.sourcePart.ints[1])
                    + " (" + this.sourcePart.ints[1] + ")   ·   part #" + this.sourcePart.ints[0]
                    + "   ·   loop " + this.sourcePart.ints[2], x + 22, yy, w - 44, 22, MUTED, 14);
            yy = this.wrap(g, "frame " + (this.sourceF0 - off) + " → " + (this.sourceF0 + this.sourceFrames - off)
                    + "   ·   value " + this.sourcePart.moves[this.sourceRow][1] + " → "
                    + this.sourcePart.moves[this.sourceRow + 1][1], x + 22, yy, w - 44, 22, MUTED, 14);
            yy = this.wrap(g, "ease " + e + " " + MaanimEasingPage.easeName(e)
                    + (e == 0 || e == 3 ? "" : "   ·   parameter " + p), x + 22, yy, w - 44, 22, MUTED, 14);
            yy = this.wrap(g, "moves = [" + (this.sourcePart.moves[this.sourceRow][0] - off) + ", "
                    + this.sourcePart.moves[this.sourceRow][1] + ", " + e + ", " + p + "]",
                    x + 22, yy, w - 44, 22, MUTED, 13);
            yy += 6;
            yy = this.wrap(g, str(same ? "easevisapplied" : "easevismanual",
                    same ? "Showing the selected maanim segment." : "Controls were edited: showing a manual preview."),
                    x + 22, yy, w - 44, 22, same ? CYAN : GOLD, 14);
        } else {
            yy = this.wrap(g, str("easevisnosource", ""), x + 22, yy, w - 44, 24, TEXT, 15);
        }
        if (h >= 520) {

            yy += 16;
            g.setColor(CARD_EDGE);
            g.drawLine(x + 22, yy, x + w - 22, yy);
            yy += 26;
            yy = this.wrap(g, str("easevistracks", ""), x + 22, yy, w - 44, 22, MUTED, 13);
            yy += 10;
            this.wrap(g, str("easevishelp", ""), x + 22, yy, w - 44, 22, MUTED, 13);
            this.paintMotionPreview(g, x, y, w, h, yy);
        }
    }

    private void paintMotionView(Graphics2D g, int x, int y, int w, int h) {
        try {
            this.card(g, x, y, w, h);
            this.title(g, str("easevismotiontitle", "Motion preview"), x + 22, y + 32);
            String[] modeFallback = {"Motion item only", "Part: all motion items", "Part + parent chain",
                "Whole animation (current state)"};
            String[] modeKeys = {"easevismode0", "easevismode1", "easevismode2", "easevismode3"};
            int mode = Math.max(0, Math.min(3, this.previewMode));
            String modeName = str(modeKeys[mode], modeFallback[mode]);
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.setColor(CYAN);
            int mw = g.getFontMetrics().stringWidth(modeName);
            g.drawString(modeName, x + w - 22 - mw, y + 32);
            int vx = x + 16, vy = y + 46, vw = w - 32, vh = h - 82;
            g.setColor(new Color(0x0b111a));
            g.fillRoundRect(vx, vy, vw, vh, 12, 12);
            Graphics2D vg = (Graphics2D)g.create();
            try {
                vg.clip(new java.awt.geom.RoundRectangle2D.Float((float)vx, (float)vy, (float)vw,
                        (float)vh, 12.0f, 12.0f));
                vg.translate(vx, vy);
                boolean drawn = EasingMotionPreview.draw(vg, this.sourceAE, this.sourceMa,
                        this.sourcePart, mode, this.motionFrame(), vw, vh);
                if (!drawn) {
                    vg.setColor(new Color(0x101b2b));
                    vg.fillRect(0, 0, vw, vh);
                    if (mode <= 1) {
                        this.paintSchematic(vg, vw, vh);
                    } else {
                        String note = str("easevismotionnosrc",
                                "No source animation loaded: Parent and whole-animation previews need a segment opened from the animation editor.");
                        this.wrap(vg, note, 22, 36, vw - 44, 22, MUTED, 14);
                    }
                }
            } finally {
                vg.dispose();
            }
            g.setColor(new Color(0x3c4d68));
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(vx, vy, vw, vh, 12, 12);
            try {
                int fr = Math.max(1, this.frames);
                int cur = Math.max(0, Math.min(fr, Math.round(this.previewPos)));
                String badge;
                if (mode == EasingMotionPreview.MODE_FULL && this.sourceMa != null) {
                    int smax = Math.max(1, this.sourceMa.max);
                    badge = "state f " + Math.round(this.motionFrame()) + " / " + smax + "   v " + this.valueAt(cur);
                } else {
                    badge = "f " + cur + " / " + fr + "   v " + this.valueAt(cur);
                }
                g.setFont(new Font("SansSerif", Font.BOLD, 12));
                g.setColor(new Color(255, 207, 106));
                g.drawString(badge, vx + 12, vy + 20);
            } catch (Throwable th) {
            }
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(MUTED);
            g.drawString(str("easevismotionhint", "Drag the charts or scrub the timeline to step frame by frame"),
                    x + 22, y + h - 12);
        } catch (Throwable th) {
        }
    }

    private float sourceFrame() {
        try {
            if (this.sourcePart != null && this.sourceRow >= 0 && this.sourcePart.moves != null
                    && this.sourceRow < this.sourcePart.moves.length)
                /*
                 * Moves loaded from a maanim are shifted when the part starts at a negative frame
                 * and the shift is stored in Part.off. The preview time is the raw frame
                 * coordinate, so it must subtract off again (it may be negative).
                 */
                return (float)(this.sourcePart.moves[this.sourceRow][0] - this.sourcePart.off)
                        + this.previewPos;
        } catch (Throwable th) {
        }
        return this.previewPos;
    }

    private float motionFrame() {
        try {
            if (this.previewMode == EasingMotionPreview.MODE_FULL && this.sourceMa != null) {
                float fr = (float)Math.max(1, this.frames);
                return this.previewPos / fr * (float)Math.max(1, this.sourceMa.max);
            }
        } catch (Throwable th) {
        }
        return this.sourceFrame();
    }

    private void paintSchematic(Graphics2D g, int w, int h) {
        try {
            int fr = Math.max(1, this.frames);
            float pos = Math.max(0.0f, Math.min((float)fr, this.previewPos));
            int cur = Math.round(pos);
            int val = this.valueAt(cur);
            int lo = Math.min(this.startValue, this.endValue);
            int hi = Math.max(this.startValue, this.endValue);
            if (lo == hi) {
                lo -= 1;
                hi += 1;
            }
            int x0 = 38, x1 = w - 38, cy = h / 2;
            g.setColor(new Color(0x243145));
            g.fillRoundRect(x0, cy - 4, x1 - x0, 8, 8, 8);
            g.setColor(new Color(0x3c4d68));
            g.drawRoundRect(x0, cy - 4, x1 - x0, 8, 8, 8);
            float f = MaanimEasingPage.clamp01((float)(val - lo) / (float)Math.max(1, hi - lo));
            int mx = x0 + Math.round(f * (float)(x1 - x0));
            g.setColor(new Color(192, 166, 255, 55));
            g.fillOval(mx - 26, cy - 26, 52, 52);
            g.setColor(new Color(0xb0a0e8));
            g.fillRoundRect(mx - 22, cy - 22, 44, 44, 10, 10);
            g.setColor(new Color(255, 252, 240));
            g.fillOval(mx - 4, cy - 4, 8, 8);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(MUTED);
            String read = "f " + cur + " / " + fr + "   v " + val;
            g.drawString(read, x0, 26);
            g.drawString(str("easevispreviewmotionhint", "Follows the selected track's real value"), x0, h - 16);
        } catch (Throwable th) {
        }
    }

    private void paintMotionPreview(Graphics2D g, int x, int y, int w, int h, int textBottom) {
        try {
            int my = Math.max(textBottom + 16, y + h - 200);
            if (my > y + h - 150)
                return;
            int x0 = x + 26;
            int x1 = x + w - 26;
            int ry = my + 68;
            int fr = Math.max(1, this.frames);
            int cur = Math.max(0, Math.min(fr, Math.round(this.previewPos)));

            int lo = Math.min(this.startValue, this.endValue);
            int hi = Math.max(this.startValue, this.endValue);
            int steps = Math.min(fr, 120);
            for (int i = 0; i <= steps; ++i) {
                int f = Math.round((float)i * fr / (float)Math.max(1, steps));
                int v = this.valueAt(f);
                lo = Math.min(lo, v);
                hi = Math.max(hi, v);
            }
            if (lo == hi) {
                lo -= 1;
                hi += 1;
            }
            int val = this.valueAt(cur);
            int prev = this.valueAt(Math.max(0, cur - 1));
            int delta = val - prev;
            g.setColor(CARD_EDGE);
            g.setStroke(new BasicStroke(1.0f));
            g.drawLine(x0, my - 9, x1, my - 9);
            g.setColor(TEXT);
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.drawString(str("easevispreviewmotion", "Motion sample (actual output)"), x0, my + 12);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(MUTED);
            int track = this.sourcePart != null && this.sourceRow >= 0 ? this.sourcePart.ints[1] : 4;
            g.drawString(MaanimEasingPage.trackName(track) + "   ·   " + str("easevispreviewmotionhint",
                    "Follows the selected track's real value"), x0, my + 30);

            g.setColor(new Color(0x243145));
            g.fillRoundRect(x0, ry - 7, x1 - x0, 14, 14, 14);
            g.setColor(new Color(0x3c4d68));
            g.drawRoundRect(x0, ry - 7, x1 - x0, 14, 14, 14);
            g.setColor(new Color(0x62738c));
            g.drawLine(x0, ry - 14, x0, ry + 14);
            g.drawLine(x1, ry - 14, x1, ry + 14);
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.setColor(MUTED);
            g.drawString(String.valueOf(this.startValue), x0, ry + 28);
            String endS = String.valueOf(this.endValue);
            g.drawString(endS, x1 - g.getFontMetrics().stringWidth(endS), ry + 28);

            for (int back = 4; back >= 1; --back) {
                int tf = cur - back;
                if (tf < 0)
                    continue;
                float f = (float)(this.valueAt(tf) - lo) / (float)Math.max(1, hi - lo);
                int tx = x0 + Math.round(MaanimEasingPage.clamp01(f) * (float)(x1 - x0));
                g.setColor(new Color(127, 231, 255, 24 + (4 - back) * 22));
                int rr = 7 - back;
                if (rr > 0)
                    g.fillOval(tx - rr, ry - rr, rr * 2, rr * 2);
            }
            float frac = MaanimEasingPage.clamp01((float)(val - lo) / (float)Math.max(1, hi - lo));
            int mx = x0 + Math.round(frac * (float)(x1 - x0));
            g.setColor(new Color(192, 166, 255, 45));
            g.fillOval(mx - 17, ry - 17, 34, 34);
            g.setColor(new Color(192, 166, 255, 115));
            g.fillOval(mx - 11, ry - 11, 22, 22);
            g.setColor(ACCENT);
            g.fillOval(mx - 7, ry - 7, 14, 14);
            g.setColor(new Color(255, 252, 240));
            g.fillOval(mx - 2, ry - 2, 4, 4);
            String read = "f " + cur + " / " + fr + "   v " + val + "   Δ " + (delta > 0 ? "+" : "") + delta;
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.setColor(GOLD);
            int rw = g.getFontMetrics().stringWidth(read);
            g.drawString(read, Math.min(x1 - rw, Math.max(x0, mx - rw / 2)), ry - 20);
        } catch (Throwable th) {
        }
    }

    private int wrap(Graphics2D g, String text, int x, int y, int maxW, int lineH, Color col, int size) {
        if (text == null || text.isEmpty())
            return y;
        if (text.indexOf("\\n") >= 0)
            text = text.replace("\\n", "\n");
        g.setFont(new Font("SansSerif", Font.PLAIN, size));
        g.setColor(col);
        FontMetrics fm = g.getFontMetrics();
        String[] paragraphs = text.split("\\n");
        int yy = y;
        for (String para : paragraphs) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < para.length(); ++i) {
                char c = para.charAt(i);
                String cand = line.toString() + c;
                if (fm.stringWidth(cand) > maxW && line.length() > 0) {
                    g.drawString(line.toString(), x, yy);
                    yy += lineH;
                    line.setLength(0);
                }
                line.append(c);
            }
            if (line.length() > 0) {
                g.drawString(line.toString(), x, yy);
                yy += lineH;
            } else {
                yy += lineH / 2;
            }
        }
        return yy;
    }

    @Override
    public void mouseClicked(MouseEvent e) {
    }

    private static int chartZone(int mx, int my) {
        if (mx >= 88 && mx <= 896 && my >= 90 && my <= 378)
            return 1;
        if (mx >= 100 && mx <= 898 && my >= 524 && my <= 772)
            return 2;
        return 0;
    }

    private void scrubTo(int zone, int mx) {
        try {
            if (this.page == null || zone == 0)
                return;
            float t;
            if (zone == 1)
                t = MaanimEasingPage.clamp01((float)(mx - 88) / 808.0f);
            else
                t = MaanimEasingPage.clamp01((float)(mx - 100) / 798.0f);
            this.page.scrubPreviewFrame(Math.round(t * (float)Math.max(1, this.frames)));
            this.repaint();
        } catch (Throwable th) {
        }
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (e == null || e.getButton() != MouseEvent.BUTTON1)
            return;
        int cw0 = this.getWidth();
        int ch0 = this.getHeight();
        if (cw0 <= 0 || ch0 <= 0)
            return;
        int mx = (int)Math.round(e.getX() * 1620.0 / cw0);
        int my = (int)Math.round(e.getY() * 1140.0 / ch0);
        int zone = chartZone(mx, my);
        if (zone > 0) {
            this.scrubZone = zone;
            this.scrubTo(zone, mx);
        }
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        if (this.scrubZone == 0 || e == null)
            return;
        int cw0 = this.getWidth();
        int ch0 = this.getHeight();
        if (cw0 <= 0 || ch0 <= 0)
            return;
        int mx = (int)Math.round(e.getX() * 1620.0 / cw0);
        this.scrubTo(this.scrubZone, mx);
    }

    @Override
    public void mouseMoved(MouseEvent e) {
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (this.scrubZone != 0) {
            this.scrubZone = 0;
            return;
        }
        if (this.page == null)
            return;
        int cw0 = this.getWidth();
        int ch0 = this.getHeight();
        if (cw0 <= 0 || ch0 <= 0)
            return;
        int mx = (int)Math.round(e.getX() * 1620.0 / cw0);
        int my = (int)Math.round(e.getY() * 1140.0 / ch0);
        for (int i = 0; i < this.hypoHit.length; ++i) {
            if (this.hypoHit[i] != null && this.hypoHit[i].contains(mx, my)) {
                this.page.applyVariant(i);
                return;
            }
        }
        int[] vals = sweepValues(this.ease);
        if (vals == null)
            return;
        int x = 14;
        int y = 838;
        int w = 920;
        int h = 288;
        int gap = 8;
        int cw = (w - 28 - gap * (vals.length - 1)) / vals.length;
        int top = y + 46;
        int ch = h - 70;
        for (int i = 0; i < vals.length; ++i) {
            int cx = x + 14 + i * (cw + gap);
            if (mx >= cx && mx <= cx + cw && my >= top && my <= top + ch) {
                this.page.applySweepParam(vals[i]);
                return;
            }
        }
    }

    @Override
    public void mouseEntered(MouseEvent e) {
    }

    @Override
    public void mouseExited(MouseEvent e) {
    }
}
