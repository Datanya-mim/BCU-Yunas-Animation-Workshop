package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionListener;
import javax.swing.JComboBox;
import javax.swing.JSlider;
import javax.swing.JTextField;
import page.JBTN;
import page.JCB;
import page.JL;
import page.Page;

public class MaanimEasingPage extends Page {
    private static final long serialVersionUID = 1L;
    public static final int EASE_NONE = 0, EASE_INSTANT = 1, EASE_EXP = 2, EASE_POLY = 3, EASE_SIN = 4;

    private final JBTN back = new JBTN(0, "back");
    private final JL title = new JL(0, "easevistitle");
    private final JL sourceSection = new JL(0, "easevissource");
    private final JL sourceSummary = new JL(0, "easevissourcenone");
    private final JBTN prevBtn = new JBTN(0, "easevisprev");
    private final JBTN nextBtn = new JBTN(0, "easevisnext");
    private final JL easeSection = new JL(0, "easeviseasesection");
    private final JL easeLabel = new JL(0, "easeviseasetype");
    private final JComboBox<String> easeBox = new JComboBox<String>(new String[]{
            Page.get(0, "easevisease0"), Page.get(0, "easevisease1"), Page.get(0, "easevisease2"),
            Page.get(0, "easevisease3"), Page.get(0, "easevisease4")});
    private final JL paramLabel = new JL(0, "easevisparam");
    private final JSlider paramSlider = new JSlider(-16, 16, 1);
    private final JL paramValue = new JL(0, "easevisparamvalue");
    private final JL framesLabel = new JL(0, "easevisframes");
    private final JSlider framesSlider = new JSlider(1, 120, 30);
    private final JL framesValue = new JL(0, "easevisframesvalue");
    private final JL startLabel = new JL(0, "easevisstart");
    private final JTextField startField = new JTextField("0");
    private final JL endLabel = new JL(0, "easevisend");
    private final JTextField endField = new JTextField("100");
    private final JBTN resetBtn = new JBTN(0, "easevisreset");
    private final JBTN reloadBtn = new JBTN(0, "easevisreload");
    private final JL help = new JL(0, "easevishelp");
    private final JL variantLabel = new JL(0, "easevisvariant");
    private final JComboBox<String> variantBox = new JComboBox<String>();
    private final JCB invertParam = new JCB(0, "easevisinvert");

    private final JL previewModeLabel = new JL(0, "easevispreviewmode");
    private final JComboBox<String> previewModeBox = new JComboBox<String>(new String[]{
        Page.get(0, "easevismode0"), Page.get(0, "easevismode1"),
        Page.get(0, "easevismode2"), Page.get(0, "easevismode3")});
    private final JL previewModeHint = new JL(0, "easevispreviewmodehint");
    private int previewMode = 0;

    private final JL previewSection = new JL(0, "easevispreviewsection");
    private final JBTN previewPlay = new JBTN(0, "easevispreviewpause");
    private final JBTN previewReplay = new JBTN(0, "easevispreviewreplay");
    private final JL previewSpeedLabel = new JL(0, "easevispreviewspeed");
    private final JComboBox<String> previewSpeedBox = new JComboBox<String>(new String[]{
            "0.5\u00d7", "1\u00d7", "2\u00d7"});
    private final JCB previewLoop = new JCB(0, "easevispreviewloop");
    private final JSlider previewSlider = new JSlider(0, 30, 0);
    private final JL previewFrameLabel = new JL(0, "easevispreviewframe");
    private final JL previewFrameValue = new JL(0, "easevispreviewframevalue");
    private final JL previewHint = new JL(0, "easevispreviewhint");
    private float previewPos = 0.0f;
    private boolean previewPlaying = true;
    private int previewSpeedPct = 100;
    private boolean previewLoopOn = true;
    private boolean previewSliderUpdating = false;
    private javax.swing.Timer previewTimer;
    private final MaanimEasingCanvas canvas;

    private AnimCE sourceAnim;
    private MaAnim sourceMa;
    private Part sourcePart;
    private String sourceName = "";
    private int sourceRow = -1;
    private int[] sourceSegRows = new int[0];
    private int sourceSegPos = -1;
    private boolean loading;
    private int ease = EASE_EXP;
    private int param = 1;
    private int frames = 30;
    private int startValue = 0;
    private int endValue = 100;
    private int variant = 0;
    private boolean invertHyp = false;

    public MaanimEasingPage(Page p) {
        super(p);
        this.canvas = new MaanimEasingCanvas(this);
        this.ini();
        this.refreshControls();
    }

