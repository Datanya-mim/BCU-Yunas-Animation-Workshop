
package page.anim;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import page.JBTN;
import page.Page;

public class AnimLintDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final JList<AnimLint.Issue> list;
    private final Consumer<AnimLint.Issue> onJump;

    private static String loc(String key, String fallback) {
        try {
            String s = Page.get(0, key);
            if (s != null && !s.isEmpty() && !s.equals(key))
                return s;
        } catch (Throwable t) {
        }
        return fallback;
    }

    public AnimLintDialog(Window owner, List<AnimLint.Issue> issues, Consumer<AnimLint.Issue> onJump) {
        super(owner, loc("altitle", "Animation lint"), java.awt.Dialog.ModalityType.MODELESS);
        this.onJump = onJump;
        DefaultListModel<AnimLint.Issue> model = new DefaultListModel<AnimLint.Issue>();
        for (AnimLint.Issue it : issues)
            model.addElement(it);
        this.list = new JList<AnimLint.Issue>(model);
        this.list.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 13));
        this.list.setVisibleRowCount(14);
        this.list.setFixedCellWidth(900);
        this.list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 2)
                    AnimLintDialog.this.jump();
            }
        });
        this.buildUi(issues, model);
        this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.pack();
        this.setSize(Math.max(980, this.getWidth()), 440);
        this.setLocationRelativeTo(owner);
    }

    private void buildUi(List<AnimLint.Issue> issues, DefaultListModel<AnimLint.Issue> model) {
        this.getContentPane().removeAll();
        this.add(new JLabel(AnimLint.summary(issues)), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(this.list);
        this.add(scroll, BorderLayout.CENTER);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        JLabel hint = new JLabel(loc("alhint", "Double-click an issue (or Jump) to seek the timeline"));
        bar.add(hint);
        JBTN jump = new JBTN(0, "aljump");
        if (jump.getText() == null || jump.getText().isEmpty() || "aljump".equals(jump.getText()))
            jump.setText(loc("aljump", "Jump"));
        jump.addActionListener(e -> this.jump());
        JBTN close = new JBTN(0, "alclose");
        if (close.getText() == null || close.getText().isEmpty() || "alclose".equals(close.getText()))
            close.setText(loc("alclose", "Close"));
        close.addActionListener(e -> this.dispose());
        bar.add(jump);
        bar.add(close);
        this.add(bar, BorderLayout.SOUTH);
    }

    private void jump() {
        AnimLint.Issue it = this.list.getSelectedValue();
        if (it == null && this.list.getModel().getSize() > 0)
            it = this.list.getModel().getElementAt(0);
        if (it != null && this.onJump != null)
            this.onJump.accept(it);
    }

    public JList<AnimLint.Issue> getList() {
        return this.list;
    }
}
