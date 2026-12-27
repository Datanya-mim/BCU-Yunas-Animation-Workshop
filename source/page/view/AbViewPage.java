
package page.view;

import common.CommonStatic;
import common.pack.Source;
import common.util.anim.AnimCE;
import common.util.anim.AnimD;
import common.util.anim.AnimI;
import common.util.anim.AnimU;
import common.util.anim.EAnimI;
import io.BCUWriter;
import java.awt.Canvas;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.io.File;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Hashtable;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import main.Opts;
import main.Timer;
import page.JBTN;
import page.JTF;
import page.JTG;
import page.MainLocale;
import page.Page;
import page.anim.AnimExportUi;
import page.anim.AnimGifExportDialog;
import page.anim.AnimGifExporter;
import page.anim.EditHead;
import page.anim.EffectAnimExportDialog;
import page.anim.ImgCutEditPage;
import page.awt.BBBuilder;
import page.view.ViewBox;
import utilpc.OutlineText;

public abstract class AbViewPage
extends Page {
    private static final long serialVersionUID = 1L;
    private static final float res = 0.95f;
    private final JBTN back = new JBTN(0, "back");
    protected final JBTN copy = new JBTN(0, "copy");
    private final JList<String> jlt = new JList();
    private final JScrollPane jspt = new JScrollPane(this.jlt);
    private final JSlider jst = new JSlider(100, 900);
    private final JSlider jtl = new JSlider();
    private final JTG pau = new JTG(0, "pause");
    private final JBTN nex = new JBTN(0, "nextf");
    private final JTG gif = new JTG(0, "gif");
    private final JTG mp4 = new JTG(0, "expmp4");
    private final JBTN png = new JBTN(0, "png");

    private final JBTN animExport = new JBTN(0, "animexportbtn");
    private AnimGifExportDialog exportDialog;

    private EffectAnimExportDialog effectExportDialog;
    protected final JBTN camres = new JBTN(0, "rescam");
    protected final JTG larges = new JTG(0, "larges");
    private final JLabel jlsc = new OutlineText.Label(MainLocale.getLoc(0, "zoom"));
    private final JTF jtfs = new JTF();
    protected final ViewBox vb;
    private ViewBox.Loader loader = null;
    protected boolean pause;
    private boolean changingT;
    private boolean changingtl;
    private boolean focusOn = false;
    private final DecimalFormat df = new DecimalFormat("#.##");

    protected AbViewPage(Page p) {
        this(p, page.awt.AWTBBB.INS.getViewBox());
    }

    protected AbViewPage(Page p, ViewBox box) {
        super(p);
        this.vb = box;
    }

    protected void enabler(boolean b) {
        this.pau.setEnabled(b);
        this.back.setEnabled(b);
        this.copy.setEnabled(b);
        this.jlt.setEnabled(b);
        this.jst.setEnabled(b);
        this.jtl.setEnabled(b && this.pause);
        this.nex.setEnabled(b && this.pause);
        this.gif.setEnabled(b);
        this.mp4.setEnabled(b);
        this.png.setEnabled(b && this.pause);
        this.animExport.setEnabled(b);
    }

    @Override
    protected JButton getBackButton() {
        return this.back;
    }

    @Override
    protected void exit() {
        this.closeExportDialog();
        Timer.p = CommonStatic.getConfig().performanceModeAnimation ? 16 : 33;
    }

    @Override
    protected void mouseDragged(MouseEvent e) {
        if (e.getSource() == this.vb) {
            this.vb.mouseDragged(e);
        }
    }

    @Override
    protected void mousePressed(MouseEvent e) {
        if (e.getSource() == this.vb) {
            this.vb.mousePressed(e);
        }
    }

    @Override
    protected void mouseReleased(MouseEvent e) {
        if (e.getSource() == this.vb) {
            this.vb.mouseReleased(e);
        }
    }

    @Override
    protected void mouseWheel(MouseEvent e) {
        if (!(e.getSource() instanceof ViewBox)) {
            return;
        }
        MouseWheelEvent mwe = (MouseWheelEvent)e;
        float d = (float)mwe.getPreciseWheelRotation();
        this.vb.resize((float)Math.pow(0.95f, d));
    }

    protected void preini() {
        this.add(this.back);
        this.add(this.camres);
        this.add(this.copy);
        this.add((java.awt.Component)((Object)this.vb));
        this.add(this.jspt);
        this.add(this.jst);
        this.add(this.pau);
        this.add(this.jtl);
        this.add(this.nex);
        this.add(this.gif);
        this.add(this.png);
        this.add(this.mp4);
        this.add(this.animExport);
        this.add(this.jlsc);
        this.add(this.larges);
        this.add(this.jtfs);
        this.jst.setPaintLabels(true);
        this.jst.setPaintTicks(true);
        this.jst.setMajorTickSpacing(100);
        this.jst.setMinorTickSpacing(25);
        OutlineText.outlineLabels(this.jst);
        this.jst.setValue(Timer.p * 100 / 33);
        this.jtl.setEnabled(false);
        this.jtl.setPaintTicks(true);
        this.jtl.setPaintLabels(true);
        this.png.setEnabled(false);
        this.animExport.setEnabled(false);
        AnimExportUi.configure(this.animExport);
        this.addListener();
    }

    @Override
    protected void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        AbViewPage.set(this.back, x, y, 0, 0, 200, 50);
        AbViewPage.set(this.copy, x, y, 250, 0, 200, 50);
        AbViewPage.set(this.larges, x, y, 500, 0, 200, 50);
        if (this.larges.isSelected()) {
            AbViewPage.set((java.awt.Component)((Object)this.vb), x, y, 500, 100, 1600, 1000);
            AbViewPage.set(this.jlsc, x, y, 500, 50, 100, 50);
            AbViewPage.set(this.jtfs, x, y, 600, 50, 150, 50);
            AbViewPage.set(this.camres, x, y, 750, 50, 200, 50);
            AbViewPage.set(this.jtl, x, y, 500, 1100, 1600, 100);
            AbViewPage.set(this.pau, x, y, 500, 1200, 200, 50);
            AbViewPage.set(this.nex, x, y, 700, 1200, 200, 50);
            AbViewPage.set(this.png, x, y, 1500, 1200, 200, 50);
            AbViewPage.set(this.gif, x, y, 1700, 1200, 200, 50);
            AbViewPage.set(this.mp4, x, y, 1900, 1200, 200, 50);

            AbViewPage.set(this.animExport, x, y, 150, 590, 200, 50);
            AbViewPage.set(this.jspt, x, y, 100, 200, 300, 400);
            AbViewPage.set(this.jst, x, y, 0, 0, 0, 0);
        } else {
            AbViewPage.set((java.awt.Component)((Object)this.vb), x, y, 1000, 100, 1000, 600);
            AbViewPage.set(this.jlsc, x, y, 1000, 50, 100, 50);
            AbViewPage.set(this.jtfs, x, y, 1075, 50, 150, 50);
            AbViewPage.set(this.camres, x, y, 1225, 50, 200, 50);
            AbViewPage.set(this.jspt, x, y, 400, 550, 300, 400);
            AbViewPage.set(this.jst, x, y, 1000, 750, 1000, 100);
            AbViewPage.set(this.jtl, x, y, 1000, 900, 1000, 100);
            AbViewPage.set(this.pau, x, y, 1300, 1050, 200, 50);
            AbViewPage.set(this.nex, x, y, 1600, 1050, 200, 50);
            AbViewPage.set(this.png, x, y, 1300, 1150, 200, 50);
            AbViewPage.set(this.gif, x, y, 1600, 1150, 400, 50);
            AbViewPage.set(this.mp4, x, y, 1800, 1050, 200, 50);
            AbViewPage.set(this.animExport, x, y, 720, 440, 260, 50);
        }
        this.jspt.revalidate();
    }

    protected void setAnim(AnimI a) {
        if (!this.changingT) {
            int ind = this.jlt.getSelectedIndex();
            if (ind == -1) {
                ind = 0;
            }
            a.anim.check();
            String[] strs = a.anim.names();
            this.jlt.setListData((String[])strs);
            if (ind >= strs.length) {
                ind = 0;
            }
            this.jlt.setSelectedIndex(ind);
        }
        if (this.jlt.getSelectedIndex() == -1) {
            return;
        }
        this.vb.setEntity(a.getEAnim(a.types()[this.jlt.getSelectedIndex()]));
        this.jtl.setMinimum(0);
        if (CommonStatic.getConfig().performanceModeAnimation) {
            this.jtl.setMaximum(this.vb.getEnt().len() * 2);
        } else {
            this.jtl.setMaximum(this.vb.getEnt().len());
        }
        this.jtl.setLabelTable(null);
        if (this.vb.getEnt().len() <= 50) {
            this.jtl.setMajorTickSpacing(5);
            this.jtl.setMinorTickSpacing(1);
        } else if (this.vb.getEnt().len() <= 200) {
            this.jtl.setMajorTickSpacing(10);
            this.jtl.setMinorTickSpacing(2);
        } else if (this.vb.getEnt().len() <= 1000) {
            this.jtl.setMajorTickSpacing(50);
            this.jtl.setMinorTickSpacing(10);
        } else if (this.vb.getEnt().len() <= 5000) {
            this.jtl.setMajorTickSpacing(250);
            this.jtl.setMinorTickSpacing(50);
        } else {
            this.jtl.setMajorTickSpacing(1000);
            this.jtl.setMinorTickSpacing(200);
        }
        if (CommonStatic.getConfig().performanceModeAnimation) {
            Hashtable<Integer, JLabel> labels = new Hashtable<Integer, JLabel>();
            int f = 0;
            int gap = this.vb.getEnt().len() <= 50 ? 5 : (this.vb.getEnt().len() <= 200 ? 10 : (this.vb.getEnt().len() <= 1000 ? 50 : (this.vb.getEnt().len() <= 5000 ? 250 : 1000)));
            while (f <= this.vb.getEnt().len()) {
                labels.put(f * 2, new JLabel(String.valueOf(f)));
                f += gap;
            }
            this.jtl.setLabelTable(labels);
        }
        OutlineText.outlineLabels(this.jtl);
        this.animExport.setEnabled(a != null);
    }

    @Override
    public synchronized void onTimer(int t) {
        super.onTimer(t);
        if (!this.pause) {
            int steps = EditHead.playTicks();
            while (steps-- > 0)
                this.eupdate();
        }
        this.syncViewerBackground();
        this.vb.paint();
        if (this.loader == null) {
            this.gif.setText(0, "gif");
            this.mp4.setText(0, "expmp4");
        } else {
            JTG alt = this.loader.mp4 ? this.mp4 : this.gif;
            alt.setText(this.loader.getProg());
            if (!alt.isSelected() && alt.isEnabled()) {
                (this.loader.mp4 ? this.gif : this.mp4).setEnabled(true);
            }
            if (!this.gif.isSelected() && this.gif.isEnabled() && !this.mp4.isSelected() && this.mp4.isEnabled()) {
                this.loader = null;
            }
        }
        if (!this.focusOn) {
            this.jtfs.setText(String.valueOf(this.df.format((double)this.vb.getCtrl().siz * 100.0)) + " %");
        }
    }

    protected abstract void updateChoice();

    private void addListener() {
        this.back.addActionListener(arg0 -> this.changePanel(this.getFront()));
        this.camres.setLnr(x -> this.vb.resetPos());
        this.copy.addActionListener(arg0 -> {
            EAnimI ei = this.vb.getEnt();
            if (ei == null || !(ei.anim() instanceof AnimD)) {
                return;
            }
            AnimD eau = (AnimD)ei.anim();
            Source.ResourceLocation rl = ((Enum)eau.types[0]).equals(AnimU.UType.SOUL) ? new Source.ResourceLocation("_local", "new soul anim", Source.BasePath.SOUL) : new Source.ResourceLocation("_local", "new anim", Source.BasePath.ANIM);
            Source.Workspace.validate(rl);
            new AnimCE(rl, eau);
            this.changePanel(new ImgCutEditPage(this.getThis()));
        });
        this.jlt.addListSelectionListener(arg0 -> {
            if (arg0.getValueIsAdjusting()) {
                return;
            }
            this.changingT = true;
            this.updateChoice();
            this.changingT = false;
        });
        this.jst.addChangeListener(arg0 -> {
            if (this.jst.getValueIsAdjusting()) {
                return;
            }
            Timer.p = CommonStatic.getConfig().performanceModeAnimation ? this.jst.getValue() / 100 * 1000 / 60 : this.jst.getValue() / 100 * 1000 / 30;
        });
        this.jtl.addChangeListener(arg0 -> {
            if (this.changingtl || !this.pause) {
                return;
            }
            if (this.vb.getEnt() != null) {
                if (CommonStatic.getConfig().performanceModeAnimation) {
                    this.vb.getEnt().setTime((float)this.jtl.getValue() / 2.0f);
                } else {
                    this.vb.getEnt().setTime(this.jtl.getValue());
                }
            }
        });
        this.pau.addActionListener(arg0 -> {
            this.pause = this.pau.isSelected();
            this.enabler(true);
        });
        this.nex.addActionListener(arg0 -> this.eupdate());
        this.png.addActionListener(arg0 -> {
            String str = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
            File f = new File(CommonStatic.ctx.getBCUFolder(), "./img/" + str + ".png");
            BCUWriter.writeImage(this.vb.getPrev(), f);
        });
        this.animExport.addActionListener(arg0 -> this.openExportDialog());
        this.gif.addActionListener(arg0 -> this.setLoader(false, this.gif.isSelected()));
        this.mp4.addActionListener(arg0 -> this.setLoader(true, this.mp4.isSelected()));
        this.larges.setLnr(x -> {
            this.remove((java.awt.Component)((Object)this.vb));
            this.add((java.awt.Component)((Object)this.vb));
            this.fireDimensionChanged();
        });
        this.jtfs.addFocusListener(new FocusAdapter(){

            @Override
            public void focusGained(FocusEvent e) {
                super.focusGained(e);
                AbViewPage.this.focusOn = true;
            }

            @Override
            public void focusLost(FocusEvent e) {
                super.focusLost(e);
                String text = AbViewPage.this.jtfs.getText();
                float value = CommonStatic.parseFloatN(text) / 100.0f;
                if (value > 0.0f) {
                    AbViewPage.this.vb.getCtrl().siz = value;
                }
                AbViewPage.this.focusOn = false;
            }
        });
    }

    private void setLoader(boolean mp4, boolean start) {
        if (start) {
            this.loader = this.vb.start(mp4);
            this.mp4.setEnabled(mp4);
            this.gif.setEnabled(!mp4);
        } else {
            this.vb.end(mp4 ? this.mp4 : this.gif);
            (mp4 ? this.gif : this.mp4).setEnabled(false);
        }
    }

    public AnimGifExportDialog openExportDialog() {
        try {
            if (this.exportDialog != null) {
                this.exportDialog.toFront();
                this.exportDialog.requestFocus();
                return this.exportDialog;
            }
            if (this.effectExportDialog != null) {
                this.effectExportDialog.toFront();
                this.effectExportDialog.requestFocus();
                return null;
            }
            EAnimI ei = this.vb.getEnt();
            if (ei == null || ei.anim() == null) {
                Opts.pop(AnimExportUi.loc("animlabgifnoframe", "沒有可匯出的動畫"),
                        AnimExportUi.loc("animexporttitle", AnimExportUi.FALLBACK_TITLE));
                return null;
            }

            if (!(ei.anim() instanceof AnimU)) {
                if (ei.anim() instanceof AnimD) {
                    String title = String.valueOf(ei.anim());
                    if (title == null || title.trim().isEmpty() || title.contains("@"))
                        title = "effect";
                    this.effectExportDialog = new EffectAnimExportDialog(this, (AnimD<?, ?>) ei.anim(),
                            title, () -> this.effectExportDialog = null);
                    this.effectExportDialog.setVisible(true);
                    return null;
                }
                Opts.pop(AnimExportUi.loc("animlabgifnoframe", "沒有可匯出的動畫"),
                        AnimExportUi.loc("animexporttitle", AnimExportUi.FALLBACK_TITLE));
                return null;
            }
            AnimU<?> anim = (AnimU<?>) ei.anim();
            int initial = this.jlt.getSelectedIndex();
            if (initial < 0 || initial >= AnimGifExporter.stateNames(anim).length)
                initial = AnimGifExporter.defaultType(anim);
            this.exportDialog = new AnimGifExportDialog(this, anim, AnimExportUi.title(anim, "anim"),
                    initial, () -> this.exportDialog = null);
            this.exportDialog.setVisible(true);
            return this.exportDialog;
        } catch (Throwable th) {
            return null;
        }
    }

    public EffectAnimExportDialog effectExportDialogForTest() {
        return this.effectExportDialog;
    }

    public AnimGifExportDialog exportDialogForTest() {
        return this.exportDialog;
    }

    public JBTN animExportButtonForTest() {
        return this.animExport;
    }

    private void closeExportDialog() {
        try {
            if (this.exportDialog != null) {
                this.exportDialog.dispose();
                this.exportDialog = null;
            }
        } catch (Throwable th) {
        }
        try {
            if (this.effectExportDialog != null) {
                this.effectExportDialog.dispose();
                this.effectExportDialog = null;
            }
        } catch (Throwable th) {
        }
    }

    @Override
    public void removeNotify() {
        this.closeExportDialog();
        super.removeNotify();
    }

    protected void syncViewerBackground() {
        try {
            int c = page.anim.AnimViewerBg.get();

            ((java.awt.Component)this.vb).setBackground(c == -1
                    ? new java.awt.Color(70, 140, 160) : new java.awt.Color(c));
            ViewBox.Conf.white = false;
        } catch (Throwable th) {
        }
    }

    private void eupdate() {
        this.vb.update();
        this.changingtl = true;
        if (this.vb.getEnt() != null) {
            int selection = CommonStatic.getConfig().performanceModeAnimation ? (int)(this.vb.getEnt().ind() * 2.0f) : (int)this.vb.getEnt().ind();
            this.jtl.setValue(selection);
        }
        this.changingtl = false;
    }
}