    public MaanimEasingPage(Page p, AnimCE anim, MaAnim ma, Part part, int row, String animName) {
        super(p);
        this.sourceAnim = anim;
        this.sourceMa = ma;
        this.sourceName = animName == null ? "" : animName;
        this.sourcePart = part;
        this.canvas = new MaanimEasingCanvas(this);
        this.ini();
        this.initSource(row);
    }

    private void ini() {
        this.add(this.back);
        this.add(this.title);
        this.add(this.sourceSection);
        this.add(this.sourceSummary);
        this.add(this.prevBtn);
        this.add(this.nextBtn);
        this.add(this.easeSection);
        this.add(this.easeLabel);
        this.add(this.easeBox);
        this.add(this.paramLabel);
        this.add(this.paramSlider);
        this.add(this.paramValue);
        this.add(this.framesLabel);
        this.add(this.framesSlider);
        this.add(this.framesValue);
        this.add(this.startLabel);
        this.add(this.startField);
        this.add(this.endLabel);
        this.add(this.endField);
        this.add(this.resetBtn);
        this.add(this.reloadBtn);
        this.add(this.help);
        this.add(this.variantLabel);
        this.add(this.variantBox);
        this.add(this.invertParam);
        this.add(this.previewModeLabel);
        this.add(this.previewModeBox);
        this.add(this.previewModeHint);
        this.add(this.previewSection);
        this.add(this.previewPlay);
        this.add(this.previewReplay);
        this.add(this.previewSpeedLabel);
        this.add(this.previewSpeedBox);
        this.add(this.previewLoop);
        this.add(this.previewSlider);
        this.add(this.previewFrameLabel);
        this.add(this.previewFrameValue);
        this.add(this.previewHint);
        this.add(this.canvas);

        this.styleSlider(this.paramSlider);
        this.styleSlider(this.framesSlider);
        this.styleSlider(this.previewSlider);
        this.easeBox.setFocusable(false);
        this.easeBox.setMaximumRowCount(5);
        this.previewSpeedBox.setFocusable(false);
        this.previewModeBox.setFocusable(false);
        this.previewSpeedBox.setSelectedIndex(1);
        this.previewLoop.setSelected(true);

        this.back.setLnr(a -> this.changePanel(this.getFront()));
        this.prevBtn.setLnr(a -> this.stepSource(-1));
        this.nextBtn.setLnr(a -> this.stepSource(1));
        this.easeBox.addActionListener(a -> {
            if (this.loading)
                return;
            this.ease = Math.max(0, Math.min(4, this.easeBox.getSelectedIndex()));
            this.variant = 0;
            this.previewPos = 0.0f;
            this.previewPlaying = true;
            this.configureParamForEase(true);
            this.populateVariants();
            this.pushState();
        });
        this.variantBox.addActionListener(a -> {
            if (this.loading)
                return;
            this.variant = Math.max(0, this.variantBox.getSelectedIndex());
            this.pushState();
        });
        this.invertParam.addActionListener(a -> {
            if (this.loading)
                return;
            this.invertHyp = this.invertParam.isSelected();
            this.pushState();
        });
        this.paramSlider.addChangeListener(a -> {
            if (this.loading)
                return;
            this.param = this.paramSlider.getValue();
            this.paramValue.setText("p = " + this.param);
            this.pushState();
        });
        this.framesSlider.addChangeListener(a -> {
            if (this.loading)
                return;
            this.frames = Math.max(1, this.framesSlider.getValue());
            this.framesValue.setText(this.frames + " f");
            this.pushState();
        });
        ActionListener applyValues = a -> {
            if (this.loading)
                return;
            this.applyValueFields();
            this.pushState();
        };
        this.startField.addActionListener(applyValues);
        this.endField.addActionListener(applyValues);
        this.resetBtn.setLnr(a -> this.resetLab());
        this.reloadBtn.setLnr(a -> this.reloadSourceSegment());
        this.previewPlay.setLnr(a -> this.togglePreview());
        this.previewReplay.setLnr(a -> this.replayPreview());
        this.previewLoop.addActionListener(a -> {
            if (!this.loading)
                this.previewLoopOn = this.previewLoop.isSelected();
        });
        this.previewSpeedBox.addActionListener(a -> {
            if (this.loading)
                return;
            int idx = this.previewSpeedBox.getSelectedIndex();
            this.previewSpeedPct = idx == 0 ? 50 : (idx == 2 ? 200 : 100);
        });
        this.previewSlider.addChangeListener(a -> {
            if (this.loading || this.previewSliderUpdating)
                return;
            this.scrubPreviewFrame(this.previewSlider.getValue());
        });
        this.previewTimer = new javax.swing.Timer(33, e -> this.previewTick());
        this.previewTimer.setRepeats(true);
        this.previewModeBox.addActionListener(a -> {
            if (this.loading)
                return;
            this.previewMode = Math.max(0, Math.min(3, this.previewModeBox.getSelectedIndex()));
            this.canvas.setPreviewMode(this.previewMode);
            this.canvas.repaint();
            this.updatePreviewUi();
        });

        AnimTip.set(this.prevBtn, "tip_easevisprev");
        AnimTip.set(this.nextBtn, "tip_easevisnext");
        AnimTip.set(this.easeBox, "tip_easevisease");
        AnimTip.set(this.paramSlider, "tip_easevisparam");
        AnimTip.set(this.framesSlider, "tip_easevisframes");
        AnimTip.set(this.startField, "tip_easevisstartend");
        AnimTip.set(this.endField, "tip_easevisstartend");
        AnimTip.set(this.resetBtn, "tip_easevisreset");
        AnimTip.set(this.reloadBtn, "tip_easevisreload");
        AnimTip.set(this.variantBox, "tip_easevisvariant");
        AnimTip.set(this.invertParam, "tip_easevisinvert");
        AnimTip.set(this.previewPlay, "tip_easevisplay");
        AnimTip.set(this.previewReplay, "tip_easevisreplay");
        AnimTip.set(this.previewSpeedBox, "tip_easevisspeed");
        AnimTip.set(this.previewLoop, "tip_easevisloop");
        AnimTip.set(this.previewSlider, "tip_easevisscrub");
        AnimTip.set(this.previewModeBox, "tip_easevismode");
        AnimTip.set(this.previewModeLabel, "tip_easevismode");
        this.help.setToolTipText(Page.get(0, "tip_easevishelp"));
        this.previewHint.setToolTipText(Page.get(0, "easevispreviewhint"));
        this.previewModeHint.setToolTipText(Page.get(0, "easevispreviewmodehint"));
        this.sourceSummary.setToolTipText(Page.get(0, "easevispreviewmodehint"));

        this.help.setText(Page.get(0, "easevishelpshort"));
        this.previewHint.setText(Page.get(0, "easevispreviewhintshort"));
        this.previewModeHint.setText(Page.get(0, "easevispreviewmodehintshort"));
        this.canvas.setPreviewMode(this.previewMode);
        this.canvas.setAnimCE(this.sourceAnim);
        this.refreshControls();
    }

