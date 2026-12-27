
package page.anim;

import common.util.anim.EAnimI;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

public final class AnimPreview {
    private static final LinkedHashSet<Integer> HIDDEN = new LinkedHashSet<Integer>();
    private static final LinkedHashSet<Integer> SOLO = new LinkedHashSet<Integer>();
    private static final LinkedHashSet<Integer> LOCKED = new LinkedHashSet<Integer>();

    private AnimPreview() {
    }

    public static synchronized void hide(Collection<Integer> ids) {
        if (ids != null)
            HIDDEN.addAll(ids);
    }

    public static synchronized void show(Collection<Integer> ids) {
        if (ids != null)
            HIDDEN.removeAll(ids);
    }

    public static synchronized void solo(Collection<Integer> ids) {
        SOLO.clear();
        if (ids != null)
            SOLO.addAll(ids);
    }

    public static synchronized void clearSolo() {
        SOLO.clear();
    }

    public static synchronized void clearFilters() {
        HIDDEN.clear();
        SOLO.clear();
    }

    public static synchronized void lock(Collection<Integer> ids, boolean locked) {
        if (ids == null)
            return;
        if (locked)
            LOCKED.addAll(ids);
        else
            LOCKED.removeAll(ids);
    }

    public static synchronized boolean isLocked(int partId) {
        return LOCKED.contains(Integer.valueOf(partId));
    }

    public static synchronized boolean isHidden(int partId) {
        if (!SOLO.isEmpty())
            return !SOLO.contains(Integer.valueOf(partId));
        return HIDDEN.contains(Integer.valueOf(partId));
    }

    public static synchronized boolean isSolo() {
        return !SOLO.isEmpty();
    }

    public static synchronized Set<Integer> hiddenSnapshot() {
        return new LinkedHashSet<Integer>(HIDDEN);
    }

    public static synchronized Set<Integer> soloSnapshot() {
        return new LinkedHashSet<Integer>(SOLO);
    }

    public static synchronized Set<Integer> lockedSnapshot() {
        return new LinkedHashSet<Integer>(LOCKED);
    }

    public static synchronized void apply(EAnimI ent) {
        if (ent == null)
            return;
        ent.previewHidden = HIDDEN.isEmpty() ? null : HIDDEN;
        ent.previewSolo = SOLO.isEmpty() ? null : SOLO;
    }

    public static synchronized void clear() {
        HIDDEN.clear();
        SOLO.clear();
        LOCKED.clear();
    }
}
