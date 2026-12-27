
package page;

import common.CommonStatic;
import io.BCUWriter;
import java.io.PrintStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Properties;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.TreeMap;
import page.TTT;
import page.basis.ComboListTable;
import page.battle.BattleInfoPage;
import page.info.HeadTable;
import page.info.StageTable;
import page.info.edit.StageEditPage;
import page.info.filter.EnemyListTable;
import page.info.filter.UnitListTable;
import page.pack.EREditPage;
import utilpc.Interpret;

public strictfp class MainLocale {
    public static final int PAGE = 0;
    public static final int INFO = 1;
    public static final int INTERNET = 2;
    public static final int UTIL = 3;
    public static final Map<String, MainLocale> NAMP = new TreeMap<String, MainLocale>();
    public static final Map<String, TTT> TMAP = new TreeMap<String, TTT>();
    public static final String[] LOC_NAME = new String[]{"English", "\u4e2d\u6587", "Korean", "\u65e5\u672c\u8a9e", "\u0420\u0443\u0441\u0441\u043a\u0438\u0439", "Deutsche", "Fran\u00e7ais", "Espa\u00f1ol", "Italiano", "TH"};
    public static final String[] RENN = new String[]{"page", "info", "internet", "util"};
    private static final ResourceBundle[] RENS = new ResourceBundle[4];

    private static final java.util.Map<String, Properties> FORK_PAGE = new java.util.HashMap<String, Properties>();
    public static boolean exLang;
    public static boolean exTTT;
    public final Map<String, String> res = new TreeMap<String, String>();
    public boolean edited;

    static {
        int i = 0;
        while (i < 4) {
            MainLocale.RENS[i] = ResourceBundle.getBundle(RENN[i], Locale.ROOT, new URLClassLoader(new URL[]{MainLocale.class.getClassLoader().getResource(String.valueOf(RENN[i]) + ".properties")}));
            ++i;
        }
    }

    public static TTT addTTT(String loc, String page, String text, String cont) {
        TTT ttt = TMAP.get(loc);
        if (ttt == null) {
            ttt = new TTT();
            TMAP.put(loc, ttt);
        }
        if (text.equals("*")) {
            ttt.tttp.put(page, cont);
        } else if (page.equals("*")) {
            ttt.ttts.put(text, cont);
        } else {
            if (!ttt.ttt.containsKey(page)) {
                ttt.ttt.put(page, new TreeMap());
            }
            ttt.ttt.get(page).put(text, cont);
        }
        return ttt;
    }

    public static String getLoc(int loc, String key) {
        if (loc >= 0 && loc < 4) {
            String loci = String.valueOf(RENN[loc]) + "_";
            String locl = String.valueOf(loci) + MainLocale.langCode();
            if (NAMP.containsKey(locl) && NAMP.get(locl).contains(key)) {
                String[] strs;
                String str = NAMP.get(String.valueOf(loci) + MainLocale.langCode()).get(key);
                if (str.equals("(null)")) {
                    str = RENS[loc].getString(key);
                }
                if ((strs = str.split("#")).length == 1) {
                    return str;
                }
                int i = 1;
                while (i < strs.length) {
                    strs[i] = MainLocale.getLoc(loc, strs[i]);
                    i += 2;
                }
                StringBuilder ans = new StringBuilder();
                String[] stringArray = strs;
                int n = strs.length;
                int n2 = 0;
                while (n2 < n) {
                    String s = stringArray[n2];
                    ans.append(s);
                    ++n2;
                }
                return ans.toString();
            }
            try {
                String fork = getForkPage(loc, key);
                if (fork != null)
                    return fork;
                return exLang ? "[" + loci + key + "]" : RENS[loc].getString(key);
            }
            catch (MissingResourceException missingResourceException) {
                return key;
            }
        }
        return key;
    }

    public static String[] getLoc(int loc, String ... strs) {
        String[] ans = new String[strs.length];
        int i = 0;
        while (i < ans.length) {
            ans[i] = MainLocale.getLoc(loc, strs[i]);
            ++i;
        }
        return ans;
    }

    public static String[] getLoc(int loc, String pre, int max) {
        String[] ans = new String[max];
        int i = 0;
        while (i < ans.length) {
            ans[i] = MainLocale.getLoc(loc, String.valueOf(pre) + i);
            ++i;
        }
        return ans;
    }

    public static void saveWorks() {
        CommonStatic.Lang.Locale[][] localeArray = CommonStatic.Lang.pref;
        int n = CommonStatic.Lang.pref.length;
        int n2 = 0;
        while (n2 < n) {
            CommonStatic.Lang.Locale[] loc = localeArray[n2];
            TTT ttt = TMAP.get(loc);
            if (ttt != null && ttt.edited) {
                ttt.write(BCUWriter.newFile("./lib/lang/" + loc + "/tutorial.txt"));
            }
            int i = 0;
            while (i < 4) {
                MainLocale ml = NAMP.get(String.valueOf(RENN[i]) + "_" + loc);
                if (ml != null && ml.edited) {
                    ml.write(BCUWriter.newFile("./lib/lang/" + loc + "/" + RENN[i] + ".properties"));
                }
                ++i;
            }
            ++n2;
        }
    }

    protected static String getTTT(String page, String text) {
        String loc = MainLocale.langCode();
        String ans = null;
        if (TMAP.containsKey(loc)) {
            ans = TMAP.get(loc).getTTT(page, text);
        }
        if (ans != null) {
            return ans;
        }
        if (exTTT) {
            return "[" + page + "_" + text + "]";
        }
        loc = CommonStatic.Lang.Locale.EN.code;
        if (TMAP.containsKey(loc)) {
            return TMAP.get(loc).getTTT(page, text);
        }
        return null;
    }

    protected static void redefine() {
        Interpret.redefine();
        EnemyListTable.redefine();
        UnitListTable.redefine();
        ComboListTable.redefine();
        StageTable.redefine();
        HeadTable.redefine();
        BattleInfoPage.redefine();
        StageEditPage.redefine();
        EREditPage.redefine();
    }

    protected static void setLoc(int i, String key, String value) {
        if (i < 0) {
            return;
        }
        String loc = String.valueOf(RENN[i]) + "_" + MainLocale.langCode();
        MainLocale ml = NAMP.get(loc);
        if (ml == null) {
            ml = new MainLocale(loc);
            NAMP.put(loc, ml);
        }
        ml.res.put(key, value);
        ml.edited = true;
    }

    protected static void setTTT(String loc, String info, String str) {
        MainLocale.addTTT((String)MainLocale.langCode(), (String)loc, (String)info, (String)str).edited = true;
    }

    private static String getForkPage(int loc, String key) {
        if (loc != 0 || key == null)
            return null;
        try {
            String code = langCode();
            Properties p;
            synchronized (FORK_PAGE) {
                p = FORK_PAGE.get(code);
                if (p == null) {
                    p = new Properties();
                    InputStream in = MainLocale.class.getClassLoader().getResourceAsStream("page_fork_" + code + ".properties");
                    if (in != null) {
                        try {
                            p.load(new InputStreamReader(in, "UTF-8"));
                        } finally {
                            in.close();
                        }
                    }
                    FORK_PAGE.put(code, p);
                }
            }
            return p.getProperty(key);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String langCode() {
        return CommonStatic.getConfig().lang.code;
    }

    public MainLocale(String str) {
        NAMP.put(str, this);
    }

    public void write(PrintStream ps) {
        for (Map.Entry<String, String> ent : this.res.entrySet()) {
            ps.println(String.valueOf(ent.getKey()) + "\t" + ent.getValue());
        }
    }

    private boolean contains(String str) {
        return this.res.containsKey(str);
    }

    private String get(String str) {
        if (this.res.containsKey(str)) {
            return this.res.get(str);
        }
        return "!" + str + "!";
    }
}