    private static void styleSlider(JSlider s) {
        s.setOpaque(false);
        s.setFocusable(false);
    }

    @Override
    protected javax.swing.JButton getBackButton() {
        return this.back;
    }

    private void initSource(int row) {
        if (this.sourceMa == null) {
            this.sourcePart = null;
            this.sourceSegRows = new int[0];
            this.sourceSegPos = -1;
            this.refreshControls();
            return;
        }
        if (this.sourcePart == null) {

            for (int i = 0; i < this.sourceMa.n; ++i) {
                Part p = this.sourceMa.parts[i];
                if (p != null && p.moves != null && p.moves.length >= 2) {
                    this.sourcePart = p;
                    break;
                }
            }
        }
        this.collectSourceRows();
        this.sourceSegPos = 0;
        if (this.sourceSegRows.length > 0) {
            int want = Math.max(0, row);
            int best = 0;
            for (int i = 0; i < this.sourceSegRows.length; ++i) {
                if (this.sourceSegRows[i] <= want)
                    best = i;
            }
            this.sourceSegPos = best;
        }
        this.applySourceSegment(true);
    }

    private void collectSourceRows() {
        try {
            Part p = this.sourcePart;
            if (p == null || p.moves == null || p.moves.length < 2) {
                this.sourceSegRows = new int[0];
                return;
            }
            int count = 0;
            int[] tmp = new int[p.moves.length];
            for (int i = 0; i + 1 < p.moves.length; ++i) {
                if (p.moves[i + 1][0] > p.moves[i][0])
                    tmp[count++] = i;
            }
            this.sourceSegRows = new int[count];
            System.arraycopy(tmp, 0, this.sourceSegRows, 0, count);
        } catch (Throwable th) {
            this.sourceSegRows = new int[0];
        }
    }

