package page.anim;

import common.CommonStatic;

public final class AnimViewerBg {
    private static final int UNSET = Integer.MIN_VALUE;
    private static int override = UNSET;
    private static int fileColor = Integer.MIN_VALUE;
    private static long fileStamp = -1L;

    private static boolean iconMode = false;

    private AnimViewerBg() {
    }

    public static void override(int rgb) {
        override = rgb;
    }

    public static void setIconMode(boolean on) {
        iconMode = on;
    }

    public static boolean isIconMode() {
        return iconMode;
    }

    public static int iconBg() {
        try {
            int c = CommonStatic.getConfig().animIconBgColor;
            if (c >= 0 && c <= 0xFFFFFF)
                return c;
        } catch (Throwable th) {
        }
        return 0xFFFFFF;
    }

    public static void setIconBg(int rgb) {
        try {
            CommonStatic.getConfig().animIconBgColor = rgb & 0xFFFFFF;
        } catch (Throwable th) {
        }
        saveConfigQuietly();
    }

    private static void saveConfigQuietly() {
        try {
            Class<?> c = Class.forName("page.ForkSettingsBackup");
            java.lang.reflect.Method m = c.getMethod("flushConfigNow");
            Object r = m.invoke(null);
            if (Boolean.TRUE.equals(r))
                return;
        } catch (Throwable th) {
        }
        try {
            Class<?> c = Class.forName("io.BCUWriter");
            java.lang.reflect.Method m = c.getDeclaredMethod("writeOptions");
            m.setAccessible(true);
            m.invoke(null);
        } catch (Throwable th) {
        }
    }

    public static int get() {
        if (iconMode)
            return iconBg();
        if (override != UNSET)
            return override;
        try {
            int cfg = CommonStatic.getConfig().viewerColor;
            if (cfg != -1 && cfg != 0xFFFFFF)
                return cfg;
        } catch (Throwable th) {
        }

        return fileColorNow();
    }

    public static void reset() {
        override = -1;
    }

    private static synchronized int fileColorNow() {
        try {
            java.io.File f = null;
            for (String path : new String[]{"user/config.json", "../user/config.json"}) {
                java.io.File cand = new java.io.File(path);
                if (cand.isFile()) {
                    f = cand;
                    break;
                }
            }
            if (f == null)
                return fileColor == Integer.MIN_VALUE ? -1 : fileColor;
            long stamp = f.lastModified();
            if (fileColor != Integer.MIN_VALUE && stamp == fileStamp)
                return fileColor;
            String txt = new String(java.nio.file.Files.readAllBytes(f.toPath()),
                    java.nio.charset.StandardCharsets.UTF_8);
            com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(txt).getAsJsonObject();
            int got = -1;
            if (o.has("viewerColor") && !o.get("viewerColor").isJsonNull())
                got = o.get("viewerColor").getAsInt();
            fileColor = got;
            fileStamp = stamp;
            return got;
        } catch (Throwable th) {
            return fileColor == Integer.MIN_VALUE ? -1 : fileColor;
        }
    }

    private static int loadFromFile() {
        String[] paths = new String[]{"user/config.json", "../user/config.json"};
        for (String path : paths) {
            try {
                java.io.File f = new java.io.File(path);
                if (!f.isFile())
                    continue;
                String txt = new String(java.nio.file.Files.readAllBytes(f.toPath()),
                        java.nio.charset.StandardCharsets.UTF_8);
                com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(txt).getAsJsonObject();
                if (o.has("viewerColor") && !o.get("viewerColor").isJsonNull())
                    return o.get("viewerColor").getAsInt();
            } catch (Throwable th) {
            }
        }
        return -1;
    }
}
