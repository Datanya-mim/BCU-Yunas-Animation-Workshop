
package page.anim;

import common.CommonStatic;
import common.util.anim.AnimCE;
import io.BCUWriter;
import javax.swing.JButton;
import page.JBTN;
import page.Page;
import page.anim.AbEditPage;
import page.anim.DIYViewPage;
import page.anim.ImgCutEditPage;
import page.anim.MaAnimEditPage;
import page.anim.MaModelEditPage;

public class EditHead
extends Page
implements CommonStatic.EditLink {
    private static final long serialVersionUID = 1L;
    private final JBTN undo = new JBTN(0, "undo");
    private final JBTN redo = new JBTN(0, "redo");
    private final JBTN save = new JBTN(0, "save");
    private final JBTN view = new JBTN(0, "vdiy");
    private final JBTN icut = new JBTN(0, "caic");
    private final JBTN mmdl = new JBTN(0, "camm");
    private final JBTN manm = new JBTN(0, "cama");
    private final JBTN speed = new JBTN("×1");
    private final JBTN keys = new JBTN(0, "animkeys");
    private final page.JCB onion = new page.JCB(0, "onion");

    public static boolean onionOn = false;

    public static volatile int[] onionKeyPrev = new int[0];
    public static volatile int[] onionKeyNext = new int[0];

    public static volatile int onionRefFrame = -1;

    public static void updateOnionKeyframes(common.util.anim.Part part, float current, int prevCount, int nextCount) {
        try {
            if (!CommonStatic.getConfig().onionKeyframes || part == null || part.moves == null) {
                onionKeyPrev = new int[0];
                onionKeyNext = new int[0];
                return;
            }
            java.util.TreeSet<Integer> keys = new java.util.TreeSet<Integer>();
            int lim = Math.min(part.n, part.moves.length);
            for (int i = 0; i < lim; ++i) {
                int[] mv = part.moves[i];
                if (mv != null)
                    keys.add(mv[0] - part.off);
            }
            int pc = Math.max(0, Math.min(3, prevCount));
            int nc = Math.max(0, Math.min(3, nextCount));
            java.util.ArrayList<Integer> prev = new java.util.ArrayList<Integer>();
            java.util.Iterator<Integer> it = keys.headSet((int)Math.floor((double)current), false).descendingIterator();
            while (it.hasNext() && prev.size() < pc)
                prev.add(it.next());
            java.util.ArrayList<Integer> next = new java.util.ArrayList<Integer>();
            it = keys.tailSet((int)Math.ceil((double)current), false).iterator();
            while (it.hasNext() && next.size() < nc)
                next.add(it.next());
            int[] pa = new int[prev.size()];
            for (int i = 0; i < pa.length; ++i)
                pa[i] = prev.get(i).intValue();
            int[] na = new int[next.size()];
            for (int i = 0; i < na.length; ++i)
                na[i] = next.get(i).intValue();
            onionKeyPrev = pa;
            onionKeyNext = na;
        } catch (Throwable t) {
            onionKeyPrev = new int[0];
            onionKeyNext = new int[0];
        }
    }

    public static void clearOnionKeyframes() {
        onionKeyPrev = new int[0];
        onionKeyNext = new int[0];
        onionRefFrame = -1;
    }

    /**
     * R182: right-drag frame target. Fractional frames snap to the previous integer by default
     * (337.5 -> 337); snapNext=true snaps to the next integer (337.5 -> 338). Integer frames are
     * unchanged; loop wrapping is applied after snapping.
     */
    public static int dragKeyFrame(float ind, int len, boolean wrap, boolean snapNext) {
        int f = snapNext ? (int)Math.ceil((double)ind) : (int)Math.floor((double)ind);
        if (wrap) {
            int loop = Math.max(1, len);
            f = ((f % loop) + loop) % loop;
        }
        return f;
    }

    /** Backward-compatible 3-argument overload: snaps to the previous integer frame (default). */
    public static int dragKeyFrame(float ind, int len, boolean wrap) {
        return EditHead.dragKeyFrame(ind, len, wrap, false);
    }

    public static int playSpeed = 2;
    private static final String[] SPEED_TXT = new String[]{"×0.25", "×0.5", "×1", "×2", "×4"};
    private static int speedAcc = 0;

    public static int playTicks() {
        if (AnimProductionMode.vanilla()) {

            return 1;
        }
        speedAcc += new int[]{1, 2, 4, 8, 16}[Math.max(0, Math.min(4, playSpeed))];
        int n = speedAcc / 4;
        speedAcc -= n * 4;
        return n;
    }

    private void cycleSpeed() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        playSpeed = (playSpeed + 1) % SPEED_TXT.length;
        this.speed.setText(SPEED_TXT[playSpeed]);
        try {
            CommonStatic.getConfig().animPlaySpeed = playSpeed;
        } catch (Throwable th) {
        }
    }

    private boolean vanillaApplied;
    private boolean vanillaOnionSaved;
    private boolean vanillaOnionWasOn;

    void applyVanillaMode() {
        boolean vanilla = AnimProductionMode.vanilla();
        if (this.vanillaApplied == vanilla) {
            return;
        }
        this.vanillaApplied = vanilla;
        if (vanilla) {
            if (!this.vanillaOnionSaved) {
                this.vanillaOnionWasOn = this.onion.isSelected();
                this.vanillaOnionSaved = true;
            }
            this.onion.setSelected(false);
            EditHead.onionOn = false;
            this.redo.setEnabled(false);
            this.speed.setEnabled(false);
            this.onion.setEnabled(false);
            this.keys.setEnabled(false);
            this.keys.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                    javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F1, 0), "none");
        } else {
            if (this.vanillaOnionSaved) {
                this.vanillaOnionSaved = false;
                this.onion.setSelected(this.vanillaOnionWasOn);
                EditHead.onionOn = this.vanillaOnionWasOn;
            }
            this.redo.setEnabled(this.anim != null && this.anim.canRedo());
            this.speed.setEnabled(true);
            this.onion.setEnabled(true);
            this.keys.setEnabled(true);
            this.keys.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                    javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F1, 0), "animkeys");
        }
        this.redo.setVisible(!vanilla);
        this.speed.setVisible(!vanilla);
        this.onion.setVisible(!vanilla);
        this.keys.setVisible(!vanilla);
        this.revalidate();
        this.repaint();
    }

    private void showKeys() {
        if (AnimProductionMode.vanilla()) {
            return;
        }
        AnimKeys.show(this);
    }
    protected AnimCE focus;
    private DIYViewPage p0;
    private ImgCutEditPage p1;
    private MaModelEditPage p2;
    private MaAnimEditPage p3;
    private int val;
    private Page cur;
    private boolean changing = false;
    protected AnimCE anim;
    protected static int[] ranges = new int[2];

    private String shortLabel(String key, String fallback) {
        try {
            String v = Page.get(0, key);
            if (v != null && !v.isEmpty() && !key.equals(v))
                return v;
        } catch (Throwable th) {
        }
        return fallback;
    }

    private void applyCompactLabels() {
        this.undo.setText(this.shortLabel("ed_undo", "Undo"));
        this.redo.setText(this.shortLabel("ed_redo", "Redo"));
        this.save.setText(this.shortLabel("ed_save", "Save"));
        this.view.setText(this.shortLabel("ed_view", "View"));
        this.icut.setText(this.shortLabel("ed_icut", "ImgCut"));
        this.mmdl.setText(this.shortLabel("ed_mmdl", "Model"));
        this.manm.setText(this.shortLabel("ed_manm", "Anim"));
        this.onion.setText(this.shortLabel("ed_onion", "Onion"));
        this.keys.setText(this.shortLabel("ed_keys", "Keys"));
        try {
            this.view.setToolTipText(Page.get(0, "vdiy"));
            this.icut.setToolTipText(Page.get(0, "caic"));
            this.mmdl.setToolTipText(Page.get(0, "camm"));
            this.manm.setToolTipText(Page.get(0, "cama"));
            this.keys.setToolTipText(Page.get(0, "animkeys"));
            this.onion.setToolTipText(Page.get(0, "onion"));
        } catch (Throwable th) {
        }
    }

    public EditHead(Page p, int v) {
        super(p.getFront());
        this.setOpaque(false);
        this.val = v;
        this.cur = p;
        this.focus = null;
        if (v == 0) {
            this.p0 = (DIYViewPage)p;
        } else if (v == 1) {
            this.p1 = (ImgCutEditPage)p;
        } else if (v == 2) {
            this.p2 = (MaModelEditPage)p;
        } else if (v == 3) {
            this.p3 = (MaAnimEditPage)p;
        }
        this.onion.setSelected(onionOn);
        try {
            playSpeed = Math.max(0, Math.min(SPEED_TXT.length - 1, CommonStatic.getConfig().animPlaySpeed));
        } catch (Throwable th) {
            playSpeed = 2;
        }
        this.speed.setText(SPEED_TXT[playSpeed]);
        this.ini();
        this.applyCompactLabels();
    }

    @Override
    protected void renew() {
        super.renew();
        this.applyCompactLabels();
        this.applyVanillaMode();
    }

    @Override
    protected JButton getBackButton() {
        return null;
    }

    @Override
    public void review() {
        this.applyVanillaMode();
        this.undo.setEnabled(this.anim != null && this.anim.history.size() > 1);
        this.redo.setEnabled(!AnimProductionMode.vanilla() && this.anim != null && this.anim.canRedo());
        this.cur.callBack("review");
        if (this.anim != null) {
            this.undo.setToolTipText(this.anim.getUndo());
            this.redo.setToolTipText(this.anim.getRedo());
        }
    }

    protected void setRange(int[] rngs) {
        if (rngs != null && rngs.length >= 2) {

            this.ranges[0] = Math.min(rngs[0], rngs[1]);
            this.ranges[1] = Math.max(rngs[0], rngs[1]);
        } else if (rngs != null && rngs.length == 1) {
            this.ranges[0] = Math.min(this.ranges[0], rngs[0]);
            this.ranges[1] = Math.max(this.ranges[1], rngs[0]);
        }
        this.setRange();
    }

    protected void setRange() {
        if (this.changing) {
            return;
        }
        this.changing = true;
        if (this.cur instanceof DIYViewPage) {
            ((DIYViewPage)this.cur).applyRange();
        } else if (this.cur instanceof MaAnimEditPage) {
            ((MaAnimEditPage)this.cur).setRange();
        } else if (this.cur instanceof MaModelEditPage) {
            ((MaModelEditPage)this.cur).setRange();
        }
        this.changing = false;
    }

    public void setAnim(AnimCE da) {
        if (this.changing) {
            return;
        }
        this.anim = da;
        if (this.anim != null) {
            this.anim.link = this;
        }
        this.review();
    }

    @Override
    protected void resized(int x, int y) {

        EditHead.set(this.undo, x, y, 0, 0, 110, 50);
        EditHead.set(this.redo, x, y, 115, 0, 110, 50);
        EditHead.set(this.save, x, y, 235, 0, 110, 50);
        EditHead.set(this.view, x, y, 355, 0, 110, 50);
        EditHead.set(this.icut, x, y, 475, 0, 110, 50);
        EditHead.set(this.mmdl, x, y, 595, 0, 110, 50);
        EditHead.set(this.manm, x, y, 715, 0, 110, 50);
        EditHead.set(this.speed, x, y, 835, 0, 90, 50);
        EditHead.set(this.onion, x, y, 935, 0, 130, 50);
        EditHead.set(this.keys, x, y, 1075, 0, 140, 50);
    }

    private void addListeners() {
        this.speed.addActionListener(arg0 -> this.cycleSpeed());
        this.onion.addActionListener(arg0 -> {
            if (AnimProductionMode.vanilla()) {
                this.onion.setSelected(false);
                EditHead.onionOn = false;
                return;
            }
            EditHead.onionOn = this.onion.isSelected();
        });
        this.keys.addActionListener(arg0 -> this.showKeys());
        this.keys.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F1, 0), "animkeys");
        this.keys.getActionMap().put("animkeys", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                EditHead.this.showKeys();
            }
        });
        this.view.addActionListener(arg0 -> {
            if (this.val == 0) {
                return;
            }
            this.changing = true;
            this.cur.remove(this);
            if (this.p0 == null) {
                this.p0 = new DIYViewPage(this.getFront(), this);
            }
            this.cur = this.p0;
            this.changePanel(this.cur);
            this.cur.add(this);
            ((AbEditPage)((Object)this.cur)).setSelection(this.anim);
            this.val = 0;
            this.changing = false;
        });
        this.icut.addActionListener(arg0 -> {
            if (this.val == 1) {
                return;
            }
            this.changing = true;
            this.cur.remove(this);
            if (this.p1 == null) {
                this.p1 = new ImgCutEditPage(this.getFront(), this);
            }
            this.cur = this.p1;
            this.changePanel(this.cur);
            this.cur.add(this);
            ((AbEditPage)((Object)this.cur)).setSelection(this.anim);
            this.val = 1;
            this.changing = false;
        });
        this.mmdl.addActionListener(arg0 -> {
            if (this.val == 2) {
                return;
            }
            this.changing = true;
            this.cur.remove(this);
            if (this.p2 == null) {
                this.p2 = new MaModelEditPage(this.getFront(), this);
            }
            this.cur = this.p2;
            this.changePanel(this.cur);
            this.cur.add(this);
            ((AbEditPage)((Object)this.cur)).setSelection(this.anim);
            this.val = 2;
            this.changing = false;
        });
        this.manm.addActionListener(arg0 -> {
            if (this.val == 3) {
                return;
            }
            this.changing = true;
            this.cur.remove(this);
            if (this.p3 == null) {
                this.p3 = new MaAnimEditPage(this.getFront(), this);
            }
            this.cur = this.p3;
            this.cur.add(this);
            ((AbEditPage)((Object)this.cur)).setSelection(this.anim);
            this.changePanel(this.cur);
            this.val = 3;
            this.changing = false;
        });
        this.save.setLnr(e -> BCUWriter.writeData());
        this.undo.addActionListener(arg0 -> {
            this.stepHistory(true);
        });
        this.redo.addActionListener(arg0 -> {
            if (AnimProductionMode.vanilla()) {
                return;
            }
            this.stepHistory(false);
        });
    }

    private void stepHistory(boolean undo) {
        if (!undo && AnimProductionMode.vanilla())
            return;
        if (this.anim == null)
            return;
        Object state = null;
        if (this.cur instanceof MaAnimEditPage)
            state = ((MaAnimEditPage)this.cur).captureUndoState();
        else if (this.cur instanceof MaModelEditPage)
            state = ((MaModelEditPage)this.cur).captureUndoState();
        if (undo)
            this.anim.undo();
        else
            this.anim.redo();
        this.review();
        ((AbEditPage)((Object)this.cur)).setSelection(this.anim);
        if (state instanceof MaAnimEditPage.UndoState)
            ((MaAnimEditPage)this.cur).restoreUndoState((MaAnimEditPage.UndoState)state);
        else if (state instanceof MaModelEditPage.UndoState)
            ((MaModelEditPage)this.cur).restoreUndoState((MaModelEditPage.UndoState)state);
    }

    private void ini() {
        this.add(this.view);
        this.add(this.icut);
        this.add(this.mmdl);
        this.add(this.manm);
        this.add(this.speed);
        this.add(this.onion);
        this.add(this.keys);
        this.add(this.save);
        this.add(this.undo);
        this.add(this.redo);
        AnimTip.set(this.undo, "tip_undo");
        AnimTip.set(this.redo, "tip_redo");
        AnimTip.set(this.save, "tip_save");
        AnimTip.set(this.view, "tip_vdiy");
        AnimTip.set(this.icut, "tip_icut");
        AnimTip.set(this.mmdl, "tip_mmamo");
        AnimTip.set(this.manm, "tip_maanim");
        this.addListeners();
        this.applyVanillaMode();
    }
}
