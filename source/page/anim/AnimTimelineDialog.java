/*
 * BCU University fork - multi-lane keyframe timeline window.
 *
 * Opened from MaAnimEditPage / AdvAnimEditPage. It is deliberately modeless: the editor keeps
 * running, the page timer syncs the playhead and animation structure, and every timeline edit is
 * committed through AnimCE.unSave so the normal undo / redo buttons work.
 */
package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.MaAnim;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import page.JBTN;
import page.Page;

public class AnimTimelineDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final String RANGE_HINT_FALLBACK = "Shift+drag the ruler to select a time range, or type start/end frames. "
            + "Extend/Shorten scales the keyframes in that range and moves later keys; loop repeat counts are kept.";

    private final AnimTimeline timeline;
    private final JLabel status = new JLabel(" ");
    private final JLabel frameLabel = new JLabel(" ");
    private final JTextField scaleField = new JTextField("75", 4);
    private final JTextField rangeStartField = new JTextField("", 5);
    private final JTextField rangeEndField = new JTextField("", 5);
    private final JTextField rangeMulField = new JTextField("2", 4);
    private final JTextField easeParam = new JTextField("0", 3);
    private final javax.swing.JComboBox<String> easeBox;
    private boolean rangeAuto = true;
    private boolean updatingRangeFields = false;

    private AnimCE anim;
    private MaAnim ma;
    private volatile float time;

    private JBTN button(String key, String fallback, Runnable action) {
        JBTN b = new JBTN(0, key);
        String t = Page.get(0, key);
        if (t == null || t.isEmpty() || t.equals(key))
            b.setText(fallback);
        b.setToolTipText(fallback);
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (Throwable th) {
                th.printStackTrace();
            }
            timeline.requestFocusInWindow();
        });
        return b;
    }

    private JBTN textButton(String text, String tip, Runnable action) {
        JBTN b = new JBTN(text);
        b.setToolTipText(tip);
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (Throwable th) {
                th.printStackTrace();
            }
            timeline.requestFocusInWindow();
        });
        return b;
    }

    private static String loc(String key, String fallback) {
        try {
            String t = Page.get(0, key);
            if (t != null && !t.isEmpty() && !t.equals(key))
                return t;
        } catch (Throwable th) {
        }
        return fallback;
    }

    private static String fmtMultiplier(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9)
            return String.valueOf((long)Math.rint(v));
        return String.valueOf(v);
    }

    private int[] parseRangeFields() {
        try {
            int s = Integer.parseInt(this.rangeStartField.getText().trim());
            int e = Integer.parseInt(this.rangeEndField.getText().trim());
            if (s < 0 || e <= s || e > this.timeline.getFrameMax())
                return null;
            return new int[]{s, e};
        } catch (Throwable t) {
            return null;
        }
    }

    private void setRangeFields(int start, int end) {
        this.updatingRangeFields = true;
        try {
            this.rangeStartField.setText(String.valueOf(start));
            this.rangeEndField.setText(String.valueOf(end));
        } finally {
            this.updatingRangeFields = false;
        }
        this.timeline.setRange(start, end);
    }

    /** keeps the fields in step with the keyframe selection while the range is still automatic */
    private void syncRangeFromSelection() {
        if (!this.rangeAuto)
            return;
        int[] r = this.timeline.selectionFrameRange();
        if (r != null && r[1] > r[0])
            this.setRangeFields(r[0], r[1]);
    }

    /** a Shift+drag on the ruler defines a manual range */
    private void syncRangeFieldsFromTimeline() {
        if (!this.timeline.hasRange())
            return;
        this.rangeAuto = false;
        this.setRangeFields(this.timeline.getRangeStart(), this.timeline.getRangeEnd());
    }

    private void rangeFieldsEdited() {
        if (this.updatingRangeFields)
            return;
        this.rangeAuto = false;
        int[] r = this.parseRangeFields();
        if (r == null)
            this.timeline.clearRange();
        else
            this.timeline.setRange(r[0], r[1]);
    }

    private void rangeFromSelection() {
        int[] r = this.timeline.selectionFrameRange();
        if (r == null) {
            this.status.setText(loc("tlrangebad",
                    "Select keyframes or enter a valid range (start < end, within the animation, at least 2 frames) and a multiplier above 1."));
            return;
        }
        this.rangeAuto = true;
        this.setRangeFields(r[0], r[1]);
    }

    /** applies the entered multiplier to the entered range; extend=true multiplies, false divides */
    private void applyRange(boolean extend) {
        int[] r = this.parseRangeFields();
        double mul;
        try {
            mul = Double.parseDouble(this.rangeMulField.getText().trim().replace(',', '.'));
        } catch (Throwable t) {
            mul = Double.NaN;
        }
        if (r == null || Double.isNaN(mul) || Double.isInfinite(mul) || mul <= 1.0
                || mul > AnimTimeTools.MAX_RANGE_FACTOR) {
            this.status.setText(loc("tlrangebad",
                    "Select keyframes or enter a valid range (start < end, within the animation, at least 2 frames) and a multiplier above 1."));
            return;
        }
        double factor = extend ? mul : 1.0 / mul;
        AnimTimeTools.RangeResult res = this.timeline.stretchRange(r[0], r[1], factor);
        if (res.ok()) {
            this.setRangeFields(res.newStart, res.newEnd);
            this.status.setText(loc("tlrangeok", "Range scaled") + " " + res.start + "\u2013" + res.end
                    + "f \u2192 " + res.newStart + "\u2013" + res.newEnd + "f (\u00d7" + fmtMultiplier(factor) + ")");
        } else if (res.status == AnimTimeTools.RangeResult.OVERLAP) {
            this.status.setText(loc("tlrangeoverlap",
                    "Shortening would overlap keyframes. Use a smaller multiplier or a wider range."));
        } else if (res.status == AnimTimeTools.RangeResult.NO_CHANGE) {
            this.status.setText(loc("tlrangeempty", "No keyframes are affected; nothing changed."));
        } else {
            this.status.setText(loc("tlrangebad",
                    "Select keyframes or enter a valid range (start < end, within the animation, at least 2 frames) and a multiplier above 1."));
        }
        this.syncFrame();
    }

    public AnimTimelineDialog(Page page, AnimCE anim, MaAnim ma, int len, float time,
            java.util.function.IntConsumer seek, Runnable refresh) {
        super(ownerOf(page), Page.get(0, "animtimeline"), java.awt.Dialog.ModalityType.MODELESS);
        this.anim = anim;
        this.ma = ma;
        this.timeline = new AnimTimeline(seek == null ? f -> {} : seek);
        this.timeline.setOnEdited(() -> {
            if (refresh != null) {
                try {
                    refresh.run();
                } catch (Throwable th) {
                }
            }
            this.syncFrame();
        });
        this.timeline.setStatusSink(s -> this.status.setText(s == null ? " " : s));
        this.timeline.setAnimation(anim, ma, len, time);
        this.timeline.setOnSelectionChanged(this::syncRangeFromSelection);
        this.timeline.setOnRangeChanged(this::syncRangeFieldsFromTimeline);
        this.easeBox = new javax.swing.JComboBox<String>(PartEditTable.EASES);
        this.easeBox.setPrototypeDisplayValue("0: Sinusoidal");
        this.buildUi();
        this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.setSize(1500, 780);
        this.setMinimumSize(new Dimension(900, 420));
        this.setLocationRelativeTo(page);
        this.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (refresh != null) {
                    try {
                        refresh.run();
                    } catch (Throwable th) {
                    }
                }
            }
        });
    }

    private static Window ownerOf(Page page) {
        try {
            if (page != null)
                return SwingUtilities.getWindowAncestor(page);
        } catch (Throwable t) {
        }
        return null;
    }

    /**
     * FlowLayout row whose preferred height follows the width it is actually given. A plain
     * FlowLayout only reports one row, so a long toolbar that wraps would overlap the row or
     * component below it (the extra buttons used to disappear under the timeline chrome).
     */
    private static final class WrapPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        WrapPanel() {
            super(new FlowLayout(FlowLayout.LEFT, 5, 4));
        }

        private Dimension wrapped() {
            java.awt.Container p = this.getParent();
            int avail = p != null ? p.getWidth() : 0;
            if (avail <= 0)
                avail = this.getWidth();
            if (avail <= 0)
                avail = 1480;
            return this.wrapped(avail);
        }

        private Dimension wrapped(int avail) {
            FlowLayout fl = (FlowLayout)this.getLayout();
            int hgap = fl.getHgap();
            int vgap = fl.getVgap();
            int rowW = 0, rowH = 0, maxW = 0, totalH = vgap;
            for (java.awt.Component c : this.getComponents()) {
                if (!c.isVisible())
                    continue;
                Dimension d = c.getPreferredSize();
                if (rowW > 0 && rowW + hgap + d.width > avail - 2 * hgap) {
                    maxW = Math.max(maxW, rowW);
                    totalH += rowH + vgap;
                    rowW = 0;
                    rowH = 0;
                }
                rowW += (rowW == 0 ? 0 : hgap) + d.width;
                rowH = Math.max(rowH, d.height);
            }
            maxW = Math.max(maxW, rowW);
            totalH += rowH + vgap;
            return new Dimension(Math.max(maxW + 2 * hgap, avail), totalH);
        }

        @Override
        public Dimension getPreferredSize() {
            return this.wrapped();
        }

        @Override
        public Dimension getMinimumSize() {
            return this.wrapped();
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, this.wrapped().height);
        }

        @Override
        public void setBounds(int x, int y, int w, int h) {
            int oldW = this.getWidth();
            super.setBounds(x, y, w, h);
            if (w != oldW) {
                if (this.getParent() != null)
                    this.getParent().revalidate();
            }
        }
    }

    /** vertical stack of {@link WrapPanel} rows whose height follows the current dialog width */
    private static final class ToolbarPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        ToolbarPanel() {
            this.setLayout(new javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS));
        }

        private int availWidth() {
            java.awt.Container p = this.getParent();
            if (p != null && p.getWidth() > 0)
                return p.getWidth();
            if (this.getWidth() > 0)
                return this.getWidth();
            return 1480;
        }

        @Override
        public Dimension getPreferredSize() {
            int avail = this.availWidth();
            int h = 0, w = 0;
            for (java.awt.Component c : this.getComponents()) {
                if (!c.isVisible())
                    continue;
                Dimension d = c instanceof WrapPanel ? ((WrapPanel)c).wrapped(avail) : c.getPreferredSize();
                h += d.height;
                w = Math.max(w, d.width);
            }
            return new Dimension(Math.max(w, avail), h);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, this.getPreferredSize().height);
        }
    }

    private void buildUi() {
        this.getContentPane().removeAll();
        JPanel bar = new WrapPanel();
        JPanel bar2 = new WrapPanel();
        JBTN zout = textButton("-", "zoom out", () -> this.timeline.zoomBy(1.25,
                this.timeline.getViewStart() + this.timeline.getViewLen() / 2.0));
        JBTN zin = textButton("+", "zoom in", () -> this.timeline.zoomBy(0.8,
                this.timeline.getViewStart() + this.timeline.getViewLen() / 2.0));
        bar.add(button("tlfit", "Fit", () -> this.timeline.fit()));
        bar.add(zout);
        bar.add(zin);
        bar.add(button("tlselectall", "Select all", () -> this.timeline.selectAll()));
        bar.add(textButton("-10f", "shift -10f", () -> this.timeline.retimeSelected(-10)));
        bar.add(textButton("-1f", "shift -1f", () -> this.timeline.retimeSelected(-1)));
        bar.add(textButton("+1f", "shift +1f", () -> this.timeline.retimeSelected(1)));
        bar.add(textButton("+10f", "shift +10f", () -> this.timeline.retimeSelected(10)));
        bar.add(button("tldelete", "Delete", () -> this.timeline.deleteSelected()));
        bar.add(button("tlcopy", "Copy", () -> this.timeline.copySelected()));
        bar.add(button("tlcut", "Cut", () -> this.timeline.cutSelected()));
        bar.add(button("tlpaste", "Paste", () -> this.timeline.pasteAtPlayhead(false)));
        bar.add(button("tlpastehere", "Paste here", () -> this.timeline.pasteAtPlayhead(true)));
        bar.add(button("tllane", "Copy lane", () -> this.timeline.copyCurrentLane()));
        bar.add(button("tlreverse", "Reverse", () -> this.timeline.reverseSelected()));
        bar2.add(new JLabel("scale%"));
        bar2.add(this.scaleField);
        bar2.add(button("tlscale", "Scale", () -> {
            int pct = 100;
            try {
                pct = Integer.parseInt(this.scaleField.getText().trim());
            } catch (Throwable t) {
            }
            this.timeline.scaleSelected(pct);
        }));
        bar2.add(new JLabel("ease"));
        bar2.add(this.easeBox);
        bar2.add(new JLabel("p"));
        bar2.add(this.easeParam);
        bar2.add(button("tlease", "Ease", () -> {
            int param = 0;
            try {
                param = Integer.parseInt(this.easeParam.getText().trim());
            } catch (Throwable t) {
            }
            this.timeline.setSelectedEasing(this.easeBox.getSelectedIndex(), param);
        }));
        bar2.add(this.frameLabel);
        bar2.add(button("tllint", "Lint", this::runLint));
        bar2.add(button("tlclose", "Close", this::dispose));

        JPanel rangeBar = new WrapPanel();
        String rangeHint = loc("tlrangehint", RANGE_HINT_FALLBACK);
        JLabel rangeLabel = new JLabel(loc("tlrange", "Range"));
        rangeLabel.setToolTipText(rangeHint);
        rangeBar.add(rangeLabel);
        this.rangeStartField.setToolTipText(rangeHint);
        this.rangeEndField.setToolTipText(rangeHint);
        this.rangeMulField.setToolTipText(rangeHint);
        rangeBar.add(this.rangeStartField);
        rangeBar.add(new JLabel("\u2013"));
        rangeBar.add(this.rangeEndField);
        JLabel mulLabel = new JLabel(loc("tlrangemul", "Multiplier"));
        mulLabel.setToolTipText(rangeHint);
        rangeBar.add(mulLabel);
        rangeBar.add(this.rangeMulField);
        JBTN extend = button("tlrangeextend", "Extend", () -> this.applyRange(true));
        JBTN shorten = button("tlrangeshrink", "Shorten", () -> this.applyRange(false));
        JBTN fromSel = button("tlrangefromsel", "From keys", this::rangeFromSelection);
        for (JBTN b : new JBTN[]{extend, shorten, fromSel})
            b.setToolTipText(rangeHint);
        rangeBar.add(extend);
        rangeBar.add(shorten);
        rangeBar.add(fromSel);
        DocumentListener rangeDoc = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                AnimTimelineDialog.this.rangeFieldsEdited();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                AnimTimelineDialog.this.rangeFieldsEdited();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                AnimTimelineDialog.this.rangeFieldsEdited();
            }
        };
        this.rangeStartField.getDocument().addDocumentListener(rangeDoc);
        this.rangeEndField.getDocument().addDocumentListener(rangeDoc);
        JPanel top = new ToolbarPanel();
        top.add(bar);
        top.add(bar2);
        top.add(rangeBar);
        this.add(top, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(this.timeline);
        scroll.getViewport().setBackground(this.timeline.getBackground());
        scroll.setBorder(null);
        this.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        JLabel hint = new JLabel(Page.get(0, "tlhint"));
        if (hint.getText() == null || hint.getText().isEmpty() || hint.getText().equals("tlhint"))
            hint.setText("Drag diamonds to retime \u00b7 Shift/Ctrl multi-select \u00b7 drag empty space to seek \u00b7 Ctrl+wheel zoom \u00b7 Shift+wheel pan \u00b7 Shift+drag ruler selects a range");
        bottom.add(hint, BorderLayout.WEST);
        bottom.add(this.status, BorderLayout.CENTER);
        this.add(bottom, BorderLayout.SOUTH);
    }

    /** called by the owning editor's timer (and after structural changes) */
    public void sync(AnimCE anim, MaAnim ma, int len, float time, int currentPart) {
        this.anim = anim;
        this.ma = ma;
        this.time = time;
        this.timeline.setCurrentPart(currentPart);
        this.timeline.setAnimation(anim, ma, len, time);
        if (this.timeline.getHeight() != this.timeline.getPreferredSize().height) {
            this.timeline.revalidate();
            this.revalidate();
        }
        this.syncFrame();
    }

    public void setMark(int frame) {
        this.timeline.setMark(frame);
    }

    public void setMarks(int[] frames) {
        this.timeline.setMarks(frames);
    }

    private void syncFrame() {
        try {
            this.frameLabel.setText("f=" + Math.round(this.time) + "/" + this.timeline.getLen()
                    + " sel=" + this.timeline.getSelectedCount());
        } catch (Throwable t) {
        }
    }

    public AnimTimeline getTimeline() {
        return this.timeline;
    }

    /** semantic check of the current animation; the report is clickable (jump to part/frame) */
    private void runLint() {
        java.util.List<AnimLint.Issue> issues = AnimLint.lint(this.anim, this.ma);
        this.status.setText(AnimLint.summary(issues));
        AnimLintDialog dlg = new AnimLintDialog(this, issues, it -> {
            this.timeline.focusPart(it.part);
            if (it.frame >= 0)
                this.timeline.seekTo(it.frame);
        });
        dlg.setVisible(true);
    }
}
