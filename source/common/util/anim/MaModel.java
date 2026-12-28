
package common.util.anim;

import common.io.InStream;
import common.io.OutStream;
import common.system.files.FileData;
import common.system.files.VFile;
import common.util.BattleStatic;
import common.util.Data;
import common.util.anim.AnimD;
import common.util.anim.EAnimI;
import common.util.anim.EPart;
import common.util.anim.MaAnim;
import common.util.anim.Part;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;

public class MaModel
extends Data
implements Cloneable,
BattleStatic {
    public int n;
    public int m;
    public int[] ints = new int[3];
    public int[][] confs;
    public int[][] parts;
    public String[] strs0;
    public String[] strs1;
    public Map<int[], Integer> status = new HashMap<int[], Integer>();

    public static MaModel newIns(FileData f) {
        if (f == null) {
            return new MaModel();
        }
        try {
            return new MaModel(f.readLine());
        }
        catch (Exception e) {
            e.printStackTrace();
            return new MaModel();
        }
    }

    public static MaModel newIns(String path) {
        Queue<String> qs = VFile.readLine(path);
        /*
         * BCU 0-5-8-13 adds the INTERFERENCE effect (interference_up), but the upstream
         * 0-5-8-13 release did not ship its .mamodel/.maanim files. Reuse the existing
         * Up effect on older asset packs instead of failing on a missing model.
         */
        if (qs == null && path != null && path.contains("interference_up/skill00interference_up"))
            qs = VFile.readLine(path.replace("interference_up/skill00interference_up", "up/skill_up"));
        return new MaModel(qs);
    }

    public MaModel() {
        this.n = 1;
        this.m = 1;
        int[][] nArrayArray = new int[1][];
        int[] nArray = new int[14];
        nArray[0] = -1;
        nArray[1] = -1;
        nArray[8] = 1000;
        nArray[9] = 1000;
        nArray[11] = 1000;
        nArrayArray[0] = nArray;
        this.parts = nArrayArray;
        this.ints = new int[]{1000, 3600, 1000};
        this.confs = new int[][]{new int[6], new int[6]};
        this.strs0 = new String[]{"default"};
        this.strs1 = new String[]{"default"};
    }

    protected MaModel(Queue<String> qs) {
        this();
        if (qs == null) {
            return;
        }
        qs.poll();
        qs.poll();
        String cnt = qs.poll();
        if (cnt == null) {
            return;
        }
        Integer nv = MaModel.toInt(cnt.trim());
        if (nv == null || nv <= 0) {
            this.n = 0;
            this.parts = new int[0][14];
            this.strs0 = new String[0];
            return;
        }
        int n = nv;
        int[][] parts = new int[n][14];
        String[] strs0 = new String[n];
        int got = 0;
        while (got < n) {
            String line = qs.poll();
            if (line == null) {
                break;
            }
            String[] ss = line.trim().split(",");
            int idx = 0;
            while (idx < ss.length && idx < 13) {
                Integer v = MaModel.toInt(ss[idx]);
                if (v == null) {
                    break;
                }
                parts[got][idx] = v;
                ++idx;
            }
            strs0[got] = MaModel.readName(ss, Math.min(idx, 13));
            ++got;
        }
        if (got != n) {
            int[][] cp = new int[got][];
            String[] cs = new String[got];
            System.arraycopy(parts, 0, cp, 0, got);
            System.arraycopy(strs0, 0, cs, 0, got);
            parts = cp;
            strs0 = cs;
        }
        this.n = got;
        this.parts = parts;
        this.strs0 = strs0;
        String intsLine = qs.poll();
        if (intsLine != null) {
            String[] ss = intsLine.trim().split(",");
            int i = 0;
            while (i < 3 && i < ss.length) {
                Integer v = MaModel.toInt(ss[i]);
                if (v == null) {
                    break;
                }
                this.ints[i] = v;
                ++i;
            }
        }
        String mLine = qs.poll();
        if (mLine == null) {
            return;
        }
        Integer mv = MaModel.toInt(mLine.trim());
        if (mv == null) {
            return;
        }
        if (mv == 0) {
            this.m = 0;
            this.confs = new int[0][6];
            this.strs1 = new String[0];
            return;
        }
        int m = mv;
        int[][] confs = new int[m][6];
        String[] strs1 = new String[m];
        int gotm = 0;
        while (gotm < m) {
            String line = qs.poll();
            if (line == null) {
                break;
            }
            String[] ss = line.trim().split(",");
            int idx = 0;
            while (idx < ss.length && idx < 6) {
                Integer v = MaModel.toInt(ss[idx]);
                if (v == null) {
                    break;
                }
                confs[gotm][idx] = v;
                ++idx;
            }
            strs1[gotm] = ss.length > 6 ? MaModel.restrict(ss[6].trim()) : "";
            ++gotm;
        }
        if (gotm != m) {
            int[][] cp = new int[gotm][];
            String[] cs = new String[gotm];
            System.arraycopy(confs, 0, cp, 0, gotm);
            System.arraycopy(strs1, 0, cs, 0, gotm);
            confs = cp;
            strs1 = cs;
        }
        this.m = gotm;
        this.confs = confs;
        this.strs1 = strs1;
        if (gotm == 0) {
            this.m = 1;
            this.confs = new int[][]{new int[6], new int[6]};
            this.strs1 = new String[]{"default"};
        }
    }

    private static Integer toInt(String s) {
        if (s == null) {
            return null;
        }
        s = s.trim();
        if (s.isEmpty()) {
            return null;
        }
        int i = 0;
        if (s.charAt(0) == '-' || s.charAt(0) == '+') {
            i = 1;
        }
        if (i >= s.length()) {
            return null;
        }
        for (int j = i; j < s.length(); ++j) {
            char ch = s.charAt(j);
            if (ch < '0' || ch > '9') {
                return null;
            }
        }
        try {
            return Integer.parseInt(s);
        }
        catch (Exception e) {
            return null;
        }
    }

    private static String readName(String[] ss, int from) {
        if (ss == null || from >= ss.length) {
            return "";
        }
        int start = from;
        int lastNum = -1;
        boolean hasName = false;
        int j = from;
        while (j < ss.length) {
            if (MaModel.toInt(ss[j]) != null) {
                lastNum = j;
            } else {
                hasName = true;
            }
            ++j;
        }
        if (hasName && lastNum >= 0) {
            start = lastNum + 1;
        }
        StringBuilder sb = new StringBuilder();
        j = start;
        while (j < ss.length) {
            if (j > start) {
                sb.append(',');
            }
            sb.append(ss[j]);
            ++j;
        }
        return MaModel.restrict(sb.toString().trim());
    }

    private MaModel(MaModel mm) {
        this.n = mm.n;
        this.m = mm.m;
        this.ints = (int[])mm.ints.clone();
        this.parts = new int[this.n][];
        this.confs = new int[this.m][];
        int i = 0;
        while (i < this.n) {
            this.parts[i] = (int[])mm.parts[i].clone();
            ++i;
        }
        i = 0;
        while (i < this.m) {
            this.confs[i] = (int[])mm.confs[i].clone();
            ++i;
        }
        this.strs0 = (String[])mm.strs0.clone();
        this.strs1 = (String[])mm.strs1.clone();
    }

    public void check(AnimD<?, ?> anim) {
        int ics = anim.imgcut.n;
        int[][] nArray = this.parts;
        int n = this.parts.length;
        int n2 = 0;
        while (n2 < n) {
            int[] p = nArray[n2];
            if (p[2] >= ics) {
                p[2] = 0;
            }
            if (p[0] > this.n) {
                p[0] = 0;
            }
            ++n2;
        }
        int[] temp = new int[this.parts.length];
        int i = 0;
        while (i < this.parts.length) {
            this.check(temp, i);
            ++i;
        }
        i = 0;
        while (i < this.parts.length) {
            if (temp[i] == 2) {
                this.parts[i][0] = -1;
            }
            ++i;
        }
    }

    public void clearAnim(boolean[] bs, MaAnim[] as) {
        MaAnim[] maAnimArray = as;
        int n = as.length;
        int n2 = 0;
        while (n2 < n) {
            MaAnim ma = maAnimArray[n2];
            ArrayList<Part> lp = new ArrayList<Part>();
            Part[] partArray = ma.parts;
            int n3 = ma.parts.length;
            int n4 = 0;
            while (n4 < n3) {
                Part p = partArray[n4];
                if (!bs[p.ints[0]]) {
                    lp.add(p);
                }
                ++n4;
            }
            ma.parts = lp.toArray(new Part[0]);
            ma.n = ma.parts.length;
            ++n2;
        }
    }

    public MaModel clone() {
        return new MaModel(this);
    }

    public int getChild(boolean[] bs) {
        int total = 0;
        int count = 1;
        while (count > 0) {
            count = 0;
            int i = 0;
            while (i < this.n) {
                if (!bs[i] && this.parts[i][0] >= 0 && bs[this.parts[i][0]]) {
                    ++count;
                    ++total;
                    bs[i] = true;
                }
                ++i;
            }
        }
        return total;
    }

    public void reorder(int[] move) {
        int[][] data = this.parts;
        String[] name = this.strs0;
        this.parts = new int[move.length][];
        this.strs0 = new String[move.length];
        int i = 0;
        while (i < this.n) {
            if (move[i] < 0 || move[i] >= data.length) {
                int[] nArray = new int[14];
                nArray[1] = -1;
                nArray[8] = 1000;
                nArray[9] = 1000;
                nArray[11] = 1000;
                this.parts[i] = nArray;
                this.strs0[i] = "new part";
            } else {
                this.parts[i] = data[move[i]];
                this.strs0[i] = name[move[i]];
            }
            ++i;
        }
    }

    public void revert() {
        int[] nArray = this.parts[0];
        nArray[8] = nArray[8] * -1;
        int[][] nArray2 = this.parts;
        int n = this.parts.length;
        int n2 = 0;
        while (n2 < n) {
            int[] sets = nArray2[n2];
            sets[10] = sets[10] * -1;
            ++n2;
        }
    }

    public void write(PrintStream ps) {
        int j;
        ps.println("[mamodel]");
        ps.println(3);
        ps.println(this.n);
        int i = 0;
        while (i < this.n) {
            j = 0;
            while (j < 13) {
                ps.print(String.valueOf(this.parts[i][j]) + ",");
                ++j;
            }
            ps.println(this.strs0[i]);
            ++i;
        }
        ps.println(String.valueOf(this.ints[0]) + "," + this.ints[1] + "," + this.ints[2]);
        ps.println(this.m);
        i = 0;
        while (i < this.m) {
            j = 0;
            while (j < 6) {
                ps.print(String.valueOf(j < this.confs[i].length ? this.confs[i][j] : 0) + ",");
                ++j;
            }
            ps.println(this.strs1[i] == null ? "" : this.strs1[i]);
            ++i;
        }
    }

    protected EPart[] arrange(EAnimI e) {
        EPart[] ents = new EPart[this.n];
        int i = 0;
        while (i < this.n) {
            ents[i] = new EPart(this, e.anim(), this.parts[i], this.strs0[i], i, ents);
            ++i;
        }
        return ents;
    }

    protected void restore(InStream is) {
        this.n = is.nextInt();
        this.m = is.nextInt();
        this.ints = is.nextIntsB();
        this.parts = is.nextIntsBB();
        this.confs = is.nextIntsBB();
        this.strs0 = new String[this.n];
        int i = 0;
        while (i < this.n) {
            this.strs0[i] = is.nextString();
            ++i;
        }
        this.strs1 = new String[this.m];
        i = 0;
        while (i < this.m) {
            this.strs1[i] = is.nextString();
            ++i;
        }
    }

    protected void write(OutStream os) {
        String str;
        os.writeInt(this.n);
        os.writeInt(this.m);
        os.writeIntB(this.ints);
        os.writeIntBB(this.parts);
        os.writeIntBB(this.confs);
        String[] stringArray = this.strs0;
        int n = this.strs0.length;
        int n2 = 0;
        while (n2 < n) {
            str = stringArray[n2];
            os.writeString(str);
            ++n2;
        }
        stringArray = this.strs1;
        n = this.strs1.length;
        n2 = 0;
        while (n2 < n) {
            str = stringArray[n2];
            os.writeString(str);
            ++n2;
        }
    }

    private int check(int[] temp, int p) {
        if (temp[p] > 0) {
            return temp[p];
        }
        if (this.parts[p][0] == -1) {
            temp[p] = 1;
            return 1;
        }
        temp[p] = 2;
        if (this.parts[p][0] >= this.parts.length) {
            this.parts[p][0] = 0;
        }
        temp[p] = this.check(temp, this.parts[p][0]);
        return temp[p];
    }
}