    private void stepSource(int dir) {
        if (this.sourceSegRows.length == 0)
            return;
        this.sourceSegPos = Math.floorMod(this.sourceSegPos + dir, this.sourceSegRows.length);
        this.applySourceSegment(true);
    }

    private void reloadSourceSegment() {
        this.applySourceSegment(true);
    }

    private int sourceRowIndex() {
        if (this.sourceSegPos < 0 || this.sourceSegPos >= this.sourceSegRows.length)
            return -1;
        return this.sourceSegRows[this.sourceSegPos];
    }

    private void applySourceSegment(boolean resetControls) {
        this.previewPos = 0.0f;
        this.previewPlaying = true;
        this.reloadBtn.setEnabled(this.sourcePart != null && this.sourceSegRows.length > 0);
        this.prevBtn.setEnabled(this.sourceSegRows.length > 1);
        this.nextBtn.setEnabled(this.sourceSegRows.length > 1);
        int row = this.sourceRowIndex();
        if (row < 0 || this.sourcePart == null || this.sourcePart.moves == null) {
            this.sourceSummary.setText(Page.get(0, "easevissourcenone"));
            this.canvas.setSource(this.sourceName, this.sourceMa, this.sourcePart, -1);
            this.refreshControls();
            return;
        }
        this.sourceRow = row;
        this.sourceSummary.setText(this.sourceAnimName() + " / " + this.safePartName()
                + "  [" + (this.sourceSegPos + 1) + "/" + this.sourceSegRows.length + "]");
        this.canvas.setSource(this.sourceName, this.sourceMa, this.sourcePart, row);
        if (resetControls) {
            int[] mv = this.sourcePart.moves[row];
            int[] nx = this.sourcePart.moves[row + 1];
            this.ease = Math.max(0, Math.min(4, mv[2]));
            this.param = mv[3];
            this.startValue = mv[1];
            this.endValue = nx[1];
            this.frames = Math.max(1, nx[0] - mv[0]);
            this.variant = 0;
            this.loading = true;
            try {
                this.easeBox.setSelectedIndex(this.ease);
                this.configureParamForEase(false);
                this.framesSlider.setMaximum(Math.max(120, this.frames));
                this.framesSlider.setValue(this.frames);
                this.framesValue.setText(this.frames + " f");
                this.startField.setText(String.valueOf(this.startValue));
                this.endField.setText(String.valueOf(this.endValue));
            } finally {
                this.loading = false;
            }
            this.populateVariants();
        }
        this.pushState();
    }

    private String sourceAnimName() {
        return this.sourceName == null || this.sourceName.isEmpty() ? "maanim" : this.sourceName;
    }

    private String safePartName() {
        if (this.sourcePart == null)
            return "?";
        String s = this.sourcePart.name;
        if (s == null || s.isEmpty())
            return "part " + this.sourcePart.ints[0];
        s = s.replaceAll("<[^>]*>", "").replaceAll("\\s+", " ").trim();
        return s.isEmpty() ? ("part " + this.sourcePart.ints[0]) : s;
    }

    private void configureParamForEase(boolean defaults) {
        int min, max, value;
        if (this.ease == EASE_NONE || this.ease == EASE_POLY) {
            min = -1;
            max = 1;
            value = 0;
        } else if (this.ease == EASE_INSTANT) {
            min = -16;
            max = 16;
            value = 4;
        } else if (this.ease == EASE_EXP) {
            min = -16;
            max = 16;
            value = 1;
        } else {
            min = -1;
            max = 1;
            value = 0;
        }
        if (!defaults && this.param >= min && this.param <= max) {
            value = this.param;
        } else if (!defaults) {
            min = Math.min(min, this.param);
            max = Math.max(max, this.param);
            value = this.param;
        }
        this.loading = true;
        try {
            this.paramSlider.setMinimum(min);
            this.paramSlider.setMaximum(max);
            this.paramSlider.setValue(value);
            this.param = value;
            this.paramValue.setText("p = " + this.param);
            boolean en = this.ease != EASE_NONE && this.ease != EASE_POLY;
            this.paramSlider.setEnabled(en);
            this.paramValue.setEnabled(en);
        } finally {
            this.loading = false;
        }
    }

    private void applyValueFields() {
        try {
            this.startValue = Integer.parseInt(this.startField.getText().trim());
        } catch (Throwable th) {
            this.startField.setText(String.valueOf(this.startValue));
        }
        try {
            this.endValue = Integer.parseInt(this.endField.getText().trim());
        } catch (Throwable th) {
            this.endField.setText(String.valueOf(this.endValue));
        }
        this.startValue = Math.max(-99999, Math.min(99999, this.startValue));
        this.endValue = Math.max(-99999, Math.min(99999, this.endValue));
        this.startField.setText(String.valueOf(this.startValue));
        this.endField.setText(String.valueOf(this.endValue));
    }

