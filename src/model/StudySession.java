package model;

import java.time.LocalDate;

/** One scheduled study activity. */
public class StudySession {
    private final String sessionId;
    private final String studentId;
    private final String subjectId;
    private final String topicId;
    private LocalDate sessionDate;
    private int durationMinutes;
    private String taskDescription;
    private boolean completed;

    public StudySession(String sessionId, String studentId, String subjectId, String topicId,
                        LocalDate sessionDate, int durationMinutes, String taskDescription) {
        this.sessionId = sessionId;
        this.studentId = studentId;
        this.subjectId = subjectId;
        this.topicId = topicId == null ? "" : topicId;
        updateSession(sessionDate, durationMinutes, taskDescription);
    }

    public final void updateSession(LocalDate date, int durationMinutes, String taskDescription) {
        if (date == null) {
            throw new IllegalArgumentException("Session date is required.");
        }
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Session duration must be a positive number of minutes.");
        }
        this.sessionDate = date;
        this.durationMinutes = durationMinutes;
        this.taskDescription = taskDescription == null ? "" : taskDescription.trim();
    }

    public String getSessionId() { return sessionId; }

    public String getStudentId() { return studentId; }

    public String getSubjectId() { return subjectId; }

    public String getTopicId() { return topicId; }

    public LocalDate getSessionDate() { return sessionDate; }

    public int getDurationMinutes() { return durationMinutes; }

    public String getTaskDescription() { return taskDescription; }

    public boolean isCompleted() { return completed; }

    public void markCompleted() { this.completed = true; }

    public void setCompleted(boolean completed) { this.completed = completed; }
}
