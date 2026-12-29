/*
 * BCU University fork R171 - file-backed FileData with a public backing-file accessor.
 * Behaviour is the same as the original 0-5-8-13 implementation.
 */
package common.system.files;

import common.CommonStatic;
import common.pack.Context;
import common.system.fake.FakeImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;

public class FDFile implements FileData {
    private final File file;

    public FDFile(File f) {
        this.file = f;
    }

    @Override
    public byte[] getBytes() {
        try {
            return Files.readAllBytes(this.file.toPath());
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public FakeImage getImg() {
        return FakeImage.read(this.file);
    }

    @Override
    public InputStream getStream() {
        return CommonStatic.ctx.noticeErr(() -> new FileInputStream(this.file), Context.ErrType.ERROR,
                "failed to read bcuzip at " + this.file);
    }

    @Override
    public int size() {
        return (int) this.file.length();
    }

    /** fork R171: expose the backing file so image caches can key on path + mtime + size */
    public File getFile() {
        return this.file;
    }

    @Override
    public String toString() {
        return this.file.getName();
    }
}
