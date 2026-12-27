
package page.anim;

import common.CommonStatic;
import common.system.VImg;
import common.util.AnimGroup;
import common.util.anim.AnimCE;
import common.util.anim.EAnimI;
import java.awt.Canvas;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.DropMode;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import main.MainBCU;
import main.Opts;
import page.JBTN;
import page.JTF;
import page.JTG;
import page.MainLocale;
import page.Page;
import page.anim.AbEditPage;
import page.anim.AnimGroupTree;
import page.anim.EditHead;
import page.anim.IconBox;
import page.awt.BBBuilder;
import page.support.AnimTreeRenderer;
import page.support.AnimTreeTransfer;
import page.support.TreeNodeExpander;
import page.view.AbViewPage;
import utilpc.OutlineText;
import utilpc.UtilPC;

public class DIYViewPage
extends AbViewPage
implements AbEditPage {
    private static final long serialVersionUID = 1L;
    private static final String[] icos = new String[]{"default", "starred", "soul", "EF", "TF", "UF", "uni_f", "uni_c", "uni_s", "uni_u"};
    private final JTree jlt = new JTree();
    private final JScrollPane jspu = new JScrollPane(this.jlt);
    private final JBTN group = new JBTN(0, "addgroup");
    private final JBTN remgroup = new JBTN(0, "remgroup");
    private final EditHead aep;
    private final AnimGroupTree agt;
    private final JTG ics = new JTG(0, "icon");
    private final JBTN bgColor = new JBTN(0, "animiconbg");
    private final JBTN icc = new JBTN(0, "confirm");
    private final JComboBox<String> jcb = new JComboBox<String>(icos);
    private final JLabel uni = new OutlineText.Label("");
    private final IconBox ib = (IconBox)this.vb;
    private final page.JL rangel = new page.JL(0, "range");
    private final JTF jrange = new JTF();

    public DIYViewPage(Page p) {
        super(p, page.awt.AWTBBB.INS.getIconBox());
        this.aep = new EditHead(this, 0);
        this.agt = new AnimGroupTree(this.jlt);
        this.ini();
    }

    public DIYViewPage(Page p, AnimCE ac) {
        super(p, page.awt.AWTBBB.INS.getIconBox());
        this.aep = new EditHead(this, 0);
        this.agt = new AnimGroupTree(this.jlt);
        if (!ac.inPool()) {
            this.aep.focus = ac;
        }
        this.ini();
    }

    public DIYViewPage(Page p, EditHead bar) {
        super(p, page.awt.AWTBBB.INS.getIconBox());
        this.aep = bar;
        this.agt = new AnimGroupTree(this.jlt);
        this.ini();
    }

    @Override
    protected JButton getBackButton() {
        return super.getBackButton();
    }

    @Override
    public void setSelection(AnimCE ac) {
        DefaultMutableTreeNode selectedNode = this.agt.findAnimNode(ac, null);
        if (selectedNode == null) {
            return;
        }
        this.agt.expandCurrentAnimNode(selectedNode);
        this.jlt.setSelectionPath(new TreePath(selectedNode.getPath()));
        this.remgroup.setEnabled(false);
    }

    @Override
    protected void enabler(boolean b) {
        super.enabler(b);
        this.ics.setEnabled(this.ics.isSelected() || b && this.pause);
        this.icc.setEnabled(this.ics.isSelected());
        this.jlt.setEnabled(b);
    }

    @Override
    protected void keyPressed(KeyEvent ke) {
        super.keyPressed(ke);
        if (ke.getSource() == this.jlt && ke.getKeyCode() == 127 && this.remgroup.isEnabled()) {
            TreePath[] paths = this.jlt.getSelectionPaths();
            if (paths == null) {
                return;
            }
            if (Opts.conf(DIYViewPage.get(0, "remgroupconf"))) {
                ArrayList<String> groups = new ArrayList<String>();
                TreePath[] treePathArray = paths;
                int n = paths.length;
                int n2 = 0;
                while (n2 < n) {
                    TreePath path = treePathArray[n2];
                    if (path == null || !(path.getLastPathComponent() instanceof DefaultMutableTreeNode) || !(((DefaultMutableTreeNode)path.getLastPathComponent()).getUserObject() instanceof String)) {
                        return;
                    }
                    if (((DefaultMutableTreeNode)path.getLastPathComponent()).isRoot()) {
                        return;
                    }
                    String groupName = (String)((DefaultMutableTreeNode)path.getLastPathComponent()).getUserObject();
                    if (groupName.equals("")) {
                        return;
                    }
                    groups.add(groupName);
                    ++n2;
                }
                for (String groupName : groups) {
                    this.agt.removeGroup(groupName);
                }
                this.remgroup.setEnabled(false);
            }
        }
    }

    @Override
    protected void renew() {
        if (this.aep.focus == null) {
            AnimGroup.workspaceGroup.renewGroup();
            this.agt.renewNodes();
        } else {
            DefaultMutableTreeNode root = new DefaultMutableTreeNode("Animation");
            root.add(new DefaultMutableTreeNode(this.aep.focus));
            this.jlt.setModel(new DefaultTreeModel(root));
        }
        DefaultMutableTreeNode firstNode = this.agt.getVeryFirstAnimNode();
        if (firstNode != null) {
            this.agt.expandCurrentAnimNode(firstNode);
            this.jlt.setSelectionPath(new TreePath(firstNode));
        }
        this.group.setEnabled(this.aep.focus == null);
    }

    public void applyRange() {
        String txt = Arrays.toString(this.aep.ranges);
        if (!txt.equals(this.jrange.getText())) {
            this.jrange.setText(txt);
        }
        EAnimI ent = this.vb.getEnt();
        if (ent != null) {
            ent.rangePointers[0] = this.aep.ranges[0];
            ent.rangePointers[1] = this.aep.ranges[1];
        }
    }

    @Override
    protected void resized(int x, int y) {
        super.resized(x, y);
        DIYViewPage.set(this.aep, x, y, 950, 0, 1250, 50);
        if (!this.larges.isSelected()) {
            DIYViewPage.set(this.uni, x, y, 750, 500, 200, 200);
            DIYViewPage.set(this.jcb, x, y, 750, 700, 200, 50);
            DIYViewPage.set(this.jspu, x, y, 50, 100, 300, 1050);
            DIYViewPage.set(this.ics, x, y, 1000, 1050, 200, 50);
            DIYViewPage.set(this.bgColor, x, y, 800, 1050, 200, 50);
            DIYViewPage.set(this.icc, x, y, 1000, 1150, 200, 50);
            DIYViewPage.set(this.rangel, x, y, 1460, 50, 110, 50);
            DIYViewPage.set(this.jrange, x, y, 1575, 50, 200, 50);
            DIYViewPage.set(this.group, x, y, 50, 1150, 300, 50);
            DIYViewPage.set(this.remgroup, x, y, 50, 1200, 300, 50);
        } else {
            DIYViewPage.set(this.uni, x, y, 150, 650, 200, 200);
            DIYViewPage.set(this.jcb, x, y, 150, 850, 200, 50);
            DIYViewPage.set(this.ics, x, y, 150, 900, 200, 50);
            DIYViewPage.set(this.bgColor, x, y, 350, 900, 200, 50);
            DIYViewPage.set(this.icc, x, y, 150, 950, 200, 50);
            DIYViewPage.set(this.rangel, x, y, 970, 50, 110, 50);
            DIYViewPage.set(this.jrange, x, y, 1085, 50, 200, 50);
            DIYViewPage.set(this.jspu, x, y, 0, 0, 0, 0);
            DIYViewPage.set(this.group, x, y, 0, 0, 0, 0);
            DIYViewPage.set(this.remgroup, x, y, 0, 0, 0, 0);
        }
        this.jspu.revalidate();
    }

    @Override
    public synchronized void onTimer(int t) {
        super.onTimer(t);
        EAnimI ent = this.vb.getEnt();
        if (ent != null) {
            int[] rp = ent.rangePointers;
            if (rp[0] != this.aep.ranges[0] || rp[1] != this.aep.ranges[1]) {
                rp[0] = this.aep.ranges[0];
                rp[1] = this.aep.ranges[1];
            }
        }
        SwingUtilities.invokeLater(() -> this.jlt.setUI(new TreeNodeExpander(this.jlt)));
        this.ib.updateControllerDimension(((java.awt.Component)((Object)this.vb)).getWidth(), ((java.awt.Component)((Object)this.vb)).getHeight());
    }

    @Override
    protected void updateChoice() {
        TreePath path = this.jlt.getSelectionPath();
        if (path == null) {
            return;
        }
        Object o = path.getLastPathComponent();
        if (!(o instanceof DefaultMutableTreeNode)) {
            return;
        }
        if (((DefaultMutableTreeNode)o).getUserObject() instanceof AnimCE) {
            AnimCE e = (AnimCE)((DefaultMutableTreeNode)o).getUserObject();
            this.aep.setAnim(e);
            this.uni.setIcon(e == null ? null : UtilPC.getScaledIcon(e.getUni(), 180, 140));
            if (e == null) {
                return;
            }
            this.setAnim(e);
            this.applyRange();
        }
    }

    private void addListeners() {
        this.jlt.addTreeSelectionListener(t -> {
            TreePath[] paths = this.jlt.getSelectionPaths();
            if (paths == null) {
                return;
            }
            boolean canEnabled = true;
            TreePath[] treePathArray = paths;
            int n = paths.length;
            int n2 = 0;
            while (n2 < n) {
                TreePath path = treePathArray[n2];
                if (!(path.getLastPathComponent() instanceof DefaultMutableTreeNode)) {
                    return;
                }
                if (((DefaultMutableTreeNode)path.getLastPathComponent()).isRoot()) {
                    canEnabled = false;
                    break;
                }
                if (!(((DefaultMutableTreeNode)path.getLastPathComponent()).getUserObject() instanceof String)) {
                    canEnabled = false;
                    break;
                }
                ++n2;
            }
            this.remgroup.setEnabled(canEnabled);
            this.updateChoice();
        });
        this.remgroup.setLnr(a -> {
            TreePath[] paths = this.jlt.getSelectionPaths();
            if (paths == null) {
                return;
            }
            if (Opts.conf(DIYViewPage.get(0, "remgroupconf"))) {
                ArrayList<String> groups = new ArrayList<String>();
                TreePath[] treePathArray = paths;
                int n = paths.length;
                int n2 = 0;
                while (n2 < n) {
                    TreePath path = treePathArray[n2];
                    if (path == null || !(path.getLastPathComponent() instanceof DefaultMutableTreeNode) || !(((DefaultMutableTreeNode)path.getLastPathComponent()).getUserObject() instanceof String)) {
                        return;
                    }
                    if (((DefaultMutableTreeNode)path.getLastPathComponent()).isRoot()) {
                        return;
                    }
                    String groupName = (String)((DefaultMutableTreeNode)path.getLastPathComponent()).getUserObject();
                    if (groupName.equals("")) {
                        return;
                    }
                    groups.add(groupName);
                    ++n2;
                }
                for (String groupName : groups) {
                    this.agt.removeGroup(groupName);
                }
                this.remgroup.setEnabled(false);
            }
        });
        this.ics.addActionListener(arg0 -> {
            boolean on = this.ics.isSelected();
            this.enabler(!on);
            this.ib.setBlank(on);
            page.anim.AnimViewerBg.setIconMode(on);
            this.syncViewerBackground();
            this.vb.paint();
        });
        this.bgColor.setLnr(x -> this.pickIconBackground());
        this.jcb.addActionListener(arg0 -> {
            int t = this.jcb.getSelectedIndex();
            int mode = t / 6;
            int type = t % 6;
            IconBox.IBConf.mode = mode;
            IconBox.IBConf.type = type;
            IconBox.IBConf.glow = mode == 0 && type > 2 && type < 5 || mode == 1 && type > 0 && type < 3 ? 1 : 0;
            this.ib.changeType();
        });
        this.icc.setLnr(x -> {
            AnimCE ac;
            VImg clip = MainBCU.builder.toVImg(this.ib.getClip());
            if (IconBox.IBConf.mode == 0 && Opts.conf("are you sure to replace display icon? This action cannot be undone")) {
                ac = this.aep.anim;
                ac.setEdi(clip);
                ac.saveIcon();
                this.jlt.repaint();
            }
            if (IconBox.IBConf.mode == 1 && Opts.conf("are you sure to replace battle icon? This action cannot be undone")) {
                ac = this.aep.anim;
                ac.setUni(MainBCU.builder.toVImg(this.ib.getClip()));
                ac.saveUni();
                this.uni.setIcon(UtilPC.getScaledIcon(ac.getUni(), 180, 140));
            }
        });
        this.group.setLnr(a -> {
            String groupName = Opts.read(DIYViewPage.get(0, "addgrouppop"));
            if (groupName == null) {
                return;
            }
            groupName = AnimGroup.workspaceGroup.validateGroupName(groupName);
            AnimGroup.workspaceGroup.groups.put(groupName, new ArrayList());
            this.renew();
        });
    }

    private void pickIconBackground() {
        java.awt.Color cur = new java.awt.Color(page.anim.AnimViewerBg.iconBg());
        java.awt.Color chosen = javax.swing.JColorChooser.showDialog(this,
                DIYViewPage.get(0, "animiconbg"), cur);
        if (chosen == null)
            return;
        page.anim.AnimViewerBg.setIconBg(chosen.getRGB() & 0xFFFFFF);
        if (this.ics.isSelected()) {
            this.syncViewerBackground();
            this.vb.paint();
        }
    }

    @Override
    public void removeNotify() {
        page.anim.AnimViewerBg.setIconMode(false);
        super.removeNotify();
    }

    private void ini() {
        this.add(this.rangel);
        this.add(this.jrange);
        this.jrange.setLnr(l -> this.aep.setRange(CommonStatic.parseIntsN(this.jrange.getText())));
        this.applyRange();
        this.preini();
        this.add(this.aep);
        this.add(this.jspu);
        this.add(this.ics);
        this.add(this.bgColor);
        this.bgColor.setToolTipText(DIYViewPage.get(0, "tip_animiconbg"));
        this.add(this.icc);
        this.add(this.jcb);
        this.add(this.uni);
        this.add(this.group);
        this.add(this.remgroup);
        this.uni.setBorder(BorderFactory.createEtchedBorder());
        this.uni.setVerticalAlignment(0);
        this.uni.setHorizontalAlignment(0);
        this.jcb.setSelectedIndex(IconBox.IBConf.type);
        this.ics.setEnabled(false);
        this.icc.setEnabled(false);
        this.jlt.setCellRenderer(new AnimTreeRenderer());
        this.group.setEnabled(this.aep.focus == null);
        SwingUtilities.invokeLater(() -> this.jlt.setUI(new TreeNodeExpander(this.jlt)));
        this.jlt.setTransferHandler(new AnimTreeTransfer(this.agt));
        this.jlt.setDragEnabled(true);
        this.jlt.addTreeExpansionListener(this.agt);
        this.jlt.setDropMode(DropMode.ON_OR_INSERT);
        this.remgroup.setEnabled(false);
        this.addListeners();
    }
}

