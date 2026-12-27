
package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.awt.Component;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.EventObject;
import java.util.List;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.text.JTextComponent;
import page.Page;
import page.support.AnimTable;
import page.support.AnimTableTH;

public class MaAnimEditTable
extends AnimTable<Part> {
    private static final long serialVersionUID = 1L;
    private static final String[] strs = new String[]{"part id", "modification", "loop", "name"};
    public AnimCE anim;
    public MaAnim ma;
    private final Page page;

    protected MaAnimEditTable(Page p) {
        super(strs);
        this.page = p;
        this.selectionModel.setSelectionMode(2);
        this.setTransferHandler(new AnimTableTH<Part>(this, 2));
        this.installPreviewMenu();
    }

    private void installPreviewMenu() {
        final JPopupMenu menu = new JPopupMenu();
        menu.add(this.menuItem("pvhide", "Hide in preview", () -> {
            List<Integer> ids = this.selectedPartIds();
            AnimPreview.hide(ids);
            this.pageChanged();
        }));
        menu.add(this.menuItem("pvshow", "Show selected", () -> {
            List<Integer> ids = this.selectedPartIds();
            AnimPreview.show(ids);
            this.pageChanged();
        }));
        menu.addSeparator();
        menu.add(this.menuItem("pvsolo", "Solo selected", () -> {
            List<Integer> ids = this.selectedPartIds();
            AnimPreview.solo(ids);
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
        menu.add(this.menuItem("pvlock", "Lock selected (no preview drag)", () -> {
            AnimPreview.lock(this.selectedPartIds(), true);
            this.repaint();
        }));
        menu.add(this.menuItem("pvunlock", "Unlock selected", () -> {
            AnimPreview.lock(this.selectedPartIds(), false);
            this.repaint();
        }));
        this.setComponentPopupMenu(menu);
        this.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                MaAnimEditTable.this.selectPopupRow(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                MaAnimEditTable.this.selectPopupRow(e);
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

    private List<Integer> selectedPartIds() {
        List<Integer> ids = new ArrayList<Integer>();
        if (this.ma == null || this.ma.parts == null)
            return ids;
        for (int row : this.getSelectedRows()) {
            if (row >= 0 && row < this.ma.n && row < this.ma.parts.length && this.ma.parts[row] != null) {
                int id = this.ma.parts[row].ints[0];
                if (!ids.contains(Integer.valueOf(id)))
                    ids.add(Integer.valueOf(id));
            }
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
        if (e instanceof KeyEvent) {
            ((JTextComponent)editor).selectAll();
        }
        return result;
    }

    @Override
    public Class<?> getColumnClass(int c) {
        if (this.lnk[c] == 3) {
            return String.class;
        }
        return Integer.class;
    }

    @Override
    public String getColumnName(int c) {

        try {
            String key = new String[]{"animcol_partid", "animcol_mod", "animcol_loop", "animcol_name"}[this.lnk[c]];
            String loc = Page.get(0, key);
            if (loc != null && !loc.isEmpty() && !loc.equals(key))
                return loc;
        } catch (Throwable th) {
        }
        return strs[this.lnk[c]];
    }

    @Override
    public int getRowCount() {
        if (this.ma == null) {
            return 0;
        }
        return this.ma.n;
    }

    public Part[] getSelected() {
        int[] rows = this.getSelectedRows();
        Part[] ps = new Part[rows.length];
        int i = 0;
        while (i < rows.length) {
            ps[i] = this.ma.parts[rows[i]];
            ++i;
        }
        return ps;
    }

    @Override
    public Object getValueAt(int r, int c) {
        if (this.ma == null || r < 0 || c < 0 || r >= this.ma.n || c >= strs.length) {
            return null;
        }
        if (this.lnk[c] == 3) {
            return this.ma.parts[r].name;
        }
        return this.ma.parts[r].ints[this.lnk[c]];
    }

    public boolean insert(int dst, Part[] data, int[] rows) {
        ArrayList<Part> l = new ArrayList<Part>();
        Part[] partArray = this.ma.parts;
        int n = this.ma.parts.length;
        int n2 = 0;
        while (n2 < n) {
            Part p = partArray[n2];
            if (p != null) {
                l.add(p);
            }
            ++n2;
        }
        int i = 0;
        while (i < data.length) {
            data[i] = data[i].clone();
            l.add(i + dst, data[i]);
            data[i].check(this.anim);
            ++i;
        }
        this.ma.parts = l.toArray(new Part[0]);
        this.ma.n = this.ma.parts.length;
        this.anim.unSave("maanim paste part");
        int[] nArray = new int[3];
        nArray[1] = dst;
        nArray[2] = dst + data.length - 1;
        this.page.callBack(nArray);
        return true;
    }

    @Override
    public boolean isCellEditable(int r, int c) {
        return true;
    }

    @Override
    public boolean reorder(int dst, int[] ori) {
        ArrayList<Part> l = new ArrayList<Part>();
        ArrayList<Part> ab = new ArrayList<Part>();
        int[] nArray = ori;
        int n = ori.length;
        int n2 = 0;
        while (n2 < n) {
            int row = nArray[n2];
            ab.add(this.ma.parts[row]);
            this.ma.parts[row] = null;
            ++n2;
        }
        int i = 0;
        while (i < dst) {
            if (this.ma.parts[i] != null) {
                l.add(this.ma.parts[i]);
            }
            ++i;
        }
        int ind = l.size();
        l.addAll(ab);
        int i2 = dst;
        while (i2 < this.ma.n) {
            if (this.ma.parts[i2] != null) {
                l.add(this.ma.parts[i2]);
            }
            ++i2;
        }
        this.ma.parts = l.toArray(new Part[0]);
        this.anim.unSave("maanim reorder part");
        int[] nArray2 = new int[3];
        nArray2[1] = ind;
        nArray2[2] = ind + ori.length - 1;
        this.page.callBack(nArray2);
        return true;
    }

    @Override
    public synchronized void setValueAt(Object val, int r, int c) {
        if (this.ma == null) {
            return;
        }
        if ((c = this.lnk[c]) == 3) {
            this.ma.parts[r].name = ((String)val).trim();
            this.anim.unSave("maanim edit name");
            return;
        }
        int v = (Integer)val;
        if (c == 0) {
            if (v < 0) {
                v = 0;
            } else if (v >= this.anim.mamodel.n) {
                v = this.anim.mamodel.n - 1;
            }
        }
        if (c == 1 && (v < 0 || v > 14) && v != 50 && v != 52 && v != 53) {
            v = 5;
        }
        if (c == 2 && (v < -1 || v == 0)) {
            v = -1;
        }
        this.ma.parts[r].ints[c] = v;
        if (this.ma.parts[r].ints[0] == 0 && this.ma.parts[r].ints[1] <= 1) {
            this.ma.parts[r].ints[1] = 2;
        }
        this.ma.parts[r].validate();
        this.ma.validate();
        this.anim.unSave("maanim edit part");
        this.page.callBack(null);
    }

    protected void setAnim(AnimCE au, MaAnim maa) {
        if (this.cellEditor != null) {
            this.cellEditor.stopCellEditing();
        }
        this.anim = au;
        this.ma = maa;
        this.revalidate();
        this.repaint();
    }
}
