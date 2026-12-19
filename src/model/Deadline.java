package model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** A due date the student wants to keep track of (assignment, exam, project...). */
public class Deadline {
    public static final String[] TYPES = {"Assignment", "Exam", "Quiz", "Project", "Presentation", "Other"};

    private final String deadlineId;
    private String title;
    private String subjectId;     // "" = general
    private String type;
    private LocalDate dueDate;
    private String notes;
    private boolean completed;

    public Deadline(String deadlineId, String title, String subjectId, String type, LocalDate dueDate,
                    String notes, boolean completed) {
        if (deadlineId == null || deadlineId.trim().isEmpty()) throw new IllegalArgumentException("Deadline id is required.");
        this.deadlineId = deadlineId.trim();
        update(title, subjectId, type, dueDate, notes);
        this.completed = completed;
    }

    public final void update(String title, String subjectId, String type, LocalDate dueDate, String notes) {
        if (title == null || title.trim().isEmpty()) throw new IllegalArgumentException("Title cannot be blank.");
        if (dueDate == null) throw new IllegalArgumentException("Due date is required.");
        this.title = title.trim();
        this.subjectId = subjectId == null ? "" : subjectId.trim();
        this.type = type == null || type.trim().isEmpty() ? "Other" : type.trim();
        this.dueDate = dueDate;
        this.notes = notes == null ? "" : notes.trim();
    }

    /** Whole days from today until the due date (negative when overdue). */
    public long daysLeft() { return ChronoUnit.DAYS.between(LocalDate.now(), dueDate); }

    public boolean isOverdue() { return !completed && daysLeft() < 0; }

    public String getDeadlineId() { return deadlineId; }

    public String getTitle() { return title; }

    public String getSubjectId() { return subjectId; }

    public String getType() { return type; }

    public LocalDate getDueDate() { return dueDate; }

    public String getNotes() { return notes; }

    public boolean isCompleted() { return completed; }

    public void setCompleted(boolean completed) { this.completed = completed; }
}
