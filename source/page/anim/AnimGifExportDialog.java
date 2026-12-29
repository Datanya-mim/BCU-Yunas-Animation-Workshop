/*
 * BCU University fork - PNG / GIF export dialog for the Animation Lab preview and the animation
 * editors (copy-animation page, maanim editor, advanced animation editor).
 *
 * Offers one-click cycle presets for every state of the selected animation (e.g. WALK) plus a
 * custom frame range / output frame count / FPS / transparent-or-white / low-size mode, and a
 * single PNG frame (the start frame of the selected state) with the same transparent-or-white
 * choice. All output goes to <BCU>/user/gif_exports so no file chooser is required.
 */
package page.anim;

import common.util.anim.AnimU;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ImageIcon;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import page.JBTN;
import page.JCB;
import page.Page;

public class AnimGifExportDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final AnimationLabPage page;
    private final AnimCatalog.Entry entry;
    /** generalized animation source (entry.anim for the lab, the editor AnimCE for editor pages) */
    private final AnimU<?> source;
    private final String titleText;
    private final Runnable onClose;
    private final String[] states;
    private final int[] lengths;
    private final JComboBox<String> stateCombo = new JComboBox<String>();
    private final JComboBox<String> presetCombo = new JComboBox<String>();
    private final JTextField startField = new JTextField("0", 5);
    private final JTextField endField = new JTextField("0", 5);
    private final JTextField countField = new JTextField("0", 5);
    private final JTextField fpsField = new JTextField("30", 5);
    /* fork 1.4.9.7: custom canvas, auto-fit / manual character scale and export preview. */
    private final JTextField widthField = new JTextField("480", 5);
    private final JTextField heightField = new JTextField("360", 5);
    private final JCB autoFitCb = new JCB(0, "animlabgifautofit");
    private final JTextField scaleField = new JTextField("100", 5);
    private final JCB transparentCb = new JCB(0, "animlabgiftransparent");
    private final JCB lowCb = new JCB(0, "animlabgiflow");
    /** R173: all-states frame caps are optional and off by default. */
    private final JCB limitAllCb = new JCB();
    /** R174: optional attack states exported together by the one-click cycle button. */
    private final List<JCB> multiAtkChecks = new ArrayList<JCB>();
    private final List<Integer> multiAtkTypes = new ArrayList<Integer>();
    private JPanel multiAtkPanel;
    private final JLabel info = new JLabel(" ");
    private final JLabel status = new JLabel(" ");
    private final JLabel previewLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel previewInfo = new JLabel(" ", SwingConstants.CENTER);
    private BufferedImage previewImage;
    private final Timer previewTimer = new Timer(120, e -> this.updatePreviewNow());
    private final JBTN quickBtn = new JBTN(0, "animlabgifquick");
    private final JBTN allBtn = new JBTN(0, "animlabgifallstates");
    private final JBTN pngBtn = new JBTN(0, "animlabgifexportpng");
    private final JBTN exportBtn = new JBTN(0, "animlabgifexportbtn");
    private final JBTN closeBtn = new JBTN(0, "animlabgifcancel");
    private final JBTN helpBtn = new JBTN(0, "usage");
    private boolean updating;

    public AnimGifExportDialog(AnimationLabPage page, AnimCatalog.Entry entry, int initialType) {
        this(page, entry, entry == null ? null : entry.anim, entry == null ? "" : entry.title,
                initialType, null);
    }

    /**
     * Generic entry point for the copy-animation page and the animation editors. The title is used
     * for the PNG/GIF file name; initialType selects the default state (e.g. the editor's current
     * state, otherwise WALK/0). onClose runs when the dialog is closed so callers can clear their
     * saved reference.
     */
    public AnimGifExportDialog(java.awt.Component host, AnimU<?> anim, String title, int initialType,
            Runnable onClose) {
        this(host, null, anim, title, initialType, onClose);
    }

    private AnimGifExportDialog(java.awt.Component host, AnimCatalog.Entry entry, AnimU<?> anim,
            String title, int initialType, Runnable onClose) {
        super(ownerOf(host), loc("animexporttitle", "匯出 PNG／GIF"), ModalityType.MODELESS);
        this.page = host instanceof AnimationLabPage ? (AnimationLabPage) host : null;
        this.entry = entry;
        this.source = anim != null ? anim : (entry == null ? null : entry.anim);
        this.titleText = title == null || title.isEmpty()
                ? (entry == null || entry.title == null || entry.title.isEmpty() ? "anim" : entry.title)
                : title;
        this.onClose = onClose;
        this.states = this.source == null ? new String[0] : AnimGifExporter.stateNames(this.source);
        this.lengths = new int[this.states.length];
        for (int i = 0; i < this.lengths.length; ++i)
            this.lengths[i] = -1;
        this.buildUi();
        int initial = Math.max(0, Math.min(Math.max(0, this.states.length - 1), initialType));
        if (this.states.length > 0) {
            this.updating = true;
            this.stateCombo.setSelectedIndex(initial);
            this.presetCombo.setSelectedIndex(initial);
            this.updating = false;
            this.applyPreset(initial);
        }
        this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.previewTimer.setRepeats(false);
        AnimGifExporter.clearExportBoundsCache();
        this.setSize(1320, 700);
        this.setMinimumSize(new Dimension(1180, 620));
        this.setLocationRelativeTo(host);
        this.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                AnimGifExportDialog.this.closed();
            }
        });
        try {
            this.updatePreviewNow();
        } catch (Throwable th) {
        }
    }

    private void closed() {
        try {
            this.previewTimer.stop();
        } catch (Throwable th) {
        }
        if (this.onClose != null) {
            try {
                this.onClose.run();
            } catch (Throwable th) {
            }
        }
        if (this.page != null) {
            try {
                this.page.setGifDialog(null);
            } catch (Throwable th) {
            }
        }
    }

    /** The full instructions are available on demand instead of taking over the export dialog. */
    private void showHelp() {
        try {
            String[] ps = hintParagraphs(loc("animexporthint", "Export PNG / GIF"));
            JLabel body = new JLabel(hintHtml(ps, 0, ps.length, 600));
            body.setVerticalAlignment(SwingConstants.TOP);
            body.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            JScrollPane sp = new JScrollPane(body);
            sp.setPreferredSize(new Dimension(680, 300));
            sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            sp.getVerticalScrollBar().setUnitIncrement(16);
            JOptionPane.showMessageDialog(this, sp, loc("usage", "使用說明"),
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Throwable th) {
        }
    }

    private static Window ownerOf(java.awt.Component page) {
        try {
            if (page != null)
                return SwingUtilities.getWindowAncestor(page);
        } catch (Throwable th) {
        }
        return null;
    }

    private static String loc(String key, String fallback) {
        try {
            String s = Page.get(0, key);
            if (s != null && !s.isEmpty() && !key.equals(s))
                return s;
        } catch (Throwable th) {
        }
        return fallback;
    }

    private JLabel label(String key, String fallback) {
        JLabel l = new JLabel(loc(key, fallback));
        l.setVerticalAlignment(JLabel.CENTER);
        return l;
    }

    private JBTN button(String key, String fallback, Runnable action) {
        JBTN b = new JBTN(0, key);
        String t = Page.get(0, key);
        if (t == null || t.isEmpty() || t.equals(key))
            b.setText(fallback);
        b.setToolTipText(hintTooltip(loc("animexporthint", fallback)));
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (Throwable th) {
                th.printStackTrace();
                AnimGifExportDialog.this.showError(th);
            }
        });
        return b;
    }

    private static String htmlEscape(String s) {
        if (s == null)
            return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * i18n values store paragraphs as escaped newlines (a literal backslash + n) so properties
     * files can hold multi-line help. Swing's replace("\\n", "&lt;br&gt;") missed those and showed
     * "\\n" in the dialog. Normalise both real newlines and literal backslash-n, drop empty lines.
     */
    private static String[] hintParagraphs(String text) {
        String norm = text == null ? "" : text.replace("\\n", "\n")
                .replace("\r\n", "\n").replace('\r', '\n');
        String[] raw = norm.split("\n+");
        List<String> out = new ArrayList<String>();
        for (String r : raw) {
            String t = r.trim();
            if (!t.isEmpty())
                out.add(t);
        }
        return out.toArray(new String[0]);
    }

    /** bold + coloured leading label (up to a colon) so each help paragraph is easy to scan. */
    private static String formatHintParagraph(String p) {
        int idx = p.indexOf('：');
        int ascii = p.indexOf(':');
        if (idx < 0 || (ascii >= 0 && ascii < idx))
            idx = ascii;
        if (idx > 0 && idx <= 32) {
            String head = p.substring(0, idx).trim();
            String rest = p.substring(idx + 1).trim();
            if (!head.isEmpty() && head.length() <= 26)
                return "<font color='#1d4ed8'><b>" + htmlEscape(head) + "</b></font>　"
                        + htmlEscape(rest);
        }
        return htmlEscape(p);
    }

    /** one help column: literal "\\n" paragraphs become real breaks with highlighted headings. */
    private static String hintHtml(String[] ps, int from, int to, int width) {
        StringBuilder b = new StringBuilder();
        for (int i = from; i < to && i < ps.length; ++i) {
            if (b.length() > 0)
                b.append("<br><br>");
            b.append(formatHintParagraph(ps[i]));
        }
        // A fixed-width table wraps exactly at the requested width. Java 8's HTML body width
        // came out ~30% wider and forced a horizontal scrollbar in the help popup.
        return "<html><table width='" + width
                + "' border='0' cellspacing='0' cellpadding='0'><tr><td style='color:#1f2933'>" + b
                + "</td></tr></table></html>";
    }

    private static String hintTooltip(String text) {
        String[] ps = hintParagraphs(text);
        StringBuilder b = new StringBuilder();
        for (String p : ps) {
            if (b.length() > 0)
                b.append("<br><br>");
            b.append(formatHintParagraph(p));
        }
        return "<html><table width='560' border='0' cellspacing='0' cellpadding='0'><tr><td>" + b
                + "</td></tr></table></html>";
    }

    /** State indices of the primary attack plus extra attacks (ATK / ATK_2 .. ATK_10). */
    private static int[] attackStateIndices(AnimU<?> anim, int stateCount) {
        if (anim == null || stateCount <= 0)
            return new int[0];
        try {
            anim.check();
            anim.partial();
            AnimU.UType[] types = anim.types();
            if (types == null)
                return new int[0];
            int n = 0;
            for (int i = 0; i < types.length && i < stateCount; ++i)
                if (AnimU.isAtkType(types[i]))
                    ++n;
            int[] out = new int[n];
            int at = 0;
            for (int i = 0; i < types.length && i < stateCount; ++i)
                if (AnimU.isAtkType(types[i]))
                    out[at++] = i;
            return out;
        } catch (Throwable th) {
            return new int[0];
        }
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        this.getContentPane().add(root, BorderLayout.CENTER);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        int row = 0;

        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        form.add(this.label("animlabgifstate", "State"), c);
        c.gridx = 1;
        c.weightx = 1;
        c.gridwidth = 3;
        form.add(this.stateCombo, c);
        c.gridwidth = 1;
        ++row;

        for (int i = 0; i < this.states.length; ++i)
            this.stateCombo.addItem(this.states[i]);

        for (int i = 0; i < this.states.length; ++i)
            this.presetCombo.addItem(this.states[i] + "  ·  " + loc("animlabgifcycle", "一週期"));
        this.presetCombo.addItem(loc("animlabgifcustom", "自訂區間／幀數"));

        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        form.add(this.label("animlabgifpreset", "Preset"), c);
        c.gridx = 1;
        c.weightx = 1;
        c.gridwidth = 3;
        form.add(this.presetCombo, c);
        c.gridwidth = 1;
        ++row;

        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        form.add(this.label("animlabgifstart", "Start frame"), c);
        c.gridx = 1;
        c.weightx = 0.5;
        form.add(this.startField, c);
        c.gridx = 2;
        c.weightx = 0;
        form.add(this.label("animlabgifend", "End frame"), c);
        c.gridx = 3;
        c.weightx = 0.5;
        form.add(this.endField, c);
        ++row;

        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        form.add(this.label("animlabgifcount", "Frames (0=all)"), c);
        c.gridx = 1;
        c.weightx = 0.5;
        form.add(this.countField, c);
        c.gridx = 2;
        c.weightx = 0;
        form.add(this.label("animlabgiffps", "FPS"), c);
        c.gridx = 3;
        c.weightx = 0.5;
        form.add(this.fpsField, c);
        ++row;

        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        c.gridwidth = 4;
        JPanel opts = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        this.transparentCb.setSelected(true);
        opts.add(this.transparentCb);
        opts.add(this.lowCb);
        this.limitAllCb.setSelected(false);
        this.limitAllCb.setText(loc("animlabgifallstates", "All states GIF") + " ≤ "
                + AnimGifExporter.MAX_FRAMES + " / " + AnimGifExporter.MAX_ALL_STATES_FRAMES
                + " " + loc("animlabgifframesunit", "frames"));
        this.limitAllCb.setToolTipText(loc("animlabgifalltip", "All states GIF options"));
        opts.add(this.limitAllCb);
        form.add(opts, c);
        c.gridwidth = 1;
        ++row;

        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        form.add(this.label("animlabgifcanvasw", "Canvas width"), c);
        c.gridx = 1;
        c.weightx = 0.5;
        form.add(this.widthField, c);
        c.gridx = 2;
        c.weightx = 0;
        form.add(this.label("animlabgifcanvash", "Canvas height"), c);
        c.gridx = 3;
        c.weightx = 0.5;
        form.add(this.heightField, c);
        ++row;

        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        c.gridwidth = 2;
        this.autoFitCb.setSelected(true);
        this.autoFitCb.setToolTipText(loc("animlabgifautofittip",
                "Auto-fit: measure all frames of the state, scale and centre the character to fit inside the canvas "
                        + "(4% margin) so nothing is clipped. Off: use the manual character scale below."));
        form.add(this.autoFitCb, c);
        c.gridwidth = 1;
        c.gridx = 2;
        c.weightx = 0;
        form.add(this.label("animlabgifscale", "Character scale (%)"), c);
        c.gridx = 3;
        c.weightx = 0.5;
        this.scaleField.setEnabled(false);
        form.add(this.scaleField, c);
        ++row;

        /* R174: when the animation has several attacks, optionally export a chosen subset with
         * one click. No boxes checked keeps the original behaviour (current state only). */
        int[] atkStates = attackStateIndices(this.source, this.states.length);
        if (atkStates.length > 1) {
            c.gridy = row;
            c.gridx = 0;
            c.gridwidth = 1;
            c.weightx = 0;
            form.add(this.label("animlabgifmultiattack", "Multi-attack"), c);
            c.gridx = 1;
            c.gridwidth = 3;
            c.weightx = 1;
            JPanel multi = new JPanel(new GridLayout(0, 1, 0, 2));
            multi.setOpaque(false);
            JPanel line = null;
            for (int k = 0; k < atkStates.length; ++k) {
                if (k % 5 == 0) {
                    line = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
                    line.setOpaque(false);
                    multi.add(line);
                }
                final int stateIndex = atkStates[k];
                JCB cb = new JCB();
                cb.setText(this.states[stateIndex]);
                cb.setSelected(false);
                cb.setToolTipText(loc("animlabgifmultiattacktip",
                        "Check attacks to export with the one-click cycle button; none = current state"));
                this.multiAtkChecks.add(cb);
                this.multiAtkTypes.add(Integer.valueOf(stateIndex));
                line.add(cb);
            }
            this.multiAtkPanel = multi;
            form.add(multi, c);
            c.gridwidth = 1;
            ++row;
        }

        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 4;
        c.weightx = 1;
        this.info.setText(" ");
        form.add(this.info, c);
        c.gridwidth = 1;
        ++row;

        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 4;
        c.weightx = 1;
        this.status.setVerticalAlignment(JLabel.TOP);
        form.add(this.status, c);
        // keep the form rows at the top of the centre area; otherwise GridBagLayout centres
        // them vertically and a compact help block leaves a large awkward blank above them.
        JPanel formWrap = new JPanel(new BorderLayout());
        formWrap.setOpaque(false);
        formWrap.add(form, BorderLayout.NORTH);
        root.add(formWrap, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        buttons.add(this.helpBtn);
        buttons.add(this.quickBtn);
        buttons.add(this.allBtn);
        buttons.add(this.pngBtn);
        buttons.add(this.exportBtn);
        buttons.add(this.closeBtn);
        root.add(buttons, BorderLayout.SOUTH);
        JPanel previewPanel = new JPanel(new BorderLayout(6, 6));
        previewPanel.setBorder(BorderFactory.createTitledBorder(loc("animlabgifpreview", "Export preview")));
        previewPanel.setToolTipText(loc("animlabgifpreviewtip",
                "Preview of the current state / start frame with the chosen canvas size, character scale, auto-fit "
                        + "and transparent/white background. A checkerboard means transparent."));
        this.previewLabel.setPreferredSize(new Dimension(380, 285));
        this.previewLabel.setHorizontalAlignment(SwingConstants.CENTER);
        this.previewLabel.setVerticalAlignment(SwingConstants.CENTER);
        this.previewLabel.setToolTipText(previewPanel.getToolTipText());
        previewPanel.add(this.previewLabel, BorderLayout.CENTER);
        this.previewInfo.setVerticalAlignment(SwingConstants.TOP);
        this.previewInfo.setHorizontalAlignment(SwingConstants.CENTER);
        previewPanel.add(this.previewInfo, BorderLayout.SOUTH);
        root.add(previewPanel, BorderLayout.EAST);

        this.quickBtn.setText(loc("animlabgifquick", "一鍵一週期 GIF"));
        this.allBtn.setText(loc("animlabgifallstates", "全部狀態 GIF"));
        this.pngBtn.setText(loc("animlabgifexportpng", "匯出 PNG"));
        this.exportBtn.setText(loc("animlabgifexportbtn", "匯出 GIF"));
        this.closeBtn.setText(loc("animlabgifcancel", "取消"));
        this.helpBtn.setText(loc("usage", "使用說明"));
        this.helpBtn.setToolTipText(loc("usage", "使用說明"));
        this.quickBtn.setToolTipText(loc("animlabgifquicktip", "One-click: one seamless cycle of the selected state (detected period), transparent, 480x360, 30 fps"));
        this.allBtn.setToolTipText(loc("animlabgifalltip",
                "Export all states as one GIF (one seamless cycle per state). Optional frame cap: "
                        + AnimGifExporter.MAX_FRAMES + " per state / "
                        + AnimGifExporter.MAX_ALL_STATES_FRAMES + " total."));
        this.pngBtn.setToolTipText(loc("animlabgifexportpngtip",
                "匯出所選狀態的『起始幀』為單張 PNG：勾選『透明底』＝真透明背景（alpha 0），取消＝白底；檔名 動畫_狀態_幀.png"));
        this.exportBtn.setToolTipText(hintTooltip(loc("animexporthint", "Export GIF")));
        this.closeBtn.setToolTipText(loc("animlabgifcancel", "Close"));
        this.presetCombo.setToolTipText(loc("animlabgifpreset", "Preset"));
        this.countField.setToolTipText(loc("animlabgifcount", "Frames (0=all)"));
        this.startField.setToolTipText(loc("animlabgifstart", "Start frame / PNG frame"));
        this.endField.setToolTipText(loc("animlabgifend", "End frame"));
        this.transparentCb.setToolTipText(loc("animlabgiftransparent", "Transparent"));

        this.stateCombo.addActionListener(e -> {
            if (this.updating)
                return;
            if (this.presetCombo.getSelectedIndex() != this.states.length) {
                int i = this.stateCombo.getSelectedIndex();
                this.updating = true;
                this.presetCombo.setSelectedIndex(Math.max(0, Math.min(this.states.length - 1, i)));
                this.updating = false;
                this.applyPreset(i);
            } else {
                this.updateInfo();
            }
        });
        this.presetCombo.addActionListener(e -> {
            if (this.updating)
                return;
            int i = this.presetCombo.getSelectedIndex();
            if (i >= 0 && i < this.states.length) {
                this.updating = true;
                this.stateCombo.setSelectedIndex(i);
                this.updating = false;
                this.applyPreset(i);
            } else {
                this.updateInfo();
            }
        });
        DocumentListener previewDoc = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                AnimGifExportDialog.this.fieldEdited();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                AnimGifExportDialog.this.fieldEdited();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                AnimGifExportDialog.this.fieldEdited();
            }
        };
        this.widthField.getDocument().addDocumentListener(previewDoc);
        this.heightField.getDocument().addDocumentListener(previewDoc);
        this.startField.getDocument().addDocumentListener(previewDoc);
        this.scaleField.getDocument().addDocumentListener(previewDoc);
        this.transparentCb.addChangeListener(e -> this.previewSoon());
        this.lowCb.addChangeListener(e -> {
            if (this.updating)
                return;
            this.updating = true;
            try {
                if (this.lowCb.isSelected()) {
                    this.widthField.setText(String.valueOf(AnimGifExporter.LOW_WIDTH));
                    this.heightField.setText(String.valueOf(AnimGifExporter.LOW_HEIGHT));
                } else if (String.valueOf(AnimGifExporter.LOW_WIDTH).equals(this.widthField.getText().trim())
                        && String.valueOf(AnimGifExporter.LOW_HEIGHT).equals(this.heightField.getText().trim())) {
                    this.widthField.setText(String.valueOf(AnimGifExporter.DEFAULT_WIDTH));
                    this.heightField.setText(String.valueOf(AnimGifExporter.DEFAULT_HEIGHT));
                }
            } finally {
                this.updating = false;
            }
            this.refreshCanvasControls();
            this.previewSoon();
        });
        this.autoFitCb.addChangeListener(e -> {
            if (this.updating)
                return;
            this.refreshCanvasControls();
            this.previewSoon();
        });
        this.quickBtn.setLnr(e -> this.exportPresetCycle());
        this.allBtn.setLnr(e -> this.exportAllStates());
        this.pngBtn.setLnr(e -> this.exportPngFrame());
        this.exportBtn.setLnr(e -> this.exportCustom());
        this.closeBtn.setLnr(e -> this.dispose());
        this.helpBtn.setLnr(e -> this.showHelp());
        this.widthField.setToolTipText(loc("animlabgifcanvastip",
                "Canvas width and height in pixels (32..1920), applied to GIF and PNG. Checking low capacity sets "
                        + "320x240; uncheck it to use custom dimensions."));
        this.heightField.setToolTipText(this.widthField.getToolTipText());
        this.scaleField.setToolTipText(loc("animlabgifscaletip",
                "Manual character scale in percent (10..800) when auto-fit is off. Auto-fit shows its computed value here."));
        this.refreshCanvasControls();
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            this.updateInfo();
            this.updatePreviewNow();
            super.setVisible(true);
        } else {
            super.setVisible(false);
        }
    }

    private int lengthOf(int stateIndex) {
        if (stateIndex < 0 || stateIndex >= this.lengths.length)
            return 0;
        if (this.lengths[stateIndex] >= 0)
            return this.lengths[stateIndex];
        int n = 0;
        try {
            common.util.anim.EAnimI e = AnimGifExporter.createEntity(this.source, stateIndex);
            if (e != null)
                n = Math.max(0, e.len());
        } catch (Throwable th) {
        }
        this.lengths[stateIndex] = n;
        return n;
    }

    /** seamless cycle length of a state (falls back to its full length). */
    private int cycleLengthOf(int stateIndex) {
        int len = this.lengthOf(stateIndex);
        if (len <= 1)
            return len;
        try {
            int c = AnimGifExporter.cycleLength(this.source, stateIndex);
            if (c >= 1 && c <= len)
                return c;
        } catch (Throwable th) {
        }
        return len;
    }

    private void applyPreset(int stateIndex) {
        int len = this.lengthOf(stateIndex);
        if (len > 0) {
            int cycle = this.cycleLengthOf(stateIndex);
            if (cycle < 1 || cycle > len)
                cycle = len;
            this.startField.setText("0");
            this.endField.setText(String.valueOf(cycle - 1));
            this.countField.setText(String.valueOf(cycle));
            this.fpsField.setText(String.valueOf(AnimGifExporter.DEFAULT_FPS));
        }
        this.updateInfo();
    }

    private void updateInfo() {
        try {
            int si = this.stateCombo.getSelectedIndex();
            int len = this.lengthOf(si);
            int cycle = this.cycleLengthOf(si);
            String state = si >= 0 && si < this.states.length ? this.states[si] : "?";
            String line = loc("animlabgifinfo", "狀態") + " " + state + " · " + len + " "
                    + loc("animlabgifframesunit", "幀");
            if (cycle > 0 && cycle < len)
                line += " · " + loc("animlabgifseamless", "無縫循環") + " " + cycle + " "
                        + loc("animlabgifframesunit", "幀");
            this.info.setText(line + " · " + this.titleText);
            if (this.isVisible())
                this.previewSoon();
        } catch (Throwable th) {
        }
    }

    private void fieldEdited() {
        if (this.updating)
            return;
        this.previewSoon();
    }

    private void previewSoon() {
        if (!this.isVisible())
            return;
        this.previewTimer.restart();
    }

    private void refreshCanvasControls() {
        boolean low = this.lowCb.isSelected();
        this.widthField.setEnabled(!low);
        this.heightField.setEnabled(!low);
        this.scaleField.setEnabled(!this.autoFitCb.isSelected());
    }

    private int canvasWidth() {
        if (this.lowCb.isSelected())
            return AnimGifExporter.LOW_WIDTH;
        return AnimGifExporter.clampCanvas(this.parse(this.widthField, AnimGifExporter.DEFAULT_WIDTH),
                AnimGifExporter.DEFAULT_WIDTH);
    }

    private int canvasHeight() {
        if (this.lowCb.isSelected())
            return AnimGifExporter.LOW_HEIGHT;
        return AnimGifExporter.clampCanvas(this.parse(this.heightField, AnimGifExporter.DEFAULT_HEIGHT),
                AnimGifExporter.DEFAULT_HEIGHT);
    }

    private boolean autoFitSelected() {
        return this.autoFitCb.isSelected();
    }

    private int manualZoomPct() {
        return AnimGifExporter.clampManualZoomPct(this.parse(this.scaleField, 100));
    }

    /**
     * Renders the exact current export framing into the preview panel: selected state's start
     * frame, chosen canvas size, auto-fit / manual character scale and transparent / white
     * background. In auto-fit mode the character-scale field shows the computed percentage.
     */
    public void updatePreviewNow() {
        try {
            if (this.source == null || this.states.length == 0) {
                this.previewImage = null;
                this.previewLabel.setIcon(null);
                this.previewLabel.setText(loc("animlabgifnoframe", "沒有可匯出的動畫"));
                this.previewInfo.setText(" ");
                return;
            }
            int si = this.stateCombo.getSelectedIndex();
            int len = this.lengthOf(si);
            if (si < 0 || si >= this.states.length || len <= 0) {
                this.previewImage = null;
                this.previewLabel.setIcon(null);
                this.previewLabel.setText(loc("animlabgifnoframe", "沒有可匯出的動畫"));
                this.previewInfo.setText(" ");
                return;
            }
            int cw = this.canvasWidth();
            int ch = this.canvasHeight();
            boolean auto = this.autoFitSelected();
            int manual = this.manualZoomPct();
            AnimGifExporter.Plan plan = AnimGifExporter.plan(this.source, si, cw, ch, auto, manual);
            if (auto && !String.valueOf(plan.scalePercent).equals(this.scaleField.getText().trim())) {
                this.updating = true;
                try {
                    this.scaleField.setText(String.valueOf(plan.scalePercent));
                } finally {
                    this.updating = false;
                }
            }
            int frame = Math.max(0, Math.min(len - 1, this.parse(this.startField, 0)));
            int cycle = this.cycleLengthOf(si);
            float factor = Math.min(380.0f / (float)plan.width, 285.0f / (float)plan.height);
            if (!(factor > 0.0f))
                factor = 1.0f;
            BufferedImage argb = AnimGifExporter.renderPlanFrame(this.source, si, (float)frame, plan,
                    factor);
            boolean transparent = this.transparentCb.isSelected();
            this.previewImage = this.composePreview(argb, transparent);
            this.previewLabel.setText("");
            this.previewLabel.setIcon(new ImageIcon(this.previewImage));
            String line1 = plan.width + "×" + plan.height + "  ·  "
                    + loc("animlabgifscale", "角色縮放 (%)") + " " + plan.scalePercent + "%";
            String line2 = (auto ? loc("animlabgifautofit", "自動調整角色縮放") + "  ·  " : "")
                    + loc("animlabgifstart", "起始幀") + " " + frame;
            String line3 = (transparent ? loc("animlabgiftransparent", "透明底")
                    : loc("animexportwhite", "白底"));
            if (cycle > 0 && cycle < len)
                line3 += "  ·  " + loc("animlabgifseamless", "無縫循環") + " " + cycle + " "
                        + loc("animlabgifframesunit", "幀");
            this.previewInfo.setText("<html><center>"
                    + htmlEscape(line1) + "<br>" + htmlEscape(line2) + "<br>"
                    + htmlEscape(line3) + "</center></html>");
        } catch (Throwable th) {
            this.previewImage = null;
            this.previewLabel.setIcon(null);
            this.previewLabel.setText(" ");
            this.previewInfo.setText(" ");
        }
    }

    private BufferedImage composePreview(BufferedImage argb, boolean transparent) {
        int w = argb.getWidth();
        int h = argb.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            if (transparent) {
                int cell = 10;
                for (int y = 0; y < h; y += cell) {
                    for (int x = 0; x < w; x += cell) {
                        boolean odd = ((x / cell) + (y / cell)) % 2 != 0;
                        g.setColor(odd ? new Color(178, 186, 196) : new Color(232, 236, 240));
                        g.fillRect(x, y, Math.min(cell, w - x), Math.min(cell, h - y));
                    }
                }
            } else {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, w, h);
            }
            g.drawImage(argb, 0, 0, null);
            g.setColor(new Color(90, 90, 90));
            g.drawRect(0, 0, Math.max(1, w - 1), Math.max(1, h - 1));
        } finally {
            g.dispose();
        }
        return out;
    }

    private void exportPresetCycle() {
        try {
            List<AnimGifExporter.Result> rs = this.exportQuickCycleNow();
            if (rs.size() == 1)
                this.showSuccess(rs.get(0));
            else
                this.showMultiSuccess(rs);
        } catch (Throwable th) {
            this.showError(th);
        }
    }

    /**
     * Runs the one-click cycle export for the current dialog fields. With no multi-attack box
     * checked this exports the selected state only (the original behaviour). If one or more attack
     * states are checked, exactly those attacks are exported, one seamless-cycle GIF each.
     */
    public List<AnimGifExporter.Result> exportQuickCycleNow() throws Exception {
        if (this.source == null || this.states.length == 0)
            throw new IllegalStateException(loc("animlabgifnoframe", "沒有可匯出的動畫"));
        List<Integer> chosen = new ArrayList<Integer>();
        for (int i = 0; i < this.multiAtkChecks.size() && i < this.multiAtkTypes.size(); ++i)
            if (this.multiAtkChecks.get(i).isSelected())
                chosen.add(this.multiAtkTypes.get(i));
        int si = this.stateCombo.getSelectedIndex();
        if (chosen.isEmpty()) {
            if (si < 0 || si >= this.states.length)
                throw new IllegalStateException(loc("animlabgifnoframe", "沒有可匯出的動畫"));
            chosen.add(Integer.valueOf(si));
        }
        int cw = this.canvasWidth();
        int ch = this.canvasHeight();
        boolean auto = this.autoFitSelected();
        int zoom = this.manualZoomPct();
        boolean transparent = this.transparentCb.isSelected();
        List<AnimGifExporter.Result> out = new ArrayList<AnimGifExporter.Result>();
        for (int k = 0; k < chosen.size(); ++k) {
            int state = chosen.get(k).intValue();
            String busy = loc("animlabgifbusy", "匯出中…");
            if (chosen.size() > 1)
                busy += " (" + (k + 1) + "/" + chosen.size() + ")";
            this.status.setText(busy);
            this.status.paintImmediately(0, 0, this.status.getWidth(), this.status.getHeight());
            AnimGifExporter.Result r = this.entry != null
                    ? AnimGifExporter.exportCycle(this.entry, state, transparent, cw, ch, auto, zoom)
                    : AnimGifExporter.exportCycle(this.source, this.titleText, state, transparent, cw, ch,
                            auto, zoom);
            out.add(r);
        }
        return out;
    }

    /**
     * Exports ALL states in state-list order into one GIF: one seamless cycle per state, shared
     * all-state auto-fit plan, current canvas / manual zoom / FPS / transparent-or-white / low
     * settings. Progress is shown in the status label.
     */
    private void exportAllStates() {
        int si = this.stateCombo.getSelectedIndex();
        if (this.source == null || this.states.length == 0 || si < 0) {
            this.showError(new IllegalStateException(loc("animlabgifnoframe", "沒有可匯出的動畫")));
            return;
        }
        try {
            this.status.setText(loc("animlabgifbusy", "匯出中…"));
            this.status.paintImmediately(0, 0, this.status.getWidth(), this.status.getHeight());
            AnimGifExporter.Result r = this.exportAllStatesNow();
            this.showSuccess(r);
        } catch (Throwable th) {
            this.showError(th);
        }
    }

    /** test/direct hook for the all-states GIF export (same work as the 全部狀態 GIF button). */
    public AnimGifExporter.Result exportAllStatesNow() throws Exception {
        int si = this.stateCombo.getSelectedIndex();
        if (this.source == null || this.states.length == 0 || si < 0)
            throw new IllegalStateException(loc("animlabgifnoframe", "沒有可匯出的動畫"));
        int fps = parse(this.fpsField, AnimGifExporter.DEFAULT_FPS);
        int cw = this.canvasWidth();
        int ch = this.canvasHeight();
        boolean auto = this.autoFitSelected();
        int zoom = this.manualZoomPct();
        boolean transparent = this.transparentCb.isSelected();
        boolean limitFrames = this.limitAllCb.isSelected();
        if (this.entry != null)
            return AnimGifExporter.exportAllStates(this.entry, transparent, fps, cw, ch, auto, zoom,
                    limitFrames, pct -> this.allStatesProgress(pct));
        return AnimGifExporter.exportAllStates(this.source, this.titleText, transparent, fps, cw, ch,
                auto, zoom, limitFrames, pct -> this.allStatesProgress(pct));
    }

    private void allStatesProgress(int pct) {
        try {
            this.status.setText("<html>" + loc("animlabgifbusy", "匯出中…") + " " + pct + "%</html>");
            this.status.paintImmediately(0, 0, this.status.getWidth(), this.status.getHeight());
        } catch (Throwable th) {
        }
    }

    private void exportCustom() {
        try {
            int si = this.stateCombo.getSelectedIndex();
            int len = this.lengthOf(si);
            if (len <= 0) {
                this.showError(new IllegalStateException(loc("animlabgifnoframe", "沒有可匯出的動畫")));
                return;
            }
            int start = parse(this.startField, 0);
            int end = parse(this.endField, len - 1);
            int count = parse(this.countField, 0);
            int fps = parse(this.fpsField, AnimGifExporter.DEFAULT_FPS);
            int cw = this.canvasWidth();
            int ch = this.canvasHeight();
            boolean auto = this.autoFitSelected();
            int zoom = this.manualZoomPct();
            this.status.setText(loc("animlabgifbusy", "匯出中…"));
            this.status.paintImmediately(0, 0, this.status.getWidth(), this.status.getHeight());
            AnimGifExporter.Result r = this.entry != null
                    ? AnimGifExporter.export(this.entry, si, start, end, count, fps,
                            this.transparentCb.isSelected(), cw, ch, auto, zoom)
                    : AnimGifExporter.export(this.source, this.titleText, si, start, end, count, fps,
                            this.transparentCb.isSelected(), cw, ch, auto, zoom);
            this.showSuccess(r);
        } catch (Throwable th) {
            this.showError(th);
        }
    }

    /** runs the PNG export for the current dialog fields (selected state + start frame, clamped) */
    public AnimGifExporter.Result exportPngNow() throws Exception {
        int si = this.stateCombo.getSelectedIndex();
        if (this.source == null || si < 0 || si >= this.states.length)
            throw new IllegalStateException(loc("animlabgifnoframe", "沒有可匯出的動畫"));
        if (this.lengthOf(si) <= 0)
            throw new IllegalStateException(loc("animlabgifnoframe", "沒有可匯出的動畫"));
        int frame = parse(this.startField, 0);
        boolean transparent = this.transparentCb.isSelected();
        int cw = this.canvasWidth();
        int ch = this.canvasHeight();
        boolean auto = this.autoFitSelected();
        int zoom = this.manualZoomPct();
        try {
            if (this.entry != null)
                return AnimGifExporter.exportPng(this.entry, si, frame, transparent, cw, ch, auto, zoom);
            return AnimGifExporter.exportPng(this.source, this.titleText, si, frame, transparent,
                    cw, ch, auto, zoom);
        } catch (Exception ex) {
            throw ex;
        }
    }

    private void exportPngFrame() {
        this.status.setText(loc("animlabgifbusy", "匯出中…"));
        this.status.paintImmediately(0, 0, this.status.getWidth(), this.status.getHeight());
        try {
            AnimGifExporter.Result r = this.exportPngNow();
            this.showPngSuccess(r);
        } catch (Throwable th) {
            this.showPngError(th);
        }
    }

    private int parse(JTextField field, int fallback) {
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (Throwable th) {
            return fallback;
        }
    }

    private void showSuccess(AnimGifExporter.Result r) {
        String msg = loc("animlabgifdone", "GIF 已匯出") + "\n" + r.file.getAbsolutePath()
                + "\n" + r.width + "×" + r.height + " · " + r.frames + " "
                + loc("animlabgifframesunit", "幀") + " · " + r.fps + " fps · " + r.bytes + " bytes";
        this.status.setText("<html>" + msg.replace("\n", "<br>") + "</html>");
        JOptionPane.showMessageDialog(this, msg, loc("animlabgifdone", "GIF 已匯出"),
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showMultiSuccess(List<AnimGifExporter.Result> rs) {
        StringBuilder msg = new StringBuilder(loc("animlabgifdone", "GIF 已匯出"))
                .append(" (").append(rs.size()).append(")");
        for (AnimGifExporter.Result r : rs)
            msg.append("\n").append(r.file.getAbsolutePath());
        this.status.setText("<html>" + htmlEscape(msg.toString()).replace("\n", "<br>") + "</html>");
        JOptionPane.showMessageDialog(this, msg.toString(), loc("animlabgifdone", "GIF 已匯出"),
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showPngSuccess(AnimGifExporter.Result r) {
        String bg = this.transparentCb.isSelected()
                ? loc("animlabgiftransparent", "透明底")
                : loc("animexportwhite", "白底");
        String msg = loc("animlabgifpngdone", "PNG 已匯出") + "\n" + r.file.getAbsolutePath()
                + "\n" + r.width + "×" + r.height + " · " + r.start + " "
                + loc("animlabgifframesunit", "幀") + " · " + bg + " · " + r.bytes + " bytes";
        this.status.setText("<html>" + msg.replace("\n", "<br>") + "</html>");
        JOptionPane.showMessageDialog(this, msg, loc("animlabgifpngdone", "PNG 已匯出"),
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(Throwable th) {
        String msg = loc("animlabgiffail", "GIF 匯出失敗") + ": " + String.valueOf(th.getMessage());
        this.status.setText("<html>" + msg.replace("<", "&lt;") + "</html>");
        JOptionPane.showMessageDialog(this, msg, loc("animlabgiffail", "GIF 匯出失敗"),
                JOptionPane.ERROR_MESSAGE);
    }

    private void showPngError(Throwable th) {
        String msg = loc("animlabgifpngfail", "PNG 匯出失敗") + ": " + String.valueOf(th.getMessage());
        this.status.setText("<html>" + msg.replace("<", "&lt;") + "</html>");
        JOptionPane.showMessageDialog(this, msg, loc("animlabgifpngfail", "PNG 匯出失敗"),
                JOptionPane.ERROR_MESSAGE);
    }

    public JComboBox<String> stateComboForTest() {
        return this.stateCombo;
    }

    public JComboBox<String> presetComboForTest() {
        return this.presetCombo;
    }

    public JTextField startFieldForTest() {
        return this.startField;
    }

    public JTextField endFieldForTest() {
        return this.endField;
    }

    public JTextField countFieldForTest() {
        return this.countField;
    }

    public JTextField fpsFieldForTest() {
        return this.fpsField;
    }

    /** test hook: the new PNG button of the dialog */
    public JBTN pngButtonForTest() {
        return this.pngBtn;
    }

    public JBTN exportPngButtonForTest() {
        return this.pngBtn;
    }

    public JBTN quickButtonForTest() {
        return this.quickBtn;
    }

    public JBTN allStatesButtonForTest() {
        return this.allBtn;
    }

    public JBTN exportButtonForTest() {
        return this.exportBtn;
    }

    public JCB transparentCheckForTest() {
        return this.transparentCb;
    }

    public JCB lowCheckForTest() {
        return this.lowCb;
    }

    public JCB limitAllCheckForTest() {
        return this.limitAllCb;
    }

    public JBTN helpButtonForTest() {
        return this.helpBtn;
    }

    /** R174 test hooks: multi-attack checkboxes (empty when the animation has only one attack). */
    public List<JCB> multiAttackChecksForTest() {
        return this.multiAtkChecks;
    }

    public JPanel multiAttackPanelForTest() {
        return this.multiAtkPanel;
    }

    public List<Integer> multiAttackStateIndicesForTest() {
        return this.multiAtkTypes;
    }

    /** fork 1.4.9.7 export canvas / auto-fit / preview hooks */
    public JTextField widthFieldForTest() {
        return this.widthField;
    }

    public JTextField heightFieldForTest() {
        return this.heightField;
    }

    public JCB autoFitCheckForTest() {
        return this.autoFitCb;
    }

    public JTextField scaleFieldForTest() {
        return this.scaleField;
    }

    public JLabel previewLabelForTest() {
        return this.previewLabel;
    }

    public JLabel previewInfoForTest() {
        return this.previewInfo;
    }

    public BufferedImage previewImageForTest() {
        return this.previewImage;
    }

    public int canvasWidthForTest() {
        return this.canvasWidth();
    }

    public int canvasHeightForTest() {
        return this.canvasHeight();
    }
}
