/*
 * BCU University fork R171 - route large file-backed images through the decoded-image cache.
 * The rest of the interface is unchanged from the original 0-5-8-13 implementation.
 */
package common.system.fake;

import common.system.fake.FakeGraphics;
import common.system.fake.ImageBuilder;
import common.system.files.FileData;
import common.system.files.VFile;
import common.util.Data;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.Supplier;

public interface FakeImage {
    public static FakeImage read(byte[] bs) {
        return FakeImage.read(() -> new ByteArrayInputStream(bs));
    }

    public static FakeImage read(File f) {
        if (f != null) {
            try {
                FakeImage cached = ImageLoadCache.readLarge(f);
                if (cached != null) {
                    return cached;
                }
            } catch (Throwable t) {
            }
        }
        return Data.err(() -> ImageBuilder.builder.build(f));
    }

    public static FakeImage read(FileData fd) {
        if (fd != null) {
            try {
                FakeImage cached = ImageLoadCache.readLarge(fd);
                if (cached != null) {
                    return cached;
                }
            } catch (Throwable t) {
            }
        }
        return FakeImage.read(fd::getStream);
    }

    public static FakeImage read(Supplier<InputStream> sup) {
        return Data.err(() -> ImageBuilder.builder.build(sup));
    }

    public static FakeImage read(VFile vf) {
        return FakeImage.read(vf.getData());
    }

    public static boolean write(FakeImage img, String str, Object o) throws IOException {
        return ImageBuilder.builder.write(img, str, o);
    }

    public Object bimg();

    public int getHeight();

    public int getRGB(int var1, int var2);

    public FakeImage getSubimage(int var1, int var2, int var3, int var4);

    public int getWidth();

    public Object gl();

    public boolean isValid();

    default public void mark(Marker m) {
    }

    public void setRGB(int var1, int var2, int var3);

    public void unload();

    public FakeImage cloneImage();

    public FakeGraphics getGraphics();

    public static enum Marker {
        BG,
        EDI,
        UNI,
        RECOLOR,
        RECOLORED;

    }
}