    private void refreshControls() {
        this.loading = true;
        try {
            this.easeBox.setSelectedIndex(this.ease);
            this.paramSlider.setMaximum(Math.max(16, Math.abs(this.param)));
            this.paramSlider.setMinimum(Math.min(-16, -Math.abs(this.param)));
            if (this.param >= this.paramSlider.getMinimum() && this.param <= this.paramSlider.getMaximum())
                this.paramSlider.setValue(this.param);
            this.paramValue.setText("p = " + this.param);
            this.framesSlider.setMaximum(Math.max(120, this.frames));
            this.framesSlider.setValue(this.frames);
            this.framesValue.setText(this.frames + " f");
            this.startField.setText(String.valueOf(this.startValue));
            this.endField.setText(String.valueOf(this.endValue));
            boolean src = this.sourcePart != null && this.sourceRowIndex() >= 0;
            this.reloadBtn.setEnabled(src);
            this.prevBtn.setEnabled(src && this.sourceSegRows.length > 1);
            this.nextBtn.setEnabled(src && this.sourceSegRows.length > 1);
            if (!src)
                this.sourceSummary.setText(Page.get(0, "easevissourcenone"));
        } finally {
            this.loading = false;
        }
        this.populateVariants();
        this.pushState();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        this.syncPreviewTimer();
    }

    @Override
    public void removeNotify() {
        if (this.previewTimer != null)
            this.previewTimer.stop();
        super.removeNotify();
    }

    private void syncPreviewTimer() {
        if (this.previewTimer == null)
            return;
        try {
            if (this.previewPlaying && this.isDisplayable()) {
                if (!this.previewTimer.isRunning())
                    this.previewTimer.start();
            } else {
                this.previewTimer.stop();
            }
        } catch (Throwable th) {
        }
    }

    private void previewTick() {
        if (!this.previewPlaying)
            return;
        this.advancePreview((float)this.previewSpeedPct / 100.0f);
    }

    void advancePreview(float delta) {
        if (!(delta > 0.0f))
            return;
        float fr = (float)Math.max(1, this.frames);
        float np = this.previewPos + delta;
        if (np >= fr) {
            if (this.previewLoopOn) {
                np = np % fr;
                if (np >= fr)
                    np = 0.0f;
            } else {
                np = fr;
                this.previewPlaying = false;
                this.syncPreviewTimer();
            }
        }
        this.previewPos = Math.max(0.0f, Math.min(fr, np));
        this.updatePreviewUi();
        this.canvas.repaint();
    }

    public void setPreviewFrame(int frame) {
        this.previewPos = Math.max(0.0f, Math.min((float)Math.max(1, this.frames), (float)frame));
        this.updatePreviewUi();
        this.canvas.repaint();
    }

    public void scrubPreviewFrame(int frame) {
        if (this.previewPlaying) {
            this.previewPlaying = false;
            this.syncPreviewTimer();
        }
        this.setPreviewFrame(frame);
    }

    private void togglePreview() {
        if (this.previewPlaying) {
            this.previewPlaying = false;
        } else {
            if (this.previewPos >= (float)this.frames)
                this.previewPos = 0.0f;
            this.previewPlaying = true;
        }
        this.syncPreviewTimer();
        this.updatePreviewUi();
        this.canvas.repaint();
    }

    private void replayPreview() {
        this.previewPos = 0.0f;
        this.previewPlaying = true;
        this.syncPreviewTimer();
        this.updatePreviewUi();
        this.canvas.repaint();
    }

    private void updatePreviewUi() {
        int fr = Math.max(1, this.frames);
        int cur = Math.max(0, Math.min(fr, Math.round(this.previewPos)));
        this.previewSliderUpdating = true;
        try {
            this.previewSlider.setMaximum(Math.max(1, this.frames));
            if (this.previewSlider.getValue() != cur)
                this.previewSlider.setValue(cur);
        } catch (Throwable th) {
        } finally {
            this.previewSliderUpdating = false;
        }
        try {
            this.previewFrameValue.setText(cur + " / " + this.frames);
            this.previewPlay.setText(Page.get(0, this.previewPlaying ? "easevispreviewpause"
                    : "easevispreviewplay"));
        } catch (Throwable th) {
        }
        this.canvas.setPreviewPos(this.previewPos);
    }

