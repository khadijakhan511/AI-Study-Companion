package model;

import java.io.Serializable;

/** Study preferences plus the app settings (theme, sounds, timer lengths, deadline alerts). */
public class UserPreferences implements Serializable {
    private static final long serialVersionUID = 2L;

    private String studentId;
    private int dailyTargetHours;
    private String preferredStudyTime; // e.g., "Morning", "Night"
    private boolean notificationsEnabled;

    // appearance
    private String theme = "Classic Blue";
    // sound
    private boolean soundEnabled = true;
    private boolean clickSounds = true;
    private boolean alarmEnabled = true;
    private boolean quizSounds = true;
    private int volume = 70;
    private int alarmRepeats = 3;
    private String clickStyle = "Soft tick";
    private String alarmSound = "Soft chime";
    // timer
    private int focusMinutes = 25;
    private int shortBreakMinutes = 5;
    private int longBreakMinutes = 15;
    private int roundsBeforeLongBreak = 4;
    private boolean autoStartNext = false;
    // deadlines
    private boolean deadlineAlerts = true;
    private int dueSoonDays = 3;

    public UserPreferences(String studentId, int dailyTargetHours, String preferredStudyTime, boolean notificationsEnabled) {
        this.studentId = studentId;
        this.dailyTargetHours = dailyTargetHours;
        this.preferredStudyTime = preferredStudyTime;
        this.notificationsEnabled = notificationsEnabled;
    }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public int getDailyTargetHours() { return dailyTargetHours; }
    public void setDailyTargetHours(int dailyTargetHours) { this.dailyTargetHours = dailyTargetHours; }

    public String getPreferredStudyTime() { return preferredStudyTime; }
    public void setPreferredStudyTime(String preferredStudyTime) { this.preferredStudyTime = preferredStudyTime; }

    public boolean isNotificationsEnabled() { return notificationsEnabled; }
    public void setNotificationsEnabled(boolean notificationsEnabled) { this.notificationsEnabled = notificationsEnabled; }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme == null || theme.trim().isEmpty() ? "Classic Blue" : theme; }

    public boolean isSoundEnabled() { return soundEnabled; }
    public void setSoundEnabled(boolean v) { this.soundEnabled = v; }

    public boolean isClickSounds() { return clickSounds; }
    public void setClickSounds(boolean v) { this.clickSounds = v; }

    public boolean isAlarmEnabled() { return alarmEnabled; }
    public void setAlarmEnabled(boolean v) { this.alarmEnabled = v; }

    public boolean isQuizSounds() { return quizSounds; }
    public void setQuizSounds(boolean v) { this.quizSounds = v; }

    public int getVolume() { return volume; }
    public void setVolume(int v) { this.volume = Math.max(0, Math.min(100, v)); }

    public int getAlarmRepeats() { return alarmRepeats; }
    public void setAlarmRepeats(int v) { this.alarmRepeats = Math.max(1, Math.min(5, v)); }

    public String getClickStyle() { return clickStyle; }
    public void setClickStyle(String v) { this.clickStyle = v == null || v.isEmpty() ? "Soft tick" : v; }

    public String getAlarmSound() { return alarmSound; }
    public void setAlarmSound(String v) { this.alarmSound = v == null || v.isEmpty() ? "Soft chime" : v; }

    public int getFocusMinutes() { return focusMinutes; }
    public void setFocusMinutes(int v) { this.focusMinutes = Math.max(1, Math.min(120, v)); }

    public int getShortBreakMinutes() { return shortBreakMinutes; }
    public void setShortBreakMinutes(int v) { this.shortBreakMinutes = Math.max(1, Math.min(60, v)); }

    public int getLongBreakMinutes() { return longBreakMinutes; }
    public void setLongBreakMinutes(int v) { this.longBreakMinutes = Math.max(1, Math.min(90, v)); }

    public int getRoundsBeforeLongBreak() { return roundsBeforeLongBreak; }
    public void setRoundsBeforeLongBreak(int v) { this.roundsBeforeLongBreak = Math.max(2, Math.min(8, v)); }

    public boolean isAutoStartNext() { return autoStartNext; }
    public void setAutoStartNext(boolean v) { this.autoStartNext = v; }

    public boolean isDeadlineAlerts() { return deadlineAlerts; }
    public void setDeadlineAlerts(boolean v) { this.deadlineAlerts = v; }

    public int getDueSoonDays() { return dueSoonDays; }
    public void setDueSoonDays(int v) { this.dueSoonDays = Math.max(1, Math.min(30, v)); }
}
