
package page.anim;

import common.system.P;
import common.util.anim.EAnimS;
import java.awt.Point;
import main.MainBCU;
import page.anim.BufferedModel;
import page.anim.GLModelBox;

interface ModelBox {
    public static final P ori = new P(0.0f, 0.0f);

    public static ModelBox getInstance() {
        // R167: use the JOGL preview when JOGL and the GL image pipeline are active.
        if (MainBCU.USE_JOGL && common.system.fake.ImageBuilder.builder instanceof jogl.util.GLIB) {
            try {
                return new GLModelBox();
            } catch (Throwable th) {
            }
        }
        return new BufferedModel();
    }

    public EAnimS getEntity();

    public void setEntity(EAnimS var1);

    public float getSiz();

    public void setSiz(float var1);

    public void draw();

    public Point getPoint(Point var1);
}
