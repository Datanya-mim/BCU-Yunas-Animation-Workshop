/*
 * Decompiled with CFR 0.152.
 */
package page.anim;

import common.util.anim.AnimCE;
import common.util.anim.ImgCut;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.MouseInputListener;
import page.Page;
import page.anim.MaModelEditPage;
import utilpc.Interpret;

class SpriteBox
extends JPanel
implements KeyListener,
MouseInputListener,
MouseWheelListener {
    private static final long serialVersionUID = 1L;
    private AnimCE anim;
    private Point c;
    private int skip = 0;
    private boolean drag;
    private final Page page;
    protected int sele = -1;
    protected boolean white = true;
    protected double x = 0.0;
    protected double y = 0.0;
    protected double size = 1.0;
    protected double initSize = 1.0;

    protected SpriteBox(Page p) {
        this.page = p;
        this.setBorder(BorderFactory.createEtchedBorder());
        this.setIgnoreRepaint(true);
        this.setFocusable(true);
        this.setFocusTraversalKeysEnabled(false);
        this.ini();
    }

    @Override
    public synchronized void paint(Graphics g) {
        this.calculateSize(false);
        BufferedImage bimg = this.getImage();
        if (bimg == null) {
            return;
        }
        g.drawImage(bimg, 0, 0, null);
        g.dispose();
    }

    public synchronized void setAnim(AnimCE anim) {
        if (this.anim != anim) {
            this.anim = anim;
            this.calculateSize(true);
            this.sele = -1;
        } else if (anim != null && this.sele >= anim.imgcut.n) {
            this.sele = -1;
        }
    }

    /**
     * R187: refit the view after the sprite image or its dimensions changed (dense repack, undo/redo).
     * The animation instance stays the same, so setAnim() alone would keep the old zoom and offset.
     */
    protected synchronized void refreshImage() {
        this.x = 0.0;
        this.y = 0.0;
        this.calculateSize(true);
        if (this.anim != null && this.anim.imgcut != null && this.sele >= this.anim.imgcut.n) {
            this.sele = -1;
        }
    }

    protected synchronized BufferedImage getImage() {
        int w = this.getWidth();
        int h = this.getHeight();
        BufferedImage img = (BufferedImage)this.createImage(w, h);
        this.setSize(w, h);
        if (img == null) {
            return null;
        }
        Graphics2D gra = (Graphics2D)img.getGraphics();
        gra.translate(-this.x, -this.y);
        if (this.anim != null) {
            BufferedImage spr = (BufferedImage)this.anim.getNum().bimg();
            int aw = spr.getWidth();
            int ah = spr.getHeight();
            int rw = (int)(this.size * (double)aw);
            int rh = (int)(this.size * (double)ah);
            int bw = rw % 20 != 0 ? 20 * (1 + rw / 20) : rw;
            int bh = rh % 20 != 0 ? 20 * (1 + rh / 20) : rh;
            gra.setColor(this.white ? Color.WHITE : new Color(64, 64, 64));
            gra.fillRect(0, 0, bw, bh);
            gra.setColor(Color.LIGHT_GRAY);
            int i = 0;
            while (i < rw) {
                int j = i / 20 % 2 * 20;
                while (j < rh) {
                    gra.fillRect(i, j, 20, 20);
                    j += 40;
                }
                i += 20;
            }
            gra.drawImage(spr, 0, 0, rw, rh, null);
            ImgCut ic = this.anim.imgcut;
            int i2 = 0;
            while (i2 < ic.n) {
                int[] val = ic.cuts[i2];
                int sx = (int)((double)val[0] * this.size - 1.0);
                int sy = (int)((double)val[1] * this.size - 1.0);
                int sw = (int)((double)val[2] * this.size + 2.0);
                int sh = (int)((double)val[3] * this.size + 2.0);
                if (i2 == this.sele) {
                    gra.setColor(Color.RED);
                    gra.fillRect(sx - 5, sy - 5, sw + 5, 5);
                    gra.fillRect(sx - 5, sy, 5, sh + 5);
                    gra.fillRect(sx + sw, sy - 5, 5, sh + 5);
                    gra.fillRect(sx, sy + sh, sw + 5, 5);
                } else {
                    gra.setColor(Color.BLACK);
                    gra.drawRect(sx, sy, sw, sh);
                }
                ++i2;
            }
        }
        gra.dispose();
        return img;
    }

    protected boolean isAnimValid() {
        return this.anim != null;
    }

    private int findSprite(Point p) {
        if (this.anim == null) {
            return -1;
        }
        ImgCut ic = this.anim.imgcut;
        int ski = this.skip;
        int fir = -1;
        int sel = -1;
        int i = 0;
        while (i < ic.n) {
            if (this.inside(ic.cuts[i], p)) {
                if (fir == -1) {
                    fir = i;
                }
                if (ski == 0) {
                    sel = i;
                } else {
                    --ski;
                }
            }
            ++i;
        }
        if (fir >= 0 && sel == -1) {
            this.skip = 0;
            sel = fir;
        }
        return sel;
    }

    private boolean inside(int[] data, Point p) {
        Point leftUpper = new Point((int)((double)data[0] * this.size), (int)((double)data[1] * this.size));
        Point rightLower = new Point((int)((double)(data[0] + data[2]) * this.size), (int)((double)(data[1] + data[3]) * this.size));
        return p.x >= leftUpper.x && p.x <= rightLower.x && p.y <= rightLower.y && p.y >= leftUpper.y;
    }

    private Point getPoint(Point p) {
        return Interpret.getPoint(p, this.x, this.y, this.size);
    }

    private void limit() {
        if (this.anim == null) {
            this.x = 0.0;
            this.y = 0.0;
            return;
        }
        if (this.size <= this.initSize) {
            this.size = this.initSize;
        }
        int spriteW = (int)((double)this.anim.getNum().getWidth() * this.size);
        int spriteH = (int)((double)this.anim.getNum().getHeight() * this.size);
        if (this.x < 0.0) {
            this.x = 0.0;
        }
        if (this.y < 0.0) {
            this.y = 0.0;
        }
        if (this.getWidth() >= spriteW) {
            this.x = 0.0;
        } else if (this.x + (double)this.getWidth() >= (double)spriteW) {
            this.x = spriteW - this.getWidth();
        }
        if (this.getHeight() >= spriteH) {
            this.y = 0.0;
        } else if (this.y + (double)this.getHeight() >= (double)spriteH) {
            this.y = spriteH - this.getHeight();
        }
    }

    private void calculateSize(boolean first) {
        if (this.anim == null) {
            this.size = 1.0;
            return;
        }
        BufferedImage img = (BufferedImage)this.anim.getNum().bimg();
        int spriteW = img.getWidth();
        int spriteH = img.getHeight();
        int w = this.getWidth();
        int h = this.getHeight();
        this.initSize = Math.min(1.0 * (double)w / (double)spriteW, 1.0 * (double)h / (double)spriteH);
        if (first || this.size == 0.0) {
            this.size = this.initSize;
        }
    }

    private void relativeScaling(Point p, double factor) {
        this.x = (int)((this.x + (double)p.x) * factor - (double)p.x);
        this.y = (int)((this.y + (double)p.y) * factor - (double)p.y);
    }

    private void ini() {
        this.addKeyListener(this);
        this.addMouseListener(this);
        this.addMouseMotionListener(this);
        this.addMouseWheelListener(this);
    }

    @Override
    public void keyTyped(KeyEvent e) {
        if (e.getKeyCode() == 9) {
            ++this.skip;
            this.sele = this.findSprite(this.c);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
    }

    @Override
    public void keyReleased(KeyEvent e) {
    }

    @Override
    public void mouseClicked(MouseEvent e) {
    }

    @Override
    public void mousePressed(MouseEvent e) {
        this.c = e.getPoint();
        if (e.getClickCount() >= 2 && this.page instanceof MaModelEditPage) {
            ((MaModelEditPage)this.page).addLine();
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        Point p = e.getPoint();
        if (this.drag && this.sele >= 0) {
            this.anim.unSave("imgcut drag");
        } else if (!this.drag) {
            this.skip = 0;
            this.c = p;
            Point p2 = new Point(p.x + (int)this.x, p.y + (int)this.y);
            this.sele = this.findSprite(p2);
            this.page.callBack(this);
        }
        if (this.drag) {
            this.drag = false;
        }
    }

    @Override
    public void mouseEntered(MouseEvent e) {
    }

    @Override
    public void mouseExited(MouseEvent e) {
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        Point p = e.getPoint();
        if (!this.drag) {
            Point p2 = new Point(p.x + (int)this.x, p.y + (int)this.y);
            if (SwingUtilities.isRightMouseButton(e)) {
                this.newSprite(-1, p2);
            } else {
                this.sele = this.findSprite(p2);
            }
            this.page.callBack(this);
        }
        this.drag = true;
        Point p0 = this.getPoint(this.c);
        this.c = p;
        Point p1 = this.getPoint(this.c);
        if (this.sele == -1 || e.isShiftDown()) {
            this.x -= (double)(p1.x - p0.x) * this.size;
            this.y -= (double)(p1.y - p0.y) * this.size;
            this.limit();
        } else if (SwingUtilities.isRightMouseButton(e)) {
            int[] line = this.anim.imgcut.cuts[this.sele];
            line[2] = Math.max(line[2] + (p1.x - p0.x), 1);
            line[3] = Math.max(line[3] + (p1.y - p0.y), 1);
            this.anim.ICedited();
        } else {
            int[] line = this.anim.imgcut.cuts[this.sele];
            int modifier = Toolkit.getDefaultToolkit().getMenuShortcutKeyMask();
            if ((e.getModifiers() & modifier) > 0) {
                line[2] = Math.max(line[2] + (p1.x - p0.x), 1);
                line[3] = Math.max(line[3] + (p1.y - p0.y), 1);
            } else {
                line[0] = line[0] + (p1.x - p0.x);
                line[1] = line[1] + (p1.y - p0.y);
            }
            this.anim.ICedited();
        }
    }

    @Override
    public void mouseMoved(MouseEvent e) {
    }

    @Override
    public void mouseWheelMoved(MouseWheelEvent e) {
        double factor = Math.pow(0.95, e.getPreciseWheelRotation());
        this.size *= factor;
        this.relativeScaling(e.getPoint(), factor);
        this.limit();
    }

    public void setSprite(int id, boolean callback) {
        this.sele = id;
        if (callback) {
            this.page.callBack(this);
        }
    }

    protected void newSprite(int selected, Point p) {
        if (this.anim == null) {
            return;
        }
        ImgCut ic = this.anim.imgcut;
        int[][] data = ic.cuts;
        String[] name = ic.strs;
        ic.cuts = new int[++ic.n][];
        ic.strs = new String[ic.n];
        int i = 0;
        while (i < data.length) {
            ic.cuts[i] = data[i];
            ic.strs[i] = name[i];
            ++i;
        }
        int ind = ic.n - 1;
        if (selected == -1) {
            int[] nArray;
            int[][] nArray2 = ic.cuts;
            if (p == null) {
                int[] nArray3 = new int[4];
                nArray3[2] = 1;
                nArray = nArray3;
                nArray3[3] = 1;
            } else {
                int[] nArray4 = new int[4];
                nArray4[0] = (int)((double)p.x / this.size);
                nArray4[1] = (int)((double)p.y / this.size);
                nArray4[2] = 1;
                nArray = nArray4;
                nArray4[3] = 1;
            }
            nArray2[ind] = nArray;
        } else {
            ic.cuts[ind] = (int[])ic.cuts[selected].clone();
        }
        ic.strs[ind] = "";
        this.anim.unSave("imgcut add line");
        this.sele = ind;
        this.page.callBack(this);
    }
}
