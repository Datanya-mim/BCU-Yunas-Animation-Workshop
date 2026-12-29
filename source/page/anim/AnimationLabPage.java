
package page.anim;

import com.jogamp.opengl.GL2;
import com.jogamp.opengl.GLAutoDrawable;
import common.CommonStatic;
import common.system.P;
import common.system.fake.FakeTransform;
import common.util.anim.EAnimD;
import common.util.anim.EAnimI;
import common.util.anim.MaAnim;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import page.JBTN;
import page.JCB;
import page.JL;
import page.JTF;
import page.Page;
import main.MainBCU;

public class AnimationLabPage extends Page {
    private static final long serialVersionUID = 1L;

    private static final int LINT_LIMIT = 40;

    private static final int PROFILE_FRAMES = 16;
    private static final int PROFILE_W = 480;
    private static final int PROFILE_H = 360;
    private static final float[] SPEEDS = {0.25f, 0.5f, 1.0f, 2.0f, 4.0f};
    private static final String[] SPEED_LABELS = {"0.25x", "0.5x", "1x", "2x", "4x"};
    private static final String[] BG_KEYS = {"animlabbggradient", "animlabbgdark", "animlabbglight",
            "animlabbgchecker", "animlabbgviewer"};

    private final JBTN back = new JBTN(0, "back");
    private final JL title = new JL(0, "animlabtitle");
    private final JLabel hint = new JLabel();
    private final JTF catalogSearch = new JTF("");
    private final JComboBox<String> catCombo = new JComboBox<String>();
    private final JLabel catCount = new JLabel(" ");
    private DefaultListModel<AnimCatalog.Entry> catalogModel = new DefaultListModel<AnimCatalog.Entry>();
    private final JList<AnimCatalog.Entry> catalogList = new JList<AnimCatalog.Entry>(this.catalogModel);
    private final JScrollPane catalogScroll = new JScrollPane(this.catalogList);
    private final JBTN prevBtn = new JBTN(0, "animlabprev");
    private final JBTN nextBtn = new JBTN(0, "animlabnext");
    private final JL metaTitle = new JL(0, "animlabmeta");
    private final JTextArea metaArea = new JTextArea();
    private final JScrollPane metaScroll = new JScrollPane(this.metaArea);

    private final JBTN playBtn = new JBTN(0, "animlabplay");
    private final JBTN stepBackBtn = new JBTN(0, "animlabstepback");
    private final JBTN stepFwdBtn = new JBTN(0, "animlabstepfwd");
    private final JSlider frameSlider = new JSlider(0, 0, 0);
    private final JLabel frameLabel = new JLabel("0 / 0");
    private final JLabel speedLabel = new JLabel();
    private final JComboBox<String> speedCombo = new JComboBox<String>();
    private final JCB onionCb = new JCB(0, "animlabonion");
    private final JCB axisCb = new JCB(0, "animlabaxis");
    private final JCB boundsCb = new JCB(0, "animlabbounds");
    private final JLabel bgLabel = new JLabel();
    private final JComboBox<String> bgCombo = new JComboBox<String>();
    private final JLabel zoomLabel = new JLabel();
    private final JSlider zoomSlider = new JSlider(25, 400, 100);
    private final JLabel zoomValue = new JLabel("100%");
    private final JLabel statusLabel = new JLabel(" ");
    private final PreviewPanel preview = new PreviewPanel();

    private final JL typeLabel = new JL(0, "animlabtype");
    private final JComboBox<String> typeCombo = new JComboBox<String>();
    private final JL lintTitle = new JL(0, "animlablint");
    private final JLabel lintSummary = new JLabel(" ");
    private final JLabel lintHint = new JLabel();
    private final DefaultListModel<AnimLint.Issue> lintModel = new DefaultListModel<AnimLint.Issue>();
    private final JList<AnimLint.Issue> lintList = new JList<AnimLint.Issue>(this.lintModel);
    private final JScrollPane lintScroll = new JScrollPane(this.lintList);
    private final JL cacheTitle = new JL(0, "animlabcachetitle");
    private final JLabel cacheInfo = new JLabel(" ");
    private final JBTN clearCacheBtn = new JBTN(0, "animlabclearcache");
    private final JBTN refreshBtn = new JBTN(0, "animlabrefresh");
    private final JL profileTitle = new JL(0, "animlabprofiletitle");
    private final JLabel profileInfo = new JLabel(" ");
    private final JBTN profileBtn = new JBTN(0, "animlabprofile");
    private final JBTN easevisBtn = new JBTN(0, "easevisopen");
    private final JLabel profileHint = new JLabel();
    private final JBTN resetPreviewBtn = new JBTN(0, "animlabreset");
    private final JBTN gifQuickBtn = new JBTN(0, "animlabgifquick");
    private final JBTN gifExportBtn = new JBTN(0, "animlabgifexport");
    private AnimGifExportDialog gifDialog;
    private final JLabel shortcutHint = new JLabel(" ");

    private final List<AnimCatalog.Entry> allEntries = new ArrayList<AnimCatalog.Entry>();
    private final List<AnimCatalog.Entry> viewEntries = new ArrayList<AnimCatalog.Entry>();
    private final List<AnimLint.Issue> issues = new ArrayList<AnimLint.Issue>();
    private AnimCatalog.Entry selectedEntry;
    private EAnimI entity;
    private int typeIndex;
    private int currentFrames;
    private boolean playing = true;
    private float time;
    private float speed = 1.0f;
    private float zoom = 1.0f;
    private int backgroundIndex;

