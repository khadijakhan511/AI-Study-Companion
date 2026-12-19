package model;

/** One actionable study suggestion. */
public class Recommendation {
    private final String recommendationId;
    private final String studentId;
    private final String subjectId;
    private final String topicId;
    private final String priority;
    private final String message;
    private final String reason;
    private boolean completed;

    public Recommendation(String recommendationId, String studentId, String subjectId, String topicId,
                          String priority, String message, String reason) {
        this.recommendationId = recommendationId;
        this.studentId = studentId;
        this.subjectId = subjectId;
        this.topicId = topicId == null ? "" : topicId;
        this.priority = priority;
        this.message = message;
        this.reason = reason;
    }

    public String getRecommendationId() { return recommendationId; }

    public String getStudentId() { return studentId; }

    public String getSubjectId() { return subjectId; }

    public String getTopicId() { return topicId; }

    public String getPriority() { return priority; }

    public String getMessage() { return message; }

    public String getReason() { return reason; }

    public boolean isCompleted() { return completed; }

    public void markCompleted() { this.completed = true; }

    public void setCompleted(boolean completed) { this.completed = completed; }

    @Override
    public String toString() { return "[" + priority + "] " + message; }
}
