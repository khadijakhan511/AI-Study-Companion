package model;

/** Result of analysing one topic (or a whole subject when topicId is blank). */
public class PerformanceRecord {
    private final String recordId;
    private final String subjectId;
    private final String topicId;
    private final double averagePercentage;
    private final String performanceLevel;
    private final String priorityLevel;
    private final int assessmentCount;
    private String subjectName = "";
    private String topicName = "";

    public PerformanceRecord(String recordId, String subjectId, String topicId, double averagePercentage,
                             String performanceLevel, String priorityLevel, int assessmentCount) {
        this.recordId = recordId;
        this.subjectId = subjectId;
        this.topicId = topicId == null ? "" : topicId;
        this.averagePercentage = averagePercentage;
        this.performanceLevel = performanceLevel;
        this.priorityLevel = priorityLevel;
        this.assessmentCount = assessmentCount;
    }

    /** Attaches readable names so reports and messages can mention them. */
    public PerformanceRecord withNames(String subjectName, String topicName) {
        this.subjectName = subjectName == null ? "" : subjectName;
        this.topicName = topicName == null ? "" : topicName;
        return this;
    }

    public String getRecordId() { return recordId; }

    public String getSubjectId() { return subjectId; }

    public String getTopicId() { return topicId; }

    public double getAveragePercentage() { return averagePercentage; }

    public String getPerformanceLevel() { return performanceLevel; }

    public String getPriorityLevel() { return priorityLevel; }

    public int getAssessmentCount() { return assessmentCount; }

    public String getSubjectName() { return subjectName; }

    public String getTopicName() { return topicName; }

    public String getSummary() {
        String target = topicId.isEmpty() ? subjectName + " (overall)" : subjectName + " / " + topicName;
        return String.format("%s: %.1f%% - %s, %s priority (%d assessment%s)", target, averagePercentage,
                performanceLevel, priorityLevel, assessmentCount, assessmentCount == 1 ? "" : "s");
    }
}
