package page;

import common.CommonStatic;
import java.awt.Font;
import javax.swing.JLabel;

public class AnimProductionPage extends Page {
    private static final long serialVersionUID = 1L;

    private final JBTN back = new JBTN(0, "back");
    private final JL title = new JL(0, "animprod_title");
    private final JLabel hint = new JLabel(Page.get(0, "animprod_hint"));

    private final JL systemSection = new JL(0, "animprod_system");
    private final JCB animprod_vanilla = new JCB(0, "animprod_vanilla");
    private final JCB vanillaAnimSystem = this.animprod_vanilla;
    private final JLabel vanillaNote = new JLabel(Page.get(0, "animprod_vanillonote"));

    private final JL backspaceSection = new JL(0, "animprod_backspacesection");
    private final JCB animprod_backspacerow = new JCB(0, "animprod_backspacerow");
    private final JCB animBackspaceDeleteRow = this.animprod_backspacerow;
    private final JLabel backspaceNote = new JLabel(Page.get(0, "animprod_backspacenote"));

    private final JL editorsSection = new JL(0, "animprod_editors");
    private final JBTN animprod_lab = new JBTN(0, "animprod_lab");
    private final JBTN animprod_fixer = new JBTN(0, "animprod_fixer");
    private final JBTN animprod_icut = new JBTN(0, "animprod_icut");
    private final JBTN animprod_model = new JBTN(0, "animprod_model");
    private final JBTN animprod_anim = new JBTN(0, "animprod_anim");

    private final JLabel movedHint = new JLabel(Page.get(0, "animprod_movedhint"));

    private final JL onionSection = new JL(0, "forksectiononion");
    private final JCB masterForkOnion = new JCB(0, "masterforkonion");
    private final JCB onionprev = new JCB(0, "onionprev");
    private final JCB onionnext = new JCB(0, "onionnext");
    private final JL onionprevLabel = new JL(0, "onionprevalpha");
    private final JL onionnextLabel = new JL(0, "onionnextalpha");
    private final javax.swing.JSlider onionprevSlider = new javax.swing.JSlider(0, 100, 38);
    private final javax.swing.JSlider onionnextSlider = new javax.swing.JSlider(0, 100, 50);
    private final JLabel onionprevValue = new JLabel("38%");
    private final JLabel onionnextValue = new JLabel("50%");
    private final JBTN onionReset = new JBTN(0, "onionreset");
    private final JL onionprevCountLabel = new JL(0, "onionprevcount");
    private final javax.swing.JComboBox<String> onionprevCount = new javax.swing.JComboBox<String>();
    private final JL onionnextCountLabel = new JL(0, "onionnextcount");
    private final javax.swing.JComboBox<String> onionnextCount = new javax.swing.JComboBox<String>();
    private final JCB onionkey = new JCB(0, "onionkey");
    private final JCB onionref = new JCB(0, "onionref");
    private final JCB animDragWrap = new JCB(0, "animdragwrap");
    private final JCB animDragSnapNext = new JCB(0, "animdragsnapnext");
    private final JL debugSection = new JL(0, "animprod_debugsection");
    private final JCB animTimeCost = new JCB(0, "animtimecost");
    private final JLabel debugHint = new JLabel(Page.get(0, "animprod_debughint"));

    private boolean syncing;

