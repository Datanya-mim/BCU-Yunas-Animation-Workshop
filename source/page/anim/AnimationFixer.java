
package page.anim;

import common.CommonStatic;
import common.pack.Source;
import common.util.anim.AnimCE;
import common.util.AnimGroup;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AnimationFixer {
    private static final Pattern LEGACY = Pattern.compile("maanim_attack(\\d+)\\.txt");
    private static final Pattern LEGACY_HYPHEN = Pattern.compile("maanim_attack-1\\.txt");

    private AnimationFixer() {
    }

    public static String fixFormat() {
        int changedFiles = 0;
        int changedLines = 0;
        int failed = 0;
        List<String> details = new ArrayList<String>();
        try {
            File root = CommonStatic.ctx == null ? null : CommonStatic.ctx.getWorkspaceFile("");
            if (root == null || !root.isDirectory())
                root = new File("workspace");
            if (!root.isDirectory())
                return "workspace not found";
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            File backupRoot = CommonStatic.ctx == null ? new File("user/anim_fix_backup/" + stamp + "_format")
                    : CommonStatic.ctx.getUserFile("anim_fix_backup/" + stamp + "_format");
            if (backupRoot == null)
                backupRoot = new File("user/anim_fix_backup/" + stamp + "_format");
            List<File> files = new ArrayList<File>();
            collect(root, files);
            for (File f : files) {
                String name = f.getName();
                if (!name.startsWith("maanim") || !name.endsWith(".txt"))
                    continue;

                if (!isEntityAnimFile(name))
                    continue;
                try {
                    List<String> lines = new ArrayList<String>(
                            Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.UTF_8));
                    int changed = 0;
                    for (int i = 0; i < lines.size(); ++i) {
                        String raw = lines.get(i);
                        String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
                        int commas = countComma(line);
                        String fixed = line;
                        if (commas == 3) {
                            while (fixed.length() > 0 && !fixed.endsWith(","))
                                fixed = fixed.substring(0, fixed.length() - 1);
                            if (fixed.length() > 0)
                                fixed = fixed.substring(0, fixed.length() - 1);
                            fixed = fixed + ",-1000,1000,????";
                        } else if (commas == 5 && !line.contains("????")) {
                            fixed = line + "????";
                        }
                        if (!fixed.equals(line)) {
                            lines.set(i, fixed);
                            ++changed;
                        }
                    }
                    if (changed > 0) {
                        String rel = root.toPath().relativize(f.toPath()).toString();
                        File backup = new File(backupRoot, rel);
                        File parent = backup.getParentFile();
                        if (parent != null && !parent.exists())
                            parent.mkdirs();
                        Files.copy(f.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        StringBuilder out = new StringBuilder();
                        for (String s : lines)
                            out.append(s).append('\n');
                        Files.write(f.toPath(), out.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        ++changedFiles;
                        changedLines += changed;
                        details.add(osName(f) + " lines=" + changed);
                    }
                } catch (Throwable t) {
                    ++failed;
                    details.add("fail " + f.getAbsolutePath() + " : " + t);
                }
            }
            StringBuilder b = new StringBuilder();
            b.append("files : ").append(changedFiles).append('\n');
            b.append("lines : ").append(changedLines).append('\n');
            b.append("failed: ").append(failed).append('\n');
            b.append("backup: ").append(backupRoot.getAbsolutePath()).append('\n');
            for (int i = 0; i < Math.min(40, details.size()); ++i)
                b.append(details.get(i)).append('\n');
            if (details.size() > 40)
                b.append("... ").append(details.size() - 40).append(" more\n");
            return b.toString();
        } catch (Throwable t) {
            return "animation format fix failed: " + t;
        }
    }

    private static boolean isEntityAnimFile(String name) {
        if (name.equals("maanim_walk.txt") || name.equals("maanim_idle.txt")
                || name.equals("maanim_attack.txt") || name.equals("maanim_kb.txt")
                || name.equals("maanim_entry.txt") || name.equals("maanim_burrow_down.txt")
                || name.equals("maanim_burrow_move.txt") || name.equals("maanim_burrow_up.txt"))
            return true;
        return name.matches("maanim_attack-?\\d+\\.txt");
    }

    private static int countComma(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); ++i)
            if (s.charAt(i) == ',')
                ++n;
        return n;
    }

    public static String fixWorkspace() {
        return fixWorkspace(true);
    }

    public static String fixWorkspaceTo11C() {
        return fixWorkspace(false);
    }

    private static String fixWorkspace(boolean toOriginal) {
        int renamed = 0;
        int skipped = 0;
        int failed = 0;
        List<String> details = new ArrayList<String>();
        try {
            File root = CommonStatic.ctx == null ? null : CommonStatic.ctx.getWorkspaceFile("");
            if (root == null || !root.isDirectory())
                root = new File("workspace");
            if (!root.isDirectory())
                return "workspace not found";
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            File backupRoot = CommonStatic.ctx == null ? new File("user/anim_fix_backup/" + stamp)
                    : CommonStatic.ctx.getUserFile("anim_fix_backup/" + stamp);
            if (backupRoot == null)
                backupRoot = new File("user/anim_fix_backup/" + stamp);
            List<File> files = new ArrayList<File>();
            collect(root, files);
            Pattern canonical = Pattern.compile("maanim_attack-(\\d+)\\.txt");
            for (File f : files) {
                String name = f.getName();
                int oldNum;
                int newNum;
                String targetName;
                if (toOriginal) {
                    Matcher c = canonical.matcher(name);
                    if (!c.matches())
                        continue;
                    oldNum = Integer.parseInt(c.group(1));
                    if (oldNum < 2 || oldNum > 10)
                        continue;
                    newNum = oldNum - 1;
                    targetName = "maanim_attack" + newNum + ".txt";
                } else {
                    Matcher m = LEGACY.matcher(name);
                    Matcher h = LEGACY_HYPHEN.matcher(name);
                    if (m.matches())
                        oldNum = Integer.parseInt(m.group(1));
                    else if (h.matches())
                        oldNum = 1;
                    else
                        continue;
                    newNum = oldNum + 1;
                    if (newNum < 2 || newNum > 10) {
                        ++skipped;
                        details.add("skip " + f.getAbsolutePath() + " (out of ATK_2..ATK_10)");
                        continue;
                    }
                    targetName = "maanim_attack-" + newNum + ".txt";
                }
                File target = new File(f.getParentFile(), targetName);
                if (target.exists()) {
                    ++skipped;
                    details.add("skip " + f.getAbsolutePath() + " (target exists)");
                    continue;
                }
                try {
                    String rel = root.toPath().relativize(f.toPath()).toString();
                    File backup = new File(backupRoot, rel);
                    File parent = backup.getParentFile();
                    if (parent != null && !parent.exists())
                        parent.mkdirs();
                    Files.copy(f.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    Files.move(f.toPath(), target.toPath());
                    ++renamed;
                    details.add(osName(f) + " -> " + target.getName());
                } catch (Throwable t) {
                    ++failed;
                    details.add("fail " + f.getAbsolutePath() + " : " + t);
                }
            }
            StringBuilder b = new StringBuilder();
            b.append("renamed: ").append(renamed).append('\n');
            b.append("skipped: ").append(skipped).append('\n');
            b.append("failed : ").append(failed).append('\n');
            b.append("backup : ").append(backupRoot.getAbsolutePath()).append('\n');
            for (int i = 0; i < Math.min(40, details.size()); ++i)
                b.append(details.get(i)).append('\n');
            if (details.size() > 40)
                b.append("... ").append(details.size() - 40).append(" more\n");
            return b.toString();
        } catch (Throwable t) {
            return "animation fix failed: " + t;
        }
    }

    public static String reloadWorkspace() {
        java.util.Map<String, AnimCE> old = new java.util.HashMap<String, AnimCE>(AnimCE.map());
        try {
            AnimCE.map().clear();
            Source.Workspace.loadAnimations(null);
            AnimGroup.readGroupData();
            return "workspace animations reloaded: " + AnimCE.map().size()
                    + "\n(close and reopen an animation page if it still shows the old data)";
        } catch (Throwable t) {
            AnimCE.map().clear();
            AnimCE.map().putAll(old);
            return "workspace reload failed: " + t;
        }
    }

    public static int[] preview(int action) {
        int files = 0;
        int lines = 0;
        try {
            File root = CommonStatic.ctx == null ? null : CommonStatic.ctx.getWorkspaceFile("");
            if (root == null || !root.isDirectory())
                root = new File("workspace");
            if (!root.isDirectory())
                return new int[] { 0, 0 };
            List<File> list = new ArrayList<File>();
            collect(root, list);
            if (action == 0 || action == 1) {
                for (File f : list) {
                    String n = f.getName();
                    if (action == 0) {
                        Matcher m = Pattern.compile("maanim_attack-(\\d+)\\.txt").matcher(n);
                        if (!m.matches())
                            continue;
                        int k = Integer.parseInt(m.group(1));
                        if (k < 2 || k > 10)
                            continue;
                        if (new File(f.getParentFile(), "maanim_attack" + (k - 1) + ".txt").exists())
                            continue;
                    } else {
                        Matcher m = LEGACY.matcher(n);
                        if (n.equals("maanim_attack-1.txt")) {
                            if (!new File(f.getParentFile(), "maanim_attack-2.txt").exists())
                                ++files;
                            continue;
                        }
                        if (!m.matches())
                            continue;
                        int k = Integer.parseInt(m.group(1));
                        if (k < 1 || k > 9)
                            continue;
                        if (new File(f.getParentFile(), "maanim_attack-" + (k + 1) + ".txt").exists())
                            continue;
                    }
                    ++files;
                }
            } else if (action == 2) {
                for (File f : list) {
                    if (!f.getName().startsWith("maanim") || !f.getName().endsWith(".txt")
                            || !isEntityAnimFile(f.getName()))
                        continue;
                    int changed = 0;
                    try {
                        for (String line : Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
                            int commas = countComma(line);
                            if (commas == 3)
                                ++changed;
                            else if (commas == 5 && !line.contains("????"))
                                ++changed;
                        }
                    } catch (Throwable ignored) {
                    }
                    if (changed > 0) {
                        ++files;
                        lines += changed;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return new int[] { files, lines };
    }

    private static String osName(File f) {
        File parent = f.getParentFile();
        return parent == null ? f.getName() : parent.getName() + "/" + f.getName();
    }

    private static void collect(File f, List<File> out) {
        if (f == null || !f.isDirectory() || out.size() > 100000)
            return;
        File[] cs = f.listFiles();
        if (cs == null)
            return;
        for (File c : cs) {
            if (c.isDirectory())
                collect(c, out);
            else if (c.isFile()) {
                String n = c.getName();

                if (n.startsWith("maanim") && n.endsWith(".txt"))
                    out.add(c);
            }
        }
    }
}
