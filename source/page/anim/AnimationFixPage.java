
package page.anim;

import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.Border;
import page.JBTN;
import page.JL;
import page.Page;

public class AnimationFixPage extends Page {
    private static final long serialVersionUID = 1L;

    private static final int STEP_CHOOSE = 1;
    private static final int STEP_REVIEW = 2;
    private static final int STEP_RUN = 3;

    private static final Border STEP_ON = BorderFactory.createEtchedBorder();
    private static final Border STEP_OFF = BorderFactory.createEmptyBorder(2, 2, 2, 2);

    private final JBTN back = new JBTN(0, "back");
    private final JL title = new JL(0, "animfixpage");
    private final JL hint = new JL(0, "animfixpagehint");

    private final JL step1 = new JL(0, "animfixstep1");
    private final JL step2 = new JL(0, "animfixstep2");
    private final JL step3 = new JL(0, "animfixstep3");

    private final JL chooseHint = new JL(0, "animfixselect");
    private final JBTN toOriginal = new JBTN(0, "animfixoriginal");
    private final JBTN to11C = new JBTN(0, "animfixfork");
    private final JBTN format = new JBTN(0, "animfixformat");

    private final JL detailTitle = new JL(0, "animfixtitle");
    private final JL detailDesc = new JL(0, "animfixorigindesc");
    private final JL detailConfirm = new JL(0, "animfixconfirm");

    private final JBTN prev = new JBTN(0, "prev");
    private final JBTN next = new JBTN(0, "next");
    private final JBTN preview = new JBTN(0, "animfixpreview");
    private final JL previewInfo = new JL(0, "animfixpreviewnone");
    private final JBTN run = new JBTN(0, "animfixrun");
    private final JBTN reload = new JBTN(0, "animfixreload");
    private final JTextArea info = new JTextArea();
    private final JScrollPane scroll = new JScrollPane(this.info);

    private int action = -1;
    private int step = STEP_CHOOSE;
    private boolean running;
    private boolean previewMode;

    public AnimationFixPage(Page p) {
        super(p);
        this.add(this.back);
        this.add(this.title);
        this.add(this.hint);
        this.add(this.step1);
        this.add(this.step2);
        this.add(this.step3);
        this.add(this.chooseHint);
        this.add(this.toOriginal);
        this.add(this.to11C);
        this.add(this.format);
        this.format.setForeground(new java.awt.Color(0xB0, 0x40, 0x00));
        this.add(this.detailTitle);
        this.add(this.detailDesc);
        this.add(this.detailConfirm);
        this.add(this.prev);
        this.add(this.next);
        this.add(this.preview);
        this.add(this.previewInfo);
        this.add(this.run);
        this.add(this.reload);
        this.add(this.scroll);

        this.info.setEditable(false);
        this.info.setLineWrap(true);
        this.info.setWrapStyleWord(true);
        this.info.setText(Page.get(0, "animfixselect"));

        this.back.setLnr(e -> this.changePanel(this.getFront()));
        this.toOriginal.setLnr(e -> this.choose(0));
        this.to11C.setLnr(e -> this.choose(1));
        this.format.setLnr(e -> this.choose(2));
        this.prev.setLnr(e -> this.showStep(this.step - 1));
        this.next.setLnr(e -> this.showStep(this.step + 1));
        this.preview.setLnr(e -> this.previewNow());
        this.run.setLnr(e -> this.runNow());
        this.reload.setLnr(e -> {
            if (!main.Opts.conf(Page.get(0, "animfixreloadconfirm")))
                return;
            this.start(AnimationFixer::reloadWorkspace);
        });
        this.showStep(STEP_CHOOSE);
    }

    private void choose(int a) {
        if (this.running)
            return;
        this.action = a;
        this.previewInfo.setText(0, "animfixpreviewnone");
        this.showStep(STEP_REVIEW);
    }

    private void previewNow() {
        if (this.running || this.action < 0)
            return;
        this.previewMode = true;
        this.previewInfo.setText(0, "animfixworking");
        final int action = this.action;
        this.start(() -> {
            int[] n = AnimationFixer.preview(action);
            String head = Page.get(0, "animfixpreviewfiles") + " " + n[0];
            if (n[1] > 0)
                head += "   " + Page.get(0, "animfixpreviewlines") + " " + n[1];
            return head;
        });
    }

    private void runNow() {
        if (this.running || this.action < 0)
            return;
        if (!main.Opts.conf(Page.get(0, this.confirmKey())))
            return;
        if (this.action == 0) {
            this.start(AnimationFixer::fixWorkspace);
        } else if (this.action == 1) {
            this.start(AnimationFixer::fixWorkspaceTo11C);
        } else {
            this.start(AnimationFixer::fixFormat);
        }
    }

    private String titleKey() {
        if (this.action == 1)
            return "animfixtitle11";
        if (this.action == 2)
            return "animfmttitle";
        return "animfixtitle";
    }

