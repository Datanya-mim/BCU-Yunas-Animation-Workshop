
package page.anim;

import common.CommonStatic;

public final class AnimProductionMode {
    private AnimProductionMode() {
    }

    public static boolean vanilla() {
        try {
            CommonStatic.Config c = CommonStatic.getConfig();
            return c != null && c.vanillaAnimSystem;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean backspaceDeletesRow() {
        try {
            CommonStatic.Config c = CommonStatic.getConfig();
            return c != null && c.animBackspaceDeleteRow;
        } catch (Throwable t) {
            return false;
        }
    }
}
