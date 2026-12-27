
package page.anim;

import common.CommonStatic;
import common.util.anim.AnimCE;
import common.util.anim.MaModel;
import java.awt.Component;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.EventObject;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.text.JTextComponent;
import page.Page;
import page.support.AnimTable;
import page.support.AnimTableTH;

class MaModelEditTable
extends AnimTable<int[]> {
    private static final long serialVersionUID = 1L;
    private static final String[] strs = new String[]{"id", "parent", "img", "z-order", "pos-x", "pos-y", "pivot-x", "pivot-y", "scale-x", "scale-y", "angle", "opacity", "glow", "name"};
    protected AnimCE anim;
    protected MaModel mm;
    private final Page page;

    protected MaModelEditTable(Page p) {
        super(strs);
        this.selectionModel.setSelectionMode(2);
        this.setTransferHandler(new AnimTableTH<int[]>(this, 1));
        this.page = p;
        this.installPreviewMenu();
    }

    private void installPreviewMenu() {
        final JPopupMenu menu = new JPopupMenu();
        menu.add(this.menuItem("pvhide", "Hide in preview", () -> {
            AnimPreview.hide(this.selectedIndices());
            this.pageChanged();
        }));
        menu.add(this.menuItem("pvshow", "Show selected", () -> {
            AnimPreview.show(this.selectedIndices());
            this.pageChanged();
        }));
        menu.addSeparator();
        menu.add(this.menuItem("pvsolo", "Solo selected", () -> {
            AnimPreview.solo(this.selectedIndices());
            this.pageChanged();
        }));
        menu.add(this.menuItem("pvunsolo", "Clear solo", () -> {
            AnimPreview.clearSolo();
            this.pageChanged();
        }));
        menu.add(this.menuItem("pvshowall", "Show all / unlock all", () -> {
            AnimPreview.clearFilters();
            AnimPreview.lock(AnimPreview.lockedSnapshot(), false);
            this.pageChanged();
        }));
        menu.addSeparator();
        menu.add(this.menuItem("pvlock", "Lock selected (no drag)", () -> {
            AnimPreview.lock(this.selectedIndices(), true);
            this.repaint();
        }));
        menu.add(this.menuItem("pvunlock", "Unlock selected", () -> {
            AnimPreview.lock(this.selectedIndices(), false);
            this.repaint();
        }));
        this.setComponentPopupMenu(menu);
        this.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                MaModelEditTable.this.selectPopupRow(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                MaModelEditTable.this.selectPopupRow(e);
            }
        });
    }

    private void selectPopupRow(MouseEvent e) {
        if (!e.isPopupTrigger())
            return;
        int row = this.rowAtPoint(e.getPoint());
        if (row < 0 || this.isRowSelected(row))
            return;
        this.setRowSelectionInterval(row, row);
    }

    private JMenuItem menuItem(String key, String fallback, Runnable action) {
        String text = fallback;
        try {
            String s = Page.get(0, key);
            if (s != null && !s.isEmpty() && !s.equals(key))
                text = s;
        } catch (Throwable t) {
        }
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(e -> {
            try {
                action.run();
            } catch (Throwable t) {
            }
        });
        return item;
    }

    private List<Integer> selectedIndices() {
        List<Integer> ids = new ArrayList<Integer>();
        for (int row : this.getSelectedRows()) {
            if (row >= 0 && (this.mm == null || row < this.mm.n))
                ids.add(Integer.valueOf(row));
        }
        return ids;
    }

    private void pageChanged() {
        try {
            if (this.page != null)
                this.page.callBack(null);
        } catch (Throwable t) {
        }
        this.repaint();
    }

    @Override
    public boolean editCellAt(int row, int column, EventObject e) {
        boolean result = super.editCellAt(row, column, e);
        Component editor = this.getEditorComponent();
        if (!(editor instanceof JTextComponent)) {
            return result;
        }
        JTextComponent jtc = (JTextComponent)editor;
        if (e instanceof KeyEvent) {
            jtc.selectAll();
        }
        return result;
    }

    @Override
    public Class<?> getColumnClass(int c) {
        if (this.lnk[c] == 13) {
            return String.class;
        }
        return Integer.class;
    }

    @Override
    public String getColumnName(int c) {
        return strs[this.lnk[c]];
    }

    @Override
    public int getRowCount() {
        if (this.mm == null) {
            return 0;
        }
        return this.mm.n;
    }

    public int[][] getSelected() {
        int[] rows = this.getSelectedRows();
        int[][] ps = new int[rows.length][];
        int i = 0;
        while (i < rows.length) {
            ps[i] = (int[])this.mm.parts[rows[i]].clone();
            int j = 0;
            while (j < i) {
                if (ps[i][0] == rows[j]) {
                    ps[i][0] = -j - 10;
                }
                ++j;
            }
            ++i;
        }
        return ps;
    }

    @Override
    public Object getValueAt(int r, int c) {
        if (this.mm == null || r < 0 || c < 0 || r >= this.mm.n || c >= strs.length) {
            return null;
        }
        if (this.lnk[c] == 0) {
            return r;
        }
        if (this.lnk[c] == 1) {
            return this.mm.parts[r][0];
        }
        if (this.lnk[c] == 13) {
            return this.mm.strs0[r];
        }
        return this.mm.parts[r][this.lnk[c]];
    }

    public boolean insert(int dst, int[][] data, int[] rows) {
        String[] names = new String[data.length];
        if (rows == null) {
            Arrays.fill(names, "copied");
        } else {
            int i = 0;
            while (i < names.length) {
                if (i >= rows.length || rows[i] >= this.mm.strs0.length) {
                    names[i] = "copied";
                } else if (this.mm.strs0[rows[i]].endsWith("_copied")) {
                    names[i] = String.valueOf(this.mm.strs0[rows[i]]) + "0";
                } else if (this.mm.strs0[rows[i]].matches("(.+)?_copied\\d?$")) {
                    String[] split = this.mm.strs0[rows[i]].split("_copied");
                    int value = CommonStatic.safeParseInt(split[1]) + 1;
                    names[i] = this.mm.strs0[rows[i]].replaceAll("_copied\\d?$", "_copied" + value);
                } else {
                    names[i] = String.valueOf(this.mm.strs0[rows[i]]) + "_copied";
                }
                ++i;
            }
        }
        int[] inds = new int[this.mm.n];
        int[] move = new int[this.mm.n + data.length];
        int ind = 0;
        int i = 0;
        while (i < this.mm.n) {
            if (i == dst) {
                int j = 0;
                while (j < data.length) {
                    move[ind] = this.mm.n + j;
                    ++ind;
                    ++j;
                }
            }
            inds[i] = ind;
            move[ind] = i++;
            ++ind;
        }
        if (this.mm.n == dst) {
            int j = 0;
            while (j < data.length) {
                move[ind] = this.mm.n + j;
                ++ind;
                ++j;
            }
        }
        this.anim.reorderModel(inds);
        this.mm.parts = (int[][])Arrays.copyOf(this.mm.parts, this.mm.n + data.length);
        this.mm.strs0 = Arrays.copyOf(this.mm.strs0, this.mm.n + data.length);
        i = 0;
        while (i < data.length) {
            this.mm.parts[this.mm.n + i] = data[i];
            int par = data[i][0];
            if (par <= -10) {
                data[i][0] = dst - par - 10;
            }
            this.mm.strs0[this.mm.n + i] = names[i];
            ++i;
        }
        this.mm.n += data.length;
        this.mm.reorder(move);
        this.mm.check(this.anim);
        this.anim.unSave("mamodel paste");
        this.page.callBack(new int[]{dst, dst + data.length - 1});
        return true;
    }

    @Override
    public boolean isCellEditable(int r, int c) {
        return this.lnk[c] != 0;
    }

    @Override
    public boolean reorder(int dst, int[] ori) {
        int[] inds = new int[this.mm.n];
        int[] move = new int[this.mm.n];
        int[] orid = new int[this.mm.n];
        int[] nArray = ori;
        int n = ori.length;
        int n2 = 0;
        while (n2 < n) {
            int val = nArray[n2];
            orid[val] = -1;
            ++n2;
        }
        int ind = 0;
        int fin = 0;
        int i = 0;
        while (i <= this.mm.n) {
            if (i == dst) {
                fin = ind;
                int[] nArray2 = ori;
                int n3 = ori.length;
                int n4 = 0;
                while (n4 < n3) {
                    int k;
                    move[ind] = k = nArray2[n4];
                    inds[k] = ind++;
                    ++n4;
                }
            }
            if (i != this.mm.n && orid[i] != -1) {
                move[ind] = i;
                inds[i] = ind++;
            }
            ++i;
        }
        this.anim.reorderModel(inds);
        this.mm.reorder(move);
        this.anim.unSave("mamodel reorder");
        this.page.callBack(new int[]{fin, fin + ori.length - 1});
        return true;
    }

    @Override
    public synchronized void setValueAt(Object val, int r, int c) {
        if (this.mm == null) {
            return;
        }
        if ((c = this.lnk[c]) == 13) {
            this.mm.strs0[r] = ((String)val).trim();
        } else {
            int v = (Integer)val;
            if (c == 1 && v < 0) {
                v = 0;
            }
            if (c == 2) {
                if (v < 0) {
                    v = 0;
                } else if (v >= this.anim.imgcut.n) {
                    v = this.anim.imgcut.n - 1;
                }
            }
            if (c == 1) {
                --c;
            }
            if (r >= this.mm.n) {
                return;
            }
            this.mm.parts[r][c] = v;
            this.mm.parts[0][0] = -1;
        }
        if (c == 0) {
            this.mm.check(this.anim);
        }
        this.anim.unSave("mamodel edit");
        this.page.callBack(null);
    }

    protected void setMaModel(AnimCE au) {
        if (this.cellEditor != null) {
            this.cellEditor.stopCellEditing();
        }
        this.anim = au;
        this.mm = au == null ? null : au.mamodel;
        this.revalidate();
        this.repaint();
    }
}
