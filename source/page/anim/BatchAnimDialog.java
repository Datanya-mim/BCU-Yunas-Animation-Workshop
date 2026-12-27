
package page.anim;

import common.CommonStatic;
import common.pack.Source;
import common.util.anim.AnimCE;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.SwingUtilities;
import main.Opts;
import page.Page;

public class BatchAnimDialog
extends JDialog {
    private static final long serialVersionUID = 1L;
    private final ImgCutEditPage page;
    private final JTextField prefix = new JTextField();
    private final JTextField suffix = new JTextField();
    private final JTextField group = new JTextField();
    private final JLabel info = new JLabel("");
    private final JTextArea preview = new JTextArea();

    public BatchAnimDialog(ImgCutEditPage owner) {
        super(SwingUtilities.getWindowAncestor(owner), Page.get(0, "batchtitle"),
                ModalityType.APPLICATION_MODAL);
        this.page = owner;
        this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.build();
        this.pack();
        this.setLocationRelativeTo(owner);
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        this.setContentPane(root);
        JPanel form = new JPanel(new GridLayout(0, 3, 6, 6));
        form.add(new JLabel(Page.get(0, "batchprefix")));
        form.add(this.prefix);
        form.add(new JLabel(""));
        form.add(new JLabel(Page.get(0, "batchsuffix")));
        form.add(this.suffix);
        form.add(this.button("batchrename", this::renameSelected));
        form.add(new JLabel(Page.get(0, "batchgroup")));
        form.add(this.group);
        form.add(this.button("batchsetgroup", this::setGroup));
        root.add(form, BorderLayout.NORTH);

        this.preview.setEditable(false);
        this.preview.setLineWrap(false);
        this.addPreviewListeners();
        root.add(new JScrollPane(this.preview), BorderLayout.CENTER);
        JPanel actions = new JPanel(new GridLayout(0, 2, 8, 8));
        actions.add(this.button("batchsync", this::syncAttack));
        actions.add(this.button("batchtime", () -> new BatchTimeDialog(this.page).setVisible(true)));
        actions.add(this.button("batchcopy", this::copySelected));
        actions.add(this.button("batchdelete", this::deleteSelected));
        actions.add(this.button("batchclose", this::dispose));
        root.add(actions, BorderLayout.EAST);
        this.info.setText(Page.get(0, "batchhint"));
        root.add(this.info, BorderLayout.SOUTH);
        this.updatePreview();
        this.setPreferredSize(new Dimension(900, 360));
    }

    private void addPreviewListeners() {
        DocumentListener dl = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updatePreview(); }
            @Override public void removeUpdate(DocumentEvent e) { updatePreview(); }
            @Override public void changedUpdate(DocumentEvent e) { updatePreview(); }
        };
        this.prefix.getDocument().addDocumentListener(dl);
        this.suffix.getDocument().addDocumentListener(dl);
        this.group.getDocument().addDocumentListener(dl);
    }

    private void updatePreview() {
        List<AnimCE> list = this.page.selectedAnims();
        AnimCE current = this.page.currentAnim();
        String pre = this.prefix.getText().trim();
        String suf = this.suffix.getText().trim();
        String g = this.group.getText().trim();
        StringBuilder b = new StringBuilder();
        b.append(Page.get(0, "batchpreview")).append("\n");
        b.append("selected: ").append(list.size()).append("\n");
        for (AnimCE a : list) {
            if (a == null)
                continue;
            String id = a.id == null ? "?" : a.id.id;
            String name = CommonStatic.verifyFileName(pre + id + suf).trim();
            b.append(a == current ? "[current] " : "  ").append(id);
            if (!name.isEmpty() && !name.equals(id))
                b.append("  ->  ").append(name);
            if (!g.isEmpty())
                b.append("  [group: ").append(g).append("]");
            if (a == current)
                b.append("  ").append(Page.get(0, "batchprotected"));
            b.append('\n');
        }
        this.preview.setText(b.toString());
        this.preview.setCaretPosition(0);
    }

    private JButton button(String key, Runnable action) {
        JButton b = new JButton(Page.get(0, key));
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (Throwable t) {
                Opts.pop(String.valueOf(t), Page.get(0, "batchtitle"));
            }
        });
        return b;
    }

    private void syncAttack() {
        List<AnimCE> list = this.page.selectedAnims();
        AnimCE ref = this.page.currentAnim();
        if (list.isEmpty() || ref == null || ref.anims == null || ref.anims.length <= 2
                || ref.anims[2] == null)
            return;
        if (!Opts.conf(Page.get(0, "batchatkconf")))
            return;
        int frames = ref.anims[2].len + 1;
        if (frames <= 1)
            return;
        int changed = 0;
        for (AnimCE a : list) {
            if (a == null || a == ref)
                continue;
            ImgCutEditPage.matchAtkLength(a, frames);
            a.unSave("batch atk length");
            ++changed;
        }
        this.page.refreshAfterBatch(ref);
        this.updatePreview();
        this.info.setText(changed + " / " + list.size() + "  " + Page.get(0, "batchsynced"));
    }

    private void renameSelected() {
        List<AnimCE> list = this.page.selectedAnims();
        String pre = this.prefix.getText().trim();
        String suf = this.suffix.getText().trim();
        int changed = 0;
        for (AnimCE a : list) {
            if (a == null)
                continue;
            String old = a.id == null ? "" : a.id.id;
            String name = CommonStatic.verifyFileName(pre + old + suf).trim();
            if (name.isEmpty() || name.equals(old))
                continue;
            a.renameTo(name);
            ++changed;
        }
        this.page.refreshAfterBatch(this.page.currentAnim());
        this.info.setText(changed + " / " + list.size() + "  " + Page.get(0, "batchrenamed"));
        this.updatePreview();
    }

    private void setGroup() {
        List<AnimCE> list = this.page.selectedAnims();
        String g = this.group.getText().trim();
        int changed = 0;
        for (AnimCE a : list) {
            if (a == null)
                continue;
            a.group = g;
            a.unSave("batch group");
            ++changed;
        }
        this.page.refreshAfterBatch(this.page.currentAnim());
        this.info.setText(changed + " / " + list.size() + "  " + Page.get(0, "batchgrouped"));
        this.updatePreview();
    }

    private void copySelected() {
        List<AnimCE> list = this.page.selectedAnims();
        List<AnimCE> made = new ArrayList<AnimCE>();
        for (AnimCE a : list) {
            if (a == null || a.id == null)
                continue;
            try {
                String id = AnimCE.getAvailable(a.id.id + "_copy", a.id.base);
                if (id == null || id.isEmpty())
                    continue;
                Source.ResourceLocation rl = new Source.ResourceLocation("_local", id, a.id.base);
                AnimCE copy = new AnimCE(rl, a);
                copy.group = a.group;
                copy.unSave("batch copy");
                made.add(copy);
            } catch (Throwable t) {
            }
        }
        this.page.refreshAfterBatch(made.isEmpty() ? this.page.currentAnim() : made.get(0));
        this.info.setText(made.size() + " / " + list.size() + "  " + Page.get(0, "batchcopied"));
        this.updatePreview();
    }

    private void deleteSelected() {
        List<AnimCE> list = this.page.selectedAnims();
        AnimCE current = this.page.currentAnim();
        if (list.isEmpty() || !Opts.conf(Page.get(0, "batchconfirmdel")))
            return;
        int deleted = 0;
        for (AnimCE a : list) {
            if (a == null || a == current)
                continue;
            try {
                a.delete();
                ++deleted;
            } catch (Throwable t) {
            }
        }
        this.page.refreshAfterBatch(current);
        this.info.setText(deleted + " / " + list.size() + "  " + Page.get(0, "batchdeleted"));
        this.updatePreview();
    }
}