    private void resetLab() {
        this.ease = EASE_EXP;
        this.param = 1;
        this.frames = 30;
        this.startValue = 0;
        this.endValue = 100;
        this.variant = 0;
        this.invertHyp = false;
        this.previewPos = 0.0f;
        this.previewPlaying = true;
        this.loading = true;
        try {
            this.easeBox.setSelectedIndex(this.ease);
            this.configureParamForEase(false);
            this.framesSlider.setMaximum(120);
            this.framesSlider.setValue(this.frames);
            this.framesValue.setText(this.frames + " f");
            this.startField.setText("0");
            this.endField.setText("100");
            this.invertParam.setSelected(false);
        } finally {
            this.loading = false;
        }
        this.populateVariants();
        this.pushState();
    }

    public void applySweepParam(int value) {
        if (this.ease == EASE_NONE || this.ease == EASE_POLY)
            return;
        this.param = value;
        this.loading = true;
        try {
            if (value < this.paramSlider.getMinimum())
                this.paramSlider.setMinimum(value);
            if (value > this.paramSlider.getMaximum())
                this.paramSlider.setMaximum(value);
            this.paramSlider.setValue(value);
            this.paramValue.setText("p = " + this.param);
        } finally {
            this.loading = false;
        }
        this.pushState();
    }

    public void applyVariant(int index) {
        String[] names = variantNames(this.ease);
        if (index < 0 || index >= names.length)
            return;
        this.variant = index;
        this.loading = true;
        try {
            this.variantBox.setSelectedIndex(index);
        } finally {
            this.loading = false;
        }
        this.pushState();
    }

    public static String[] variantNames(int ease) {
        switch (ease) {
            case EASE_NONE:
                return new String[]{"BCU: f(t) = t", "smoothstep 3t² − 2t³", "cosine in-out (1 − cos πt) / 2"};
            case EASE_INSTANT:
                return new String[]{"BCU: floor(t·p) / p", "hold 0 → 1 at t = 1", "linear t"};
            case EASE_EXP:
                return new String[]{"BCU: 1 − √(1 − t^p)   (p ≥ 0)", "ease-in power t^p",
                        "sine ease-in 1 − cos(πt/2)", "quadratic in-out"};
            case EASE_POLY:
                return new String[]{"BCU: Lagrange over ease=3 segment", "smoothstep 3t² − 2t³",
                        "cosine in-out (1 − cos πt) / 2"};
            default:
                return new String[]{"BCU: sine family (p>0 in / p<0 out / p=0 in-out)",
                        "sine in-out (1 − cos πt) / 2", "sine ease-in 1 − cos(πt/2)",
                        "sine ease-out sin(πt/2)"};
        }
    }

    public static float variantAt(int ease, int variant, float raw, int param, boolean invertHyp) {
        float t = clamp01(raw);
        if (variant <= 0)
            return ease == EASE_POLY ? t : easeT(ease, t, param);
        int p = invertHyp ? -param : param;
        switch (ease) {
            case EASE_NONE:
                if (variant == 1)
                    return t * t * (3.0f - 2.0f * t);
                return 0.5f * (1.0f - (float) Math.cos(Math.PI * t));
            case EASE_INSTANT:
                if (variant == 1)
                    return t >= 1.0f ? 1.0f : 0.0f;
                return t;
            case EASE_EXP:
                if (variant == 1) {
                    float e = p > 0 ? p : 1;
                    return (float) Math.pow(t, e);
                }
                if (variant == 2)
                    return 1.0f - (float) Math.cos(Math.PI * t / 2.0);
                return t < 0.5f ? 2.0f * t * t : 1.0f - (-2.0f * t + 2.0f) * (-2.0f * t + 2.0f) / 2.0f;
            case EASE_POLY:
                if (variant == 1)
                    return t * t * (3.0f - 2.0f * t);
                return 0.5f * (1.0f - (float) Math.cos(Math.PI * t));
            default:
                if (variant == 1)
                    return 0.5f * (1.0f - (float) Math.cos(Math.PI * t));
                if (variant == 2)
                    return 1.0f - (float) Math.cos(Math.PI * t / 2.0);
                return (float) Math.sin(Math.PI * t / 2.0);
        }
    }

