/*
 * Decompiled with CFR 0.152.
 */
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
import common.system.fake.ImageBuilder;
import common.system.fake.ImageLoadCache;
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
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.Stack;
import java.util.WeakHashMap;
import javax.imageio.ImageIO;
import org.jetbrains.annotations.NotNull;

@JsonClass.JCGeneric(value={Source.ResourceLocation.class})
public class AnimCE
extends AnimCI {
    /**
     * cap the number of full undo snapshots. Every history entry serializes imgcut + mamodel +
     * all MaAnim tracks; an unbounded stack made long editing sessions grow without limit. 80 steps
     * keeps a deep undo/redo history while bounding memory.
     */
    public static final int MAX_HISTORY = 80;
    private static final String REG_LOCAL_ANIM = "local_animation";
    private boolean saved = true;
    public CommonStatic.EditLink link;
    public Stack<History> history = new Stack();
    public Stack<History> redo = new Stack();
    @NotNull
    public String group = "";
    /**
     * R187: sprite snapshots for undo/redo are lazy. Tracking stays off until
     * captureCurrentSpriteForHistory() is called, so opening or loading a workspace animation never
     * decodes its sprite just to build the initial history entry.
     */
    private boolean spriteHistory = false;
    /** last snapshotted sprite reference and the PNG bytes shared by every entry using it */
    private FakeImage historySpriteRef;
    private byte[] historySpritePng;
    /**
     * R187: weak reference cache so a sprite reference that is still alive reuses its PNG bytes even
     * when it reappears after another sprite. Weak keys never keep an old sprite buffer alive.
     */
    private final transient Map<FakeImage, byte[]> historySpriteCache = new WeakHashMap<FakeImage, byte[]>();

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

    /** 11C: entity animations can contain extra ATK_2..ATK_10 tracks. */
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
        ImageLoadCache.invalidate(this.spriteFile());
        this.unload();
        AnimCE.map().remove(this.id.id);
        File dir = this.workspaceFolder();
        if (!retireAnimationFolder(dir))
            System.err.println("warning: could not remove animation folder: " + dir);
        AnimGroup.workspaceGroup.renewGroup();
    }

    /** R171: the cached decoded sprite file for this workspace animation, if any */
    private File spriteFile() {
        if (this.id == null || this.id.pack == null || this.id.id == null)
            return null;
        try {
            return CommonStatic.ctx.getWorkspaceFile("./" + this.id.pack + "/" + this.id.base + "/"
                    + this.id.id + "/sprite.png");
        } catch (Throwable t) {
            return null;
        }
    }

    /** the directory of this workspace animation */
    private File workspaceFolder() {
        if (this.id == null || this.id.pack == null || this.id.id == null)
            return null;
        try {
            return CommonStatic.ctx.getWorkspaceFile("./" + this.id.pack + "/" + this.id.base + "/"
                    + this.id.id);
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * R177: retire an old workspace animation folder without a spurious error dialog when Windows
     * briefly keeps it busy. Move it under the pack's .trash folder first (so the old name leaves
     * the animation list immediately), then delete the trash with retries/background cleanup.
     * Falls back to an in-place retried delete if the folder cannot be moved.
     */
    private static boolean retireAnimationFolder(File dir) {
        if (dir == null || !dir.exists())
            return true;
        File animRoot = dir.getParentFile();
        File packRoot = animRoot == null ? null : animRoot.getParentFile();
        File trashRoot = new File(packRoot != null ? packRoot : animRoot, ".trash");
        for (int attempt = 0; attempt < 8; ++attempt) {
            if (!dir.exists())
                return true;
            File trash = new File(trashRoot, "anim-" + Long.toHexString(System.nanoTime()));
            try {
                if (!trashRoot.exists())
                    trashRoot.mkdirs();
                java.nio.file.Files.move(dir.toPath(), trash.toPath());
                cleanupTrashLater(trash);
                return true;
            } catch (Throwable t) {
                sleepQuietly(80L);
            }
        }
        if (deleteTreeQuietly(dir, 15, 80L)) {
            if (trashRoot.isDirectory())
                trashRoot.delete();
            return true;
        }
        return !dir.exists();
    }

    private static void cleanupTrashLater(final File trash) {
        final File parent = trash.getParentFile();
        if (deleteTreeQuietly(trash, 2, 60L)) {
            if (parent != null)
                parent.delete();
            return;
        }
        Thread th = new Thread(() -> {
            for (int i = 0; i < 20 && trash.exists(); ++i) {
                sleepQuietly(500L);
                deleteTreeQuietly(trash, 1, 0L);
            }
            if (parent != null)
                parent.delete();
        }, "bcu-anim-trash");
        th.setDaemon(true);
        th.start();
    }

    private static boolean deleteTreeQuietly(File f, int attempts, long delayMs) {
        if (f == null)
            return true;
        int tries = Math.max(1, attempts);
        for (int i = 0; i < tries; ++i) {
            if (!f.exists())
                return true;
            try {
                if (f.isDirectory()) {
                    File[] children = f.listFiles();
                    if (children != null)
                        for (File child : children)
                            deleteTreeQuietly(child, 1, 0L);
                }
                if (f.delete() || !f.exists())
                    return true;
            } catch (Throwable t) {
            }
            if (i + 1 < tries)
                sleepQuietly(delayMs);
        }
        return !f.exists();
    }

    private static void sleepQuietly(long ms) {
        if (ms <= 0L)
            return;
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public String getUndo() {
        return this.history.peek().name;
    }

    /**
     * R187: enable sprite snapshots for this animation and attach the current sprite to the newest
     * undo step. Call this before an operation that replaces the sprite image (such as the dense
     * imgcut repack) so undoing that operation restores the image the step was made from.
     */
    public void captureCurrentSpriteForHistory() {
        this.spriteHistory = true;
        FakeImage current;
        try {
            current = this.getNum();
        }
        catch (Throwable t) {
            /* a broken/missing sprite must not break the operation that wants to track history */
            return;
        }
        byte[] png = this.spritePng(current);
        if (png == null) {
            return;
        }
        if (!this.history.isEmpty()) {
            History top = this.history.peek();
            if (top.spritePng == null) {
                top.spritePng = png;
            }
        }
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
            /*
             * 11C: an entity animation can contain ATK_2..ATK_10 tracks. Rebuild the type table from the
             * loaded track count instead of relying on the 11B fixed TYPE7 list, otherwise extra attack
             * tracks are present in the file but never exposed to the editor / battle.
             */
            if (this.id != null && Source.BasePath.ANIM.equals(this.id.base) && this.anims != null)
                this.types = AnimU.getEntityTypes(Math.max(0, this.anims.length - AnimU.TYPE7.length));
            /*
             * R171: the constructor already created the initial snapshot from the same on-disk data.
             * Pushing a second one here made the first editor open serialize every track again and
             * left Undo enabled before any edit. Keep a fallback for the deprecated loader ctor.
             */
            if (this.history.isEmpty())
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
        ImageLoadCache.invalidate(this.spriteFile());
        this.unload();
        File dir = this.workspaceFolder();
        if (!retireAnimationFolder(dir))
            System.err.println("warning: could not remove animation folder: " + dir);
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
        File oldSprite = this.spriteFile();
        Source.ResourceLocation oldLocation = new Source.ResourceLocation(this.id.pack, oldId, this.id.base);
        Source.ResourceLocation newLocation = new Source.ResourceLocation(this.id.pack, str, this.id.base);
        Source.Workspace.validate(newLocation);
        Source.SourceAnimSaver newSaver = new Source.SourceAnimSaver(newLocation, this);
        if (!newSaver.saveAllChecked()) {
            return;
        }
        /*
         * R177: the new folder is already written, so the rename has succeeded. Windows can keep
         * the old folder busy for a moment (a preview read, indexer, ...): deleting the directory
         * may fail after its files were removed. Retire it out of the animation tree with retries
         * instead of showing the old "failed to delete animation" popup for a completed rename.
         */
        ImageLoadCache.invalidate(oldSprite);
        File oldDir = CommonStatic.ctx.getWorkspaceFile(oldLocation.getPath());
        if (!retireAnimationFolder(oldDir))
            System.err.println("warning: old animation folder could not be removed: " + oldDir);
        this.id.id = newLocation.id;
        File newSprite = this.spriteFile();
        ImageLoadCache.invalidate(newSprite);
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
        /*
         * R187: install the snapshot sprite before imgcut.restore/ICedited so the parts are cut from
         * the restored image. Entries created before sprite tracking was enabled have no snapshot
         * and leave the current sprite untouched.
         */
        if (hist.spritePng != null) {
            this.spriteHistory = true;
            FakeImage fimg = AnimCE.decodeSpritePng(hist.spritePng);
            if (fimg != null) {
                ((AnimCI.AnimCIKeeper)this.loader).setNum(fimg);
                this.historySpriteRef = fimg;
                this.historySpritePng = hist.spritePng;
                this.historySpriteCache.put(fimg, hist.spritePng);
            }
        }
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
        /* keep the last few copies outside the workspace before overwriting */
        common.util.anim.AnimBackup.snapshot(this.id);
        new Source.SourceAnimSaver(this.id, this).saveAll();
        /* R171: drop cached decoded pixels so the next load reads the newly written sprite */
        ImageLoadCache.invalidate(this.spriteFile());
    }

    public void saveIcon() {
        new Source.SourceAnimSaver(this.id, this).saveIconDisplay();
    }

    public void saveImg() {
        new Source.SourceAnimSaver(this.id, this).saveSprite();
        ImageLoadCache.invalidate(this.spriteFile());
    }

    public void saveUni() {
        new Source.SourceAnimSaver(this.id, this).saveIconDeploy();
    }

    public void setEdi(VImg uni) {
        ((AnimCI.AnimCIKeeper)this.loader).setEdi(uni);
    }

    public void setNum(FakeImage fimg) {
        if (this.spriteHistory && !this.history.isEmpty()) {
            History top = this.history.peek();
            if (top.spritePng == null) {
                /*
                 * R187: the sprite is about to be replaced. Keep the old image on the current step
                 * so undoing the replacement restores the previous sprite, not only the data.
                 */
                try {
                    top.spritePng = this.spritePng(this.getNum());
                }
                catch (Throwable t) {
                }
            }
        }
        ((AnimCI.AnimCIKeeper)this.loader).setNum(fimg);
        if (this.loaded) {
            this.ICedited();
        }
    }

    public void setUni(VImg uni) {
        ((AnimCI.AnimCIKeeper)this.loader).setUni(uni);
    }

    /**
     * duplicate a model part together with every descendant part and every related MaAnim
     * track in all animation states.
     *
     * The copy is inserted right after the original branch when {@code atEnd} is false, or at the
     * end of the model when it is true. Existing part indices, parent indices and animation track
     * targets are shifted; tracks pointing at a copied part are deep-cloned (parent property move
     * values are remapped as well). Only the existing data fields are extended, so mamodel/maanim
     * stay in the original format.
     *
     * @return {new root index, first copied index, last copied index, copied part count,
     *         copied track count}, or null when the selected branch cannot be copied
     */
    public int[] duplicateModelSubtree(int root, boolean atEnd) {
        MaModel mm = this.mamodel;
        if (mm == null || mm.parts == null || mm.strs0 == null || mm.n <= 1 || root <= 0 || root >= mm.n)
            return null;
        int oldN = mm.n;
        MaAnim[] anims = this.anims;
        if (anims == null || oldN > mm.parts.length || oldN > mm.strs0.length)
            return null;
        /* collect root and all descendants, parent before child (iterative pre-order DFS) */
        int[] order = new int[oldN];
        int count = 0;
        boolean[] seen = new boolean[oldN];
        int[] stack = new int[oldN];
        int sp = 0;
        stack[sp++] = root;
        seen[root] = true;
        while (sp > 0) {
            int cur = stack[--sp];
            order[count++] = cur;
            for (int i = oldN - 1; i >= 0; --i)
                if (!seen[i] && mm.parts[i] != null && mm.parts[i].length > 0 && mm.parts[i][0] == cur) {
                    seen[i] = true;
                    stack[sp++] = i;
                }
        }
        int last = order[0];
        for (int i = 1; i < count; ++i)
            if (order[i] > last)
                last = order[i];
        int ins = atEnd ? oldN : last + 1;
        if (ins < 1 || ins > oldN)
            return null;
        int[] copyAt = new int[oldN];
        Arrays.fill(copyAt, -1);
        for (int pos = 0; pos < count; ++pos)
            copyAt[order[pos]] = ins + pos;
        int parent = mm.parts[root][0];
        if (parent >= 0 && (parent >= oldN || parent == root || copyAt[parent] >= 0))
            return null; /* invalid or cyclic parent for the copy */
        int[] inds = new int[oldN];
        for (int i = 0; i < oldN; ++i)
            inds[i] = i < ins ? i : i + count;
        int newN = oldN + count;
        int[][] newParts = new int[newN][];
        String[] newStrs = new String[newN];
        for (int i = 0; i < oldN; ++i) {
            newParts[inds[i]] = mm.parts[i];
            newStrs[inds[i]] = mm.strs0[i];
        }
        for (int pos = 0; pos < count; ++pos) {
            int old = order[pos];
            int[] src = mm.parts[old];
            if (src == null || src.length < 14)
                return null;
            int[] copy = (int[]) src.clone();
            int p = src[0];
            if (p < 0)
                copy[0] = -1;
            else if (pos == 0)
                copy[0] = inds[p]; /* the root's parent is outside the copied branch */
            else if (copyAt[p] >= 0)
                copy[0] = copyAt[p];
            else if (p < oldN)
                copy[0] = inds[p];
            else
                copy[0] = -1;
            newParts[ins + pos] = copy;
            newStrs[ins + pos] = AnimCE.copiedPartName(mm.strs0[old]);
        }
        /* clone the related tracks before remapping the originals */
        Part[][] addTracks = new Part[anims.length][];
        int copiedTracks = 0;
        for (int ai = 0; ai < anims.length; ++ai) {
            MaAnim a = anims[ai];
            if (a == null || a.parts == null)
                continue;
            Part[] add = null;
            int added = 0;
            for (Part track : a.parts) {
                if (track == null || track.ints == null || track.ints.length < 2)
                    continue;
                int id = track.ints[0];
                if (id < 0 || id >= oldN || copyAt[id] < 0)
                    continue;
                Part clone = track.clone();
                clone.ints[0] = copyAt[id];
                if (clone.ints[1] == 0)
                    AnimCE.remapParentMoves(clone, copyAt, inds, oldN);
                if (add == null)
                    add = new Part[a.parts.length];
                add[added++] = clone;
            }
            if (added > 0) {
                addTracks[ai] = Arrays.copyOf(add, added);
                copiedTracks += added;
            }
        }
        /* commit: shift original parts and parents in place (original int[] identities stay valid) */
        for (int i = 0; i < oldN; ++i) {
            int[] p = newParts[inds[i]];
            if (p != null && p.length > 0 && p[0] >= 0 && p[0] < oldN)
                p[0] = inds[p[0]];
        }
        mm.parts = newParts;
        mm.strs0 = newStrs;
        mm.n = newN;
        /* commit: remap every animation state and append its cloned tracks */
        for (int ai = 0; ai < anims.length; ++ai) {
            MaAnim a = anims[ai];
            if (a == null || a.parts == null)
                continue;
            for (Part track : a.parts) {
                if (track == null || track.ints == null || track.ints.length < 2)
                    continue;
                int id = track.ints[0];
                if (id >= 0 && id < oldN) {
                    track.ints[0] = inds[id];
                    if (track.ints[1] == 0)
                        AnimCE.remapParentMoves(track, null, inds, oldN);
                }
            }
            if (addTracks[ai] != null) {
                Part[] np = Arrays.copyOf(a.parts, a.parts.length + addTracks[ai].length);
                System.arraycopy(addTracks[ai], 0, np, a.parts.length, addTracks[ai].length);
                a.parts = np;
                a.n = np.length;
            }
        }
        this.unSave("mamodel duplicate branch");
        return new int[]{ins, ins, ins + count - 1, count, copiedTracks};
    }

    /** parent (property 0) track move values are model part indices */
    private static void remapParentMoves(Part track, int[] copyAt, int[] inds, int oldN) {
        if (track == null || track.moves == null)
            return;
        for (int[] mv : track.moves) {
            if (mv == null || mv.length < 2)
                continue;
            int v = mv[1];
            if (v < 0 || v >= oldN)
                continue;
            if (copyAt != null && copyAt[v] >= 0)
                mv[1] = copyAt[v];
            else
                mv[1] = inds[v];
        }
    }

    /** same _copied naming rule as the model table paste, without its single-digit limit */
    private static String copiedPartName(String name) {
        if (name == null || name.isEmpty())
            return "copied";
        if (name.endsWith("_copied"))
            return name + "0";
        int mark = name.lastIndexOf("_copied");
        if (mark >= 0) {
            String tail = name.substring(mark + 7);
            if (!tail.isEmpty()) {
                boolean digits = true;
                for (int i = 0; i < tail.length(); ++i)
                    if (tail.charAt(i) < '0' || tail.charAt(i) > '9')
                        digits = false;
                if (digits)
                    return name.substring(0, mark) + "_copied" + (CommonStatic.safeParseInt(tail) + 1);
            }
        }
        return name + "_copied";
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
        if (this.spriteHistory) {
            /*
             * R187: reuse the cached PNG while the sprite reference is unchanged; only a new sprite
             * image is encoded again.
             */
            try {
                h.spritePng = this.spritePng(this.getNum());
            }
            catch (Throwable t) {
            }
        }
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

    /**
     * R187: PNG bytes for a sprite. The cache is keyed by image reference, so every history entry
     * made from the same sprite shares one byte[] instead of encoding a copy per step.
     */
    private byte[] spritePng(FakeImage img) {
        if (img == null) {
            return null;
        }
        if (img == this.historySpriteRef && this.historySpritePng != null) {
            return this.historySpritePng;
        }
        byte[] png = this.historySpriteCache.get(img);
        if (png == null) {
            png = AnimCE.encodeSpritePng(img);
            if (png == null) {
                return null;
            }
            this.historySpriteCache.put(img, png);
        }
        this.historySpriteRef = img;
        this.historySpritePng = png;
        return png;
    }

    /** R187: lossless ARGB PNG snapshot of the current sprite pixels. */
    private static byte[] encodeSpritePng(FakeImage img) {
        try {
            if (img == null) {
                return null;
            }
            Object raw = img.bimg();
            if (!(raw instanceof BufferedImage)) {
                return null;
            }
            BufferedImage src = (BufferedImage)raw;
            int w = src.getWidth();
            int h = src.getHeight();
            if (w <= 0 || h <= 0) {
                return null;
            }
            BufferedImage argb = src;
            if (src.getType() != BufferedImage.TYPE_INT_ARGB && src.getType() != BufferedImage.TYPE_INT_ARGB_PRE) {
                /* normalise non-ARGB sources so transparency and colour survive the PNG round trip */
                argb = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                int[] row = new int[w];
                int y = 0;
                while (y < h) {
                    src.getRGB(0, y, w, 1, row, 0, w);
                    argb.setRGB(0, y, w, 1, row, 0, w);
                    ++y;
                }
            }
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            if (!ImageIO.write(argb, "png", bos)) {
                return null;
            }
            return bos.toByteArray();
        }
        catch (Throwable t) {
            return null;
        }
    }

    /** R187: decode a history sprite snapshot with the active image builder, with AWT fallback. */
    private static FakeImage decodeSpritePng(byte[] png) {
        if (png == null) {
            return null;
        }
        ImageBuilder<?> first = ImageBuilder.builder;
        FakeImage fimg = AnimCE.buildSpritePng(first, png);
        if (fimg != null) {
            return fimg;
        }
        ImageBuilder<?> fallback = main.MainBCU.builder;
        if (fallback != null && fallback != first) {
            return AnimCE.buildSpritePng(fallback, png);
        }
        return null;
    }

    private static FakeImage buildSpritePng(ImageBuilder<?> builder, byte[] png) {
        if (builder == null) {
            return null;
        }
        try {
            return builder.build(png);
        }
        catch (Throwable t) {
            return null;
        }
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
        /* malformed workspace animations may carry zero base sizes; never divide by them */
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
        /** R187: optional sprite snapshot owned by this step; null for steps before tracking began */
        protected byte[] spritePng;

        protected History(String str, OutStream os) {
            this.name = str;
            this.data = os;
        }
    }
}
