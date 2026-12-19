package model;

/** One study topic inside a subject. */
public class Topic {
    private final String topicId;
    private final String subjectId;
    private String topicName;
    private String notes;

    public Topic(String topicId, String subjectId, String topicName, String notes) {
        this.topicId = topicId == null ? "" : topicId.trim();
        this.subjectId = subjectId == null ? "" : subjectId.trim();
        setTopicName(topicName);
        setNotes(notes);
    }

    public String getTopicId() { return topicId; }

    public String getSubjectId() { return subjectId; }

    public String getTopicName() { return topicName; }

    public String getNotes() { return notes; }

    public void setTopicName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Topic name cannot be blank.");
        }
        this.topicName = name.trim();
    }

    public void setNotes(String notes) { this.notes = notes == null ? "" : notes.trim(); }

    @Override
    public String toString() { return topicName; }
}
