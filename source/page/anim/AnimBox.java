
package page.anim;

import common.system.P;
import common.util.anim.EAnimD;
import common.util.anim.EAnimU;
import java.awt.Point;
import main.MainBCU;
import page.anim.BufferedAnim;
import page.anim.GLAnimBox;

interface AnimBox {
    public static final P ori = new P(0.0f, 0.0f);

    public static AnimBox getInstance() {

        return new BufferedAnim();
    }

    public EAnimD<?> getEntity();

    public void setEntity(EAnimU var1);

    public void setSele(int var1);

    public void update();

    public void setSiz(float var1);

    public float getSiz();

    public void draw();

    public Point getPoint(Point var1);
}

