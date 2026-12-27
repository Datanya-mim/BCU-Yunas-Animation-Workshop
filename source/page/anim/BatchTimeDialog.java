
package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.AnimU;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import main.Opts;
import page.Page;

public class BatchTimeDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final ImgCutEditPage page;
    private final JComboBox<String> track = new JComboBox<String>();
    private final JTextField shift = new JTextField("0");
    private final JTextField scale = new JTextField("100");
    private final JCheckBox includeCurrent;
    private final JLabel info = new JLabel(" ");

    public BatchTimeDialog(ImgCutEditPage owner) {
        super(SwingUtilities.getWindowAncestor(owner), Page.get(0, "batchtimetitle"),
                ModalityType.APPLICATION_MODAL);
        this.page = owner;
        this.includeCurrent = new JCheckBox(Page.get(0, "batchinclude"));
        this.includeCurrent.setSelected(true);
        this.build();
        this.pack();
        this.setLocationRelativeTo(owner);
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        this.setContentPane(root);
        JPanel form = new JPanel(new GridLayout(0, 3, 6, 6));
        form.add(new JLabel(Page.get(0, "batchtrack")));
        this.fillTracks();
        form.add(this.track);
        form.add(this.includeCurrent);
        form.add(new JLabel(Page.get(0, "batchshift")));
        form.add(this.shift);
        form.add(this.button("batchtimeshift", this::doShift));
        form.add(new JLabel(Page.get(0, "batchscale")));
        form.add(this.scale);
        form.add(this.button("batchtimescale", this::doScale));
        form.add(new JLabel(""));
        form.add(this.button("batchtimereverse", this::doReverse));
        form.add(this.button("batchclose", this::dispose));
        root.add(form, BorderLayout.CENTER);
        root.add(this.info, BorderLayout.SOUTH);
        this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.setPreferredSize(new Dimension(720, 220));
    }

    private void fillTracks() {
        AnimCE ref = this.page.currentAnim();
        int count = 7;
        AnimU.UType[] types = null;
        if (ref != null) {
            try {
                if (ref.anims != null)
                    count = ref.anims.length;
                types = (AnimU.UType[])ref.types;
            } catch (Throwable t) {
            }
        }
        for (int i = 0; i < Math.max(1, count); ++i) {
            String name = types != null && i < types.length ? String.valueOf(types[i]) : ("track " + i);
            this.track.addItem(i + ": " + name);
        }
        if (count > 2)
            this.track.setSelectedIndex(2);
        else if (count > 0)
            this.track.setSelectedIndex(0);
    }

    private JButton button(String key, Runnable action) {
        JButton b = new JButton(Page.get(0, key));
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (Throwable t) {
                Opts.pop(String.valueOf(t), Page.get(0, "batchtimetitle"));
            }
        });
        return b;
    }

    private List<AnimCE> targets(boolean includeCurrent) {
        List<AnimCE> list = new java.util.ArrayList<AnimCE>(this.page.selectedAnims());
        AnimCE cur = this.page.currentAnim();
        if (!includeCurrent && cur != null) {
            for (int i = list.size() - 1; i >= 0; --i)
                if (list.get(i) == cur)
                    list.remove(i);
        }
        return list;
    }

    private int trackIndex() {
        return Math.max(0, this.track.getSelectedIndex());
    }

    private boolean confirm(String what) {
        return Opts.conf(Page.get(0, "batchtimeconf"));
    }

    private void doShift() {
        int delta;
        try {
            delta = Integer.parseInt(this.shift.getText().trim());
        } catch (Throwable t) {
            Opts.pop("invalid shift", Page.get(0, "batchtimetitle"));
            return;
        }
        if (delta == 0)
            return;
        if (!this.confirm("shift " + delta + "f"))
            return;
        int track = this.trackIndex();
        int ok = 0, skipped = 0;
        List<AnimCE> list = this.targets(this.includeCurrent.isSelected());
        for (AnimCE a : list) {
            if (a == null || a.anims == null || track >= a.anims.length || a.anims[track] == null) {
                ++skipped;
                continue;
            }
            int n = AnimBatchOps.shift(a.anims[track], delta);
            if (n <= 0) {
                ++skipped;
                continue;
            }
            a.unSave("batch time shift " + delta + "f");
            ++ok;
        }
        this.done(track, ok, list.size(), skipped);
    }

    private void doScale() {
        int pct;
        try {
            pct = Integer.parseInt(this.scale.getText().trim());
        } catch (Throwable t) {
            Opts.pop("invalid scale", Page.get(0, "batchtimetitle"));
            return;
        }
        if (pct <= 0 || pct > 10000 || pct == 100)
            return;
        if (!this.confirm("scale " + pct + "%"))
            return;
        int track = this.trackIndex();
        int ok = 0, skipped = 0;
        List<AnimCE> list = this.targets(this.includeCurrent.isSelected());
        for (AnimCE a : list) {
            if (a == null || a.anims == null || track >= a.anims.length || a.anims[track] == null) {
                ++skipped;
                continue;
            }
            int n = AnimBatchOps.scale(a.anims[track], pct);
            if (n <= 0) {
                ++skipped;
                continue;
            }
            a.unSave("batch time scale " + pct + "%");
            ++ok;
        }
        this.done(track, ok, list.size(), skipped);
    }

    private void doReverse() {
        if (!this.confirm("reverse"))
            return;
        int track = this.trackIndex();
        int ok = 0, skipped = 0;
        List<AnimCE> list = this.targets(this.includeCurrent.isSelected());
        for (AnimCE a : list) {
            if (a == null || a.anims == null || track >= a.anims.length || a.anims[track] == null) {
                ++skipped;
                continue;
            }
            int n = AnimBatchOps.reverse(a.anims[track]);
            if (n <= 0) {
                ++skipped;
                continue;
            }
            a.unSave("batch time reverse");
            ++ok;
        }
        this.done(track, ok, list.size(), skipped);
    }

    private void done(int track, int ok, int total, int skipped) {
        try {
            this.page.refreshAfterBatch(this.page.currentAnim());
        } catch (Throwable t) {
        }
        String msg = Page.get(0, "batchtimedone") + ": " + ok + " / " + total + "  (track " + track + ")";
        if (skipped > 0)
            msg += "  " + Page.get(0, "batchtimeskipped") + ": " + skipped;
        this.info.setText(msg);
    }
}
