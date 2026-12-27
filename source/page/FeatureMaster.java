package page;

public final class FeatureMaster {
    private FeatureMaster() {}
    public static void refresh() {}
    public static void setCategory(String id, boolean on) {}
    public static boolean categoryOn(String id) { return true; }
    public static boolean categoryEditable(String id) { return true; }
    public static boolean controlActive(String id) { return true; }
}
