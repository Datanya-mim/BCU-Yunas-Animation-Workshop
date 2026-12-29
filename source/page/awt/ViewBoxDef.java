/*
 * Decompiled with CFR 0.152.
 * BCU Yuna fork R166: the preview Time cost overlay follows its own switch instead of Show axis.
 */
package page.awt;

import common.CommonStatic;
import common.system.fake.FakeGraphics;
import common.util.anim.EAnimI;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Paint;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Queue;
import main.Timer;
import page.JTG;
import page.view.ViewBox;
import utilpc.awt.FG2D;

class ViewBoxDef
extends Canvas
implements ViewBox,
ViewBox.VBExporter {
    private static final long serialVersionUID = 1L;
    protected BufferedImage prev = null;
    protected boolean blank;
    protected EAnimI ent;
    protected ViewBox.Controller ctrl;
    private Queue<BufferedImage> lbimg = null;
    private ViewBox.Loader loader = null;

    protected ViewBoxDef() {
        this(new ViewBox.Controller());
    }

    protected ViewBoxDef(ViewBox.Controller c) {
        this.ctrl = c;
        c.setCont(this);
        this.setIgnoreRepaint(true);
    }

    public void draw(FakeGraphics gra) {
        int w = this.getWidth();
        int h = this.getHeight();
        gra.translate((float)w / 2.0f, (float)(h * 3) / 4.0f);
        if (this.ent != null) {
            this.ent.draw(gra, this.ctrl.ori.copy().times(-1.0f), this.ctrl.siz);
        }
    }

    @Override
    public void end(JTG btn) {
        if (this.lbimg == null) {
            return;
        }
        this.loader.finish(btn);
        this.lbimg = null;
        this.loader = null;
    }

    @Override
    public ViewBox.Controller getCtrl() {
        return this.ctrl;
    }

    @Override
    public EAnimI getEnt() {
        return this.ent;
    }

    @Override
    public ViewBox.VBExporter getExp() {
        return this;
    }

    @Override
    public BufferedImage getPrev() {
        return this.prev;
    }

    @Override
    public boolean isBlank() {
        return this.blank;
    }

    @Override
    public void paint() {
        this.paint(this.getGraphics());
    }

    @Override
    public synchronized void paint(Graphics g) {
        this.prev = this.getImage();
        if (this.prev == null) {
            return;
        }
        int w = this.getWidth();
        int h = this.getHeight();
        if (ViewBox.Conf.white) {
            BufferedImage img = (BufferedImage)this.createImage(w, h);
            Graphics2D gra = (Graphics2D)img.getGraphics();
            gra.setColor(Color.WHITE);
            gra.fillRect(0, 0, w, h);
            gra.drawImage((Image)this.prev, 0, 0, null);
            g.drawImage(img, 0, 0, null);
            gra.dispose();
        } else {
            g.drawImage(this.prev, 0, 0, null);
        }
        if (CommonStatic.getConfig().animTimeCost) {
            g.setColor(Color.ORANGE);
            g.drawString("Time cost: " + Timer.inter + "%", 20, 20);
        }
        g.dispose();
        if (this.lbimg != null) {
            this.lbimg.add(this.prev);
        }
    }

    @Override
    public void setEntity(EAnimI ieAnim) {
        this.ent = ieAnim;
    }

    @Override
    public ViewBox.Loader start(boolean mp4) {
        if (this.ent == null) {
            return null;
        }
        this.lbimg = new ArrayDeque<BufferedImage>();
        this.loader = new ViewBox.Loader(this.lbimg, mp4);
        this.loader.start();
        return this.loader;
    }

    @Override
    public synchronized void update() {
        if (this.ent != null) {
            this.ent.update(true);
        }
    }

    protected synchronized BufferedImage getImage() {
        Graphics2D gra;
        BufferedImage img;
        int w = this.getWidth();
        int h = this.getHeight();
        if (!this.blank && ViewBox.Conf.white) {
            img = new BufferedImage(w, h, 6);
            gra = (Graphics2D)img.getGraphics();
        } else {
            img = (BufferedImage)this.createImage(w, h);
            gra = (Graphics2D)img.getGraphics();
            if (!this.blank) {
                if (CommonStatic.getConfig().viewerColor != -1) {
                    gra.setColor(new Color(CommonStatic.getConfig().viewerColor));
                    gra.fillRect(0, 0, w, h);
                } else {
                    GradientPaint gdt = new GradientPaint((float)w / 2.0f, 0.0f, c0, (float)w / 2.0f, (float)h / 2.0f, c1, true);
                    Paint p = gra.getPaint();
                    gra.setPaint(gdt);
                    gra.fillRect(0, 0, w, h);
                    gra.setPaint(p);
                }
            }
        }
        this.draw(new FG2D(gra));
        gra.dispose();
        return img;
    }
}