    private void populateVariants() {
        boolean old = this.loading;
        this.loading = true;
        try {
            String[] names = variantNames(this.ease);
            this.variantBox.removeAllItems();
            for (String n : names)
                this.variantBox.addItem(n);
            if (this.variant < 0 || this.variant >= names.length)
                this.variant = 0;
            this.variantBox.setSelectedIndex(this.variant);
            boolean multi = names.length > 1;
            this.variantLabel.setEnabled(multi);
            this.variantBox.setEnabled(multi);
            this.invertParam.setSelected(this.invertHyp);
            this.invertParam.setEnabled(multi);
        } finally {
            this.loading = old;
        }
    }

    private void pushState() {
        boolean applied = this.sourcePart != null && this.sourceRowIndex() >= 0;
        this.canvas.setState(this.ease, this.param, this.frames, this.startValue, this.endValue, applied,
                this.variant, this.invertHyp);
        float pf = (float)Math.max(1, this.frames);
        if (this.previewPos > pf)
            this.previewPos = pf;
        this.updatePreviewUi();
        this.syncPreviewTimer();
    }

    public static float clamp01(float v) {
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }

    public static float easeT(int ease, float raw, int param) {
        if (ease == EASE_NONE)
            return raw;
        if (ease == EASE_INSTANT) {
            if (param == 0)
                return 0.0f;
            return (float)(Math.floor((double)raw * (double)param) / (double)param);
        }
        if (ease == EASE_EXP) {
            float p = param != 0 ? (float)param : 1.0f;
            float t = clamp01(raw);
            float f;
            if (p >= 0.0f)
                f = (float)(1.0 - Math.sqrt(Math.max(0.0, 1.0 - Math.pow(t, p))));
            else
                f = (float)Math.sqrt(Math.max(0.0, 1.0 - Math.pow(1.0 - (double)t, -p)));
            return Float.isNaN(f) ? raw : f;
        }
        if (ease == EASE_SIN) {
            if (param > 0)
                return (float)(1.0 - Math.cos((double)raw * Math.PI / 2.0));
            if (param < 0)
                return (float)Math.sin((double)raw * Math.PI / 2.0);
            return (float)((1.0 - Math.cos((double)raw * Math.PI)) / 2.0);
        }
        return 1.0f;
    }

    public static float easeTForTrack(int ease, float raw, int param, int trackType) {
        if (trackType == 13 || trackType == 14)
            return 0.0f;
        return easeT(ease, raw, param);
    }

    public static int applyValue(int trackType, int v0, int v1, float ti) {
        if (trackType == 0 || trackType == 1)
            return v0;
        if ((trackType == 2 || trackType == 4 || trackType == 5) && v1 < v0)
            return (int)Math.ceil((float)(v1 - v0) * ti + (float)v0);
        return v0 + (int)((float)(v1 - v0) * ti);
    }

    public static int evalValue(int trackType, int v0, int v1, int ease, int param, float raw) {
        if (trackType == 0 || trackType == 1)
            return v0;
        float ti = easeTForTrack(ease, raw, param, trackType);
        if (Float.isNaN(ti))
            ti = raw;
        return applyValue(trackType, v0, v1, ti);
    }

    public static int ease3Value(Part part, int row, int frame) {
        if (part == null || part.moves == null || part.moves.length < 2)
            return 0;
        int low = row;
        int high = row;
        int j = row - 1;
        while (j >= 0) {
            if (part.moves[j][2] != 3)
                break;
            low = j--;
        }
        j = row + 1;
        while (j < part.moves.length) {
            high = j;
            if (part.moves[j][2] != 3)
                break;
            ++j;
        }
        double sum = 0.0;
        for (int j2 = low; j2 <= high; ++j2) {
            double val = (double)part.moves[j2][1] * 4096.0;
            for (int k = low; k <= high; ++k) {
                if (j2 != k) {
                    val *= (double)(frame - part.moves[k][0])
                            / (double)(part.moves[j2][0] - part.moves[k][0]);
                }
            }
            sum += val;
        }
        return (int)(sum / 4096.0);
    }

    public static int polyEval(float[] xs, int[] ys, float frame) {
        if (xs == null || ys == null || xs.length != ys.length || xs.length == 0)
            return 0;
        double sum = 0.0;
        for (int i = 0; i < xs.length; ++i) {
            double val = ys[i];
            for (int k = 0; k < xs.length; ++k) {
                if (k != i) {
                    if (Math.abs(xs[i] - xs[k]) < 1e-6f)
                        continue;
                    val *= (double)(frame - xs[k]) / (double)(xs[i] - xs[k]);
                }
            }
            sum += val;
        }
        return (int)Math.round(sum);
    }

