
package common.util.anim;

import common.CommonStatic;
import common.system.P;
import common.system.fake.FakeGraphics;
import common.util.anim.AnimI;
import common.util.anim.EAnimI;
import common.util.anim.EPart;
import common.util.anim.MaModel;

public class EAnimS
extends EAnimI {
    public EAnimS(AnimI<?, ?> ia, MaModel mm) {
        super(ia, mm);
    }

    @Override
    public void draw(FakeGraphics g, P ori, float siz) {
        EAnimS.set(g);
        g.translate(ori.x, ori.y);
        if (CommonStatic.getConfig().ref && !CommonStatic.getConfig().battle)
            this.drawAxis(g, siz);

        if (!CommonStatic.getConfig().battle)
            this.visualizeRange(g, siz);

        P p = P.newP(siz, siz);
        try {
            EPart[] ePartArray = this.order;
            int n = this.order.length;
            int n2 = 0;
            while (n2 < n) {
                EPart e = ePartArray[n2];
                e.drawPart(g, p);
                ++n2;
            }
            if (this.sele >= 0 && this.sele < this.ent.length) {
                this.ent[this.sele].drawScale(g, p);
            }
        } finally {
            P.delete(p);
        }
    }

    @Override
    public float ind() {
        return 0.0f;
    }

    @Override
    public int len() {
        return 0;
    }

    @Override
    public void setTime(float value) {
    }

    @Override
    public void update(boolean b) {
    }
}
