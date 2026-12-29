/*
 * Decompiled with CFR 0.152.
 */
package page.anim;

import com.jogamp.opengl.GL2;
import com.jogamp.opengl.GLAutoDrawable;
import common.CommonStatic;
import common.system.fake.FakeGraphics;
import common.util.anim.AnimU;
import common.util.anim.EAnimD;
import common.util.anim.EAnimU;
import java.awt.Point;
import jogl.GLCstd;
import jogl.util.GLGraphics;
import page.anim.AnimBox;
import utilpc.Interpret;

class GLAnimBox
extends GLCstd
implements AnimBox {
    private static final long serialVersionUID = 1L;
    int[] c = new int[]{70, 140, 160};
    int[] f = new int[]{85, 185, 205};
    private float siz = 0.5f;
    private EAnimD<?> ent;

    GLAnimBox() {
    }

    public void display(GLAutoDrawable drawable) {
        GL2 gl = drawable.getGL().getGL2();
        int w = this.getWidth();
        int h = this.getHeight();
        GLGraphics g = new GLGraphics(drawable.getGL().getGL2(), w, h);
        if (page.anim.AnimViewerBg.get() != -1) {
            int rgb = page.anim.AnimViewerBg.get();
            int b = rgb & 0xFF;
            int gr = rgb >> 8 & 0xFF;
            int r = rgb >> 16 & 0xFF;
            /*
             * Clear the actual GL buffer too: some drivers kept the previous white clear colour and the
             * GLGraphics fill alone was not visible. This makes the configured viewer background authoritative.
             */
            try {
                gl.glClearColor((float)r / 255.0f, (float)gr / 255.0f, (float)b / 255.0f, 1.0f);
                gl.glClear(GL2.GL_COLOR_BUFFER_BIT);
            } catch (Throwable th) {
            }
            try {
                this.setBackground(new java.awt.Color(r, gr, b));
            } catch (Throwable th) {
            }
            g.setColor(r, gr, b);
            g.fillRect(0.0f, 0.0f, w, h);
        } else {
            g.gradRect(0.0f, 0.0f, w, h / 2, w / 2, 0.0f, this.c, w / 2, h / 2, this.f);
            g.gradRect(0.0f, h / 2, w, h / 2, w / 2, h / 2, this.f, w / 2, h, this.c);
        }
        this.drawAnim(g);
        g.dispose();
        gl.glFlush();
    }

    private void drawAnim(GLGraphics g) {
        int w = this.getWidth();
        int h = this.getHeight();
        g.translate((float)w / 2.0f, (float)(h * 3) / 4.0f);
        g.setColor(2);
        if (this.ent != null) {
            /*
             * R167: the animation editors use the JOGL preview again when JOGL is enabled. Keep the
             * onion-skin feature of the software canvas: draw the reference / key / previous / next
             * ghosts behind the live pose with a global alpha multiplier (GLGraphics.setGlobalAlpha).
             * The live entity time is restored afterwards, exactly like BufferedAnim does.
             */
            try {
                this.drawOnion(g);
            } catch (Throwable th) {
            } finally {
                g.setGlobalAlpha(1.0f);
            }
            this.ent.draw(g, ori.copy().times(-1.0f), this.siz);
        }
    }

    /** draws the configured onion-skin ghosts behind the current pose (mirrors BufferedAnim) */
    private void drawOnion(GLGraphics g) {
        if (!EditHead.onionOn)
            return;
        float orig = this.ent.ind();
        float len = Math.max(1.0f, (float)this.ent.len());
        float cur = orig % len;
        if (cur < 0.0f)
            cur += len;
        try {
            CommonStatic.Config ocfg = CommonStatic.getConfig();
            if (ocfg.onionRefMark && EditHead.onionRefFrame >= 0)
                this.drawOnionFrame(g, (float)EditHead.onionRefFrame, len, 0.55f, 1);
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
                        this.drawOnionFrame(g, (float)kp[i], len, ocfg.onionPrevAlpha, i + 1);
                    if (i < kn.length)
                        this.drawOnionFrame(g, (float)kn[i], len, ocfg.onionNextAlpha, i + 1);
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
                        this.drawOnionFrame(g, cur - (float)step, len, ocfg.onionPrevAlpha, step);
                    if (step <= nc)
                        this.drawOnionFrame(g, cur + (float)step, len, ocfg.onionNextAlpha, step);
                }
            }
        } catch (Throwable th) {
        } finally {
            try {
                this.ent.setTime(orig);
            } catch (Throwable th) {
            }
            g.setGlobalAlpha(1.0f);
        }
    }

    /** draws one onion-skin ghost at an absolute frame offset, wrapped around the loop */
    private void drawOnionFrame(GLGraphics g, float frame, float len, float alpha, int distance) {
        float ft = frame;
        while (ft < 0.0f)
            ft += len;
        while (ft >= len)
            ft -= len;
        this.ent.setTime(ft);
        float oa = alpha;
        if (distance > 1)
            oa *= (float)Math.pow(0.72, (double)(distance - 1));
        if (oa < 0.0f)
            oa = 0.0f;
        if (oa > 1.0f)
            oa = 1.0f;
        g.setGlobalAlpha(oa);
        this.ent.draw(g, ori.copy().times(-1.0f), this.siz);
        g.setGlobalAlpha(1.0f);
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
    public void update() {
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
    public void draw() {
        this.display();
    }

    @Override
    public Point getPoint(Point p) {
        return Interpret.getPoint(p, ori, this.siz);
    }
}
