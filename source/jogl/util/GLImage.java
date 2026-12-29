/*
 * BCU University fork R171 - fast bulk image conversion before JOGL texture upload, with the
 * decoded-image cache for large file-backed sprites. The rest of the class is unchanged.
 */
package jogl.util;

import com.jogamp.opengl.GLProfile;
import com.jogamp.opengl.util.texture.TextureData;
import com.jogamp.opengl.util.texture.awt.AWTTextureIO;
import common.system.P;
import common.system.fake.FakeGraphics;
import common.system.fake.FakeImage;
import common.system.fake.ImageLoadCache;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import javax.imageio.ImageIO;
import jogl.GLStatic;
import main.Printer;

public class GLImage
implements FakeImage {
    private final GLImage par;
    protected final TextureData data;
    protected final int[] rect;

    protected static GLImage build(Object o) {
        TextureData data;
        block13: {
            try {
                int y;
                int x;
                BufferedImage temp;
                BufferedImage img;
                data = null;
                if (o instanceof byte[]) {
                    o = new ByteArrayInputStream((byte[])o);
                }
                if (o instanceof File) {
                    File file = (File)o;
                    img = null;
                    if (ImageLoadCache.isCacheable(file)) {
                        img = ImageLoadCache.loadCachedImage(file);
                    }
                    if (img == null) {
                        img = ImageIO.read(file);
                    }
                    img = ImageLoadCache.toArgbPre(img);
                    data = AWTTextureIO.newTextureData((GLProfile)GLStatic.GLP, (BufferedImage)img, (boolean)false);
                }
                if (o instanceof InputStream) {
                    img = ImageIO.read((InputStream)o);
                    img = ImageLoadCache.toArgbPre(img);
                    data = AWTTextureIO.newTextureData((GLProfile)GLStatic.GLP, (BufferedImage)img, (boolean)false);
                }
                if (o instanceof BufferedImage) {
                    BufferedImage bimg = (BufferedImage)o;
                    bimg = GLImage.check(bimg);
                    data = AWTTextureIO.newTextureData((GLProfile)GLStatic.GLP, (BufferedImage)bimg, (boolean)false);
                }
                if (data != null) break block13;
                Printer.e("GLImage", 52, "failed to load data: " + o);
                return null;
            }
            catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }
        return new GLImage(data);
    }

    private static BufferedImage check(BufferedImage b) {
        int w = b.getWidth();
        int h = b.getHeight();
        if (w % 4 == 0 && h % 4 == 0) {
            return b;
        }
        if ((w & 3) > 0) {
            w = (w | 3) + 1;
        }
        if ((h & 3) > 0) {
            h = (h | 3) + 1;
        }
        BufferedImage ans = new BufferedImage(w, h, b.getType());
        Graphics2D g = ans.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.drawImage((Image)b, 0, 0, null);
        g.dispose();
        Printer.p("GLImage", 23, "redraw buffer");
        return ans;
    }

    private GLImage(GLImage p, int ... r) {
        this.par = p;
        this.data = p.data;
        this.rect = r;
    }

    private GLImage(TextureData b) {
        this.par = null;
        this.data = b;
        int[] nArray = new int[4];
        nArray[2] = this.data.getWidth();
        nArray[3] = this.data.getHeight();
        this.rect = nArray;
    }

    @Override
    public BufferedImage bimg() {
        return null;
    }

    @Override
    public int getHeight() {
        return this.rect[3];
    }

    public float[] getRect() {
        float[] ans = new float[4];
        int[] br = this.root().rect;
        ans[0] = P.reg(((float)this.rect[0] + 0.5f) / (float)br[2]);
        ans[1] = P.reg(((float)this.rect[1] + 0.5f) / (float)br[3]);
        ans[2] = P.reg(((float)this.rect[2] - 1.0f) / (float)br[2]);
        ans[3] = P.reg(((float)this.rect[3] - 1.0f) / (float)br[3]);
        if (!this.data.getMustFlipVertically()) {
            ans[1] = 1.0f - ans[1];
            ans[3] = ans[3] * -1.0f;
        }
        return ans;
    }

    @Override
    public int getRGB(int i, int j) {
        return 0;
    }

    @Override
    public GLImage getSubimage(int i, int j, int k, int l) {
        return new GLImage(this, this.rect[0] + i, this.rect[1] + j, k, l);
    }

    @Override
    public int getWidth() {
        return this.rect[2];
    }

    @Override
    public Object gl() {
        return this;
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    public void setRGB(int i, int j, int p) {
    }

    @Override
    public void unload() {
    }

    @Override
    public FakeImage cloneImage() {
        GLImage copy = this.par != null ? new GLImage(this.par, this.rect) : (this.data != null && this.rect != null ? new GLImage(this.data) : null);
        return copy;
    }

    @Override
    public FakeGraphics getGraphics() {
        return this.par.getGraphics();
    }

    protected GLImage root() {
        return this.par == null ? this : this.par.root();
    }
}
