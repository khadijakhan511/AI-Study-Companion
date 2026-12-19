package gui;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.UIManager;

/**
 * Colour themes. {@link #apply(Theme)} rewrites the colour tokens in {@link UIStyle} and the Swing defaults.
 * The main window is rebuilt after a theme change (see MainDashboard.rebuildForTheme), so every page picks the
 * new colours up when it is constructed.
 */
public final class Theme {
    public final String name;
    public final String description;
    public final boolean dark;
    final Color accent, accent2, background, surface, surfaceAlt, track, selection, text, muted, border,
            sidebarTop, sidebarBottom, green, orange, red;

    private Theme(String name, String description, boolean dark, Color accent, Color accent2, Color background,
                  Color surface, Color surfaceAlt, Color track, Color selection, Color text, Color muted,
                  Color border, Color sidebarTop, Color sidebarBottom) {
        this.name = name;
        this.description = description;
        this.dark = dark;
        this.accent = accent;
        this.accent2 = accent2;
        this.background = background;
        this.surface = surface;
        this.surfaceAlt = surfaceAlt;
        this.track = track;
        this.selection = selection;
        this.text = text;
        this.muted = muted;
        this.border = border;
        this.sidebarTop = sidebarTop;
        this.sidebarBottom = sidebarBottom;
        this.green = dark ? new Color(52, 196, 148) : new Color(28, 166, 120);
        this.orange = dark ? new Color(246, 168, 80) : new Color(238, 155, 60);
        this.red = dark ? new Color(240, 100, 114) : new Color(225, 82, 96);
    }

    private static Color c(int r, int g, int b) { return new Color(r, g, b); }

    public static final Theme CLASSIC = new Theme("Classic Blue", "The original bright look", false,
            c(76, 110, 245), c(124, 92, 240), c(244, 246, 251), Color.WHITE, c(250, 251, 254), c(232, 237, 247),
            c(224, 233, 255), c(38, 46, 66), c(130, 140, 160), c(226, 231, 241), c(27, 38, 74), c(18, 26, 54));
    public static final Theme EMERALD = new Theme("Emerald", "Fresh green, easy on the eyes", false,
            c(16, 150, 110), c(30, 120, 190), c(241, 248, 245), Color.WHITE, c(247, 252, 250), c(222, 238, 231),
            c(214, 240, 228), c(28, 52, 46), c(112, 140, 130), c(214, 232, 224), c(14, 56, 48), c(8, 36, 32));
    public static final Theme SUNSET = new Theme("Sunset", "Warm orange and rose", false,
            c(238, 110, 56), c(214, 70, 120), c(253, 246, 242), Color.WHITE, c(255, 250, 247), c(246, 230, 222),
            c(255, 228, 214), c(66, 40, 36), c(160, 128, 118), c(244, 226, 217), c(78, 34, 40), c(48, 20, 30));
    public static final Theme LAVENDER = new Theme("Lavender", "Soft purple and pink", false,
            c(135, 90, 235), c(214, 90, 180), c(246, 243, 253), Color.WHITE, c(251, 249, 255), c(235, 229, 249),
            c(232, 222, 255), c(46, 36, 72), c(142, 130, 170), c(230, 224, 245), c(44, 28, 84), c(28, 18, 60));
    public static final Theme MIDNIGHT = new Theme("Midnight", "Dark navy for night study", true,
            c(104, 138, 255), c(154, 122, 255), c(15, 20, 36), c(25, 33, 56), c(31, 40, 66), c(44, 56, 88),
            c(46, 62, 108), c(230, 235, 248), c(134, 146, 178), c(44, 55, 86), c(17, 24, 44), c(10, 14, 28));
    public static final Theme CHARCOAL = new Theme("Charcoal", "Neutral dark with a teal accent", true,
            c(36, 200, 190), c(90, 160, 240), c(24, 26, 29), c(34, 37, 41), c(41, 45, 50), c(56, 61, 68),
            c(48, 74, 78), c(232, 235, 238), c(140, 148, 156), c(54, 59, 65), c(20, 22, 25), c(12, 13, 15));

