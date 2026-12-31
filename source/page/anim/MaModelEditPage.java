
package page.anim;

import common.CommonStatic;
import common.system.P;
import common.util.anim.AnimCE;
import common.util.anim.EAnimS;
import common.util.anim.ImgCut;
import common.util.anim.MaAnim;
import common.util.anim.MaModel;
import common.util.anim.Part;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.Arrays;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import page.JBTN;
import page.JTF;
import page.MenuBarHandler;
import page.MainLocale;
import page.Page;
import page.anim.AbEditPage;
import page.anim.AnimGroupTree;
import page.anim.EditHead;
import page.anim.MMTree;
import page.anim.MaModelEditTable;
import page.anim.ModelBox;
import page.anim.SpriteBox;
import page.support.AnimTreeRenderer;
import page.support.TreeNodeExpander;

public class MaModelEditPage
extends Page
implements AbEditPage {
    private static final long serialVersionUID = 1L;
    private static final float res = 0.95f;
    private final JBTN back = new JBTN(0, "back");
    private final JTree jlt = new JTree();
    private final AnimGroupTree agt = new AnimGroupTree(this.jlt);
    private final JScrollPane jspu = new JScrollPane(this.jlt);
    private final JList<String> jlp = new JList();
    private final JScrollPane jspp = new JScrollPane(this.jlp);
    private final JTree jtr = new JTree();
    private final JScrollPane jsptr = new JScrollPane(this.jtr);
    private final MaModelEditTable mmet = new MaModelEditTable(this);
    private final JScrollPane jspmm = new JScrollPane(this.mmet);
    private final SpriteBox sb = new SpriteBox(this);
    private final ModelBox mb = ModelBox.getInstance();
    private final JBTN revt = new JBTN(0, "revt");
    private final JBTN addl = new JBTN(0, "addl");
    private final JBTN reml = new JBTN(0, "reml");
    private final JBTN rema = new JBTN(0, "rema");
    private final JBTN copyBranch = new JBTN(0, "copybranch");
    private final JBTN sort = new JBTN(0, "sort");
    private final JBTN camres = new JBTN(0, "rescam");
    private final JBTN zomres = new JBTN(0, "reszom");
    private final JLabel range = new JLabel(MainLocale.getLoc(0, "range"));
    private final JTF jrange = new JTF("[0,0]");
    private final JBTN zenm = new JBTN(0, "zenmode");
    private final EditHead aep;
    private Point p = null;
    private MMTree mmt;
    boolean dragged = false;

    private AnimCE filterAnim;

    private boolean vanillaApplied;

    public MaModelEditPage(Page p) {
        super(p);
        this.aep = new EditHead(this, 2);
        this.ini();
        this.applyVanillaMode();
        this.agt.renewNodes();
    }

    public MaModelEditPage(Page p, EditHead bar) {
        super(p);
        this.aep = bar;
        this.ini();
        this.applyVanillaMode();
        this.agt.renewNodes();
    }

    @Override
    protected JButton getBackButton() {
        return this.back;
    }

    @Override
    public void callBack(Object obj) {
        this.change(obj, o -> {
            if (o instanceof int[]) {
                int[] rs = (int[])o;
                this.mmet.setRowSelectionInterval(rs[0], rs[1]);
                this.setB(rs[0]);
            }
            if (this.mb.getEntity() != null) {
                this.mb.getEntity().organize();
            }
            if (o instanceof SpriteBox && this.mmet.anim != null) {
                String[] name = new String[this.mmet.anim.imgcut.n];
                int i = 0;
                while (i < name.length) {
                    name[i] = String.valueOf(i) + " " + this.mmet.anim.imgcut.strs[i];
                    ++i;
                }
                this.jlp.setListData((String[])name);
                if (this.sb.sele >= 0) {
                    this.jlp.getSelectionModel().setSelectionInterval(this.sb.sele, this.sb.sele);
                    int[] selected = this.mmet.getSelectedRows();
                    int[][] cells = this.mmet.mm.parts;
                    int[] nArray = selected;
                    int n = selected.length;
                    int n2 = 0;
                    while (n2 < n) {
                        int i2 = nArray[n2];
                        cells[i2][2] = this.sb.sele;
                        ++n2;
                    }
                    this.mmet.anim.unSave("mamodel sprite select");
                } else {
                    this.jlp.clearSelection();
                }
            }
            this.setTree(this.mmet.anim);
        });
    }

    private void selectAnimNode(AnimCE ac) {
        DefaultMutableTreeNode selectedNode = this.agt.findAnimNode(ac, null);
        if (selectedNode != null) {
            this.agt.expandCurrentAnimNode(selectedNode);
            this.jlt.setSelectionPath(new TreePath(selectedNode.getPath()));
        } else {
            this.jlt.clearSelection();
        }
    }

    @Override
    public void setSelection(AnimCE anim) {
        this.change(anim, ac -> {
            this.selectAnimNode((AnimCE)ac);
            this.setA((AnimCE)ac);
        });
    }

    private P realScale(int[] part, boolean ignoreFirst) {
        P scale;
        P p = scale = ignoreFirst ? new P(1.0f, 1.0f) : new P((float)part[8] / 1000.0f, (float)part[9] / 1000.0f);
        if (part[0] != -1) {
            scale.times(this.realScale(this.mmet.mm.parts[part[0]], false));
        }
        return scale;
    }

    private int realAngle(int[] part, boolean ignoreFirst) {
        int angle;
        int n = angle = ignoreFirst ? 0 : part[10];
        if (part[0] != -1) {
            angle += this.realAngle(this.mmet.mm.parts[part[0]], false);
        }
        return angle;
    }

    private void nudge(int dx, int dy) {
        if (AnimProductionMode.vanilla()) {

            return;
        }
        int[] rows = this.mmet.getSelectedRows();
        if (rows.length == 0)
            return;
        int[][] parts = this.mmet.mm.parts;
        boolean changed = false;
        for (int i : rows) {
            if (i < 0 || i >= parts.length)
                continue;
            if (AnimPreview.isLocked(i))
                continue;

            if (i == 0) {
                parts[i][4] -= dx;
                parts[i][5] -= dy;
            } else {
                parts[i][4] += dx;
                parts[i][5] += dy;
            }
            changed = true;
        }
        if (!changed)
            return;
        try {
            this.mb.getEntity().organize();
        } catch (Throwable th) {
        }
        this.mmet.anim.unSave("mamodel nudge");
    }

    public static javax.swing.KeyStroke[] nudgeStrokes() {
        int ctrl = java.awt.event.InputEvent.CTRL_DOWN_MASK;
        int ctrlShift = ctrl | java.awt.event.InputEvent.SHIFT_DOWN_MASK;
        int[] vks = {java.awt.event.KeyEvent.VK_LEFT, java.awt.event.KeyEvent.VK_RIGHT,
                java.awt.event.KeyEvent.VK_UP, java.awt.event.KeyEvent.VK_DOWN};
        javax.swing.KeyStroke[] out = new javax.swing.KeyStroke[8];
        int n = 0;
        for (int mod : new int[]{ctrl, ctrlShift})
            for (int vk : vks)
                out[n++] = javax.swing.KeyStroke.getKeyStroke(vk, mod);
        return out;
    }

    private void bindNudge() {
        javax.swing.KeyStroke[] strokes = nudgeStrokes();
        int[][] deltas = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-10, 0}, {10, 0}, {0, -10}, {0, 10}};
        for (int k = 0; k < strokes.length; ++k) {
            if (strokes[k] == null)
                continue;
            final int dx = deltas[k][0];
            final int dy = deltas[k][1];
            this.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).put(strokes[k], "nudge" + k);
            this.getActionMap().put("nudge" + k, new javax.swing.AbstractAction() {
                private static final long serialVersionUID = 1L;

                @Override
                public void actionPerformed(java.awt.event.ActionEvent e) {
                    nudge(dx, dy);
                }
            });
        }
    }

    @Override
    protected void mouseDragged(MouseEvent e) {
        if (this.p == null) {
            return;
        }
        java.awt.Component canvas = (java.awt.Component)(Object)this.mb;
        Point cur = Page.previewPoint(e, canvas);
        int[] rows = this.mmet.getSelectedRows();
        if (rows.length == 0 || e.isShiftDown()) {
            ModelBox.ori.x += (float)(this.p.x - cur.x);
            ModelBox.ori.y += (float)(this.p.y - cur.y);
            this.p = cur;
        } else {

            int[] free = new int[rows.length];
            int freeN = 0;
            for (int r : rows)
                if (!AnimPreview.isLocked(r))
                    free[freeN++] = r;
            if (freeN == 0) {
                this.p = cur;
                return;
            }
            if (freeN != rows.length)
                rows = java.util.Arrays.copyOf(free, freeN);
            int modifier;
            boolean isCtrlDown;
            this.dragged = true;
            int[][] parts = this.mmet.mm.parts;
            Point p0 = this.mb.getPoint(this.p);
            this.p = cur;
            Point p1 = this.mb.getPoint(this.p);
            int modifiers = e.getModifiers();
            boolean bl = isCtrlDown = (modifiers & (modifier = Toolkit.getDefaultToolkit().getMenuShortcutKeyMask())) != 0;
            if (SwingUtilities.isRightMouseButton(e)) {
                int[] nArray = rows;
                int n = rows.length;
                int n2 = 0;
                while (n2 < n) {
                    int i = nArray[n2];
                    int[] part = parts[i];
                    int x = this.getRootPane().getWidth();
                    int y = this.getRootPane().getHeight() - MenuBarHandler.getBar().getHeight();
                    Point p2 = this.mb.getPoint(new Point(MaModelEditPage.size(x, y, 400), MaModelEditPage.size(x, y, 250)));
                    double sA = Math.atan2(p0.y - p2.y, p0.x - p2.x);
                    double sB = Math.atan2(p1.y - p2.y, p1.x - p2.x);
                    part[10] = part[10] + (int)((sB - sA) * 1800.0 / Math.PI);
                    part[10] = part[10] % 3600;
                    ++n2;
                }
            } else if (isCtrlDown) {
                int[] nArray = rows;
                int n = rows.length;
                int n3 = 0;
                while (n3 < n) {
                    int i = nArray[n3];
                    int[] part = parts[i];
                    P scale = this.realScale(part, false);
                    double angle = (double)this.realAngle(part, false) / 1800.0 * Math.PI;
                    double sin = Math.sin(angle);
                    double cos = Math.cos(angle);
                    int x = i != 0 ? p0.x - p1.x : p1.x - p0.x;
                    int y = i != 0 ? p0.y - p1.y : p1.y - p0.y;
                    part[6] = part[6] + (int)(((double)x * cos + (double)y * sin) / (double)scale.x);
                    part[7] = part[7] + (int)(((double)y * cos - (double)x * sin) / (double)scale.y);
                    ++n3;
                }
            } else {
                int[] nArray = rows;
                int n = rows.length;
                int n4 = 0;
                while (n4 < n) {
                    int i = nArray[n4];
                    int[] part = parts[i];
                    P scale = this.realScale(part, true);
                    double angle = (double)this.realAngle(part, true) / 1800.0 * Math.PI;
                    double sin = Math.sin(angle);
                    double cos = Math.cos(angle);
                    int x = p1.x - p0.x;
                    int y = p1.y - p0.y;
                    part[4] = part[4] + (int)(((double)x * cos + (double)y * sin) / (double)scale.x);
                    part[5] = part[5] + (int)(((double)y * cos - (double)x * sin) / (double)scale.y);
                    ++n4;
                }
            }
            this.mb.getEntity().organize();
        }
    }

    @Override
    protected void mousePressed(MouseEvent e) {
        if (!Page.isPreviewMouse(e, this.mb)) {
            return;
        }
        this.p = Page.previewPoint(e, (java.awt.Component)(Object)this.mb);
    }

    @Override
    protected void mouseReleased(MouseEvent e) {
        this.p = null;
        if (this.dragged) {
            this.mmet.anim.unSave("mamodel drag");
            this.dragged = false;
        }
    }

    @Override
    protected void mouseWheel(MouseEvent e) {
        if (!Page.isPreviewMouse(e, this.mb)) {
            return;
        }
        MouseWheelEvent mwe = (MouseWheelEvent)e;
        float d = (float)mwe.getPreciseWheelRotation();
        this.mb.setSiz(this.mb.getSiz() * (float)Math.pow(0.95f, d));
    }

    @Override
    protected void renew() {
        this.applyVanillaMode();
        this.change(this, page -> {
            TreePath path = this.jlt.getSelectionPath();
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
            if (this.aep.focus == null) {
                this.agt.renewNodes();
            } else {
            DefaultMutableTreeNode root = new DefaultMutableTreeNode(MainLocale.getLoc(0, "animroot"));
                root.add(new DefaultMutableTreeNode(this.aep.focus));
                this.jlt.setModel(new DefaultTreeModel(root));
            }
            if (da != null) {
                int row = this.mmet.getSelectedRow();
                this.setA(da);
                this.selectAnimNode(da);
                if (row >= 0 && row < this.mmet.mm.parts.length) {
                    this.setB(row);
                    this.mmet.setRowSelectionInterval(row, row);
                }
            } else {
                this.setA(null);
            }
            this.callBack(null);
        });
    }

    @Override
    public synchronized void onTimer(int t) {
        super.onTimer(t);
        this.applyVanillaMode();
        EditHead.clearOnionKeyframes();
        EAnimS ent = this.mb.getEntity();
        if (ent != null) {
            AnimPreview.apply(ent);
            int[] rp = ent.rangePointers;
            if (rp[0] != this.aep.ranges[0] || rp[1] != this.aep.ranges[1]) {
                rp[0] = this.aep.ranges[0];
                rp[1] = this.aep.ranges[1];
            }
        }
        this.sb.paint(this.sb.getGraphics());
        this.mb.draw();
        SwingUtilities.invokeLater(() -> this.jlt.setUI(new TreeNodeExpander(this.jlt)));
        try {
            int c = page.anim.AnimViewerBg.get();
            ((java.awt.Component)this.mb).setBackground(c == -1
                    ? new java.awt.Color(70, 140, 160) : new java.awt.Color(c));
        } catch (Throwable th) {
        }
    }

    public void setRange() {
        String txt = Arrays.toString(this.aep.ranges);
        if (!txt.equals(this.jrange.getText())) {
            this.jrange.setText(txt);
        }
        EAnimS ent = this.mb.getEntity();
        if (ent != null) {
            ent.rangePointers[0] = this.aep.ranges[0];
            ent.rangePointers[1] = this.aep.ranges[1];
        }
    }

    @Override
    protected synchronized void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        MaModelEditPage.set(this.aep, x, y, 950, 0, 1250, 50);
        MaModelEditPage.set(this.back, x, y, 0, 0, 200, 50);
        MaModelEditPage.set(this.jspu, x, y, 50, 100, 300, 500);
        MaModelEditPage.set(this.camres, x, y, 350, 50, 200, 50);
        MaModelEditPage.set(this.zomres, x, y, 560, 50, 200, 50);
        MaModelEditPage.set(this.range, x, y, 770, 50, 80, 50);
        MaModelEditPage.set(this.jrange, x, y, 855, 50, 145, 50);
        MaModelEditPage.set((Component)((Object)this.mb), x, y, 350, 100, 750, 450);
        MaModelEditPage.set(this.jspp, x, y, 1100, 100, 300, 450);
        MaModelEditPage.set(this.sb, x, y, 1400, 100, 850, 450);
        MaModelEditPage.set(this.jsptr, x, y, 50, 600, 300, 650);
        MaModelEditPage.set(this.jspmm, x, y, 350, 600, 1900, 650);
        MaModelEditPage.set(this.addl, x, y, 350, 550, 200, 50);
        MaModelEditPage.set(this.reml, x, y, 550, 550, 200, 50);
        MaModelEditPage.set(this.rema, x, y, 750, 550, 200, 50);
        MaModelEditPage.set(this.copyBranch, x, y, 960, 550, 280, 50);
        MaModelEditPage.set(this.sort, x, y, 1850, 550, 200, 50);
        MaModelEditPage.set(this.revt, x, y, 2050, 550, 200, 50);
        SwingUtilities.invokeLater(() -> this.jlt.setUI(new TreeNodeExpander(this.jlt)));
        this.aep.componentResized(x, y);
        this.mmet.setRowHeight(MaModelEditPage.size(x, y, 50));
    }

    protected void addLine() {
        this.change(0, o -> {
            int ind = Math.max(1, this.mmet.getSelectedRow() + 1);
            MaModel mm = this.mmet.mm;
            int[] inds = new int[mm.n];
            int i = 0;
            while (i < mm.n) {
                inds[i] = i < ind ? i : i + 1;
                ++i;
            }
            this.mmet.anim.reorderModel(inds);
            ++mm.n;
            int[] move = new int[mm.n];
            int i2 = 0;
            while (i2 < mm.n) {
                move[i2] = i2 < ind ? i2 : i2 - 1;
                ++i2;
            }
            mm.reorder(move);
            int[] newl = new int[14];
            newl[2] = Math.max(this.jlp.getSelectedIndex(), 0);
            newl[11] = 1000;
            newl[9] = 1000;
            newl[8] = 1000;
            mm.parts[ind] = newl;
            MaAnim[] maAnimArray = this.mmet.anim.anims;
            int n = this.mmet.anim.anims.length;
            int n2 = 0;
            while (n2 < n) {
                MaAnim ma = maAnimArray[n2];
                Part[] partArray = ma.parts;
                int n3 = ma.parts.length;
                int n4 = 0;
                while (n4 < n3) {
                    Part part = partArray[n4];
                    if (part.ints[1] == 0) {
                        int[][] nArray = part.moves;
                        int n5 = part.moves.length;
                        int n6 = 0;
                        while (n6 < n5) {
                            int[] ints = nArray[n6];
                            if (ints[1] > ind) {
                                ints[1] = ints[1] + 1;
                            }
                            ++n6;
                        }
                    }
                    ++n4;
                }
                ++n2;
            }
            this.mmet.anim.unSave("mamodel add line");
            this.callBack(null);
            this.mmet.setRowSelectionInterval(ind, ind);
            this.setB(ind);
            int h = this.mmet.getRowHeight();
            this.mmet.scrollRectToVisible(new Rectangle(0, h * ind, 1, h));
        });
    }

    private void addListeners$0() {
        this.back.setLnr(x -> this.changePanel(this.getFront()));
        this.camres.setLnr(x -> {
            ModelBox.ori.x = 0.0f;
            ModelBox.ori.y = 0.0f;
        });
        this.zomres.setLnr(x -> this.mb.setSiz(0.5f));
        this.jlt.addTreeSelectionListener(a -> {
            if (this.isAdj()) {
                return;
            }
            TreePath path = this.jlt.getSelectionPath();
            if (path == null || !(path.getLastPathComponent() instanceof DefaultMutableTreeNode)) {
                return;
            }
            DefaultMutableTreeNode node = (DefaultMutableTreeNode)path.getLastPathComponent();
            if (!(node.getUserObject() instanceof AnimCE)) {
                return;
            }
            this.change((AnimCE)node.getUserObject(), this::setA);
        });
        this.jlp.addListSelectionListener(arg0 -> {
            if (this.isAdj() || arg0.getValueIsAdjusting()) {
                return;
            }
            this.sb.setSprite(this.jlp.getSelectedIndex(), false);
        });
        ListSelectionModel lsm = this.mmet.getSelectionModel();
        lsm.addListSelectionListener(arg0 -> {
            if (this.isAdj() || lsm.getValueIsAdjusting()) {
                return;
            }
            this.change(lsm.getLeadSelectionIndex(), this::setB);
        });
        this.addl.setLnr(x -> this.addLine());
        this.reml.setLnr(x -> this.removeLine());
        this.rema.setLnr(x -> this.removeTree());
        this.copyBranch.setLnr(x -> this.copySelectedBranch());
    }

    private void addListeners$1() {
        this.revt.setLnr(x -> {
            this.mmet.anim.revert();
            this.callBack(null);
        });
        this.jtr.addTreeSelectionListener(arg0 -> {
            if (this.isAdj()) {
                return;
            }
            Object o = this.jtr.getLastSelectedPathComponent();
            if (o == null) {
                return;
            }
            String str = o.toString();
            int ind = CommonStatic.parseIntN(str.split(" - ")[0]);
            if (ind == -1) {
                return;
            }
            this.setB(ind);
        });
        this.sort.addActionListener(new ActionListener(){
            private int p = 0;
            private int[] move;
            private int[] inds;
            private int[][] parts;

            @Override
            public void actionPerformed(ActionEvent arg0) {
                this.p = 0;
                this.parts = ((MaModelEditPage)MaModelEditPage.this).mmet.mm.parts;
                int n = this.parts.length;
                this.move = new int[n];
                this.inds = new int[n];
                int i = 0;
                while (i < this.parts.length) {
                    if (this.parts[i][0] == -1) {
                        this.add(i);
                    }
                    ++i;
                }
                ((MaModelEditPage)MaModelEditPage.this).mmet.anim.reorderModel(this.inds);
                ((MaModelEditPage)MaModelEditPage.this).mmet.mm.reorder(this.move);
                ((MaModelEditPage)MaModelEditPage.this).mmet.anim.unSave("sort");
            }

            private void add(int n) {
                this.inds[n] = this.p;
                this.move[this.p++] = n;
                int i = 0;
                while (i < this.parts.length) {
                    if (this.parts[i][0] == n) {
                        this.add(i);
                    }
                    ++i;
                }
            }
        });
    }

    private void applyVanillaMode() {
        boolean vanilla = AnimProductionMode.vanilla();
        if (this.aep != null) {
            this.aep.applyVanillaMode();
        }
        if (this.vanillaApplied == vanilla) {
            return;
        }
        this.vanillaApplied = vanilla;
        this.range.setVisible(!vanilla);
        this.jrange.setVisible(!vanilla);
        this.revalidate();
        this.repaint();
    }

    private void ini() {
        this.bindNudge();
        this.add(this.aep);
        this.add(this.back);
        this.add(this.camres);
        this.add(this.zomres);
        this.add(this.range);
        this.add(this.jrange);
        this.jrange.setLnr(l -> {
            if (AnimProductionMode.vanilla()) {
                return;
            }
            this.aep.setRange(CommonStatic.parseIntsN(this.jrange.getText()));
        });
        this.setRange();
        AnimTip.set(this.back, "tip_back");
        AnimTip.set(this.camres, "tip_camres");
        AnimTip.set(this.zomres, "tip_zomres");
        AnimTip.set(this.range, "tip_range");
        AnimTip.set(this.jrange, "tip_range");
        AnimTip.set(this.revt, "tip_revt");
        AnimTip.set(this.jspu, "tip_list");
        AnimTip.set(this.jspp, "tip_sprite");
        AnimTip.set(this.jspmm, "tip_list");
        AnimTip.set(this.copyBranch, "tip_copybranch");
        this.add(this.jspu);
        this.add(this.jspp);
        this.add(this.jspmm);
        this.add(this.revt);
        this.add(this.addl);
        this.add(this.reml);
        this.add(this.rema);
        this.add(this.copyBranch);
        this.add(this.jsptr);
        this.add(this.sort);
        this.add(this.sb);
        this.add((java.awt.Component)((Object)this.mb));
        this.jlt.setCellRenderer(new AnimTreeRenderer());
        SwingUtilities.invokeLater(() -> this.jlt.setUI(new TreeNodeExpander(this.jlt)));
        this.jtr.setExpandsSelectedPaths(true);
        this.reml.setForeground(Color.RED);
        this.rema.setForeground(Color.RED);
        this.copyBranch.setEnabled(false);
        this.setA(null);
        this.addListeners$0();
        this.addListeners$1();
    }

    /**
     * duplicate the selected model part with all of its descendants and related animation
     * tracks. {@code atEnd} appends the branch at the end of the part list; otherwise it is
     * inserted right after the original branch. Returns the AnimCE.duplicateModelSubtree result.
     */
    public int[] duplicateSelectedBranch(boolean atEnd) {
        if (this.mmet.anim == null || this.mmet.mm == null)
            return null;
        int[] rows = this.mmet.getSelectedRows();
        if (rows.length != 1 || rows[0] <= 0 || rows[0] >= this.mmet.mm.n)
            return null;
        int oldN = this.mmet.mm.n;
        int[] res = this.mmet.anim.duplicateModelSubtree(rows[0], atEnd);
        if (res == null)
            return null;
        if (res[1] < oldN)
            AnimPreview.insertShift(res[1], res[3]);
        this.callBack(new int[]{res[0], res[0]});
        /* AbJTable implements TableModel without listener events; repaint the whole table so
           shifted rows and the added rows are drawn immediately after the index remap. */
        this.mmet.revalidate();
        this.mmet.repaint();
        return res;
    }

    /** button entry: ask whether to insert after the original branch or append at the end */
    private void copySelectedBranch() {
        if (this.mmet.anim == null || this.mmet.mm == null)
            return;
        int[] rows = this.mmet.getSelectedRows();
        if (rows.length != 1 || rows[0] <= 0 || rows[0] >= this.mmet.mm.n)
            return;
        String title = Page.get(0, "copybranch_title");
        String message = Page.get(0, "copybranch_hint");
        Object[] options = new Object[]{
                Page.get(0, "copybranch_insert"),
                Page.get(0, "copybranch_end"),
                Page.get(0, "copybranch_cancel")};
        int choice = javax.swing.JOptionPane.showOptionDialog(this, message, title,
                javax.swing.JOptionPane.DEFAULT_OPTION, javax.swing.JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);
        if (choice != 0 && choice != 1)
            return;
        final boolean atEnd = choice == 1;
        this.change(0, o -> this.duplicateSelectedBranch(atEnd));
    }

    private void updateCopyBranch() {
        boolean ok = false;
        if (this.mmet.anim != null && this.mmet.mm != null) {
            int[] rows = this.mmet.getSelectedRows();
            ok = rows.length == 1 && rows[0] > 0 && rows[0] < this.mmet.mm.n;
        }
        this.copyBranch.setEnabled(ok);
    }

    private void removeLine() {
        int[] rows = this.mmet.getSelectedRows();
        if (rows.length == 0) {
            return;
        }
        if (rows[0] == 0) {
            rows = Arrays.copyOfRange(rows, 1, rows.length);
        }
        this.change(rows, row -> {
            MaModel mm = this.mmet.mm;
            int[][] data = mm.parts;
            mm.n -= ((int[])row).length;
            int[] inds = new int[data.length];
            int[] move = new int[mm.n];
            int[] nArray = row;
            int n = ((int[])row).length;
            int n2 = 0;
            while (n2 < n) {
                int j = nArray[n2];
                data[j] = null;
                ++n2;
            }
            int ind = 0;
            int i = 0;
            while (i < data.length) {
                if (data[i] != null) {
                    move[ind] = i;
                    inds[i] = ind++;
                } else {
                    inds[i] = -1;
                }
                ++i;
            }
            MaAnim[] maAnimArray = this.mmet.anim.anims;
            int n3 = this.mmet.anim.anims.length;
            n = 0;
            while (n < n3) {
                MaAnim ma = maAnimArray[n];
                Part[] partArray = ma.parts;
                int n4 = ma.parts.length;
                int n5 = 0;
                while (n5 < n4) {
                    Part part = partArray[n5];
                    if (part.ints[1] == 0) {
                        int[][] nArray2 = part.moves;
                        int n6 = part.moves.length;
                        int n7 = 0;
                        while (n7 < n6) {
                            int[] ints = nArray2[n7];
                            if (ints[1] > ind) {
                                ints[1] = ints[1] - 1;
                            }
                            ++n7;
                        }
                    }
                    ++n5;
                }
                ++n;
            }
            this.mmet.anim.reorderModel(inds);
            mm.reorder(move);
            this.mmet.anim.unSave("mamodel remove line");
            this.callBack(null);
            ind = row[0];
            if (ind >= mm.n) {
                --ind;
            }
            this.mmet.setRowSelectionInterval(ind, ind);
            this.setB(ind);
        });
    }

    private void removeTree() {
        this.change(0, o -> {
            MaModel mm = this.mmet.mm;
            int[] rows = this.mmet.getSelectedRows();
            if (rows[0] == 0) {
                return;
            }
            boolean[] bs = new boolean[mm.n];
            int total = rows.length;
            int[] nArray = rows;
            int n = rows.length;
            int n2 = 0;
            while (n2 < n) {
                int ind = nArray[n2];
                bs[ind] = true;
                ++n2;
            }
            mm.clearAnim(bs, this.mmet.anim.anims);
            int[] inds = new int[mm.n];
            int[] move = new int[mm.n - (total += mm.getChild(bs))];
            int j = 0;
            int i = 0;
            while (i < mm.n) {
                if (!bs[i]) {
                    move[j] = i;
                    inds[i] = j++;
                }
                ++i;
            }
            this.mmet.anim.reorderModel(inds);
            mm.n -= total;
            mm.reorder(move);
            this.mmet.anim.unSave("mamodel remove tree");
            this.callBack(null);
            int ind = rows[0];
            if (ind >= mm.n) {
                ind = mm.n - 1;
            }
            if (ind >= 0) {
                this.mmet.setRowSelectionInterval(ind, ind);
            }
            this.setB(ind);
        });
    }

    private void setA(AnimCE anim) {
        if (anim != null && anim != this.filterAnim) {
            AnimPreview.clear();
            this.filterAnim = anim;
        } else if (anim == null) {
            AnimPreview.clear();
            this.filterAnim = null;
        }
        this.aep.setAnim(anim);
        this.setTree(anim);
        this.addl.setEnabled(anim != null);
        this.sort.setEnabled(anim != null);
        this.revt.setEnabled(anim != null);
        this.copyBranch.setEnabled(false);
        if (anim == null) {
            this.mmet.setMaModel(null);
            this.mb.setEntity(null);
            this.sb.setAnim(null);
            this.jlp.setListData((String[])new String[0]);
            this.setB(-1);
            return;
        }
        this.mmet.setMaModel(anim);
        this.mb.setEntity(new EAnimS(anim, anim.mamodel));
        this.setRange();
        ImgCut ic = anim.imgcut;
        String[] name = new String[ic.n];
        int i = 0;
        while (i < ic.n) {
            name[i] = String.valueOf(i) + " " + ic.strs[i];
            ++i;
        }
        this.jlp.setListData((String[])name);
        this.sb.setAnim(anim);
        this.mmet.clearSelection();
        this.setB(-1);
    }

    private void setB(int ind) {
        if (this.mb.getEntity() != null) {
            this.mb.getEntity().sele = ind;
        }
        this.reml.setEnabled(ind != -1);
        this.rema.setEnabled(ind != -1);
        this.updateCopyBranch();
        if (ind < 0 || this.mmet.mm == null) {
            return;
        }
        if (this.mmet.getSelectedRow() != ind) {
            this.change(ind, i -> {
                this.mmet.setRowSelectionInterval((int)i, (int)i);
                this.mmet.scrollRectToVisible(this.mmet.getCellRect((int)i, 0, true));
            });
        }
        if (this.mmt != null) {
            this.change(ind, i -> this.mmt.select((int)i));
        }
        int val = this.mmet.mm.parts[ind][2];
        this.jlp.setSelectedIndex(val);
        int[] nArray = this.mmet.getSelectedRows();
        int n = nArray.length;
        int n2 = 0;
        while (n2 < n) {
            int row = nArray[n2];
            int[][] mmParts = this.mmet.mm.parts;
            int n3 = mmParts.length;
            int n4 = 0;
            while (n4 < n3) {
                int[] ints = mmParts[n4];
                if (ints[0] == row) {
                    this.reml.setEnabled(false);
                    this.reml.setToolTipText("part is parent of another");
                }
                ++n4;
            }
            MaAnim[] anims = this.mmet.anim.anims;
            n3 = anims.length;
            n4 = 0;
            while (n4 < n3) {
                MaAnim ma = anims[n4];
                Part[] partArray = ma.parts;
                int n5 = partArray.length;
                int n6 = 0;
                while (n6 < n5) {
                    Part p = partArray[n6];
                    if (p.ints[0] == row) {
                        this.reml.setEnabled(false);
                        this.reml.setToolTipText("part is used in animation");
                    }
                    ++n6;
                }
                ++n4;
            }
            ++n2;
        }
        this.updateCopyBranch();
    }

    public static final class UndoState {
        public int[] rows;
        public float zoom;
        public float camX;
        public float camY;
    }

    public UndoState captureUndoState() {
        UndoState s = new UndoState();
        s.rows = this.mmet.getSelectedRows();
        s.zoom = this.mb.getSiz();
        s.camX = ModelBox.ori.x;
        s.camY = ModelBox.ori.y;
        return s;
    }

    public void restoreUndoState(UndoState s) {
        if (s == null)
            return;
        if (this.mmet.mm != null && s.rows != null && s.rows.length > 0) {
            int first = -1;
            for (int r : s.rows)
                if (r >= 0 && r < this.mmet.getRowCount() && (first < 0 || r < first))
                    first = r;
            if (first >= 0) {
                this.setB(first);
                this.mmet.setRowSelectionInterval(first, first);
                for (int r : s.rows)
                    if (r >= 0 && r < this.mmet.getRowCount() && r != first)
                        this.mmet.addRowSelectionInterval(r, r);
            }
        }
        if (s.zoom > 0.0f && Float.isFinite(s.zoom))
            this.mb.setSiz(s.zoom);
        ModelBox.ori.x = s.camX;
        ModelBox.ori.y = s.camY;
        if (this.mb.getEntity() != null)
            this.mb.getEntity().organize();
    }

    private void setTree(AnimCE dat) {
        this.change(dat, anim -> {
            if (anim == null) {
                this.jtr.setModel(new DefaultTreeModel(null));
                this.mmt = null;
                return;
            }
            if (this.mmt == null || this.mmt.anim != anim) {
                this.mmt = new MMTree(null, (AnimCE)anim, this.jtr);
            }
            this.mmt.renew();
        });
    }

    public static enum DragType {
        CAMERA,
        PART,
        ROTATE;

    }
}