    private String descKey() {
        if (this.action == 1)
            return "animfixforkdesc";
        if (this.action == 2)
            return "animfixformatdesc";
        return "animfixorigindesc";
    }

    private String confirmKey() {
        if (this.action == 1)
            return "animfix11confirm";
        if (this.action == 2)
            return "animfmtconfirm";
        return "animfixconfirm";
    }

    private void showStep(int s) {
        if (s < STEP_CHOOSE)
            s = STEP_CHOOSE;
        if (s > STEP_RUN)
            s = STEP_RUN;
        this.step = s;
        if (this.action >= 0) {

            this.detailTitle.setText(0, this.titleKey());
            this.detailDesc.setText(0, this.descKey());
            this.detailConfirm.setText(0, this.confirmKey());
        }
        boolean choose = s == STEP_CHOOSE;
        boolean review = s == STEP_REVIEW;
        boolean execute = s == STEP_RUN;
        this.chooseHint.setVisible(choose);
        this.toOriginal.setVisible(choose);
        this.to11C.setVisible(choose);
        this.format.setVisible(choose);
        this.detailTitle.setVisible(!choose);
        this.detailDesc.setVisible(!choose);
        this.detailConfirm.setVisible(!choose);
        this.prev.setVisible(!choose);
        this.next.setVisible(review);
        this.preview.setVisible(review);
        this.previewInfo.setVisible(review);
        this.run.setVisible(execute);
        this.reload.setVisible(execute);
        this.scroll.setVisible(execute);
        this.step1.setBorder(choose ? STEP_ON : STEP_OFF);
        this.step2.setBorder(review ? STEP_ON : STEP_OFF);
        this.step3.setBorder(execute ? STEP_ON : STEP_OFF);
        this.applyControlState();

        this.revalidate();
        this.repaint();
    }

    private void applyControlState() {
        boolean idle = !this.running;
        this.back.setEnabled(idle);
        this.toOriginal.setEnabled(idle);
        this.to11C.setEnabled(idle);
        this.format.setEnabled(idle);
        this.prev.setEnabled(idle && this.step > STEP_CHOOSE);
        this.next.setEnabled(idle && this.step == STEP_REVIEW);
        this.preview.setEnabled(idle && this.step == STEP_REVIEW && this.action >= 0);
        this.run.setEnabled(idle && this.step == STEP_RUN && this.action >= 0);
        this.reload.setEnabled(idle && this.step == STEP_RUN);
    }

    private void start(java.util.function.Supplier<String> task) {
        if (this.running)
            return;
        this.running = true;
        this.applyControlState();
        this.info.setText(Page.get(0, "animfixworking"));
        this.info.setCaretPosition(0);
        new javax.swing.SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return task.get();
            }

            @Override
            protected void done() {
                boolean preview = previewMode;
                try {
                    String result = get();
                    if (preview) {
                        previewInfo.setText(result == null ? "" : result);
                        info.setText(Page.get(0, "animfixselect"));
                    } else {
                        info.setText(result == null ? "" : result);
                    }
                } catch (Throwable t) {

                    String msg = "animation fix failed: " + t;
                    if (preview)
                        previewInfo.setText(msg);
                    else
                        info.setText(msg);
                } finally {
                    try {
                        info.setCaretPosition(0);
                    } catch (Throwable ignored) {
                    }
                    previewMode = false;
                    running = false;
                    applyControlState();
                }
            }
        }.execute();
    }

    @Override
    protected javax.swing.JButton getBackButton() {
        return this.back;
    }

    @Override
    protected void resized(int x, int y) {
        this.setBounds(0, 0, x, y);
        set(this.back, x, y, 0, 0, 200, 50);
        set(this.title, x, y, 220, 0, 1100, 50);
        set(this.hint, x, y, 100, 70, 2100, 60);

        set(this.step1, x, y, 100, 150, 680, 70);
        set(this.step2, x, y, 800, 150, 680, 70);
        set(this.step3, x, y, 1500, 150, 680, 70);

        set(this.chooseHint, x, y, 100, 270, 2100, 70);
        set(this.toOriginal, x, y, 100, 390, 680, 200);
        set(this.to11C, x, y, 800, 390, 680, 200);
        set(this.format, x, y, 1500, 390, 680, 200);

        set(this.detailTitle, x, y, 100, 270, 2100, 80);
        set(this.detailDesc, x, y, 100, 370, 2100, 80);
        set(this.detailConfirm, x, y, 100, 470, 2100, 80);

        set(this.prev, x, y, 100, 600, 300, 70);
        set(this.next, x, y, 440, 600, 300, 70);
        set(this.preview, x, y, 780, 600, 300, 70);
        set(this.previewInfo, x, y, 100, 690, 2100, 50);
        set(this.run, x, y, 440, 600, 300, 70);
        set(this.reload, x, y, 780, 600, 300, 70);

        set(this.scroll, x, y, 100, 720, 2100, 540);
    }
}
