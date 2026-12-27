
package page.anim;

import common.CommonStatic;
import common.pack.PackData;
import common.pack.UserProfile;
import common.util.anim.AnimU;
import common.util.anim.MaAnim;
import common.util.anim.MaModel;
import common.util.unit.Enemy;
import common.util.unit.Form;
import common.util.unit.Unit;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import page.JBTN;
import page.JCB;
import page.JL;
import page.Page;

public class DataPackCheckPage extends Page {
    private static final long serialVersionUID = 1L;
    private final JBTN back = new JBTN(0, "back");
    private final JL title = new JL(0, "packchecktitle");
    private final JBTN scan = new JBTN(0, "packcheckscan");
    private final JBTN export = new JBTN(0, "packcheckexport");
    private final JCB forceHigherPack = new JCB(0, "packforcehigherpack");
    private final JTextArea text = new JTextArea();
    private final JScrollPane scroll = new JScrollPane(this.text);

    public DataPackCheckPage(Page p) {
        super(p);
        this.add(this.back);
        this.add(this.title);
        this.add(this.scan);
        this.add(this.export);
        this.add(this.forceHigherPack);
        this.add(this.scroll);
        this.text.setEditable(false);
        this.text.setLineWrap(false);
        this.text.setText(Page.get(0, "packcheckempty"));
        this.back.setLnr(e -> this.changePanel(this.getFront()));
        this.scan.setLnr(e -> this.run());
        this.export.setLnr(e -> this.export());
        this.forceHigherPack.setSelected(CommonStatic.getConfig().packForceHigherVersion);
        this.forceHigherPack.addActionListener(e ->
                CommonStatic.getConfig().packForceHigherVersion = this.forceHigherPack.isSelected());
        try {
            String tip = Page.get(0, "tip_packForceHigherPack");
            if (tip != null && !tip.isEmpty() && !tip.equals("tip_packForceHigherPack"))
                this.forceHigherPack.setToolTipText(tip);
        } catch (Throwable th) {
        }
    }

    @Override
    protected javax.swing.JButton getBackButton() {
        return this.back;
    }

