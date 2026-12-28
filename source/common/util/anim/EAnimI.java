
package common.util.anim;

import common.system.P;
import common.system.fake.FakeGraphics;
import common.util.BattleObj;
import common.util.anim.AnimI;
import common.util.anim.EPart;
import common.util.anim.MaModel;

public abstract class EAnimI
extends BattleObj {
    public int sele = -1;

    public java.util.Set<Integer> previewHidden = null;
    public java.util.Set<Integer> previewSolo = null;
    public final int[] rangePointers = new int[2];
    public EPart[] ent = null;
    protected final AnimI<?, ?> a;
    protected final MaModel mamodel;
    protected EPart[] order;

    private static void sort(EPart[] arr, int low, int high) {
        if (low < high) {
            EPart pivot = arr[(low + high) / 2];
            int i = low - 1;
            int j = high + 1;
            while (i < j) {
                while (arr[++i].compareTo(pivot) < 0) {
                }
                while (arr[--j].compareTo(pivot) > 0) {
                }
                if (i >= j) break;
                EPart tmp = arr[i];
                arr[i] = arr[j];
                arr[j] = tmp;
            }
            EAnimI.sort(arr, low, j);
            EAnimI.sort(arr, j + 1, high);
        }
    }

    public EAnimI(AnimI<?, ?> ia, MaModel mm) {
        this.a = ia;
        this.mamodel = mm;
        this.organize();
    }

    public AnimI<?, ?> anim() {
        return this.a;
    }

    public boolean isPartHidden(int partIndex) {
        if (this.previewSolo != null && !this.previewSolo.isEmpty())
            return !this.previewSolo.contains(partIndex);
        return this.previewHidden != null && this.previewHidden.contains(partIndex);
    }

    public abstract void draw(FakeGraphics var1, P var2, float var3);

    public void drawAxis(FakeGraphics g, float siz) {
        P p0 = P.newP(-200.0f, 0.0f).times(siz);
        P p1 = P.newP(400.0f, 100.0f).times(siz);
        P p2 = P.newP(0.0f, -300.0f).times(siz);
        /*
         * fork: the red axis frame below the ground line must use the axis colour too. It used
         * to be drawn before setColor(0), so it inherited the background paint and disappeared
         * whenever the red guide line was enabled.
         */
        g.setColor(0);
        g.drawRect((int)p0.x, (int)p0.y, (int)p1.x, (int)p1.y);
        g.drawLine(0.0f, 0.0f, (int)p2.x, (int)p2.y);
        P.delete(p0);
        P.delete(p1);
        P.delete(p2);
    }

    public void visualizeRange(FakeGraphics g, float siz) {
        if (common.CommonStatic.getConfig().battle)
            return;
        int r0 = this.rangePointers[0];
        int r1 = this.rangePointers[1];
        if (r0 == 0 && r1 == 0)
            return;
        g.setColor(3);
        float pmult = siz * 1.25f * 0.32f;
        /*
         * fork: 0 is a valid range endpoint. Only [0,0] means "off"; [0,500] or [-500,0]
         * must draw the filled box instead of just a single boundary line.
         */
        int lo = Math.min(r0, r1);
        int hi = Math.max(r0, r1);
        if (lo == hi) {
            g.drawLine((float)lo * pmult, 0.0f, (float)lo * pmult, -300.0f * siz);
        } else {
            g.fillRect((float)lo * pmult, -300.0f * siz, (float)(hi - lo) * pmult, 300.0f * siz);
        }
    }

    public abstract float ind();

    public abstract int len();

    public void organize() {
        this.ent = this.mamodel.arrange(this);
        this.order = new EPart[this.ent.length];
        int i = 0;
        while (i < this.ent.length) {
            this.ent[i].ea = this;
            this.order[i] = this.ent[i];
            ++i;
        }
        this.sort();
    }

    public abstract void setTime(float var1);

    public abstract void update(boolean var1);

    @Override
    protected void performDeepCopy() {
        ((EAnimI)this.copy).organize();
    }

    protected void sort() {
        EAnimI.sort(this.order, 0, this.order.length - 1);
    }

    @Override
    protected void terminate() {
        this.copy = null;
    }

    public EPart[] getOrder() {
        return this.order;
    }
}
