
package page.anim;

import common.CommonStatic;
import common.util.anim.EAnimS;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Point;
import java.awt.image.BufferedImage;
import page.anim.ModelBox;
import utilpc.Interpret;
import utilpc.awt.FG2D;

class BufferedModel
extends Canvas
implements ModelBox {
    private static final long serialVersionUID = 1L;
    private static final Color c0 = new Color(70, 140, 160);
    private static final Color c1 = new Color(85, 185, 205);
    public BufferedImage prev = null;

    private BufferedImage frameBuf = null;
    protected float siz = 0.5f;
    private EAnimS ent;

    protected BufferedModel() {
        this.setIgnoreRepaint(true);
    }

    public synchronized EAnimS getEnt() {
        return this.ent;
    }

    @Override
    public synchronized void paint(Graphics g) {
        this.prev = this.getImage();
        if (this.prev == null) {
            return;
        }
        g.drawImage(this.prev, 0, 0, null);
        g.dispose();
    }

    public synchronized void setEnt(EAnimS ent) {
        this.ent = ent;
    }

    @Override
    public float getSiz() {
        return this.siz;
    }

    @Override
    public void setSiz(float siz) {
        this.siz = siz;
    }

    @Override
    public void draw() {
        this.paint(this.getGraphics());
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
        int viewer = page.anim.AnimViewerBg.get();
        if (viewer != -1) {
            gra.setColor(new Color(viewer));
            gra.fillRect(0, 0, w, h);
        } else {
            Paint p = gra.getPaint();
            GradientPaint gdt = new GradientPaint((float)w / 2.0f, 0.0f, c0, (float)w / 2.0f, (float)h / 2.0f, c1, true);
            gra.setPaint(gdt);
            gra.fillRect(0, 0, w, h);
            gra.setPaint(p);
        }
        gra.translate(w / 2, h * 3 / 4);
        if (this.getEnt() != null) {
            this.getEnt().draw(new FG2D(gra), ori.copy().times(-1.0f), this.siz);
        }
        gra.dispose();
        return img;
    }

    @Override
    public EAnimS getEntity() {
        return this.ent;
    }

    @Override
    public void setEntity(EAnimS ieAnim) {
        this.ent = ieAnim;
    }

    @Override
    public Point getPoint(Point p) {
        return Interpret.getPoint(p, ori, this.siz);
    }
}