    public AnimProductionPage(Page p) {
        super(p);
        this.setLayout(null);
        FeatureMaster.refresh();
        this.add(this.back);
        this.add(this.title);
        this.add(this.hint);
        this.add(this.systemSection);
        this.add(this.animprod_vanilla);
        this.add(this.vanillaNote);
        this.add(this.backspaceSection);
        this.add(this.animprod_backspacerow);
        this.add(this.backspaceNote);
        this.add(this.editorsSection);
        this.add(this.animprod_lab);
        this.add(this.animprod_fixer);
        this.add(this.animprod_icut);
        this.add(this.animprod_model);
        this.add(this.animprod_anim);
        this.add(this.movedHint);
        this.add(this.onionSection);
        this.add(this.masterForkOnion);
        this.add(this.onionprev);
        this.add(this.onionnext);
        this.add(this.onionprevLabel);
        this.add(this.onionnextLabel);
        this.add(this.onionprevSlider);
        this.add(this.onionnextSlider);
        this.add(this.onionprevValue);
        this.add(this.onionnextValue);
        this.add(this.onionReset);
        this.add(this.onionprevCountLabel);
        this.add(this.onionprevCount);
        this.add(this.onionnextCountLabel);
        this.add(this.onionnextCount);
        this.add(this.onionkey);
        this.add(this.onionref);
        this.add(this.animDragWrap);
        this.add(this.animDragSnapNext);
        this.add(this.debugSection);
        this.add(this.animTimeCost);
        this.add(this.debugHint);

        this.title.setFont(this.title.getFont().deriveFont(Font.BOLD, 24f));
        this.systemSection.setFont(this.systemSection.getFont().deriveFont(Font.BOLD, 18f));
        this.backspaceSection.setFont(this.backspaceSection.getFont().deriveFont(Font.BOLD, 18f));
        this.editorsSection.setFont(this.editorsSection.getFont().deriveFont(Font.BOLD, 18f));
        this.onionSection.setFont(this.onionSection.getFont().deriveFont(Font.BOLD, 18f));
        this.debugSection.setFont(this.debugSection.getFont().deriveFont(Font.BOLD, 18f));
        this.hint.setFont(this.hint.getFont().deriveFont(14f));
        this.movedHint.setFont(this.movedHint.getFont().deriveFont(14f));
        this.vanillaNote.setFont(this.vanillaNote.getFont().deriveFont(14f));
        this.backspaceNote.setFont(this.backspaceNote.getFont().deriveFont(14f));
        this.debugHint.setFont(this.debugHint.getFont().deriveFont(14f));
        this.vanillaNote.setForeground(new java.awt.Color(0xB0, 0x20, 0x30));
        this.backspaceNote.setForeground(new java.awt.Color(0x4A, 0x56, 0x66));
        this.debugHint.setForeground(new java.awt.Color(0x4A, 0x56, 0x66));

        this.back.setLnr(e -> this.changePanel(this.getFront()));
        this.animprod_vanilla.setToolTipText(Page.get(0, "tip_animprod_vanilla"));
        this.animprod_backspacerow.setToolTipText(Page.get(0, "tip_animprod_backspacerow"));
        this.animprod_vanilla.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().vanillaAnimSystem = this.animprod_vanilla.isSelected();
            this.refreshVanillaUi();
        });
        this.animprod_backspacerow.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().animBackspaceDeleteRow = this.animprod_backspacerow.isSelected();
            this.backspaceNote.setForeground(this.animprod_backspacerow.isSelected()
                    ? new java.awt.Color(0xB0, 0x20, 0x30) : new java.awt.Color(0x4A, 0x56, 0x66));
        });
        this.animprod_lab.setLnr(e -> this.changePanel(new page.anim.AnimationLabPage(this)));
        this.animprod_fixer.setLnr(e -> this.changePanel(new page.anim.AnimationFixPage(this)));
        this.animprod_icut.setLnr(e -> this.changePanel(new page.anim.ImgCutEditPage(this)));
        this.animprod_model.setLnr(e -> this.changePanel(new page.anim.MaModelEditPage(this)));
        this.animprod_anim.setLnr(e -> this.changePanel(new page.anim.MaAnimEditPage(this)));

        this.onionprev.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().onionPrevFrame = this.onionprev.isSelected();
        });
        this.onionnext.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().onionNextFrame = this.onionnext.isSelected();
        });
        this.onionprevSlider.addChangeListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().onionPrevAlpha = this.onionprevSlider.getValue() / 100.0f;
            this.onionprevValue.setText(this.onionprevSlider.getValue() + "%");
        });
        this.onionnextSlider.addChangeListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().onionNextAlpha = this.onionnextSlider.getValue() / 100.0f;
            this.onionnextValue.setText(this.onionnextSlider.getValue() + "%");
        });
        this.onionprevCount.addItem("1");
        this.onionprevCount.addItem("2");
        this.onionprevCount.addItem("3");
        this.onionnextCount.addItem("1");
        this.onionnextCount.addItem("2");
        this.onionnextCount.addItem("3");
        this.onionprevCount.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().onionPrevCount = this.onionprevCount.getSelectedIndex() + 1;
        });
        this.onionnextCount.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().onionNextCount = this.onionnextCount.getSelectedIndex() + 1;
        });
        this.onionkey.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().onionKeyframes = this.onionkey.isSelected();
        });
        this.onionref.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().onionRefMark = this.onionref.isSelected();
        });
        this.animDragWrap.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().animDragWrap = this.animDragWrap.isSelected();
        });
        this.animDragSnapNext.setToolTipText(Page.get(0, "tip_animDragSnapNext"));
        this.animDragSnapNext.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().animDragSnapNext = this.animDragSnapNext.isSelected();
        });
        this.animTimeCost.addActionListener(a -> {
            if (this.syncing) return;
            CommonStatic.getConfig().animTimeCost = this.animTimeCost.isSelected();
        });
        this.animTimeCost.setToolTipText(Page.get(0, "tip_animtimecost"));
        this.onionReset.setLnr(a -> this.resetOnion());
        this.onionReset.addActionListener(a -> this.resetOnion());
        this.masterForkOnion.addActionListener(a -> {
            if (this.syncing) return;
            FeatureMaster.setCategory("fork_onion", this.masterForkOnion.isSelected());
            this.syncFromConfig();
            this.refreshOnionGates();
        });
        this.styleOnionSlider(this.onionprevSlider);
        this.styleOnionSlider(this.onionnextSlider);

        this.syncFromConfig();
        this.refreshVanillaUi();
        this.refreshOnionGates();
        this.refreshDebugGates();
    }

    @Override
    protected javax.swing.JButton getBackButton() {
        return this.back;
    }

    @Override
    protected void renew() {
        FeatureMaster.refresh();
        this.syncFromConfig();
        this.refreshVanillaUi();
        this.refreshOnionGates();
        this.refreshDebugGates();
    }

    private void syncFromConfig() {
        CommonStatic.Config c = CommonStatic.getConfig();
        if (c == null) return;
        boolean prev = this.syncing;
        this.syncing = true;
        try {
            this.animprod_vanilla.setSelected(c.vanillaAnimSystem);
            this.animprod_backspacerow.setSelected(c.animBackspaceDeleteRow);
            this.backspaceNote.setForeground(c.animBackspaceDeleteRow
                    ? new java.awt.Color(0xB0, 0x20, 0x30) : new java.awt.Color(0x4A, 0x56, 0x66));
            this.masterForkOnion.setSelected(FeatureMaster.categoryOn("fork_onion"));
            this.onionprev.setSelected(c.onionPrevFrame);
            this.onionnext.setSelected(c.onionNextFrame);
            this.onionprevCount.setSelectedIndex(Math.max(0, Math.min(2, c.onionPrevCount - 1)));
            this.onionnextCount.setSelectedIndex(Math.max(0, Math.min(2, c.onionNextCount - 1)));
            this.onionprevSlider.setValue(Math.max(0, Math.min(100, Math.round(c.onionPrevAlpha * 100.0f))));
            this.onionnextSlider.setValue(Math.max(0, Math.min(100, Math.round(c.onionNextAlpha * 100.0f))));
            this.onionprevValue.setText(this.onionprevSlider.getValue() + "%");
            this.onionnextValue.setText(this.onionnextSlider.getValue() + "%");
            this.onionkey.setSelected(c.onionKeyframes);
            this.onionref.setSelected(c.onionRefMark);
            this.animDragWrap.setSelected(c.animDragWrap);
            this.animDragSnapNext.setSelected(c.animDragSnapNext);
            this.animTimeCost.setSelected(c.animTimeCost);
        } finally {
            this.syncing = prev;
        }
    }

    private void refreshVanillaUi() {
        boolean vanilla = this.animprod_vanilla.isSelected();
        this.vanillaNote.setVisible(vanilla);
        this.animprod_lab.setEnabled(!vanilla);
        this.animprod_fixer.setEnabled(!vanilla);
        this.animprod_icut.setEnabled(true);
        this.animprod_model.setEnabled(true);
        this.animprod_anim.setEnabled(true);
        this.revalidate();
        this.repaint();
    }

    private void refreshOnionGates() {
        boolean onionOn = FeatureMaster.controlActive("fork_onion");
        this.masterForkOnion.setEnabled(FeatureMaster.categoryEditable("fork_onion"));
        this.onionprev.setEnabled(onionOn);
        this.onionnext.setEnabled(onionOn);
        this.onionprevLabel.setEnabled(onionOn);
        this.onionnextLabel.setEnabled(onionOn);
        this.onionprevSlider.setEnabled(onionOn);
        this.onionnextSlider.setEnabled(onionOn);
        this.onionprevValue.setEnabled(onionOn);
        this.onionnextValue.setEnabled(onionOn);
        this.onionprevCountLabel.setEnabled(onionOn);
        this.onionprevCount.setEnabled(onionOn);
        this.onionnextCountLabel.setEnabled(onionOn);
        this.onionnextCount.setEnabled(onionOn);
        this.onionReset.setEnabled(onionOn);
        this.onionkey.setEnabled(onionOn);
        this.onionref.setEnabled(onionOn);
        this.animDragWrap.setEnabled(onionOn);
        this.animDragSnapNext.setEnabled(onionOn);
        this.onionSection.setEnabled(true);
    }

    /** R166: the Time cost preview overlay is a debug switch under the effects category, off by default. */
    private void refreshDebugGates() {
        boolean on = FeatureMaster.controlActive("effects");
        this.debugSection.setEnabled(on);
        this.animTimeCost.setEnabled(on);
        this.debugHint.setEnabled(on);
    }

    private void resetOnion() {
        if (!FeatureMaster.controlActive("fork_onion"))
            return;
        CommonStatic.Config c = CommonStatic.getConfig();
        boolean prev = this.syncing;
        this.syncing = true;
        try {
            this.onionprev.setSelected(true);
            this.onionnext.setSelected(true);
            this.onionprevSlider.setValue(38);
            this.onionnextSlider.setValue(50);
            this.onionprevCount.setSelectedIndex(0);
            this.onionnextCount.setSelectedIndex(0);
            this.onionkey.setSelected(false);
            this.onionref.setSelected(true);
            c.onionPrevFrame = true;
            c.onionNextFrame = true;
            c.onionPrevAlpha = 0.38f;
            c.onionNextAlpha = 0.50f;
            c.onionPrevCount = 1;
            c.onionNextCount = 1;
            c.onionKeyframes = false;
            c.onionRefMark = true;
            this.onionprevValue.setText("38%");
            this.onionnextValue.setText("50%");
        } finally {
            this.syncing = prev;
        }
    }

    private void styleOnionSlider(javax.swing.JSlider slider) {
        slider.setOpaque(false);
        slider.setForeground(UiColors.on() ? UiColors.accent() : new java.awt.Color(245, 200, 70));
        slider.setFocusable(false);
        javax.swing.plaf.basic.BasicSliderUI ui = new javax.swing.plaf.basic.BasicSliderUI(slider) {
            @Override
            public void paintTrack(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UiColors.on() ? UiColors.mix(UiColors.bg(), UiColors.text(), 0.35f)
                        : new java.awt.Color(58, 64, 82));
                g2.fillRoundRect(this.trackRect.x, this.trackRect.y + this.trackRect.height / 2 - 3,
                        this.trackRect.width, 6, 6, 6);
                g2.setColor(UiColors.on() ? UiColors.accent() : new java.awt.Color(245, 200, 70));
                int fill = this.thumbRect.x + this.thumbRect.width / 2 - this.trackRect.x;
                g2.fillRoundRect(this.trackRect.x, this.trackRect.y + this.trackRect.height / 2 - 3,
                        Math.max(0, fill), 6, 6, 6);
                g2.dispose();
            }
            @Override
            public void paintThumb(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                boolean pal = UiColors.on();
                g2.setColor(pal ? UiColors.mix(UiColors.accent(), java.awt.Color.WHITE, 0.78f)
                        : new java.awt.Color(255, 245, 210));
                g2.fillOval(this.thumbRect.x + 2, this.thumbRect.y + 2,
                        Math.max(4, this.thumbRect.width - 4), Math.max(4, this.thumbRect.height - 4));
                g2.setColor(pal ? UiColors.accent() : new java.awt.Color(245, 200, 70));
                g2.drawOval(this.thumbRect.x + 2, this.thumbRect.y + 2,
                        Math.max(4, this.thumbRect.width - 4), Math.max(4, this.thumbRect.height - 4));
                g2.dispose();
            }
            @Override
            public void paintFocus(java.awt.Graphics g) {
            }
        };
        slider.setUI(ui);
    }

    @Override
    protected void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        Page.set(this.back, x, y, 0, 0, 200, 50);
        Page.set(this.title, x, y, 210, 0, 900, 50);
        Page.set(this.hint, x, y, 50, 55, 2150, 40);
        Page.set(this.systemSection, x, y, 50, 108, 600, 34);
        Page.set(this.animprod_vanilla, x, y, 50, 148, 1100, 50);
        Page.set(this.vanillaNote, x, y, 1180, 148, 1110, 50);
        Page.set(this.backspaceSection, x, y, 50, 220, 700, 34);
        Page.set(this.animprod_backspacerow, x, y, 50, 260, 1100, 50);
        Page.set(this.backspaceNote, x, y, 1180, 260, 1110, 50);
        Page.set(this.editorsSection, x, y, 50, 332, 700, 34);
        Page.set(this.animprod_lab, x, y, 50, 374, 420, 50);
        Page.set(this.animprod_fixer, x, y, 490, 374, 420, 50);
        Page.set(this.animprod_icut, x, y, 930, 374, 420, 50);
        Page.set(this.animprod_model, x, y, 1370, 374, 420, 50);
        Page.set(this.animprod_anim, x, y, 1810, 374, 420, 50);
        Page.set(this.movedHint, x, y, 50, 444, 2150, 34);
        Page.set(this.onionSection, x, y, 50, 494, 420, 42);
        Page.set(this.masterForkOnion, x, y, 480, 494, 500, 42);
        Page.set(this.onionprev, x, y, 50, 554, 480, 50);
        Page.set(this.onionprevLabel, x, y, 560, 554, 330, 50);
        Page.set(this.onionprevSlider, x, y, 900, 554, 500, 50);
        Page.set(this.onionprevValue, x, y, 1420, 554, 120, 50);
        Page.set(this.onionnext, x, y, 50, 614, 480, 50);
        Page.set(this.onionnextLabel, x, y, 560, 614, 330, 50);
        Page.set(this.onionnextSlider, x, y, 900, 614, 500, 50);
        Page.set(this.onionnextValue, x, y, 1420, 614, 120, 50);
        Page.set(this.onionprevCountLabel, x, y, 50, 684, 300, 42);
        Page.set(this.onionprevCount, x, y, 360, 684, 100, 42);
        Page.set(this.onionnextCountLabel, x, y, 500, 684, 300, 42);
        Page.set(this.onionnextCount, x, y, 810, 684, 100, 42);
        Page.set(this.onionReset, x, y, 950, 684, 300, 42);
        Page.set(this.onionkey, x, y, 1290, 684, 470, 42);
        Page.set(this.onionref, x, y, 50, 750, 1000, 50);
        Page.set(this.animDragWrap, x, y, 1100, 750, 1150, 50);
        Page.set(this.animDragSnapNext, x, y, 50, 810, 2150, 50);
        Page.set(this.debugSection, x, y, 50, 880, 700, 34);
        Page.set(this.animTimeCost, x, y, 50, 922, 1000, 50);
        Page.set(this.debugHint, x, y, 50, 974, 2150, 34);
    }
}