    public static String trackName(int t) {
        switch (t) {
            case 0: return "parent";
            case 1: return "id";
            case 2: return "image";
            case 3: return "z-order";
            case 4: return "pos.x";
            case 5: return "pos.y";
            case 6: return "pivot.x";
            case 7: return "pivot.y";
            case 8: return "scale";
            case 9: return "scale.x";
            case 10: return "scale.y";
            case 11: return "angle";
            case 12: return "opacity";
            case 13: return "flip H";
            case 14: return "flip V";
            case 50: case 51: case 52: case 53: case 54: return "extend";
            default: return "track " + t;
        }
    }

    private static String easeFallback(int e) {
        switch (e) {
            case 0: return "0 None";
            case 1: return "1 Instant";
            case 2: return "2 Exponential";
            case 3: return "3 Polynomial";
            default: return "4 Sinusoidal";
        }
    }

    static String easeName(int e) {
        String s = Page.get(0, "easevisease" + e);
        if (s == null || s.isEmpty() || s.equals("easevisease" + e))
            return easeFallback(e);
        return s;
    }

    public int getPreviewMode() {
        return this.previewMode;
    }

    public void setPreviewMode(int mode) {
        this.previewMode = Math.max(0, Math.min(3, mode));
        boolean old = this.loading;
        this.loading = true;
        try {
            this.previewModeBox.setSelectedIndex(this.previewMode);
        } finally {
            this.loading = old;
        }
        this.canvas.setPreviewMode(this.previewMode);
        this.canvas.repaint();
        this.updatePreviewUi();
    }

    @Override
    public void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        Page.set(this.back, x, y, 0, 0, 200, 50);
        Page.set(this.title, x, y, 220, 0, 1200, 50);
        Page.set(this.sourceSection, x, y, 40, 70, 560, 36);
        Page.set(this.sourceSummary, x, y, 40, 110, 560, 34);
        Page.set(this.prevBtn, x, y, 40, 150, 270, 44);
        Page.set(this.nextBtn, x, y, 320, 150, 260, 44);
        Page.set(this.easeSection, x, y, 40, 210, 560, 36);
        Page.set(this.easeLabel, x, y, 40, 254, 180, 40);
        Page.set(this.easeBox, x, y, 230, 254, 370, 40);
        Page.set(this.paramLabel, x, y, 40, 304, 180, 40);
        Page.set(this.paramSlider, x, y, 230, 308, 250, 32);
        Page.set(this.paramValue, x, y, 490, 304, 110, 40);
        Page.set(this.framesLabel, x, y, 40, 354, 180, 40);
        Page.set(this.framesSlider, x, y, 230, 358, 250, 32);
        Page.set(this.framesValue, x, y, 490, 354, 110, 40);
        Page.set(this.startLabel, x, y, 40, 404, 180, 40);
        Page.set(this.startField, x, y, 230, 404, 150, 40);
        Page.set(this.endLabel, x, y, 400, 404, 100, 40);
        Page.set(this.endField, x, y, 510, 404, 90, 40);
        Page.set(this.resetBtn, x, y, 40, 458, 270, 44);
        Page.set(this.reloadBtn, x, y, 320, 458, 260, 44);
        Page.set(this.help, x, y, 40, 516, 560, 70);
        Page.set(this.variantLabel, x, y, 40, 604, 180, 40);
        Page.set(this.variantBox, x, y, 230, 604, 370, 40);
        Page.set(this.invertParam, x, y, 40, 654, 560, 40);

        Page.set(this.previewSection, x, y, 40, 708, 560, 36);
        Page.set(this.previewPlay, x, y, 40, 748, 270, 44);
        Page.set(this.previewReplay, x, y, 320, 748, 260, 44);
        Page.set(this.previewSpeedLabel, x, y, 40, 800, 180, 40);
        Page.set(this.previewSpeedBox, x, y, 230, 800, 370, 40);
        Page.set(this.previewLoop, x, y, 40, 846, 560, 40);
        Page.set(this.previewSlider, x, y, 40, 892, 560, 32);
        Page.set(this.previewFrameLabel, x, y, 40, 932, 160, 40);
        Page.set(this.previewFrameValue, x, y, 210, 932, 200, 40);
        Page.set(this.previewHint, x, y, 40, 978, 560, 110);

        Page.set(this.previewModeLabel, x, y, 40, 1094, 180, 36);
        Page.set(this.previewModeBox, x, y, 230, 1094, 370, 36);
        Page.set(this.previewModeHint, x, y, 40, 1134, 560, 40);
        Page.set(this.canvas, x, y, 640, 70, 1620, 1140);
    }
}
