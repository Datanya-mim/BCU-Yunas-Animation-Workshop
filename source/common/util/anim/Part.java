package common.util.anim;

import common.io.InStream;
import common.io.OutStream;
import common.util.Data;
import common.util.anim.AnimD;
import common.util.anim.EPart;
import java.io.PrintStream;
import java.util.Queue;

public class Part
extends Data
implements Cloneable,
Comparable<Part> {
    public int[] ints = new int[5];
    public String name;
    public int n;
    public int max;
    public int off;
    public int fir;
    public float frame;
    public float vd;
    public int[][] moves;

    public Part() {
        this(0, 5);
    }

    public Part(int id, int modif) {
        int[] nArray = new int[5];
        nArray[0] = id;
        nArray[1] = modif;
        nArray[2] = -1;
        this.ints = nArray;
        this.name = "";
        this.n = 0;
        this.moves = new int[0][];
    }

    protected Part(Queue<String> qs, boolean isOld) {
        this.ints = new int[5];
        this.ints[2] = -1;
        this.name = "";
        this.moves = new int[0][];
        this.n = 0;
        if (qs == null) {
            return;
        }
        String line = qs.poll();
        if (line != null) {
            String[] ss = line.trim().split(",");
            int i = 0;
            int idx = 0;
            while (i < ss.length && idx < 5) {
                Integer v = Part.toInt(ss[i]);
                if (v == null) {
                    break;
                }
                this.ints[idx] = isOld && idx == 1 && v == 8 ? 53 : v;
                ++idx;
                ++i;
            }
            if (i < ss.length) {
                int start = i;
                int lastNum = -1;
                boolean hasName = false;
                for (int j = i; j < ss.length; ++j) {
                    if (Part.toInt(ss[j]) != null) {
                        lastNum = j;
                    } else {
                        hasName = true;
                    }
                }
                if (hasName && lastNum >= 0) {
                    start = lastNum + 1;
                }
                StringBuilder sb = new StringBuilder();
                for (int j = start; j < ss.length; ++j) {
                    if (j > start) {
                        sb.append(',');
                    }
                    sb.append(ss[j]);
                }
                this.name = Part.restrict(sb.toString().trim());
            }
        }
        int cnt = 0;
        String cntLine = qs.poll();
        if (cntLine != null) {
            Integer v = Part.toInt(cntLine.trim());
            if (v != null && v > 0) {
                cnt = v;
            }
        }
        int[][] mv = new int[cnt][4];
        int got = 0;
        while (got < cnt) {
            String mvLine = qs.poll();
            if (mvLine == null) {
                break;
            }
            String[] ss = mvLine.trim().split(",");
            int idx = 0;
            for (int j = 0; j < ss.length && idx < 4; ++j) {
                Integer v = Part.toInt(ss[j]);
                if (v == null) {
                    break;
                }
                mv[got][idx] = v;
                ++idx;
            }
            ++got;
        }
        if (got != cnt) {
            int[][] cut = new int[got][];
            System.arraycopy(mv, 0, cut, 0, got);
            mv = cut;
        }
        this.moves = mv;
        this.n = mv.length;
        this.validate();
    }

    private Part(Part p) {
        this.ints = (int[])p.ints.clone();
        this.name = p.name;
        this.n = p.n;
        this.moves = new int[this.n][];
        int i = 0;
        while (i < this.n) {
            this.moves[i] = (int[])p.moves[i].clone();
            ++i;
        }
        this.off = p.off;
        this.validate();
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

    public void check(AnimD<?, ?> anim) {
        int mms = anim.mamodel.n;
        int ics = anim.imgcut.n;
        if (this.ints[0] >= mms) {
            this.ints[0] = 0;
        }
        if (this.ints[0] < 0) {
            this.ints[0] = 0;
        }
        if (this.ints[1] == 2) {
            int[][] nArray = this.moves;
            int n = this.moves.length;
            int n2 = 0;
            while (n2 < n) {
                int[] move = nArray[n2];
                if (move[1] >= ics || move[1] < 0) {
                    move[1] = 0;
                }
                ++n2;
            }
        }
    }

    public Part clone() {
        return new Part(this);
    }

    @Override
    public int compareTo(Part o) {
        return Integer.compare(this.ints[0], o.ints[0]);
    }

    public void validate() {
        int doff = 0;
        if (this.n != 0 && (this.moves[0][0] - this.off < 0 || this.ints[2] != 1)) {
            doff -= this.moves[0][0];
        }
        int i = 0;
        while (i < this.n) {
            int[] nArray = this.moves[i];
            nArray[0] = nArray[0] + doff;
            ++i;
        }
        this.off += doff;
        this.fir = this.moves.length == 0 ? 0 : this.moves[0][0];
        this.max = this.n > 0 ? this.moves[this.n - 1][0] : 0;
    }

    protected void ensureLast(EPart[] es) {
        if (this.n == 0) {
            return;
        }
        this.frame = this.moves[this.n - 1][0];
        this.vd = this.moves[this.n - 1][1];
        es[this.ints[0]].alter(this.ints[1], this.vd);
    }

    protected int getMax() {
        if (this.ints[2] != -1) {
            return this.ints[2] > 1 ? this.fir + (this.max - this.fir) * this.ints[2] - this.off : this.max - this.off;
        }
        return this.max - Math.min(this.off, 0);
    }

    protected void restore(InStream is) {
        this.n = is.nextInt();
        this.max = is.nextInt();
        this.off = is.nextInt();
        this.ints = is.nextIntsB();
        this.moves = is.nextIntsBB();
        this.name = is.nextString();
        this.validate();
    }

    protected void update(float f, EPart[] es) {
        this.frame = f;
        int i = 0;
        while (i < this.n) {
            if (this.frame == (float)this.moves[i][0]) {
                this.vd = this.moves[i][1];
                es[this.ints[0]].alter(this.ints[1], this.vd);
            } else if (i < this.n - 1 && this.frame > (float)this.moves[i][0] && this.frame < (float)this.moves[i + 1][0]) {
                if (this.ints[1] > 1) {
                    float ti;
                    int f0 = this.moves[i][0];
                    int v0 = this.moves[i][1];
                    int f1 = this.moves[i + 1][0];
                    int v1 = this.moves[i + 1][1];
                    float realFrame = this.frame;
                    if (f1 - f0 == 1) {
                        realFrame = (int)this.frame;
                    }
                    float raw = (realFrame - (float)f0) / (float)(f1 - f0);
                    int et = this.moves[i][2];
                    if (this.ints[1] == 13 || this.ints[1] == 14) {
                        ti = 0.0f;
                    } else if (et == 1) {
                        if (this.moves[i][3] == 0) {
                            ti = 0.0f;
                        } else {
                            ti = (float)(Math.floor((double)raw * (double)this.moves[i][3]) / (double)this.moves[i][3]);
                        }
                    } else if (et == 0) {
                        ti = raw;
                    } else if (et == 2) {
                        ti = raw;
                        float easePower = this.moves[i][3] != 0 ? (float)this.moves[i][3] : 1.0f;
                        float tiClamped = Math.min(1.0f, Math.max(0.0f, ti));
                        float easeFactor = easePower >= 0.0f ? (float)(1.0 - Math.sqrt(1.0 - Math.pow(tiClamped, easePower))) : (float)Math.sqrt(1.0 - Math.pow(1.0 - (double)tiClamped, -easePower));
                        if (!Float.isNaN(easeFactor)) {
                            ti = easeFactor;
                        }
                    } else {
                        if (et == 3) {
                            this.vd = this.ease3(i, realFrame);
                            es[this.ints[0]].alter(this.ints[1], this.vd);
                            break;
                        }
                        if (et == 4) {
                            ti = raw;
                            ti = this.moves[i][3] > 0 ? (float)(1.0 - Math.cos((double)ti * Math.PI / 2.0)) : (this.moves[i][3] < 0 ? (float)Math.sin((double)ti * Math.PI / 2.0) : (float)((1.0 - Math.cos((double)ti * Math.PI)) / 2.0));
                        } else {
                            ti = 1.0f;
                        }
                    }
                    this.vd = (this.ints[1] == 2 || this.ints[1] == 4 || this.ints[1] == 5) && v1 < v0 ? (float)((int)Math.ceil((float)(v1 - v0) * ti + (float)v0)) : (float)(v0 + (int)((float)(v1 - v0) * ti));
                    es[this.ints[0]].alter(this.ints[1], this.vd);
                    break;
                }
                if (this.ints[1] == 0) {
                    es[this.ints[0]].alter(this.ints[1], this.moves[i][1]);
                }
            }
            ++i;
        }
        if (this.n > 0 && this.frame > (float)this.moves[this.n - 1][0]) {
            this.ensureLast(es);
        }
    }

    protected void write(OutStream os) {
        os.writeInt(this.n);
        os.writeInt(this.max);
        os.writeInt(this.off);
        os.writeIntB(this.ints);
        os.writeIntBB(this.moves);
        os.writeString(this.name);
    }

    protected void write(PrintStream ps) {
        int i = 0;
        while (i < this.ints.length) {
            ps.print(String.valueOf(this.ints[i]) + ",");
            ++i;
        }
        ps.println(this.name);
        ps.println(this.moves.length);
        i = 0;
        while (i < this.moves.length) {
            int[] move = this.moves[i];
            ps.print(String.valueOf(move[0] - this.off) + ",");
            int j = 1;
            while (j < move.length) {
                ps.print(String.valueOf(move[j]) + ",");
                ++j;
            }
            ps.println();
            ++i;
        }
    }

    private int ease3(int i, float frame) {
        int low = i;
        int high = i;
        int j = i - 1;
        while (j >= 0) {
            if (this.moves[j][2] != 3) break;
            low = j--;
        }
        j = i + 1;
        while (j < this.moves.length) {
            if (this.moves[high = j++][2] != 3) break;
        }
        double sum = 0.0;
        int j2 = low;
        while (j2 <= high) {
            double val = this.moves[j2][1] * 4096;
            int k = low;
            while (k <= high) {
                if (j2 != k) {
                    val *= 1.0 * (double)(frame - (float)this.moves[k][0]) / (double)(this.moves[j2][0] - this.moves[k][0]);
                }
                ++k;
            }
            sum += val;
            ++j2;
        }
        return (int)(sum / 4096.0);
    }
}
