
package common.util.anim;

import common.CommonStatic;
import common.io.InStream;
import common.io.OutStream;
import common.io.json.JsonClass;
import common.pack.PackData;
import common.pack.Source;
import common.pack.UserProfile;
import common.system.VImg;
import common.system.fake.FakeImage;
import common.util.AnimGroup;
import common.util.Animable;
import common.util.anim.AnimCI;
import common.util.anim.AnimD;
import common.util.anim.AnimU;
import common.util.anim.ImgCut;
import common.util.anim.MaAnim;
import common.util.anim.MaModel;
import common.util.anim.Part;
import common.util.unit.Enemy;
import common.util.unit.Form;
import common.util.unit.Unit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.Stack;
import org.jetbrains.annotations.NotNull;

@JsonClass.JCGeneric(value={Source.ResourceLocation.class})
public class AnimCE
extends AnimCI {

    public static final int MAX_HISTORY = 80;
    private static final String REG_LOCAL_ANIM = "local_animation";
    private boolean saved = true;
    public CommonStatic.EditLink link;
    public Stack<History> history = new Stack();
    public Stack<History> redo = new Stack();
    @NotNull
    public String group = "";

    public static String getAvailable(String string, Source.BasePath base) {
        Source.ResourceLocation rl = new Source.ResourceLocation("_local", string, base);
        Source.Workspace.validate(rl);
        return rl.id;
    }

    public static Map<String, AnimCE> map() {
        return UserProfile.getRegister(REG_LOCAL_ANIM, AnimCE.class);
    }

    public AnimCE(Source.ResourceLocation resourceLocation) {
        super(new Source.SourceAnimLoader(resourceLocation, null));
        this.id = resourceLocation;
        this.history("initial");
    }

    public AnimCE(Source.ResourceLocation rl, AnimD<?, ?> ori) {
        super(new Source.SourceAnimLoader(rl, null));
        this.id = rl;
        this.copyFrom(ori);
        if (this.id.pack.equals("_local")) {
            AnimCE.map().put(this.id.id, this);
            AnimGroup.workspaceGroup.renewGroup();
        }
    }

    @Deprecated
    public AnimCE(Source.AnimLoader al) {
        super(al);
    }

    public void createNew() {
        this.loaded = true;
        this.partial = true;
        this.imgcut = new ImgCut();
        this.mamodel = new MaModel();
        this.anims = ((AnimCI.AnimCIKeeper)this.loader).getName().base.equals((Object)Source.BasePath.ANIM) ? new MaAnim[7] : new MaAnim[1];
        int i = 0;
        while (i < this.anims.length) {
            this.anims[i] = new MaAnim();
            ++i;
        }
        this.parts = this.imgcut.cut(this.getNum());
        this.saved = false;
        this.save();
        this.history("initial");
    }

    public int getExtraAtkCount() {
        this.partial();
        return this.id.base.equals((Object)Source.BasePath.ANIM) ? Math.max(0, this.anims.length - AnimU.TYPE7.length) : 0;
    }

    public boolean addAtkAnim() {
        if (!this.id.base.equals((Object)Source.BasePath.ANIM) || this.anims.length < AnimU.TYPE7.length)
            return false;
        if (this.getExtraAtkCount() >= 9)
            return false;
        this.anims = Arrays.copyOf(this.anims, this.anims.length + 1);
        this.anims[this.anims.length - 1] = new MaAnim();
        this.types = AnimU.getEntityTypes(this.getExtraAtkCount());
        this.unSave("add attack animation");
        return true;
    }

    public boolean removeAtkAnim(int ind) {
        if (ind < AnimU.TYPE7.length || ind >= AnimU.TYPE7.length + this.getExtraAtkCount())
            return false;
        MaAnim[] ans = new MaAnim[this.anims.length - 1];
        System.arraycopy(this.anims, 0, ans, 0, ind);
        System.arraycopy(this.anims, ind + 1, ans, ind, this.anims.length - ind - 1);
        this.anims = ans;
        this.types = AnimU.getEntityTypes(this.getExtraAtkCount());
        this.unSave("remove attack animation");
        return true;
    }

    public boolean deletable() {        for (PackData.UserPack p : UserProfile.getUserPacks()) {
            for (Enemy e : p.enemies.getList()) {
                if (e.anim != this) continue;
                return false;
            }
            for (Unit u : p.units.getList()) {
                Form[] formArray = u.forms;
                int n = u.forms.length;
                int n2 = 0;
                while (n2 < n) {
                    Form f = formArray[n2];
                    if (f.anim == this) {
                        return false;
                    }
                    ++n2;
                }
            }
        }
        return true;
    }

    public void delete() {
        AnimCE.map().remove(this.id.id);
        AnimGroup.workspaceGroup.renewGroup();
        new Source.SourceAnimSaver(this.id, this).delete(true);
    }

    public String getUndo() {
        return this.history.peek().name;
    }

    public void ICedited() {
        this.check();
        this.parts = this.imgcut.cut(this.getNum());
    }

    public boolean inPool() {
        return this.id.pack != null && this.id.pack.equals("_local");
    }

    public boolean isSaved() {
        return this.saved;
    }

    @Override
    public void load() {
        try {
            super.load();

            if (this.id != null && Source.BasePath.ANIM.equals(this.id.base) && this.anims != null)
                this.types = AnimU.getEntityTypes(Math.max(0, this.anims.length - AnimU.TYPE7.length));
            this.history("initial");
        }
        catch (Exception e) {
            e.printStackTrace();
            CommonStatic.def.save(false, true);
        }
        this.validate();
    }

    public void localize() {
        this.check();
        AnimCE.map().remove(this.id.id);
        Source.SourceAnimSaver saver = new Source.SourceAnimSaver(this.id, this);
        for (PackData.UserPack pack : UserProfile.getUserPacks()) {
            if (!pack.editable) continue;
            ArrayList<Animable> list = new ArrayList<Animable>();
            for (Enemy e : pack.enemies) {
                if (e.anim != this) continue;
                list.add(e);
            }
            for (Unit u : pack.units) {
                Form[] formArray = u.forms;
                int n = u.forms.length;
                int n2 = 0;
                while (n2 < n) {
                    Form f = formArray[n2];
                    if (f.anim == this) {
                        list.add(f);
                    }
                    ++n2;
                }
            }
            if (list.size() == 0) continue;
            Source.ResourceLocation rl = new Source.ResourceLocation(pack.getSID(), this.id.id, this.id.base);
            Source.Workspace.validate(rl);
            AnimCE tar = new AnimCE(rl, this);
            for (Animable a : list) {
                a.anim = tar;
            }
        }
        saver.delete(true);
        AnimGroup.workspaceGroup.renewGroup();
    }

    public void merge(AnimCE a, int x, int y) {
        ImgCut ic0 = this.imgcut;
        ImgCut ic1 = a.imgcut;
        int icn = ic0.n;
        ic0.n += ic1.n;
        ic0.cuts = (int[][])Arrays.copyOf(ic0.cuts, ic0.n);
        int i = 0;
        while (i < icn) {
            ic0.cuts[i] = (int[])ic0.cuts[i].clone();
            ++i;
        }
        ic0.strs = Arrays.copyOf(ic0.strs, ic0.n);
        i = 0;
        while (i < ic1.n) {
            int[] nArray = (int[])ic1.cuts[i].clone();
            ic0.cuts[i + icn] = nArray;
            int[] data = nArray;
            data[0] = data[0] + x;
            data[1] = data[1] + y;
            ic0.strs[i + icn] = ic1.strs[i];
            ++i;
        }
        MaModel mm0 = this.mamodel;
        MaModel mm1 = a.mamodel;
        int mmn = mm0.n;
        mm0.n += mm1.n;
        mm0.parts = (int[][])Arrays.copyOf(mm0.parts, mm0.n);
        int i2 = 0;
        while (i2 < mmn) {
            mm0.parts[i2] = (int[])mm0.parts[i2].clone();
            ++i2;
        }
        mm0.strs0 = Arrays.copyOf(mm0.strs0, mm0.n);
        int[] fir = mm0.parts[0];
        int i3 = 0;
        while (i3 < mm1.n) {
            mm0.parts[i3 + mmn] = (int[])mm1.parts[i3].clone();
            int[] data = mm0.parts[i3 + mmn];
            if (data[0] != -1) {
                data[0] = data[0] + mmn;
            } else {
                data[0] = 0;
                data[8] = data[8] * 1000 / fir[8];
                data[9] = data[9] * 1000 / fir[9];
                data[4] = data[6] * data[8] / 1000 - fir[6];
                data[5] = data[7] * data[9] / 1000 - fir[7];
            }
            data[2] = data[2] + icn;
            mm0.strs0[i3 + mmn] = mm1.strs0[i3];
            ++i3;
        }
        i3 = 0;
        while (i3 < 7) {
            MaAnim ma0 = this.anims[i3];
            MaAnim ma1 = a.anims[i3];
            int man = ma0.n;
            ma0.n += ma1.n;
            ma0.parts = Arrays.copyOf(ma0.parts, ma0.n);
            int j = 0;
            while (j < man) {
                ma0.parts[j] = ma0.parts[j].clone();
                ++j;
            }
            j = 0;
            while (j < ma1.n) {
                Part part = ma1.parts[j].clone();
                ma0.parts[j + man] = part;
                Part p = part;
                p.ints[0] = p.ints[0] + mmn;
                if (p.ints[1] == 2) {
                    int[][] nArray = p.moves;
                    int n = p.moves.length;
                    int n2 = 0;
                    while (n2 < n) {
                        int[] data = nArray[n2];
                        data[1] = data[1] + icn;
                        ++n2;
                    }
                }
                ++j;
            }
            ++i3;
        }
    }

    public void reloImg() {
        this.setNum(((AnimCI.AnimCIKeeper)this.loader).loader.getNum());
        this.ICedited();
    }

    public void renameTo(String str) {
        this.check();
        String oldId = this.id.id;
        Source.ResourceLocation oldLocation = new Source.ResourceLocation(this.id.pack, oldId, this.id.base);
        Source.ResourceLocation newLocation = new Source.ResourceLocation(this.id.pack, str, this.id.base);
        Source.Workspace.validate(newLocation);
        Source.SourceAnimSaver newSaver = new Source.SourceAnimSaver(newLocation, this);
        if (!newSaver.saveAllChecked()) {
            return;
        }
        Source.SourceAnimSaver oldSaver = new Source.SourceAnimSaver(oldLocation, this);
        oldSaver.delete(false);
        this.id.id = newLocation.id;
        if (this.id.pack.equals("_local")) {
            AnimCE.map().remove(oldId);
            AnimCE.map().put(this.id.id, this);
        }
        AnimGroup.workspaceGroup.renewGroup();
        this.reloImg();
        this.unSave("rename (not applicable for undo)");
    }

    public void resize(double d) {
        int[][] cuts = this.imgcut.cuts;
        int n = cuts.length;
        int n2 = 0;
        while (n2 < n) {
            int[] l = cuts[n2];
            int i = 0;
            while (i < l.length) {
                l[i] = (int)((double)l[i] * d);
                ++i;
            }
            ++n2;
        }
        int[] p0 = this.mamodel.parts[0];
        p0[8] = (int)((double)p0[8] / d);
        p0[9] = (int)((double)p0[9] / d);
        int[][] parts = this.mamodel.parts;
        n = parts.length;
        n2 = 0;
        while (n2 < n) {
            int[] l = parts[n2];
            l[4] = (int)((double)l[4] * d);
            l[5] = (int)((double)l[5] * d);
            l[6] = (int)((double)l[6] * d);
            l[7] = (int)((double)l[7] * d);
            ++n2;
        }
        MaAnim[] anims = this.anims;
        n = anims.length;
        n2 = 0;
        while (n2 < n) {
            MaAnim ma = anims[n2];
            Part[] partArray = ma.parts;
            int n4 = partArray.length;
            int n5 = 0;
            while (n5 < n4) {
                Part p = partArray[n5];
                if (p.ints[1] >= 4 && p.ints[1] <= 7) {
                    int[][] moves = p.moves;
                    int n6 = moves.length;
                    int n7 = 0;
                    while (n7 < n6) {
                        int[] x = moves[n7];
                        x[1] = (int)((double)x[1] * d);
                        ++n7;
                    }
                }
                ++n5;
            }
            ++n2;
        }
        this.unSave("resize");
    }

    public void restore() {
        this.undo();
    }

    public void restore(History hist) {
        InStream is = hist.data.translate();
        this.imgcut.restore(is);
        this.ICedited();
        this.mamodel.restore(is);
        int n = is.nextInt();
        this.anims = new MaAnim[n];
        int i = 0;
        while (i < n) {
            this.anims[i] = new MaAnim();
            this.anims[i].restore(is);
            ++i;
        }
        this.types = this.id.base.equals((Object)Source.BasePath.ANIM)
                ? AnimU.getEntityTypes(n - AnimU.TYPE7.length) : AnimU.SOUL;
        is = hist.mms.translate();
        n = is.nextInt();
        i = 0;
        while (i < n) {
            int ind = is.nextInt();
            int val = is.nextInt();
            if (ind >= 0 && ind < this.mamodel.n) {
                this.mamodel.status.put(this.mamodel.parts[ind], val);
            }
            ++i;
        }
        this.saved = false;
    }

    public void undo() {
        if (this.history.size() <= 1) {
            return;
        }
        this.redo.push(this.history.pop());
        this.restore(this.history.peek());
    }

    public void redo() {
        if (this.redo.isEmpty()) {
            return;
        }
        History hist = this.redo.pop();
        this.restore(hist);
        this.history.push(hist);
    }

    public String getRedo() {
        if (this.redo.isEmpty()) {
            return "nothing";
        }
        return this.redo.peek().name;
    }

    public boolean canRedo() {
        return !this.redo.isEmpty();
    }

    @Override
    public void revert() {
        super.revert();
        this.unSave("revert");
    }

    public void autosave() {
        if (this.loaded && !this.isSaved()) {
            new Source.SourceAnimSaver(new Source.ResourceLocation("_autosave", this.id.id, this.id.base == null ? Source.BasePath.ANIM : this.id.base), this).saveData();
        }
    }

    public void save() {
        if (!this.loaded || this.isSaved()) {
            return;
        }
        this.saved = true;

        common.util.anim.AnimBackup.snapshot(this.id);
        new Source.SourceAnimSaver(this.id, this).saveAll();
    }

    public void saveIcon() {
        new Source.SourceAnimSaver(this.id, this).saveIconDisplay();
    }

    public void saveImg() {
        new Source.SourceAnimSaver(this.id, this).saveSprite();
    }

    public void saveUni() {
        new Source.SourceAnimSaver(this.id, this).saveIconDeploy();
    }

    public void setEdi(VImg uni) {
        ((AnimCI.AnimCIKeeper)this.loader).setEdi(uni);
    }

    public void setNum(FakeImage fimg) {
        ((AnimCI.AnimCIKeeper)this.loader).setNum(fimg);
        if (this.loaded) {
            this.ICedited();
        }
    }

    public void setUni(VImg uni) {
        ((AnimCI.AnimCIKeeper)this.loader).setUni(uni);
    }

    public void unSave(String str) {
        this.saved = false;
        this.history(str);
        if (this.link != null) {
            this.link.review();
        }
    }

    public void updateStatus() {
        this.partial();
        OutStream mms = OutStream.getIns();
        mms.writeInt(this.mamodel.status.size());
        this.mamodel.status.forEach((d, s) -> {
            int ind = -1;
            int i = 0;
            while (i < this.mamodel.n) {
                if (this.mamodel.parts[i] == d) {
                    ind = i;
                }
                ++i;
            }
            mms.writeInt(ind);
            mms.writeInt((int)s);
        });
        mms.terminate();
        this.history.peek().mms = mms;
    }

    @Override
    public void partial() {
        super.partial();
        if (this.id != null && Source.BasePath.ANIM.equals(this.id.base) && this.anims != null)
            this.types = AnimU.getEntityTypes(Math.max(0, this.anims.length - AnimU.TYPE7.length));
        this.standardize();
    }

    private void copyFrom(AnimD<?, ?> ori) {
        this.loaded = true;
        this.partial = true;
        boolean isAnim = this.id.base.equals((Object)Source.BasePath.ANIM);
        this.imgcut = ori.imgcut.clone();
        this.mamodel = ori.mamodel.clone();
        if (this.mamodel.confs.length < 1) {
            this.mamodel.confs = new int[2][6];
        }
        if (isAnim) {
            int len = Math.max(7, Math.min(ori.anims.length, 16));
            this.anims = new MaAnim[len];
            int i = 0;
            while (i < len) {
                this.anims[i] = i < ori.anims.length ? ori.anims[i].clone() : new MaAnim();
                ++i;
            }
        } else {
            this.anims = new MaAnim[]{ori.anims.length > 0 ? ori.anims[0].clone() : new MaAnim()};
        }
        ((AnimCI.AnimCIKeeper)this.loader).setNum(ori.getNum().cloneImage());
        this.types = isAnim ? AnimU.getEntityTypes(this.anims.length - 7) : AnimU.SOUL;
        this.parts = this.imgcut.cut(ori.getNum());
        if (ori instanceof AnimU) {
            AnimU au = (AnimU)ori;
            this.setEdi(au.getEdi());
            this.setUni(au.getUni());
        }
        this.standardize();
        this.saved = false;
        this.save();
        this.history("initial");
    }

    private void history(String str) {
        this.partial();
        OutStream os = OutStream.getAnimIns();
        this.imgcut.write(os);
        this.mamodel.write(os);
        os.writeInt(this.anims.length);
        MaAnim[] maAnimArray = this.anims;
        int n = this.anims.length;
        int n2 = 0;
        while (n2 < n) {
            MaAnim ma = maAnimArray[n2];
            ma.write(os);
            ++n2;
        }
        os.terminate();
        History h = new History(str, os);
        this.history.push(h);
        while (this.history.size() > MAX_HISTORY) {
            try {
                this.history.remove(0);
            } catch (Throwable t) {
                break;
            }
        }
        this.redo.clear();
        this.updateStatus();
    }

    private void standardize() {
        if (this.mamodel.parts.length == 0 || this.mamodel.confs.length == 0) {
            return;
        }
        int[] dat = this.mamodel.parts[0];
        int[] con = this.mamodel.confs[0];
        dat[6] = dat[6] - con[2];
        dat[7] = dat[7] - con[3];
        con[3] = 0;
        con[2] = 0;
        int[] std = this.mamodel.ints;

        int stdX = std[0] == 0 ? 1000 : std[0];
        int stdY = std[1] == 0 ? 3600 : std[1];
        int stdZ = std[2] == 0 ? 1000 : std[2];
        int[][] parts = this.mamodel.parts;
        int n = parts.length;
        int n2 = 0;
        while (n2 < n) {
            int[] data = parts[n2];
            data[8] = data[8] * 1000 / stdX;
            data[9] = data[9] * 1000 / stdX;
            data[10] = data[10] * 3600 / stdY;
            data[11] = data[11] * 1000 / stdZ;
            ++n2;
        }
        MaAnim[] anims = this.anims;
        n = anims.length;
        n2 = 0;
        while (n2 < n) {
            MaAnim ma = anims[n2];
            Part[] partArray = ma.parts;
            int n3 = partArray.length;
            int n4 = 0;
            while (n4 < n3) {
                Part p = partArray[n4];
                if (p.ints[1] >= 8 && p.ints[1] <= 10) {
                    int[][] nArray = p.moves;
                    int k = 0;
                    while (k < nArray.length) {
                        int[] data = nArray[k];
                        data[1] = data[1] * 1000 / stdX;
                        ++k;
                    }
                }
                if (p.ints[1] == 11) {
                    int[][] nArray = p.moves;
                    int k = 0;
                    while (k < nArray.length) {
                        int[] data = nArray[k];
                        data[1] = data[1] * 3600 / stdY;
                        ++k;
                    }
                }
                if (p.ints[1] == 12) {
                    int[][] nArray = p.moves;
                    int k = 0;
                    while (k < nArray.length) {
                        int[] data = nArray[k];
                        data[1] = data[1] * 1000 / stdZ;
                        ++k;
                    }
                }
                ++n4;
            }
            ++n2;
        }
        std[0] = 1000;
        std[1] = 3600;
        std[2] = 1000;
    }

    public boolean equals(Object that) {
        if (that instanceof AnimCE) {
            return this.id.id.equals(((AnimCE)that).id.id);
        }
        return false;
    }

    private class History {
        protected final OutStream data;
        protected final String name;
        protected OutStream mms;

        protected History(String str, OutStream os) {
            this.name = str;
            this.data = os;
        }
    }
}