    private static final List<Theme> ALL = Collections.unmodifiableList(new ArrayList<>(java.util.Arrays.asList(
            CLASSIC, EMERALD, SUNSET, LAVENDER, MIDNIGHT, CHARCOAL)));

    private static Theme current = CLASSIC;
    private static Runnable lookAndFeelInstaller;

    public static List<Theme> all() { return ALL; }

    public static Theme current() { return current; }

    public static Theme byName(String name) {
        for (Theme t : ALL) if (t.name.equalsIgnoreCase(name == null ? "" : name.trim())) return t;
        return CLASSIC;
    }

    /** Main registers its look-and-feel installer here so a dark theme can switch to a dark L&F. */
    public static void setLookAndFeelInstaller(Runnable r) { lookAndFeelInstaller = r; }

    public static void apply(Theme t) {
        if (t == null) t = CLASSIC;
        current = t;
        UIStyle.DARK = t.dark;
        UIStyle.BLUE = t.accent;
        UIStyle.PURPLE = t.accent2;
        UIStyle.BACKGROUND = t.background;
        UIStyle.SURFACE = t.surface;
        UIStyle.SURFACE_ALT = t.surfaceAlt;
        UIStyle.TRACK = t.track;
        UIStyle.SELECTION = t.selection;
        UIStyle.TEXT = t.text;
        UIStyle.MUTED = t.muted;
        UIStyle.BORDER = t.border;
        UIStyle.SIDEBAR_TOP = t.sidebarTop;
        UIStyle.SIDEBAR_BOTTOM = t.sidebarBottom;
        UIStyle.NAVY = t.sidebarBottom;
        UIStyle.NAVY_LIGHT = t.sidebarTop;
        UIStyle.GREEN = t.green;
        UIStyle.ORANGE = t.orange;
        UIStyle.RED = t.red;
        Pages.refreshAccents();
        installSwingDefaults(t);
        if (lookAndFeelInstaller != null) lookAndFeelInstaller.run();
        // keys that must survive a look-and-feel switch
        UIManager.put("OptionPane.background", t.surface);
        UIManager.put("Panel.background", t.dark ? t.surface : null);
        UIManager.put("OptionPane.messageForeground", t.text);
        if (t.dark) {
            UIManager.put("Label.foreground", t.text);
            UIManager.put("CheckBox.foreground", t.text);
            UIManager.put("RadioButton.foreground", t.text);
            UIManager.put("ToolTip.background", t.surfaceAlt);
            UIManager.put("ToolTip.foreground", t.text);
        }
    }

    /** Colour keys honoured by Nimbus; they must be set before the look and feel is (re)installed. */
    private static void installSwingDefaults(Theme t) {
        String[] keys = {"control", "text", "nimbusLightBackground", "nimbusBase", "nimbusBlueGrey", "info",
                "nimbusSelectionBackground", "nimbusFocus", "nimbusSelectedText", "controlText", "menu", "menuText",
                "Label.foreground", "CheckBox.foreground", "RadioButton.foreground", "Panel.background",
                "ToolTip.background", "ToolTip.foreground", "OptionPane.background", "OptionPane.messageForeground"};
        for (String k : keys) UIManager.put(k, null);
        if (!t.dark) return;
        UIManager.put("control", t.surface);
        UIManager.put("text", t.text);
        UIManager.put("controlText", t.text);
        UIManager.put("nimbusLightBackground", t.surface);
        UIManager.put("nimbusBase", t.border);
        UIManager.put("nimbusBlueGrey", t.surfaceAlt);
        UIManager.put("info", t.surfaceAlt);
        UIManager.put("nimbusSelectionBackground", t.accent);
        UIManager.put("nimbusSelectedText", Color.WHITE);
        UIManager.put("nimbusFocus", t.accent);
        UIManager.put("menu", t.surface);
        UIManager.put("menuText", t.text);
    }
}
