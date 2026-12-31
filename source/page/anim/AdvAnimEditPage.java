/*
 * Decompiled with CFR 0.152.
 */
package page.anim;

import common.CommonStatic;
import common.util.anim.AnimCE;
import common.util.anim.AnimU;
import common.util.anim.EAnimD;
import common.util.anim.EPart;
import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.awt.Canvas;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Hashtable;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTree;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import main.Opts;
import page.JBTN;
import page.JL;
import page.JTF;
import page.JTG;
import page.MainLocale;
import page.Page;
import page.anim.AnimBox;
import page.anim.MMTree;
import page.anim.MaAnimEditTable;
import page.anim.PartEditTable;
import page.anim.TreeCont;
import utilpc.OutlineText;

public class AdvAnimEditPage
extends Page
implements TreeCont {
    private static final long serialVersionUID = 1L;
    private static final float res = 0.95f;
    private static final String[] mod = new String[]{"0 parent", "1 id", "2 sprite", "3 z-order", "4 pos-x", "5 pos-y", "6 pivot-x", "7 pivot-y", "8 scale", "9 scale-x", "10 scale-y", "11 angle", "12 opacity", "13 horizontal flip", "14 vertical flip", "50 extendX", "52 extendY", "53 mult scale"};
    private final JBTN back = new JBTN(0, "back");
    private final JBTN tlopen = new JBTN(0, "animtimeline");
    /* PNG / GIF export entry for the current animation / state */
    private final JBTN animExport = new JBTN(0, "animexportbtn");
    private AnimGifExportDialog exportDialog;
    private AnimTimelineDialog tldlg;
    private final JTree jlm = new JTree();
    private final JScrollPane jspm = new JScrollPane(this.jlm);
    private final JList<String> jlv = new JList<String>(mod);
    private final JScrollPane jspv = new JScrollPane(this.jlv);
    private final MaAnimEditTable maet = new MaAnimEditTable(this);
    private final JScrollPane jspma = new JScrollPane(this.maet);
    private final PartEditTable mpet = new PartEditTable(this);
    private final JScrollPane jspmp = new JScrollPane(this.mpet);
    private final JTG jtb = new JTG(0, "pause");
    private final JBTN nex = new JBTN(0, "nextf");
    private final JSlider jtl = new JSlider();
    private final AnimBox ab = AnimBox.getInstance();
    private final JBTN addp = new JBTN(0, "add");
    private final JBTN remp = new JBTN(0, "rem");
    private final JBTN addl = new JBTN(0, "addl");
    private final JBTN reml = new JBTN(0, "reml");
    private final JBTN same = new JBTN(0, "same");
    private final JBTN clea = new JBTN(0, "clean");
    private final JBTN sort = new JBTN(0, "sort");
    private final JBTN keep = new JBTN(0, "keep");
    private final JBTN appl = new JBTN(0, "apply");
    private final JBTN show = new JBTN(0, "showa");
    private final JBTN time = new JBTN(0, "time");
    private final JBTN revt = new JBTN(0, "revt");
    private final JBTN polish = new JBTN(0, "polish");
    private final JBTN merge = new JBTN(0, "merge");
    private final JBTN addfs = new JBTN(0, "addfs");
    private final JTF jstfs = new JTF();
    private final JBTN addvs = new JBTN(0, "addvs");
    private final JTF jstvs = new JTF();
    private final JBTN trimfs = new JBTN(0, "trim");
    private final JTF jtrim = new JTF();
    private final JBTN rcam = new JBTN(0, "rescam");
    private final JBTN rzom = new JBTN(0, "reszom");
    private final JBTN conn = new JBTN(0, "newscale");
    private final JBTN cono = new JBTN(0, "oldscale");
    private final JBTN shift = new JBTN(0, "shiftparts");
    private final JTF tshift = new JTF();
    private final JL lkip = new JL();
    private final JL inft = new JL();
    private final JL inff = new JL();
    private final JL infv = new JL();
    private final JL infm = new JL();
    private final JTG lmul = new JTG(0, "setspeed");
    private final JTF tmul = new JTF();
    private final AnimCE ac;
    private final AnimU.UType animID;
    private final MMTree mmt;
    private Point p = null;
    private boolean pause;
    private boolean changing;
    private Part[] keeps;
    private Point dragStart = null;
    private float dragStartVal = 0.0f;
    private int dragCode = -1;
    private Part dragPart = null;
    private int dragFrame = 0;
    private boolean dragDirty = false;
    /** R63: last applied original-animation-system state */
    private boolean vanillaApplied;

    public AdvAnimEditPage(Page p, AnimCE anim, AnimU.UType id) {
        super(p);
        this.ac = anim;
        this.animID = id;
        AnimPreview.clear();
        this.mmt = new MMTree(this, this.ac, this.jlm);
        this.ini();
        this.applyVanillaMode();
        if (AnimProductionMode.vanilla()) {
            /* the advanced editor is available only outside the original animation system;
             * If it is opened directly anyway, bounce back to the classic animation editor. */
            this.redirectToClassicIfVanilla();
        }
    }

    @Override
    protected void renew() {
        if (AnimProductionMode.vanilla()) {
            this.redirectToClassicIfVanilla();
            return;
        }
        this.applyVanillaMode();
    }

    private void redirectToClassicIfVanilla() {
        if (!AnimProductionMode.vanilla() || page.MainFrame.F == null)
            return;
        SwingUtilities.invokeLater(() -> {
            if (page.MainFrame.F != null && page.MainFrame.getPanel() == this) {
                this.changePanel(new MaAnimEditPage(this.getFront()));
            }
        });
    }

    /**
     * R63: should the advanced editor ever be shown in original-system mode (e.g. constructed
     * directly without a MainFrame), its timeline / export entries are hidden.
     */
    private void applyVanillaMode() {
        boolean vanilla = AnimProductionMode.vanilla();
        if (this.vanillaApplied == vanilla) {
            return;
        }
        this.vanillaApplied = vanilla;
        this.tlopen.setVisible(!vanilla);
        this.animExport.setVisible(!vanilla);
        if (vanilla) {
            this.closeExportDialog();
            if (this.tldlg != null && this.tldlg.isDisplayable()) {
                this.tldlg.setVisible(false);
            }
        }
        this.revalidate();
        this.repaint();
    }

    @Override
    protected JButton getBackButton() {
        return this.back;
    }

    @Override
    public void removeNotify() {
        this.closeExportDialog();
        super.removeNotify();
    }

    @Override
    public void callBack(Object o) {
        if (o instanceof int[]) {
            this.change((int[])o, rs -> {
                if (rs[0] == 0) {
                    this.maet.setRowSelectionInterval(rs[1], rs[2]);
                    this.setC(rs[1]);
                } else {
                    this.mpet.setRowSelectionInterval(rs[1], rs[2]);
                    this.setD(rs[1]);
                }
            });
        }
        float time = this.ab.getEntity() == null ? 0.0f : this.ab.getEntity().ind();
        this.ab.setEntity(this.ac.getEAnim(this.animID));
        this.animExport.setEnabled(this.ac != null);
        this.ab.getEntity().setTime(time);
    }

    @Override
    public void collapse() {
        this.selectTree(false);
    }

    @Override
    public void expand() {
        this.selectTree(false);
    }

    public void selectTree(boolean bv) {
        if (this.isAdj()) {
            return;
        }
        boolean exp = this.jlm.isExpanded(this.jlm.getSelectionPath());
        Object o = this.jlm.getLastSelectedPathComponent();
        if (o == null) {
            return;
        }
        String str = o.toString();
        int ind = CommonStatic.parseIntN(str.split(" - ")[0]);
        ArrayList<Integer> ses = new ArrayList<Integer>();
        int i = 0;
        while (i < this.maet.ma.n) {
            Part p = this.maet.ma.parts[i];
            if (p.ints[0] == ind && (!bv || this.jlv.isSelectedIndex(p.ints[1]))) {
                ses.add(i);
            }
            ++i;
        }
        if (!exp) {
            this.mmt.nav(ind, xnd -> {
                int i2 = 0;
                while (i2 < this.maet.ma.n) {
                    Part p = this.maet.ma.parts[i2];
                    if (p.ints[0] == xnd && (!bv || this.jlv.isSelectedIndex(p.ints[1]))) {
                        ses.add(i2);
                    }
                    ++i2;
                }
                return true;
            });
        }
        this.mmt.setAdjusting(true);
        this.setCs(ses);
        this.mmt.setAdjusting(false);
        this.ab.setSele(ind);
    }

    @Override
    protected void mouseDragged(MouseEvent e) {
        if (this.dragPart != null) {
            this.dragUpdate(Page.previewEvent(e, (java.awt.Component)(Object)this.ab));
            return;
        }
        if (this.p == null) {
            return;
        }
        Point cur = Page.previewPoint(e, (java.awt.Component)(Object)this.ab);
        AnimBox.ori.x += (float)(this.p.x - cur.x);
        AnimBox.ori.y += (float)(this.p.y - cur.y);
        this.p = cur;
    }

    @Override
    protected void mousePressed(MouseEvent e) {
        if (!Page.isPreviewMouse(e, this.ab)) {
            return;
        }
        Point pt = Page.previewPoint(e, (java.awt.Component)(Object)this.ab);
        if (SwingUtilities.isRightMouseButton(e)) {
            this.dragBegin(pt);
            return;
        }
        this.p = pt;
    }

    @Override
    protected void mouseReleased(MouseEvent e) {
        if (this.dragPart != null) {
            boolean dirty = this.dragDirty;
            this.dragPart = null;
            this.dragStart = null;
            this.dragCode = -1;
            this.dragDirty = false;
            if (dirty && this.ac != null) {
                this.ac.unSave("drag part");
                this.callBack(null);
            }
            return;
        }
        this.p = null;
    }

    /*
     * Right-button dragging: 4/5 = Pos-x/y, 6/7 = Pivot-x/y, 11 = Angle.
     * A keyframe is created on the current (integer) frame when it does not exist yet.
     */
    private void dragBegin(Point p) {
        EAnimD<?> ent = this.ab.getEntity();
        Part part = this.mpet.part;
        if (part == null) {
            int row = this.maet.getSelectedRow();
            if (row >= 0 && this.maet.ma != null && row < this.maet.ma.parts.length) {
                part = this.maet.ma.parts[row];
            }
        }
        if (ent == null || part == null) {
            return;
        }
        int code = part.ints[1];
        if (code != 4 && code != 5 && code != 6 && code != 7 && code != 8 && code != 9 && code != 10 && code != 11) {
            return;
        }
        if (part.ints[0] < 0 || part.ints[0] >= ent.ent.length) {
            return;
        }
        if (AnimPreview.isLocked(part.ints[0])) {
            return;
        }
        this.dragPart = part;
        this.dragCode = code;
        this.dragStart = p;
        this.dragFrame = EditHead.dragKeyFrame(ent.ind(), ent.len(),
                CommonStatic.getConfig().animDragWrap, CommonStatic.getConfig().animDragSnapNext);
        /*
         * Start from the raw keyframe value of the track (same wrap/repeat/interpolation rules as
         * the preview), not EPart.getValRaw. getValRaw returns the rendered value with the base
         * angle/position/scale already applied, so scale and angle jumped on every drag (and
         * compounded between drags). See AnimTimeTools.rawValueAt.
         */
        common.util.anim.MaModel mm = this.mpet.anim == null ? null : this.mpet.anim.mamodel;
        this.dragStartVal = AnimTimeTools.rawValueAt(this.mpet.ma, part,
                (float)this.dragFrame, mm);
        /*
         * R182: right-pressing an existing keyframe must reveal it immediately, even if the user
         * never moves the mouse (no value change follows). setKeyValue also reveals on every path
         * (including the unchanged-value early return) for drags that do reach it.
         */
        if (AdvAnimEditPage.hasKeyAt(part, this.dragFrame))
            this.revealTarget(part, this.dragFrame);
    }

    /** R182: true when this track already has a keyframe at the given effective frame. */
    private static boolean hasKeyAt(Part part, int effFrame) {
        if (part == null || part.moves == null)
            return false;
        int lim = Math.min(part.n, part.moves.length);
        for (int r = 0; r < lim; ++r)
            if (part.moves[r] != null && part.moves[r][0] - part.off == effFrame)
                return true;
        return false;
    }

    private void dragUpdate(MouseEvent e) {
        Part part = this.dragPart;
        if (part == null || this.dragStart == null) {
            return;
        }
        float siz = this.ab.getSiz();
        if (siz < 0.01f) {
            siz = 1.0f;
        }
        int dx = e.getX() - this.dragStart.x;
        int dy = e.getY() - this.dragStart.y;
        float mult = e.isShiftDown() ? 0.1f : 1.0f;
        float val = this.dragStartVal;
        if (this.dragCode == 4 || this.dragCode == 6) {
            val += (float)dx * mult / siz;
        } else if (this.dragCode == 5 || this.dragCode == 7) {
            val += (float)dy * mult / siz;
        } else if (this.dragCode == 8 || this.dragCode == 9) {
            val += (float)dx * 3.0f * mult / siz;
        } else if (this.dragCode == 10) {
            val += (float)dy * 3.0f * mult / siz;
        } else if (this.dragCode == 11) {
            /*
             * World (0,0) is drawn at (canvasW/2 - ori.x, canvasH*3/4 - ori.y) in preview-local
             * coordinates; measuring around -ori alone put the rotation centre at the canvas
             * corner and distorted the angle delta when the preview is not at (0,0).
             */
            java.awt.Component cv = (java.awt.Component)(Object)this.ab;
            float pcx = cv.getWidth() / 2.0f - AnimBox.ori.x;
            float pcy = cv.getHeight() * 0.75f - AnimBox.ori.y;
            double a0 = Math.atan2(this.dragStart.y - pcy, this.dragStart.x - pcx);
            double a1 = Math.atan2(e.getY() - pcy, e.getX() - pcx);
            int unit = 3600;
            if (this.mpet.anim != null && this.mpet.anim.mamodel != null) {
                unit = this.mpet.anim.mamodel.ints[1];
            }
            val += (float)((a1 - a0) / (Math.PI * 2.0) * (double)unit) * mult;
        } else {
            return;
        }
        this.dragDirty = true;
        this.setKeyValue(part, this.dragFrame, Math.round(val), e.isControlDown());
    }

    private void setKeyValue(Part part, int frame, int value, boolean snap) {
        int v = snap ? Math.round((float)value / 10.0f) * 10 : value;
        /* tables/timeline/dragFrame are effective frames; Part.moves stores raw frames. */
        int rawFrame = AnimTimeTools.rawFrameFor(part, frame);
        int idx = -1;
        int i = 0;
        while (i < part.n) {
            if (part.moves[i][0] == rawFrame) {
                idx = i;
                break;
            }
            ++i;
        }
        if (idx >= 0) {
            if (part.moves[idx][1] == v) {
                /* R182: an unchanged existing key still jumps the keyframe table to its row. */
                this.revealTarget(part, frame);
                return;
            }
            part.moves[idx][1] = v;
        } else {
            int pos = 0;
            while (pos < part.n && part.moves[pos][0] < rawFrame) {
                ++pos;
            }
            int ez = 1;
            int ep = 0;
            if (pos > 0) {
                ez = part.moves[pos - 1][2];
                ep = part.moves[pos - 1][3];
            }
            int[][] nm = new int[part.n + 1][];
            System.arraycopy(part.moves, 0, nm, 0, pos);
            nm[pos] = new int[]{rawFrame, v, ez, ep};
            System.arraycopy(part.moves, pos, nm, pos + 1, part.n - pos);
            part.moves = nm;
            ++part.n;
        }
        part.validate();
        MaAnim ma = this.maet.ma;
        if (ma != null) {
            ma.validate();
        }
        this.callBack(null);
        this.revealTarget(part, frame);
    }

    /**
     * Right-drag inserted an intermediate key or edited the key at the current frame: reveal the
     * target in the right-hand work area (select + scroll the part row and the keyframe row) so
     * the edited frame is immediately visible instead of leaving the table on an older row.
     *
     * <p>R182: the dragged part is resolved in dragBegin from mpet.part, the part-row selection or
     * the model tree, so mpet can be showing a different part (or none) when the user right-presses
     * an existing key. The old code only called setC when the part-row selection differed, then
     * bailed out on {@code mpet.part == null}, so the table never jumped in that fallback case.
     * Rebuild mpet from the resolved part identity and always scroll the part row into view, even
     * when it was already selected but scrolled off-screen.</p>
     */
    private void revealTarget(Part part, int effFrame) {
        if (part == null || this.maet.ma == null || this.maet.ma.parts == null)
            return;
        int pi = -1;
        int plim = Math.min(this.maet.ma.n, this.maet.ma.parts.length);
        for (int i = 0; i < plim; ++i) {
            if (this.maet.ma.parts[i] == part) {
                pi = i;
                break;
            }
        }
        if (pi < 0)
            return;
        boolean repair = this.mpet.part != part || this.mpet.ma != this.maet.ma
                || this.mpet.anim != this.maet.anim || this.maet.getSelectedRow() != pi;
        if (repair) {
            final int partRow = pi;
            this.change(0, x -> {
                this.maet.setRowSelectionInterval(partRow, partRow);
                this.maet.scrollRectToVisible(this.maet.getCellRect(partRow, 0, true));
                this.setC(partRow);
            });
        } else {
            this.maet.scrollRectToVisible(this.maet.getCellRect(pi, 0, true));
        }
        /* Look the row up on the resolved dragged part itself (never on a possibly stale mpet.part). */
        Part cur = part;
        int row = -1;
        int lim = Math.min(cur.n, cur.moves.length);
        for (int r = 0; r < lim; ++r) {
            if (cur.moves[r] != null && cur.moves[r][0] - cur.off == effFrame) {
                row = r;
                break;
            }
        }
        if (row < 0)
            return;
        if (this.mpet.getSelectedRow() != row) {
            this.mpet.setRowSelectionInterval(row, row);
        }
        this.setD(row);
        this.mpet.scrollRectToVisible(this.mpet.getCellRect(row, 0, true));
    }

    @Override
    protected void mouseWheel(MouseEvent e) {
        if (!Page.isPreviewMouse(e, this.ab)) {
            return;
        }
        MouseWheelEvent mwe = (MouseWheelEvent)e;
        float d = (float)mwe.getPreciseWheelRotation();
        this.ab.setSiz(this.ab.getSiz() * (float)Math.pow(0.95f, d));
    }

    @Override
    protected synchronized void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        AdvAnimEditPage.set(this.back, x, y, 0, 0, 200, 50);
        AdvAnimEditPage.set(this.tlopen, x, y, 200, 0, 300, 50);
        /* R77: the right-hand action panel is reflowed into a 4-column grid (1300..2230) so
         * buttons never truncate, the two scaling conversions get 280px, and the info boxes
         * sit in one clean row above the keyframe table. */
        AdvAnimEditPage.set(this.addp, x, y, 300, 750, 200, 50);
        AdvAnimEditPage.set(this.remp, x, y, 300, 800, 200, 50);
        AdvAnimEditPage.set(this.lmul, x, y, 300, 650, 200, 50);
        AdvAnimEditPage.set(this.tmul, x, y, 300, 700, 200, 50);
        AdvAnimEditPage.set(this.jspv, x, y, 300, 850, 200, 400);
        AdvAnimEditPage.set(this.jspma, x, y, 500, 650, 900, 600);
        AdvAnimEditPage.set(this.jspmp, x, y, 1400, 650, 850, 600);
        AdvAnimEditPage.set(this.jspm, x, y, 0, 50, 300, 1200);
        AdvAnimEditPage.set((java.awt.Component)((Object)this.ab), x, y, 300, 50, 1000, 500);
        AdvAnimEditPage.set(this.jtl, x, y, 300, 550, 900, 100);
        AdvAnimEditPage.set(this.jtb, x, y, 1200, 550, 200, 50);
        AdvAnimEditPage.set(this.nex, x, y, 1200, 600, 200, 50);
        AdvAnimEditPage.set(this.same, x, y, 1300, 50, 200, 46);
        AdvAnimEditPage.set(this.sort, x, y, 1300, 102, 200, 46);
        AdvAnimEditPage.set(this.clea, x, y, 1300, 154, 200, 46);
        AdvAnimEditPage.set(this.time, x, y, 1300, 206, 200, 46);
        AdvAnimEditPage.set(this.revt, x, y, 1510, 206, 200, 46);
        AdvAnimEditPage.set(this.keep, x, y, 1510, 50, 200, 46);
        AdvAnimEditPage.set(this.appl, x, y, 1510, 102, 200, 46);
        AdvAnimEditPage.set(this.show, x, y, 1510, 154, 200, 46);
        AdvAnimEditPage.set(this.conn, x, y, 1950, 50, 280, 46);
        AdvAnimEditPage.set(this.cono, x, y, 1950, 102, 280, 46);
        AdvAnimEditPage.set(this.shift, x, y, 1300, 258, 200, 46);
        AdvAnimEditPage.set(this.tshift, x, y, 1510, 258, 200, 46);
        AdvAnimEditPage.set(this.rcam, x, y, 1720, 258, 200, 46);
        AdvAnimEditPage.set(this.rzom, x, y, 1950, 258, 280, 46);
        AdvAnimEditPage.set(this.polish, x, y, 1720, 206, 200, 46);
        AdvAnimEditPage.set(this.merge, x, y, 1950, 206, 280, 46);
        AdvAnimEditPage.set(this.addfs, x, y, 1300, 310, 200, 46);
        AdvAnimEditPage.set(this.jstfs, x, y, 1510, 310, 200, 46);
        AdvAnimEditPage.set(this.trimfs, x, y, 1720, 310, 200, 46);
        AdvAnimEditPage.set(this.jtrim, x, y, 1950, 310, 280, 46);
        AdvAnimEditPage.set(this.addvs, x, y, 1300, 362, 200, 46);
        AdvAnimEditPage.set(this.jstvs, x, y, 1510, 362, 200, 46);
        AdvAnimEditPage.set(this.addl, x, y, 1300, 466, 200, 46);
        AdvAnimEditPage.set(this.reml, x, y, 1510, 466, 200, 46);
        AdvAnimEditPage.set(this.lkip, x, y, 1720, 466, 510, 46);
        AdvAnimEditPage.set(this.animExport, x, y, 1950, 154, 280, 46);
        AdvAnimEditPage.set(this.inft, x, y, 1420, 518, 195, 44);
        AdvAnimEditPage.set(this.inff, x, y, 1625, 518, 195, 44);
        AdvAnimEditPage.set(this.infv, x, y, 1830, 518, 195, 44);
        AdvAnimEditPage.set(this.infm, x, y, 2035, 518, 195, 44);
        this.shift.setToolTipText(MainLocale.getLoc(0, "shiftpartstip"));
        this.maet.setRowHeight(AdvAnimEditPage.size(x, y, 50));
        this.mpet.setRowHeight(AdvAnimEditPage.size(x, y, 50));
    }

    @Override
    public synchronized void onTimer(int t) {
        super.onTimer(t);
        this.applyVanillaMode();
        this.ab.draw();
        if (!this.pause) {
            this.eupdate();
        }
        if (this.ab.getEntity() != null && this.mpet.part != null) {
            Part p = this.mpet.part;
            EPart ep = this.ab.getEntity().ent[p.ints[0]];
            this.inft.setText(String.valueOf(Page.get(0, "curframe")) + ": " + this.ab.getEntity().ind());
            this.inff.setText(String.valueOf(Page.get(0, "pframe")) + ": " + (p.frame - (float)p.off));
            this.infv.setText(String.valueOf(Page.get(0, "curvalue")) + ": " + ep.getVal(p.ints[1]));
            this.infm.setText(String.valueOf(Page.get(0, "pvalue")) + ": " + p.vd);
        } else {
            this.setInfoPlaceholders();
        }
        if (this.ab.getEntity() != null)
            this.mpet.setPlayhead(Math.round(this.ab.getEntity().ind()));
        if (this.ab.getEntity() != null)
            AnimPreview.apply(this.ab.getEntity());
        try {
            CommonStatic.Config ocfg = CommonStatic.getConfig();
            int pc = ocfg == null ? 1 : Math.max(1, Math.min(3, ocfg.onionPrevCount));
            int nc = ocfg == null ? 1 : Math.max(1, Math.min(3, ocfg.onionNextCount));
            EditHead.updateOnionKeyframes(this.mpet.part,
                    this.ab.getEntity() == null ? 0.0f : this.ab.getEntity().ind(), pc, nc);
            EditHead.onionRefFrame = -1;
        } catch (Throwable th) {
        }
        this.tlopen.setEnabled(this.maet.ma != null);
        this.syncTimelineDialog();
    }

    /*
     * shared PNG / GIF export dialog for the advanced animation editor. The state of this
     * editor (animID) is the initial state; the dialog can export a transparent/white PNG of its
     * start frame, a GIF with a chosen frame count or range, or one full cycle of any state.
     */
    public void openExportDialog() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        AnimCE ac = this.ac;
        if (ac == null) {
            Opts.pop(AnimExportUi.loc("animlabgifnoframe", "沒有可匯出的動畫"),
                    AnimExportUi.loc("animexporttitle", AnimExportUi.FALLBACK_TITLE));
            return;
        }
        if (this.exportDialog != null) {
            try {
                this.exportDialog.toFront();
                this.exportDialog.requestFocus();
                return;
            } catch (Throwable th) {
                this.exportDialog = null;
            }
        }
        int initial = AnimGifExporter.typeIndex(ac, this.animID);
        if (initial < 0)
            initial = AnimGifExporter.defaultType(ac);
        this.exportDialog = new AnimGifExportDialog(this, ac, AnimExportUi.title(ac, "anim"), initial,
                () -> this.exportDialog = null);
        this.exportDialog.setVisible(true);
    }

    public AnimGifExportDialog exportDialogForTest() {
        return this.exportDialog;
    }

    public JBTN animExportButtonForTest() {
        return this.animExport;
    }

    private void closeExportDialog() {
        if (this.exportDialog != null) {
            try {
                this.exportDialog.dispose();
            } catch (Throwable th) {
            }
            this.exportDialog = null;
        }
    }

    /** opens the modeless multi-lane timeline for this animation */
    private void openTimelineDialog() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        if (this.ac == null || this.maet.ma == null || this.ab.getEntity() == null)
            return;
        if (this.tldlg == null || !this.tldlg.isDisplayable()) {
            this.tldlg = new AnimTimelineDialog(this, this.ac, this.maet.ma,
                    this.ab.getEntity().len(), this.ab.getEntity().ind(), fr -> {
                        if (this.ab.getEntity() == null)
                            return;
                        this.pause = true;
                        this.ab.getEntity().setTime(Math.max(0, fr));
                        this.jtl.setValue(CommonStatic.getConfig().performanceModeAnimation
                                ? fr * 2 : fr);
                    }, this::refreshAfterTimelineEdit);
            this.tldlg.setVisible(true);
        } else {
            this.tldlg.toFront();
        }
        this.syncTimelineDialog();
    }

    private void syncTimelineDialog() {
        if (this.tldlg == null || !this.tldlg.isDisplayable())
            return;
        if (this.ac == null || this.maet.ma == null || this.ab.getEntity() == null) {
            this.tldlg.setVisible(false);
            return;
        }
        int cp = -1;
        for (int i = 0; i < this.maet.ma.n; ++i) {
            if (this.maet.ma.parts[i] == this.mpet.part) {
                cp = i;
                break;
            }
        }
        this.tldlg.sync(this.ac, this.maet.ma, this.ab.getEntity().len(),
                this.ab.getEntity().ind(), cp);
    }

    private void refreshAfterTimelineEdit() {
        if (this.ac == null || this.maet.ma == null)
            return;
        this.maet.tableChanged(new javax.swing.event.TableModelEvent(this.maet));
        this.mpet.tableChanged(new javax.swing.event.TableModelEvent(this.mpet));
        this.maet.repaint();
        this.mpet.repaint();
        this.callBack(null);
        SwingUtilities.invokeLater(this::syncTimelineDialog);
    }

    private void addListeners$0() {
        this.back.setLnr(x -> {
            this.closeExportDialog();
            this.changePanel(this.getFront());
        });
        this.tlopen.addActionListener(a -> this.openTimelineDialog());
        this.animExport.setLnr(e -> this.openExportDialog());
        this.jlm.addTreeSelectionListener(arg0 -> this.selectTree(false));
        this.jlv.addListSelectionListener(arg0 -> this.selectTree(true));
    }

    private void addListeners$4() {
        this.shift.setLnr(x -> this.shiftParts());
        this.tshift.addActionListener(e -> this.shiftParts());
        this.tmul.setLnr(x -> {
            if (x.isTemporary()) {
                return;
            }
            this.applySpeedMultiplier();
        });
        this.tmul.addActionListener(e -> this.applySpeedMultiplier());
        this.same.setLnr(x -> this.change(0, z -> this.setCs(this.findRep(this.mpet.part))));
        this.sort.setLnr(x -> Arrays.sort(this.maet.ma.parts));
        this.clea.setLnr(x -> {
            Part[] partArray = this.maet.getSelected();
            int n = partArray.length;
            int n2 = 0;
            while (n2 < n) {
                Part p = partArray[n2];
                this.clean(p);
                ++n2;
            }
        });
        this.time.setLnr(x -> {
            int[] times = this.getTimeLine(this.maet.getSelected());
            if (times == null) {
                return;
            }
            StringBuilder str = new StringBuilder();
            int[] nArray = times;
            int n = times.length;
            int n2 = 0;
            while (n2 < n) {
                int i = nArray[n2];
                str.append(i == 0 ? "-" : "X");
                ++n2;
            }
            System.out.println(str);
        });
        this.revt.setLnr(x -> {
            MaAnim anim = this.maet.ma;
            if (anim == null) {
                return;
            }
            if (Arrays.stream(anim.parts).anyMatch(p -> p.ints[0] == 0 && p.ints[1] == 9)) {
                Arrays.stream(anim.parts).filter(p -> p.ints[0] == 0 && p.ints[1] == 9).forEach(p -> Arrays.stream(p.moves).forEach(ints -> {
                    int n = ints[1] * -1;
                }));
            } else {
                Part[] data = anim.parts;
                anim.parts = new Part[++anim.n];
                System.arraycopy(data, 0, anim.parts, 0, data.length);
                Part newScalePart = new Part(0, 9);
                newScalePart.validate();
                newScalePart.moves = new int[++newScalePart.n][];
                int[] nArray = new int[4];
                nArray[1] = -1000;
                newScalePart.moves[0] = nArray;
                newScalePart.validate();
                anim.parts[anim.n - 1] = newScalePart;
                anim.validate();
            }
            int i = 0;
            while (i < this.ac.mamodel.parts.length) {
                int[] parts = this.ac.mamodel.parts[i];
                int partID = i;
                int angle = parts[10];
                if (Arrays.stream(anim.parts).anyMatch(p -> p.ints[0] == partID && p.ints[1] == 11)) {
                    Arrays.stream(anim.parts).filter(p -> p.ints[0] == partID && p.ints[1] == 11).forEach(p -> Arrays.stream(p.moves).forEach(ints -> {
                        ints[1] = ints[1] + angle * 2;
                        ints[1] = ints[1] * -1;
                    }));
                } else if (angle != 0) {
                    Part[] data = anim.parts;
                    anim.parts = new Part[++anim.n];
                    System.arraycopy(data, 0, anim.parts, 0, data.length);
                    Part newPart = new Part(partID, 11);
                    newPart.validate();
                    newPart.moves = new int[++newPart.n][];
                    int[] nArray = new int[4];
                    nArray[1] = angle * -2;
                    newPart.moves[0] = nArray;
                    newPart.validate();
                    anim.parts[anim.n - 1] = newPart;
                }
                anim.validate();
                ++i;
            }
            this.maet.anim.unSave("maanim revert");
            this.callBack(null);
        });
        this.conn.setLnr(x -> {
            Part[] partArray = this.maet.ma.parts;
            int n = this.maet.ma.parts.length;
            int n2 = 0;
            while (n2 < n) {
                Part p = partArray[n2];
                if (p.ints[1] == 53) {
                    p.ints[1] = 8;
                }
                ++n2;
            }
            this.maet.anim.unSave("maanim new scale (53 -> 8)");
            this.callBack(null);
        });
        this.cono.setLnr(x -> {
            Part[] partArray = this.maet.ma.parts;
            int n = this.maet.ma.parts.length;
            int n2 = 0;
            while (n2 < n) {
                Part p = partArray[n2];
                if (p.ints[1] == 8) {
                    p.ints[1] = 53;
                }
                ++n2;
            }
            this.maet.anim.unSave("maanim old scale (8 -> 53)");
            this.callBack(null);
        });
    }

    /** advanced-editor Shift Parts: field Enter or button click confirms, then shifts each selected part */
    private void shiftParts() {
        if (this.changing) {
            return;
        }
        int[] amts = CommonStatic.parseIntsN(this.tshift.getText());
        int shiftamt = amts.length == 0 ? 0 : amts[0];
        int[] rows = this.maet.getSelectedRows();
        if (shiftamt == 0 || rows.length == 0
                || !Opts.conf("Shift every keyframe of the selected parts by " + shiftamt + "f?")) {
            return;
        }
        this.changing = true;
        this.tshift.setText("");
        AnimBatchOps.shiftSelection(this.maet.ma, rows, shiftamt);
        this.maet.anim.unSave("maanim shift parts");
        this.changing = false;
    }

    /** speed % field: Enter or leaving the field asks for confirmation, then rescales */
    private void applySpeedMultiplier() {
        String str;
        if (this.changing) {
            return;
        }
        this.changing = true;
        float d = (float)CommonStatic.parseIntN(this.tmul.getText()) * 0.01f;
        if (d <= 0.0f) {
            this.tmul.setText("");
            this.changing = false;
            return;
        }
        String string = str = d < 1.0f ? "Decrease " : "Increase ";
        if (!Opts.conf(String.valueOf(str) + "animation speed to " + d * 100.0f + "%?")) {
            this.changing = false;
            return;
        }
        if (this.lmul.isSelected() && this.maet.getSelected().length > 0) {
            Part[] partArray = this.maet.getSelected();
            int n = partArray.length;
            int n2 = 0;
            while (n2 < n) {
                Part p = partArray[n2];
                int[][] nArray = p.moves;
                int n3 = p.moves.length;
                int n4 = 0;
                while (n4 < n3) {
                    int[] line = nArray[n4];
                    line[0] = (int)((float)line[0] * d);
                    ++n4;
                }
                p.off = (int)((float)p.off * d);
                p.validate();
                ++n2;
            }
        } else {
            Part[] partArray = this.maet.ma.parts;
            int n = this.maet.ma.parts.length;
            int n5 = 0;
            while (n5 < n) {
                Part p = partArray[n5];
                int[][] nArray = p.moves;
                int n6 = p.moves.length;
                int n7 = 0;
                while (n7 < n6) {
                    int[] line = nArray[n7];
                    line[0] = (int)((float)line[0] * d);
                    ++n7;
                }
                p.off = (int)((float)p.off * d);
                p.validate();
                ++n5;
            }
        }
        this.maet.ma.validate();
        this.maet.anim.unSave("maanim multiply");
        this.changing = false;
    }

    private void addListeners$5() {
        this.keep.setLnr(x -> {
            this.keeps = this.maet.getSelected();
        try {
            String fmt = Page.get(0, "animq_keep_fmt");
            if (fmt == null || fmt.isEmpty() || fmt.equals("animq_keep_fmt"))
                fmt = "Kept %d part(s)";
            this.lkip.setText(String.format(fmt, Integer.valueOf(this.keeps.length)));
        } catch (Throwable th) {
            this.lkip.setText("Kept " + this.keeps.length);
        }
            this.show.setEnabled(this.keeps.length != 0);
            this.appl.setEnabled(this.keeps.length != 0);
        });
        this.show.setLnr(x -> this.change(0, z -> {
            if (this.keeps == null || this.keeps.length == 0) {
                return;
            }
            ArrayList<Integer> ses = new ArrayList<Integer>();
            int i = 0;
            while (i < this.keeps.length) {
                ses.add(-1);
                int j = 0;
                while (j < this.maet.ma.parts.length) {
                    if (this.keeps[i] == this.maet.ma.parts[j]) {
                        ses.set(i, j);
                        break;
                    }
                    ++j;
                }
                ++i;
            }
            this.setCs(ses);
        }));
        this.appl.setLnr(x -> {
            if (this.mpet.part == null || this.keeps == null || this.keeps.length == 0) {
                return;
            }
            Part p = this.mpet.part;
            if (Opts.conf("applying data of this part to " + this.keeps.length + " parts?")) {
                Part[] partArray = this.keeps;
                int n = this.keeps.length;
                int n2 = 0;
                while (n2 < n) {
                    Part pi = partArray[n2];
                    if (pi != p) {
                        pi.n = p.n;
                        pi.fir = p.fir;
                        pi.off = p.off;
                        pi.max = p.max;
                        pi.ints[2] = p.ints[2];
                        pi.moves = new int[pi.n][];
                        int i = 0;
                        while (i < p.n) {
                            pi.moves[i] = (int[])p.moves[i].clone();
                            ++i;
                        }
                        pi.validate();
                    }
                    ++n2;
                }
            }
        });
    }

    private void addLnr$Anim() {
        this.jtb.setLnr(arg0 -> {
            this.pause = this.jtb.isSelected();
            this.jtl.setEnabled(this.pause && this.ab.getEntity() != null);
        });
        this.nex.setLnr(e -> this.eupdate());
        this.jtl.addChangeListener(arg0 -> {
            if (this.isAdj() || !this.pause) {
                return;
            }
            if (CommonStatic.getConfig().performanceModeAnimation) {
                this.ab.getEntity().setTime((float)this.jtl.getValue() / 2.0f);
            } else {
                this.ab.getEntity().setTime(this.jtl.getValue());
            }
        });
    }

    private void addLnr$C() {
        ListSelectionModel lsm = this.maet.getSelectionModel();
        lsm.addListSelectionListener(e -> {
            if (this.isAdj() || lsm.getValueIsAdjusting()) {
                return;
            }
            int[] inds = this.maet.getSelectedRows();
            ArrayList<Integer> l = new ArrayList<Integer>();
            int[] nArray = inds;
            int n = inds.length;
            int n2 = 0;
            while (n2 < n) {
                int i = nArray[n2];
                l.add(i);
                ++n2;
            }
            this.setCs(l);
        });
        this.addp.addActionListener(arg0 -> {
            this.change(true);
            int ind = this.maet.getSelectedRow() + 1;
            MaAnim ma = this.maet.ma;
            Part[] data = ma.parts;
            ma.parts = new Part[++ma.n];
            if (ind >= 0) {
                System.arraycopy(data, 0, ma.parts, 0, ind);
            }
            if (data.length - ind >= 0) {
                System.arraycopy(data, ind, ma.parts, ind + 1, data.length - ind);
            }
            Part np = new Part();
            np.validate();
            ma.parts[ind] = np;
            ma.validate();
            this.maet.anim.unSave("maanim add part");
            this.callBack(null);
            lsm.setSelectionInterval(ind, ind);
            this.setC(ind);
            int h = this.mpet.getRowHeight();
            this.mpet.scrollRectToVisible(new Rectangle(0, h * ind, 1, h));
            this.change(false);
        });
        this.remp.addActionListener(arg0 -> {
            this.change(true);
            MaAnim ma = this.maet.ma;
            int[] rows = this.maet.getSelectedRows();
            Part[] data = ma.parts;
            int[] nArray = rows;
            int n = rows.length;
            int n2 = 0;
            while (n2 < n) {
                int row = nArray[n2];
                data[row] = null;
                ++n2;
            }
            ma.n -= rows.length;
            ma.parts = new Part[ma.n];
            int ind = 0;
            Part[] partArray = data;
            int n3 = data.length;
            n = 0;
            while (n < n3) {
                Part datum = partArray[n];
                if (datum != null) {
                    ma.parts[ind++] = datum;
                }
                ++n;
            }
            ind = rows[rows.length - 1];
            ma.validate();
            this.maet.anim.unSave("maanim remove part");
            this.callBack(null);
            if (ind >= ma.n) {
                ind = ma.n - 1;
            }
            lsm.setSelectionInterval(ind, ind);
            this.setC(ind);
            this.change(false);
        });
    }

    private void addLnr$D() {
        ListSelectionModel lsm = this.mpet.getSelectionModel();
        lsm.addListSelectionListener(e -> {
            if (this.isAdj() || lsm.getValueIsAdjusting()) {
                return;
            }
            this.setD(lsm.getLeadSelectionIndex());
        });
        this.addl.addActionListener(arg0 -> {
            Part p = this.mpet.part;
            int[][] data = p.moves;
            p.moves = new int[++p.n][];
            System.arraycopy(data, 0, p.moves, 0, data.length);
            p.moves[p.n - 1] = new int[4];
            p.validate();
            this.maet.ma.validate();
            this.callBack(null);
            this.maet.anim.unSave("maanim add line");
            this.change(p.n - 1, i -> lsm.setSelectionInterval((int)i, (int)i));
            this.setD(p.n - 1);
            int h = this.mpet.getRowHeight();
            this.mpet.scrollRectToVisible(new Rectangle(0, h * (p.n - 1), 1, h));
        });
        this.reml.addActionListener(arg0 -> {
            int[] inds = this.mpet.getSelectedRows();
            if (inds.length == 0) {
                return;
            }
            Part p = this.mpet.part;
            ArrayList<int[]> l = new ArrayList<int[]>();
            int j = 0;
            int i2 = 0;
            while (i2 < p.n) {
                if (j >= inds.length || i2 != inds[j]) {
                    l.add(p.moves[i2]);
                } else {
                    ++j;
                }
                ++i2;
            }
            p.moves = (int[][])l.toArray(new int[0][]);
            p.n = l.size();
            p.validate();
            this.maet.ma.validate();
            this.callBack(null);
            this.maet.anim.unSave("maanim remove line");
            int ind = inds[0];
            if (ind >= p.n) {
                --ind;
            }
            this.change(ind, i -> lsm.setSelectionInterval((int)i, (int)i));
            this.setD(ind);
        });
    }

    private void clean(Part p) {
        if (p.off != 0 || p.ints[2] != 1 || p.n < 4) {
            return;
        }
        int i = 2;
        while (i < p.n - 1) {
            boolean suc = true;
            int j = 0;
            while (j < p.n) {
                int[] i0 = p.moves[j];
                int[] i1 = p.moves[j % i];
                boolean mat = i0[1] == i1[1];
                mat &= i0[2] == i1[2];
                mat &= i0[3] == i1[3];
                if (j > 0) {
                    mat &= i0[0] - p.moves[j - 1][0] == p.moves[(j - 1) % i + 1][0] - p.moves[(j - 1) % i][0];
                }
                if (!mat) {
                    suc = false;
                    break;
                }
                ++j;
            }
            if (suc) {
                p.n = i + 1;
                p.moves = (int[][])Arrays.copyOf(p.moves, p.n);
                p.ints[2] = -1;
                p.validate();
                return;
            }
            ++i;
        }
    }

    private void eupdate() {
        int steps = EditHead.playTicks();
        while (steps-- > 0)
            this.ab.update();
        if (this.ab.getEntity() != null) {
            int selection = CommonStatic.getConfig().performanceModeAnimation ? (int)(this.ab.getEntity().ind() * 2.0f) : (int)this.ab.getEntity().ind();
            this.change(0, x -> this.jtl.setValue(selection));
        }
    }

    private List<Integer> findRep(Part p) {
        if (p == null) {
            return null;
        }
        ArrayList<Integer> ans = new ArrayList<Integer>();
        int i = 0;
        while (i < this.maet.ma.n) {
            Part pi = this.maet.ma.parts[i];
            if (p.ints[1] == pi.ints[1] && p.ints[2] == pi.ints[2] && p.n == pi.n) {
                boolean pass = true;
                int j = 0;
                while (j < p.n) {
                    int k = 0;
                    while (k < 4) {
                        if (p.moves[j][k] != pi.moves[j][k]) {
                            pass = false;
                            break;
                        }
                        ++k;
                    }
                    ++j;
                }
                if (pass) {
                    ans.add(i);
                }
            }
            ++i;
        }
        return ans;
    }

    private int[] getTimeLine(Part[] ps) {
        int maxs = 0;
        Part[] partArray = ps;
        int n = ps.length;
        int n2 = 0;
        while (n2 < n) {
            Part p = partArray[n2];
            maxs = Math.max(maxs, p.max + 1);
            if (p.off > 0) {
                return null;
            }
            ++n2;
        }
        int[] ans = new int[maxs];
        Part[] partArray2 = ps;
        int n3 = ps.length;
        n = 0;
        while (n < n3) {
            Part p = partArray2[n];
            int[][] nArray = p.moves;
            int n4 = p.moves.length;
            int n5 = 0;
            while (n5 < n4) {
                int[] m = nArray[n5];
                int n6 = m[0];
                ans[n6] = ans[n6] + 1;
                ++n5;
            }
            ++n;
        }
        return ans;
    }

    private void ini() {
        this.add(this.back);
        this.add(this.tlopen);
        this.add(this.animExport);
        this.add(this.jspm);
        this.add(this.jspv);
        this.add(this.jspma);
        this.add(this.jspmp);
        this.add(this.addp);
        this.add(this.remp);
        this.add(this.addl);
        this.add(this.reml);
        this.add(this.jtb);
        this.add(this.jtl);
        this.add(this.nex);
        this.add((java.awt.Component)((Object)this.ab));
        this.add(this.inft);
        this.add(this.inff);
        this.add(this.infv);
        this.add(this.infm);
        this.add(this.lmul);
        this.add(this.tmul);
        this.add(this.same);
        this.add(this.sort);
        this.add(this.keep);
        this.add(this.clea);
        this.add(this.appl);
        this.add(this.show);
        this.add(this.lkip);
        this.add(this.time);
        this.add(this.revt);
        this.add(this.polish);
        this.add(this.merge);
        this.add(this.addfs);
        this.add(this.jstfs);
        this.add(this.addvs);
        this.add(this.jstvs);
        this.add(this.trimfs);
        this.add(this.jtrim);
        this.add(this.rcam);
        this.add(this.rzom);
        this.add(this.conn);
        this.add(this.cono);
        this.add(this.shift);
        this.add(this.tshift);
        this.setA();
        this.addListeners$0();
        AnimTip.set(this.back, "tip_back");
        AnimTip.set(this.tlopen, "tip_animtimeline");
        AnimTip.set(this.animExport, "tip_animexport");
        AnimTip.set(this.addp, "tip_addp");
        AnimTip.set(this.remp, "tip_remp");
        AnimTip.set(this.same, "tip_same");
        AnimTip.set(this.clea, "tip_clea");
        AnimTip.set(this.sort, "tip_sort");
        AnimTip.set(this.keep, "tip_keep");
        AnimTip.set(this.appl, "tip_appl");
        AnimTip.set(this.show, "tip_animshow");
        AnimTip.set(this.time, "tip_time");
        AnimTip.set(this.revt, "tip_revt");
        AnimTip.set(this.conn, "tip_conn");
        AnimTip.set(this.cono, "tip_cono");
        AnimTip.set(this.shift, "tip_tshift");
        AnimTip.set(this.tshift, "tip_tshift");
        AnimTip.set(this.addl, "tip_addl");
        AnimTip.set(this.reml, "tip_reml");
        AnimTip.set(this.jtb, "tip_pause");
        AnimTip.set(this.nex, "tip_next");
        AnimTip.set(this.inft, "tip_infobar");
        AnimTip.set(this.inff, "tip_infobar");
        AnimTip.set(this.infv, "tip_infobar");
        AnimTip.set(this.infm, "tip_infobar");
        AnimTip.set(this.lkip, "tip_keeps");
        AnimTip.set(this.tmul, "tip_tmul");
        AnimTip.set(this.jspm, "tip_partlist");
        AnimTip.set(this.jspv, "tip_modlist");
        AnimTip.set(this.jspma, "tip_part");
        AnimTip.set(this.jspmp, "tip_key");
        this.lkip.setText(Page.get(0, "animq_keep_none"));
        this.setInfoPlaceholders();
        AnimTip.set(this.polish, "tip_polish");
        AnimTip.set(this.merge, "tip_merge");
        AnimTip.set(this.addfs, "tip_addfs");
        AnimTip.set(this.jstfs, "tip_addfs");
        AnimTip.set(this.addvs, "tip_addvs");
        AnimTip.set(this.jstvs, "tip_addvs");
        AnimTip.set(this.trimfs, "tip_trim");
        AnimTip.set(this.jtrim, "tip_trim");
        AnimTip.set(this.rcam, "tip_camres");
        AnimTip.set(this.rzom, "tip_zomres");
        AnimTip.set(this.jtl, "tip_tl");
        AnimTip.set(this.jspma, "tip_part");
        AnimTip.set(this.jspmp, "tip_key");
        this.tmul.setHint(MainLocale.getLoc(0, "speedp"));
        AnimTip.set(this.lmul, "tip_speed");
        this.addLnr$Tools();
        this.addLnr$C();
        this.addLnr$D();
        this.addLnr$Anim();
        this.addListeners$4();
        this.addListeners$5();
        this.show.setEnabled(false);
        this.appl.setEnabled(false);
        AnimExportUi.configure(this.animExport);
    }

    private void addLnr$Tools() {
        this.jstfs.setEnabled(false);
        this.jstvs.setEnabled(false);
        this.jtrim.setEnabled(false);
        this.addfs.setEnabled(false);
        this.addvs.setEnabled(false);
        this.trimfs.setEnabled(false);
        this.merge.setEnabled(false);
        this.polish.setEnabled(false);
        this.rcam.setLnr(x -> {
            AnimBox.ori.x = 0.0f;
            AnimBox.ori.y = 0.0f;
        });
        this.rzom.setLnr(x -> this.ab.setSiz(0.5f));
        this.maet.getSelectionModel().addListSelectionListener(l -> {
            if (l.getValueIsAdjusting()) {
                return;
            }
            int n = this.maet.getSelectedRows().length;
            this.jstfs.setEnabled(n > 0);
            this.jstvs.setEnabled(n > 0);
            this.jtrim.setEnabled(n > 0);
            this.addfs.setEnabled(n > 0);
            this.addvs.setEnabled(n > 0);
            this.trimfs.setEnabled(n > 0);
            this.merge.setEnabled(n >= 2);
            this.polish.setEnabled(n > 0);
        });
        this.jstfs.addActionListener(e -> this.addStartFrames());
        this.addfs.setLnr(e -> this.addStartFrames());
        this.jstvs.addActionListener(e -> this.addValues());
        this.addvs.setLnr(e -> this.addValues());
        this.jtrim.addActionListener(e -> this.trimKeys());
        this.trimfs.setLnr(e -> this.trimKeys());
        this.merge.setLnr(x -> {
            MaAnim anim = this.maet.ma;
            int[] rows = this.maet.getSelectedRows();
            if (anim == null || rows.length < 2) {
                return;
            }
            if (!Opts.conf("Merge the keyframes of the selected parts into the first selected part?")) {
                return;
            }
            this.change(true);
            Part target = anim.parts[rows[0]];
            int i = 1;
            while (i < rows.length) {
                Part src = anim.parts[rows[i]];
                if (src != null && src != target) {
                    int k = 0;
                    while (k < src.n) {
                        int[] mv = src.moves[k];
                        int pos = 0;
                        while (pos < target.n && target.moves[pos][0] < mv[0]) {
                            ++pos;
                        }
                        if (pos < target.n && target.moves[pos][0] == mv[0]) {
                            target.moves[pos] = (int[])mv.clone();
                        } else {
                            int[][] nm = new int[target.n + 1][];
                            System.arraycopy(target.moves, 0, nm, 0, pos);
                            nm[pos] = (int[])mv.clone();
                            System.arraycopy(target.moves, pos, nm, pos + 1, target.n - pos);
                            target.moves = nm;
                            ++target.n;
                        }
                        ++k;
                    }
                }
                ++i;
            }
            target.validate();
            anim.validate();
            this.maet.anim.unSave("maanim merge parts");
            this.callBack(null);
            this.change(false);
        });
        this.polish.setLnr(x -> {
            MaAnim anim = this.maet.ma;
            if (anim == null) {
                return;
            }
            int[] rows = this.maet.getSelectedRows();
            if (rows.length == 0) {
                return;
            }
            if (!Opts.conf("Polish the selected parts by removing redundant keyframes?")) {
                return;
            }
            this.change(true);
            int i = 0;
            while (i < rows.length) {
                Part p = anim.parts[rows[i]];
                if (p != null && p.n > 0) {
                    ArrayList<int[]> l = new ArrayList<int[]>();
                    int k = 0;
                    while (k < p.n) {
                        int[] mv = p.moves[k];
                        if (k > 0) {
                            int[] prev = p.moves[k - 1];
                            if (prev[1] == mv[1] && prev[2] == mv[2] && prev[3] == mv[3]) {
                                ++k;
                                continue;
                            }
                        }
                        l.add(mv);
                        ++k;
                    }
                    if (l.size() != p.n) {
                        p.moves = l.toArray(new int[0][]);
                        p.n = p.moves.length;
                        p.validate();
                    }
                }
                ++i;
            }
            anim.validate();
            this.maet.anim.unSave("maanim polish");
            this.callBack(null);
            this.change(false);
        });
    }

    /** batch "Add Start Frames": Enter in the field or the adjacent button confirms, then applies */
    private void addStartFrames() {
        MaAnim anim = this.maet.ma;
        if (anim == null || this.isAdj() || this.jstfs.getText().isEmpty()) {
            return;
        }
        int add = CommonStatic.parseIntN(this.jstfs.getText());
        int[] rows = this.maet.getSelectedRows();
        if (add == 0 || rows.length == 0
                || !Opts.conf((add > 0 ? "Add " : "Subtract ") + Math.abs(add) + "f startup time for the selected parts?")) {
            return;
        }
        this.change(true);
        AnimBatchOps.addStartFrames(anim, rows, this.mpet.getSelectedRows(), add);
        this.maet.anim.unSave("maanim add " + add + "f startup");
        this.callBack(null);
        this.change(false);
    }

    private void addValues() {
        MaAnim anim = this.maet.ma;
        if (anim == null || this.isAdj() || this.jstvs.getText().isEmpty()) {
            return;
        }
        int add = CommonStatic.parseIntN(this.jstvs.getText());
        int[] rows = this.maet.getSelectedRows();
        if (add == 0 || rows.length == 0
                || !Opts.conf((add > 0 ? "Add " : "Subtract ") + Math.abs(add) + " to the values of the selected parts?")) {
            return;
        }
        this.change(true);
        AnimBatchOps.addToValues(anim, rows, this.mpet.getSelectedRows(), add);
        this.maet.anim.unSave("maanim add " + add + " to values");
        this.callBack(null);
        this.change(false);
    }

    private void trimKeys() {
        MaAnim anim = this.maet.ma;
        if (anim == null || this.jtrim.getText().isEmpty()) {
            return;
        }
        int trim = CommonStatic.parseIntN(this.jtrim.getText());
        int[] rows = this.maet.getSelectedRows();
        if (trim == 0 || rows.length == 0
                || !Opts.conf("Trim every keyframe timed " + (trim > 0 ? "after " : "before ") + trim + "f for the selected parts?")) {
            return;
        }
        this.change(true);
        AnimBatchOps.trim(anim, rows, trim);
        this.maet.anim.unSave("maanim trim to " + trim + "f");
        this.callBack(null);
        this.change(false);
    }

    /** R77: localized "no value yet" text for the four live-info boxes. */
    private void setInfoPlaceholders() {
        try {
            String d = "—";
            this.inft.setText(Page.get(0, "curframe") + ": " + d);
            this.inff.setText(Page.get(0, "pframe") + ": " + d);
            this.infv.setText(Page.get(0, "curvalue") + ": " + d);
            this.infm.setText(Page.get(0, "pvalue") + ": " + d);
        } catch (Throwable th) {
        }
    }

    private void setA() {
        this.mmt.renew();
        int row = this.maet.getSelectedRow();
        this.maet.setAnim(this.ac, this.ac.getMaAnim(this.animID));
        this.ab.setEntity(this.ac.getEAnim(this.animID));
        if (row >= this.maet.getRowCount()) {
            this.maet.clearSelection();
            row = -1;
        }
        this.setC(row);
        this.jtl.setPaintTicks(true);
        this.jtl.setPaintLabels(true);
        this.jtl.setMinimum(0);
        if (CommonStatic.getConfig().performanceModeAnimation) {
            this.jtl.setMaximum(this.ab.getEntity().len() * 2);
        } else {
            this.jtl.setMaximum(this.ab.getEntity().len());
        }
        this.jtl.setLabelTable(null);
        if (this.ab.getEntity().len() <= 50) {
            this.jtl.setMajorTickSpacing(5);
            this.jtl.setMinorTickSpacing(1);
        } else if (this.ab.getEntity().len() <= 200) {
            this.jtl.setMajorTickSpacing(10);
            this.jtl.setMinorTickSpacing(2);
        } else if (this.ab.getEntity().len() <= 1000) {
            this.jtl.setMajorTickSpacing(50);
            this.jtl.setMinorTickSpacing(10);
        } else if (this.ab.getEntity().len() <= 5000) {
            this.jtl.setMajorTickSpacing(250);
            this.jtl.setMinorTickSpacing(50);
        } else {
            this.jtl.setMajorTickSpacing(1000);
            this.jtl.setMinorTickSpacing(200);
        }
        if (CommonStatic.getConfig().performanceModeAnimation) {
            Hashtable<Integer, JLabel> labels = new Hashtable<Integer, JLabel>();
            int f = 0;
            int gap = this.ab.getEntity().len() <= 50 ? 5 : (this.ab.getEntity().len() <= 200 ? 10 : (this.ab.getEntity().len() <= 1000 ? 50 : (this.ab.getEntity().len() <= 5000 ? 250 : 1000)));
            while (f <= this.ab.getEntity().len()) {
                labels.put(f * 2, new JLabel(String.valueOf(f)));
                f += gap;
            }
            this.jtl.setLabelTable(labels);
        }
        OutlineText.outlineLabels(this.jtl);
    }

    private void setC(int ind) {
        Part p = ind < 0 || ind >= this.maet.ma.parts.length ? null : this.maet.ma.parts[ind];
        this.remp.setEnabled(ind >= 0);
        this.addl.setEnabled(ind >= 0);
        this.same.setEnabled(ind >= 0);
        this.clea.setEnabled(ind >= 0);
        this.ab.setSele(p == null ? -1 : p.ints[0]);
        this.change(true);
        this.mpet.setAnim(this.maet.anim, this.maet.ma, p);
        this.mpet.clearSelection();
        if (ind >= 0) {
            if (p != null) {
                int par = p.ints[0];
                this.mmt.select(par);
                this.jlv.setSelectedIndex(this.mpet.part.ints[1]);
                if (this.maet.getSelectedRow() != ind) {
                    this.maet.setRowSelectionInterval(ind, ind);
                    this.maet.scrollRectToVisible(this.maet.getCellRect(ind, 0, true));
                }
                this.ab.setSele(par);
            }
        } else {
            this.maet.clearSelection();
        }
        this.change(false);
        this.setD(-1);
    }

    private void setCs(Iterable<Integer> is) {
        this.change(true);
        boolean setted = false;
        this.maet.clearSelection();
        for (int i : is) {
            if (i < 0) continue;
            if (!setted) {
                this.setC(i);
                setted = true;
            }
            this.maet.addRowSelectionInterval(i, i);
            int v = this.maet.ma.parts[i].ints[1];
            this.jlv.addSelectionInterval(v, v);
        }
        if (!setted) {
            this.setC(-1);
        }
        this.change(false);
    }

    private void setD(int ind) {
        this.reml.setEnabled(ind >= 0);
    }
}
