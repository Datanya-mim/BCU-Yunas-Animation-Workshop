
package page.anim;

import common.CommonStatic;
import common.util.anim.AnimCE;
import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.awt.Component;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.EventObject;
import javax.swing.text.JTextComponent;
import page.MainLocale;
import page.Page;
import page.support.AnimTable;
import page.support.AnimTableTH;

class PartEditTable
extends AnimTable<int[]> {
    private static final long serialVersionUID = 1L;
    private static final String[] strs = new String[]{"frame", "value", "easing", "In/Out"};
    private static final String[] EASE_DEF = new String[]{"None", "Instant", "Exponential", "Polynomial", "Sinusoidal"};
    protected static String[] EASES = new String[]{"0: None", "1: Instant", "2: Exponential", "3: Polynomial", "4: Sinusoidal"};

    protected static void refreshEases() {
        String[] out = new String[EASE_DEF.length];
        int i = 0;
        while (i < EASE_DEF.length) {
            String k = MainLocale.getLoc(0, "maaea" + i);
            if (k == null || ("maaea" + i).equals(k)) {
                k = EASE_DEF[i];
            }
            out[i] = i + ": " + k;
            ++i;
        }
        EASES = out;
    }
    protected AnimCE anim;
    protected MaAnim ma;
    protected Part part;
    private final Page page;
    private volatile int playhead = -1;

    public void setPlayhead(int frame) {
        this.playhead = frame;
    }

    private void refreshTable() {
        this.tableChanged(new javax.swing.event.TableModelEvent(this));
        this.repaint();
    }

    private int partIndex() {
        if (this.ma == null || this.part == null || this.ma.parts == null)
            return -1;
        for (int i = 0; i < this.ma.n; ++i)
            if (this.ma.parts[i] == this.part)
                return i;
        return -1;
    }

    private boolean copySelected() {
        int[] rows = this.getSelectedRows();
        int pi = this.partIndex();
        if (pi < 0 || rows.length == 0)
            return false;
        java.util.Map<Integer, int[]> map = new java.util.LinkedHashMap<Integer, int[]>();
        map.put(pi, rows);
        return AnimKeyClipboard.copy(this.ma, map);
    }

    private void pasteSelected() {
        if (this.part == null || this.ma == null || AnimKeyClipboard.isEmpty()) {
            return;
        }
        int pi = this.partIndex();
        if (pi < 0)
            return;
        int start = this.playhead;
        if (start < 0) {
            int row = this.getSelectedRow();
            start = row >= 0 && row < this.part.n ? this.part.moves[row][0] - this.part.off : 0;
        }
        int n = AnimKeyClipboard.pasteToPart(this.ma, pi, Math.max(0, start), this.anim);
        if (n <= 0)
            return;
        this.ma.validate();
        if (this.anim != null) {
            this.anim.unSave("maanim paste keyframes");
        }
        this.clearSelection();
        this.refreshTable();
        this.page.callBack(null);
    }

    private void cutSelected() {
        if (this.copySelected()) {
            int[] rows = this.getSelectedRows();
            if (rows.length == 0 || this.part == null)
                return;
            boolean[] del = new boolean[this.part.n];
            for (int r : rows)
                if (r >= 0 && r < this.part.n)
                    del[r] = true;
            java.util.List<int[]> keep = new java.util.ArrayList<int[]>();
            for (int r = 0; r < this.part.n; ++r)
                if (!del[r])
                    keep.add(this.part.moves[r]);
            this.part.moves = keep.toArray(new int[0][]);
            this.part.n = this.part.moves.length;
            this.part.validate();
            this.ma.validate();
            if (this.anim != null)
                this.anim.unSave("maanim cut keyframes");
            this.clearSelection();
            this.refreshTable();
            this.page.callBack(null);
        }
    }

    private void deleteSelectedRows() {
        int[] rows = this.getSelectedRows();
        if (rows.length == 0 || this.part == null)
            return;
        boolean[] del = new boolean[this.part.n];
        for (int r : rows)
            if (r >= 0 && r < this.part.n)
                del[r] = true;
        java.util.List<int[]> keep = new java.util.ArrayList<int[]>();
        for (int r = 0; r < this.part.n; ++r)
            if (!del[r])
                keep.add(this.part.moves[r]);
        this.part.moves = keep.toArray(new int[0][]);
        this.part.n = this.part.moves.length;
        this.part.validate();
        this.ma.validate();
        if (this.anim != null)
            this.anim.unSave("maanim delete keyframes");
        this.clearSelection();
        this.refreshTable();
        this.page.callBack(null);
    }

    private void backspacePressed() {
        if (AnimProductionMode.backspaceDeletesRow()) {
            this.deleteSelectedRows();
            return;
        }
        this.clearLeadSelectedCell();
    }

    private void clearLeadSelectedCell() {
        if (this.part == null || this.part.moves == null || this.getRowCount() <= 0) {
            return;
        }
        if (this.getSelectedRow() < 0) {

            return;
        }
        if (this.isEditing()) {
            if (this.getEditorComponent() instanceof JTextComponent) {

                return;
            }

            if (this.cellEditor != null) {
                this.cellEditor.cancelCellEditing();
            }
            if (this.isEditing()) {
                this.removeEditor();
            }
        }
        int row = this.getSelectionModel().getLeadSelectionIndex();
        if (row < 0 || row >= this.getRowCount()) {
            row = this.getSelectedRow();
        }
        int col = this.getColumnModel().getSelectionModel().getLeadSelectionIndex();
        if (col < 0 || col >= this.getColumnCount()) {
            col = this.getSelectedColumn();
        }
        if (col < 0) {

            col = 0;
        }
        if (row < 0 || row >= this.getRowCount() || col < 0 || col >= this.getColumnCount()) {
            return;
        }
        if (!this.editCellAt(row, col)) {
            return;
        }
        Component editor = this.getEditorComponent();
        if (editor instanceof JTextComponent) {
            JTextComponent tc = (JTextComponent)editor;
            tc.requestFocusInWindow();
            tc.selectAll();
            tc.replaceSelection("");
            tc.setCaretPosition(0);
        } else if (editor instanceof javax.swing.JComboBox) {
            javax.swing.JComboBox<?> combo = (javax.swing.JComboBox<?>)editor;
            if (combo.getItemCount() > 0) {

                combo.setSelectedIndex(0);
            }
            combo.requestFocusInWindow();
        }
    }

    protected PartEditTable(Page p) {
        super(strs);
        refreshEases();
        this.page = p;
        this.selectionModel.setSelectionMode(2);
        this.setTransferHandler(new AnimTableTH<int[]>(this, 3));
        this.getColumnModel().getColumn(2).setCellRenderer((table, value, isSelected, hasFocus, row, column) -> {
            javax.swing.JComboBox<String> e = new javax.swing.JComboBox<String>(PartEditTable.EASES);
            int idx = 0;
            if (this.part != null && row >= 0 && row < this.part.moves.length) {
                int v = this.part.moves[row][2];
                if (v >= 0 && v < PartEditTable.EASES.length) {
                    idx = v;
                }
            }
            e.setSelectedIndex(idx);
            e.setOpaque(true);
            return e;
        });
        javax.swing.InputMap im = this.getInputMap(javax.swing.JComponent.WHEN_FOCUSED);
        javax.swing.ActionMap am = this.getActionMap();
        im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_C, java.awt.event.InputEvent.CTRL_DOWN_MASK), "copyKeys");
        im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_X, java.awt.event.InputEvent.CTRL_DOWN_MASK), "cutKeys");
        im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_V, java.awt.event.InputEvent.CTRL_DOWN_MASK), "pasteKeys");
        im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_DELETE, 0), "deleteKeys");

        im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_BACK_SPACE, 0), "backspaceKeys");
        am.put("copyKeys", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                PartEditTable.this.copySelected();
            }
        });
        am.put("pasteKeys", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                PartEditTable.this.pasteSelected();
            }
        });
        am.put("cutKeys", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                PartEditTable.this.cutSelected();
            }
        });
        am.put("deleteKeys", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                PartEditTable.this.deleteSelectedRows();
            }
        });
        am.put("backspaceKeys", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                PartEditTable.this.backspacePressed();
            }
        });
        this.getColumnModel().getColumn(2).setCellEditor(new javax.swing.DefaultCellEditor(new javax.swing.JComboBox<String>(PartEditTable.EASES)));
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
        if (c >= 0 && c < this.lnk.length && this.lnk[c] == 2) {
            return String.class;
        }
        return Integer.class;
    }

    @Override
    public String getColumnName(int c) {

        try {
            String key = new String[]{"animcol_frame", "animcol_value", "animcol_easing", "animcol_inout"}[this.lnk[c]];
            String loc = Page.get(0, key);
            if (loc != null && !loc.isEmpty() && !loc.equals(key))
                return loc;
        } catch (Throwable th) {
        }
        return strs[this.lnk[c]];
    }

    @Override
    public int getRowCount() {
        if (this.part == null) {
            return 0;
        }
        return this.part.n;
    }

    public int[][] getSelected() {
        int[] rows = this.getSelectedRows();
        int[][] ps = new int[rows.length][];
        int i = 0;
        while (i < rows.length) {
            ps[i] = (int[])this.part.moves[rows[i]].clone();
            ++i;
        }
        return ps;
    }

    @Override
    public Object getValueAt(int r, int c) {
        if (this.part == null || r < 0 || c < 0 || r >= this.part.n || c >= strs.length) {
            return null;
        }
        if (this.lnk[c] == 0) {
            return this.part.moves[r][0] - this.part.off;
        }
        if (this.lnk[c] == 2) {
            int v = this.part.moves[r][2];
            if (v < 0 || v >= PartEditTable.EASES.length) {
                v = 0;
            }
            return PartEditTable.EASES[v];
        }
        return this.part.moves[r][this.lnk[c]];
    }

    public boolean insert(int dst, int[][] data, int[] rows) {
        ArrayList<int[]> l = new ArrayList<int[]>();
        int[][] nArray = this.part.moves;
        int n = this.part.moves.length;
        int n2 = 0;
        while (n2 < n) {
            int[] p = nArray[n2];
            if (p != null) {
                l.add(p);
            }
            ++n2;
        }
        int i = 0;
        while (i < data.length) {
            l.add(i + dst, data[i]);
            ++i;
        }
        this.part.moves = (int[][])l.toArray(new int[0][]);
        this.part.n = this.part.moves.length;
        this.part.validate();
        this.part.check(this.anim);
        this.anim.unSave("maanim paste line");
        this.page.callBack(new int[]{1, dst, dst + data.length - 1});
        return true;
    }

    @Override
    public boolean isCellEditable(int r, int c) {
        return true;
    }

    @Override
    public boolean reorder(int dst, int[] ori) {
        ArrayList<Object> l = new ArrayList<Object>();
        ArrayList<int[]> ab = new ArrayList<int[]>();
        int[] nArray = ori;
        int n = ori.length;
        int n2 = 0;
        while (n2 < n) {
            int row = nArray[n2];
            ab.add(this.part.moves[row]);
            this.part.moves[row] = null;
            ++n2;
        }
        int i = 0;
        while (i < dst) {
            if (this.part.moves[i] != null) {
                l.add(this.part.moves[i]);
            }
            ++i;
        }
        int ind = l.size();
        l.addAll(ab);
        int i2 = dst;
        while (i2 < this.part.n) {
            if (this.part.moves[i2] != null) {
                l.add(this.part.moves[i2]);
            }
            ++i2;
        }
        this.part.moves = (int[][])l.toArray(new int[0][]);
        this.part.validate();
        this.part.check(this.anim);
        this.anim.unSave("maanim reorder line");
        this.page.callBack(new int[]{1, ind, ind + ori.length - 1});
        return true;
    }

    @Override
    public synchronized void setValueAt(Object val, int r, int c) {
        if (this.part == null || r >= this.part.n) {
            return;
        }
        c = this.lnk[c];
        int v;
        if (val instanceof Integer) {
            v = (Integer)val;
        } else if (val == null) {

            v = 0;
        } else {
            String s = String.valueOf(val);
            v = s.isEmpty() ? 0 : s.charAt(0) - 48;
        }
        int m = this.part.ints[1];
        if (c == 2 && (v < 0 || v > PartEditTable.EASES.length - 1)) {
            v = 0;
        }
        if (c == 1) {
            if ((m < 3 || m > 11) && v < 0) {
                v = 0;
            }
            if (m == 0) {
                if (v >= this.anim.mamodel.n) {
                    v = this.anim.mamodel.n - 1;
                }
                if (v == this.part.ints[0]) {
                    v = -1;
                }
            }
            if (m == 2 && v >= this.anim.imgcut.n) {
                v = this.anim.imgcut.n - 1;
            }
            if (m == 12 && v > this.anim.mamodel.ints[2]) {
                v = this.anim.mamodel.ints[2];
            }
        }
        if (c == 0) {
            v += this.part.off;
        }
        this.part.moves[r][c] = v;
        this.part.validate();
        this.ma.validate();
        this.anim.unSave("maanim edit line");
        this.page.callBack(null);
    }

    protected void setAnim(AnimCE au, MaAnim maa, Part p) {
        if (this.cellEditor != null) {
            this.cellEditor.stopCellEditing();
        }
        this.anim = au;
        this.ma = maa;
        this.part = p;
        this.revalidate();
        this.repaint();
    }
}
