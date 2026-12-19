package service;

import java.util.ArrayList;
import java.util.List;

import model.Assessment;
import model.PerformanceRecord;
import model.Student;
import model.Subject;
import model.Topic;
import util.AppConstants;

/**
 * Stateless service that calculates simple-average performance and classifies it.
 * Rules (project-defined): below 50 Weak/High; 50-69 Developing/Medium; 70-79 Good/Low; 80+ Strong/Low.
 */
public class PerformanceAnalyzer {

    public PerformanceAnalyzer() { }

    /**
     * Analyses one topic; if topic is null the whole subject is analysed.
     * Returns null when there are no matching assessments (empty state, never a fake "weak").
     */
    public PerformanceRecord analyzeTopic(String studentId, Subject subject, Topic topic,
                                          List<Assessment> assessments) {
        List<Assessment> relevant = (topic == null)
                ? filterBySubject(assessments, subject.getSubjectId())
                : filterByTopic(assessments, topic.getTopicId());
        if (relevant.isEmpty()) {
            return null;
        }
        double average = calculateAverage(relevant);
        String topicId = topic == null ? "" : topic.getTopicId();
        String topicName = topic == null ? "Overall" : topic.getTopicName();
        return new PerformanceRecord(AppConstants.newId("PR"), subject.getSubjectId(), topicId, average,
                classifyPerformance(average), determinePriority(average), relevant.size())
                .withNames(subject.getSubjectName(), topicName);
    }

    /** Topic records for every topic with data, plus one overall record per subject with data. */
    public List<PerformanceRecord> analyzeStudent(Student student, List<Assessment> assessments) {
        List<PerformanceRecord> records = new ArrayList<>();
        for (Subject subject : student.getSubjects()) {
            for (Topic topic : subject.getTopics()) {
                PerformanceRecord r = analyzeTopic(student.getUserId(), subject, topic, assessments);
                if (r != null) records.add(r);
            }
            PerformanceRecord overall = analyzeTopic(student.getUserId(), subject, null, assessments);
            if (overall != null) records.add(overall);
        }
        return records;
    }

    public double calculateAverage(List<Assessment> assessments) {
        if (assessments == null || assessments.isEmpty()) return 0.0;
        double sum = 0;
        for (Assessment a : assessments) {
            sum += a.calculatePercentage();   // polymorphic call through the parent type
        }
        return sum / assessments.size();
    }

    public String classifyPerformance(double percentage) {
        if (percentage < AppConstants.HIGH_PRIORITY_LIMIT) return AppConstants.LEVEL_WEAK;
        if (percentage < AppConstants.MEDIUM_PRIORITY_LIMIT) return AppConstants.LEVEL_DEVELOPING;
        if (percentage < AppConstants.GOOD_LEVEL_LIMIT) return AppConstants.LEVEL_GOOD;
        return AppConstants.LEVEL_STRONG;
    }

    public String determinePriority(double percentage) {
        if (percentage < AppConstants.HIGH_PRIORITY_LIMIT) return AppConstants.PRIORITY_HIGH;
        if (percentage < AppConstants.MEDIUM_PRIORITY_LIMIT) return AppConstants.PRIORITY_MEDIUM;
        return AppConstants.PRIORITY_LOW;
    }

    public List<Assessment> filterByTopic(List<Assessment> assessments, String topicId) {
        List<Assessment> result = new ArrayList<>();
        for (Assessment a : assessments) {
            if (!topicId.isEmpty() && a.getTopicId().equals(topicId)) result.add(a);
        }
        return result;
    }

    public List<Assessment> filterBySubject(List<Assessment> assessments, String subjectId) {
        List<Assessment> result = new ArrayList<>();
        for (Assessment a : assessments) {
            if (a.getSubjectId().equals(subjectId)) result.add(a);
        }
        return result;
    }
}
