/*
 * BCU University fork override of jogl.util.GLGraphics.
 *
 * WHY THIS CLASS EXISTS
 * Two classes of JOGL-only artefacts were reported while the software renderer stayed clean:
 *
 *  1. a NaN / infinite coordinate reached glVertex2f. AWT simply drops such a shape, but a GL driver turns a
 *     vertex with NaN into an undefined (often screen crossing) sliver - exactly the "unexplained gold vertical
 *     stripe that moves and scales with the camera" report. addP() now sanitises the transformed coordinates and
 *     the public draw methods reject non finite / degenerate arguments before opening a glBegin block.
 *
 *  2. the shader path of the glow composites (mode 2 with p1 == -1) changes the blend equation to GL_MAX and the
 *     old code only restored it on the next textured draw. A solid fill in between inherited the add/max blending
 *     and could paint bright bands. compImpl() now restores GL_FUNC_ADD whenever it leaves that mode.
 *
 * Everything else is the original JOGL implementation.
 */
package jogl.util;

import com.jogamp.opengl.GL2;
import common.system.P;
import common.system.fake.FakeImage;
import common.system.fake.FakeTransform;
import java.awt.Color;
import jogl.util.GLImage;
import jogl.util.GeoAuto;
import jogl.util.ResManager;

public class GLGraphics
implements GeoAuto {
    /** proves the fork override is on the classpath (see JoglSafeCheck) */
    public static final boolean FORK_GL_SANITIZE = true;
    /** coordinates beyond this many pixels are meaningless for a sprite and can upset drivers */
    private static final float MAX_PIXEL = 32768.0f;

    private static boolean finite(float v) {
        return !Float.isNaN(v) && !Float.isInfinite(v);
    }

    private static boolean finiteRect(float x, float y, float w, float h) {
        return finite(x) && finite(y) && finite(w) && finite(h) && Math.abs(w) <= MAX_PIXEL
                && Math.abs(h) <= MAX_PIXEL;
    }

    private static final int PURE = 0;
    private static final int IMG = 1;
    protected static int count = 0;
    private final GL2 g;
    private final ResManager tm;
    private final GeomG geo;
    private final int sw;
    private final int sh;
    private float[] trans = new float[]{1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f};
    private int mode = 0;
    private int bind = 0;
    private GLC comp = new GLC(0, 0, 0);
    private Integer color = null;
    /**
     * R167: optional global alpha multiplier for the following image / solid draws. The animation
     * editors use it for onion-skin ghosts, so the JOGL preview can keep the onion feature that
     * the software canvas has. 1.0 (the default) leaves every draw exactly as before.
     */
    private float globalAlpha = 1.0f;

    public GLGraphics(GL2 gl2, int wid, int hei) {
        this.g = gl2;
        this.geo = new GeomG(this, gl2);
        this.tm = ResManager.get(this.g);
        this.sw = wid;
        this.sh = hei;
        ++count;
        this.g.glClear(16640);
        this.g.glLoadIdentity();
    }

    public void dispose() {
        /* the batcher may still hold solid rectangles: they belong to this frame */
        try {
            this.geo.flushQuads();
        } catch (Throwable th) {
        }
        this.checkMode(0);
        --count;
    }

    /**
     * Multiplies the alpha of every following image / solid draw (0 = invisible, 1 = normal).
     * The onion-skin ghosts in the animation editors use it around an EAnimD.draw call; reset it
     * to 1.0 before drawing the live frame. Modes 0/1/2/4 are covered; mode 3 (invert) is unchanged.
     */
    public void setGlobalAlpha(float alpha) {
        if (Float.isNaN(alpha) || alpha < 0.0f)
            alpha = 0.0f;
        if (alpha > 1.0f)
            alpha = 1.0f;
        if (this.globalAlpha == alpha)
            return;
        this.globalAlpha = alpha;
        /* pending solid quads were recorded with the previous alpha: flush before it changes */
        try {
            this.geo.flushQuads();
        } catch (Throwable th) {
        }
        /* force the next setComposite/compImpl to re-evaluate the effective alpha */
        this.comp = new GLC(0, 0, 0);
        this.compStateDirty = true;
    }

    @Override
    public void drawImage(FakeImage bimg, float x, float y) {
        this.drawImage(bimg, x, y, bimg.getWidth(), bimg.getHeight());
    }

    @Override
    public void drawImage(FakeImage bimg, float x, float y, float w, float h) {
        /* a non finite or degenerate sprite rect is what makes GL draw a sliver instead of nothing */
        if (bimg == null || !finiteRect(x, y, w, h) || w == 0.0f || h == 0.0f)
            return;
        /* pending solid quads must be painted before the shader/texture state changes */
        try {
            this.geo.flushQuads();
        } catch (Throwable th) {
        }
        this.checkMode(1);
        GLImage gl = (GLImage)bimg.gl();
        if (gl == null) {
            return;
        }
        this.compImpl();
        this.bind(this.tm.load(this, gl));
        this.g.glBegin(7);
        float[] r = gl.getRect();
        this.g.glTexCoord2f(r[0], r[1]);
        this.addP(x, y);
        this.g.glTexCoord2f(r[0] + r[2], r[1]);
        this.addP(x + w, y);
        this.g.glTexCoord2f(r[0] + r[2], r[1] + r[3]);
        this.addP(x + w, y + h);
        this.g.glTexCoord2f(r[0], r[1] + r[3]);
        this.addP(x, y + h);
        this.g.glEnd();
        /* only undo the GL_MAX equation when a glow composite actually left it behind */
        if (this.blendEqDirty) {
            this.g.glBlendEquation(32774);
            this.blendEqDirty = false;
        }
    }

    @Override
    public GeomG getGeo() {
        return this.geo;
    }

    @Override
    public FakeTransform getTransform() {
        GLT glt = new GLT();
        glt.data = (float[])this.trans.clone();
        return glt;
    }

    @Override
    public void rotate(float d) {
        float c = (float)Math.cos(d);
        float s = (float)Math.sin(d);
        float f0 = this.trans[0] * c + this.trans[1] * s;
        float f1 = this.trans[0] * -s + this.trans[1] * c;
        float f3 = this.trans[3] * c + this.trans[4] * s;
        float f4 = this.trans[3] * -s + this.trans[4] * c;
        this.trans[0] = f0;
        this.trans[1] = f1;
        this.trans[3] = f3;
        this.trans[4] = f4;
    }

    @Override
    public void scale(float hf, float vf) {
        this.trans[0] = this.trans[0] * hf;
        this.trans[3] = this.trans[3] * hf;
        this.trans[1] = this.trans[1] * vf;
        this.trans[4] = this.trans[4] * vf;
    }

    private void setColor() {
        if (this.color == null) {
            return;
        }
        this.applyColor(this.color >> 16 & 0xFF, this.color >> 8 & 0xFF, (float)(this.color & 0xFF));
    }

    @Override
    public void setColor(int r, int g, int b) {
        this.color = (r << 16) + (g << 8) + b;
        this.setColor();
        /*
         * BUGFIX: fillRect() and the other batched solid primitives are painted by GeomG from its own colour
         * state, while callers use this three-argument setColor(). Only the legacy immediate path updated the GL
         * colour, so GeomG kept the previous quad's colour and a full-screen fillRect (the paused dim overlay)
         * could cover the whole battle in a stale colour. Keep both states in sync; the opacity is derived from
         * the current composite inside GeomG.setColor().
         */
        try {
            this.geo.setColor(r, g, b);
        } catch (Throwable th) {
        }
    }

    private void applyColor(float c0, float c1, float c2) {
        this.g.glColor3f(c0 / 256.0f, c1 / 256.0f, c2 / 256.0f);
    }

    @Override
    public void setComposite(int mode, int p0, int p1) {
        /* a composite change alters the blend state: paint the pending solid quads under the old one first */
        try {
            this.geo.flushQuads();
        } catch (Throwable th) {
        }
        /*
         * R167 onion-skin alpha: shader mode 1 multiplies both alpha and colour by para, which is
         * exactly what an AlphaComposite SRC_OVER ghost needs under the ONE / ONE_MINUS_SRC_ALPHA
         * blend used here. An opaque part (mode 0) becomes mode 1 with para = global alpha; the
         * existing partial-opacity (mode 1) and glow (mode 2) paths scale their para as well.
         */
        if (this.globalAlpha < 1.0f) {
            if (mode == 0) {
                mode = 1;
                p0 = Math.round(256.0f * this.globalAlpha);
            } else if (mode == 1 || mode == 4) {
                p0 = Math.round((float)p0 * this.globalAlpha);
            } else if (mode == 2) {
                /*
                 * Additive glow cannot just scale para: shader mode 2 turns lower alpha into a
                 * brighter (whiter) colour, so an onion ghost would glow more than the live frame.
                 * Draw ghost glows through the normal premultiplied-alpha path instead; the live
                 * frame (globalAlpha == 1) keeps its additive glow unchanged.
                 */
                mode = 1;
                p0 = Math.round((float)p0 * this.globalAlpha);
            }
        }
        /*
         * BUGFIX/PERF: the fork sets the same composite (mostly alpha 100) hundreds of times per frame. Setting it
         * again reallocates the GLC object and repaints the GL blend state; when the new value equals the applied
         * one nothing has to happen at all.
         */
        if (this.comp != null && this.comp.mode == mode && this.comp.p0 == p0 && this.comp.p1 == p1
                && this.comp.done && !this.compStateDirty)
            return;
        if (mode == 3) {
            this.checkMode(0);
            this.g.glBlendFunc(775, 0);
            this.setColor(6);
            /* this branch changes the blend state directly: the next compImpl must reapply the composite */
            this.compStateDirty = true;
        } else {
            this.comp = new GLC(mode, p0, p1);
        }
    }

    @Override
    public void setRenderingHint(int key, int object) {
    }

    @Override
    public void setTransform(FakeTransform at) {
        this.trans = (float[])((GLT)at).data.clone();
    }

    @Override
    public void translate(float x, float y) {
        this.trans[2] = this.trans[2] + (this.trans[0] * x + this.trans[1] * y);
        this.trans[5] = this.trans[5] + (this.trans[3] * x + this.trans[4] * y);
    }

    protected void bind(int id) {
        if (this.bind == id) {
            return;
        }
        this.g.glBindTexture(3553, id);
        this.bind = id;
    }

    /** converts one vertex to NDC without touching GL, used by the solid quad batcher */
    void putNdc(float[] arr, int off, float x, float y) {
        float fx = this.trans[0] * x + this.trans[1] * y + this.trans[2];
        float fy = this.trans[3] * x + this.trans[4] * y + this.trans[5];
        if (!finite(fx) || !finite(fy)) {
            fx = 0.0f;
            fy = 0.0f;
        } else {
            if (fx > MAX_PIXEL)
                fx = MAX_PIXEL;
            else if (fx < -MAX_PIXEL)
                fx = -MAX_PIXEL;
            if (fy > MAX_PIXEL)
                fy = MAX_PIXEL;
            else if (fy < -MAX_PIXEL)
                fy = -MAX_PIXEL;
        }
        arr[off] = 2.0f * fx / (float)this.sw - 1.0f;
        arr[off + 1] = 1.0f - 2.0f * fy / (float)this.sh;
    }

    private void addP(float x, float y) {
        float fx = this.trans[0] * x + this.trans[1] * y + this.trans[2];
        float fy = this.trans[3] * x + this.trans[4] * y + this.trans[5];
        /*
         * THE JOGL STRIPE FIX: a NaN / infinite vertex is silently ignored by Java2D but undefined for GL (some
         * drivers happily draw a screen crossing sliver in the last set colour). Keeping the vertex finite (and
         * inside a sane pixel range) turns a broken draw call into a harmless degenerate triangle instead of a
         * gold vertical stripe.
         */
        if (!finite(fx) || !finite(fy)) {
            fx = 0.0f;
            fy = 0.0f;
        } else {
            if (fx > MAX_PIXEL)
                fx = MAX_PIXEL;
            else if (fx < -MAX_PIXEL)
                fx = -MAX_PIXEL;
            if (fy > MAX_PIXEL)
                fy = MAX_PIXEL;
            else if (fy < -MAX_PIXEL)
                fy = -MAX_PIXEL;
        }
        this.g.glVertex2f(2.0f * fx / (float)this.sw - 1.0f, 1.0f - 2.0f * fy / (float)this.sh);
    }

    private void checkMode(int i) {
        if (this.mode == i) {
            return;
        }
        /* paint the batched solid rectangles before the texture / shader state changes */
        try {
            this.geo.flushQuads();
        } catch (Throwable th) {
        }
        int premode = this.mode;
        this.mode = i;
        if (premode == 1) {
            this.g.glDisable(3553);
            this.g.glUseProgram(0);
            this.g.glEnable(3042);
            this.g.glBlendFunc(770, 771);
            /* never let the glow blend equation leak into solid fills (the bright band artefact) */
            if (this.blendEqDirty) {
                this.g.glBlendEquation(32774);
                this.blendEqDirty = false;
            }
        }
        if (this.mode == 1) {
            this.g.glEnable(3553);
            this.g.glEnable(3042);
            this.g.glUseProgram(this.tm.prog);
        }
    }

    private void compImpl() {
        if (this.comp.done && !this.compStateDirty) {
            return;
        }
        int mode = this.comp.mode;
        this.comp.done = true;
        this.compStateDirty = false;
        if (mode == 0) {
            this.g.glBlendFunc(1, 771);
            this.g.glUniform1i(this.tm.mode, 0);
        }
        if (mode == 1) {
            this.g.glBlendFunc(1, 771);
            this.g.glUniform1i(this.tm.mode, 1);
            this.g.glUniform1f(this.tm.para, (float)this.comp.p0 * 1.0f / 256.0f);
        }
        if (mode == 2) {
            this.g.glUniform1f(this.tm.para, (float)this.comp.p0 * 1.0f / 256.0f);
            if (this.comp.p1 == -1) {
                this.g.glBlendEquation(32779);
                /* remember that the additive/max equation has to be undone by the next non glow draw */
                this.blendEqDirty = true;
            }
            if (this.comp.p1 == 0) {
                this.g.glBlendFunc(1, 771);
                this.g.glUniform1i(this.tm.mode, 1);
            } else if (this.comp.p1 == 1) {
                this.g.glBlendFunc(1, 1);
                this.g.glUniform1i(this.tm.mode, 1);
            } else if (this.comp.p1 == 2) {
                this.g.glBlendFunc(0, 768);
                this.g.glUniform1i(this.tm.mode, 2);
            } else if (this.comp.p1 == 3) {
                this.g.glBlendFunc(775, 1);
                this.g.glUniform1i(this.tm.mode, 1);
            } else if (this.comp.p1 == -1) {
                this.g.glBlendFunc(1, 1);
                this.g.glUniform1i(this.tm.mode, 1);
            } else if (this.comp.p1 == -2) {
                this.g.glBlendFunc(770, 771);
                this.g.glUniform1i(this.tm.mode, 1);
            }
        }
        if (mode == 4) {
            this.g.glBlendFunc(1, 771);
            this.g.glUniform1i(this.tm.mode, 4);
            this.g.glUniform4f(this.tm.solid, 0.0f, 0.0f, 0.0f, (float)this.comp.p0 / 256.0f);
        }
    }

    private static class GLC {
        int mode;
        int p0;
        int p1;
        boolean done;

        public GLC(int mod, int x0, int x1) {
            this.mode = mod;
            this.p0 = x0;
            this.p1 = x1;
        }
    }

    private static class GLT
    implements FakeTransform {
        private float[] data = new float[6];

        private GLT() {
        }

        @Override
        public Object getAT() {
            return null;
        }
    }

    /** true while the glow composite left GL_MAX / additive blending active */
    private boolean blendEqDirty = false;
    /** true when a raw GL state change happened that the cached composite has to reapply */
    private boolean compStateDirty = false;

    /** @return the composite mode currently applied (0 when the state object is not ready yet) */
    int compMode() {
        return this.comp == null ? 0 : this.comp.mode;
    }

    /** @return the alpha parameter of the current composite (255 when unknown) */
    int compP0() {
        return this.comp == null ? 255 : this.comp.p0;
    }

    public static class GeomG {
        private final GLGraphics gra;
        private final GL2 g;
        private Integer color = null;

        /*
         * PERF: solid rectangles were one glBegin / 4 vertices / glEnd each, and the fork draws a lot of them (HP
         * bars, frames, effects). They are accumulated here and painted with a single glBegin block. The quads are
         * stored already transformed to NDC, so a transform change does not invalidate the batch; it is flushed
         * before any state change that would alter how they are painted (composite, texture mode) and at
         * GLGraphics.dispose(), which runs after every frame.
         */
        private static final int BATCH_MAX = 1024;
        private final float[] qp = new float[BATCH_MAX * 8];
        private final int[] qc = new int[BATCH_MAX];
        private int qn = 0;
        /** last colour applied by setColor()/applyColor*(), used to mirror the GL colour state */
        private int lastRgba = 0xFFFFFFFF;

        private GeomG(GLGraphics glg, GL2 gl2) {
            this.gra = glg;
            this.g = gl2;
        }

        /** paints the accumulated rectangles in one glBegin block */
        void flushQuads() {
            if (this.qn == 0)
                return;
            int n = this.qn;
            this.qn = 0;
            this.gra.checkMode(0);
            this.g.glBegin(7);
            int i = 0;
            while (i < n) {
                int c = this.qc[i];
                this.g.glColor4f((float)((c >> 16) & 0xFF) / 255.0f, (float)((c >> 8) & 0xFF) / 255.0f,
                        (float)(c & 0xFF) / 255.0f, (float)((c >>> 24) & 0xFF) / 255.0f);
                int o = i * 8;
                this.g.glVertex2f(this.qp[o], this.qp[o + 1]);
                this.g.glVertex2f(this.qp[o + 2], this.qp[o + 3]);
                this.g.glVertex2f(this.qp[o + 4], this.qp[o + 5]);
                this.g.glVertex2f(this.qp[o + 6], this.qp[o + 7]);
                ++i;
            }
            this.g.glEnd();
            /* the fixed pipeline keeps the last colour, keep the cached value in sync for the next primitives */
            int last = this.qc[n - 1];
            this.lastRgba = last;
        }

        /** @return the colour the next solid primitive would paint with (mirrors the GL colour state) */
        private int currentRgba() {
            if (this.color == null)
                return this.lastRgba;
            int rgb = this.color.intValue();
            int a = 255;
            try {
                if (this.gra.compMode() == 1)
                    a = Math.max(0, Math.min(255, this.gra.compP0()));
            } catch (Throwable th) {
                a = 255;
            }
            return (a << 24) | (rgb & 0xFFFFFF);
        }

        private void addQuad(float x, float y, float w, float h, int rgba) {
            if (this.qn >= BATCH_MAX)
                this.flushQuads();
            int o = this.qn * 8;
            this.gra.putNdc(this.qp, o, x, y);
            this.gra.putNdc(this.qp, o + 2, x + w, y);
            this.gra.putNdc(this.qp, o + 4, x + w, y + h);
            this.gra.putNdc(this.qp, o + 6, x, y + h);
            this.qc[this.qn] = rgba;
            this.lastRgba = rgba;
            ++this.qn;
        }

        protected void colRect(float x, float y, float w, float h, int r, int gr, int b, int a) {
            if (!GLGraphics.finiteRect(x, y, w, h))
                return;
            this.checkMode();
            if (a == -1) {
                /* a == -1 means "use the current colour", exactly like the original setColor(r, gr, b) call */
                this.color = Integer.valueOf(((r & 0xFF) << 16) | ((gr & 0xFF) << 8) | (b & 0xFF));
                this.addQuad(x, y, w, h, this.currentRgba());
                this.color = null;
            } else {
                int aa = Math.max(0, Math.min(255, a));
                this.addQuad(x, y, w, h, (aa << 24) | ((r & 0xFF) << 16) | ((gr & 0xFF) << 8) | (b & 0xFF));
            }
        }

        protected void drawLine(float i, float j, float x, float y) {
            this.flushQuads();
            if (!GLGraphics.finite(i) || !GLGraphics.finite(j) || !GLGraphics.finite(x) || !GLGraphics.finite(y))
                return;
            this.checkMode();
            this.setColor();
            this.g.glBegin(1);
            this.addP(i, j);
            this.addP(x, y);
            this.g.glEnd();
        }

        protected void drawOval(float i, float j, float k, float l) {
            this.flushQuads();
            /*
             * BUGFIX: the radicand of the oval equation is float arithmetic and can be a tiny negative number for
             * the last pixel, which makes Math.sqrt return NaN. AWT drops such points, but a NaN glVertex makes the
             * driver draw an undefined sliver (the screen tall gold stripe on JOGL). The radicand is clamped and the
             * degenerate cases are skipped before glBegin.
             */
            if (!GLGraphics.finite(i) || !GLGraphics.finite(j) || !GLGraphics.finite(k) || !GLGraphics.finite(l)
                    || k <= 0.0f || l <= 0.0f || Math.abs(k) > MAX_PIXEL || Math.abs(l) > MAX_PIXEL)
                return;
            this.checkMode();
            this.setColor();
            j *= 2.0f;
            l *= 2.0f;
            float endX = (i *= 2.0f) + (k *= 2.0f);
            this.g.glBegin(2);
            float s = i;
            while (s < endX) {
                double rad = 1.0 - Math.pow(((double)(s - i) - (double)k / 2.0) / ((double)k / 2.0), 2.0);
                if (rad < 0.0)
                    rad = 0.0;
                this.addP(s, (int)((double)(l / 2.0f) * Math.sqrt(rad) + (double)j + (double)(l / 2.0f)));
                s += 1.0f;
            }
            s = endX;
            while (s >= i) {
                double rad = 1.0 - Math.pow(((double)(s - i) - (double)k / 2.0) / ((double)k / 2.0), 2.0);
                if (rad < 0.0)
                    rad = 0.0;
                this.addP(s, -((int)((double)(l / 2.0f) * Math.sqrt(rad) + (double)j + (double)(l / 2.0f))));
                s -= 1.0f;
            }
            this.g.glEnd();
        }

        protected void drawRect(float x, float y, float w, float h) {
            this.flushQuads();
            if (!GLGraphics.finiteRect(x, y, w, h))
                return;
            this.checkMode();
            this.setColor();
            this.g.glBegin(2);
            this.addP(x, y);
            this.addP(x + w, y);
            this.addP(x + w, y + h);
            this.addP(x, y + h);
            this.g.glEnd();
        }

        protected void fillOval(float i, float j, float k, float l) {
            this.flushQuads();
            /* same NaN protection as drawOval: a NaN vertex is an undefined GL sliver, not an invisible shape */
            if (!GLGraphics.finite(i) || !GLGraphics.finite(j) || !GLGraphics.finite(k) || !GLGraphics.finite(l)
                    || k <= 0.0f || l <= 0.0f || Math.abs(k) > MAX_PIXEL || Math.abs(l) > MAX_PIXEL)
                return;
            this.checkMode();
            this.setColor();
            j *= 2.0f;
            l *= 2.0f;
            float endX = (i *= 2.0f) + (k *= 2.0f);
            this.g.glBegin(9);
            float s = i;
            while (s < endX) {
                double rad = 1.0 - Math.pow(((double)(s - i) - (double)k / 2.0) / ((double)k / 2.0), 2.0);
                if (rad < 0.0)
                    rad = 0.0;
                this.addP(s, (int)((double)(l / 2.0f) * Math.sqrt(rad) + (double)j + (double)(l / 2.0f)));
                s += 1.0f;
            }
            s = endX;
            while (s >= i) {
                double rad = 1.0 - Math.pow(((double)(s - i) - (double)k / 2.0) / ((double)k / 2.0), 2.0);
                if (rad < 0.0)
                    rad = 0.0;
                this.addP(s, -((int)((double)(l / 2.0f) * Math.sqrt(rad) + (double)j + (double)(l / 2.0f))));
                s -= 1.0f;
            }
            this.g.glEnd();
        }

        protected void fillRect(float x, float y, float w, float h) {
            if (!GLGraphics.finiteRect(x, y, w, h))
                return;
            this.checkMode();
            this.addQuad(x, y, w, h, this.currentRgba());
        }

        protected void gradRect(float x, float y, float w, float h, float a, float b, int[] c, float d, float e, int[] f) {
            this.flushQuads();
            this.checkMode();
            P vec = new P(d - a, e - b);
            float l = vec.abs();
            l *= l;
            this.g.glBegin(7);
            int i = 0;
            while (i < 4) {
                float px = x;
                float py = y;
                if (i == 2 || i == 3) {
                    px += w;
                }
                if (i == 1 || i == 2) {
                    py += h;
                }
                float cx = vec.dotP(new P(px - a, py - b)) / l;
                cx = P.reg(cx);
                float[] cs = new float[3];
                int j = 0;
                while (j < 3) {
                    cs[j] = (float)c[j] + cx * (float)(f[j] - c[j]);
                    ++j;
                }
                this.applyColor(cs[0], cs[1], cs[2]);
                this.addP(px, py);
                ++i;
            }
            this.g.glEnd();
            this.color = null;
        }

        protected void gradRectAlpha(float x, float y, float w, float h, float a, float b, int al, int[] c, float d, float e, int al2, int[] f) {
            this.flushQuads();
            this.checkMode();
            P vec = new P(d - a, e - b);
            float l = vec.abs();
            l *= l;
            this.g.glBegin(7);
            int i = 0;
            while (i < 4) {
                float px = x;
                float py = y;
                if (i == 2 || i == 3) {
                    px += w;
                }
                if (i == 1 || i == 2) {
                    py += h;
                }
                int alpha = i == 0 || i == 2 ? al : al2;
                float cx = vec.dotP(new P(px - a, py - b)) / l;
                cx = P.reg(cx);
                float[] cs = new float[3];
                int j = 0;
                while (j < 3) {
                    cs[j] = (float)c[j] + cx * (float)(f[j] - c[j]);
                    ++j;
                }
                this.applyColorWithOpacity(cs[0], cs[1], cs[2], alpha);
                this.addP(px, py);
                ++i;
            }
            this.g.glEnd();
            this.color = null;
        }

        protected void setColor(int c) {
            if (c == 0) {
                this.color = Color.RED.getRGB();
            }
            if (c == 1) {
                this.color = Color.YELLOW.getRGB();
            }
            if (c == 2) {
                this.color = Color.BLACK.getRGB();
            }
            if (c == 3) {
                this.color = Color.MAGENTA.getRGB();
            }
            if (c == 4) {
                this.color = Color.BLUE.getRGB();
            }
            if (c == 5) {
                this.color = Color.CYAN.getRGB();
            }
            if (c == 6) {
                this.color = Color.WHITE.getRGB();
            }
        }

        private void addP(float x, float y) {
            this.gra.addP(x, y);
        }

        private void checkMode() {
            this.gra.checkMode(0);
        }

        private void setColor() {
            if (this.color == null) {
                return;
            }
            if (((GLGraphics)this.gra).comp.mode == 1) {
                this.applyColorWithOpacity(this.color >> 16 & 0xFF, this.color >> 8 & 0xFF, (float)(this.color & 0xFF), ((GLGraphics)this.gra).comp.p0);
            } else {
                this.applyColor(this.color >> 16 & 0xFF, this.color >> 8 & 0xFF, (float)(this.color & 0xFF));
            }
        }

        public void setColor(int r, int g, int b) {
            this.color = (r << 16) + (g << 8) + b;
            this.setColor();
        }

        private void applyColor(float c0, float c1, float c2) {
            this.lastRgba = 0xFF000000 | (((int)c0 & 0xFF) << 16) | (((int)c1 & 0xFF) << 8) | ((int)c2 & 0xFF);
            this.g.glColor3f(c0 / 255.0f, c1 / 255.0f, c2 / 255.0f);
        }

        private void applyColorWithOpacity(float c0, float c1, float c2, float c3) {
            int a = Math.max(0, Math.min(255, (int)c3));
            this.lastRgba = (a << 24) | (((int)c0 & 0xFF) << 16) | (((int)c1 & 0xFF) << 8) | ((int)c2 & 0xFF);
            this.g.glColor4f(c0 / 255.0f, c1 / 255.0f, c2 / 255.0f, (float)a / 255.0f);
        }
    }
}
