/*
 * Decompiled with CFR 0.152.
 */
package page.anim;

import common.CommonStatic;
import common.pack.PackData;
import common.pack.Source;
import common.pack.UserProfile;
import common.system.fake.FakeImage;
import common.util.AnimGroup;
import common.util.anim.AnimCE;
import common.util.anim.ImgCut;
import common.util.anim.Part;
import common.util.unit.Enemy;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import main.MainBCU;
import main.Opts;
import page.JBTN;
import page.JCB;
import page.JTF;
import page.MainLocale;
import page.Page;
import page.anim.AbEditPage;
import page.anim.AnimGroupTree;
import page.anim.EditHead;
import page.anim.ImgCutEditTable;
import page.anim.SpriteBox;
import page.anim.SpriteEditPage;
import page.support.AnimTreeRenderer;
import page.support.Exporter;
import page.support.Importer;
import page.support.TreeNodeExpander;
import utilpc.Algorithm;
import utilpc.OutlineText;
import utilpc.ReColor;
import utilpc.UtilPC;

public class ImgCutEditPage
extends Page
implements AbEditPage {
    private static final long serialVersionUID = 1L;
    private final JTF name = new JTF();
    private final JTF resz = new JTF("resize to: _%");
    private final JBTN back = new JBTN(0, "back");
    private final JBTN add = new JBTN(0, "add");
    private final JBTN rem = new JBTN(0, "rem");
    private final JBTN copy = new JBTN(0, "copy");
    private final JBTN addl = new JBTN(0, "addl");
    private final JBTN reml = new JBTN(0, "reml");
    private final JBTN relo = new JBTN(0, "relo");
    private final JBTN save = new JBTN(0, "saveimg");
    private final JBTN swcl = new JBTN();
    private final JBTN impt = new JBTN(0, "import");
    private final JBTN expt = new JBTN(0, "export");
    private final JBTN icob = new JBTN(0, "icondi");
    private final JBTN unib = new JBTN(0, "iconde");
    private final JBTN loca = new JBTN(0, "localize");
    private final JBTN merg = new JBTN(0, "merge");
    /* before merging, set every selected animation's attack animation to the current one's length */
    private final JCB matchAtk = new JCB(0, "mergematk");
    /* batch tool - apply the current animation ATK length to every selected animation */
    private final JBTN batchAtk = new JBTN(0, "batchatk");
    private final JComboBox<String> mergeRef = new JComboBox<String>();
    private final java.util.List<AnimCE> refItems = new java.util.ArrayList<AnimCE>();
    private final JBTN spri = new JBTN(0, "sprite");
    private final JBTN white = new JBTN(0, "whiteBG");
    /* PNG / GIF export entry for the current copy-animation (AnimCE) */
    private final JBTN animExport = new JBTN(0, "animexportbtn");
    /* R187: advanced imgcut tools subpage (auto-frame / dense repack / rebuild mamodel / keep-ID reframe) */
    private final JBTN adv = new JBTN(0, "secadvanced");
    /* R187: move the selected imgcut ID up/down and remap mamodel + maanim references */
    private final JBTN idUp = new JBTN(-1, "ID ▲");
    private final JBTN idDown = new JBTN(-1, "ID ▼");
    private AnimGifExportDialog exportDialog;
    private ImgCutAdvDialog advDialog;
    private final JLabel icon = new OutlineText.Label("");
    private final JLabel uni = new OutlineText.Label("");
    private final JTree jta = new JTree();
    private final AnimGroupTree agt;
    private final JScrollPane jspu = new JScrollPane(this.jta);
    private final JList<String> jlf = new JList<String>(ReColor.strs);
    private final JScrollPane jspf = new JScrollPane(this.jlf);
    private final JList<String> jlt = new JList<String>(ReColor.strf);
    private final JScrollPane jspt = new JScrollPane(this.jlt);
    private final ImgCutEditTable icet = new ImgCutEditTable();
    private final JScrollPane jspic = new JScrollPane(this.icet);
    private final SpriteBox sb = new SpriteBox(this);
    private final EditHead aep;
    private SpriteEditPage sep;
    private boolean changing = false;
    /** R63: last applied original-animation-system state */
    private boolean vanillaApplied;

    public ImgCutEditPage(Page p) {
        super(p);
        this.aep = new EditHead(this, 1);
        this.agt = new AnimGroupTree(this.jta);
        if (this.aep.focus == null) {
            AnimGroup.workspaceGroup.renewGroup();
            this.agt.renewNodes();
        } else {
            DefaultMutableTreeNode root = new DefaultMutableTreeNode("Animation");
            root.add(new DefaultMutableTreeNode(this.aep.focus));
            this.jta.setModel(new DefaultTreeModel(root));
        }
        this.ini();
        this.applyVanillaMode();
    }

    public ImgCutEditPage(Page p, EditHead bar) {
        super(p);
        this.aep = bar;
        this.agt = new AnimGroupTree(this.jta);
        if (this.aep.focus == null) {
            AnimGroup.workspaceGroup.renewGroup();
            this.agt.renewNodes();
        } else {
            DefaultMutableTreeNode root = new DefaultMutableTreeNode("Animation");
            root.add(new DefaultMutableTreeNode(this.aep.focus));
            this.jta.setModel(new DefaultTreeModel(root));
        }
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
        this.closeAdvDialog();
        super.removeNotify();
    }

    @Override
    public void callBack(Object o) {
        this.changing = true;
        if (o instanceof SpriteBox) {
            if (this.sb.sele >= 0) {
                this.icet.getSelectionModel().setSelectionInterval(this.sb.sele, this.sb.sele);
                int h = this.icet.getRowHeight();
                this.icet.scrollRectToVisible(new Rectangle(0, h * this.sb.sele, 1, h));
            } else {
                this.icet.clearSelection();
            }
        }
        this.setB();
        this.changing = false;
    }

    @Override
    public void setSelection(AnimCE ac) {
        this.changing = true;
        DefaultMutableTreeNode selectedNode = this.agt.findAnimNode(ac, null);
        if (selectedNode == null) {
            this.changing = false;
            return;
        }
        this.agt.expandCurrentAnimNode(selectedNode);
        this.jta.setSelectionPath(new TreePath(selectedNode.getPath()));
        this.setA(ac);
        this.changing = false;
    }

    @Override
    protected void renew() {
        this.applyVanillaMode();
        if (this.sep != null && Opts.conf("Do you want to save edited sprite?")) {
            this.icet.anim.setNum(MainBCU.builder.build(this.sep.getEdit()));
            this.icet.anim.saveImg();
            this.icet.anim.reloImg();
        }
        this.sep = null;
    }

    @Override
    public synchronized void onTimer(int t) {
        super.onTimer(t);
        this.applyVanillaMode();
        this.sb.paint(this.sb.getGraphics());
        SwingUtilities.invokeLater(() -> this.jta.setUI(new TreeNodeExpander(this.jta)));
    }

    @Override
    protected void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        ImgCutEditPage.set(this.aep, x, y, 950, 0, 1250, 50);
        ImgCutEditPage.set(this.back, x, y, 0, 0, 200, 50);
        /* R187 layout: left column = animation/icon/colour lists, middle = edit buttons + cut table,
           right = sprite preview; every control sits in a clear row with 10px gaps. */
        ImgCutEditPage.set(this.jspu, x, y, 40, 110, 330, 500);
        ImgCutEditPage.set(this.name, x, y, 40, 620, 330, 44);
        ImgCutEditPage.set(this.icob, x, y, 40, 675, 160, 44);
        ImgCutEditPage.set(this.unib, x, y, 210, 675, 160, 44);
        ImgCutEditPage.set(this.icon, x, y, 40, 725, 160, 140);
        ImgCutEditPage.set(this.uni, x, y, 210, 725, 160, 140);
        ImgCutEditPage.set(this.swcl, x, y, 40, 875, 330, 44);
        ImgCutEditPage.set(this.jspf, x, y, 40, 930, 160, 280);
        ImgCutEditPage.set(this.jspt, x, y, 210, 930, 160, 280);
        ImgCutEditPage.set(this.add, x, y, 400, 110, 140, 44);
        ImgCutEditPage.set(this.rem, x, y, 550, 110, 140, 44);
        ImgCutEditPage.set(this.copy, x, y, 700, 110, 140, 44);
        ImgCutEditPage.set(this.merg, x, y, 850, 110, 140, 44);
        ImgCutEditPage.set(this.impt, x, y, 400, 160, 140, 44);
        ImgCutEditPage.set(this.expt, x, y, 550, 160, 140, 44);
        ImgCutEditPage.set(this.spri, x, y, 700, 160, 140, 44);
        ImgCutEditPage.set(this.loca, x, y, 850, 160, 140, 44);
        ImgCutEditPage.set(this.addl, x, y, 400, 215, 130, 40);
        ImgCutEditPage.set(this.reml, x, y, 540, 215, 130, 40);
        ImgCutEditPage.set(this.idUp, x, y, 680, 215, 75, 40);
        ImgCutEditPage.set(this.idDown, x, y, 765, 215, 75, 40);
        ImgCutEditPage.set(this.resz, x, y, 850, 215, 140, 40);
        ImgCutEditPage.set(this.jspic, x, y, 400, 265, 600, 840);
        ImgCutEditPage.set(this.matchAtk, x, y, 400, 1120, 590, 40);
        ImgCutEditPage.set(this.batchAtk, x, y, 400, 1170, 270, 40);
        ImgCutEditPage.set(this.mergeRef, x, y, 680, 1170, 310, 40);
        ImgCutEditPage.set(this.sb, x, y, 1050, 150, 1200, 1100);
        ImgCutEditPage.set(this.relo, x, y, 1050, 100, 200, 50);
        ImgCutEditPage.set(this.save, x, y, 1250, 100, 200, 50);
        ImgCutEditPage.set(this.white, x, y, 1450, 100, 200, 50);
        ImgCutEditPage.set(this.animExport, x, y, 1650, 100, 250, 50);
        ImgCutEditPage.set(this.adv, x, y, 1900, 100, 250, 50);
        SwingUtilities.invokeLater(() -> this.jta.setUI(new TreeNodeExpander(this.jta)));
        this.aep.componentResized(x, y);
        this.icet.setRowHeight(ImgCutEditPage.size(x, y, 50));
    }

    private void selectAnimNode(AnimCE ac) {
        DefaultMutableTreeNode selectedNode = this.agt.findAnimNode(ac, null);
        if (selectedNode != null) {
            this.agt.expandCurrentAnimNode(selectedNode);
            this.jta.setSelectionPath(new TreePath(selectedNode.getPath()));
        }
    }

    /**
     * Scales the attack animation of an AnimCE so its duration matches targetFrames.
     * MaAnim stores the duration only through the part move frames, so scaling the
     * move frames is the only value that survives AnimCE.write().
     */
    static void matchAtkLength(AnimCE a, int targetFrames) {
        try {
            if (a == null || a.anims == null || a.anims.length <= 2 || targetFrames <= 1)
                return;
            common.util.anim.MaAnim ma = a.anims[2];
            if (ma == null || ma.parts == null)
                return;
            int current = ma.len + 1;
            if (current <= 1 || current == targetFrames)
                return;
            float ratio = (float)targetFrames / (float)current;
            for (common.util.anim.Part p : ma.parts) {
                if (p == null || p.moves == null)
                    continue;
                for (int[] move : p.moves) {
                    if (move != null && move.length > 0)
                        move[0] = Math.max(0, Math.round((float)move[0] * ratio));
                }
                p.validate();
            }
            ma.validate();
            /* rounding can leave the last frame one short; stretch the final move to hit the target */
            if (ma.len + 1 != targetFrames) {
                common.util.anim.Part last = null;
                int lastFrame = -1;
                for (common.util.anim.Part p : ma.parts) {
                    if (p == null || p.moves == null)
                        continue;
                    for (int[] move : p.moves) {
                        if (move != null && move.length > 0 && move[0] > lastFrame) {
                            lastFrame = move[0];
                            last = p;
                        }
                    }
                }
                if (last != null && last.moves != null && last.moves.length > 0) {
                    last.moves[last.moves.length - 1][0] = Math.max(0, targetFrames - 1);
                    last.validate();
                    ma.validate();
                }
            }
        } catch (Throwable t) {
        }
    }

    private void addListeners$0() {
        this.back.addActionListener(arg0 -> {
            this.closeExportDialog();
            this.closeAdvDialog();
            this.changePanel(this.getFront());
        });
        this.animExport.setLnr(e -> this.openExportDialog());
        this.adv.setLnr(e -> this.openAdvDialog());
        this.idUp.addActionListener(e -> this.moveSelectedCut(-1));
        this.idDown.addActionListener(e -> this.moveSelectedCut(1));
        this.add.addActionListener(arg0 -> {
            BufferedImage bimg = new Importer("Add your sprite", Importer.FileType.PNG).getImg();
            if (bimg == null) {
                return;
            }
            int selection = Opts.selection("What kind of animation do you want to create?", "Select Animation Type", "Unit/Enemy", "Soul");
            if (selection == -1) {
                return;
            }
            this.changing = true;
            Source.ResourceLocation rl = selection == 1 ? new Source.ResourceLocation("_local", "new soul anim", Source.BasePath.SOUL) : new Source.ResourceLocation("_local", "new anim", Source.BasePath.ANIM);
            Source.Workspace.validate(rl);
            AnimCE ac = new AnimCE(rl);
            ac.setNum(MainBCU.builder.build(bimg));
            ac.saveImg();
            ac.createNew();
            AnimCE.map().put(rl.id, ac);
            AnimGroup.workspaceGroup.renewGroup();
            this.agt.renewNodes();
            this.selectAnimNode(ac);
            this.setA(ac);
            this.changing = false;
        });
        this.impt.addActionListener(arg0 -> {
            BufferedImage bimg = new Importer("Update your sprite", Importer.FileType.PNG).getImg();
            if (bimg != null) {
                AnimCE ac = this.icet.anim;
                ac.setNum(MainBCU.builder.build(bimg));
                ac.saveImg();
                ac.reloImg();
            }
        });
        this.expt.addActionListener(arg0 -> {
            Exporter exporter = new Exporter((BufferedImage)this.icet.anim.getNum().bimg(), 1);
        });
        this.jta.addTreeSelectionListener(arg0 -> {
            DefaultMutableTreeNode node;
            if (this.changing) {
                return;
            }
            this.changing = true;
            TreePath path = this.jta.getSelectionPath();
            if (path != null && path.getLastPathComponent() instanceof DefaultMutableTreeNode && (node = (DefaultMutableTreeNode)path.getLastPathComponent()).getUserObject() instanceof AnimCE) {
                this.setA((AnimCE)node.getUserObject());
            }
            this.changing = false;
        });
        this.name.addFocusListener(new FocusAdapter(){

            @Override
            public void focusLost(FocusEvent arg0) {
                ImgCutEditPage.this.changing = true;
                String str = CommonStatic.verifyFileName(ImgCutEditPage.this.name.getText().trim());
                if (str.length() == 0 || ((ImgCutEditPage)ImgCutEditPage.this).icet.anim == null || ((ImgCutEditPage)ImgCutEditPage.this).icet.anim.id.id.equals(str)) {
                    if (((ImgCutEditPage)ImgCutEditPage.this).icet.anim != null) {
                        ImgCutEditPage.this.name.setText(((ImgCutEditPage)ImgCutEditPage.this).icet.anim.id.id);
                    }
                    ImgCutEditPage.this.changing = false;
                    return;
                }
                AnimCE rep = AnimCE.map().get(str);
                if (rep != null) {
                    ((ImgCutEditPage)ImgCutEditPage.this).icet.anim.renameTo(str);
                    for (PackData.UserPack pack : UserProfile.getUserPacks()) {
                        for (Enemy e : pack.enemies.getList()) {
                            if (e.anim != rep) continue;
                            e.anim = ((ImgCutEditPage)ImgCutEditPage.this).icet.anim;
                        }
                    }
                    ImgCutEditPage.this.agt.renewNodes();
                    ImgCutEditPage.this.selectAnimNode(((ImgCutEditPage)ImgCutEditPage.this).icet.anim);
                    ImgCutEditPage.this.setA(((ImgCutEditPage)ImgCutEditPage.this).icet.anim);
                } else {
                    str = AnimCE.getAvailable(str, ((ImgCutEditPage)ImgCutEditPage.this).icet.anim.id.base);
                    ((ImgCutEditPage)ImgCutEditPage.this).icet.anim.renameTo(str);
                    ImgCutEditPage.this.name.setText(str);
                }
                ImgCutEditPage.this.changing = false;
            }
        });
        this.copy.addActionListener(arg0 -> {
            this.changing = true;
            Source.ResourceLocation rl = new Source.ResourceLocation("_local", this.icet.anim.id.id, this.icet.anim.id.base);
            Source.Workspace.validate(rl);
            AnimCE ac = new AnimCE(rl, this.icet.anim);
            ac.setEdi(this.icet.anim.getEdi());
            ac.setUni(this.icet.anim.getUni());
            this.agt.renewNodes();
            this.selectAnimNode(ac);
            this.setA(ac);
            this.changing = false;
        });
        this.rem.setLnr(x -> {
            if (!Opts.conf()) {
                return;
            }
            this.changing = true;
            AnimCE ac = this.icet.anim;
            ac.delete();
            this.agt.renewNodes();
            DefaultMutableTreeNode leftNode = this.agt.selectVeryFirstBaseNodeOr();
            if (leftNode != null) {
                this.agt.expandCurrentAnimNode(leftNode);
                this.jta.setSelectionPath(new TreePath(leftNode.getPath()));
            }
            this.setA(leftNode == null ? null : (AnimCE)leftNode.getUserObject());
            this.changing = false;
        });
        this.loca.setLnr(x -> {
            if (!Opts.conf()) {
                return;
            }
            this.changing = true;
            AnimCE ac = this.icet.anim;
            ac.localize();
            this.agt.renewNodes();
            DefaultMutableTreeNode leftNode = this.agt.selectVeryFirstBaseNodeOr();
            if (leftNode != null) {
                this.agt.expandCurrentAnimNode(leftNode);
                this.jta.setSelectionPath(new TreePath(leftNode.getPath()));
            }
            this.setA(leftNode == null ? null : (AnimCE)leftNode.getUserObject());
            this.changing = false;
        });
        this.relo.addActionListener(arg0 -> {
            if (this.icet.anim == null) {
                return;
            }
            this.icet.anim.reloImg();
            this.icet.anim.ICedited();
        });
        this.save.addActionListener(arg0 -> this.icet.anim.saveImg());
        this.icob.addActionListener(arg0 -> {
            BufferedImage bimg = new Importer("select icon image", Importer.FileType.PNG).getImg();
            if (bimg == null) {
                return;
            }
            this.icet.anim.setEdi(MainBCU.builder.toVImg(bimg));
            this.icet.anim.saveIcon();
            this.icon.setIcon(this.icet.anim.getEdi() != null ? UtilPC.getScaledIcon(this.icet.anim.getEdi(), 128, 48) : null);
        });
        this.unib.addActionListener(arg0 -> {
            BufferedImage bimg = new Importer("select icon image", Importer.FileType.PNG).getImg();
            if (bimg == null) {
                return;
            }
            this.icet.anim.setUni(MainBCU.builder.toVImg(bimg));
            this.icet.anim.saveUni();
            this.uni.setIcon(this.icet.anim.getUni() != null ? UtilPC.getScaledIcon(this.icet.anim.getUni(), 110, 85) : null);
        });
        this.white.setLnr(e -> {
            if (!this.sb.isAnimValid()) {
                return;
            }
            this.white.setText(MainLocale.getLoc(0, this.sb.white ? "blackBG" : "whiteBG"));
            this.sb.white = !this.sb.white;
        });
    }

    private void addListeners$1() {
        ListSelectionModel lsm = this.icet.getSelectionModel();
        lsm.addListSelectionListener(arg0 -> {
            if (this.changing || lsm.getValueIsAdjusting()) {
                return;
            }
            this.changing = true;
            this.setB();
            this.changing = false;
        });
        this.addl.addActionListener(arg0 -> {
            this.changing = true;
            this.sb.newSprite(this.icet.getSelectedRow(), null);
            this.changing = false;
        });
        this.reml.addActionListener(arg0 -> {
            this.changing = true;
            ImgCut ic = this.icet.anim.imgcut;
            int ind = this.sb.sele;
            int[][] data = ic.cuts;
            String[] name = ic.strs;
            ic.cuts = new int[--ic.n][];
            ic.strs = new String[ic.n];
            int i = 0;
            while (i < ind) {
                ic.cuts[i] = data[i];
                ic.strs[i] = name[i];
                ++i;
            }
            i = ind + 1;
            while (i < data.length) {
                ic.cuts[i - 1] = data[i];
                ic.strs[i - 1] = name[i];
                ++i;
            }
            Object object = this.icet.anim.mamodel.parts;
            int n = this.icet.anim.mamodel.parts.length;
            int n2 = 0;
            while (n2 < n) {
                int[] ints = ((int[][])object)[n2];
                if (ints[2] > ind) {
                    ints[2] = ints[2] - 1;
                }
                ++n2;
            }
            common.util.anim.MaAnim[] anims = this.icet.anim.anims;
            n = anims.length;
            n2 = 0;
            while (n2 < n) {
                common.util.anim.MaAnim ma = anims[n2];
                Part[] partArray = ma.parts;
                int n3 = ma.parts.length;
                int n4 = 0;
                while (n4 < n3) {
                    Part part = partArray[n4];
                    if (part.ints[1] == 2) {
                        int[][] nArray = part.moves;
                        int n5 = part.moves.length;
                        int n6 = 0;
                        while (n6 < n5) {
                            int[] ints = nArray[n6];
                            if (ints[1] > ind) {
                                ints[1] = ints[1] - 1;
                            }
                            ++n6;
                        }
                    }
                    ++n4;
                }
                ++n2;
            }
            this.icet.anim.ICedited();
            this.icet.anim.unSave("imgcut remove line");
            if (ind >= ic.n) {
                --ind;
            }
            lsm.setSelectionInterval(ind, ind);
            this.setB();
            this.changing = false;
        });
        this.swcl.addActionListener(arg0 -> {
            int ind = this.sb.sele;
            int[] data = null;
            if (ind >= 0) {
                ImgCut ic = this.icet.anim.imgcut;
                data = ic.cuts[ind];
            }
            /*
             * R171: large sprites can be backed by the shared decoded-image cache. Never recolour
             * the cached pixels in place; recolour a private copy and install it on this animation.
             */
            FakeImage current = this.icet.anim.getNum();
            FakeImage editable = current == null ? null : current.cloneImage();
            if (editable == null) {
                editable = current;
            }
            ReColor.transcolor((BufferedImage)editable.bimg(), data, this.jlf.getSelectedIndex(), this.jlt.getSelectedIndex());
            editable.mark(FakeImage.Marker.RECOLORED);
            this.icet.anim.setNum(editable);
            this.icet.anim.ICedited();
        });
        this.jlf.addListSelectionListener(arg0 -> {
            if (this.jlf.getSelectedIndex() == -1) {
                this.jlf.setSelectedIndex(0);
            }
            this.setC();
        });
        this.jlt.addListSelectionListener(arg0 -> {
            if (this.jlt.getSelectedIndex() == -1) {
                this.jlt.setSelectedIndex(0);
            }
            this.setC();
        });
        this.resz.setLnr(x -> {
            double d = (double)CommonStatic.parseIntN(this.resz.getText()) * 0.01;
            if (d > 0.0 && Opts.conf("do you want to resize sprite to " + d + "%?")) {
                this.icet.anim.resize(d);
                this.icet.anim.ICedited();
                this.icet.anim.unSave("resized");
            }
            this.resz.setText("resize to: _%");
        });
        this.batchAtk.setLnr(e -> {
            if (AnimProductionMode.vanilla()) {
                return;
            }
            new BatchAnimDialog(this).setVisible(true);
        });
        this.merg.addActionListener(e -> {
            this.changing = true;
            Source.ResourceLocation rl = new Source.ResourceLocation("_local", "merged", this.icet.anim.id.base);
            Source.Workspace.validate(rl);
            TreePath[] paths = this.jta.getSelectionPaths();
            if (paths == null) {
                return;
            }
            ArrayList<AnimCE> anims = new ArrayList<AnimCE>();
            TreePath[] treePathArray = paths;
            int n = paths.length;
            int n2 = 0;
            while (n2 < n) {
                TreePath path = treePathArray[n2];
                if (!(path.getLastPathComponent() instanceof DefaultMutableTreeNode)) {
                    return;
                }
                DefaultMutableTreeNode node = (DefaultMutableTreeNode)path.getLastPathComponent();
                if (!(node.getUserObject() instanceof AnimCE)) {
                    return;
                }
                anims.add((AnimCE)node.getUserObject());
                ++n2;
            }
            AnimCE[] list = anims.toArray(new AnimCE[0]);
            AnimCE matchRef = this.icet.anim;
            try {
                int ri = this.mergeRef.getSelectedIndex();
                if (ri > 0 && ri - 1 < this.refItems.size())
                    matchRef = this.refItems.get(ri - 1);
            } catch (Throwable t) {
            }
            int matchFrames = -1;
            if (!AnimProductionMode.vanilla() && this.matchAtk.isSelected() && matchRef != null
                    && matchRef.anims != null && matchRef.anims.length > 2 && matchRef.anims[2] != null)
                matchFrames = matchRef.anims[2].len + 1;
            if (matchFrames > 1) {
                for (AnimCE input : list) {
                    if (input == null)
                        continue;
                    matchAtkLength(input, matchFrames);
                    input.unSave("merge atk length");
                }
            }
            int[][] rect = new int[list.length][2];
            int i = 0;
            while (i < list.length) {
                rect[i][0] = list[i].getNum().getWidth();
                rect[i][1] = list[i].getNum().getHeight();
                ++i;
            }
            Algorithm.SRResult ans = Algorithm.stackRect(rect);
            AnimCE cen = list[ans.center];
            AnimCE ac = new AnimCE(rl, cen);
            BufferedImage bimg = new BufferedImage(ans.w, ans.h, 2);
            Graphics g = bimg.getGraphics();
            int i2 = 0;
            while (i2 < list.length) {
                BufferedImage b = (BufferedImage)list[i2].getNum().bimg();
                int x = ans.pos[i2][0];
                int y = ans.pos[i2][1];
                g.drawImage(b, x, y, null);
                if (i2 != ans.center) {
                    ac.merge(list[i2], x, y);
                }
                ++i2;
            }
            ac.setNum(MainBCU.builder.build(bimg));
            ac.saveImg();
            ac.reloImg();
            ac.unSave("merge");
            this.agt.renewNodes();
            this.selectAnimNode(ac);
            this.setA(ac);
            this.changing = false;
        });
        this.spri.setLnr(x -> {
                this.sep = new SpriteEditPage(this, (BufferedImage)this.icet.anim.getNum().bimg());
                this.closeExportDialog();
                this.changePanel(this.sep);
        });
    }

    /**
     * R63: in original-animation-system mode the additional ImgCut tools (batch animation
     * tools, merge reference selector, merge "match ATK length" option and PNG/GIF export) are
     * hidden. The classic sprite/cut/merge/save workflow stays untouched.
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
        this.matchAtk.setVisible(!vanilla);
        this.batchAtk.setVisible(!vanilla);
        this.mergeRef.setVisible(!vanilla);
        this.animExport.setVisible(!vanilla);
        this.adv.setVisible(!vanilla);
        if (vanilla) {
            this.matchAtk.setSelected(false);
            this.closeExportDialog();
            this.closeAdvDialog();
        }
        this.revalidate();
        this.repaint();
    }

    private void ini() {
        this.add(this.aep);
        this.add(this.resz);
        this.add(this.back);
        this.add(this.relo);
        this.add(this.save);
        this.add(this.swcl);
        this.add(this.jspu);
        this.add(this.jspic);
        this.add(this.add);
        this.add(this.rem);
        this.add(this.copy);
        this.add(this.addl);
        this.add(this.reml);
        this.add(this.name);
        this.add(this.sb);
        this.add(this.jspf);
        this.add(this.jspt);
        this.add(this.impt);
        this.add(this.expt);
        this.add(this.icon);
        this.add(this.loca);
        this.add(this.icob);
        this.add(this.unib);
        this.add(this.merg);
        this.add(this.matchAtk);
        this.add(this.batchAtk);
        this.add(this.mergeRef);
        this.add(this.spri);
        this.add(this.white);
        this.add(this.animExport);
        this.add(this.adv);
        this.add(this.idUp);
        this.add(this.idDown);
        this.add(this.uni);
        this.icon.setVerticalAlignment(0);
        this.icon.setHorizontalAlignment(0);
        this.icon.setBorder(BorderFactory.createEtchedBorder());
        this.uni.setVerticalAlignment(0);
        this.uni.setHorizontalAlignment(0);
        this.uni.setBorder(BorderFactory.createEtchedBorder());
        this.add.setEnabled(this.aep.focus == null);
        this.name.setEnabled(this.aep.focus == null);
        this.relo.setEnabled(this.aep.focus == null);
        this.swcl.setEnabled(this.aep.focus == null);
        this.jta.setCellRenderer(new AnimTreeRenderer());
        SwingUtilities.invokeLater(() -> this.jta.setUI(new TreeNodeExpander(this.jta)));
        this.setA(null);
        this.jlf.setSelectionMode(0);
        this.jlt.setSelectionMode(0);
        this.jlf.setSelectedIndex(0);
        this.jlt.setSelectedIndex(1);
        this.setC();
        AnimExportUi.configure(this.animExport);
        this.addListeners$0();
        this.addListeners$1();
    }

    /** merge reference selector - index 0 is the currently opened animation */
    private void refreshMergeRefs() {
        try {
            AnimCE current = this.icet == null ? null : this.icet.anim;
            AnimCE selected = null;
            int old = this.mergeRef.getSelectedIndex();
            if (old > 0 && old - 1 < this.refItems.size())
                selected = this.refItems.get(old - 1);
            this.mergeRef.removeAllItems();
            this.refItems.clear();
            this.mergeRef.addItem(Page.get(0, "mergecurrent"));
            java.util.LinkedHashSet<AnimCE> all = new java.util.LinkedHashSet<AnimCE>();
            if (current != null)
                all.add(current);
            try {
                all.addAll(AnimCE.map().values());
            } catch (Throwable t) {
            }
            for (AnimCE a : all) {
                if (a == null || a == current)
                    continue;
                this.refItems.add(a);
                this.mergeRef.addItem(a.id == null ? "?" : a.id.id);
            }
            int want = selected == null ? 0 : this.refItems.indexOf(selected) + 1;
            if (want >= 0 && want < this.mergeRef.getItemCount())
                this.mergeRef.setSelectedIndex(want);
        } catch (Throwable t) {
        }
    }

    java.util.List<AnimCE> selectedAnims() {
        java.util.List<AnimCE> out = new java.util.ArrayList<AnimCE>();
        TreePath[] paths = this.jta.getSelectionPaths();
        if (paths == null)
            return out;
        for (TreePath path : paths) {
            if (path == null || !(path.getLastPathComponent() instanceof DefaultMutableTreeNode))
                continue;
            Object o = ((DefaultMutableTreeNode)path.getLastPathComponent()).getUserObject();
            if (o instanceof AnimCE)
                out.add((AnimCE)o);
        }
        return out;
    }

    AnimCE currentAnim() {
        return this.icet == null ? null : this.icet.anim;
    }

    /*
     * PNG / GIF export for the copy-animation page. The dialog is the same one the Animation
     * Lab uses: it can export a transparent/white PNG of the selected state's start frame, a GIF
     * with a chosen frame count or range, or one full cycle of any state (e.g. WALK).
     */
    public void openExportDialog() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        AnimCE ac = this.icet == null ? null : this.icet.anim;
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
        int initial = AnimGifExporter.defaultType(ac);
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

    void refreshAfterBatch(AnimCE keep) {
        try {
            this.agt.renewNodes();
            if (keep != null && keep.id != null && keep.id.id != null
                    && AnimCE.map().containsValue(keep))
                this.setA(keep);
            else
                this.setA(this.icet == null ? null : this.icet.anim);
        } catch (Throwable t) {
        }
    }

    private void setA(AnimCE anim) {
        boolean boo = this.changing;
        this.closeExportDialog();
        this.closeAdvDialogIfOther(anim);
        if (anim != null) {
            anim.check();
        }
        this.changing = true;
        this.aep.setAnim(anim);
        this.refreshMergeRefs();
        this.addl.setEnabled(anim != null);
        this.swcl.setEnabled(anim != null);
        this.save.setEnabled(anim != null);
        this.resz.setEnabled(anim != null);
        this.relo.setEnabled(anim != null);
        this.white.setEnabled(anim != null);
        this.icet.setCut(anim);
        this.refreshMergeRefs();
        this.sb.setAnim(anim);
        if (anim != null) {
            /* R187: undo/redo or switching may restore a sprite with different dimensions */
            this.sb.refreshImage();
        }
        if (this.sb.sele == -1) {
            this.icet.clearSelection();
        }
        this.name.setEnabled(anim != null);
        this.name.setText(anim == null ? "" : anim.id.id);
        boolean del = anim != null && anim.deletable();
        this.rem.setEnabled(this.aep.focus == null && anim != null && del);
        this.loca.setEnabled(this.aep.focus == null && anim != null && !del && anim.inPool());
        this.copy.setEnabled(this.aep.focus == null && anim != null);
        this.animExport.setEnabled(anim != null);
        this.adv.setEnabled(anim != null);
        this.adv.setVisible(!AnimProductionMode.vanilla());
        this.impt.setEnabled(anim != null);
        this.expt.setEnabled(anim != null);
        this.spri.setEnabled(anim != null);
        this.icob.setEnabled(anim != null);
        this.unib.setEnabled(anim != null);
        boolean mergeEnabled = true;
        TreePath[] paths = this.jta.getSelectionPaths();
        if (paths == null) {
            mergeEnabled = false;
        } else {
            TreePath[] treePathArray = paths;
            int n = paths.length;
            int n2 = 0;
            while (n2 < n) {
                TreePath path = treePathArray[n2];
                if (!(path.getLastPathComponent() instanceof DefaultMutableTreeNode)) {
                    mergeEnabled = false;
                    break;
                }
                DefaultMutableTreeNode node = (DefaultMutableTreeNode)path.getLastPathComponent();
                if (!(node.getUserObject() instanceof AnimCE)) {
                    mergeEnabled = false;
                    break;
                }
                ++n2;
            }
        }
        this.merg.setEnabled(mergeEnabled);
        if (anim != null) {
            this.icon.setIcon(anim.getEdi() != null ? UtilPC.getScaledIcon(anim.getEdi(), 128, 48) : null);
            this.uni.setIcon(anim.getUni() != null ? UtilPC.getScaledIcon(anim.getUni(), 110, 85) : null);
        }
        this.setB();
        if (this.advDialog != null) {
            this.advDialog.refreshState();
        }
        this.changing = boo;
    }

    private void setB() {
        this.sb.setSprite(this.icet.getSelectedRow(), false);
        this.reml.setEnabled(this.sb.sele != -1);
        if (this.sb.sele >= 0 && this.icet.anim != null) {
            Object object = this.icet.anim.mamodel.parts;
            int n = this.icet.anim.mamodel.parts.length;
            int n2 = 0;
            while (n2 < n) {
                int[] ints = ((int[][])object)[n2];
                if (ints[2] == this.sb.sele) {
                    this.reml.setEnabled(false);
                }
                ++n2;
            }
            common.util.anim.MaAnim[] anims = this.icet.anim.anims;
            n = anims.length;
            n2 = 0;
            while (n2 < n) {
                common.util.anim.MaAnim ma = anims[n2];
                Part[] partArray = ma.parts;
                int n3 = ma.parts.length;
                int n4 = 0;
                while (n4 < n3) {
                    Part part = partArray[n4];
                    if (part.ints[1] == 2) {
                        int[][] nArray = part.moves;
                        int n5 = part.moves.length;
                        int n6 = 0;
                        while (n6 < n5) {
                            int[] ints = nArray[n6];
                            if (ints[1] == this.sb.sele) {
                                this.reml.setEnabled(false);
                            }
                            ++n6;
                        }
                    }
                    ++n4;
                }
                ++n2;
            }
        }
        AnimCE ac = this.icet == null ? null : this.icet.anim;
        int cutCount = ac == null || ac.imgcut == null ? 0 : ac.imgcut.n;
        int row = this.icet == null ? -1 : this.icet.getSelectedRow();
        this.idUp.setEnabled(row > 0 && row < cutCount);
        this.idDown.setEnabled(row >= 0 && row < cutCount - 1);
        this.adv.setEnabled(ac != null);
    }

    /** R187: currently selected imgcut row, or -1. */
    int selectedCutRow() {
        return this.icet == null ? -1 : this.icet.getSelectedRow();
    }

    /**
     * R187: refresh the imgcut table, sprite preview, selection and header buttons after an advanced
     * operation or an undo/redo step. selectRow >= 0 selects that row; -1 keeps the current row when
     * it still exists.
     */
    void refreshAfterImgCutOp(int selectRow) {
        AnimCE ac = this.icet == null ? null : this.icet.anim;
        if (ac == null)
            return;
        boolean boo = this.changing;
        this.changing = true;
        try {
            int n = ac.imgcut == null ? 0 : ac.imgcut.n;
            int want = selectRow;
            if (want < 0) {
                int cur = this.icet.getSelectedRow();
                if (cur >= 0 && cur < n)
                    want = cur;
            }
            this.icet.setCut(ac);
            if (want >= 0 && want < n) {
                this.icet.getSelectionModel().setSelectionInterval(want, want);
                int h = Math.max(1, this.icet.getRowHeight());
                this.icet.scrollRectToVisible(new Rectangle(0, h * want, 1, h));
            } else {
                this.icet.clearSelection();
            }
            this.sb.setAnim(ac);
            this.sb.refreshImage();
            this.setB();
            this.aep.review();
            this.icet.revalidate();
            this.icet.repaint();
            this.sb.repaint();
        } finally {
            this.changing = boo;
        }
        if (this.advDialog != null)
            this.advDialog.refreshState();
    }

    /** R187: move the selected cut ID by one row, then keep the selection on the moved row. */
    private void moveSelectedCut(int delta) {
        AnimCE ac = this.icet == null ? null : this.icet.anim;
        int row = this.icet == null ? -1 : this.icet.getSelectedRow();
        if (ac == null || ac.imgcut == null || row < 0 || row >= ac.imgcut.n)
            return;
        if (!ImgCutOps.moveCutId(ac, row, delta))
            return;
        this.refreshAfterImgCutOp(row + delta);
    }

    public void openAdvDialog() {
        if (AnimProductionMode.vanilla())
            return;
        AnimCE ac = this.icet == null ? null : this.icet.anim;
        if (ac == null || ac.imgcut == null)
            return;
        if (this.advDialog != null && !this.advDialog.isDisplayable())
            this.advDialog = null;
        if (this.advDialog != null) {
            try {
                this.advDialog.toFront();
                this.advDialog.requestFocus();
                return;
            } catch (Throwable th) {
                this.advDialog = null;
            }
        }
        this.advDialog = new ImgCutAdvDialog(this, ac);
        this.advDialog.setVisible(true);
    }

    public ImgCutAdvDialog advDialogForTest() {
        return this.advDialog;
    }

    public JBTN advButtonForTest() {
        return this.adv;
    }

    public JBTN idUpButtonForTest() {
        return this.idUp;
    }

    public JBTN idDownButtonForTest() {
        return this.idDown;
    }

    private void closeAdvDialogIfOther(AnimCE anim) {
        if (this.advDialog == null)
            return;
        if (!this.advDialog.isDisplayable()) {
            this.advDialog = null;
            return;
        }
        if (this.advDialog.targetAnim() == anim)
            return;
        this.closeAdvDialog();
    }

    private void closeAdvDialog() {
        if (this.advDialog != null) {
            try {
                this.advDialog.dispose();
            } catch (Throwable th) {
            }
            this.advDialog = null;
        }
    }

    private void setC() {
        this.swcl.setText(String.valueOf(this.jlf.getSelectedValue()) + " to " + this.jlt.getSelectedValue());
    }
}