    @Override
    protected void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        DataPackCheckPage.set(this.back, x, y, 0, 0, 200, 50);
        DataPackCheckPage.set(this.title, x, y, 220, 0, 1100, 50);
        DataPackCheckPage.set(this.scan, x, y, 1650, 0, 300, 50);
        DataPackCheckPage.set(this.export, x, y, 1960, 0, 300, 50);
        DataPackCheckPage.set(this.forceHigherPack, x, y, 50, 82, 1200, 42);
        DataPackCheckPage.set(this.scroll, x, y, 50, 136, 2200, 1124);
    }

    private void run() {
        this.scan.setEnabled(false);
        this.export.setEnabled(false);
        this.text.setText(Page.get(0, "packcheckscanning"));
        new javax.swing.SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return buildReport();
            }

            @Override
            protected void done() {
                try {
                    text.setText(get());
                    text.setCaretPosition(0);
                } catch (Throwable t) {
                    text.setText(Page.get(0, "packcheckfail") + "\n" + t);
                } finally {
                    scan.setEnabled(true);
                    export.setEnabled(true);
                }
            }
        }.execute();
    }

    private String buildReport() {
        long start = System.currentTimeMillis();
        StringBuilder b = new StringBuilder();
        int packs = 0, units = 0, forms = 0, enemies = 0, bgs = 0, musics = 0, stages = 0, bad = 0, warnings = 0;
        List<String> badLines = new ArrayList<String>();
        List<String> warnLines = new ArrayList<String>();
        try {
            for (PackData.UserPack pack : UserProfile.getUserPacks()) {
                ++packs;
                String pn = pack.desc == null ? "?" : pack.desc.names.toString();
                for (Unit u : pack.units.getList()) {
                    ++units;
                    if (u.forms == null)
                        continue;
                    for (Form f : u.forms) {
                        if (f == null)
                            continue;
                        ++forms;
                        List<String> fb = new ArrayList<String>();
                        List<String> fw = new ArrayList<String>();
                        checkForm(f, fb, fw);
                        for (String r : fb)
                            badLines.add("[unit] " + pn + " / " + u + " / " + f.name + " : " + r);
                        for (String r : fw)
                            warnLines.add("[unit warn] " + pn + " / " + u + " / " + f.name + " : " + r);
                        bad += fb.size();
                        warnings += fw.size();
                    }
                }
                for (Enemy e : pack.enemies.getList()) {
                    ++enemies;
                    List<String> eb = new ArrayList<String>();
                    List<String> ew = new ArrayList<String>();
                    checkEnemy(e, eb, ew);
                    for (String r : eb)
                        badLines.add("[enemy] " + pn + " / " + e.name + " : " + r);
                    for (String r : ew)
                        warnLines.add("[enemy warn] " + pn + " / " + e.name + " : " + r);
                    bad += eb.size();
                    warnings += ew.size();
                }
                for (common.util.pack.Background bg : pack.bgs.getList()) {
                    ++bgs;
                    if (bg == null || bg.img == null) {
                        ++warnings;
                        warnLines.add("[asset warn] " + pn + " / background : missing image");
                    }
                }
                for (common.util.stage.Music mu : pack.musics.getList()) {
                    ++musics;
                    if (mu == null || mu.data == null) {
                        ++warnings;
                        warnLines.add("[asset warn] " + pn + " / music : missing audio data");
                    }
                }
                for (common.util.stage.StageMap sm : pack.mc.maps.getList()) {
                    if (sm == null || sm.list == null)
                        continue;
                    for (common.util.stage.Stage st : sm.list) {
                        ++stages;
                        try {
                            if (st.bg != null && !st.bg.isNull() && st.bg.get() == null) {
                                ++warnings;
                                warnLines.add("[asset warn] " + pn + " / stage " + st.getID() + " : missing background");
                            }
                            if (st.bg1 != null && !st.bg1.isNull() && st.bg1.get() == null) {
                                ++warnings;
                                warnLines.add("[asset warn] " + pn + " / stage " + st.getID()
                                        + " : missing foreground background");
                            }
                            if (st.mus0 != null && !st.mus0.isNull() && st.mus0.get() == null) {
                                ++warnings;
                                warnLines.add("[asset warn] " + pn + " / stage " + st.getID() + " : missing music");
                            }
                            if (st.mus1 != null && !st.mus1.isNull() && st.mus1.get() == null) {
                                ++warnings;
                                warnLines.add("[asset warn] " + pn + " / stage " + st.getID() + " : missing boss music");
                            }
                        } catch (Throwable t) {
                            ++warnings;
                            warnLines.add("[asset warn] " + pn + " / stage " + st.getID() + " : " + t);
                        }
                    }
                }
            }
        } catch (Throwable t) {
            ++bad;
            badLines.add("pack scan error: " + t);
        }
        int[] files = new int[3];
        List<String> fileBad = new ArrayList<String>();
        scanFiles(files, fileBad, warnLines);
        bad += files[1];
        warnings += files[2];
        badLines.addAll(fileBad);
        b.append(Page.get(0, "packcheckresult")).append("\n\n");
        b.append("packs    : ").append(packs).append('\n');
        b.append("units    : ").append(units).append('\n');
        b.append("forms    : ").append(forms).append('\n');
        b.append("enemies  : ").append(enemies).append('\n');
        b.append("bgs      : ").append(bgs).append('\n');
        b.append("musics   : ").append(musics).append('\n');
        b.append("stages   : ").append(stages).append('\n');
        b.append("files    : ").append(files[0]).append('\n');
        b.append("warnings : ").append(warnings).append('\n');
        b.append("BAD      : ").append(bad).append('\n');
        b.append("time     : ").append(System.currentTimeMillis() - start).append(" ms\n\n");
        if (bad == 0 && warnings == 0)
            b.append(Page.get(0, "packcheckclean")).append('\n');
        else {
            if (!warnLines.isEmpty()) {
                b.append("Warnings:\n");
                for (String s : warnLines)
                    b.append(s).append('\n');
                b.append('\n');
            }
            if (!badLines.isEmpty()) {
                b.append(Page.get(0, "packcheckbad")).append('\n');
                for (String s : badLines)
                    b.append(s).append('\n');
            }
        }
        return b.toString();
    }

    private void checkForm(Form f, List<String> bad, List<String> warn) {
        if (f.anim == null) {
            bad.add("missing anim");
            return;
        }
        try {
            if (!(f.anim instanceof AnimU)) {
                bad.add("anim is not AnimU");
                return;
            }
            AnimU<?> au = (AnimU<?>)f.anim;
            if (au.loader == null) {
                bad.add("missing animation loader");
                return;
            }
            try {
                if (!au.loader.validate(AnimU.ImageKeeper.AnimationType.UNIT))
                    bad.add("invalid UNIT animation");
                List<String> invalid = au.loader.collectInvalidAnimation(AnimU.ImageKeeper.AnimationType.UNIT);
                for (String s : invalid)
                    bad.add("invalid animation: " + s);
            } catch (Throwable t) {
                bad.add("animation validation error: " + t);
            }
            if (au.getNum() == null)
                bad.add("missing sprite");
            if (au.loader.getIC() == null)
                bad.add("missing imgcut");
            if (au.loader.getMM() == null)
                bad.add("missing mamodel");
            if (au.loader.getMA() == null)
                bad.add("missing maanim");
            try {
                if (f.getEAnim(AnimU.UType.WALK) == null)
                    bad.add("cannot create WALK animation");
            } catch (Throwable t) {
                bad.add("WALK animation error: " + t);
            }
            if (f.du != null) {
                int n = f.du.getAtkCount();
                if (n <= 0)
                    warn.add("no attack data");
                for (int i = 0; i < n; ++i) {
                    try {
                        if (f.du.getAtkModel(i) == null)
                            warn.add("attack " + i + " is null");
                    } catch (Throwable t) {
                        warn.add("attack " + i + " error: " + t);
                    }
                }
                for (common.util.unit.Unit su : f.du.getUnitSummon()) {
                    if (su == null || su.forms == null || su.forms.length == 0)
                        warn.add("invalid unit summon reference");
                }
                for (common.util.unit.AbEnemy se : f.du.getEnemySummon()) {
                    if (se == null)
                        warn.add("invalid enemy summon reference");
                }
            }
            if (f.names == null || f.names.toString().trim().isEmpty())
                warn.add("missing unit name");
            if (f.description == null || blank(f.description.toString()))
                warn.add("missing unit description");
        } catch (Throwable t) {
            bad.add("form check error: " + t);
        }
    }

    private void checkEnemy(Enemy e, List<String> bad, List<String> warn) {
        if (e.anim == null) {
            bad.add("missing anim");
            return;
        }
        try {
            if (!(e.anim instanceof AnimU)) {
                bad.add("anim is not AnimU");
                return;
            }
            AnimU<?> au = (AnimU<?>)e.anim;
            if (au.loader == null) {
                bad.add("missing animation loader");
                return;
            }
            try {
                if (!au.loader.validate(AnimU.ImageKeeper.AnimationType.ENEMY))
                    bad.add("invalid ENEMY animation");
                List<String> invalid = au.loader.collectInvalidAnimation(AnimU.ImageKeeper.AnimationType.ENEMY);
                for (String s : invalid)
                    bad.add("invalid animation: " + s);
            } catch (Throwable t) {
                bad.add("animation validation error: " + t);
            }
            if (au.getNum() == null)
                bad.add("missing sprite");
            if (au.loader.getIC() == null)
                bad.add("missing imgcut");
            if (au.loader.getMM() == null)
                bad.add("missing mamodel");
            if (au.loader.getMA() == null)
                bad.add("missing maanim");
            try {
                if (e.getEAnim(AnimU.UType.WALK) == null)
                    bad.add("cannot create WALK animation");
            } catch (Throwable t) {
                bad.add("WALK animation error: " + t);
            }
            if (e.de != null) {
                int n = e.de.getAtkCount();
                if (n <= 0)
                    warn.add("no attack data");
                for (int i = 0; i < n; ++i) {
                    try {
                        if (e.de.getAtkModel(i) == null)
                            warn.add("attack " + i + " is null");
                    } catch (Throwable t) {
                        warn.add("attack " + i + " error: " + t);
                    }
                }
                for (common.util.unit.Unit su : e.de.getUnitSummon())
                    if (su == null || su.forms == null || su.forms.length == 0)
                        warn.add("invalid unit summon reference");
                for (common.util.unit.AbEnemy se : e.de.getEnemySummon())
                    if (se == null)
                        warn.add("invalid enemy summon reference");
            }
            if (e.names == null || e.names.toString().trim().isEmpty())
                warn.add("missing enemy name");
            if (e.description == null || blank(e.description.toString()))
                warn.add("missing enemy description");
        } catch (Throwable t) {
            bad.add("enemy check error: " + t);
        }
    }

    private static boolean blank(String s) {
        if (s == null)
            return true;
        String x = s.replace("<br>", "").replace("<br/>", "").replace(" ", "");
        return x.isEmpty();
    }

    private void scanFiles(int[] count, List<String> bad, List<String> warn) {
        List<File> files = new ArrayList<File>();
        try {
            File root = null;
            if (CommonStatic.ctx != null)
                root = CommonStatic.ctx.getWorkspaceFile("");
            if (root == null || !root.isDirectory())
                root = new File("workspace");
            collect(root, files);
        } catch (Throwable t) {
        }
        java.util.Set<String> warnedDirs = new java.util.HashSet<String>();
        for (File f : files) {
            boolean mm = f.getName().equals("mamodel.txt");
            boolean ma = f.getName().startsWith("maanim") && f.getName().endsWith(".txt");
            if (!mm && !ma)
                continue;
            ++count[0];
            File dir = f.getParentFile();
            String dk = dir == null ? "" : dir.getAbsolutePath();
            if (dir != null && warnedDirs.add(dk)) {
                if (!new File(dir, "sprite.png").isFile()) {
                    ++count[2];
                    warn.add("[file warn] " + dir.getAbsolutePath() + " : missing sprite.png");
                }
                if (!new File(dir, "mamodel.txt").isFile()) {
                    ++count[2];
                    warn.add("[file warn] " + dir.getAbsolutePath() + " : missing mamodel.txt");
                }
                if (!hasAnimFile(dir)) {
                    ++count[2];
                    warn.add("[file warn] " + dir.getAbsolutePath() + " : no maanim*.txt");
                }
            }
            try {
                if (!parse(f, mm))
                    throw new RuntimeException("parse returned null");
            } catch (Throwable t) {
                ++count[1];
                bad.add("[file] " + f.getAbsolutePath() + " : " + t);
            }
        }
    }

    private static boolean hasAnimFile(File dir) {
        File[] cs = dir.listFiles();
        if (cs == null)
            return false;
        for (File f : cs)
            if (f.getName().startsWith("maanim") && f.getName().endsWith(".txt"))
                return true;
        return false;
    }

    private void collect(File f, List<File> out) {
        if (f == null || !f.isDirectory() || out.size() > 30000)
            return;
        File[] cs = f.listFiles();
        if (cs == null)
            return;
        for (File c : cs) {
            if (c.isDirectory()) {
                if (skippedDir(c))
                    continue;
                this.collect(c, out);
            } else if (c.isFile()) {
                String n = c.getName();
                if (n.equals("mamodel.txt") || (n.startsWith("maanim") && n.endsWith(".txt")))
                    out.add(c);
            }
        }
    }

    private static boolean skippedDir(File d) {
        String n = d == null ? "" : d.getName();
        return "_autosave".equals(n) || "restore_backup".equals(n)
                || "anim_backup".equals(n) || "anim_fix_backup".equals(n);
    }

    private boolean parse(File f, boolean mamodel) throws Exception {
        List<String> lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
        if (lines.isEmpty())
            return false;
        Queue<String> q = new ArrayDeque<String>(lines);
        if (mamodel) {
            Constructor<?> c = MaModel.class.getDeclaredConstructor(Queue.class);
            c.setAccessible(true);
            c.newInstance(q);
            return true;
        }
        new MaAnim(q, false);
        return true;
    }

    private void export() {
        try {
            File f = null;
            if (CommonStatic.ctx != null)
                f = CommonStatic.ctx.getUserFile("datapack_report.txt");
            if (f == null) {
                File dir = new File("user");
                if (!dir.exists())
                    dir.mkdirs();
                f = new File(dir, "datapack_report.txt");
            }
            File dir = f.getParentFile();
            if (dir != null && !dir.exists())
                dir.mkdirs();
            OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(f), "UTF-8");
            w.write(this.text.getText());
            w.close();
            main.Opts.pop(Page.get(0, "packchecksaved") + "\n" + f.getAbsolutePath(),
                    Page.get(0, "packchecktitle"));
        } catch (Throwable t) {
            main.Opts.pop(Page.get(0, "packcheckfail"), Page.get(0, "packchecktitle"));
        }
    }
}
