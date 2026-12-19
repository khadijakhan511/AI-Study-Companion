package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A subject groups its topics. */
public class Subject {
    private final String subjectId;
    private String subjectName;
    private int creditHours;
    private final List<Topic> topics = new ArrayList<>();

    public Subject(String subjectId, String subjectName, int creditHours) {
        if (subjectId == null || subjectId.trim().isEmpty()) {
            throw new IllegalArgumentException("Subject id cannot be blank.");
        }
        this.subjectId = subjectId.trim();
        setSubjectName(subjectName);
        setCreditHours(creditHours);
    }

    public void addTopic(Topic topic) {
        if (topic == null) {
            throw new IllegalArgumentException("Topic cannot be null.");
        }
        if (findTopic(topic.getTopicId()) == null) {
            topics.add(topic);
        }
    }

    public boolean removeTopic(String topicId) {
        return topics.removeIf(t -> t.getTopicId().equals(topicId));
    }

    public Topic findTopic(String topicId) {
        for (Topic t : topics) {
            if (t.getTopicId().equals(topicId)) return t;
        }
        return null;
    }

    public List<Topic> getTopics() { return Collections.unmodifiableList(topics); }

    public String getSubjectId() { return subjectId; }

    public String getSubjectName() { return subjectName; }

    public int getCreditHours() { return creditHours; }

    public void setSubjectName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Subject name cannot be blank.");
        }
        this.subjectName = name.trim();
    }

    public void setCreditHours(int hours) {
        if (hours < 0 || hours > 12) {
            throw new IllegalArgumentException("Credit hours must be between 0 and 12.");
        }
        this.creditHours = hours;
    }

    @Override
    public String toString() { return subjectName; }
}
