
package common.util.anim;

import common.CommonStatic;
import common.system.P;
import common.system.fake.FakeGraphics;
import common.util.anim.AnimD;
import common.util.anim.AnimI;
import common.util.anim.EAnimI;
import common.util.anim.EPart;
import common.util.anim.MaAnim;
import common.util.anim.MaModel;

public class EAnimD<T extends Enum<T> & AnimI.AnimType<?, T>>
extends EAnimI {
    public T type;
    protected MaAnim ma;
    public float f = -1.0f;

    public EAnimD(AnimI<?, T> ia, MaModel mm, MaAnim anim, T t) {
        super(ia, mm);
        this.ma = anim;
        this.type = t;
    }

    public void changeAnim(T t, boolean skip) {
        this.f = -1.0f;
        this.ma = ((AnimD)this.anim()).getMaAnim(t);
        this.type = t;
        if (skip) {
            this.setTime(0.0f);
        }
    }

    public boolean done() {
        return this.f >= (float)this.ma.max;
    }

    @Override
    public void draw(FakeGraphics g, P ori, float siz) {
        if (this.f == -1.0f) {
            this.f = 0.0f;
            this.setup();
        }
        EAnimD.set(g);
        g.translate(ori.x, ori.y);
        EPart[] ePartArray = this.order;
        int n = this.order.length;
        int n2 = 0;
        while (n2 < n) {
            EPart e = ePartArray[n2];
            P p = P.newP(siz, siz);
            e.drawPart(g, p);
            P.delete(p);
            ++n2;
        }

        this.visualizeRange(g, siz);
    }

    public void drawBGEffect(FakeGraphics g, P ori, float siz, int opacity, float sizX, float sizY) {
        if (this.f == -1.0f) {
            this.f = 0.0f;
            this.setup();
        }
        EAnimD.set(g);
        g.translate(ori.x, ori.y);
        if (CommonStatic.getConfig().ref) {
            g.colRect(0.0f, 0.0f, 2.0f, 2.0f, 0, 255, 0, 255);
        }
        int i = 0;
        while (i < this.order.length) {
            P p = P.newP(siz * sizX, siz * sizY);
            this.order[i].drawPartWithOpacity(g, p, opacity);
            P.delete(p);
            ++i;
        }
    }

    public float getBaseSizeX() {
        return (float)this.mamodel.parts[0][8] * 1.0f / (float)this.mamodel.ints[0];
    }

    public float getBaseSizeY() {
        return (float)this.mamodel.parts[0][9] * 1.0f / (float)this.mamodel.ints[0];
    }

    public void removeBasePivot() {
        this.mamodel.parts[0][6] = 0;
        this.mamodel.parts[0][7] = 0;
    }

    @Override
    public float ind() {
        return this.f;
    }

    @Override
    public int len() {
        return this.ma.max + 1;
    }

    @Override
    public void setTime(float value) {
        this.setup();
        this.f = value;
        this.ma.update(this.f, this, true);
    }

    public void setup() {
        this.ma.update(0.0f, this, false);
    }

    @Override
    public void update(boolean rotate) {
        this.f = CommonStatic.getConfig().performanceModeAnimation ? (this.f == -1.0f ? (this.f += 1.0f) : (this.f += 0.5f)) : (this.f += 1.0f);
        this.ma.update(this.f, this, rotate);
    }

    @Override
    protected void performDeepCopy() {
        super.performDeepCopy();
        ((EAnimD)this.copy).setTime(this.f);
    }

    public void paraTo(EAnimD<?> base) {
        if (base == null) {
            this.ent[0].setPara(null);
        } else {
            this.ent[0].setPara(base.ent[1]);
        }
    }
}

