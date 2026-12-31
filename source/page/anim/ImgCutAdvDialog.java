/*
 * R187 imgcut advanced tools.
 *
 * The "Advanced" subpage is a modeless dialog opened from the imgcut editor. It hosts the
 * auto-frame, dense repack, mamodel rebuild and keep-ID reframe operations, plus undo/redo for
 * the owning animation. All data changes go through ImgCutOps so the same logic is covered by
 * the regression tests without clicking buttons.
 */
package page.anim;

import common.util.anim.AnimCE;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import page.Page;

public class ImgCutAdvDialog
extends JDialog {
    private static final long serialVersionUID = 1L;
    private final ImgCutEditPage page;
    private final AnimCE anim;
    private final JTextField minW = new JTextField("1", 4);
    private final JTextField minH = new JTextField("1", 4);
    /* R188: ignore pixels whose alpha is lower than this threshold (0..255; 1 = old alpha > 0). */
    private final JTextField alpha = new JTextField("1", 4);
    private final JTextField gap = new JTextField("1", 4);
    private final JCheckBox trim = new JCheckBox();
    private final JComboBox<String> order = new JComboBox<String>(new String[]{"Y \u2192 X", "X \u2192 Y"});
    private final JButton auto = this.button("imgcutadv_auto", this::doAuto);
    private final JButton pack = this.button("imgcutadv_pack", this::doPack);
    private final JButton model = this.button("imgcutadv_model", this::doModel);
    private final JButton reframe = this.button("imgcutadv_reframe", this::doReframe);
    private final JButton undo = this.button("ed_undo", this::doUndo);
    private final JButton redo = this.button("ed_redo", this::doRedo);
    private final JButton close = this.button("batchclose", this::dispose);
    private final JLabel status = new JLabel(" ");

    /**
     * @param owner  owning imgcut editor (may be null in headless unit fixtures)
     * @param target animation the operations act on
     */
    public ImgCutAdvDialog(ImgCutEditPage owner, AnimCE target) {
        super(owner == null ? null : SwingUtilities.getWindowAncestor(owner),
                Page.get(0, "secadvanced"), ModalityType.MODELESS);
        this.page = owner;
        this.anim = target;
        this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.build();
        this.refreshState();
        this.setPreferredSize(new Dimension(760, 430));
        this.pack();
        this.setMinimumSize(new Dimension(700, 400));
        this.setLocationRelativeTo(owner);
    }

    private JButton button(String key, Runnable action) {
        JButton b = new JButton(Page.get(0, key));
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (Throwable t) {
                this.status.setText(String.valueOf(t));
            }
        });
        return b;
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        this.setContentPane(root);

        JTextArea hint = new JTextArea(Page.get(0, "imgcutadv_hint"));
        hint.setLineWrap(true);
        hint.setWrapStyleWord(true);
        hint.setEditable(false);
        hint.setFocusable(false);
        hint.setOpaque(false);
        hint.setBorder(BorderFactory.createEmptyBorder());
        /* R187: six rows leave enough height for the wrapped hint in every locale (Thai/German
           wrap to four lines at the default 760px width), so no instruction text is clipped. */
        hint.setRows(6);
        hint.setColumns(76);
        root.add(hint, BorderLayout.NORTH);

        JPanel params = new JPanel();
        params.setLayout(new BoxLayout(params, BoxLayout.Y_AXIS));
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row1.add(new JLabel(Page.get(0, "imgcutadv_min")));
        row1.add(this.minW);
        row1.add(new JLabel("\u00d7"));
        row1.add(this.minH);
        row1.add(new JLabel("   " + Page.get(0, "imgcutadv_gap")));
        row1.add(this.gap);
        params.add(row1);
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row2.add(new JLabel(Page.get(0, "imgcutadv_alpha")));
        row2.add(this.alpha);
        row2.add(new JLabel(Page.get(0, "imgcutadv_order")));
        row2.add(this.order);
        this.trim.setText(Page.get(0, "imgcutadv_trim"));
        this.trim.setOpaque(false);
        this.trim.setSelected(true);
        row2.add(this.trim);
        params.add(row2);

        JPanel actions = new JPanel(new GridLayout(2, 2, 8, 8));
        actions.add(this.auto);
        actions.add(this.pack);
        actions.add(this.model);
        actions.add(this.reframe);

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.add(params, BorderLayout.NORTH);
        center.add(actions, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(10, 10));
        this.status.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        south.add(this.status, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottom.add(this.undo);
        bottom.add(this.redo);
        bottom.add(this.close);
        south.add(bottom, BorderLayout.EAST);
        root.add(south, BorderLayout.SOUTH);
    }

    /** Refresh the enabled states from the current history of the target animation. */
    public void refreshState() {
        boolean ok = this.anim != null;
        boolean cuts = ok && this.anim.imgcut != null && this.anim.imgcut.n > 0;
        this.auto.setEnabled(ok && this.anim.imgcut != null);
        this.pack.setEnabled(cuts);
        this.model.setEnabled(cuts);
        this.reframe.setEnabled(cuts);
        this.undo.setEnabled(ok && this.anim.history.size() > 1);
        this.redo.setEnabled(ok && this.anim.canRedo());
    }

    private int selectedRow() {
        return this.page == null ? -1 : this.page.selectedCutRow();
    }

    private int orderIndex() {
        return this.order.getSelectedIndex() == ImgCutOps.ORDER_COL_MAJOR
                ? ImgCutOps.ORDER_COL_MAJOR : ImgCutOps.ORDER_ROW_MAJOR;
    }

    private static int intField(JTextField f, int def, int min, int max) {
        try {
            int v = Integer.parseInt(f.getText().trim());
            return Math.max(min, Math.min(max, v));
        } catch (Throwable t) {
            return def;
        }
    }

    private void afterOp(int selectRow, String text) {
        if (this.page != null)
            this.page.refreshAfterImgCutOp(selectRow);
        this.refreshState();
        this.status.setText(text);
    }

    private void doAuto() {
        if (this.anim == null || this.anim.imgcut == null)
            return;
        int n = ImgCutOps.autoFrame(this.anim,
                intField(this.minW, 1, 1, 8192),
                intField(this.minH, 1, 1, 8192),
                this.orderIndex(),
                intField(this.alpha, 1, 0, 255));
        this.afterOp(n > 0 ? 0 : this.selectedRow(), Page.get(0, "imgcutadv_auto") + ": " + n);
    }

    private void doPack() {
        if (this.anim == null || this.anim.imgcut == null)
            return;
        int sel = this.selectedRow();
        java.awt.image.BufferedImage cur = this.anim.getNum() == null ? null
                : (java.awt.image.BufferedImage)this.anim.getNum().bimg();
        int ow = cur == null ? 0 : cur.getWidth();
        int oh = cur == null ? 0 : cur.getHeight();
        int[] r = ImgCutOps.repack(this.anim, this.trim.isSelected(),
                intField(this.gap, 1, 0, 64));
        if (r == null) {
            this.afterOp(sel, Page.get(0, "imgcutadv_pack") + ": 0");
            return;
        }
        this.afterOp(sel, Page.get(0, "imgcutadv_pack") + ": " + ow + "\u00d7" + oh + " \u2192 "
                + r[0] + "\u00d7" + r[1] + " \u00b7 pivot " + r[2]);
    }

    private void doModel() {
        if (this.anim == null || this.anim.imgcut == null)
            return;
        int sel = this.selectedRow();
        int n = ImgCutOps.rebuildModel(this.anim);
        this.afterOp(sel, Page.get(0, "imgcutadv_model") + ": " + n);
    }

    private void doReframe() {
        if (this.anim == null || this.anim.imgcut == null)
            return;
        int sel = this.selectedRow();
        int[] r = ImgCutOps.reframeExisting(this.anim,
                intField(this.minW, 1, 1, 8192),
                intField(this.minH, 1, 1, 8192),
                this.orderIndex(),
                intField(this.alpha, 1, 0, 255));
        if (r == null) {
            this.afterOp(sel, Page.get(0, "imgcutadv_reframe") + ": 0");
            return;
        }
        this.afterOp(sel, Page.get(0, "imgcutadv_reframe") + ": " + r[0] + " \u00b7 pivot " + r[1]);
    }

    private void doUndo() {
        if (this.anim == null || this.anim.history.size() <= 1)
            return;
        this.anim.undo();
        this.afterOp(-1, Page.get(0, "ed_undo") + " \u2713");
    }

    private void doRedo() {
        if (this.anim == null || !this.anim.canRedo())
            return;
        this.anim.redo();
        this.afterOp(-1, Page.get(0, "ed_redo") + " \u2713");
    }

    public AnimCE targetForTest() {
        return this.anim;
    }

    public AnimCE targetAnim() {
        return this.anim;
    }

    public JButton autoButtonForTest() {
        return this.auto;
    }

    public JButton packButtonForTest() {
        return this.pack;
    }

    public JButton modelButtonForTest() {
        return this.model;
    }

    public JButton reframeButtonForTest() {
        return this.reframe;
    }

    public JButton undoButtonForTest() {
        return this.undo;
    }

    public JButton redoButtonForTest() {
        return this.redo;
    }

    public JButton closeButtonForTest() {
        return this.close;
    }

    public JTextField minWidthFieldForTest() {
        return this.minW;
    }

    public JTextField minHeightFieldForTest() {
        return this.minH;
    }

    public JTextField gapFieldForTest() {
        return this.gap;
    }

    public JTextField alphaFieldForTest() {
        return this.alpha;
    }

    public JCheckBox trimCheckForTest() {
        return this.trim;
    }

    public JComboBox<String> orderBoxForTest() {
        return this.order;
    }

    public JLabel statusLabelForTest() {
        return this.status;
    }

    public String statusForTest() {
        return this.status.getText();
    }
}
