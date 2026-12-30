
package common;

import common.io.assets.Admin;
import common.io.json.JsonClass;
import common.io.json.JsonField;
import common.pack.Context;
import common.pack.Identifier;
import common.pack.UserProfile;
import common.system.VImg;
import common.system.fake.FakeImage;
import common.util.anim.ImgCut;
import common.util.anim.MaModel;
import common.util.pack.EffAnim;
import common.util.pack.NyCastle;
import common.util.pack.bgeffect.BackgroundEffect;
import common.util.stage.Music;
import common.util.unit.UnitLevel;
import java.io.File;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CommonStatic {
    @Admin.StaticPermitted(value=Admin.StaticPermitted.Type.ENV)
    public static Itf def;
    @Admin.StaticPermitted(value=Admin.StaticPermitted.Type.ENV)
    public static Context ctx;
    @Admin.StaticPermitted(value=Admin.StaticPermitted.Type.FINAL)
    public static final BigInteger max;
    @Admin.StaticPermitted(value=Admin.StaticPermitted.Type.FINAL)
    public static final BigDecimal maxdbl;
    @Admin.StaticPermitted(value=Admin.StaticPermitted.Type.FINAL)
    public static final BigInteger min;
    @Admin.StaticPermitted(value=Admin.StaticPermitted.Type.FINAL)
    public static final BigDecimal mindbl;

    static {
        max = new BigInteger(String.valueOf(Integer.MAX_VALUE));
        maxdbl = new BigDecimal(String.valueOf(Double.MAX_VALUE));
        min = new BigInteger(String.valueOf(Integer.MIN_VALUE));
        mindbl = new BigDecimal(String.valueOf(Double.MIN_VALUE));
    }

    public static BCAuxAssets getBCAssets() {
        return UserProfile.getStatic("BCAuxAssets", BCAuxAssets::new);
    }

    public static Config getConfig() {
        return UserProfile.getStatic("config", Config::new);
    }

    public static boolean isInteger(String str) {
        if ((str = str.trim()).isEmpty()) {
            return false;
        }
        int i = 0;
        while (i < str.length()) {
            if (!(Character.isDigit(str.charAt(i)) || str.charAt(i) == '-' && i == 0)) {
                return false;
            }
            ++i;
        }
        return true;
    }

    public static boolean isDouble(String str) {
        int dots = 0;
        int i = 0;
        while (i < str.length()) {
            if (!Character.isDigit(str.charAt(i))) {
                if (i == 0 && str.charAt(i) != '-' || str.charAt(i) != '.' || dots > 0) {
                    return false;
                }
                ++dots;
            }
            ++i;
        }
        return true;
    }

    public static int parseIntN(String str) {
        int ans;
        try {
            ans = CommonStatic.parseIntsN(str)[0];
        }
        catch (Exception exception) {
            ans = -1;
        }
        return ans;
    }

    public static String verifyFileName(String str) {
        return str.replaceAll("[\\\\/:*<>?\"|]|\\.+$", "_");
    }

    public static double parseDoubleN(String str) {
        double ans;
        try {
            ans = CommonStatic.parseDoublesN(str)[0];
        }
        catch (Exception exception) {
            ans = -1.0;
        }
        return ans;
    }

    public static float parseFloatN(String str) {
        float ans;
        try {
            ans = CommonStatic.parseFloatsN(str)[0];
        }
        catch (Exception exception) {
            ans = -1.0f;
        }
        return ans;
    }

    public static double[] parseDoublesN(String str) {
        ArrayList<String> lstr = new ArrayList<String>();
        Matcher matcher = Pattern.compile("-?(([.|,]\\d+)|\\d+([.|,]\\d*)?)").matcher(str);
        while (matcher.find()) {
            lstr.add(matcher.group());
        }
        double[] result = new double[lstr.size()];
        int i = 0;
        while (i < lstr.size()) {
            result[i] = CommonStatic.safeParseDouble((String)lstr.get(i));
            ++i;
        }
        return result;
    }

    public static float[] parseFloatsN(String str) {
        ArrayList<String> lstr = new ArrayList<String>();
        Matcher matcher = Pattern.compile("-?(([.|,]\\d+)|\\d+([.|,]\\d*)?)").matcher(str);
        while (matcher.find()) {
            lstr.add(matcher.group());
        }
        float[] result = new float[lstr.size()];
        int i = 0;
        while (i < lstr.size()) {
            result[i] = CommonStatic.safeParseFloat((String)lstr.get(i));
            ++i;
        }
        return result;
    }

    public static int[] parseIntsN(String str) {
        ArrayList<String> lstr = new ArrayList<String>();
        int t = -1;
        int i = 0;
        while (i < str.length()) {
            if (t == -1) {
                if (Character.isDigit(str.charAt(i)) || str.charAt(i) == '-') {
                    t = i;
                }
            } else if (!Character.isDigit(str.charAt(i))) {
                lstr.add(str.substring(t, i));
                t = -1;
            }
            ++i;
        }
        if (t != -1) {
            lstr.add(str.substring(t));
        }
        int ind = 0;
        while (ind < lstr.size()) {
            if (Character.isDigit(((String)lstr.get(ind)).charAt(0)) || ((String)lstr.get(ind)).length() > 1) {
                ++ind;
                continue;
            }
            lstr.remove(ind);
        }
        int[] ans = new int[lstr.size()];
        int i2 = 0;
        while (i2 < lstr.size()) {
            ans[i2] = CommonStatic.safeParseInt((String)lstr.get(i2));
            ++i2;
        }
        return ans;
    }

    public static int safeParseInt(String v) {
        if (CommonStatic.isInteger(v)) {
            BigInteger big = new BigInteger(v);
            if (big.compareTo(max) > 0) {
                return Integer.MAX_VALUE;
            }
            if (big.compareTo(min) < 0) {
                return Integer.MIN_VALUE;
            }
            return Integer.parseInt(v);
        }
        throw new IllegalStateException("Value " + v + " isn't a number");
    }

    public static double safeParseDouble(String v) {
        if (CommonStatic.isDouble(v)) {
            BigDecimal big = new BigDecimal(v);
            if (big.compareTo(maxdbl) > 0) {
                return Double.MAX_VALUE;
            }
            if (big.compareTo(mindbl) < 0) {
                return Double.MIN_VALUE;
            }
            return Double.parseDouble(v);
        }
        throw new IllegalStateException("Value " + v + " isn't a number");
    }

    public static float safeParseFloat(String v) {
        if (CommonStatic.isDouble(v)) {
            BigDecimal big = new BigDecimal(v);
            if (big.compareTo(maxdbl) > 0) {
                return Float.MAX_VALUE;
            }
            if (big.compareTo(mindbl) < 0) {
                return Float.MIN_VALUE;
            }
            return Float.parseFloat(v);
        }
        throw new IllegalStateException("Value " + v + " isn't a number");
    }

    public static String[] getPackContentID(String input) {
        StringBuilder packID = new StringBuilder();
        StringBuilder entityID = new StringBuilder();
        boolean packEnd = false;
        int i = 0;
        while (i < input.length()) {
            if (!packEnd) {
                if (Character.toString(input.charAt(i)).matches("[0-9a-z]")) {
                    packID.append(input.charAt(i));
                } else {
                    packEnd = true;
                }
            } else if (Character.isDigit(input.charAt(i))) {
                entityID.append(input.charAt(i));
            }
            ++i;
        }
        return new String[]{packID.toString(), entityID.toString()};
    }

    public static String[] getPackEntityID(String input) {
        String[] result = new String[2];
        StringBuilder packID = new StringBuilder();
        StringBuilder entityID = new StringBuilder();
        boolean packEnd = false;
        boolean findDigit = false;
        int i = 0;
        while (i < input.length()) {
            if (!packEnd) {
                if (Character.toString(input.charAt(i)).matches("[0-9a-z]")) {
                    packID.append(input.charAt(i));
                } else {
                    packEnd = true;
                    findDigit = true;
                }
            } else if (findDigit) {
                if (Character.isDigit(input.charAt(i))) {
                    entityID.append(input.charAt(i));
                    findDigit = false;
                }
            } else if (Character.isDigit(input.charAt(i))) {
                entityID.append(input.charAt(i));
            } else {
                if (input.charAt(i) != 'r') break;
                entityID.append(input.charAt(i));
                break;
            }
            ++i;
        }
        result[0] = packID.toString();
        result[1] = entityID.toString();
        return result;
    }

    public static long parseLongN(String str) {
        long ans;
        try {
            ans = CommonStatic.parseLongsN(str)[0];
        }
        catch (Exception exception) {
            ans = -1L;
        }
        return ans;
    }

    public static long[] parseLongsN(String str) {
        ArrayList<String> lstr = new ArrayList<String>();
        int t = -1;
        int i = 0;
        while (i < str.length()) {
            if (t == -1) {
                if (Character.isDigit(str.charAt(i)) || str.charAt(i) == '-' || str.charAt(i) == '+') {
                    t = i;
                }
            } else if (!Character.isDigit(str.charAt(i))) {
                lstr.add(str.substring(t, i));
                t = -1;
            }
            ++i;
        }
        if (t != -1) {
            lstr.add(str.substring(t));
        }
        int ind = 0;
        while (ind < lstr.size()) {
            if (Character.isDigit(((String)lstr.get(ind)).charAt(0)) || ((String)lstr.get(ind)).length() > 1) {
                ++ind;
                continue;
            }
            lstr.remove(ind);
        }
        long[] ans = new long[lstr.size()];
        int i2 = 0;
        while (i2 < lstr.size()) {
            ans[i2] = Long.parseLong((String)lstr.get(i2));
            ++i2;
        }
        return ans;
    }

    public static void setSE(int ind) {
        def.setSE(ind);
    }

    public static void setSE(Identifier<Music> mus) {
        def.setSE(mus);
    }

    public static void setBGM(Identifier<Music> music) {
        def.setBGM(music);
    }

    public static String toArrayFormat(int ... data) {
        StringBuilder res = new StringBuilder("{");
        int i = 0;
        while (i < data.length) {
            if (i == data.length - 1) {
                res.append(data[i]).append("}");
            } else {
                res.append(data[i]).append(", ");
            }
            ++i;
        }
        return res.toString();
    }

    public static float dataEnemyMinPos(MaModel model) {
        int x = (model.confs[0][2] - model.parts[0][6]) * model.parts[0][8] / model.ints[0];
        return 2.5f * (float)x;
    }

    public static float customEnemyMinPos(MaModel model) {
        int x = (model.confs[0][2] - model.parts[0][6]) * model.parts[0][8] / model.ints[0];
        return 2.5f * (float)x;
    }

    public static int dataFormMinPos(MaModel model) {
        int x = (model.confs[1][2] - model.parts[0][6]) * model.parts[0][8] / model.ints[0];
        return 5 * x;
    }

    public static int customFormMinPos(MaModel model) {
        int x = -model.parts[0][6] * model.parts[0][8] / model.ints[0];
        return 5 * x;
    }

    public static float bossSpawnPoint(int x, int s) {
        int v = 3200 + x * s / 10 - s * 1180 / 100 + s * 127 / 10;
        return (float)v / 4.0f;
    }

    public static class BCAuxAssets {
        public VImg[] slot = new VImg[3];
        public VImg[][] ico = new VImg[2][];
        public VImg[][] num = new VImg[9][11];
        public VImg[][] battle = new VImg[3][];
        public VImg[][] icon = new VImg[5][];
        public VImg[] timer = new VImg[11];
        public VImg[] feverPoints = null;
        public VImg[] feverGauge = null;
        public VImg emptyEdi = null;
        public Map<Integer, VImg> gatyaitem = new HashMap<Integer, VImg>();
        public VImg XP;
        public VImg[][] moneySign = new VImg[4][4];
        public VImg[] spiritSummon = new VImg[4];
        public VImg dummyTrait;
        public final List<ImgCut> iclist = new ArrayList<ImgCut>();
        public final Map<Integer, Map<Integer, List<Integer>>> ORB = new TreeMap<Integer, Map<Integer, List<Integer>>>();
        public final Map<Integer, Integer> DATA = new HashMap<Integer, Integer>();
        public FakeImage[][] TYPES = new FakeImage[2][];
        public FakeImage[][] TRAITS = new FakeImage[2][];
        public FakeImage[][] GRADES = new FakeImage[2][];
        public final VImg[][] main = new VImg[3][8];
        public final NyCastle[] atks = new NyCastle[8];
        public final EffAnim.EffAnimStore effas = new EffAnim.EffAnimStore();
        public final int[][] values = new int[29][6];
        public int[][] filter;
        public final VImg[] rarity = new VImg[6];
        public final VImg[] maxcat = new VImg[12];
        public ImgCut unicut;
        public ImgCut udicut;
        public final int[][] randRep = new int[5][];
        public UnitLevel defLv;
        public final Map<Integer, BackgroundEffect> bgEffects = new HashMap<Integer, BackgroundEffect>();

        public boolean hasFeverHud() {
            return this.feverPoints != null && this.feverGauge != null;
        }
    }

    public static interface BattleConst {
        public static final float ratio = 0.32f;
    }

    @JsonClass(noTag=JsonClass.NoTag.LOAD)
    public static class Config {
        @JsonField(generic={String.class})
        public ArrayList<String> receivedAnnouncements = new ArrayList();
        @JsonField(generic={String.class, String.class})
        public HashMap<String, String> localLangMap = new HashMap();
        @JsonField(generic={Integer.class, String.class})
        public HashMap<Integer, String> localMusicMap = new HashMap();
        public int deadOpa = 10;
        public int fullOpa = 90;
        public int[] ints = new int[]{1, 1, 1, 2};
        public boolean ref = true;
        /** R166: show the "Time cost" overlay in animation/model/ViewBox previews (debug, off by default). */
        public boolean animTimeCost = false;
        public boolean battle = false;
        public boolean icon = false;
        public boolean twoRow = true;
        public boolean plus = false;
        public int levelLimit = 0;
        public Lang.Locale lang = Lang.Locale.EN;
        public String backupFile;
        public String backupPath;
        public int maxBackup = 5;
        public int prefLevel = 50;
        public boolean drawBGEffect = true;
        public boolean buttonDelay = true;
        public int viewerColor = -1;
        public boolean exContinuation = false;
        public boolean realEx = false;
        public boolean stageName = true;
        public boolean shake = true;
        public boolean updateOldMusic = true;
        public boolean realLevel = false;
        public boolean performanceModeAnimation = false;
        public boolean performanceModeBattle = false;

        public boolean onionPrevFrame = true;
        public boolean onionNextFrame = true;
        public float onionPrevAlpha = 0.38f;
        public float onionNextAlpha = 0.50f;
        public int onionPrevCount = 1;
        public int onionNextCount = 1;
        public boolean onionKeyframes = false;
        public boolean onionRefMark = true;
        public int animPlaySpeed = 2;

    public int animIconBgColor = 0xFFFFFF;
        public boolean animDragWrap = false;
        /** R182: right-drag on a fractional frame snaps to the next integer frame (default previous). */
        public boolean animDragSnapNext = false;
        public boolean animBackspaceDeleteRow = false;
        public boolean vanillaAnimSystem = false;

        public boolean yunaWorkshopEdition = true;

        public boolean packForceHigherVersion = false;
    }

    public static interface EditLink {
        public void review();
    }

    public static interface FakeKey {
        public boolean pressed(int var1, int var2);

        public void remove(int var1, int var2);
    }

    public static interface Itf {
        public void save(boolean var1, boolean var2);

        public long getMusicLength(Music var1);

        @Deprecated
        public File route(String var1);

        public void setSE(int var1);

        public void setSE(Identifier<Music> var1);

        public void setBGM(Identifier<Music> var1);
    }

    public static class Lang {
        @Admin.StaticPermitted
        public static final Locale[][] pref = new Locale[][]{{Locale.EN, Locale.FR, Locale.IT, Locale.ES, Locale.DE, Locale.RU, Locale.JP, Locale.ZH, Locale.KR}, {Locale.ZH, Locale.JP, Locale.EN, Locale.KR}, {Locale.KR, Locale.JP, Locale.EN, Locale.ZH}, {Locale.JP, Locale.EN, Locale.ZH, Locale.KR}, {Locale.RU, Locale.EN, Locale.JP, Locale.ZH, Locale.KR}, {Locale.DE, Locale.EN, Locale.JP, Locale.ZH, Locale.KR}, {Locale.FR, Locale.EN, Locale.JP, Locale.ZH, Locale.KR}, {Locale.ES, Locale.EN, Locale.JP, Locale.ZH, Locale.KR}, {Locale.IT, Locale.EN, Locale.JP, Locale.ZH, Locale.KR}, {Locale.TH, Locale.EN, Locale.JP, Locale.ZH, Locale.KR}};
        @Admin.StaticPermitted
        public static final Locale[] supportedLanguage = new Locale[]{Locale.EN, Locale.ZH, Locale.JP, Locale.KR, Locale.DE, Locale.FR, Locale.ES, Locale.IT, Locale.TH};

        public static enum Locale {
            EN("en"),
            ZH("zh"),
            KR("kr"),
            JP("jp"),
            RU("ru"),
            DE("de"),
            FR("fr"),
            ES("es"),
            IT("it"),
            TH("th");

            public final String code;

            private Locale(String localeCode) {
                this.code = localeCode;
            }

            public String toString() {
                return this.code;
            }
        }
    }

    public static enum LayerType {
        ORIG,
        SET,
        RELATIVE;

        public String toString() {
            return this.name();
        }
    }
}
