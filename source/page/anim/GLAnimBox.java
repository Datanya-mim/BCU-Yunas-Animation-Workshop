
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

    private void drawAnim(FakeGraphics g) {
        int w = this.getWidth();
        int h = this.getHeight();
        g.translate((float)w / 2.0f, (float)(h * 3) / 4.0f);
        g.setColor(2);
        if (this.ent != null) {
            this.ent.draw(g, ori.copy().times(-1.0f), this.siz);
        }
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

