
package common.util.anim;

import common.CommonStatic;
import common.pack.Source.ResourceLocation;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public final class AnimBackup {
    public static final int KEEP = 5;

    private AnimBackup() {
    }

    public static void snapshot(ResourceLocation id) {
        try {
            if (id == null || CommonStatic.ctx == null)
                return;
            File src = CommonStatic.ctx.getWorkspaceFile(
                    "./" + id.pack + "/" + id.base + "/" + id.id);
            if (src == null || !src.isDirectory())
                return;
            rotate(src, new File("user/anim_backup"), id.base + "_" + id.id, KEEP);
        } catch (Throwable t) {
        }
    }

    public static void rotate(File src, File root, String name, int keep) throws IOException {
        File base = new File(root, name);
        if (!base.isDirectory() && !base.mkdirs())
            return;
        deleteRec(new File(base, String.valueOf(keep)));
        for (int i = keep - 1; i >= 1; --i) {
            File from = new File(base, String.valueOf(i));
            if (from.isDirectory())
                moveTo(from, new File(base, String.valueOf(i + 1)));
        }
        File first = new File(base, "1");
        deleteRec(first);
        copyRec(src, first);
    }

    private static void moveTo(File from, File to) {
        deleteRec(to);
        if (from.renameTo(to))
            return;
        try {
            copyRec(from, to);
            deleteRec(from);
        } catch (IOException e) {
        }
    }

    private static void copyRec(File from, File to) throws IOException {
        if (from.isDirectory()) {
            if (!to.isDirectory() && !to.mkdirs())
                throw new IOException("mkdirs failed: " + to);
            File[] list = from.listFiles();
            if (list == null)
                return;
            for (File f : list)
                copyRec(f, new File(to, f.getName()));
            return;
        }
        if (to.getParentFile() != null && !to.getParentFile().isDirectory())
            to.getParentFile().mkdirs();
        FileInputStream in = new FileInputStream(from);
        try {
            FileOutputStream out = new FileOutputStream(to);
            try {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0)
                    out.write(buf, 0, n);
            } finally {
                out.close();
            }
        } finally {
            in.close();
        }
    }

    private static void deleteRec(File f) {
        if (f == null || !f.exists())
            return;
        if (f.isDirectory()) {
            File[] list = f.listFiles();
            if (list != null)
                for (File c : list)
                    deleteRec(c);
        }
        f.delete();
    }
}