    private boolean updating;
    private BufferedImage previewBuf;
    private Graphics2D previewG;
    private final AnimPreviewRenderer.Options previewOptions = new AnimPreviewRenderer.Options();
    private final Map<String, AnimCatalog.Meta> metaCache = new HashMap<String, AnimCatalog.Meta>();
    private final Map<String, List<AnimLint.Issue>> lintCache = new HashMap<String, List<AnimLint.Issue>>();
    private static final ExecutorService LINT_EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "bcu-animlab-lint");
        t.setDaemon(true);
        return t;
    });
    private final Object lintWait = new Object();
    private volatile long lintToken;
    private volatile boolean lintPending;
    private Future<?> lintFuture;
    private boolean firstRenew = true;
    private int previewPaintCount;
    private int timerRepaintCount;
    private int catalogBuildCount;
    private int lastTickFrame = -1;

    public AnimationLabPage(Page p) {
        super(p);
        this.hint.setText(Page.get(0, "animlabhint"));
        this.hint.setVerticalAlignment(SwingConstants.CENTER);
        this.catalogSearch.setHint(Page.get(0, "animlabsearch"));
        this.catalogSearch.setToolTipText(Page.get(0, "animlabsearch"));
        this.catCombo.addItem(Page.get(0, "animlabcatall"));
        this.catCombo.addItem(Page.get(0, "animlabcatunit"));
        this.catCombo.addItem(Page.get(0, "animlabcatenemy"));
        this.catCombo.addItem(Page.get(0, "animlabcatworkspace"));
        this.catCombo.setSelectedIndex(0);
        this.catCombo.setToolTipText(Page.get(0, "animlabcategory"));
        this.catalogList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        this.catalogList.setFixedCellHeight(46);
        this.catalogList.setCellRenderer(new CatalogRenderer());
        this.metaArea.setEditable(false);
        this.metaArea.setLineWrap(true);
        this.metaArea.setWrapStyleWord(true);
        this.metaArea.setOpaque(false);
        this.metaArea.setText(" ");
        this.lintList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        this.lintList.setCellRenderer(new LintRenderer());
        this.speedLabel.setText(Page.get(0, "animlabspeed"));
        this.speedLabel.setVerticalAlignment(SwingConstants.CENTER);
        for (String label : SPEED_LABELS)
            this.speedCombo.addItem(label);
        this.speedCombo.setSelectedIndex(2);
        this.bgLabel.setText(Page.get(0, "animlabbackground"));
        this.bgLabel.setVerticalAlignment(SwingConstants.CENTER);

        this.bgCombo.addItem(Page.get(0, "animlabbggradient"));
        this.bgCombo.addItem(Page.get(0, "animlabbgdark"));
        this.bgCombo.addItem(Page.get(0, "animlabbglight"));
        this.bgCombo.addItem(Page.get(0, "animlabbgchecker"));
        this.bgCombo.addItem(Page.get(0, "animlabbgviewer"));
        this.bgCombo.setSelectedIndex(0);
        this.zoomLabel.setText(Page.get(0, "animlabzoom"));
        this.zoomLabel.setVerticalAlignment(SwingConstants.CENTER);
        this.zoomValue.setVerticalAlignment(SwingConstants.CENTER);
        this.lintHint.setText(Page.get(0, "animlablinthint"));
        this.lintHint.setVerticalAlignment(SwingConstants.CENTER);
        this.profileHint.setText(Page.get(0, "animlabprofilehint"));
        this.profileHint.setVerticalAlignment(SwingConstants.CENTER);
        this.shortcutHint.setText("<html>" + Page.get(0, "animlabshortcuts") + "</html>");
        this.shortcutHint.setVerticalAlignment(SwingConstants.TOP);
        this.catCount.setVerticalAlignment(SwingConstants.CENTER);
        this.frameLabel.setVerticalAlignment(SwingConstants.CENTER);
        this.frameLabel.setHorizontalAlignment(SwingConstants.CENTER);
        this.statusLabel.setVerticalAlignment(SwingConstants.CENTER);
        this.lintSummary.setVerticalAlignment(SwingConstants.CENTER);
        this.catCombo.setMaximumRowCount(8);
        this.speedCombo.setMaximumRowCount(8);
        this.bgCombo.setMaximumRowCount(8);
        this.typeCombo.setMaximumRowCount(16);

        this.add(this.back);
        this.add(this.title);
        this.add(this.hint);
        this.add(this.catalogSearch);
        this.add(this.catCombo);
        this.add(this.catCount);
        this.add(this.catalogScroll);
        this.add(this.prevBtn);
        this.add(this.nextBtn);
        this.add(this.metaTitle);
        this.add(this.metaScroll);
        this.add(this.preview);
        this.add(this.playBtn);
        this.add(this.stepBackBtn);
        this.add(this.stepFwdBtn);
        this.add(this.frameSlider);
        this.add(this.frameLabel);
        this.add(this.speedLabel);
        this.add(this.speedCombo);
        this.add(this.onionCb);
        this.add(this.axisCb);
        this.add(this.boundsCb);
        this.add(this.bgLabel);
        this.add(this.bgCombo);
        this.add(this.zoomLabel);
        this.add(this.zoomSlider);
        this.add(this.zoomValue);
        this.add(this.statusLabel);
        this.add(this.typeLabel);
        this.add(this.typeCombo);
        this.add(this.lintTitle);
        this.add(this.lintSummary);
        this.add(this.lintScroll);
        this.add(this.lintHint);
        this.add(this.cacheTitle);
        this.add(this.cacheInfo);
        this.add(this.clearCacheBtn);
        this.add(this.refreshBtn);
        this.add(this.profileTitle);
        this.add(this.profileInfo);
        this.add(this.profileBtn);
        this.add(this.easevisBtn);
        this.add(this.profileHint);
        this.add(this.resetPreviewBtn);
        this.add(this.gifQuickBtn);
        this.add(this.gifExportBtn);
        this.add(this.shortcutHint);

        this.back.setLnr(e -> this.changePanel(this.getFront()));
        this.catalogSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onSearchChanged(); }
            @Override public void removeUpdate(DocumentEvent e) { onSearchChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { onSearchChanged(); }
        });
        this.catCombo.addActionListener(e -> {
            if (!this.updating)
                this.applyFilter(selectedId());
        });
        this.catalogList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || this.updating)
                return;
            AnimCatalog.Entry entry = this.catalogList.getSelectedValue();
            if (entry != null && entry != this.selectedEntry)
                this.selectEntry(entry);
        });
        this.prevBtn.setLnr(e -> this.stepEntry(-1));
        this.nextBtn.setLnr(e -> this.stepEntry(1));
        this.playBtn.setLnr(e -> this.setPlaying(!this.playing));
        this.stepBackBtn.setLnr(e -> this.step(-1));
        this.stepFwdBtn.setLnr(e -> this.step(1));
        this.frameSlider.addChangeListener(e -> {
            if (this.updating)
                return;
            this.playing = false;
            this.time = this.frameSlider.getValue();
            this.updatePlayButton();
            this.frameLabel.setText(this.frameSlider.getValue() + " / " + this.frameSlider.getMaximum());
            this.preview.repaint();
        });
        this.speedCombo.addActionListener(e -> {
            if (this.updating)
                return;
            int i = this.speedCombo.getSelectedIndex();
            if (i >= 0 && i < SPEEDS.length) {
                this.speed = SPEEDS[i];
                this.preview.repaint();
            }
        });
        this.onionCb.addActionListener(e -> this.preview.repaint());
        this.axisCb.addActionListener(e -> this.preview.repaint());
        this.boundsCb.addActionListener(e -> this.preview.repaint());
        this.bgCombo.addActionListener(e -> {
            if (this.updating)
                return;
            this.backgroundIndex = Math.max(0, Math.min(BG_KEYS.length - 1, this.bgCombo.getSelectedIndex()));
            this.preview.repaint();
        });
        this.zoomSlider.addChangeListener(e -> {
            if (this.updating)
                return;
            this.zoom = AnimPreviewRenderer.clampZoom((float) this.zoomSlider.getValue() / 100.0f);
            this.zoomValue.setText(this.zoomSlider.getValue() + "%");
            this.preview.repaint();
        });
        this.typeCombo.addActionListener(e -> {
            if (this.updating)
                return;
            this.applyTypeIndex(this.typeCombo.getSelectedIndex());
        });
        this.lintList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || this.updating)
                return;
            int i = this.lintList.getSelectedIndex();
            if (i >= 0)
                this.seekToIssue(i);
        });
        this.lintList.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int i = AnimationLabPage.this.lintList.locationToIndex(e.getPoint());
                if (i < 0)
                    return;
                java.awt.Rectangle r = AnimationLabPage.this.lintList.getCellBounds(i, i);
                if (r != null && r.contains(e.getPoint()))
                    AnimationLabPage.this.seekToIssue(i);
            }
        });
        this.clearCacheBtn.setLnr(e -> this.clearCaches());
        this.refreshBtn.setLnr(e -> this.refreshCatalog());
    this.profileBtn.setLnr(e -> this.runProfile());
    this.easevisBtn.setLnr(e -> this.changePanel(new MaanimEasingPage(this)));
        this.resetPreviewBtn.setLnr(e -> this.resetPreview());
        this.gifQuickBtn.setLnr(e -> this.quickGifClick());
        this.gifExportBtn.setLnr(e -> this.openGifDialog());

        this.updatePlayButton();
        this.refreshCacheInfo();
        this.rebuildCatalog();
    }

    @Override
    protected javax.swing.JButton getBackButton() {
        return this.back;
    }

    @Override
    protected void resized(int x, int y) {
        this.setBounds(0, 0, x, y);

        set(this.back, x, y, 0, 0, 200, 50);
        set(this.title, x, y, 210, 0, 820, 50);
        set(this.hint, x, y, 1040, 0, 1240, 50);

        set(this.catalogSearch, x, y, 40, 70, 520, 50);
        set(this.catCombo, x, y, 40, 130, 220, 50);
        set(this.catCount, x, y, 270, 130, 290, 50);
        set(this.catalogScroll, x, y, 40, 190, 520, 680);
        set(this.prevBtn, x, y, 40, 880, 250, 50);
        set(this.nextBtn, x, y, 310, 880, 250, 50);
        set(this.metaTitle, x, y, 40, 945, 520, 40);
        set(this.metaScroll, x, y, 40, 995, 520, 275);

        set(this.preview, x, y, 600, 70, 1040, 840);
        set(this.playBtn, x, y, 600, 920, 120, 50);
        set(this.stepBackBtn, x, y, 730, 920, 110, 50);
        set(this.stepFwdBtn, x, y, 850, 920, 110, 50);
        set(this.frameSlider, x, y, 975, 925, 470, 40);
        set(this.frameLabel, x, y, 1460, 920, 180, 50);
        set(this.speedLabel, x, y, 600, 980, 100, 50);
        set(this.speedCombo, x, y, 710, 980, 120, 50);
        set(this.onionCb, x, y, 850, 980, 170, 50);
        set(this.axisCb, x, y, 1030, 980, 120, 50);
        set(this.boundsCb, x, y, 1160, 980, 140, 50);
        set(this.bgLabel, x, y, 1310, 980, 100, 50);
        set(this.bgCombo, x, y, 1420, 980, 220, 50);
        set(this.zoomLabel, x, y, 600, 1040, 100, 50);
        set(this.zoomSlider, x, y, 710, 1045, 420, 40);
        set(this.zoomValue, x, y, 1140, 1040, 100, 50);
        set(this.statusLabel, x, y, 1250, 1040, 390, 50);

        set(this.typeLabel, x, y, 1660, 70, 200, 50);
        set(this.typeCombo, x, y, 1870, 70, 410, 50);
        set(this.lintTitle, x, y, 1660, 130, 250, 50);
        set(this.lintSummary, x, y, 1920, 130, 360, 50);
        set(this.lintScroll, x, y, 1660, 190, 620, 230);
        set(this.lintHint, x, y, 1660, 425, 620, 35);
        set(this.cacheTitle, x, y, 1660, 470, 300, 50);

        set(this.cacheInfo, x, y, 1660, 525, 620, 200);
        set(this.clearCacheBtn, x, y, 1660, 735, 300, 50);
        set(this.refreshBtn, x, y, 1970, 735, 310, 50);
        set(this.profileTitle, x, y, 1660, 795, 300, 50);
        set(this.profileInfo, x, y, 1660, 850, 620, 130);
        set(this.profileHint, x, y, 1660, 985, 620, 65);
        set(this.profileBtn, x, y, 1660, 1055, 320, 50);
        set(this.easevisBtn, x, y, 1990, 1055, 290, 50);
        set(this.resetPreviewBtn, x, y, 1660, 1115, 620, 50);
        set(this.gifQuickBtn, x, y, 1660, 1175, 300, 50);
        set(this.gifExportBtn, x, y, 1970, 1175, 310, 50);

        set(this.shortcutHint, x, y, 600, 1110, 1040, 160);
    }

    @Override
    protected void renew() {

        this.hint.setText(Page.get(0, "animlabhint"));
        this.speedLabel.setText(Page.get(0, "animlabspeed"));
        this.bgLabel.setText(Page.get(0, "animlabbackground"));
        this.zoomLabel.setText(Page.get(0, "animlabzoom"));
        this.lintHint.setText(Page.get(0, "animlablinthint"));
        this.profileHint.setText(Page.get(0, "animlabprofilehint"));
        this.catalogSearch.setHint(Page.get(0, "animlabsearch"));
        this.shortcutHint.setText("<html>" + Page.get(0, "animlabshortcuts") + "</html>");
        this.refreshComboLabels();
        if (this.firstRenew) {

            this.firstRenew = false;
            this.refreshCacheInfo();
            this.updatePlayButton();
            javax.swing.SwingUtilities.invokeLater(() -> {
                try {
                    this.preview.requestFocusInWindow();
                } catch (Throwable th) {
                }
            });
            return;
        }
        this.rebuildCatalog();
        this.updateMeta();
        this.updateLint();
        this.refreshCacheInfo();
        this.updatePlayButton();
    }

    public List<AnimCatalog.Entry> catalog() {
        return new ArrayList<AnimCatalog.Entry>(this.viewEntries);
    }

    public List<AnimCatalog.Entry> allEntries() {
        return new ArrayList<AnimCatalog.Entry>(this.allEntries);
    }

    public AnimCatalog.Entry selectedEntry() {
        return this.selectedEntry;
    }

    public EAnimI entity() {
        return this.entity;
    }

    public int getTypeIndex() {
        return this.typeIndex;
    }

    public AnimCatalog.Meta meta() {
        return this.metaFor(this.selectedEntry, this.typeIndex);
    }

    public List<AnimLint.Issue> lintIssues() {
        return new ArrayList<AnimLint.Issue>(this.issues);
    }

    public AnimDiagnostics.CacheInfo cacheStats() {
        return AnimDiagnostics.caches();
    }

    public boolean isLintPending() {
        return this.lintPending;
    }

    public boolean waitForLint(long timeoutMs) {
        long deadline = System.nanoTime() + Math.max(0L, timeoutMs) * 1000000L;
        synchronized (this.lintWait) {
            while (this.lintPending) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0L)
                    break;
                try {
                    this.lintWait.wait(Math.max(1L, remaining / 1000000L));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        return !this.lintPending;
    }

    public int catalogBuildCount() {
        return this.catalogBuildCount;
    }

    public int timerRepaintCount() {
        return this.timerRepaintCount;
    }

    public int previewPaintCount() {
        return this.previewPaintCount;
    }

    public boolean selectEntryById(String id) {
        AnimCatalog.Entry e = AnimCatalog.find(this.allEntries, id);
        if (e == null)
            return false;
        if (!this.viewEntries.contains(e)) {
            this.updating = true;
            this.catalogSearch.setText("");
            this.catCombo.setSelectedIndex(0);
            this.updating = false;
        }
        this.applyFilter(id);
        return this.selectedEntry != null && id.equals(this.selectedEntry.id);
    }

    public void setSearchText(String text) {
        this.updating = true;
        this.catalogSearch.setText(text == null ? "" : text);
        this.updating = false;
        this.applyFilter(selectedId());
    }

    public String getSearchText() {
        return this.catalogSearch.getText();
    }

    public void setCategory(String kind) {
        int idx = 0;
        if (AnimCatalog.KIND_UNIT.equals(kind))
            idx = 1;
        else if (AnimCatalog.KIND_ENEMY.equals(kind))
            idx = 2;
        else if (AnimCatalog.KIND_WORKSPACE.equals(kind))
            idx = 3;
        this.updating = true;
        this.catCombo.setSelectedIndex(idx);
        this.updating = false;
        this.applyFilter(selectedId());
    }

    public String getCategoryKind() {
        return kindForCategory(this.catCombo.getSelectedIndex());
    }

    public boolean setTypeIndex(int index) {
        if (this.selectedEntry == null || index < 0 || index >= this.typeCombo.getItemCount())
            return false;
        this.updating = true;
        this.typeCombo.setSelectedIndex(index);
        this.updating = false;
        this.applyTypeIndex(index);
        return this.typeIndex == index;
    }

    public boolean isPlaying() {
        return this.playing;
    }

    public void setPlaying(boolean playing) {
        this.playing = playing;
        this.updatePlayButton();
        this.preview.repaint();
    }

    public float getTime() {
        return this.time;
    }

    public void setTime(float t) {
        this.playing = false;
        int len = this.frameCount();
        this.time = len > 0 ? wrap(t, len) : Math.max(0.0f, t);
        this.updatePlayButton();
        this.updateFrameControls();
        this.preview.repaint();
    }

    public void advance(float frames) {
        this.playing = false;
        int len = this.frameCount();
        float t = this.time + frames;
        this.time = len > 0 ? wrap(t, len) : Math.max(0.0f, t);
        this.updatePlayButton();
        this.updateFrameControls();
        this.preview.repaint();
    }

    public void step(int delta) {
        this.advance((float) delta);
    }

    public float getSpeed() {
        return this.speed;
    }

    public void setSpeed(float speed) {
        int best = 2;
        float bestDiff = Float.MAX_VALUE;
        for (int i = 0; i < SPEEDS.length; ++i) {
            float d = Math.abs(SPEEDS[i] - speed);
            if (d < bestDiff) {
                bestDiff = d;
                best = i;
            }
        }
        this.speed = SPEEDS[best];
        this.updating = true;
        this.speedCombo.setSelectedIndex(best);
        this.updating = false;
        this.preview.repaint();
    }

    public float getZoom() {
        return this.zoom;
    }

    public void setZoom(float zoom) {
        float z = AnimPreviewRenderer.clampZoom(zoom);
        this.zoom = z;
        int v = Math.round(z * 100.0f);
        this.updating = true;
        this.zoomSlider.setValue(v);
        this.updating = false;
        this.zoomValue.setText(v + "%");
        this.preview.repaint();
    }

    public AnimPreviewRenderer.Background getBackgroundMode() {
        return backgroundFor(this.backgroundIndex);
    }

    public void setBackgroundMode(AnimPreviewRenderer.Background background) {
        this.backgroundIndex = indexForBackground(background);
        this.updating = true;
        this.bgCombo.setSelectedIndex(this.backgroundIndex);
        this.updating = false;
        this.preview.repaint();
    }

    public boolean isOnion() {
        return this.onionCb.isSelected();
    }

    public void setOnion(boolean on) {
        this.onionCb.setSelected(on);
        this.preview.repaint();
    }

    public boolean isAxis() {
        return this.axisCb.isSelected();
    }

    public void setAxis(boolean on) {
        this.axisCb.setSelected(on);
        this.preview.repaint();
    }

    public boolean isBounds() {
        return this.boundsCb.isSelected();
    }

    public void setBounds(boolean on) {
        this.boundsCb.setSelected(on);
        this.preview.repaint();
    }

    public BufferedImage render(int w, int h) {
        return AnimPreviewRenderer.render(this.entity, this.time, w, h, this.options());
    }

    public AnimCatalog.Entry selectedEntryForGif() {
        return this.selectedEntry;
    }

    public int currentTypeForGif() {
        return this.typeIndex;
    }

    public JBTN gifQuickButtonForTest() {
        return this.gifQuickBtn;
    }

    public JBTN gifExportButtonForTest() {
        return this.gifExportBtn;
    }

    public AnimGifExporter.Result exportQuickCycleGif() throws Exception {
        if (this.selectedEntry == null || this.entity == null)
            throw new IllegalStateException(Page.get(0, "animlabgifnoframe"));
        return AnimGifExporter.exportQuickCycle(this.selectedEntry, this.typeIndex);
    }

    private void quickGifClick() {
        try {
            AnimGifExporter.Result r = this.exportQuickCycleGif();
            this.updateFrameControls();
            this.status(Page.get(0, "animlabgifdone") + ": " + r.file.getName());
            main.Opts.pop(Page.get(0, "animlabgifdone") + "\n" + r.file.getAbsolutePath() + "\n"
                    + r.width + "×" + r.height + " · " + r.frames + " frames · " + r.fps + " fps",
                    Page.get(0, "animlabgifdone"));
        } catch (Throwable th) {
            this.status(Page.get(0, "animlabgiffail") + ": " + String.valueOf(th.getMessage()));
            main.Opts.pop(Page.get(0, "animlabgiffail") + "\n" + String.valueOf(th.getMessage()),
                    Page.get(0, "animlabgiffail"));
        }
    }

    public void openGifDialog() {
        if (this.selectedEntry == null || this.entity == null) {
            this.status(Page.get(0, "animlabgifnoframe"));
            main.Opts.pop(Page.get(0, "animlabgifnoframe"), Page.get(0, "animlabgifexporttitle"));
            return;
        }
        if (this.gifDialog != null) {
            try {
                this.gifDialog.toFront();
                this.gifDialog.requestFocus();
                return;
            } catch (Throwable th) {
                this.gifDialog = null;
            }
        }
        this.gifDialog = new AnimGifExportDialog(this, this.selectedEntry, this.typeIndex);
        this.gifDialog.setVisible(true);
    }

    public AnimGifExportDialog gifDialogForTest() {
        return this.gifDialog;
    }

    public void setGifDialog(AnimGifExportDialog dialog) {
        this.gifDialog = dialog;
    }

    private void closeGifDialog() {
        if (this.gifDialog != null) {
            try {
                this.gifDialog.dispose();
            } catch (Throwable th) {
            }
            this.gifDialog = null;
        }
    }

    public boolean seekToIssue(int index) {
        if (index < 0 || index >= this.lintModel.size())
            return false;
        AnimLint.Issue issue = this.lintModel.getElementAt(index);
        if (issue == null || issue.frame < 0)
            return false;
        int len = this.frameCount();
        float target = (float) issue.frame;
        if (len > 0)
            target = target % (float) len;
        if (target < 0.0f)
            target += (float) len;
        this.playing = false;
        this.time = target;
        this.updatePlayButton();
        this.updateFrameControls();
        this.preview.repaint();
        return true;
    }

    public void clearCaches() {
        AnimDiagnostics.clearCaches();
        this.metaCache.clear();
        this.lintCache.clear();
        this.refreshCacheInfo();
        this.status(Page.get(0, "animlabcleared"));
    }

    public void resetPreview() {
        this.playing = true;
        this.time = 0.0f;
        this.speed = 1.0f;
        this.zoom = 1.0f;
        this.backgroundIndex = 0;
        this.updating = true;
        this.speedCombo.setSelectedIndex(2);
        this.bgCombo.setSelectedIndex(0);
        this.zoomSlider.setValue(100);
        this.zoomValue.setText("100%");
        this.onionCb.setSelected(false);
        this.axisCb.setSelected(false);
        this.boundsCb.setSelected(false);
        this.updating = false;
        this.updatePlayButton();
        this.updateFrameControls();
        this.preview.repaint();
        this.status(Page.get(0, "animlabresetdone"));
    }

    boolean handleShortcut(int code, Component focusOwner) {
        java.awt.Window ownWindow = javax.swing.SwingUtilities.getWindowAncestor(this);
        boolean inPage = focusOwner == null || focusOwner == this
                || (focusOwner instanceof Component && javax.swing.SwingUtilities.isDescendingFrom(focusOwner, this))
                || (focusOwner instanceof java.awt.Window && (focusOwner == ownWindow || ownWindow == null));
        if (!inPage)
            return false;
        if (code == KeyEvent.VK_ESCAPE) {
            if (!(focusOwner instanceof JComboBox)
                    && this.catalogSearch.getText() != null && !this.catalogSearch.getText().isEmpty()) {
                this.setSearchText("");
                return true;
            }
            return false;
        }
        boolean nativeFocus = focusOwner instanceof javax.swing.text.JTextComponent
                || focusOwner instanceof JComboBox || focusOwner instanceof JSlider
                || focusOwner instanceof javax.swing.AbstractButton;
        if (nativeFocus)
            return false;
        boolean listFocus = focusOwner == this.catalogList;
        switch (code) {
            case KeyEvent.VK_SPACE:
                this.setPlaying(!this.playing);
                return true;
            case KeyEvent.VK_LEFT:
                this.step(-1);
                return true;
            case KeyEvent.VK_RIGHT:
                this.step(1);
                return true;
            case KeyEvent.VK_UP:
                if (listFocus)
                    return false;
                this.stepEntry(-1);
                return true;
            case KeyEvent.VK_DOWN:
                if (listFocus)
                    return false;
                this.stepEntry(1);
                return true;
            case KeyEvent.VK_HOME:
                if (listFocus)
                    return false;
                this.setTime(0.0f);
                return true;
            case KeyEvent.VK_END:
                if (listFocus)
                    return false;
                this.setTime(Math.max(0, this.frameCount() - 1));
                return true;
            case KeyEvent.VK_EQUALS:
            case KeyEvent.VK_ADD:
            case KeyEvent.VK_PLUS:
                this.nudgeZoom(10.0f);
                return true;
            case KeyEvent.VK_MINUS:
            case KeyEvent.VK_SUBTRACT:
                this.nudgeZoom(-10.0f);
                return true;
            case KeyEvent.VK_OPEN_BRACKET:
                this.nudgeSpeed(-1);
                return true;
            case KeyEvent.VK_CLOSE_BRACKET:
                this.nudgeSpeed(1);
                return true;
            case KeyEvent.VK_R:
                this.resetPreview();
                return true;
            case KeyEvent.VK_F5:
                this.refreshCatalog();
                return true;
            default:
                return false;
        }
    }

    @Override
    protected void keyPressed(KeyEvent e) {
        if (e == null || e.isControlDown() || e.isAltDown() || e.isMetaDown())
            return;
        Component focus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (this.handleShortcut(e.getKeyCode(), focus))
            e.consume();
    }

    private void nudgeZoom(float deltaPercent) {
        int v = Math.round(this.zoom * 100.0f + deltaPercent);
        this.setZoom(Math.max(25, Math.min(400, v)) / 100.0f);
    }

    private void nudgeSpeed(int direction) {
        int idx = 2;
        float best = Float.MAX_VALUE;
        for (int i = 0; i < SPEEDS.length; ++i) {
            float d = Math.abs(SPEEDS[i] - this.speed);
            if (d < best) {
                best = d;
                idx = i;
            }
        }
        idx = Math.max(0, Math.min(SPEEDS.length - 1, idx + direction));
        this.setSpeed(SPEEDS[idx]);
    }

    @Override
    protected void leave() {
        this.cancelLint();
    }

    @Override
    protected void exit() {
        this.cancelLint();
        super.exit();
    }

    public void refreshCatalog() {
        String keep = selectedId();
        this.rebuildCatalog();
        this.applyFilter(keep);
        if (this.selectedEntry != null) {
            this.updateMeta();
            this.updateLint();
        }
        this.refreshCacheInfo();
    }

    public AnimDiagnostics.ProfileResult profileNow(int frames) {
        if (this.entity == null) {
            this.profileInfo.setText(" ");
            return null;
        }
        AnimDiagnostics.ProfileResult r = AnimDiagnostics.profile(this.entity, frames, PROFILE_W, PROFILE_H,
                this.options());
        this.profileInfo.setText(formatProfile(r));
        return r;
    }

    private void rebuildCatalog() {
        ++this.catalogBuildCount;
        this.metaCache.clear();
        this.lintCache.clear();
        AnimPreviewRenderer.clearBoundsCache();
        this.cancelLint();
        this.allEntries.clear();
        this.allEntries.addAll(AnimCatalog.build());
        this.applyFilter(selectedId());
    }

    private void onSearchChanged() {
        if (this.updating)
            return;
        this.applyFilter(selectedId());
    }

    private String selectedId() {
        return this.selectedEntry == null ? null : this.selectedEntry.id;
    }

    private void applyFilter(String preferId) {
        String kind = kindForCategory(this.catCombo.getSelectedIndex());
        this.viewEntries.clear();
        this.viewEntries.addAll(AnimCatalog.filter(this.allEntries, this.catalogSearch.getText(), kind));

        DefaultListModel<AnimCatalog.Entry> model = new DefaultListModel<AnimCatalog.Entry>();
        for (int i = 0; i < this.viewEntries.size(); ++i)
            model.addElement(this.viewEntries.get(i));
        this.updating = true;
        this.catalogModel = model;
        this.catalogList.setModel(model);
        this.updating = false;
        this.catCount.setText(this.viewEntries.size() + " / " + this.allEntries.size() + " "
                + Page.get(0, "animlabcount"));
        if (this.viewEntries.isEmpty()) {
            this.clearSelection();
            this.status(Page.get(0, "animlabempty"));
            return;
        }
        AnimCatalog.Entry target = null;
        if (preferId != null)
            target = AnimCatalog.find(this.viewEntries, preferId);
        if (target == null && this.selectedEntry != null)
            target = AnimCatalog.find(this.viewEntries, this.selectedEntry.id);
        if (target == null)
            target = this.viewEntries.get(0);
        int idx = this.viewEntries.indexOf(target);
        this.updating = true;
        this.catalogList.setSelectedIndex(idx);
        this.updating = false;
        if (this.selectedEntry != null && this.selectedEntry.id.equals(target.id)) {

            this.selectedEntry = target;
            return;
        }
        this.selectEntry(target);
    }

    private void selectEntry(AnimCatalog.Entry entry) {
        this.closeGifDialog();
        if (entry == null) {
            this.clearSelection();
            return;
        }
        this.selectedEntry = entry;
        this.time = 0.0f;
        this.playing = true;
        String[] names = AnimCatalog.typeNames(entry);
        int ti = names.length == 0 ? 0 : AnimCatalog.defaultType(entry);
        if (ti < 0 || ti >= names.length)
            ti = 0;
        this.typeIndex = ti;
        this.updating = true;
        this.typeCombo.removeAllItems();
        for (int i = 0; i < names.length; ++i)
            this.typeCombo.addItem(names[i]);
        if (names.length > 0)
            this.typeCombo.setSelectedIndex(ti);
        this.updating = false;
        this.entity = AnimCatalog.createEntity(entry, ti);
        this.updatePlayButton();
        this.updateMeta();
        this.updateLint();
        this.updateFrameControls();
        if (this.entity == null)
            this.status(Page.get(0, "animlabloadfail") + " " + entry.title);
        else
            this.status(Page.get(0, "animlabloaded") + " " + entry.title);
        this.syncListSelection(entry);
        this.preview.repaint();
    }

    private void clearSelection() {
        this.closeGifDialog();
        this.cancelLint();
        this.selectedEntry = null;
        this.entity = null;
        this.time = 0.0f;
        this.typeIndex = 0;
        this.currentFrames = 0;
        this.issues.clear();
        this.updating = true;
        this.typeCombo.removeAllItems();
        this.lintModel.clear();
        this.catalogList.clearSelection();
        this.updating = false;
        this.metaArea.setText(" ");
        this.lintSummary.setText(" ");
        this.updatePlayButton();
        this.updateFrameControls();
        this.preview.repaint();
    }

    private void syncListSelection(AnimCatalog.Entry entry) {
        int idx = this.viewEntries.indexOf(entry);
        if (idx < 0 || this.catalogList.getSelectedIndex() == idx)
            return;
        this.updating = true;
        this.catalogList.setSelectedIndex(idx);
        this.catalogList.ensureIndexIsVisible(idx);
        this.updating = false;
    }

    private void stepEntry(int delta) {
        if (this.viewEntries.isEmpty())
            return;
        int idx = this.selectedEntry == null ? -1 : this.viewEntries.indexOf(this.selectedEntry);
        if (idx < 0)
            idx = 0;
        else
            idx = (idx + delta + this.viewEntries.size()) % this.viewEntries.size();
        AnimCatalog.Entry target = this.viewEntries.get(idx);
        this.updating = true;
        this.catalogList.setSelectedIndex(idx);
        this.catalogList.ensureIndexIsVisible(idx);
        this.updating = false;
        this.selectEntry(target);
    }

    private void applyTypeIndex(int index) {
        if (this.selectedEntry == null || index < 0 || index >= this.typeCombo.getItemCount())
            return;
        this.typeIndex = index;
        this.time = 0.0f;
        this.entity = AnimCatalog.createEntity(this.selectedEntry, index);
        this.updatePlayButton();
        this.updateMeta();
        this.updateLint();
        this.updateFrameControls();
        if (this.entity == null)
            this.status(Page.get(0, "animlabloadfail") + " " + this.selectedEntry.title);
        this.preview.repaint();
    }

    private void updateMeta() {
        if (this.selectedEntry == null) {
            this.currentFrames = 0;
            this.metaArea.setText(" ");
            return;
        }
        AnimCatalog.Meta m = this.metaFor(this.selectedEntry, this.typeIndex);
        if (m == null) {
            this.currentFrames = 0;
            this.metaArea.setText(" ");
            return;
        }
        this.currentFrames = m.frames;
        StringBuilder sb = new StringBuilder();
        line(sb, Page.get(0, "animlabmetaid"), m.animId);
        line(sb, Page.get(0, "animlabmetaname"), m.animName);
        line(sb, Page.get(0, "animlabmetatype"),
                m.typeName + " (" + (m.typeIndex + 1) + "/" + m.typeCount + ")");
        line(sb, Page.get(0, "animlabmetasource"),
                kindLabel(m.kind) + " - " + m.source
                        + (m.animClass == null || m.animClass.isEmpty() ? "" : " [" + m.animClass + "]"));
        line(sb, Page.get(0, "animlabmetaframes"), String.valueOf(m.frames));
        line(sb, Page.get(0, "animlabmetaparts"), String.valueOf(m.parts));
        line(sb, Page.get(0, "animlabmetakeyframes"), String.valueOf(m.keyframes));
        line(sb, Page.get(0, "animlabmetaimages"), String.valueOf(m.images));
        line(sb, Page.get(0, "animlabmetahistory"), m.history < 0 ? "-" : String.valueOf(m.history));
        this.metaArea.setText(sb.toString());
        this.metaArea.setCaretPosition(0);
    }

    private static void line(StringBuilder sb, String label, String value) {
        if (sb.length() > 0)
            sb.append('\n');
        sb.append(label).append(": ").append(value == null ? "" : value);
    }

    private static String cacheKey(String id, int type) {
        return id + "#" + type;
    }

    private AnimCatalog.Meta metaFor(AnimCatalog.Entry entry, int type) {
        if (entry == null)
            return null;
        String key = cacheKey(entry.id, type);
        AnimCatalog.Meta m = this.metaCache.get(key);
        if (m == null) {
            m = AnimCatalog.inspect(entry, type);
            if (m != null) {
                if (this.metaCache.size() >= 128)
                    this.metaCache.clear();
                this.metaCache.put(key, m);
            }
        }
        return m;
    }

    private void updateLint() {
        this.cancelLint();
        this.issues.clear();
        this.updating = true;
        this.lintModel.clear();
        this.updating = false;
        final AnimCatalog.Entry entry = this.selectedEntry;
        if (entry == null) {
            this.lintSummary.setText(" ");
            return;
        }
        final int ti = this.typeIndex;
        final String key = cacheKey(entry.id, ti);
        final long token = this.lintToken;
        List<AnimLint.Issue> cached = this.lintCache.get(key);
        if (cached != null) {
            this.applyLint(token, cached);
            return;
        }

        final MaAnim ma = AnimCatalog.maAnim(entry, ti);
        this.lintPending = true;
        this.lintSummary.setText(Page.get(0, "animlablintpending"));
        this.lintFuture = LINT_EXEC.submit(() -> {
            List<AnimLint.Issue> found;
            try {
                found = AnimLint.lint(entry.anim, ma);
            } catch (Throwable th) {
                found = new ArrayList<AnimLint.Issue>();
            }
            final List<AnimLint.Issue> result = found == null ? new ArrayList<AnimLint.Issue>() : found;
            javax.swing.SwingUtilities.invokeLater(() -> {
                if (token != AnimationLabPage.this.lintToken)
                    return;
                if (entry != AnimationLabPage.this.selectedEntry || ti != AnimationLabPage.this.typeIndex)
                    return;
                if (AnimationLabPage.this.lintCache.size() >= 64)
                    AnimationLabPage.this.lintCache.clear();
                AnimationLabPage.this.lintCache.put(key, result);
                AnimationLabPage.this.applyLint(token, result);
            });
        });
    }

    private void applyLint(long token, List<AnimLint.Issue> found) {
        if (token != this.lintToken)
            return;
        this.issues.clear();
        if (found != null)
            this.issues.addAll(found);
        this.updating = true;
        this.lintModel.clear();
        int n = Math.min(LINT_LIMIT, this.issues.size());
        for (int i = 0; i < n; ++i)
            this.lintModel.addElement(this.issues.get(i));
        this.updating = false;
        this.lintSummary.setText(this.selectedEntry == null ? " " : AnimLint.summary(this.issues));
        this.lintPending = false;
        synchronized (this.lintWait) {
            this.lintWait.notifyAll();
        }
    }

    private void cancelLint() {
        ++this.lintToken;
        Future<?> f = this.lintFuture;
        this.lintFuture = null;
        if (f != null) {
            try {
                f.cancel(false);
            } catch (Throwable th) {
            }
        }
        this.lintPending = false;
        synchronized (this.lintWait) {
            this.lintWait.notifyAll();
        }
    }

    private void refreshCacheInfo() {
        AnimDiagnostics.CacheInfo c = AnimDiagnostics.caches();
        StringBuilder sb = new StringBuilder("<html>");
        sb.append(Page.get(0, "animlabcachebattlehp")).append(": ").append(c.battleHp).append("<br>");
        sb.append(Page.get(0, "animlabcacheren")).append(": ").append(c.numStrips).append("<br>");
        sb.append(Page.get(0, "animlabcachetext")).append(": ").append(c.battleText).append("<br>");
        sb.append(Page.get(0, "animlabcachebounds")).append(": ")
                .append(AnimPreviewRenderer.boundsCacheSize()).append("<br>");
        sb.append(Page.get(0, "animlabcacheworkspace")).append(": ").append(c.workspaceAnims);
        sb.append("</html>");
        this.cacheInfo.setText(sb.toString());
    }

    private void runProfile() {
        AnimDiagnostics.ProfileResult r = this.profileNow(PROFILE_FRAMES);
        if (r == null)
            this.status(Page.get(0, "animlabloadfail"));
    }

    private String formatProfile(AnimDiagnostics.ProfileResult r) {
        if (r == null)
            return " ";
        StringBuilder sb = new StringBuilder("<html>");
        sb.append(Page.get(0, "animlabprofileframes")).append(": ").append(r.frames);
        sb.append(" &nbsp; ").append(Page.get(0, "animlabprofileavg")).append(": ").append(ms(r.avgMs));
        sb.append(" &nbsp; ").append(Page.get(0, "animlabprofilepeak")).append(": ").append(ms(r.peakMs));
        sb.append("<br>").append(Page.get(0, "animlabprofileparts")).append(": ").append(r.parts);
        sb.append(" &nbsp; ").append(Page.get(0, "animlabmetaframes")).append(": ").append(r.animationFrames);
        sb.append("<br>").append(r.width).append(" x ").append(r.height).append("</html>");
        return sb.toString();
    }

    private static String ms(double v) {
        return String.format(java.util.Locale.ROOT, "%.2f ms", v);
    }

    private void status(String s) {
        this.statusLabel.setText(s == null || s.isEmpty() ? " " : s);
    }

    @Override
    public synchronized void onTimer(int t) {
        super.onTimer(t);

        if (!this.playing || this.entity == null)
            return;
        int len = this.frameCount();
        if (len <= 0)
            return;
        this.time = wrap(this.time + this.speed, len);
        int v = Math.max(0, Math.min(len - 1, Math.round(this.time)));
        if (v != this.lastTickFrame) {
            this.lastTickFrame = v;
            this.updating = true;
            this.frameSlider.setValue(v);
            this.updating = false;
            this.frameLabel.setText(v + " / " + (len - 1));
        }
        ++this.timerRepaintCount;
        this.preview.repaint();
    }

    private void updatePlayButton() {
        if (this.playing)
            this.playBtn.setText(0, "animlabpause");
        else
            this.playBtn.setText(0, "animlabplay");
    }

    private void updateFrameControls() {
        int len = this.frameCount();
        int max = Math.max(0, len - 1);
        int v = len <= 0 ? 0 : Math.max(0, Math.min(max, Math.round(this.time)));
        this.updating = true;
        this.frameSlider.setMaximum(max);
        this.frameSlider.setValue(v);
        this.updating = false;
        this.frameLabel.setText(v + " / " + max);
        this.lastTickFrame = v;
    }

    private int frameCount() {
        if (this.entity != null) {
            try {
                int n = this.entity.len();
                if (n > 0)
                    return n;
            } catch (Throwable t) {
            }
        }
        return Math.max(0, this.currentFrames);
    }

    private static float wrap(float t, int len) {
        if (len <= 0 || Float.isNaN(t) || Float.isInfinite(t))
            return 0.0f;
        float f = t % (float) len;
        if (f < 0.0f)
            f += (float) len;
        if (f >= (float) len)
            f = 0.0f;
        return f;
    }

    private AnimPreviewRenderer.Options options() {
        AnimPreviewRenderer.Options o = this.previewOptions;
        o.background = backgroundFor(this.backgroundIndex);
        o.zoom = this.zoom;
        o.onion = this.onionCb != null && this.onionCb.isSelected();
        o.axis = this.axisCb != null && this.axisCb.isSelected();
        o.bounds = this.boundsCb != null && this.boundsCb.isSelected();
        return o;
    }

    private static AnimPreviewRenderer.Background backgroundFor(int index) {
        switch (index) {
            case 1: return AnimPreviewRenderer.Background.DARK;
            case 2: return AnimPreviewRenderer.Background.LIGHT;
            case 3: return AnimPreviewRenderer.Background.CHECKER;
            case 4: return AnimPreviewRenderer.Background.VIEWER;
            default: return AnimPreviewRenderer.Background.GRADIENT;
        }
    }

    private static int indexForBackground(AnimPreviewRenderer.Background bg) {
        if (bg == null)
            return 0;
        switch (bg) {
            case DARK: return 1;
            case LIGHT: return 2;
            case CHECKER: return 3;
            case VIEWER: return 4;
            default: return 0;
        }
    }

    private static String kindForCategory(int index) {
        switch (index) {
            case 1: return AnimCatalog.KIND_UNIT;
            case 2: return AnimCatalog.KIND_ENEMY;
            case 3: return AnimCatalog.KIND_WORKSPACE;
            default: return null;
        }
    }

    private void refreshComboLabels() {
        int ci = this.catCombo.getSelectedIndex();
        int bi = this.bgCombo.getSelectedIndex();
        this.updating = true;
        this.catCombo.removeAllItems();
        this.catCombo.addItem(Page.get(0, "animlabcatall"));
        this.catCombo.addItem(Page.get(0, "animlabcatunit"));
        this.catCombo.addItem(Page.get(0, "animlabcatenemy"));
        this.catCombo.addItem(Page.get(0, "animlabcatworkspace"));
        if (ci >= 0 && ci < this.catCombo.getItemCount())
            this.catCombo.setSelectedIndex(ci);
        this.bgCombo.removeAllItems();
        for (String key : BG_KEYS)
            this.bgCombo.addItem(Page.get(0, key));
        if (bi >= 0 && bi < this.bgCombo.getItemCount())
            this.bgCombo.setSelectedIndex(bi);
        this.updating = false;
    }

    private static String kindLabel(String kind) {
        if (AnimCatalog.KIND_UNIT.equals(kind))
            return Page.get(0, "animlabcatunit");
        if (AnimCatalog.KIND_ENEMY.equals(kind))
            return Page.get(0, "animlabcatenemy");
        if (AnimCatalog.KIND_WORKSPACE.equals(kind))
            return Page.get(0, "animlabcatworkspace");
        return kind == null ? "" : kind;
    }

    @Override
    public void removeNotify() {

        this.closeGifDialog();
        super.removeNotify();
    }

    private final class CatalogRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                boolean focus) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
            if (value instanceof AnimCatalog.Entry) {
                AnimCatalog.Entry e = (AnimCatalog.Entry) value;
                String sub = e.subtitle == null || e.subtitle.isEmpty() ? "" : "  -  " + e.subtitle;
                l.setText("[" + kindLabel(e.kind) + "]  " + e.title + sub);
                l.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 8, 2, 8));
            }
            return l;
        }
    }

    private final class LintRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                boolean focus) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
            if (value instanceof AnimLint.Issue) {
                AnimLint.Issue it = (AnimLint.Issue) value;
                l.setText(it.label());
                l.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 8, 2, 8));
            }
            return l;
        }
    }

    /**
     * R167: JOGL live preview for the Animation Lab. The AWT AnimPreviewRenderer stays the reference
     * (tests, PNG/GIF export, the profile button); this canvas only replaces the live on-screen paint
     * when JOGL and GLIB images are active. It mirrors the lab options: five background modes, zoom,
     * onion skin, axis and bounds overlays. Rendering uses the same GLGraphics/texture path as the
     * battle and animation-editor JOGL views, so a large animation that costs ~35 ms per frame in
     * Java2D renders in a few milliseconds here.
     */
    private final class GLPreview extends jogl.GLCstd implements java.awt.event.MouseListener {
        private static final long serialVersionUID = 1L;

        GLPreview() {
            this.setFocusable(true);
            this.setBackground(Color.BLACK);
            this.addMouseListener(this);
        }

        @Override
        public void mousePressed(MouseEvent e) {
            try {
                this.requestFocusInWindow();
            } catch (Throwable th) {
            }
        }

        @Override
        public void mouseClicked(MouseEvent e) {
        }

        @Override
        public void mouseReleased(MouseEvent e) {
        }

        @Override
        public void mouseEntered(MouseEvent e) {
        }

        @Override
        public void mouseExited(MouseEvent e) {
        }

        @Override
        public void display(GLAutoDrawable drawable) {
            int w = this.getWidth();
            int h = this.getHeight();
            if (w <= 0 || h <= 0)
                return;
            ++AnimationLabPage.this.previewPaintCount;
            EAnimI anim = AnimationLabPage.this.entity;
            AnimPreviewRenderer.Options opt = AnimationLabPage.this.options();
            boolean oldRef = false;
            boolean oldWhite = false;
            boolean hasAnim = anim != null;
            float oldTime = 0.0f;
            int oldSele = -1;
            jogl.util.GLGraphics g = null;
            try {
                oldRef = CommonStatic.getConfig().ref;
                oldWhite = page.view.ViewBox.Conf.white;
                CommonStatic.getConfig().ref = false;
                page.view.ViewBox.Conf.white = false;
                GL2 gl = drawable.getGL().getGL2();
                g = new jogl.util.GLGraphics(gl, w, h);
                this.paintBackground(gl, g, w, h, opt);
                if (hasAnim) {
                    try {
                        oldTime = anim.ind();
                    } catch (Throwable th) {
                        oldTime = 0.0f;
                    }
                    oldSele = anim.sele;
                    anim.sele = -1;
                    float len = 1.0f;
                    try {
                        len = Math.max(1.0f, (float)anim.len());
                    } catch (Throwable th) {
                        len = 1.0f;
                    }
                    float scale = AnimPreviewRenderer.BASE_SCALE * AnimPreviewRenderer.clampZoom(opt.zoom);
                    float ox = w * AnimPreviewRenderer.ORIGIN_X_RATIO;
                    float oy = h * AnimPreviewRenderer.ORIGIN_Y_RATIO;
                    float cur = wrap(AnimationLabPage.this.time, Math.max(1, (int)len));
                    FakeTransform base = g.getTransform();
                    g.translate(ox, oy);
                    if (opt.onion) {
                        int pc = Math.max(0, Math.min(3, opt.onionPrev));
                        int nc = Math.max(0, Math.min(3, opt.onionNext));
                        for (int step = Math.max(pc, nc); step >= 1; --step) {
                            if (step <= pc)
                                this.drawGhost(g, anim, cur - (float)step, len, scale,
                                        opt.onionPrevAlpha * this.ghostFalloff(step));
                            if (step <= nc)
                                this.drawGhost(g, anim, cur + (float)step, len, scale,
                                        opt.onionNextAlpha * this.ghostFalloff(step));
                        }
                    }
                    g.setGlobalAlpha(1.0f);
                    g.setComposite(0, 0, 0);
                    anim.setTime(cur);
                    anim.draw(g, new P(0.0f, 0.0f), scale);
                    g.setTransform(base);
                    g.delete(base);
                    g.setGlobalAlpha(1.0f);
                    g.setComposite(0, 0, 0);
                    if (opt.bounds) {
                        int[] b = null;
                        try {
                            b = AnimPreviewRenderer.boundsFor(anim, cur, w, h, scale);
                        } catch (Throwable th) {
                            b = null;
                        }
                        if (b != null)
                            this.drawBounds(g, b);
                    }
                    if (opt.axis)
                        this.drawAxis(g, w, h, ox, oy);
                }
            } catch (Throwable th) {
                /* a GL/driver failure must never break the page; keep the last presented frame */
            } finally {
                if (hasAnim) {
                    try {
                        anim.sele = oldSele;
                    } catch (Throwable th) {
                    }
                    try {
                        this.restoreTime(anim, oldTime);
                    } catch (Throwable th) {
                    }
                }
                try {
                    CommonStatic.getConfig().ref = oldRef;
                } catch (Throwable th) {
                }
                try {
                    page.view.ViewBox.Conf.white = oldWhite;
                } catch (Throwable th) {
                }
                if (g != null) {
                    try {
                        g.dispose();
                    } catch (Throwable th) {
                    }
                }
                try {
                    drawable.getGL().getGL2().glFlush();
                } catch (Throwable th) {
                }
            }
        }

        private void paintBackground(GL2 gl, jogl.util.GLGraphics g, int w, int h,
                AnimPreviewRenderer.Options opt) {
            AnimPreviewRenderer.Background bg = opt.background == null
                    ? AnimPreviewRenderer.Background.GRADIENT : opt.background;
            if (bg == AnimPreviewRenderer.Background.VIEWER) {
                int c = -1;
                try {
                    c = AnimViewerBg.get();
                } catch (Throwable th) {
                    c = -1;
                }
                if (c != -1) {
                    int b = c & 0xFF;
                    int gr = (c >> 8) & 0xFF;
                    int r = (c >> 16) & 0xFF;
                    try {
                        gl.glClearColor((float)r / 255.0f, (float)gr / 255.0f, (float)b / 255.0f, 1.0f);
                        gl.glClear(GL2.GL_COLOR_BUFFER_BIT);
                    } catch (Throwable th) {
                    }
                    g.setColor(r, gr, b);
                    g.fillRect(0.0f, 0.0f, w, h);
                    return;
                }
                bg = AnimPreviewRenderer.Background.GRADIENT;
            }
            if (bg == AnimPreviewRenderer.Background.DARK) {
                g.setColor(24, 26, 32);
                g.fillRect(0.0f, 0.0f, w, h);
                return;
            }
            if (bg == AnimPreviewRenderer.Background.LIGHT) {
                g.setColor(242, 244, 248);
                g.fillRect(0.0f, 0.0f, w, h);
                return;
            }
            if (bg == AnimPreviewRenderer.Background.CHECKER) {
                final int cell = 20;
                g.setColor(205, 207, 212);
                g.fillRect(0.0f, 0.0f, w, h);
                g.setColor(235, 237, 240);
                for (int y = 0; y < h; y += cell)
                    for (int x = 0; x < w; x += cell)
                        if (((x / cell + y / cell) & 1) == 1)
                            g.fillRect((float)x, (float)y, (float)cell, (float)cell);
                return;
            }
            int[] c0 = {70, 140, 160};
            int[] c1 = {85, 185, 205};
            float cx = w / 2.0f;
            float cy = h / 2.0f;
            g.gradRect(0.0f, 0.0f, w, h / 2.0f, cx, 0.0f, c0, cx, cy, c1);
            g.gradRect(0.0f, h / 2.0f, w, h / 2.0f, cx, cy, c1, cx, h, c0);
        }

        private float ghostFalloff(int distance) {
            return distance <= 1 ? 1.0f : (float)Math.pow(0.72, (double)(distance - 1));
        }

        private void drawGhost(jogl.util.GLGraphics g, EAnimI anim, float frame, float len, float scale,
                float alpha) {
            if (alpha <= 0.0f)
                return;
            float ft = frame;
            while (ft < 0.0f)
                ft += len;
            while (ft >= len)
                ft -= len;
            float a = Math.max(0.0f, Math.min(1.0f, alpha));
            try {
                anim.setTime(ft);
                g.setGlobalAlpha(a);
                anim.draw(g, new P(0.0f, 0.0f), scale);
            } finally {
                g.setGlobalAlpha(1.0f);
            }
        }

        private void restoreTime(EAnimI anim, float oldTime) {
            if (anim == null)
                return;
            float t = Float.isNaN(oldTime) ? 0.0f : oldTime;
            if (t < 0.0f && anim instanceof EAnimD) {
                ((EAnimD<?>)anim).f = t;
                return;
            }
            anim.setTime(t);
        }

        private void drawAxis(jogl.util.GLGraphics g, int w, int h, float ox, float oy) {
            int cx = Math.round(ox);
            int cy = Math.round(oy);
            g.colRect(0.0f, cy - 2.0f, w, 5.0f, 20, 20, 20, 160);
            g.colRect(0.0f, cy - 1.0f, w, 2.0f, 255, 96, 96, 255);
            g.colRect(cx - 2.0f, 0.0f, 5.0f, h, 20, 20, 20, 160);
            g.colRect(cx - 1.0f, 0.0f, 2.0f, h, 96, 230, 120, 255);
            g.colRect(cx - 6.0f, cy - 6.0f, 12.0f, 12.0f, 20, 20, 20, 255);
            g.colRect(cx - 5.0f, cy - 5.0f, 10.0f, 10.0f, 255, 245, 120, 255);
        }

        private void drawBounds(jogl.util.GLGraphics g, int[] b) {
            int x = b[0];
            int y = b[1];
            int w = Math.max(1, b[2] - b[0] + 1);
            int h = Math.max(1, b[3] - b[1] + 1);
            /* dark outer frame (AWT draws it at -1 inset), then the gold frame */
            g.colRect(x - 1.0f, y - 1.0f, w + 2.0f, 2.0f, 20, 20, 20, 170);
            g.colRect(x - 1.0f, y + h - 1.0f, w + 2.0f, 2.0f, 20, 20, 20, 170);
            g.colRect(x - 1.0f, y - 1.0f, 2.0f, h + 2.0f, 20, 20, 20, 170);
            g.colRect(x + w - 1.0f, y - 1.0f, 2.0f, h + 2.0f, 20, 20, 20, 170);
            g.colRect(x, y, w, 2.0f, 255, 214, 64, 255);
            g.colRect(x, y + h - 2.0f, w, 2.0f, 255, 214, 64, 255);
            g.colRect(x, y, 2.0f, h, 255, 214, 64, 255);
            g.colRect(x + w - 2.0f, y, 2.0f, h, 255, 214, 64, 255);
            int t = Math.min(10, Math.min(w, h) / 3);
            if (t > 0) {
                g.colRect(x, y, t, 2.0f, 255, 214, 64, 255);
                g.colRect(x, y, 2.0f, t, 255, 214, 64, 255);
                g.colRect(x + w - t, y, t, 2.0f, 255, 214, 64, 255);
                g.colRect(x + w - 2.0f, y, 2.0f, t, 255, 214, 64, 255);
                g.colRect(x, y + h - 2.0f, t, 2.0f, 255, 214, 64, 255);
                g.colRect(x, y + h - t, 2.0f, t, 255, 214, 64, 255);
                g.colRect(x + w - t, y + h - 2.0f, t, 2.0f, 255, 214, 64, 255);
                g.colRect(x + w - 2.0f, y + h - t, 2.0f, t, 255, 214, 64, 255);
            }
        }
    }

    private final class PreviewPanel extends javax.swing.JPanel implements java.awt.event.MouseListener {
        private static final long serialVersionUID = 1L;
        private GLPreview glPreview;

        PreviewPanel() {
            this.setOpaque(true);
            this.setBackground(Color.BLACK);
            this.setFocusable(true);
            this.addMouseListener(this);
            // R167: render the live preview on the GPU when JOGL and the GL image pipeline are active.
            if (MainBCU.USE_JOGL && common.system.fake.ImageBuilder.builder instanceof jogl.util.GLIB) {
                try {
                    GLPreview gp = new GLPreview();
                    this.glPreview = gp;
                    this.setLayout(new java.awt.BorderLayout());
                    this.add(gp, java.awt.BorderLayout.CENTER);
                    gp.addMouseListener(this);
                } catch (Throwable th) {
                    this.glPreview = null;
                    this.removeAll();
                    this.setLayout(null);
                }
            }
        }

        @Override
        public void repaint(long tm, int x, int y, int width, int height) {
            super.repaint(tm, x, y, width, height);
            GLPreview gp = this.glPreview;
            if (gp != null)
                gp.repaint(tm, x, y, width, height);
        }

        @Override public void mousePressed(MouseEvent e) {
            try {
                this.requestFocusInWindow();
            } catch (Throwable th) {
            }
        }

        @Override public void mouseClicked(MouseEvent e) {
        }

        @Override public void mouseReleased(MouseEvent e) {
        }

        @Override public void mouseEntered(MouseEvent e) {
        }

        @Override public void mouseExited(MouseEvent e) {
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            int w = this.getWidth();
            int h = this.getHeight();
            if (w <= 0 || h <= 0)
                return;
            if (this.glPreview != null)
                return;
            ++AnimationLabPage.this.previewPaintCount;
            if (AnimationLabPage.this.previewBuf == null || AnimationLabPage.this.previewBuf.getWidth() != w
                    || AnimationLabPage.this.previewBuf.getHeight() != h) {
                if (AnimationLabPage.this.previewG != null) {
                    try {
                        AnimationLabPage.this.previewG.dispose();
                    } catch (Throwable th) {
                    }
                }
                AnimationLabPage.this.previewBuf = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                AnimationLabPage.this.previewG = AnimationLabPage.this.previewBuf.createGraphics();
            }
            if (AnimationLabPage.this.previewG == null)
                return;
            try {
                AnimPreviewRenderer.render(AnimationLabPage.this.previewG, AnimationLabPage.this.entity,
                        AnimationLabPage.this.time, w, h,
                        AnimationLabPage.this.options());
            } catch (Throwable th) {

            }
            Graphics2D out = (Graphics2D) g0;
            out.drawImage(AnimationLabPage.this.previewBuf, 0, 0, null);
        }

        @Override
        public void removeNotify() {
            if (AnimationLabPage.this.previewG != null) {
                try {
                    AnimationLabPage.this.previewG.dispose();
                } catch (Throwable th) {
                }
                AnimationLabPage.this.previewG = null;
            }
            AnimationLabPage.this.previewBuf = null;
            super.removeNotify();
        }
    }
}
