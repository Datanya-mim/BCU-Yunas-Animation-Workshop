
package page.anim;

import common.CommonStatic;
import common.system.files.FileData;
import common.util.anim.MaAnim;
import common.util.anim.MaModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import page.JBTN;
import page.JL;
import page.Page;

public class AnimCompatCheckPage
extends Page {
    private static final long serialVersionUID = 1L;
    private final JBTN back = new JBTN(0, "back");
    private final JL title = new JL(0, "animcompattitle");
    private final JBTN scan = new JBTN(0, "animcompatscan");
    private final JTextArea report = new JTextArea();
    private final JScrollPane scroll = new JScrollPane(this.report);

    public AnimCompatCheckPage(Page p) {
        super(p);
        this.add(this.back);
        this.add(this.title);
        this.add(this.scan);
        this.add(this.scroll);
        this.report.setEditable(false);
        this.report.setLineWrap(true);
        this.report.setWrapStyleWord(true);
        this.report.setText(Page.get(0, "animcompatempty"));
        this.back.setLnr(e -> this.changePanel(this.getFront()));
        this.scan.setLnr(e -> this.runScan());
    }

    @Override
    protected JButton getBackButton() {
        return this.back;
    }

    @Override
    protected void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        AnimCompatCheckPage.set(this.back, x, y, 0, 0, 200, 50);
        AnimCompatCheckPage.set(this.title, x, y, 220, 0, 1100, 50);
        AnimCompatCheckPage.set(this.scan, x, y, 1850, 0, 400, 50);
        AnimCompatCheckPage.set(this.scroll, x, y, 50, 80, 2200, 1180);
    }

    private void runScan() {
        long start = System.currentTimeMillis();
        List<File> files = new ArrayList<File>();
        try {
            File root = null;
            if (CommonStatic.ctx != null) {
                try {
                    root = CommonStatic.ctx.getWorkspaceFile("");
                } catch (Throwable t) {
                }
            }
            if (root == null || !root.isDirectory())
                root = new File("workspace");
            this.collect(root, files);
        } catch (Throwable t) {
        }
        int mm = 0, ma = 0, bad = 0;
        StringBuilder bads = new StringBuilder();
        for (File f : files) {
            boolean isMm = f.getName().equals("mamodel.txt");
            boolean isMa = f.getName().startsWith("maanim") && f.getName().endsWith(".txt");
            if (!isMm && !isMa)
                continue;
            if (isMm) ++mm; else ++ma;
            try {
                if (!this.parse(f, isMm))
                    throw new RuntimeException("parse returned null");
            } catch (Throwable t) {
                ++bad;
                if (bads.length() < 30000)
                    bads.append(f.getAbsolutePath()).append(": ").append(t).append('\n');
            }
        }
        this.report.setCaretPosition(0);
        this.report.setText(
                Page.get(0, "animcompatresult") + "\n\n" +
                "maanim : " + ma + "\n" +
                "mamodel: " + mm + "\n" +
                "OK     : " + (ma + mm - bad) + "\n" +
                "BAD    : " + bad + "\n" +
                "time   : " + (System.currentTimeMillis() - start) + " ms\n\n" +
                (bad == 0 ? Page.get(0, "animcompatclean") : Page.get(0, "animcompatbad") + "\n" + bads));
    }

    private void collect(File f, List<File> out) {
        if (f == null || !f.isDirectory() || out.size() > 20000)
            return;
        File[] cs = f.listFiles();
        if (cs == null)
            return;
        for (File c : cs) {
            if (c.isDirectory()) {
                if (out.size() > 20000)
                    return;
                this.collect(c, out);
            } else if (c.isFile()) {
                String n = c.getName();
                if (n.equals("mamodel.txt") || (n.startsWith("maanim") && n.endsWith(".txt")))
                    out.add(c);
            }
        }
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
}
