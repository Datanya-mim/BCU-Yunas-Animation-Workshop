/*
 * BCU University fork R171 - fast bulk image conversion for the AWT image builder.
 * Output pixels are identical to the original per-pixel conversion.
 */
package utilpc.awt;

import common.pack.Context;
import common.system.fake.FakeImage;
import common.system.fake.ImageBuilder;
import common.system.fake.ImageLoadCache;
import common.util.Data;
import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import utilpc.awt.FIBI;

public class PCIB
extends ImageBuilder<BufferedImage> {
    @Override
    public FakeImage build(BufferedImage o) {
        if (o == null) {
            return new FIBI(o);
        }
        /* R171: bulk Graphics2D Src blit instead of a per-pixel getRGB/setRGB conversion */
        return new FIBI(ImageLoadCache.toArgbPre(o));
    }

    @Override
    public FakeImage build(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, 3);
        return new FIBI(img);
    }

    @Override
    public FakeImage build(File f) throws IOException {
        BufferedImage o = ImageIO.read(f);
        return this.build(o);
    }

    @Override
    public FakeImage build(Supplier<InputStream> sup) throws IOException {
        InputStream stream = sup.get();
        BufferedImage o;
        try {
            o = ImageIO.read(stream);
        } finally {
            stream.close();
        }
        return this.build(o);
    }

    @Override
    public boolean write(FakeImage img, String fmt, Object o) throws IOException {
        BufferedImage bimg = (BufferedImage)img.bimg();
        if (bimg == null) {
            return false;
        }
        if (o instanceof File) {
            Data.err(() -> Context.check((File)o));
            return ImageIO.write((RenderedImage)bimg, fmt, (File)o);
        }
        if (o instanceof OutputStream) {
            return ImageIO.write((RenderedImage)bimg, fmt, (OutputStream)o);
        }
        return false;
    }
}

