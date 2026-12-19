package service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Read-only row for the deadline views: a custom deadline or a goal's target date. */
public final class DeadlineItem {
    public static final String SOURCE_DEADLINE = "Deadline";
    public static final String SOURCE_GOAL = "Goal";

    public final String source;
    public final String id;
    public final String title;
    public final String subject;      // display name or ""
    public final String type;
    public final LocalDate date;
    public final String notes;
    public final boolean done;

    public DeadlineItem(String source, String id, String title, String subject, String type, LocalDate date,
                        String notes, boolean done) {
        this.source = source;
        this.id = id;
        this.title = title;
        this.subject = subject == null ? "" : subject;
        this.type = type;
        this.date = date;
        this.notes = notes == null ? "" : notes;
        this.done = done;
    }

    public long daysLeft() { return ChronoUnit.DAYS.between(LocalDate.now(), date); }

    public boolean isOverdue() { return !done && daysLeft() < 0; }

    public boolean isGoal() { return SOURCE_GOAL.equals(source); }

    /** "Overdue by 3 days", "Today", "Tomorrow", "In 5 days". */
    public String countdownText() {
        if (done) return "Done";
        long d = daysLeft();
        if (d < 0) return "Overdue by " + (-d) + (d == -1 ? " day" : " days");
        if (d == 0) return "Due today";
        if (d == 1) return "Tomorrow";
        return "In " + d + " days";
    }
}
