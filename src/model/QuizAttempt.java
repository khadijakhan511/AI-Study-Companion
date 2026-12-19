package model;

/** Saved result of one finished self-assessment quiz. */
public class QuizAttempt {
    private final String attemptId;
    private final String takenAt;       // yyyy-MM-dd HH:mm
    private final String subjectLabel;  // subject name, or "All subjects"
    private final int total;
    private final int correct;
    private final int seconds;

    public QuizAttempt(String attemptId, String takenAt, String subjectLabel, int total, int correct, int seconds) {
        this.attemptId = attemptId;
        this.takenAt = takenAt == null ? "" : takenAt;
        this.subjectLabel = subjectLabel == null ? "" : subjectLabel;
        this.total = Math.max(0, total);
        this.correct = Math.max(0, Math.min(correct, this.total));
        this.seconds = Math.max(0, seconds);
    }

    public double getPercentage() { return total == 0 ? 0 : correct * 100.0 / total; }

    public String getAttemptId() { return attemptId; }

    public String getTakenAt() { return takenAt; }

    public String getSubjectLabel() { return subjectLabel; }

    public int getTotal() { return total; }

    public int getCorrect() { return correct; }

    public int getSeconds() { return seconds; }
}
