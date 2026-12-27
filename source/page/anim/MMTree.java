
package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.MaModel;
import java.util.function.IntPredicate;
import javax.swing.JTree;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import page.anim.TreeCont;
import page.MainLocale;

class MMTree
implements TreeExpansionListener {
    protected final AnimCE anim;
    protected final TreeCont tc;
    private final MaModel mm;
    private final JTree jtr;
    private DefaultMutableTreeNode top;
    private DefaultMutableTreeNode[] data;
    private boolean adj;

    protected MMTree(TreeCont cont, AnimCE am, JTree tree) {
        this.tc = cont;
        this.anim = am;
        this.mm = am.mamodel;
        this.jtr = tree;
    }

    @Override
    public void treeCollapsed(TreeExpansionEvent arg0) {
        Object n = arg0.getPath().getLastPathComponent();
        int i = this.indexOf(n);
        if (i < 0) {
            return;
        }
        this.mm.status.put(this.mm.parts[i], 1);
        this.anim.updateStatus();
        if (this.tc != null) {
            this.tc.collapse();
        }
    }

    @Override
    public void treeExpanded(TreeExpansionEvent arg0) {
        Object n = arg0.getPath().getLastPathComponent();
        int i = this.indexOf(n);
        if (i < 0) {
            return;
        }
        this.mm.status.put(this.mm.parts[i], 1);
        this.anim.updateStatus();
        if (this.tc != null) {
            this.tc.expand();
        }
    }

    protected int indexOf(Object o) {
        int i = 0;
        while (i < this.data.length) {
            if (this.data[i] == o) {
                return i;
            }
            ++i;
        }
        return -1;
    }

    protected void nav(int p, IntPredicate f) {
        int i = 0;
        while (i < this.mm.n) {
            if (this.mm.parts[i][0] == p && f.test(i)) {
                this.nav(i, f);
            }
            ++i;
        }
    }

    protected void renew() {
        this.data = new DefaultMutableTreeNode[this.mm.n];
        this.top = new DefaultMutableTreeNode(MainLocale.getLoc(0, "mmroot"));
        int c = 0;
        while (c < this.mm.n) {
            int i2 = 0;
            while (i2 < this.mm.n) {
                if (this.data[i2] == null) {
                    DefaultMutableTreeNode pre;
                    int[] line = this.mm.parts[i2];
                    DefaultMutableTreeNode defaultMutableTreeNode = pre = line[0] == -1 ? this.top : this.data[line[0]];
                    if (pre != null) {
                        this.data[i2] = new DefaultMutableTreeNode(String.valueOf(i2) + " - " + this.mm.strs0[i2]);
                        pre.add(this.data[i2]);
                        ++c;
                    }
                }
                ++i2;
            }
        }
        this.jtr.setModel(new DefaultTreeModel(this.top));
        this.nav(-1, i -> {
            Integer s = this.mm.status.get(this.mm.parts[i]);
            TreePath tp = new TreePath(this.data[i].getPath());
            if (s == null || s == 0) {
                this.jtr.expandPath(tp);
                return true;
            }
            this.jtr.collapsePath(tp);
            return false;
        });
        this.jtr.addTreeExpansionListener(this);
    }

    protected void select(int i) {
        if (this.adj || i >= this.data.length || i < 0) {
            return;
        }
        TreePath tp = new TreePath(this.data[i].getPath());
        this.jtr.setSelectionPath(tp);
        this.jtr.scrollPathToVisible(tp);
    }

    protected void setAdjusting(boolean b) {
        this.adj = b;
    }
}
