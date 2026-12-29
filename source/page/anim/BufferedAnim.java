
package page.anim;

import common.CommonStatic;
import common.util.anim.AnimU;
import common.util.anim.EAnimD;
import common.util.anim.EAnimU;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Point;
import java.awt.image.BufferedImage;
import main.Timer;
import page.anim.AnimBox;
import utilpc.Interpret;
import utilpc.awt.FG2D;

class BufferedAnim
extends Canvas
implements AnimBox {
    private static final long serialVersionUID = 1L;
    private static final Color c0 = new Color(70, 140, 160);
    private static final Color c1 = new Color(85, 185, 205);
    public BufferedImage prev = null;

    private BufferedImage frameBuf = null;
    private EAnimD<?> ent;
    private float siz = 0.5f;

    protected BufferedAnim() {
        this.setIgnoreRepaint(true);
    }

    @Override
    public void draw() {
        this.paint(this.getGraphics());
    }

    @Override
    public synchronized void paint(Graphics g) {
        this.prev = this.getImage();
        if (this.prev == null) {
            return;
        }
        g.drawImage(this.prev, 0, 0, null);
        if (CommonStatic.getConfig().animTimeCost) {
            g.setColor(Color.ORANGE);
            g.drawString("Time cost: " + Timer.inter + "%", 20, 20);
        }
        g.dispose();
    }

    protected BufferedImage getImage() {
        int h;
        int w = this.getWidth();
        h = this.getHeight();
        if (w <= 0 || h <= 0)
            return null;
        if (this.frameBuf == null || this.frameBuf.getWidth() != w || this.frameBuf.getHeight() != h)
            this.frameBuf = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        BufferedImage img = this.frameBuf;
        Graphics2D gra = (Graphics2D)img.getGraphics();
        gra.setComposite(java.awt.AlphaComposite.SrcOver);
        if (page.anim.AnimViewerBg.get() != -1) {
            gra.setColor(new Color(page.anim.AnimViewerBg.get()));
            gra.fillRect(0, 0, w, h);
        } else {
            Paint p = gra.getPaint();
            GradientPaint gdt = new GradientPaint((float)w / 2.0f, 0.0f, c0, (float)w / 2.0f, (float)h / 2.0f, c1, true);
            gra.setPaint(gdt);
            gra.fillRect(0, 0, w, h);
            gra.setPaint(p);
        }
        gra.translate(w / 2, h * 3 / 4);
        if (this.ent != null) {
            if (EditHead.onionOn) {

                float orig = this.ent.ind();
                float len = Math.max(1.0f, (float)this.ent.len());
                float cur = orig;
                cur = cur % len;
                if (cur < 0.0f)
                    cur += len;
                try {
                    common.CommonStatic.Config ocfg = common.CommonStatic.getConfig();

                    if (ocfg.onionRefMark && EditHead.onionRefFrame >= 0)
                        drawOnionFrame(gra, this.ent, ori, this.siz, (float)EditHead.onionRefFrame, len, 0.55f, 1);
                    if (ocfg.onionKeyframes) {

                        int[] kp = EditHead.onionKeyPrev;
                        int[] kn = EditHead.onionKeyNext;
                        if (!ocfg.onionPrevFrame)
                            kp = new int[0];
                        if (!ocfg.onionNextFrame)
                            kn = new int[0];
                        int max = Math.max(kp.length, kn.length);
                        for (int i = max - 1; i >= 0; --i) {
                            if (i < kp.length)
                                drawOnionFrame(gra, this.ent, ori, this.siz, (float)kp[i], len,
                                        ocfg.onionPrevAlpha, i + 1);
                            if (i < kn.length)
                                drawOnionFrame(gra, this.ent, ori, this.siz, (float)kn[i], len,
                                        ocfg.onionNextAlpha, i + 1);
                        }
                    } else {
                        int pc = Math.max(1, Math.min(3, ocfg.onionPrevCount));
                        int nc = Math.max(1, Math.min(3, ocfg.onionNextCount));
                        if (!ocfg.onionPrevFrame)
                            pc = 0;
                        if (!ocfg.onionNextFrame)
                            nc = 0;

                        for (int step = Math.max(pc, nc); step >= 1; --step) {
                            if (step <= pc)
                                drawOnionFrame(gra, this.ent, ori, this.siz, cur - (float)step, len,
                                        ocfg.onionPrevAlpha, step);
                            if (step <= nc)
                                drawOnionFrame(gra, this.ent, ori, this.siz, cur + (float)step, len,
                                        ocfg.onionNextAlpha, step);
                        }
                    }
                } catch (Throwable th) {
                } finally {
                    try {
                        this.ent.setTime(orig);
                    } catch (Throwable th) {
                    }
                }
            }

            try {
                gra.setComposite(java.awt.AlphaComposite.SrcOver);
            } catch (Throwable th) {
            }
            this.ent.draw(new FG2D(gra), ori.copy().times(-1.0f), this.siz);
        }
        gra.dispose();
        return img;
    }

    @Override
    public EAnimD<?> getEntity() {
        return this.ent;
    }

    @Override
    public void setEntity(EAnimU ieAnim) {
        this.ent = ieAnim;
    }

    @Override
    public void setSele(int val) {
        if (this.ent != null) {
            this.ent.sele = val;
        }
    }

    @Override
    public synchronized void update() {
        if (this.ent != null) {
            if (this.ent instanceof EAnimU) {
                EAnimU e = (EAnimU)this.ent;
                this.ent.update(((AnimU.UType)e.type).rotate());
            } else {
                this.ent.update(true);
            }
        }
    }

    @Override
    public void setSiz(float siz) {
        this.siz = siz;
    }

    @Override
    public float getSiz() {
        return this.siz;
    }

    @Override
    public Point getPoint(Point p) {
        return Interpret.getPoint(p, ori, this.siz);
    }

    private void drawOnionFrame(java.awt.Graphics2D gra, common.util.anim.EAnimI ent,
            common.system.P ori, float siz, float frame, float len, float alpha, int distance) {
        if (ent == null)
            return;
        float ft = frame;
        while (ft < 0.0f)
            ft += len;
        while (ft >= len)
            ft -= len;
        ent.setTime(ft);
        float oa = alpha;
        if (distance > 1)
            oa *= (float)Math.pow(0.72, (double)(distance - 1));
        if (oa < 0.0f)
            oa = 0.0f;
        if (oa > 1.0f)
            oa = 1.0f;
        gra.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, oa));
        ent.draw(new FG2D(gra), ori.copy().times(-1.0f), siz);
        gra.setComposite(java.awt.AlphaComposite.SrcOver);
    }
}
