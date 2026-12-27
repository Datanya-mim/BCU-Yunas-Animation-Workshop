
package page.anim;

import common.pack.PackData;
import common.pack.UserProfile;
import common.util.anim.AnimCE;
import common.util.anim.AnimU;
import common.util.anim.EAnimI;
import common.util.anim.MaAnim;
import common.util.anim.Part;
import common.util.unit.Enemy;
import common.util.unit.Form;
import common.util.unit.Unit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class AnimCatalog {
    public static final String KIND_UNIT = "unit";
    public static final String KIND_ENEMY = "enemy";
    public static final String KIND_WORKSPACE = "workspace";

    public static final class Entry {
        public final String id;
        public final String kind;
        public final String title;
        public final String subtitle;
        public final String keywords;

        public final String searchText;

        public final String animId;
        public final String packId;
        public final AnimU<?> anim;

        public final AnimCE workspace;
        public final int unitIndex;

        Entry(String id, String kind, String title, String subtitle, String keywords, String animId,
                String packId, AnimU<?> anim, AnimCE workspace, int unitIndex) {
            this.id = id;
            this.kind = kind;
            this.title = title == null ? "" : title;
            this.subtitle = subtitle == null ? "" : subtitle;
            this.keywords = keywords == null ? "" : keywords;
            this.animId = animId == null ? "" : animId;
            this.packId = packId == null ? "" : packId;
            this.searchText = (this.title + " " + this.subtitle + " " + this.keywords + " "
                    + this.animId + " " + this.id).toLowerCase(Locale.ROOT);
            this.anim = anim;
            this.workspace = workspace;
            this.unitIndex = unitIndex;
        }

        public boolean isWorkspace() {
            return this.workspace != null || KIND_WORKSPACE.equals(this.kind);
        }

        @Override
        public String toString() {
            return this.title;
        }
    }

    public static final class Meta {
        public final Entry entry;
        public final String animId;
        public final String animName;
        public final String animClass;
        public final String kind;
        public final String source;
        public final String typeName;
        public final int typeIndex;
        public final int typeCount;
        public final int frames;
        public final int parts;
        public final int keyframes;
        public final int images;

        public final int history;

        Meta(Entry entry, String animId, String animName, String animClass, String kind, String source,
                String typeName, int typeIndex, int typeCount, int frames, int parts, int keyframes,
                int images, int history) {
            this.entry = entry;
            this.animId = animId;
            this.animName = animName;
            this.animClass = animClass;
            this.kind = kind;
            this.source = source;
            this.typeName = typeName == null ? "" : typeName;
            this.typeIndex = typeIndex;
            this.typeCount = typeCount;
            this.frames = frames;
            this.parts = parts;
            this.keyframes = keyframes;
            this.images = images;
            this.history = history;
        }
    }

    private AnimCatalog() {
    }

    public static List<Entry> build() {
        List<Entry> out = new ArrayList<Entry>();
        List<PackData> packs = new ArrayList<PackData>();
        try {
            PackData.DefPack base = UserProfile.getBCData();
            if (base != null)
                packs.add(base);
            java.util.Collection<PackData.UserPack> ups = UserProfile.getUserPacks();
            if (ups != null) {
                List<PackData.UserPack> sorted = new ArrayList<PackData.UserPack>(ups);
                Collections.sort(sorted, new Comparator<PackData.UserPack>() {
                    @Override
                    public int compare(PackData.UserPack a, PackData.UserPack b) {
                        String x = a == null || a.desc == null || a.desc.id == null ? "" : a.desc.id;
                        String y = b == null || b.desc == null || b.desc.id == null ? "" : b.desc.id;
                        return x.compareTo(y);
                    }
                });
                packs.addAll(sorted);
            }
        } catch (Throwable t) {
        }
        for (PackData p : packs) {
            if (p == null)
                continue;
            String pid = packId(p);
            String pname = packName(p, pid);
            try {
                if (p.units != null) {
                    List<Unit> units = p.units.getList();
                    for (int i = 0; i < units.size(); ++i) {
                        Unit u = units.get(i);
                        if (u == null || u.forms == null || u.forms.length == 0)
                            continue;
                        Form f = u.forms[0];
                        if (f == null || f.anim == null)
                            continue;
                        String title = formTitle(f, i);
                        String animId = animIdentity(f.anim, title);
                        String id = "unit:" + pid + ":" + i;
                        String keywords = title + " " + pname + " " + animId + " unit character cat " + pid + " " + id;
                        out.add(new Entry(id, KIND_UNIT, title, pname, keywords, animId, pid, f.anim, null, i));
                    }
                }
            } catch (Throwable t) {
            }
            try {
                if (p.enemies != null) {
                    List<Enemy> enemies = p.enemies.getList();
                    for (int i = 0; i < enemies.size(); ++i) {
                        Enemy e = enemies.get(i);
                        if (e == null || e.anim == null)
                            continue;
                        String title = enemyTitle(e, i);
                        String animId = animIdentity(e.anim, title);
                        String id = "enemy:" + pid + ":" + i;
                        String keywords = title + " " + pname + " " + animId + " enemy foe " + pid + " " + id;
                        out.add(new Entry(id, KIND_ENEMY, title, pname, keywords, animId, pid, e.anim, null, i));
                    }
                }
            } catch (Throwable t) {
            }
        }
        try {
            Map<String, AnimCE> map = AnimCE.map();
            if (map != null) {
                List<String> keys = new ArrayList<String>(map.keySet());
                Collections.sort(keys);
                for (String key : keys) {
                    AnimCE ac = map.get(key);
                    if (ac == null)
                        continue;
                    String title = key == null || key.isEmpty() ? String.valueOf(ac) : key;
                    String animId = animIdentity(ac, title);
                    String id = "workspace:" + key;
                    String source = ac.id == null || ac.id.pack == null ? "" : ac.id.pack;
                    String keywords = title + " workspace local animation anim " + animId + " " + id;
                    out.add(new Entry(id, KIND_WORKSPACE, title, source, keywords, animId, source, ac, ac, -1));
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    public static List<Entry> filter(List<Entry> all, String query, String kind) {
        List<Entry> out = new ArrayList<Entry>();
        if (all == null)
            return out;
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String[] terms = q.isEmpty() ? new String[0] : q.split("\\s+");
        for (Entry e : all) {
            if (e == null)
                continue;
            if (kind != null && !kind.isEmpty() && !kind.equals(e.kind))
                continue;
            if (!matches(e, terms))
                continue;
            out.add(e);
        }
        return out;
    }

    private static boolean matches(Entry e, String[] terms) {
        if (terms == null || terms.length == 0)
            return true;
        String hay = e.searchText == null ? "" : e.searchText;
        for (String t : terms)
            if (t != null && !t.isEmpty() && !hay.contains(t))
                return false;
        return true;
    }

    public static Entry find(List<Entry> all, String id) {
        if (all == null || id == null)
            return null;
        for (Entry e : all)
            if (e != null && id.equals(e.id))
                return e;
        return null;
    }

    public static String[] typeNames(Entry entry) {
        if (entry == null || entry.anim == null)
            return new String[0];
        try {
            AnimU<?> anim = entry.anim;
            anim.check();
            anim.partial();
            AnimU.UType[] types = anim.types();
            if (types == null)
                return new String[0];
            String[] names = null;
            try {
                names = anim.names();
            } catch (Throwable t) {
                names = null;
            }
            String[] out = new String[types.length];
            for (int i = 0; i < types.length; ++i) {
                String n = names != null && i < names.length ? names[i] : null;
                if (n == null || n.isEmpty())
                    n = types[i] == null ? ("?" + i) : types[i].name();
                out[i] = n;
            }
            return out;
        } catch (Throwable t) {
            return new String[0];
        }
    }

    public static int defaultType(Entry entry) {
        if (entry == null || entry.anim == null)
            return 0;
        try {
            AnimU<?> anim = entry.anim;
            anim.check();
            anim.partial();
            AnimU.UType[] types = anim.types();
            if (types == null)
                return 0;
            for (int i = 0; i < types.length; ++i)
                if (types[i] == AnimU.UType.WALK)
                    return i;
            return 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static EAnimI createEntity(Entry entry, int typeIndex) {
        if (entry == null || entry.anim == null)
            return null;
        try {
            AnimU<?> anim = entry.anim;
            anim.check();
            anim.partial();
            AnimU.UType[] types = anim.types();
            if (types == null || types.length == 0)
                return null;
            int ti = Math.max(0, Math.min(types.length - 1, typeIndex));
            EAnimI e = anim.getEAnim(types[ti]);
            if (e != null) {
                try {
                    e.setTime(0.0f);
                } catch (Throwable t) {
                }
            }
            return e;
        } catch (Throwable t) {
            return null;
        }
    }

    public static MaAnim maAnim(Entry entry, int typeIndex) {
        if (entry == null || entry.anim == null)
            return null;
        try {
            AnimU<?> anim = entry.anim;
            anim.check();
            anim.partial();
            AnimU.UType[] types = anim.types();
            if (types == null || types.length == 0)
                return null;
            int ti = Math.max(0, Math.min(types.length - 1, typeIndex));
            return anim.getMaAnim(types[ti]);
        } catch (Throwable t) {
            return null;
        }
    }

    public static Meta inspect(Entry entry, int typeIndex) {
        if (entry == null || entry.anim == null)
            return null;
        try {
            AnimU<?> anim = entry.anim;
            anim.check();
            anim.partial();
            AnimU.UType[] types = anim.types();
            if (types == null || types.length == 0)
                return null;
            int ti = Math.max(0, Math.min(types.length - 1, typeIndex));
            AnimU.UType type = types[ti];
            MaAnim ma = anim.getMaAnim(type);
            int frames = ma == null ? 0 : ma.max + 1;
            int parts = anim.mamodel == null ? 0 : anim.mamodel.n;
            int keyframes = 0;
            if (ma != null && ma.parts != null) {
                for (int i = 0; i < ma.parts.length; ++i) {
                    Part p = ma.parts[i];
                    if (p != null)
                        keyframes += p.n;
                }
            }
            int images = anim.imgcut == null ? 0 : anim.imgcut.n;
            int history = -1;
            if (anim instanceof AnimCE) {
                AnimCE ce = (AnimCE) anim;
                history = ce.history == null ? 0 : ce.history.size();
            }
            String[] names = null;
            try {
                names = anim.names();
            } catch (Throwable t) {
                names = null;
            }
            String typeName = names != null && ti < names.length && names[ti] != null
                    ? names[ti] : (type == null ? "" : type.name());
            return new Meta(entry, entry.animId, entry.title, anim.getClass().getSimpleName(), entry.kind,
                    entry.subtitle, typeName, ti, types.length, frames, parts, keyframes, images, history);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String packId(PackData p) {
        try {
            String sid = p.getSID();
            if (sid != null && !sid.isEmpty())
                return sid;
        } catch (Throwable t) {
        }
        return "";
    }

    private static String packName(PackData p, String pid) {
        try {
            if (p instanceof PackData.UserPack) {
                PackData.UserPack up = (PackData.UserPack) p;
                String name = null;
                if (up.desc != null) {
                    try {
                        if (up.desc.names != null)
                            name = up.desc.names.toString();
                    } catch (Throwable t) {
                    }
                    if (name == null || name.isEmpty())
                        name = up.desc.name;
                }
                if (name == null || name.isEmpty())
                    name = "Pack";
                return name + " [" + pid + "]";
            }
        } catch (Throwable t) {
        }
        return "BCU [" + pid + "]";
    }

    private static String formTitle(Form f, int unitIndex) {
        try {
            if (f.name != null && !f.name.isEmpty())
                return f.name;
            if (f.names != null) {
                String s = f.names.toString();
                if (s != null && !s.isEmpty())
                    return s;
            }

            try {
                String s = String.valueOf(f);
                String n = stripPrefix(s);
                if (!n.isEmpty())
                    return n;
            } catch (Throwable t) {
            }
            if (f.unit != null && f.unit.id != null)
                return String.valueOf(f.unit.id.id);
            if (f.uid != null)
                return String.valueOf(f.uid.id);
        } catch (Throwable t) {
        }
        return "unit " + unitIndex;
    }

    private static String enemyTitle(Enemy e, int index) {
        try {
            if (e.name != null && !e.name.isEmpty())
                return e.name;
            if (e.names != null) {
                String s = e.names.toString();
                if (s != null && !s.isEmpty())
                    return s;
            }
            try {
                String s = String.valueOf(e);
                String n = stripPrefix(s);
                if (!n.isEmpty())
                    return n;
            } catch (Throwable t) {
            }
            if (e.id != null)
                return String.valueOf(e.id.id);
        } catch (Throwable t) {
        }
        return "enemy " + index;
    }

    private static String stripPrefix(String s) {
        if (s == null)
            return "";
        String t = s.trim();
        int dash = t.indexOf(" - ");
        if (dash > 0 && dash + 3 < t.length()) {
            String n = t.substring(dash + 3).trim();
            if (!n.isEmpty())
                return n;
        }
        int sp = t.indexOf(' ');
        if (sp > 0 && sp + 1 < t.length()) {
            String n = t.substring(sp + 1).trim();
            if (!n.isEmpty())
                return n;
        }
        return t;
    }

    private static String animIdentity(AnimU<?> anim, String fallback) {
        try {
            if (anim instanceof AnimCE) {
                AnimCE ce = (AnimCE) anim;
                if (ce.id != null)
                    return String.valueOf(ce.id.pack) + "/" + ce.id.id;
            }
            String s = String.valueOf(anim);
            if (s != null && !s.isEmpty() && !s.equals(anim.getClass().getName()))
                return s;
        } catch (Throwable t) {
        }
        return fallback == null ? "" : fallback;
    }
}
