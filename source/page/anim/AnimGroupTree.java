
package page.anim;

import common.pack.Source;
import common.util.AnimGroup;
import common.util.anim.AnimCE;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import javax.swing.JTree;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import page.MainLocale;

public class AnimGroupTree
implements TreeExpansionListener {
    private final JTree animTree;
    private final HashMap<String, Boolean> groupExpanded = new HashMap();
    private DefaultMutableTreeNode nodes = new DefaultMutableTreeNode(MainLocale.getLoc(0, "animroot"));
    private Source.BasePath required = null;

    public AnimGroupTree(JTree animTree) {
        this.animTree = animTree;
    }

    public AnimGroupTree(JTree animTree, Source.BasePath basePath) {
        this(animTree);
        this.required = basePath;
    }

    public void renewNodes() {
        this.nodes.removeAllChildren();
        for (String key : AnimGroup.workspaceGroup.groups.keySet()) {
            if (key.equals("")) continue;
            DefaultMutableTreeNode container = new DefaultMutableTreeNode(key);
            ArrayList<AnimCE> anims = AnimGroup.workspaceGroup.groups.get(key);
            if (anims == null) continue;
            for (AnimCE anim : anims) {
                if (this.required != null && !anim.id.base.equals((Object)this.required)) continue;
                DefaultMutableTreeNode animNode = new DefaultMutableTreeNode(anim);
                container.add(animNode);
            }
            this.nodes.add(container);
        }
        ArrayList<AnimCE> baseGroup = AnimGroup.workspaceGroup.groups.get("");
        if (baseGroup != null && !baseGroup.isEmpty()) {
            for (AnimCE anim : baseGroup) {
                if (this.required != null && !anim.id.base.equals((Object)this.required)) continue;
                DefaultMutableTreeNode animNode = new DefaultMutableTreeNode(anim);
                this.nodes.add(animNode);
            }
        }
        this.animTree.setModel(new DefaultTreeModel(this.nodes));
        this.animTree.setRowHeight(0);
    }

    public void applyNewNodes() {
        if (!(this.animTree.getModel().getRoot() instanceof DefaultMutableTreeNode)) {
            return;
        }
        this.nodes = (DefaultMutableTreeNode)this.animTree.getModel().getRoot();
        this.handleAnimGroup(this.nodes, true);
        this.renewNodes();
        Enumeration<TreeNode> enumeration = this.nodes.children();
        while (enumeration.hasMoreElements()) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode)enumeration.nextElement();
            if (!(node.getUserObject() instanceof String) || !this.groupExpanded.containsKey((String)node.getUserObject()) || !this.groupExpanded.get((String)node.getUserObject()).booleanValue()) continue;
            this.animTree.expandPath(new TreePath(node.getPath()));
        }
    }

    public void handleAnimGroup(DefaultMutableTreeNode root, boolean initial) {
        if (initial) {
            AnimGroup.workspaceGroup.groups.clear();
            AnimGroup.workspaceGroup.groups.put("", new ArrayList());
        }
        Enumeration<TreeNode> enumeration = root.children();
        while (enumeration.hasMoreElements()) {
            AnimCE a2;
            DefaultMutableTreeNode node = (DefaultMutableTreeNode)enumeration.nextElement();
            if (node.getUserObject() instanceof String) {
                if (node.getChildCount() > 0) {
                    this.handleAnimGroup(node, false);
                    continue;
                }
                AnimGroup.workspaceGroup.groups.put((String)node.getUserObject(), new ArrayList());
                continue;
            }
            if (!(node.getUserObject() instanceof AnimCE)) continue;
            DefaultMutableTreeNode parent = (DefaultMutableTreeNode)node.getParent();
            if (!parent.isRoot()) {
                if (parent.getUserObject() instanceof String) {
                    AnimCE a3;
                    String id = (String)parent.getUserObject();
                    ArrayList<AnimCE> anim = AnimGroup.workspaceGroup.groups.get(id);
                    if (anim == null) {
                        anim = new ArrayList();
                    }
                    if (anim.contains(a3 = (AnimCE)node.getUserObject())) continue;
                    a3.group = id;
                    anim.add(a3);
                    AnimGroup.workspaceGroup.groups.put(id, anim);
                    continue;
                }
                throw new IllegalStateException("Parent node must be String : " + parent.getUserObject().getClass().getName());
            }
            ArrayList<AnimCE> anim = AnimGroup.workspaceGroup.groups.get("");
            if (anim.contains(a2 = (AnimCE)node.getUserObject())) continue;
            a2.group = "";
            anim.add(a2);
            AnimGroup.workspaceGroup.groups.put("", anim);
        }
        for (ArrayList<AnimCE> anims : AnimGroup.workspaceGroup.groups.values()) {
            anims.sort(Comparator.comparing(a -> a.id.id));
        }
    }

    public DefaultMutableTreeNode findAnimNode(AnimCE anim, DefaultMutableTreeNode nodes) {
        if (anim == null) {
            return null;
        }
        if (nodes == null) {
            nodes = this.nodes;
        }
        Enumeration<TreeNode> e = nodes.children();
        while (e.hasMoreElements()) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode)e.nextElement();
            if (node.getUserObject() instanceof String) {
                DefaultMutableTreeNode trial = this.findAnimNode(anim, node);
                if (trial == null) continue;
                return trial;
            }
            if (!(node.getUserObject() instanceof AnimCE) || node.getUserObject() != anim) continue;
            return node;
        }
        return null;
    }

    public void removeGroup(String groupName) {
        if (groupName.equals("")) {
            return;
        }
        this.groupExpanded.remove(groupName);
        ArrayList<AnimCE> anims = AnimGroup.workspaceGroup.groups.get(groupName);
        if (anims == null) {
            return;
        }
        ArrayList<AnimCE> base = AnimGroup.workspaceGroup.groups.get("");
        for (AnimCE anim : anims) {
            anim.group = "";
            base.add(anim);
        }
        base.sort(Comparator.comparing(a -> a.id.id));
        AnimGroup.workspaceGroup.groups.remove(groupName);
        AnimGroup.workspaceGroup.groups.put("", base);
        this.renewNodes();
    }

    public DefaultMutableTreeNode getVeryFirstAnimNode() {
        Enumeration<TreeNode> e = this.nodes.breadthFirstEnumeration();
        while (e.hasMoreElements()) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode)e.nextElement();
            if (!(node.getUserObject() instanceof AnimCE)) continue;
            return node;
        }
        return null;
    }

    @Override
    public void treeExpanded(TreeExpansionEvent event) {
        DefaultMutableTreeNode node = (DefaultMutableTreeNode)event.getPath().getLastPathComponent();
        if (node.getUserObject() instanceof String) {
            this.groupExpanded.put((String)node.getUserObject(), true);
        }
    }

    @Override
    public void treeCollapsed(TreeExpansionEvent event) {
        DefaultMutableTreeNode node = (DefaultMutableTreeNode)event.getPath().getLastPathComponent();
        if (node.getUserObject() instanceof String) {
            this.groupExpanded.put((String)node.getUserObject(), false);
        }
    }

    public DefaultMutableTreeNode selectVeryFirstBaseNodeOr() {
        DefaultMutableTreeNode node;
        Enumeration<TreeNode> enumeration = this.nodes.children();
        while (enumeration.hasMoreElements()) {
            node = (DefaultMutableTreeNode)enumeration.nextElement();
            if (!(node.getUserObject() instanceof AnimCE)) continue;
            return node;
        }
        enumeration = this.nodes.children();
        while (enumeration.hasMoreElements()) {
            node = (DefaultMutableTreeNode)enumeration.nextElement();
            if (!(node.getUserObject() instanceof String) || node.getChildCount() <= 0) continue;
            return (DefaultMutableTreeNode)node.getChildAt(0);
        }
        return null;
    }

    public void expandCurrentAnimNode(DefaultMutableTreeNode node) {
        if (!(node.getParent() instanceof DefaultMutableTreeNode)) {
            return;
        }
        DefaultMutableTreeNode parent = (DefaultMutableTreeNode)node.getParent();
        if (parent.isRoot()) {
            return;
        }
        if (!this.animTree.isExpanded(new TreePath(node.getPath()))) {
            this.animTree.expandPath(new TreePath(node.getPath()));
        }
    }
}
