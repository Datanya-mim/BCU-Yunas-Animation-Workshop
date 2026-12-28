/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  javax.annotation.Nullable
 */
package common.util.anim;

import common.io.InStream;
import common.io.OutStream;
import common.system.files.FileData;
import common.system.files.VFile;
import common.util.BattleStatic;
import common.util.Data;
import common.util.anim.EAnimD;
import common.util.anim.Part;
import java.io.PrintStream;
import java.util.Queue;
import javax.annotation.Nullable;

public class MaAnim
extends Data
implements BattleStatic {
    public int n;
    public Part[] parts;
    public int max = 1;
    public int len = 1;

    public static MaAnim newIns(FileData f, boolean isOld) {
        if (f == null) {
            return new MaAnim();
        }
        try {
            return new MaAnim(f.readLine(), isOld);
        }
        catch (Exception e) {
            e.printStackTrace();
            return new MaAnim();
        }
    }

    public static MaAnim newIns(String str) {
        Queue<String> qs = VFile.readLine(str);
        /* 0-5-8-13: interference_up animation assets are absent upstream; reuse the Up effect. */
        if (qs == null && str != null && str.contains("interference_up/skill00interference_up"))
            qs = VFile.readLine(str.replace("interference_up/skill00interference_up", "up/skill_up"));
        return new MaAnim(qs, false);
    }

    public MaAnim() {
        this.n = 0;
        this.parts = new Part[0];
    }

    public MaAnim(@Nullable Queue<String> qs, boolean isOld) {
        int count = 0;
        if (qs != null) {
            qs.poll();
            qs.poll();
            String cnt = qs.poll();
            try {
                count = cnt == null ? 0 : Integer.parseInt(cnt.trim());
            }
            catch (NumberFormatException e) {
                count = 0;
            }
            if (count < 0) {
                count = 0;
            }
        }
        this.n = count;
        this.parts = new Part[count];
        int i = 0;
        while (i < count) {
            try {
                this.parts[i] = new Part(qs, isOld);
            }
            catch (Throwable e) {
                e.printStackTrace();
                this.n = i;
                this.parts = java.util.Arrays.copyOf(this.parts, i);
                break;
            }
            if (this.parts[i] == null) {
                this.n = i;
                this.parts = java.util.Arrays.copyOf(this.parts, i);
                break;
            }
            ++i;
        }
        this.validate();
    }

    private MaAnim(MaAnim ma) {
        this.n = ma.n;
        this.parts = new Part[this.n];
        int i = 0;
        while (i < this.n) {
            this.parts[i] = ma.parts[i].clone();
            ++i;
        }
        this.validate();
    }

    public MaAnim clone() {
        return new MaAnim(this);
    }

    public void revert() {
        Part[] partArray = this.parts;
        int n = this.parts.length;
        int n2 = 0;
        while (n2 < n) {
            Part p = partArray[n2];
            if (p.ints[1] == 11) {
                int[][] nArray = p.moves;
                int n3 = p.moves.length;
                int n4 = 0;
                while (n4 < n3) {
                    int[] move = nArray[n4];
                    move[1] = move[1] * -1;
                    ++n4;
                }
            }
            ++n2;
        }
    }

    public void validate() {
        int i = 0;
        while (i < this.parts.length) {
            if (this.parts[i].ints[1] == 2) {
                int j = 0;
                while (j < this.parts[i].moves.length) {
                    if (this.parts[i].moves[j][1] < 0) {
                        this.parts[i].moves[j][1] = 0;
                    }
                    ++j;
                }
            }
            ++i;
        }
        this.max = 1;
        i = 0;
        while (i < this.n) {
            if (this.parts[i].getMax() > this.max) {
                this.max = this.parts[i].getMax();
            }
            ++i;
        }
        this.len = 1;
        i = 0;
        while (i < this.n) {
            this.len = Math.max(this.len, this.parts[i].getMax());
            ++i;
        }
    }

    public void write(PrintStream ps) {
        ps.println("[maanim]");
        ps.println("1");
        ps.println(this.parts.length);
        Part[] partArray = this.parts;
        int n = this.parts.length;
        int n2 = 0;
        while (n2 < n) {
            Part p = partArray[n2];
            p.write(ps);
            ++n2;
        }
    }

    protected void restore(InStream is) {
        this.n = is.nextInt();
        this.parts = new Part[this.n];
        int i = 0;
        while (i < this.n) {
            this.parts[i] = new Part();
            this.parts[i].restore(is);
            ++i;
        }
        this.validate();
    }

    protected void update(float f, EAnimD<?> eAnim, boolean rotate) {
        if (rotate) {
            f %= (float)(this.max + 1);
        }
        if (f == 0.0f) {
            EPart[] ents = eAnim.ent;
            int k = 0;
            while (k < ents.length) {
                ents[k].setValue();
                ++k;
            }
        }
        int i = 0;
        while (i < this.n) {
            Part p = this.parts[i];
            int loop = p.ints[2];
            int smax = p.max;
            int fir = p.fir;
            int lmax = smax - fir;
            boolean prot = rotate || loop == -1;
            float frame;
            if (prot) {
                int mf = loop == -1 ? smax : this.max + 1;
                frame = mf == 0 ? 0.0f : (f + (float)p.off) % (float)mf;
            } else {
                frame = f + (float)p.off;
            }
            boolean skip = false;
            if (loop > 0 && lmax != 0) {
                if (frame > (float)(fir + loop * lmax)) {
                    p.ensureLast(eAnim.ent);
                    skip = true;
                } else if (frame > (float)fir) {
                    frame = frame < (float)(fir + loop * lmax) ? (float)fir + (frame - (float)fir) % (float)lmax : (float)smax;
                }
            }
            if (!skip) {
                p.update(frame, eAnim.ent);
            }
            ++i;
        }
        eAnim.sort();
    }

    protected void write(OutStream os) {
        os.writeInt(this.n);
        Part[] partArray = this.parts;
        int n = this.parts.length;
        int n2 = 0;
        while (n2 < n) {
            Part p = partArray[n2];
            p.write(os);
            ++n2;
        }
    }
}
