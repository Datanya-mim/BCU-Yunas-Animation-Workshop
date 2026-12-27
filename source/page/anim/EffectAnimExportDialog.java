
package page.anim;

import common.util.anim.AnimD;
import common.util.anim.EAnimI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import page.JBTN;
import page.JCB;
import page.Page;

public class EffectAnimExportDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final AnimD<?, ?> source;
    private final String titleText;
    private final Runnable onClose;
    private final String[] stateNames;
    private final JComboBox<String> stateCombo = new JComboBox<String>();
    private final JTextField startField = new JTextField("0", 5);
    private final JTextField endField = new JTextField("0", 5);
    private final JTextField fpsField = new JTextField("30", 5);
    private final JTextField widthField = new JTextField("480", 5);
    private final JTextField heightField = new JTextField("360", 5);
    private final JTextField scaleField = new JTextField("100", 5);
    private final JCB autoFitCb = new JCB(0, "animlabgifautofit");
    private final JCB transparentCb = new JCB(0, "animlabgiftransparent");
    private final JBTN exportGif = new JBTN(0, "animlabgifexportbtn");
    private final JBTN exportPng = new JBTN(0, "animlabgifexportpng");
    private final JBTN closeBtn = new JBTN(0, "animlabgifcancel");
    private final JLabel info = new JLabel(" ");
    private final JLabel status = new JLabel(" ");
    private boolean settingState;

    public EffectAnimExportDialog(java.awt.Component host, AnimD<?, ?> anim, String title, Runnable onClose) {
        super(ownerOf(host), loc("animexporttitle", "匯出 PNG／GIF"), ModalityType.MODELESS);
        this.source = anim;
        this.titleText = title == null || title.trim().isEmpty() ? "effect" : title.trim();
        this.onClose = onClose;
        this.stateNames = buildStateNames(anim);
        this.buildUi();
        if (this.stateNames.length > 0) {
            this.settingState = true;
            this.stateCombo.setSelectedIndex(0);
            this.settingState = false;
            this.applyStateLength();
        }
        this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.setSize(980, 430);
        this.setMinimumSize(new Dimension(860, 380));
        this.setLocationRelativeTo(host);
        this.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                if (EffectAnimExportDialog.this.onClose != null) {
                    try { EffectAnimExportDialog.this.onClose.run(); } catch (Throwable th) {}
                }
            }
        });
    }

    private static Window ownerOf(java.awt.Component c) {
        try { if (c != null) return SwingUtilities.getWindowAncestor(c); } catch (Throwable th) {}
        return null;
    }

    private static String loc(String key, String fallback) {
        try {
            String s = Page.get(0, key);
            if (s != null && !s.isEmpty() && !key.equals(s)) return s;
        } catch (Throwable th) {}
        return fallback;
    }

    private static JLabel label(String key, String fallback) {
        JLabel l = new JLabel(loc(key, fallback));
        return l;
    }

    private static int parseInt(JTextField f, int def) {
        try { return Integer.parseInt(f.getText() == null ? "" : f.getText().trim()); }
        catch (Throwable th) { return def; }
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    private static String[] buildStateNames(AnimD<?, ?> anim) {
        if (anim == null) return new String[0];
        try {
            anim.check();
            Object[] types = anim.types();
            String[] names = null;
            try { names = anim.names(); } catch (Throwable th) {}
            int n = types == null ? 0 : types.length;
            if (n == 0) return new String[0];
            String[] out = new String[n];
            for (int i = 0; i < n; ++i) {
                String s = names != null && i < names.length ? names[i] : null;
                if (s == null || s.isEmpty())
                    s = types[i] == null ? ("state" + i) : String.valueOf(types[i]);
                out[i] = s;
            }
            return out;
        } catch (Throwable th) {
            return new String[0];
        }
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JLabel head = new JLabel(loc("animexporttitle", "匯出 PNG／GIF") + " — " + this.titleText);
        head.setFont(head.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        root.add(head, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        int row = 0;
        addRow(grid, c, row++, label("animlabgifstate", "State"), this.stateCombo,
                label("animlabgiffps", "FPS"), this.fpsField);
        addRow(grid, c, row++, label("animlabgifstart", "Start frame"), this.startField,
                label("animlabgifend", "End frame"), this.endField);
        addRow(grid, c, row++, label("animlabgifcanvasw", "Canvas width"), this.widthField,
                label("animlabgifcanvash", "Canvas height"), this.heightField);
        addRow(grid, c, row++, this.autoFitCb, null, label("animlabgifscale", "Character scale (%)"), this.scaleField);
        addRow(grid, c, row++, this.transparentCb, null, null, null);
        root.add(grid, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(8, 6));
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        btns.add(this.exportGif);
        btns.add(this.exportPng);
        btns.add(this.closeBtn);
        JPanel texts = new JPanel(new java.awt.GridLayout(2, 1));
        texts.add(this.info);
        texts.add(this.status);
        south.add(texts, BorderLayout.CENTER);
        south.add(btns, BorderLayout.EAST);
        root.add(south, BorderLayout.SOUTH);
        this.setContentPane(root);

        for (String sn : this.stateNames) this.stateCombo.addItem(sn);
        this.autoFitCb.setSelected(true);
        this.transparentCb.setSelected(true);
        this.autoFitCb.addActionListener(e -> this.syncScaleEnabled());
        this.syncScaleEnabled();
        this.stateCombo.addActionListener(e -> {
            if (!this.settingState) this.applyStateLength();
        });
        this.exportGif.addActionListener(e -> {
            try {
                this.status.setText(loc("animlabgifbusy", "Exporting..."));
                AnimGifExporter.Result r = this.exportGifNow();
                this.status.setText(loc("animlabgifdone", "GIF exported") + " (" + r.frames + "f, "
                        + r.width + "x" + r.height + ") → " + r.file.getAbsolutePath());
            } catch (Throwable th) {
                this.status.setText(loc("animlabgiffail", "GIF export failed") + ": " + th);
            }
        });
        this.exportPng.addActionListener(e -> {
            try {
                AnimGifExporter.Result r = this.exportPngNow();
                this.status.setText(loc("animlabgifpngdone", "PNG exported") + " → " + r.file.getAbsolutePath());
            } catch (Throwable th) {
                this.status.setText(loc("animlabgifpngfail", "PNG export failed") + ": " + th);
            }
        });
        this.closeBtn.addActionListener(e -> this.dispose());
    }

    private static void addRow(JPanel p, GridBagConstraints c, int row,
            java.awt.Component a, java.awt.Component b, java.awt.Component cc, java.awt.Component d) {
        c.gridy = row;
        if (a != null) { c.gridx = 0; c.weightx = 0.0; p.add(a, c); }
        if (b != null) { c.gridx = 1; c.weightx = 1.0; p.add(b, c); }
        if (cc != null) { c.gridx = 2; c.weightx = 0.0; p.add(cc, c); }
        if (d != null) { c.gridx = 3; c.weightx = 1.0; p.add(d, c); }
    }

    private void syncScaleEnabled() {
        this.scaleField.setEnabled(!this.autoFitCb.isSelected());
    }

    private void applyStateLength() {
        try {
            EAnimI e = this.entityFor(this.stateCombo.getSelectedIndex());
            int len = e == null ? 0 : Math.max(0, e.len());
            this.startField.setText("0");
            this.endField.setText(String.valueOf(Math.max(0, len - 1)));
            this.fpsField.setText("30");
            this.info.setText(loc("animlabgifinfo", "Current state") + ": " + this.titleText + " / "
                    + this.stateCombo.getSelectedItem() + " · " + len + " " + loc("animlabgifframesunit", "frames"));
        } catch (Throwable th) {
            this.info.setText(" ");
        }
    }

    private EAnimI entityFor(int stateIndex) {
        if (this.source == null) return null;
        try {
            Object[] types = this.source.types();
            if (types == null || types.length == 0) return null;
            int ti = clamp(stateIndex, 0, types.length - 1);
            return AnimGifExporter.createEffectEntity(this.source, ti);
        } catch (Throwable th) {
            return null;
        }
    }

    private String stateName(int si) {
        if (si >= 0 && si < this.stateNames.length) return this.stateNames[si];
        return "state" + Math.max(0, si);
    }

    private AnimGifExporter.Plan plan(EAnimI e, int w, int h, boolean autoFit, int pct) {
        return AnimGifExporter.planEntity(e, w, h, autoFit, pct);
    }

    public AnimGifExporter.Result exportGifNow() throws Exception {
        int si = this.stateCombo.getSelectedIndex();
        EAnimI e = this.entityFor(si);
        if (e == null) throw new IOException("effect animation state unavailable");
        int len = e.len();
        if (len <= 0) throw new IOException("effect animation has no frames");
        int start = clamp(parseInt(this.startField, 0), 0, len - 1);
        int end = clamp(parseInt(this.endField, len - 1), 0, len - 1);
        if (end < start) end = start;
        int fps = clamp(parseInt(this.fpsField, 30), 1, 60);
        int w = AnimGifExporter.clampCanvas(parseInt(this.widthField, 480), 480);
        int h = AnimGifExporter.clampCanvas(parseInt(this.heightField, 360), 360);
        int pct = clamp(parseInt(this.scaleField, 100), 10, 800);
        boolean autoFit = this.autoFitCb.isSelected();
        boolean transparent = this.transparentCb.isSelected();
        AnimGifExporter.Plan plan = this.plan(e, w, h, autoFit, pct);
        String state = stateName(si);
        String base = AnimGifExporter.safeName(this.titleText) + "_" + AnimGifExporter.safeName(state)
                + "_" + start + "-" + end;
        if (!plan.autoFit) base += "_z" + plan.scalePercent + "p";
        File dir = AnimGifExporter.outputDir();
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, base + ".gif");
        File tmp = new File(dir, base + ".gif.tmp");
        int frames = end - start + 1;
        int span = Math.max(0, end - start);
        try {
            AnimGifExporter.writeGif(e, start, span, frames, fps, plan, transparent, tmp);
            if (out.exists() && !out.delete()) throw new IOException("cannot replace " + out.getName());
            if (!tmp.renameTo(out)) throw new IOException("cannot finish " + out.getName());
        } catch (Exception ex) {
            try { if (tmp.exists()) tmp.delete(); } catch (Throwable th) {}
            throw ex;
        }
        return new AnimGifExporter.Result(out, frames, plan.width, plan.height, start, end, fps,
                out.length(), "GIF", plan.scalePercent, plan.autoFit);
    }

    public AnimGifExporter.Result exportPngNow() throws Exception {
        int si = this.stateCombo.getSelectedIndex();
        EAnimI e = this.entityFor(si);
        if (e == null) throw new IOException("effect animation state unavailable");
        int len = e.len();
        if (len <= 0) throw new IOException("effect animation has no frames");
        int fr = clamp(parseInt(this.startField, 0), 0, len - 1);
        int w = AnimGifExporter.clampCanvas(parseInt(this.widthField, 480), 480);
        int h = AnimGifExporter.clampCanvas(parseInt(this.heightField, 360), 360);
        int pct = clamp(parseInt(this.scaleField, 100), 10, 800);
        boolean autoFit = this.autoFitCb.isSelected();
        boolean transparent = this.transparentCb.isSelected();
        AnimGifExporter.Plan plan = this.plan(e, w, h, autoFit, pct);
        String state = stateName(si);
        String base = AnimGifExporter.safeName(this.titleText) + "_" + AnimGifExporter.safeName(state)
                + "_" + fr;
        if (!plan.autoFit) base += "_z" + plan.scalePercent + "p";
        File dir = AnimGifExporter.outputDir();
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, base + ".png");
        File tmp = new File(dir, base + ".png.tmp");
        try {
            AnimGifExporter.writePng(e, fr, plan, transparent, tmp);
            if (out.exists() && !out.delete()) throw new IOException("cannot replace " + out.getName());
            if (!tmp.renameTo(out)) throw new IOException("cannot finish " + out.getName());
        } catch (Exception ex) {
            try { if (tmp.exists()) tmp.delete(); } catch (Throwable th) {}
            throw ex;
        }
        return new AnimGifExporter.Result(out, 1, plan.width, plan.height, fr, fr, 0,
                out.length(), "PNG", plan.scalePercent, plan.autoFit);
    }

    public boolean isEffectExportDialog() { return true; }
}
