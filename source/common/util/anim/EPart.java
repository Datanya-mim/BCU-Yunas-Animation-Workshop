
package common.util.anim;

import common.CommonStatic;
import common.pack.Context;
import common.system.P;
import common.system.fake.FakeGraphics;
import common.system.fake.FakeImage;
import common.system.fake.FakeTransform;
import common.util.ImgCore;
import common.util.anim.AnimI;
import common.util.anim.EAnimI;
import common.util.anim.MaModel;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class EPart
extends ImgCore
implements Comparable<EPart> {
    private static final DecimalFormat df;

    private static final Set<Integer> WARNED_VAL = Collections.synchronizedSet(new HashSet<Integer>());
    private static final Set<Integer> WARNED_RAW = Collections.synchronizedSet(new HashSet<Integer>());
    private static final Set<Integer> WARNED_ALT = Collections.synchronizedSet(new HashSet<Integer>());
    private final String name;
    private final MaModel model;
    private final AnimI<?, ?> a;
    private final int[] args;
    private final EPart[] ent;
    private final int ind;
    private EPart fa;
    private EPart para;
    private int id;
    private int img;
    private P pos = new P(0.0f, 0.0f);
    private P piv = new P(0.0f, 0.0f);
    private P sca = new P(0.0f, 0.0f);
    private int z;
    private int glow;
    private int extType;
    private boolean rand = false;
    private final ArrayList<Integer> rands = new ArrayList<Integer>();
    private FakeImage[] randImg = new FakeImage[0];
    private Part[] randSrc = null;

    private FakeImage[] randFallback = null;
    private float angle;
    private float opacity;
    private float extendX;
    private float extendY;
    private float gsca;
    private int hf;
    private int vf;

    public boolean hpMute = false;
    protected EAnimI ea;
    public int par;

    static {
        NumberFormat nf = NumberFormat.getInstance(Locale.US);
        df = (DecimalFormat)nf;
        df.applyPattern("#.###");
    }

    private static boolean firstWarn(Set<Integer> seen, int m) {
        return seen.add(Integer.valueOf(m));
    }

    private static boolean isParentValid(EPart part, List<Integer> parents) {
        if (parents == null) {
            parents = new ArrayList<Integer>();
        }
        if (parents.contains(part.ind)) {
            return false;
        }
        parents.add(part.ind);
        if (part.fa == null || part.fa.ind == 0) {
            return true;
        }
        return EPart.isParentValid(part.fa, parents);
    }

    protected EPart(MaModel mm, AnimI<?, ?> aa, int[] part, String str, int i, EPart[] ents) {
        this.model = mm;
        this.a = aa;
        this.args = part;
        this.ent = ents;
        this.name = str;
        this.ind = i;
        this.setValue();
    }

    public void alter(int m, float v) {
        if (m == 0) {
            if (v < (float)this.ent.length && v >= 0.0f && v != (float)this.ind) {
                this.par = (int)v;
                this.fa = this.ent[this.par];
                if (!EPart.isParentValid(this, null)) {
                    this.par = 0;
                    this.fa = this.ent[0];
                }
            } else {
                this.par = 0;
                this.fa = this.ent[0];
            }
        } else if (m == 1) {
            this.id = (int)v;
        } else if (m == 2) {
            if (this.extType == 1 && (float)this.img != v) {
                int i = 0;
                while (i < randSeries.size()) {
                    int r = (Integer)randSeries.get(i);
                    r = ++r > 3 ? 0 : r;
                    randSeries.set(i, r);
                    ++i;
                }
                int len = this.randImg.length;
                if (len > 0) {
                    int delta = (int)v - this.img;
                    int j = 0;
                    while (j < this.rands.size()) {
                        int cur = (Integer)this.rands.get(j);
                        this.rands.set(j, Integer.valueOf(Math.abs(cur + delta) % len));
                        ++j;
                    }
                }
            }
            this.img = (int)v;
        } else if (m == 3) {
            this.z = (int)(v * (float)this.ent.length + (float)this.ind);
        } else if (m == 4) {
            this.pos.x = (float)this.args[4] + v;
        } else if (m == 5) {
            this.pos.y = (float)this.args[5] + v;
        } else if (m == 6) {
            this.piv.x = (float)this.args[6] + v;
        } else if (m == 7) {
            this.piv.y = (float)this.args[7] + v;
        } else if (m == 8) {
            this.sca.x = 1.0f * (float)this.args[8] * v / (float)this.model.ints[0];
            this.sca.y = 1.0f * (float)this.args[9] * v / (float)this.model.ints[0];
        } else if (m == 53) {
            this.gsca = v;
        } else if (m == 9) {
            this.sca.x = 1.0f * (float)this.args[8] * v / (float)this.model.ints[0];
        } else if (m == 10) {
            this.sca.y = 1.0f * (float)this.args[9] * v / (float)this.model.ints[0];
        } else if (m == 11) {
            this.angle = (float)this.args[10] + v;
        } else if (m == 12) {
            this.opacity = v * (float)this.args[11] / (float)this.model.ints[2];
        } else if (m == 13) {
            this.hf = v == 0.0f ? 1 : -1;
        } else if (m == 14) {
            this.vf = v == 0.0f ? 1 : -1;
        } else if (m == 50) {
            this.extendX = v;
            this.extType = 0;
        } else if (m == 51) {
            this.extendX = v;
            this.extType = 1;
        } else if (m == 52 || m == 54) {
            this.extendY = v;
            this.extType = m == 54 ? 1 : 0;
        } else if (EPart.firstWarn(EPart.WARNED_ALT, m)) {
            CommonStatic.ctx.printErr(Context.ErrType.NEW, "unhandled modification " + m);
        }
    }

    @Override
    public int compareTo(EPart o) {
        return Float.compare(this.z, o.z);
    }

    public String getVal(int m) {
        if (m == 0) {
            return String.valueOf(this.par);
        }
        if (m == 1) {
            return String.valueOf(this.id);
        }
        if (m == 2) {
            return String.valueOf(this.img);
        }
        if (m == 3) {
            return String.valueOf(this.z);
        }
        if (m == 4) {
            return df.format(this.pos.x);
        }
        if (m == 5) {
            return df.format(this.pos.y);
        }
        if (m == 6) {
            return df.format(this.piv.x);
        }
        if (m == 7) {
            return df.format(this.piv.y);
        }
        if (m == 8) {
            return String.valueOf(df.format(this.sca.x)) + " | " + df.format(this.sca.y);
        }
        if (m == 9) {
            return df.format(this.sca.x);
        }
        if (m == 10) {
            return df.format(this.sca.y);
        }
        if (m == 11) {
            return df.format(this.angle);
        }
        if (m == 12) {
            return df.format(this.opacity);
        }
        if (m == 13) {
            return String.valueOf(this.hf);
        }
        if (m == 14) {
            return String.valueOf(this.vf);
        }
        if (m == 50) {
            return df.format(this.extendX);
        }
        if (m == 51) {
            return df.format(this.extendX);
        }

        if (m == 52 || m == 54) {
            return df.format(this.extendY);
        }
        if (m == 53) {
            return df.format(this.gsca);
        }
        if (EPart.firstWarn(EPart.WARNED_VAL, m)) {
            System.out.println("unhandled EPart modification: " + m);
        }
        return "?";
    }

    public float getValRaw(int m) {
        if (m == 0) {
            return this.par;
        }
        if (m == 1) {
            return this.id;
        }
        if (m == 2) {
            return this.img;
        }
        if (m == 3) {
            return this.z;
        }
        if (m == 4) {
            return (int)this.pos.x;
        }
        if (m == 5) {
            return (int)this.pos.y;
        }
        if (m == 6) {
            return (int)this.piv.x;
        }
        if (m == 7) {
            return (int)this.piv.y;
        }
        if (m == 8) {
            return this.gsca;
        }
        if (m == 9) {
            return (int)this.sca.x;
        }
        if (m == 10) {
            return (int)this.sca.y;
        }
        if (m == 11) {
            return this.angle;
        }
        if (m == 12) {
            return this.opacity;
        }
        if (m == 13) {
            return this.hf;
        }
        if (m == 14) {
            return this.vf;
        }
        if (m == 50) {
            return this.extendX;
        }
        if (m == 51) {
            return this.extendX;
        }
        if (m == 52 || m == 54) {
            return this.extendY;
        }
        if (m == 53) {
            return this.gsca;
        }
        if (EPart.firstWarn(EPart.WARNED_RAW, m)) {
            System.out.println("EPart modification can be: " + m);
        }
        return -1.0f;
    }

    public String toString() {
        return this.name;
    }

    public EPart getFa() {
        return this.fa;
    }

    public P getSca() {
        return this.sca;
    }

    public MaModel getModel() {
        return this.model;
    }

    public EPart[] getParts() {
        return this.ent;
    }

    public int getInd() {
        return this.ind;
    }

    public void drawPart(FakeGraphics g, P base) {
        if (this.ea != null && this.ea.isPartHidden(this.ind))
            return;
        if (this.hpMute || this.img < 0 || this.id < 0 || (double)this.opa() < (double)CommonStatic.getConfig().deadOpa * 0.01 + 1.0E-5 || this.a.parts(this.img) == null) {
            return;
        }
        FakeTransform at = g.getTransform();
        this.transform(g, base);
        FakeImage bimg = this.a.parts(this.img);
        int w = bimg.getWidth();
        int h = bimg.getHeight();
        P p0 = this.getSize();
        P tpiv = P.newP(this.piv).times(p0).times(base);
        P sc = P.newP(w, h).times(p0).times(base);
        P.delete(p0);
        if (this.extType == 0) {
            EPart.drawImg(g, bimg, tpiv, sc, this.opa(), this.glow, this.extendX / (float)this.model.ints[0], this.extendY / (float)this.model.ints[0]);
        } else if (this.extType == 1) {
            this.drawRand(g, tpiv, sc, this.opa());
        }
        P.delete(tpiv);
        P.delete(sc);
        g.setTransform(at);
        g.delete(at);
    }

    protected void drawPartWithOpacity(FakeGraphics g, P base, int opacity) {
        if (this.ea != null && this.ea.isPartHidden(this.ind))
            return;
        if (this.hpMute || this.img < 0 || this.id < 0 || (double)this.opa() < (double)CommonStatic.getConfig().deadOpa * 0.01 + 1.0E-5 || this.a.parts(this.img) == null) {
            return;
        }
        FakeTransform at = g.getTransform();
        this.transform(g, base);
        FakeImage bimg = this.a.parts(this.img);
        int w = bimg.getWidth();
        int h = bimg.getHeight();
        P p0 = this.getSize();
        P tpiv = P.newP(this.piv).times(p0).times(base);
        P sc = P.newP(w, h).times(p0).times(base);
        P.delete(p0);
        if (this.extType == 0) {
            EPart.drawImg(g, bimg, tpiv, sc, this.opa() * (float)opacity / 255.0f, this.glow, this.extendX / (float)this.model.ints[0], this.extendY / (float)this.model.ints[0]);
        } else if (this.extType == 1) {
            this.drawRand(g, tpiv, sc, this.opa() * (float)opacity / 255.0f);
        }
        P.delete(tpiv);
        P.delete(sc);
        g.setTransform(at);
        g.delete(at);
    }

    protected void drawScale(FakeGraphics g, P base) {
        if (this.ea != null && this.ea.isPartHidden(this.ind))
            return;
        FakeImage bimg = this.a.parts(this.img);
        if (bimg == null) {
            return;
        }
        FakeTransform at = g.getTransform();
        this.transform(g, base);
        int w = bimg.getWidth();
        int h = bimg.getHeight();
        P p0 = this.getSize();
        P tpiv = P.newP(this.piv).times(p0).times(base);
        P sc = P.newP(w, h).times(p0).times(base);
        P.delete(p0);
        EPart.drawSca(g, tpiv, sc);
        P.delete(tpiv);
        P.delete(sc);
        g.setTransform(at);
        g.delete(at);
    }

    protected void setPara(EPart p) {
        if (p == null) {
            this.fa = this.para;
            this.para = null;
        } else {
            this.para = this.fa;
            this.fa = p;
        }
    }

    protected void setValue() {
        if (this.args[0] >= this.ent.length) {
            this.args[0] = 0;
        }
        this.fa = this.args[0] <= -1 ? null : this.ent[this.args[0]];
        this.id = this.args[1];
        this.img = this.args[2];
        this.z = this.args[3] * this.ent.length + this.ind;
        this.pos = this.pos.setTo(this.args[4], this.args[5]);
        this.piv = this.piv.setTo(this.args[6], this.args[7]);
        this.sca = this.sca.setTo(this.args[8], this.args[9]);
        this.angle = this.args[10];
        this.opacity = this.args[11];
        this.glow = this.args[12];
        this.extendX = this.args[13];
        this.gsca = this.model.ints[0];
        this.vf = 1;
        this.hf = 1;
        this.extendY = 0.0f;
        this.extendX = 0.0f;
        this.extType = 0;
        this.rand = false;
        this.rands.clear();
        Part[] ps = this.currentParts();
        if (ps != this.randSrc) {
            this.randSrc = ps;
            this.randImg = this.buildRandImages(ps);
        }
    }

    private Part[] currentParts() {
        if (this.ea instanceof EAnimD) {
            MaAnim ma = ((EAnimD<?>)this.ea).ma;
            return ma == null ? null : ma.parts;
        }
        return null;
    }

    private FakeImage[] buildRandImages(Part[] ps) {
        if (ps == null) {
            return new FakeImage[0];
        }
        ArrayList<Integer> inds = new ArrayList<Integer>();
        int i = 0;
        while (i < ps.length) {
            Part p = ps[i];
            if (p.ints[0] == this.ind && p.ints[1] == 2) {
                int j = 0;
                while (j < p.moves.length) {
                    Integer v = Integer.valueOf(p.moves[j][1]);
                    if (!inds.contains(v)) {
                        inds.add(v);
                    }
                    ++j;
                }
            }
            ++i;
        }
        ArrayList<FakeImage> imgs = new ArrayList<FakeImage>();
        i = 0;
        while (i < inds.size()) {
            FakeImage fi = this.a.parts((Integer)inds.get(i));
            if (fi != null) {
                imgs.add(fi);
            }
            ++i;
        }
        return imgs.toArray(new FakeImage[0]);
    }

    private void drawRand(FakeGraphics g, P tpiv, P sc, float opa) {
        if (this.randImg.length > 0) {
            EPart.drawRandomList(g, this.rands, this.randImg, tpiv, sc, opa, this.glow, this.extendX / (float)this.model.ints[0], this.extendY / (float)this.model.ints[0]);
        } else {

            EPart.drawRandom(g, this.fallbackImages(), tpiv, sc, opa, this.glow == 1, this.extendX / (float)this.model.ints[0], this.extendY / (float)this.model.ints[0]);
        }
    }

    private FakeImage[] fallbackImages() {
        FakeImage[] f = this.randFallback;
        FakeImage f0 = this.a.parts(3);
        FakeImage f1 = this.a.parts(4);
        FakeImage f2 = this.a.parts(5);
        FakeImage f3 = this.a.parts(6);
        if (f == null || f[0] != f0 || f[1] != f1 || f[2] != f2 || f[3] != f3) {
            f = new FakeImage[]{f0, f1, f2, f3};
            this.randFallback = f;
        }
        return f;
    }

    static float safeExtend(float v) {
        if (Float.isNaN(v) || Float.isInfinite(v) || v <= 0.0f)
            return 1.0f;
        if (v > 24.0f)
            return 24.0f;
        return v;
    }

    private static void drawRandomList(FakeGraphics g, ArrayList<Integer> rands, FakeImage[] bimg, P piv, P sc, float opa, int glow, float extendX, float extendY) {
        if (bimg == null || bimg.length == 0) {
            return;
        }
        extendX = EPart.safeExtend(extendX);
        extendY = EPart.safeExtend(extendY);
        float oldExtendY = extendY;
        float oldY = piv.y;
        int i = 0;

        int guard = 0;
        int maxIterations = 4096;
        while (true) {
            if (++guard > maxIterations)
                return;
            int data;
            if (i >= rands.size()) {
                data = (int)(Math.random() * (double)bimg.length);
                rands.add(Integer.valueOf(data));
            } else {
                data = (Integer)rands.get(i);
                if (data < 0 || data >= bimg.length) {
                    data = 0;
                }
            }
            EPart.drawImg(g, bimg[data], piv, sc, opa, glow, Math.min(extendX, 1.0f), Math.min(extendY, 1.0f));
            piv.y -= sc.y;
            extendY -= 1.0f;
            ++i;
            while (extendY <= 0.0f) {
                piv.x -= sc.x;
                extendX -= 1.0f;
                if (extendX <= 0.0f) {
                    return;
                }
                piv.y = oldY;
                extendY = oldExtendY;
            }
        }
    }

    private P getSize() {
        float mi = 1.0f / (float)this.model.ints[0];
        if (this.fa == null) {
            return P.newP(this.sca).times(this.gsca * mi * mi);
        }
        return this.fa.getSize().times(this.sca).times(this.gsca * mi * mi);
    }

    private P getBaseSize(boolean parent) {
        if (this.model.confs.length > 0) {
            float mi = 1.0f / (float)this.model.ints[0];
            if (parent) {
                if (this.fa != null) {
                    return this.fa.getBaseSize(true).times(Math.signum(this.model.parts[this.ind][8]), Math.signum(this.model.parts[this.ind][9]));
                }
                return P.newP(Math.signum(this.model.parts[this.ind][8]), Math.signum(this.model.parts[this.ind][9]));
            }
            if (this.model.confs[0][0] == -1) {
                return P.newP((float)this.model.parts[0][8] * mi, (float)this.model.parts[0][9] * mi);
            }
            if (this.model.confs[0][0] == this.ind) {
                return P.newP((float)this.model.parts[this.model.confs[0][0]][8] * mi, (float)this.model.parts[this.model.confs[0][0]][9] * mi);
            }
            return this.ent[this.model.confs[0][0]].getBaseSize(true).times((float)this.model.parts[this.model.confs[0][0]][8] * mi, (float)this.model.parts[this.model.confs[0][0]][9] * mi);
        }
        return P.newP(1.0f, 1.0f);
    }

    public float opa() {
        if (this.opacity == 0.0f) {
            return 0.0f;
        }
        if (this.fa != null) {
            return this.fa.opa() * this.opacity / (float)this.model.ints[2];
        }
        return this.opacity / (float)this.model.ints[2];
    }

    private void transform(FakeGraphics g, P sizer) {
        if (this.fa != null) {
            this.fa.transform(g, sizer);
        }
        if (this.ent[0] != this) {
            P scaledPosition = this.fa != null ? this.fa.getSize().times(sizer).times(this.pos) : P.newP(sizer).times(this.pos);
            g.translate(scaledPosition.x, scaledPosition.y);
            g.scale(this.hf, this.vf);
            P.delete(scaledPosition);
        } else {
            if (this.model.confs.length > 0) {
                int[] data = this.model.confs[0];
                P p0 = this.getBaseSize(false).times(data[2], data[3]).times(sizer).times(this.hf, this.vf);
                g.translate(-p0.x, -p0.y);
                P.delete(p0);
            }
            P p0 = this.getSize().times(sizer).times(this.piv).times(this.hf, this.vf);
            g.translate(p0.x, p0.y);
            g.scale(this.hf, this.vf);
            P.delete(p0);
        }
        if (this.angle != 0.0f) {
            g.rotate((float)(Math.PI * 2 * (double)this.angle / (double)this.model.ints[1]));
        }
    }
}
