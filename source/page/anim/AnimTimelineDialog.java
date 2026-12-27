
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
import page.JBTN;
import page.Page;

public class AnimTimelineDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final AnimTimeline timeline;
    private final JLabel status = new JLabel(" ");
    private final JLabel frameLabel = new JLabel(" ");
    private final JTextField scaleField = new JTextField("75", 4);
    private final JTextField easeParam = new JTextField("0", 3);
    private final javax.swing.JComboBox<String> easeBox;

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

    private void buildUi() {
        this.getContentPane().removeAll();
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 4));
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
        bar.add(new JLabel("scale%"));
        bar.add(this.scaleField);
        bar.add(button("tlscale", "Scale", () -> {
            int pct = 100;
            try {
                pct = Integer.parseInt(this.scaleField.getText().trim());
            } catch (Throwable t) {
            }
            this.timeline.scaleSelected(pct);
        }));
        bar.add(new JLabel("ease"));
        bar.add(this.easeBox);
        bar.add(new JLabel("p"));
        bar.add(this.easeParam);
        bar.add(button("tlease", "Ease", () -> {
            int param = 0;
            try {
                param = Integer.parseInt(this.easeParam.getText().trim());
            } catch (Throwable t) {
            }
            this.timeline.setSelectedEasing(this.easeBox.getSelectedIndex(), param);
        }));
        bar.add(this.frameLabel);
        bar.add(button("tllint", "Lint", this::runLint));
        bar.add(button("tlclose", "Close", this::dispose));
        this.add(bar, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(this.timeline);
        scroll.getViewport().setBackground(this.timeline.getBackground());
        scroll.setBorder(null);
        this.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        JLabel hint = new JLabel(Page.get(0, "tlhint"));
        if (hint.getText() == null || hint.getText().isEmpty() || hint.getText().equals("tlhint"))
            hint.setText("Drag diamonds to retime · Shift/Ctrl multi-select · drag empty space to seek · Ctrl+wheel zoom · Shift+wheel pan");
        bottom.add(hint, BorderLayout.WEST);
        bottom.add(this.status, BorderLayout.CENTER);
        this.add(bottom, BorderLayout.SOUTH);
    }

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
