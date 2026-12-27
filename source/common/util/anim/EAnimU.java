
package common.util.anim;

import common.CommonStatic;
import common.system.P;
import common.system.fake.FakeGraphics;
import common.system.fake.FakeTransform;
import common.util.anim.AnimU;
import common.util.anim.EAnimD;
import common.util.anim.EPart;

public class EAnimU
extends EAnimD<AnimU.UType> {
    protected EAnimU(AnimU<?> ani, AnimU.UType i) {
        super(ani, ani.mamodel, ani.getMaAnim(i), i);
        this.type = i;
    }

    public AnimU<?> anim() {
        return (AnimU)this.a;
    }

    @Override
    public void draw(FakeGraphics g, P ori, float siz) {
        if (this.f == -1.0f) {
            this.f = 0.0f;
            this.setup();
        }
        EAnimU.set(g);
        FakeTransform at = g.getTransform();
        g.translate(ori.x, ori.y);
        if (CommonStatic.getConfig().ref && !CommonStatic.getConfig().battle)
            this.drawAxis(g, siz);

        if (!CommonStatic.getConfig().battle)
            this.visualizeRange(g, siz);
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
        if (this.sele >= 0 && this.sele < this.ent.length) {
            P p = P.newP(siz, siz);
            this.ent[this.sele].drawScale(g, p);
            P.delete(p);
        }
        g.setTransform(at);
        g.delete(at);
    }
}

