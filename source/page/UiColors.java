package page;

import java.awt.Color;

public final class UiColors {
    private UiColors() {}
    public static boolean on() { return false; }
    public static Color accent() { return new Color(245, 200, 70); }
    public static Color bg() { return new Color(40, 44, 52); }
    public static Color text() { return Color.WHITE; }
    public static Color mix(Color a, Color b, float t) {
        if (a == null) a = Color.BLACK;
        if (b == null) b = Color.WHITE;
        t = Math.max(0f, Math.min(1f, t));
        return new Color((int)(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int)(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int)(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}
