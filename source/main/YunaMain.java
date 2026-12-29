package main;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Yuna's Animation Workshop entry point.
 *
 * <p>On Java 9+ JOGL's native canvases need module exports that a plain {@code -jar} launch does
 * not pass on Windows. Relaunch the same JAR once with {@code --add-exports} before starting the
 * normal BCU main class; Java 8 needs nothing and starts directly. The relaunch is skipped for
 * classpath launches (tests/probes) and can be disabled with {@code -Dbcu.noYunaJoglRelaunch}.</p>
 */
public final class YunaMain {
    private static final String RELAUNCHED = "bcu.yunaJoglRelaunched";
    private static final String NO_RELAUNCH = "bcu.noYunaJoglRelaunch";
    private static final String[] JOGL_EXPORTS = {
            "java.base/java.lang",
            "java.desktop/sun.awt",
            "java.desktop/sun.awt.windows",
            "java.desktop/sun.java2d"
    };

    private YunaMain() {
    }

    public static void main(String[] args) {
        try {
            if (relaunchForJogl(args)) {
                System.exit(0);
                return;
            }
        } catch (Throwable th) {
        }
        MainBCU.main(args);
    }

    /**
     * Starts a child with the JOGL module exports when this is a Java 9+ {@code -jar} launch.
     * Returns true when the caller should exit because the child was started.
     */
    public static boolean relaunchForJogl(String[] args) {
        try {
            if (System.getProperty(NO_RELAUNCH) != null || System.getProperty(RELAUNCHED) != null)
                return false;
            if (!java9Plus() || hasJoglExports())
                return false;
            File jar = new File(YunaMain.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            jar = jar.getCanonicalFile();
            if (!jar.isFile() || !jar.getName().toLowerCase(Locale.ROOT).endsWith(".jar"))
                return false;
            if (!launchedAsJar(jar))
                return false;
            File bin = new File(System.getProperty("java.home", ""), "bin");
            File exe = new File(bin, "javaw.exe");
            if (!exe.isFile())
                exe = new File(bin, "java.exe");
            if (!exe.isFile())
                exe = new File(bin, "java");
            if (!exe.isFile())
                return false;
            List<String> jvm = ManagementFactory.getRuntimeMXBean().getInputArguments();
            List<String> command = new ArrayList<String>();
            command.add(exe.getAbsolutePath());
            for (String a : jvm) {
                if (a == null || a.startsWith("-D" + RELAUNCHED + "="))
                    continue;
                if (a.startsWith("-D") || a.startsWith("-X") || a.startsWith("--add-opens")
                        || a.startsWith("--add-exports"))
                    command.add(a);
            }
            String joined = jvm.toString();
            for (String export : JOGL_EXPORTS)
                if (!joined.contains(export))
                    command.add("--add-exports=" + export + "=ALL-UNNAMED");
            command.add("-D" + RELAUNCHED + "=1");
            command.add("-jar");
            command.add(jar.getAbsolutePath());
            if (args != null)
                for (String a : args)
                    command.add(a);
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(new File("").getAbsoluteFile());
            pb.inheritIO();
            pb.start();
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    private static boolean java9Plus() {
        try {
            String spec = System.getProperty("java.specification.version", "");
            if (spec.startsWith("1."))
                return false;
            int dot = spec.indexOf('.');
            String major = dot > 0 ? spec.substring(0, dot) : spec;
            return Integer.parseInt(major) >= 9;
        } catch (Throwable th) {
            return false;
        }
    }

    private static boolean hasJoglExports() {
        try {
            String all = String.join(" ", ManagementFactory.getRuntimeMXBean().getInputArguments());
            for (String export : JOGL_EXPORTS)
                if (!all.contains(export))
                    return false;
            return all.contains("--add-exports");
        } catch (Throwable th) {
            return false;
        }
    }

    private static boolean launchedAsJar(File jar) {
        try {
            String cmd = System.getProperty("sun.java.command", "").trim();
            if (cmd.isEmpty())
                return false;
            String path = jar.getAbsolutePath();
            String name = jar.getName();
            if (cmd.equals(path) || cmd.startsWith(path + " ") || cmd.equals(name)
                    || cmd.startsWith(name + " "))
                return true;
            if (cmd.startsWith("\"" + path + "\"") || cmd.startsWith("\"" + name + "\""))
                return true;
            if (cmd.startsWith("\"")) {
                int end = cmd.indexOf('"', 1);
                if (end > 1) {
                    File candidate = new File(cmd.substring(1, end));
                    if (!candidate.isAbsolute())
                        candidate = new File(candidate.getAbsoluteFile().toURI().normalize());
                    return candidate.getCanonicalFile().equals(jar);
                }
            }
            int space = cmd.indexOf(' ');
            String first = space > 0 ? cmd.substring(0, space) : cmd;
            File candidate = new File(first);
            if (!candidate.isAbsolute())
                candidate = new File(candidate.getAbsoluteFile().toURI().normalize());
            return candidate.getCanonicalFile().equals(jar);
        } catch (Throwable th) {
            return false;
        }
    }
}
