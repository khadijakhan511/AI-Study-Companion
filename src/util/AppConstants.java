package util;

import java.util.UUID;

/** Central place for rule thresholds, session durations and small shared helpers. */
public final class AppConstants {

    // Performance bands (project-defined rules)
    public static final double HIGH_PRIORITY_LIMIT = 50.0;    // below 50  -> Weak / High
    public static final double MEDIUM_PRIORITY_LIMIT = 70.0;  // 50-69.99  -> Developing / Medium
    public static final double GOOD_LEVEL_LIMIT = 80.0;       // 70-79.99  -> Good / Low ; 80+ -> Strong / Low

    // Default session lengths in minutes
    public static final int HIGH_PRIORITY_MINUTES = 45;
    public static final int MEDIUM_PRIORITY_MINUTES = 30;
    public static final int LOW_PRIORITY_MINUTES = 20;
    public static final int SESSIONS_PER_DAY = 2;

    public static final String PRIORITY_HIGH = "High";
    public static final String PRIORITY_MEDIUM = "Medium";
    public static final String PRIORITY_LOW = "Low";

    public static final String LEVEL_WEAK = "Weak";
    public static final String LEVEL_DEVELOPING = "Developing";
    public static final String LEVEL_GOOD = "Good";
    public static final String LEVEL_STRONG = "Strong";

    public static final String DATA_DIRECTORY = "data";

    // The sign-in window and the main window share one size, so the app does not "jump" after login.
    public static final int WINDOW_WIDTH = 1320;
    public static final int WINDOW_HEIGHT = 840;
    public static final int WINDOW_MIN_WIDTH = 1120;
    public static final int WINDOW_MIN_HEIGHT = 740;

    private AppConstants() { }

    /** Generates a short unique id such as ASM-1A2B3C4D. */
    public static String newId(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /** Lower number = more urgent. */
    public static int priorityRank(String priority) {
        if (PRIORITY_HIGH.equals(priority)) return 0;
        if (PRIORITY_MEDIUM.equals(priority)) return 1;
        return 2;
    }
}
