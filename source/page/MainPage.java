
package page;

import common.pack.PackData;
import common.pack.UserProfile;
import common.util.stage.MapColc;
import io.BCUWriter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import main.MainBCU;
import main.Opts;
import page.BackupPage;
import page.ConfigPage;
import page.JBTN;
import page.LogPage;
import page.Page;
import page.anim.AnimationLabPage;
import page.anim.DataPackCheckPage;
import page.anim.DIYViewPage;
import page.anim.ImgCutEditPage;
import page.anim.MaAnimEditPage;
import page.anim.MaModelEditPage;
import page.AnimProductionPage;
import page.basis.BasisPage;
import page.battle.BattleInfoPage;
import page.battle.RecdManagePage;
import page.info.ComparePage;
import page.info.StageViewPage;
import page.info.filter.EnemyFindPage;
import page.info.filter.UnitFindPage;
import page.pack.PackEditPage;
import page.pack.ResourcePage;
import page.view.BGViewPage;
import page.view.CastleViewPage;
import page.view.EffectViewPage;
import page.view.EnemyViewPage;
import page.view.MusicPage;
import page.view.UnitViewPage;
import utilpc.OutlineText;

public class MainPage
extends Page {
    private static final long serialVersionUID = 1L;
    private final JLabel memo = new OutlineText.Label("");
    private final JLabel seicon = new OutlineText.Label("Source of enemy icon: battlecats-db.com");
    private final JLabel sgifau = new OutlineText.Label("Author of GIF exporter: Kevin Weiner, FM Software");
    private final JLabel welcome = new OutlineText.Label("Welcome " + MainBCU.author + "!");
    private final JLabel edition = new OutlineText.Label("BCU 0-5-8-13 Yuna's Animation Workshop 1.0.0.0");
    private final JBTN vuni = new JBTN(0, "vuni");
    private final JBTN vene = new JBTN(0, "vene");
    private final JBTN vsta = new JBTN(0, "vsta");
    private final JBTN vdiy = new JBTN(0, "vdiy");
    private final JBTN conf = new JBTN(0, "conf");
    private final JBTN veff = new JBTN(0, "veff");
    private final JBTN vcas = new JBTN(0, "vcas");
    private final JBTN vbgr = new JBTN(0, "vbgr");
    private final JBTN veif = new JBTN(0, "veif");
    private final JBTN vuif = new JBTN(0, "vuif");
    private final JBTN vmsc = new JBTN(0, "vmsc");
    private final JBTN bass = new JBTN(0, "bass");
    private final JBTN curr = new JBTN(0, "curr");
    private final JBTN pcus = new JBTN(0, "pcus");
    private final JBTN rply = new JBTN(0, "rply");
    private final JBTN caic = new JBTN(0, "caic");
    private final JBTN camm = new JBTN(0, "camm");
    private final JBTN cama = new JBTN(0, "cama");
    private final JBTN save = new JBTN(0, "save");
    private final JBTN allf = new JBTN(0, "allfile");
    private final JBTN auth = new JBTN(0, "author");
    private final JBTN comp = new JBTN(0, "compare");
    private final JBTN bckp = new JBTN(0, "backup");
    private final JBTN logs = new JBTN(0, "logs");
    private final JBTN alab = new JBTN(0, "animlabtitle");
    private final JBTN aprod = new JBTN(0, "animprod_title");
    private final JBTN dchk = new JBTN(0, "packchecktitle");
    private final JBTN refr = new JBTN(0, "refrtips");
    private final JLabel tips = new JLabel();

    public MainPage() {
        super((Page)null);
        this.ini();
    }

    @Override
    protected JButton getBackButton() {
        return null;
    }

    @Override
    protected void themeChanged() {
        this.tips.setBackground(BGCOLOR);
    }

    @Override
    protected void renew() {
        Runtime.getRuntime().gc();
        this.curr.setEnabled(BattleInfoPage.current != null);
        this.tips.setBackground(BGCOLOR);
        this.refrTips();
        this.setMemo();
    }

    @Override
    protected void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        MainPage.set(this.memo, x, y, 50, 30, 500, 50);
        MainPage.set(this.seicon, x, y, 50, 60, 500, 50);
        MainPage.set(this.sgifau, x, y, 50, 90, 800, 50);
        MainPage.set(this.welcome, x, y, 50, 120, 500, 50);
        MainPage.set(this.edition, x, y, 50, 160, 700, 50);
        MainPage.set(this.vuni, x, y, 600, 200, 200, 50);
        MainPage.set(this.vene, x, y, 600, 300, 200, 50);
        MainPage.set(this.veff, x, y, 600, 400, 200, 50);
        MainPage.set(this.vcas, x, y, 600, 500, 200, 50);
        MainPage.set(this.vbgr, x, y, 600, 600, 200, 50);
        MainPage.set(this.vmsc, x, y, 600, 700, 200, 50);
        MainPage.set(this.allf, x, y, 600, 800, 200, 50);
        MainPage.set(this.conf, x, y, 900, 200, 200, 50);
        MainPage.set(this.save, x, y, 900, 300, 200, 50);
        MainPage.set(this.bass, x, y, 900, 400, 200, 50);
        MainPage.set(this.bckp, x, y, 900, 500, 200, 50);
        MainPage.set(this.curr, x, y, 900, 600, 200, 50);
        MainPage.set(this.auth, x, y, 900, 700, 200, 50);
        MainPage.set(this.refr, x, y, 900, 800, 200, 50);
        MainPage.set(this.vsta, x, y, 1200, 200, 200, 50);
        MainPage.set(this.veif, x, y, 1200, 300, 200, 50);
        MainPage.set(this.vuif, x, y, 1200, 400, 200, 50);
        MainPage.set(this.comp, x, y, 1200, 500, 200, 50);
        MainPage.set(this.pcus, x, y, 1200, 600, 200, 50);
        MainPage.set(this.rply, x, y, 1200, 700, 200, 50);
        MainPage.set(this.logs, x, y, 1200, 800, 200, 50);
        MainPage.set(this.vdiy, x, y, 1500, 200, 200, 50);
        MainPage.set(this.caic, x, y, 1500, 300, 200, 50);
        MainPage.set(this.camm, x, y, 1500, 400, 200, 50);
        MainPage.set(this.cama, x, y, 1500, 500, 200, 50);
        MainPage.set(this.alab, x, y, 1500, 600, 200, 50);
        MainPage.set(this.aprod, x, y, 1500, 700, 200, 50);
        MainPage.set(this.dchk, x, y, 1500, 800, 200, 50);
        MainPage.set(this.tips, x, y, 600, 900, 1100, 200);
    }

    private void addListeners() {
        this.vuni.setLnr(() -> new UnitViewPage(this));
        this.vene.setLnr(() -> new EnemyViewPage(this));
        this.vsta.setLnr(() -> new StageViewPage(this, MapColc.values()));
        this.vdiy.setLnr(() -> new DIYViewPage(this));
        this.conf.setLnr(() -> new ConfigPage(this));
        this.veff.setLnr(() -> new EffectViewPage(this));
        this.vcas.setLnr(() -> new CastleViewPage(this));
        this.vbgr.setLnr(() -> new BGViewPage(this));
        this.veif.setLnr(() -> new EnemyFindPage(this));
        this.vuif.setLnr(() -> new UnitFindPage(this));
        this.bass.setLnr(() -> new BasisPage(this));
        this.curr.setLnr(() -> BattleInfoPage.current);
        this.pcus.setLnr(() -> new PackEditPage(this));
        this.caic.setLnr(() -> new ImgCutEditPage(this));
        this.camm.setLnr(() -> new MaModelEditPage(this));
        this.cama.setLnr(() -> new MaAnimEditPage(this));
        this.alab.setLnr(() -> new AnimationLabPage(this));
        this.aprod.setLnr(() -> new AnimProductionPage(this));
        this.dchk.setLnr(() -> new DataPackCheckPage(this));
        this.save.setLnr(e -> BCUWriter.writeData());
        this.vmsc.setLnr(() -> new MusicPage(this));
        this.rply.setLnr(() -> new RecdManagePage(this));
        this.allf.setLnr(() -> new ResourcePage(this));
        this.bckp.setLnr(() -> new BackupPage(this, true));
        this.logs.setLnr(() -> new LogPage(this));
        this.auth.setLnr(e -> {
            String author = Opts.read("Decide your author name");
            if (author == null) {
                return;
            }
            author = author.trim();
            for (PackData.UserPack p : UserProfile.getUserPacks()) {
                if (!p.editable) continue;
                p.desc.author = author;
            }
            MainBCU.author = author;
            if (!author.isEmpty()) {
                this.welcome.setVisible(true);
                this.welcome.setText("Welcome " + MainBCU.author + "!");
            } else {
                this.welcome.setVisible(false);
            }
        });
        this.comp.setLnr(() -> new ComparePage(this));
        this.refr.setLnr(c -> this.refrTips());
    }

    private void ini() {
        this.add(this.vuni);
        this.vuni.setToolTipText(MainPage.get(0, "vunitip"));
        this.add(this.vene);
        this.vene.setToolTipText(MainPage.get(0, "venetip"));
        this.add(this.vsta);
        this.vsta.setToolTipText(MainPage.get(0, "vstatip"));
        this.add(this.vdiy);
        this.vdiy.setToolTipText(MainPage.get(0, "vdiytip"));
        this.add(this.conf);
        this.conf.setToolTipText(MainPage.get(0, "conftip"));
        this.add(this.veff);
        this.veff.setToolTipText(MainPage.get(0, "vefftip"));
        this.add(this.vcas);
        this.vcas.setToolTipText(MainPage.get(0, "vcastip"));
        this.add(this.vbgr);
        this.vbgr.setToolTipText(MainPage.get(0, "vbgrtip"));
        this.add(this.veif);
        this.veif.setToolTipText(MainPage.get(0, "veiftip"));
        this.add(this.vuif);
        this.vuif.setToolTipText(MainPage.get(0, "vuiftip"));
        this.add(this.vmsc);
        this.vmsc.setToolTipText(MainPage.get(0, "vmsctip"));
        this.add(this.bass);
        this.bass.setToolTipText(MainPage.get(0, "basstip"));
        this.add(this.memo);
        this.add(this.curr);
        this.curr.setToolTipText(MainPage.get(0, "currtip"));
        this.add(this.pcus);
        this.pcus.setToolTipText(MainPage.get(0, "pcustip"));
        this.add(this.caic);
        this.caic.setToolTipText(MainPage.get(0, "caictip"));
        this.add(this.camm);
        this.camm.setToolTipText(MainPage.get(0, "cammtip"));
        this.add(this.cama);
        this.cama.setToolTipText(MainPage.get(0, "camatip"));
        this.add(this.alab);
        this.alab.setToolTipText(MainPage.get(0, "animlabtip"));
        this.add(this.aprod);
        this.aprod.setToolTipText(MainPage.get(0, "animprod_hint"));
        this.add(this.dchk);
        this.dchk.setToolTipText(MainPage.get(0, "packchecktitle"));
        this.add(this.save);
        this.save.setToolTipText(MainPage.get(0, "savetip"));
        this.add(this.seicon);
        this.add(this.sgifau);
        this.add(this.welcome);
        this.add(this.edition);
        this.add(this.rply);
        this.rply.setToolTipText(MainPage.get(0, "rplytip"));
        this.add(this.allf);
        this.allf.setToolTipText(MainPage.get(0, "allftip"));
        this.add(this.auth);
        this.auth.setToolTipText(MainPage.get(0, "authtip"));
        this.add(this.comp);
        this.comp.setToolTipText(MainPage.get(0, "comptip"));
        this.add(this.bckp);
        this.bckp.setToolTipText(MainPage.get(0, "bckptip"));
        this.add(this.logs);
        this.logs.setToolTipText("");
        this.add(this.refr);
        this.add(this.tips);
        this.tips.setBorder(BorderFactory.createEtchedBorder());
        this.tips.setOpaque(true);
        this.tips.setBackground(BGCOLOR);
        this.tips.setHorizontalAlignment(0);
        this.welcome.setVisible(!MainBCU.author.isEmpty());
        this.setMemo();
        this.refrTips();
        this.addListeners();
        // R171: warm large workspace sprite sheets on a low-priority background thread.
        try {
            common.system.fake.ImageLoadCache.preloadWorkspaceInBackground();
        } catch (Throwable th) {
        }
    }

    private void setMemo() {
        long f = Runtime.getRuntime().freeMemory();
        long t = Runtime.getRuntime().totalMemory();
        long m = Runtime.getRuntime().maxMemory();
        double per = 100.0 * (double)(t - f) / (double)m;
        this.memo.setText("memory used: " + (t - f >> 20) + " MB / " + (m >> 20) + " MB, " + (int)per + "%");
    }

    private void refrTips() {
        String[] tipLang = MainPage.get(0, "tip", 16);
        this.tips.setText("<html>" + tipLang[(int)(Math.random() * (double)tipLang.length)] + "</html>");
    }
}
