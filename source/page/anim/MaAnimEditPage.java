/*
 * Decompiled with CFR 0.152.
 */
package page.anim;

import common.CommonStatic;
import common.util.anim.AnimCE;
import common.util.anim.AnimU;
import common.util.anim.EAnimD;
import common.util.anim.EPart;
import common.util.anim.ImgCut;
import common.util.anim.MaAnim;
import common.util.anim.MaModel;
import common.util.anim.Part;
import java.awt.Canvas;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Hashtable;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTree;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import main.Opts;
import page.JBTN;
import page.JTF;
import page.JTG;
import page.MainLocale;
import page.Page;
import page.anim.AbEditPage;
import page.anim.AdvAnimEditPage;
import page.anim.AnimBox;
import page.anim.AnimGroupTree;
import page.anim.EditHead;
import page.anim.MaAnimEditTable;
import page.anim.PartEditTable;
import page.anim.SpriteBox;
import page.support.AnimTreeRenderer;
import page.support.TreeNodeExpander;
import utilpc.OutlineText;

public class MaAnimEditPage
extends Page
implements AbEditPage {
    private static final long serialVersionUID = 1L;
    private static final float res = 0.95f;
    /*
     * Range values are drawn as x * siz * 1.25f * 0.32f pixels
     * (EAnimI.visualizeRange), so one measured pixel at scale 1 equals
     * 1 / (1.25 * 0.32) = 2.5 range units.
     */
    private static final float RANGE_PER_PIXEL = 1.0f / (1.25f * 0.32f);
    private static final String[] mod = new String[]{"0 parent", "1 id", "2 sprite", "3 z-order", "4 pos-x", "5 pos-y", "6 pivot-x", "7 pivot-y", "8 scale", "9 scale-x", "10 scale-y", "11 angle", "12 opacity", "13 horizontal flip", "14 vertical flip", "50 extendX", "52 extendY", "53 scale mult"};
    private final JBTN back = new JBTN(0, "back");
    private final JTree jta = new JTree();
    private final AnimGroupTree agt = new AnimGroupTree(this.jta);
    private final JScrollPane jspu = new JScrollPane(this.jta);
    private final JList<String> jlt = new JList();
    private final JScrollPane jspt = new JScrollPane(this.jlt);
    private final JList<String> jlp = new JList();
    private final JScrollPane jspp = new JScrollPane(this.jlp);
    private final JList<String> jlm = new JList();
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
    /*
     * keyframe timeline: diamonds for the selected part plus a playhead, click to seek.
     * Pure visualization, the animation data is never modified here.
     */
    private int frameMark = -1;
    private final java.util.TreeSet<Integer> hitMarks = new java.util.TreeSet<Integer>();
    private AnimCE markAnim;
    private int markType = -1;
    private final page.anim.AnimTimeline timeline = new page.anim.AnimTimeline(fr -> {
        if (this.ab.getEntity() == null)
            return;
        this.pause = true;
        this.ab.getEntity().setTime(Math.max(0, fr));
        this.jtl.setValue(CommonStatic.getConfig().performanceModeAnimation ? fr * 2 : fr);
    });
    private final JBTN tlopen = new JBTN(0, "animtimeline");
    private final JBTN easevis = new JBTN(0, "easevisopen");
    /* PNG / GIF export entry for the current animation / state */
    private final JBTN animExport = new JBTN(0, "animexportbtn");
    private AnimGifExportDialog exportDialog;
    private AnimTimelineDialog tldlg;
    private final SpriteBox sb = new SpriteBox(this);
    private final AnimBox ab = AnimBox.getInstance();
    private final JBTN addp = new JBTN(0, "add");
    private final JBTN remp = new JBTN(0, "rem");
    private final JBTN addl = new JBTN(0, "addl");
    private final JBTN reml = new JBTN(0, "reml");
    private final JBTN advs = new JBTN(0, "advs");
    private final JBTN adda = new JBTN(0, "addatk");
    private final JBTN rema = new JBTN(0, "rematk");
    private AnimCE curAnim;
    private final JBTN sort = new JBTN(0, "sort");
    private final JBTN camres = new JBTN(0, "rescam");
    private final JBTN zomres = new JBTN(0, "reszom");
    private final JLabel inft = new OutlineText.Label("");
    private final JLabel inff = new OutlineText.Label("");
    private final JLabel infv = new OutlineText.Label("");
    private final JLabel infm = new OutlineText.Label("");
    private final JBTN polish = new JBTN(0, "polish");
    private final JBTN merge = new JBTN(0, "merge");
    private final JBTN addfs = new JBTN(0, "addfs");
    private final JTF jstfs = new JTF();
    private final JBTN addvs = new JBTN(0, "addvs");
    private final JTF jstvs = new JTF();
    private final JBTN trimfs = new JBTN(0, "trim");
    private final JTF jtrim = new JTF();
    private final JLabel range = new JLabel(MainLocale.getLoc(0, "range"));
    private final JTF jrange = new JTF("[0,0]");
    private final JBTN autorange = new JBTN(0, "autorange");
    private final JTF jthr = new JTF("200");
    private final JBTN rangeclear = new JBTN(0, "rangeclear");
    private final JBTN animReverse = new JBTN(0, "animreverse");
    private final JBTN animUnroll = new JBTN(0, "animunroll");
    private final JBTN animCollapse = new JBTN(0, "animcollapse");
    private final JBTN animSeam = new JBTN(0, "animseam");
    private final JTG lmul = new JTG(0, "setspeed");
    private final JTF tmul = new JTF();
    private final EditHead aep;
    private Point p = null;
    private boolean pause;
    private boolean changing;
    /** R63: last applied original-animation-system state (used to make applyVanillaMode idempotent) */
    private boolean vanillaApplied;
    private boolean dragged;
    private Point dragStart = null;
    private float dragStartVal = 0.0f;
    private int dragCode = -1;
    private Part dragPart = null;
    private int dragFrame = 0;
    private boolean dragDirty = false;
    private String dragText = null;

    public MaAnimEditPage(Page p) {
        super(p);
        this.aep = new EditHead(this, 3);
        this.ini();
        this.applyVanillaMode();
    }

    public MaAnimEditPage(Page p, EditHead bar) {
        super(p);
        this.aep = bar;
        this.ini();
        this.applyVanillaMode();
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
        if (o instanceof SpriteBox && this.maet.anim != null) {
            this.change((SpriteBox)o, sbo -> {
                String[] name = new String[this.maet.anim.imgcut.n];
                int i = 0;
                while (i < name.length) {
                    name[i] = String.valueOf(i) + " " + this.maet.anim.imgcut.strs[i];
                    ++i;
                }
                this.jlp.setListData((String[])name);
                if (this.sb.sele >= 0) {
                    this.jlp.getSelectionModel().setSelectionInterval(this.sb.sele, this.sb.sele);
                    int[] rows = this.maet.getSelectedRows();
                    if (rows.length != 1 || this.maet.ma.parts[rows[0]].ints[1] != 2) {
                        return;
                    }
                    this.changing = true;
                    int[] selected = this.mpet.getSelectedRows();
                    int[][] cells = this.mpet.part.moves;
                    int[] nArray = selected;
                    int n = selected.length;
                    int n2 = 0;
                    while (n2 < n) {
                        int i2 = nArray[n2];
                        cells[i2][1] = this.sb.sele;
                        ++n2;
                    }
                    this.maet.anim.unSave("maanim sprite select");
                    this.changing = false;
                } else {
                    this.jlp.clearSelection();
                }
            });
        } else if (o instanceof int[]) {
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
        int ind = this.jlt.getSelectedIndex();
        AnimCE ac = this.maet.anim;
        if (ind < 0 || ac == null || ((AnimU.UType[])ac.types).length <= ind) {
            return;
        }
        float time = this.ab.getEntity() == null ? 0.0f : this.ab.getEntity().ind();
        int sele = this.ab.getEntity() == null ? -1 : this.ab.getEntity().sele;
        this.ab.setEntity(ac.getEAnim(((AnimU.UType[])ac.types)[ind]));
        this.ab.getEntity().setTime(time);
        this.ab.setSele(sele);
        this.setRange();
    }

    private void selectAnimNode(AnimCE ac) {
        DefaultMutableTreeNode selectedNode = this.agt.findAnimNode(ac, null);
        if (selectedNode != null) {
            this.agt.expandCurrentAnimNode(selectedNode);
            this.jta.setSelectionPath(new TreePath(selectedNode.getPath()));
        } else {
            this.jta.clearSelection();
        }
    }

    @Override
    public void setSelection(AnimCE a) {
        this.change(a, ac -> {
            this.selectAnimNode((AnimCE)ac);
            this.setA((AnimCE)ac);
        });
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
            if (dirty && this.maet.anim != null) {
                this.maet.anim.unSave("drag part");
                this.callBack(null);
            }
            return;
        }
        this.p = null;
        if (this.dragged) {
            this.maet.anim.unSave("maanim drag");
            this.dragged = false;
        }
    }

    private void dragBegin(Point p) {
        EAnimD<?> ent = this.ab.getEntity();
        Part part = this.mpet.part;
        if (part == null) {
            int row = this.maet.getSelectedRow();
            if (row >= 0 && this.maet.ma != null && row < this.maet.ma.parts.length) {
                part = this.maet.ma.parts[row];
            }
        }
        if (part == null && this.maet.ma != null) {
            int mi = this.jlm.getSelectedIndex();
            if (mi >= 0) {
                int i = 0;
                while (i < this.maet.ma.parts.length) {
                    Part cand = this.maet.ma.parts[i];
                    if (cand != null && cand.ints[0] == mi) {
                        part = cand;
                        break;
                    }
                    ++i;
                }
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
         * Start from the raw keyframe value of this track, not from EPart.getValRaw: the latter
         * returns the final rendered value (base angle/position added, scale multiplied by the
         * model base scale and rounded). Using it as the keyframe baseline made the first drag
         * jump by the base transform, and every following drag jump again (the recording showed
         * 594 -> 1281 -> 2760 -> 5954). AnimTimeTools.rawValueAt replays the same wrap/repeat and
         * interpolation rules as the preview, so the keyframe under the cursor starts at the
         * value the user actually sees.
         */
        common.util.anim.MaModel mm = this.maet.anim == null ? null : this.maet.anim.mamodel;
        this.dragStartVal = AnimTimeTools.rawValueAt(this.maet.ma, part,
                (float)this.dragFrame, mm);
        /*
         * R182: right-pressing an existing keyframe must reveal it immediately, even if the user
         * never moves the mouse (no value change follows). setKeyValue also reveals on every path
         * (including the unchanged-value early return) for drags that do reach it.
         */
        if (MaAnimEditPage.hasKeyAt(part, this.dragFrame))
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
             * The preview draws world (0,0) at (canvasW/2 - ori.x, canvasH*3/4 - ori.y): the
             * canvas centre translate happens before the -AnimBox.ori translate. Rotating around
             * (-ori.x, -ori.y) alone measured the mouse angle around the canvas corner instead of
             * the animation origin, so the angle delta was unrelated to the drag.
             */
            java.awt.Component cv = (java.awt.Component)(Object)this.ab;
            float pcx = cv.getWidth() / 2.0f - AnimBox.ori.x;
            float pcy = cv.getHeight() * 0.75f - AnimBox.ori.y;
            double a0 = Math.atan2(this.dragStart.y - pcy, this.dragStart.x - pcx);
            double a1 = Math.atan2(e.getY() - pcy, e.getX() - pcx);
            int unit = 3600;
            if (this.maet.anim != null && this.maet.anim.mamodel != null) {
                unit = this.maet.anim.mamodel.ints[1];
            }
            val += (float)((a1 - a0) / (Math.PI * 2.0) * (double)unit) * mult;
        } else {
            return;
        }
        this.dragDirty = true;
        this.dragText = (this.dragCode == 11 ? "angle" : (this.dragCode == 4 || this.dragCode == 6 ? "pos-x" : (this.dragCode == 5 || this.dragCode == 7 ? "pos-y" : "scale"))) + " = " + Math.round(val);
        this.setKeyValue(part, this.dragFrame, Math.round(val), e.isControlDown());
    }

    private void setKeyValue(Part part, int frame, int value, boolean snap) {
        int v = snap ? Math.round((float)value / 10.0f) * 10 : value;
        /*
         * The keyframe table, the timeline and dragFrame all use effective frames
         * (moves[r][0] - part.off). Part.moves stores raw frames, which differ while Part.off is
         * non-zero (loop=-1 tracks loaded with a non-zero first frame are normalised to raw 0 and
         * a negative off), so convert before searching/inserting. Without this an edit at frame
         * 337 on such a track created a key at effective 337 - off and jumped the target row.
         */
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
     * Right-drag inserts an intermediate keyframe or edits the keyframe at the current frame.
     * The right-hand work area must jump to the target: select the edited part row and the
     * keyframe row at the target frame (scrolling both tables) as soon as the key is pressed,
     * created or changed. This is also what makes the "Part frame" / keyframe table agree with
     * the preview while dragging.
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
    protected void renew() {
        this.applyVanillaMode();
        TreePath path = this.jta.getSelectionPath();
        if (path == null) {
            return;
        }
        if (!(path.getLastPathComponent() instanceof DefaultMutableTreeNode)) {
            return;
        }
        DefaultMutableTreeNode node = (DefaultMutableTreeNode)path.getLastPathComponent();
        if (!(node.getUserObject() instanceof AnimCE)) {
            return;
        }
        AnimCE da = (AnimCE)node.getUserObject();
        int ani = this.jlt.getSelectedIndex();
        int par = this.maet.getSelectedRow();
        int row = this.mpet.getSelectedRow();
        if (this.aep.focus == null) {
            this.agt.renewNodes();
        } else {
            DefaultMutableTreeNode root = new DefaultMutableTreeNode(MainLocale.getLoc(0, "animroot"));
            root.add(new DefaultMutableTreeNode(this.aep.focus));
            this.jta.setModel(new DefaultTreeModel(root));
        }
        this.change(0, x -> {
            if (da != null) {
                this.setA(da);
                this.selectAnimNode(da);
                if (ani >= 0 && ani < da.anims.length) {
                    this.setB(da, ani);
                    if (par >= 0 && par < this.maet.ma.parts.length) {
                        this.setC(par);
                        this.maet.setRowSelectionInterval(par, par);
                        if (row >= 0 && row < this.mpet.part.moves.length) {
                            this.setD(row);
                            this.mpet.setRowSelectionInterval(row, row);
                        }
                    }
                }
            } else {
                this.setA(null);
            }
            this.callBack(null);
        });
    }

    private void addLnrTools() {
        this.jstfs.setEnabled(false);
        this.jstvs.setEnabled(false);
        this.jtrim.setEnabled(false);
        this.addfs.setEnabled(false);
        this.addvs.setEnabled(false);
        this.trimfs.setEnabled(false);
        this.merge.setEnabled(false);
        this.polish.setEnabled(false);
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
            if (AnimProductionMode.vanilla()) {
                return;
            }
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
            if (AnimProductionMode.vanilla()) {
                return;
            }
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
        if (AnimProductionMode.vanilla()) {
            return;
        }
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
        if (AnimProductionMode.vanilla()) {
            return;
        }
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
        if (AnimProductionMode.vanilla()) {
            return;
        }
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

    private void autoRange() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        EAnimD<?> ent = this.ab.getEntity();
        if (ent == null) {
            return;
        }
        int len = ent.len();
        int W = 2000;
        int H = 1000;
        int ox = W / 2;
        int oy = H;
        float oldTime = ent.ind();
        int oldSele = ent.sele;
        /*
         * The selection decoration must not be measured: EPart.drawScale draws a
         * yellow frame 40 px outside the sprite plus the pivot circles, so the
         * measured span was up to 80 px too wide (about 10% for a 700 px animation).
         */
        ent.sele = -1;
        int min = Integer.MAX_VALUE;
        int max = -Integer.MAX_VALUE;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(W, H, java.awt.image.BufferedImage.TYPE_INT_RGB);
        int[] row = new int[W];
        try {
            int f = 0;
            while (f <= len) {
                ent.setTime(f);
                java.awt.Graphics2D g2 = img.createGraphics();
                g2.setColor(java.awt.Color.MAGENTA);
                g2.fillRect(0, 0, W, H);
                common.system.fake.FakeGraphics fg = new utilpc.awt.FG2D(g2);
                fg.translate(ox, oy);
                ent.draw(fg, common.system.P.newP(0.0f, 0.0f), 1.0f);
                g2.dispose();
                int y = 0;
                while (y < H) {
                    img.getRGB(0, y, W, 1, row, 0, W);
                    int x = 0;
                    while (x < W) {
                        if ((row[x] & 0xFFFFFF) != 0xFF00FF) {
                            int rel = x - ox;
                            if (rel < min) {
                                min = rel;
                            }
                            if (rel > max) {
                                max = rel;
                            }
                        }
                        ++x;
                    }
                    ++y;
                }
                ++f;
            }
        } finally {
            ent.sele = oldSele;
            ent.setTime(oldTime);
        }
        if (min > max) {
            return;
        }
        this.aep.setRange(new int[]{Math.round((float)min * RANGE_PER_PIXEL), Math.round((float)max * RANGE_PER_PIXEL)});
        this.setRange();
        boolean truncated = min <= 2 - ox || max >= ox - 2;
        this.autorange.setToolTipText("pixel scan [" + min + ", " + max + "]" + (truncated ? " (truncated)" : ""));
        this.callBack(null);
    }

    /** Resets the attack-range guide to [0,0] without touching any animation data. */
    public void clearRange() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        this.aep.setRange(new int[]{0, 0});
        this.setRange();
        this.callBack(null);
    }

    /**
     * Reverses the current maanim in place (same converter as the "Reverse" button).
     * Returns the number of target groups produced; 0 when there was nothing to reverse.
     */
    public int applyReverse() {
        if (AnimProductionMode.vanilla()) {
            return 0;
        }
        AnimCE ac = this.maet.anim;
        MaAnim ma = this.maet.ma;
        if (ac == null || ma == null) {
            return 0;
        }
        this.change(true);
        int converted = AnimTimeTools.reverse(ma, ac.mamodel);
        if (converted <= 0) {
            this.change(false);
            return 0;
        }
        ac.unSave("maanim reverse");
        this.callBack(null);
        this.change(false);
        this.setB(ac, this.jlt.getSelectedIndex());
        SwingUtilities.invokeLater(this::syncTimelineDialog);
        return converted;
    }

    /**
     * Expands every loop=-1 track to the target total frame length (same converter as the
     * "Unroll -1" button). Returns the number of converted tracks; 0 when nothing changed.
     */
    public int applyUnroll(int target) {
        if (AnimProductionMode.vanilla() || target <= 0 || target > AnimTimeTools.MAX_UNROLL_FRAMES) {
            return 0;
        }
        AnimCE ac = this.maet.anim;
        MaAnim ma = this.maet.ma;
        if (ac == null || ma == null) {
            return 0;
        }
        this.change(true);
        int converted = AnimTimeTools.unrollLoopMinus1(ma, target, ac.mamodel);
        if (converted <= 0) {
            this.change(false);
            return 0;
        }
        ac.unSave("maanim unroll -1 to " + target);
        this.callBack(null);
        this.change(false);
        this.setB(ac, this.jlt.getSelectedIndex());
        SwingUtilities.invokeLater(this::syncTimelineDialog);
        return converted;
    }

    /**
     * Opposite of {@link #applyUnroll}: converts finite-loop tracks (loop != -1) to loop=-1.
     * When part rows are selected only those tracks are converted, otherwise the whole animation.
     * Clean repeated keyframes produced by "Unroll -1" are folded back to one cycle. Returns the
     * number of converted tracks; 0 when nothing changed.
     */
    public int applyCollapseLoop() {
        if (AnimProductionMode.vanilla()) {
            return 0;
        }
        AnimCE ac = this.maet.anim;
        MaAnim ma = this.maet.ma;
        if (ac == null || ma == null) {
            return 0;
        }
        int[] rows = this.maet.getSelectedRows();
        if (AnimTimeTools.countFiniteLoops(ma, rows) <= 0) {
            return 0;
        }
        this.change(true);
        int converted = AnimTimeTools.collapseLoopsToMinus1(ma, rows, ac.mamodel);
        if (converted <= 0) {
            this.change(false);
            return 0;
        }
        ac.unSave("maanim finite loop to -1");
        this.callBack(null);
        this.change(false);
        this.setB(ac, this.jlt.getSelectedIndex());
        SwingUtilities.invokeLater(this::syncTimelineDialog);
        return converted;
    }

    private boolean hasKeyframes(MaAnim ma) {
        if (ma == null || ma.parts == null) {
            return false;
        }
        int lim = Math.min(ma.n, ma.parts.length);
        for (int i = 0; i < lim; ++i) {
            if (ma.parts[i] != null && ma.parts[i].n > 0) {
                return true;
            }
        }
        return false;
    }

    private void onAnimReverse() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        MaAnim ma = this.maet.ma;
        if (ma == null) {
            return;
        }
        String title = Page.get(0, "animreverse");
        if (!this.hasKeyframes(ma)) {
            Opts.pop(Page.get(0, "animreverseempty"), title);
            return;
        }
        if (!Opts.conf(Page.get(0, "animreverseconf"))) {
            return;
        }
        try {
            if (this.applyReverse() <= 0) {
                Opts.pop(Page.get(0, "animreverseempty"), title);
            }
        } catch (Throwable t) {
            Opts.pop(String.valueOf(t), title);
        }
    }

    private void onAnimUnroll() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        MaAnim ma = this.maet.ma;
        if (ma == null) {
            return;
        }
        String title = Page.get(0, "animunroll");
        if (AnimTimeTools.countLoopMinus1(ma) <= 0) {
            Opts.pop(Page.get(0, "animunrollnone"), title);
            return;
        }
        Object input = javax.swing.JOptionPane.showInputDialog(this,
                Page.get(0, "animunrollprompt"), title,
                javax.swing.JOptionPane.QUESTION_MESSAGE, null, null,
                String.valueOf(Math.max(1, ma.max)));
        if (!(input instanceof String)) {
            return;
        }
        int target;
        try {
            target = Integer.parseInt(((String)input).trim());
        } catch (NumberFormatException ex) {
            Opts.pop(Page.get(0, "animunrollbad"), title);
            return;
        }
        if (target <= 0 || target > AnimTimeTools.MAX_UNROLL_FRAMES) {
            Opts.pop(Page.get(0, "animunrollbad"), title);
            return;
        }
        try {
            if (this.applyUnroll(target) <= 0) {
                Opts.pop(Page.get(0, "animunrollnone"), title);
            }
        } catch (Throwable t) {
            Opts.pop(String.valueOf(t), title);
        }
    }

    /**
     * R183 "First = Last": for every selected part track (all tracks when no part row is
     * selected), copies the first keyframe's value into the last keyframe. Frame positions,
     * easing and all other columns stay untouched. Returns the number of tracks changed; 0 when
     * there is nothing to do.
     */
    public int applySeamValues() {
        if (AnimProductionMode.vanilla()) {
            return 0;
        }
        AnimCE ac = this.maet.anim;
        MaAnim ma = this.maet.ma;
        if (ac == null || ma == null) {
            return 0;
        }
        int[] rows = this.maet.getSelectedRows();
        this.change(true);
        int changed = AnimBatchOps.matchLastKeyToFirst(ma, rows);
        if (changed <= 0) {
            this.change(false);
            return 0;
        }
        ac.unSave("maanim last frame = first frame");
        this.callBack(null);
        this.change(false);
        SwingUtilities.invokeLater(this::syncTimelineDialog);
        return changed;
    }

    private void onAnimSeam() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        MaAnim ma = this.maet.ma;
        if (ma == null) {
            return;
        }
        String title = Page.get(0, "animseam");
        try {
            if (this.applySeamValues() <= 0) {
                Opts.pop(Page.get(0, "animseamnone"), title);
            }
        } catch (Throwable t) {
            Opts.pop(String.valueOf(t), title);
        }
    }

    private void onAnimCollapse() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        MaAnim ma = this.maet.ma;
        if (ma == null) {
            return;
        }
        String title = Page.get(0, "animcollapse");
        if (AnimTimeTools.countFiniteLoops(ma, this.maet.getSelectedRows()) <= 0) {
            Opts.pop(Page.get(0, "animcollapsenone"), title);
            return;
        }
        try {
            if (this.applyCollapseLoop() <= 0) {
                Opts.pop(Page.get(0, "animcollapsenone"), title);
            }
        } catch (Throwable t) {
            Opts.pop(String.valueOf(t), title);
        }
    }

    /** Accessors used by the headless UI checks. */
    public JButton reverseButtonForTest() {
        return this.animReverse;
    }

    public JButton unrollButtonForTest() {
        return this.animUnroll;
    }

    public JButton collapseButtonForTest() {
        return this.animCollapse;
    }

    public JButton seamButtonForTest() {
        return this.animSeam;
    }

    public JButton clearRangeButtonForTest() {
        return this.rangeclear;
    }

    public void setRange() {
        String txt = Arrays.toString(this.aep.ranges);
        if (!txt.equals(this.jrange.getText())) {
            this.jrange.setText(txt);
        }
        EAnimD<?> ent = this.ab.getEntity();
        if (ent != null) {
            ent.rangePointers[0] = this.aep.ranges[0];
            ent.rangePointers[1] = this.aep.ranges[1];
        }
    }

    @Override
    protected synchronized void keyTyped(KeyEvent e) {
        super.keyTyped(e);
        if (AnimProductionMode.vanilla())
            return;
        if (this.ab.getEntity() == null)
            return;
        if (java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner()
                instanceof javax.swing.text.JTextComponent)
            return;
        char ch = e.getKeyChar();
        if (ch == 'm' || ch == 'M') {
            int f = Math.round(this.ab.getEntity().ind());
            this.frameMark = f;
            if (e.isShiftDown())
                this.hitMarks.remove(Integer.valueOf(f));
            else
                this.hitMarks.add(Integer.valueOf(f));
            this.timeline.setMark(this.frameMark);
            this.timeline.setMarks(this.hitMarkArray());
            if (this.tldlg != null && this.tldlg.isDisplayable()) {
                this.tldlg.setMark(this.frameMark);
                this.tldlg.setMarks(this.hitMarkArray());
            }
        } else if (ch == 'j' || ch == 'J') {
            int target = this.frameMark;
            if (e.isShiftDown() && !this.hitMarks.isEmpty()) {
                int cur = Math.round(this.ab.getEntity().ind());
                target = this.hitMarks.ceiling(Integer.valueOf(cur + 1)) != null
                        ? this.hitMarks.ceiling(Integer.valueOf(cur + 1)).intValue()
                        : this.hitMarks.first().intValue();
                this.frameMark = target;
                this.timeline.setMark(target);
            }
            if (target >= 0) {
                this.pause = true;
                this.ab.getEntity().setTime(target);
                this.jtl.setValue(CommonStatic.getConfig().performanceModeAnimation
                        ? target * 2 : target);
            }
        }
    }

    @Override
    protected synchronized void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        MaAnimEditPage.set(this.aep, x, y, 950, 0, 1250, 50);
        MaAnimEditPage.set(this.back, x, y, 0, 0, 200, 50);
        MaAnimEditPage.set(this.tlopen, x, y, 1200, 760, 200, 50);
        MaAnimEditPage.set(this.easevis, x, y, 1200, 820, 200, 50);
        MaAnimEditPage.set(this.animExport, x, y, 1200, 880, 200, 50);
        MaAnimEditPage.set(this.animReverse, x, y, 1200, 940, 200, 50);
        MaAnimEditPage.set(this.animUnroll, x, y, 1200, 1000, 200, 50);
        MaAnimEditPage.set(this.animCollapse, x, y, 1200, 1060, 200, 50);
        MaAnimEditPage.set(this.animSeam, x, y, 1200, 1120, 200, 50);
        MaAnimEditPage.set(this.camres, x, y, 350, 0, 200, 50);
        MaAnimEditPage.set(this.zomres, x, y, 560, 0, 200, 50);
        MaAnimEditPage.set(this.range, x, y, 762, 0, 80, 50);
        MaAnimEditPage.set(this.jrange, x, y, 845, 0, 100, 50);
        MaAnimEditPage.set(this.autorange, x, y, 1955, 1200, 100, 50);
        MaAnimEditPage.set(this.rangeclear, x, y, 2060, 1200, 100, 50);
        MaAnimEditPage.set(this.jthr, x, y, 2165, 1200, 85, 50);
        MaAnimEditPage.set(this.polish, x, y, 500, 1200, 200, 50);
        MaAnimEditPage.set(this.adda, x, y, 0, 1200, 290, 45);
        MaAnimEditPage.set(this.rema, x, y, 0, 1245, 290, 45);
        MaAnimEditPage.set(this.merge, x, y, 700, 1200, 200, 50);
        MaAnimEditPage.set(this.addfs, x, y, 900, 1200, 200, 50);
        MaAnimEditPage.set(this.jstfs, x, y, 1100, 1200, 150, 50);
        MaAnimEditPage.set(this.addvs, x, y, 1250, 1200, 200, 50);
        MaAnimEditPage.set(this.jstvs, x, y, 1450, 1200, 150, 50);
        MaAnimEditPage.set(this.trimfs, x, y, 1600, 1200, 200, 50);
        MaAnimEditPage.set(this.jtrim, x, y, 1800, 1200, 150, 50);
        MaAnimEditPage.set(this.addp, x, y, 300, 750, 200, 50);
        MaAnimEditPage.set(this.remp, x, y, 300, 800, 200, 50);
        MaAnimEditPage.set(this.lmul, x, y, 300, 650, 200, 50);
        MaAnimEditPage.set(this.tmul, x, y, 300, 700, 200, 50);
        MaAnimEditPage.set(this.jspv, x, y, 300, 850, 200, 400);
        MaAnimEditPage.set(this.jspma, x, y, 500, 650, 700, 550);
        MaAnimEditPage.set(this.jspmp, x, y, 1400, 650, 850, 550);
        MaAnimEditPage.set(this.jspu, x, y, 0, 50, 300, 400);
        MaAnimEditPage.set(this.jspt, x, y, 0, 450, 300, 300);
        MaAnimEditPage.set(this.jspm, x, y, 0, 750, 300, 450);
        MaAnimEditPage.set((java.awt.Component)((Object)this.ab), x, y, 300, 50, 800, 500);
        MaAnimEditPage.set(this.jspp, x, y, 1100, 50, 300, 500);
        /*
         * 3.1.4: keep the rightmost column and the preview sheet inside a 50 design-unit margin
         * (2250 instead of 2300) so buttons/tables are not clipped at the window edge on scaled
         * displays; the info fields are narrowed to make room for the actions.
         */
        MaAnimEditPage.set(this.sb, x, y, 1400, 50, 850, 500);
        MaAnimEditPage.set(this.addl, x, y, 2000, 550, 200, 50);
        MaAnimEditPage.set(this.reml, x, y, 2000, 600, 200, 50);
        MaAnimEditPage.set(this.jtl, x, y, 300, 550, 900, 100);
        MaAnimEditPage.set(this.timeline, x, y, 1200, 650, 200, 100);
        MaAnimEditPage.set(this.jtb, x, y, 1200, 550, 200, 50);
        MaAnimEditPage.set(this.nex, x, y, 1200, 600, 200, 50);
        MaAnimEditPage.set(this.inft, x, y, 1400, 550, 200, 50);
        MaAnimEditPage.set(this.inff, x, y, 1600, 550, 200, 50);
        MaAnimEditPage.set(this.infv, x, y, 1400, 600, 200, 50);
        MaAnimEditPage.set(this.infm, x, y, 1600, 600, 200, 50);
        MaAnimEditPage.set(this.advs, x, y, 1800, 550, 200, 50);
        MaAnimEditPage.set(this.sort, x, y, 1800, 600, 200, 50);
        this.aep.componentResized(x, y);
        this.maet.setRowHeight(MaAnimEditPage.size(x, y, 50));
        this.mpet.setRowHeight(MaAnimEditPage.size(x, y, 50));
    }

    @Override
    public synchronized void onTimer(int t) {
        super.onTimer(t);
        this.applyVanillaMode();
        SwingUtilities.invokeLater(() -> this.jta.setUI(new TreeNodeExpander(this.jta)));
        if (!this.pause) {
            this.eupdate();
        }
        if (this.ab.getEntity() != null) {
            int[] rp = this.ab.getEntity().rangePointers;
            if (rp[0] != this.aep.ranges[0] || rp[1] != this.aep.ranges[1]) {
                rp[0] = this.aep.ranges[0];
                rp[1] = this.aep.ranges[1];
            }
        }
        if (this.ab.getEntity() != null && this.mpet.part != null) {
            Part p = this.mpet.part;
            EPart ep = this.ab.getEntity().ent[p.ints[0]];
            try {
                this.timeline.setData(this.mpet.part, this.ab.getEntity().len(),
                        this.ab.getEntity().ind());
                if (this.frameMark >= 0)
                    this.timeline.setMark(this.frameMark);
            } catch (Throwable th) {
            }
            this.inft.setText(this.dragPart != null && this.dragText != null ? this.dragText : String.valueOf(Page.get(0, "curframe")) + ": " + this.ab.getEntity().ind());
            this.inff.setText(String.valueOf(Page.get(0, "pframe")) + ": " + (p.frame - (float)p.off));
            this.infv.setText(String.valueOf(Page.get(0, "curvalue")) + ": " + ep.getVal(p.ints[1]));
            this.infm.setText(String.valueOf(Page.get(0, "pvalue")) + ": " + p.vd);
        } else {
            this.setInfoPlaceholders();
        }
        if (this.ab.getEntity() != null) {
            this.mpet.setPlayhead(Math.round(this.ab.getEntity().ind()));
            AnimPreview.apply(this.ab.getEntity());
        }
        try {
            CommonStatic.Config ocfg = CommonStatic.getConfig();
            int pc = ocfg == null ? 1 : Math.max(1, Math.min(3, ocfg.onionPrevCount));
            int nc = ocfg == null ? 1 : Math.max(1, Math.min(3, ocfg.onionNextCount));
            EditHead.updateOnionKeyframes(this.mpet.part,
                    this.ab.getEntity() == null ? 0.0f : this.ab.getEntity().ind(), pc, nc);
            EditHead.onionRefFrame = this.frameMark;
        } catch (Throwable th) {
        }
        this.timeline.setMarks(this.hitMarkArray());
        this.tlopen.setEnabled(this.maet.ma != null);
        this.easevis.setEnabled(this.maet.ma != null);
        this.animReverse.setEnabled(this.maet.ma != null);
        this.animUnroll.setEnabled(this.maet.ma != null);
        this.animCollapse.setEnabled(this.maet.ma != null);
        this.animSeam.setEnabled(this.maet.ma != null);
        this.syncTimelineDialog();
        this.sb.paint(this.sb.getGraphics());
        this.ab.draw();
        try {
            int c = page.anim.AnimViewerBg.get();
            ((java.awt.Component)this.ab).setBackground(c == -1
                    ? new java.awt.Color(70, 140, 160) : new java.awt.Color(c));
        } catch (Throwable th) {
        }
    }

    /** opens the modeless multi-lane timeline for the current animation */
    private void openTimelineDialog() {
        if (AnimProductionMode.vanilla())
            return;
        if (this.maet.anim == null || this.maet.ma == null || this.ab.getEntity() == null)
            return;
        if (this.tldlg == null || !this.tldlg.isDisplayable()) {
            this.tldlg = new AnimTimelineDialog(this, this.maet.anim, this.maet.ma,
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
        if (this.maet.anim == null || this.maet.ma == null || this.ab.getEntity() == null) {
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
        this.tldlg.sync(this.maet.anim, this.maet.ma, this.ab.getEntity().len(),
                this.ab.getEntity().ind(), cp);
        if (this.frameMark >= 0)
            this.tldlg.setMark(this.frameMark);
        this.tldlg.setMarks(this.hitMarkArray());
    }

    /*
     * shared PNG / GIF export dialog for the maanim editor. The selected state (jlt) is the
     * initial state; the dialog can export a transparent/white PNG of its start frame, a GIF with
     * a chosen frame count or range, or one full cycle of any state (e.g. WALK).
     */
    public void openExportDialog() {
        if (AnimProductionMode.vanilla())
            return;
        AnimCE ac = this.curAnim != null ? this.curAnim : this.maet.anim;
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
        int initial = this.jlt.getSelectedIndex();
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

    public int currentStateForTest() {
        return this.jlt.getSelectedIndex();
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

    private int[] hitMarkArray() {
        int[] out = new int[this.hitMarks.size()];
        int i = 0;
        for (Integer m : this.hitMarks)
            out[i++] = m.intValue();
        return out;
    }

    private void refreshAfterTimelineEdit() {
        if (this.maet.anim == null || this.maet.ma == null)
            return;
        this.maet.tableChanged(new javax.swing.event.TableModelEvent(this.maet));
        this.mpet.tableChanged(new javax.swing.event.TableModelEvent(this.mpet));
        this.maet.repaint();
        this.mpet.repaint();
        this.callBack(null);
        SwingUtilities.invokeLater(this::syncTimelineDialog);
    }

    private void openEasingVisualizer() {
        if (AnimProductionMode.vanilla())
            return;
        try {
            int row = this.maet.getSelectedRow();
            if (row < 0 && this.maet.getSelectedRows().length > 0)
                row = this.maet.getSelectedRows()[0];
            Part part = this.mpet.part;
            if (part == null && this.maet.ma != null) {
                for (int i = 0; i < this.maet.ma.n; ++i) {
                    Part p = this.maet.ma.parts[i];
                    if (p != null && p.moves != null && p.moves.length >= 2) {
                        part = p;
                        break;
                    }
                }
            }
            String nm = "";
            try {
                int ti = this.jlt.getSelectedIndex();
                if (this.maet.anim != null && ti >= 0) {
                    String[] ns = this.maet.anim.names();
                    if (ti < ns.length)
                        nm = ns[ti];
                }
            } catch (Throwable th) {
            }
            this.closeExportDialog();
            this.changePanel(new MaanimEasingPage(this, this.maet.anim, this.maet.ma, part,
                    Math.max(0, row), nm));
        } catch (Throwable th) {
        }
    }

    private void addListeners() {
        this.back.addActionListener(arg0 -> {
            this.closeExportDialog();
            this.changePanel(this.getFront());
        });
        this.tlopen.addActionListener(a -> this.openTimelineDialog());
        this.easevis.addActionListener(a -> this.openEasingVisualizer());
        this.animExport.setLnr(e -> this.openExportDialog());
        this.animReverse.addActionListener(a -> this.onAnimReverse());
        this.animUnroll.addActionListener(a -> this.onAnimUnroll());
        this.animCollapse.addActionListener(a -> this.onAnimCollapse());
        this.animSeam.addActionListener(a -> this.onAnimSeam());
        this.camres.setLnr(x -> {
            AnimBox.ori.x = 0.0f;
            AnimBox.ori.y = 0.0f;
        });
        this.zomres.setLnr(x -> this.ab.setSiz(0.5f));
        this.jta.addTreeSelectionListener(a -> {
            if (this.isAdj()) {
                return;
            }
            TreePath path = this.jta.getSelectionPath();
            if (path == null || !(path.getLastPathComponent() instanceof DefaultMutableTreeNode)) {
                return;
            }
            DefaultMutableTreeNode node = (DefaultMutableTreeNode)path.getLastPathComponent();
            if (!(node.getUserObject() instanceof AnimCE)) {
                return;
            }
            this.setA((AnimCE)node.getUserObject());
        });
        this.jlt.addListSelectionListener(arg0 -> {
            if (this.isAdj() || this.jlt.getValueIsAdjusting()) {
                return;
            }
            TreePath path = this.jta.getSelectionPath();
            if (path == null || !(path.getLastPathComponent() instanceof DefaultMutableTreeNode)) {
                return;
            }
            DefaultMutableTreeNode node = (DefaultMutableTreeNode)path.getLastPathComponent();
            if (!(node.getUserObject() instanceof AnimCE)) {
                return;
            }
            this.maet.clearSelection();
            AnimCE da = (AnimCE)node.getUserObject();
            int ind = this.jlt.getSelectedIndex();
            this.setB(da, ind);
        });
        this.jlp.addListSelectionListener(arg0 -> {
            if (this.isAdj() || arg0.getValueIsAdjusting()) {
                return;
            }
            this.sb.setSprite(this.jlp.getSelectedIndex(), false);
        });
        this.jlm.addListSelectionListener(arg0 -> {
            if (this.isAdj() || this.jlm.getValueIsAdjusting() || this.maet.ma == null) {
                return;
            }
            int ind = this.jlm.getSelectedIndex();
            int i = 0;
            while (i < this.maet.ma.n) {
                if (this.maet.ma.parts[i].ints[0] == ind) {
                    this.setC(i);
                    return;
                }
                ++i;
            }
            this.setC(-1);
        });
    }

    private void addListeners$1() {
        ListSelectionModel lsm = this.maet.getSelectionModel();
        lsm.addListSelectionListener(e -> {
            if (this.isAdj() || lsm.getValueIsAdjusting()) {
                return;
            }
            int ind = this.maet.getSelectedRow();
            this.change(ind, this::setC);
        });
        this.addp.addActionListener(arg0 -> this.change(0, x -> {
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
            int modif = this.jlv.getSelectedIndex() == -1 ? 5 : Integer.parseInt(this.jlv.getSelectedValue().split(" ")[0]);
            Part np = new Part(Math.max(0, this.jlm.getSelectedIndex()), modif);
            np.validate();
            ma.parts[ind] = np;
            ma.validate();
            this.maet.anim.unSave("maanim add part");
            this.callBack(null);
            lsm.setSelectionInterval(ind, ind);
            this.setC(ind);
            int h = this.mpet.getRowHeight();
            this.mpet.scrollRectToVisible(new Rectangle(0, h * ind, 1, h));
        }));
        this.remp.addActionListener(arg0 -> this.change(0, x -> {
            if (this.maet.getCellEditor() != null) {
                this.maet.getCellEditor().stopCellEditing();
            }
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
        }));
        this.tmul.setLnr(x -> {
            if (x.isTemporary()) {
                return;
            }
            this.applySpeedMultiplier();
        });
        this.tmul.addActionListener(e -> this.applySpeedMultiplier());
    }

    /** speed % field: Enter or leaving the field asks for confirmation, then rescales */
    private void applySpeedMultiplier() {
        if (AnimProductionMode.vanilla() || this.changing) {
            return;
        }
            float d = (float)CommonStatic.parseIntN(this.tmul.getText()) * 0.01f;
            if (d <= 0.0f || !Opts.conf(String.valueOf(d < 1.0f ? "Decrease " : "Increase ") + "animation speed to " + d * 100.0f + "%?")) {
                this.tmul.setText("");
                return;
            }
            this.changing = true;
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

    private void addListeners$2() {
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

    private void addListeners$3() {
        this.jtb.addActionListener(arg0 -> {
            this.pause = this.jtb.isSelected();
            this.jtl.setEnabled(this.pause && this.ab.getEntity() != null);
        });
        this.nex.addActionListener(arg0 -> this.eupdate());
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
        this.advs.setLnr(e -> {
            if (AnimProductionMode.vanilla()) {
                return;
            }
            int i = this.jlt.getSelectedIndex();
            if (this.maet.anim == null || i < 0 || i >= ((AnimU.UType[])this.maet.anim.types).length)
                return;
            this.closeExportDialog();
            this.changePanel(new AdvAnimEditPage(this, this.maet.anim, ((AnimU.UType[])this.maet.anim.types)[i]));
        });
        this.sort.setLnr(x -> Arrays.sort(this.maet.ma.parts));
        this.adda.setLnr(x -> {
            AnimCE ac = this.curAnim;
            if (ac == null || !ac.addAtkAnim())
                return;
            this.setA(ac);
            this.jlt.setSelectedIndex(((AnimU.UType[])ac.types).length - 1);
        });
        this.rema.setLnr(x -> {
            AnimCE ac = this.curAnim;
            if (ac == null || !ac.removeAtkAnim(this.jlt.getSelectedIndex()))
                return;
            this.setA(ac);
        });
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

    /**
     * R63: original BCU animation production system (vanillaAnimSystem).
     *
     * <p>Only the classic editor controls stay visible: animation tree / state list, part and
     * keyframe tables, add / remove part and line, add / remove attack animation, sort, camera and
     * zoom reset, undo / save / view / ImgCut / Model / Anim, playback, frame slider, preview and
     * the core value fields. Timeline, export and batch tools are hidden and their actions also refuse to run:
     * multi-lane timeline (button and embedded strip), easing curve, PNG/GIF export, advanced
     * editor, batch polish/merge/time/value/trim tools, auto range and speed tools. EditHead hides
     * its own extra controls. Switching the config back restores every control.</p>
     */
    private void applyVanillaMode() {
        boolean vanilla = AnimProductionMode.vanilla();
        if (this.aep != null) {
            this.aep.applyVanillaMode();
        }
        if (this.vanillaApplied == vanilla) {
            return;
        }
        this.vanillaApplied = vanilla;
        java.awt.Component[] forkTools = new java.awt.Component[]{
                this.timeline, this.tlopen, this.easevis, this.animExport, this.animReverse, this.animUnroll, this.advs,
                this.animCollapse,
                this.animSeam,
                this.polish, this.merge, this.addfs, this.jstfs,
                this.addvs, this.jstvs, this.trimfs, this.jtrim,
                this.range, this.jrange, this.autorange, this.rangeclear, this.jthr,
                this.lmul, this.tmul
        };
        for (java.awt.Component c : forkTools) {
            if (c != null) {
                c.setVisible(!vanilla);
            }
        }
        if (vanilla) {
            this.closeExportDialog();
            if (this.tldlg != null && this.tldlg.isDisplayable()) {
                this.tldlg.setVisible(false);
            }
        }
        this.revalidate();
        this.repaint();
    }

    private void ini() {
        this.add(this.timeline);
        this.add(this.tlopen);
        this.add(this.easevis);
        this.add(this.animExport);
        this.add(this.animReverse);
        this.add(this.animUnroll);
        this.animReverse.setEnabled(false);
        this.animUnroll.setEnabled(false);
        this.add(this.animCollapse);
        this.animCollapse.setEnabled(false);
        this.add(this.animSeam);
        this.animSeam.setEnabled(false);
        this.add(this.aep);
        this.add(this.back);
        this.add(this.camres);
        this.add(this.zomres);
        this.add(this.jspu);
        this.add(this.jspp);
        this.add(this.jspt);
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
        this.add(this.sb);
        this.add((java.awt.Component)((Object)this.ab));
        this.add(this.inft);
        this.add(this.inff);
        this.add(this.infv);
        this.add(this.infm);
        this.add(this.lmul);
        this.add(this.tmul);
        this.add(this.advs);
        this.add(this.adda);
        this.add(this.rema);
        this.add(this.range);
        this.add(this.jrange);
        this.add(this.autorange);
        this.add(this.rangeclear);
        this.add(this.jthr);
        this.autorange.addActionListener(e -> this.autoRange());
        this.rangeclear.addActionListener(e -> this.clearRange());
        AnimTip.set(this.autorange, "tip_autorange");
        AnimTip.set(this.rangeclear, "tip_rangeclear");
        AnimTip.set(this.jthr, "tip_autorange");
        this.jrange.setLnr(l -> {
            if (AnimProductionMode.vanilla()) {
                return;
            }
            this.aep.setRange(CommonStatic.parseIntsN(this.jrange.getText()));
        });
        this.add(this.polish);
        this.add(this.merge);
        this.add(this.addfs);
        this.add(this.jstfs);
        this.add(this.addvs);
        this.add(this.jstvs);
        this.add(this.trimfs);
        this.add(this.jtrim);
        AnimTip.set(this.back, "tip_back");
        AnimTip.set(this.camres, "tip_camres");
        AnimTip.set(this.zomres, "tip_zomres");
        AnimTip.set(this.range, "tip_range");
        AnimTip.set(this.jrange, "tip_range");
        AnimTip.set(this.polish, "tip_polish");
        AnimTip.set(this.merge, "tip_merge");
        AnimTip.set(this.addfs, "tip_addfs");
        AnimTip.set(this.jstfs, "tip_addfs");
        AnimTip.set(this.addvs, "tip_addvs");
        AnimTip.set(this.jstvs, "tip_addvs");
        AnimTip.set(this.trimfs, "tip_trim");
        AnimTip.set(this.jtrim, "tip_trim");
        AnimTip.set(this.jtb, "tip_pause");
        AnimTip.set(this.nex, "tip_next");
        AnimTip.set(this.addl, "tip_addl");
        AnimTip.set(this.reml, "tip_reml");
        AnimTip.set(this.jtl, "tip_tl");
        AnimTip.set(this.jspma, "tip_part");
        AnimTip.set(this.jspmp, "tip_key");
        AnimTip.set(this.sb, "tip_sprite");
        /* R77: explain every editor button / field / list on hover. */
        AnimTip.set(this.tlopen, "tip_animtimeline");
        AnimTip.set(this.easevis, "tip_easevis");
        AnimTip.set(this.animExport, "tip_animexport");
        AnimTip.set(this.animReverse, "tip_animreverse");
        AnimTip.set(this.animUnroll, "tip_animunroll");
        AnimTip.set(this.animCollapse, "tip_animcollapse");
        AnimTip.set(this.animSeam, "tip_animseam");
        AnimTip.set(this.addp, "tip_addp");
        AnimTip.set(this.remp, "tip_remp");
        AnimTip.set(this.advs, "tip_advs");
        AnimTip.set(this.adda, "tip_addatk");
        AnimTip.set(this.rema, "tip_rematk");
        AnimTip.set(this.sort, "tip_sort");
        AnimTip.set(this.inft, "tip_infobar");
        AnimTip.set(this.inff, "tip_infobar");
        AnimTip.set(this.infv, "tip_infobar");
        AnimTip.set(this.infm, "tip_infobar");
        AnimTip.set(this.jta, "tip_animtree");
        AnimTip.set(this.jspu, "tip_animtree");
        AnimTip.set(this.jlt, "tip_animlist");
        AnimTip.set(this.jspt, "tip_animlist");
        AnimTip.set(this.jlp, "tip_imgpart");
        AnimTip.set(this.jspp, "tip_imgpart");
        AnimTip.set(this.jlm, "tip_partlist");
        AnimTip.set(this.jspm, "tip_partlist");
        AnimTip.set(this.jlv, "tip_modlist");
        AnimTip.set(this.jspv, "tip_modlist");
        AnimTip.set(this.timeline, "tip_timeline");
        AnimTip.set(this.tmul, "tip_tmul");
        this.tmul.setHint(MainLocale.getLoc(0, "speedp"));
        AnimTip.set(this.lmul, "tip_speed");
        this.addLnrTools();
        this.setRange();
        /* R77: the four live-info boxes are never blank (the old empty first box looked like a
         * missing-text button in the right panel). */
        this.setInfoPlaceholders();
        this.add(this.sort);
        this.agt.renewNodes();
        this.jta.setCellRenderer(new AnimTreeRenderer());
        SwingUtilities.invokeLater(() -> this.jta.setUI(new TreeNodeExpander(this.jta)));
        this.inft.setBorder(BorderFactory.createEtchedBorder());
        this.inff.setBorder(BorderFactory.createEtchedBorder());
        this.infv.setBorder(BorderFactory.createEtchedBorder());
        this.infm.setBorder(BorderFactory.createEtchedBorder());
        this.lmul.setBorder(BorderFactory.createEtchedBorder());
        this.addp.setEnabled(false);
        this.remp.setEnabled(false);
        this.addl.setEnabled(false);
        this.reml.setEnabled(false);
        this.jtl.setEnabled(false);
        this.advs.setEnabled(false);
        this.sort.setEnabled(false);
        this.adda.setEnabled(false);
        this.rema.setEnabled(false);
        this.jtl.setPaintTicks(true);
        this.jtl.setPaintLabels(true);
        this.addListeners();
        this.addListeners$1();
        this.addListeners$2();
        this.addListeners$3();
        AnimExportUi.configure(this.animExport);
    }

    /** R77: localized "no value yet" text for the four live-info boxes (never an empty box). */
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

    private void setA(AnimCE dan) {
        this.closeExportDialog();
        this.change(dan, anim -> {
            this.curAnim = anim;
            this.animExport.setEnabled(anim != null);
            this.aep.setAnim((AnimCE)anim);
            if (anim == null) {
                this.jlt.setListData((String[])new String[0]);
                this.sb.setAnim(null);
                this.jlp.setListData((String[])new String[0]);
                this.setB(null, -1);
                return;
            }
            int ind = this.jlt.getSelectedIndex();
            String[] val = anim.names();
            this.jlt.setListData((String[])val);
            if (ind >= val.length) {
                ind = val.length - 1;
            }
            this.jlt.setSelectedIndex(ind);
            this.setB((AnimCE)anim, ind);
            this.sb.setAnim((AnimCE)anim);
            ImgCut ic = anim.imgcut;
            String[] name = new String[ic.n];
            int i = 0;
            while (i < ic.n) {
                name[i] = String.valueOf(i) + " " + ic.strs[i];
                ++i;
            }
            this.jlp.setListData((String[])name);
            MaModel mm = anim.mamodel;
            name = new String[mm.n];
            int i2 = 0;
            while (i2 < mm.n) {
                name[i2] = String.valueOf(i2) + " " + mm.strs0[i2];
                ++i2;
            }
            this.jlm.setListData((String[])name);
        });
    }

    private void setB(AnimCE ac, int ind) {
        this.change(0, x -> {
            if (ac != null && (ind < 0 || ind >= ((AnimU.UType[])ac.types).length))
                return;
            MaAnim anim = ac == null || ind < 0 ? null : ac.getMaAnim(((AnimU.UType[])ac.types)[ind]);
            this.animReverse.setEnabled(anim != null);
            this.animUnroll.setEnabled(anim != null);
            this.animCollapse.setEnabled(anim != null);
            this.animSeam.setEnabled(anim != null);
            this.addp.setEnabled(anim != null);
            this.adda.setEnabled(this.curAnim != null
                    && this.curAnim.id != null
                    && this.curAnim.id.base == common.pack.Source.BasePath.ANIM
                    && ((AnimU.UType[])this.curAnim.types).length >= AnimU.TYPE7.length
                    && this.curAnim.getExtraAtkCount() < 9);
            this.rema.setEnabled(ac != null && ind >= AnimU.TYPE7.length);
            this.tmul.setEditable(anim != null);
            this.advs.setEnabled(anim != null);
            this.sort.setEnabled(anim != null);
            this.jtl.setEnabled(anim != null);
            if (ac == null || ind == -1) {
                this.maet.setAnim(null, null);
                this.ab.setEntity(null);
                this.setC(-1);
                return;
            }
            int row = this.maet.getSelectedRow();
            this.maet.setAnim(ac, anim);
            this.ab.setEntity(ac.getEAnim(((AnimU.UType[])ac.types)[ind]));
            if (ac != this.markAnim || ind != this.markType) {
                this.markAnim = ac;
                this.markType = ind;
                this.frameMark = -1;
                this.hitMarks.clear();
                AnimPreview.clear();
                this.timeline.setMark(-1);
                this.timeline.setMarks(new int[0]);
            }
            this.setRange();
            if (row >= this.maet.getRowCount()) {
                this.maet.clearSelection();
                row = -1;
            }
            this.setC(row);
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
        });
    }

    private void setC(int ind) {
        this.remp.setEnabled(ind >= 0);
        this.addl.setEnabled(ind >= 0);
        Part p = ind < 0 || ind >= this.maet.ma.parts.length ? null : this.maet.ma.parts[ind];
        this.change(0, x -> {
            this.mpet.setAnim(this.maet.anim, this.maet.ma, p);
            this.mpet.clearSelection();
            this.ab.setSele(p == null ? -1 : p.ints[0]);
            if (ind >= 0) {
                if (p != null) {
                    int par = p.ints[0];
                    this.jlm.setSelectedIndex(par);
                    this.jlv.setSelectedIndex(this.mpet.part.ints[1]);
                    if (this.maet.getSelectedRow() != ind) {
                        this.maet.setRowSelectionInterval(ind, ind);
                        this.maet.scrollRectToVisible(this.maet.getCellRect(ind, 0, true));
                    }
                    this.ab.setSele(par);
                    int ic = this.mpet.anim.mamodel.parts[par][2];
                    this.jlp.setSelectedIndex(ic);
                    Rectangle r = this.jlp.getCellBounds(ic, ic);
                    if (r != null) {
                        this.jlp.scrollRectToVisible(r);
                    }
                    this.sb.setSprite(this.jlp.getSelectedIndex(), false);
                }
            } else {
                this.maet.clearSelection();
            }
        });
        this.setD(-1);
    }

    private void setD(int ind) {
        this.reml.setEnabled(ind >= 0);
        if (ind >= 0 && this.mpet.part.ints[1] == 2) {
            this.change(this.mpet.part.moves[ind][1], this.jlp::setSelectedIndex);
            this.sb.setSprite(this.jlp.getSelectedIndex(), false);
        }
    }

    /** editor state captured before undo/redo so the user keeps their place */
    public static final class UndoState {
        public int animIndex;
        public int[] partRows;
        public int[] keyRows;
        public float time;
        public float zoom;
        public boolean timelineOpen;
        public double timelineStart;
        public double timelineLen;
        public int timelinePart;
    }

    public UndoState captureUndoState() {
        UndoState s = new UndoState();
        s.animIndex = this.jlt.getSelectedIndex();
        s.partRows = this.maet.getSelectedRows();
        s.keyRows = this.mpet.getSelectedRows();
        s.time = this.ab.getEntity() == null ? 0.0f : this.ab.getEntity().ind();
        s.zoom = this.ab.getSiz();
        if (this.tldlg != null && this.tldlg.isDisplayable()) {
            AnimTimeline dtl = this.tldlg.getTimeline();
            s.timelineOpen = true;
            s.timelineStart = dtl.getViewStart();
            s.timelineLen = dtl.getViewLen();
            s.timelinePart = dtl.getCurrentPart();
        }
        return s;
    }

    /** re-applies the captured part/key selection, playhead and preview/timeline zoom after undo/redo */
    public void restoreUndoState(UndoState s) {
        if (s == null)
            return;
        if (this.curAnim != null && s.animIndex >= 0 && s.animIndex < ((AnimU.UType[])this.curAnim.types).length
                && this.jlt.getSelectedIndex() != s.animIndex) {
            this.jlt.setSelectedIndex(s.animIndex);
            this.setB(this.curAnim, s.animIndex);
        }
        if (this.maet.ma != null && s.partRows != null && s.partRows.length > 0) {
            int first = -1;
            for (int r : s.partRows)
                if (r >= 0 && r < this.maet.getRowCount() && (first < 0 || r < first))
                    first = r;
            if (first >= 0) {
                this.setC(first);
                this.maet.setRowSelectionInterval(first, first);
                for (int r : s.partRows)
                    if (r >= 0 && r < this.maet.getRowCount() && r != first)
                        this.maet.addRowSelectionInterval(r, r);
            }
        }
        if (s.keyRows != null && s.keyRows.length > 0 && this.mpet.getRowCount() > 0) {
            int first = -1;
            for (int r : s.keyRows)
                if (r >= 0 && r < this.mpet.getRowCount() && (first < 0 || r < first))
                    first = r;
            if (first >= 0) {
                this.setD(first);
                this.mpet.setRowSelectionInterval(first, first);
                for (int r : s.keyRows)
                    if (r >= 0 && r < this.mpet.getRowCount() && r != first)
                        this.mpet.addRowSelectionInterval(r, r);
            }
        }
        EAnimD<?> ent = this.ab.getEntity();
        if (ent != null) {
            ent.setTime(Math.max(0.0f, s.time));
            if (this.jtl != null) {
                int v = Math.round(CommonStatic.getConfig().performanceModeAnimation ? s.time * 2.0f : s.time);
                this.jtl.setValue(Math.max(this.jtl.getMinimum(), Math.min(this.jtl.getMaximum(), v)));
            }
        }
        if (s.zoom > 0.0f && Float.isFinite(s.zoom))
            this.ab.setSiz(s.zoom);
        if (s.timelineOpen && this.tldlg != null && this.tldlg.isDisplayable()) {
            AnimTimeline dtl = this.tldlg.getTimeline();
            dtl.setView(s.timelineStart, s.timelineLen);
            dtl.setCurrentPart(s.timelinePart);
        }
    }
}
