package service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import model.PerformanceRecord;
import model.Recommendation;
import util.AppConstants;

/** Turns performance records into clear, topic-specific actions using fixed rules. */
public class RecommendationEngine {
    private final PerformanceAnalyzer analyzer;

    public RecommendationEngine() { this(new PerformanceAnalyzer()); }

    public RecommendationEngine(PerformanceAnalyzer analyzer) { this.analyzer = analyzer; }

    public PerformanceAnalyzer getAnalyzer() { return analyzer; }

    public List<Recommendation> generateRecommendations(String studentId, List<PerformanceRecord> records) {
        // Subject-overall records are only used when a subject has no topic-level data.
        Set<String> subjectsWithTopicData = new HashSet<>();
        for (PerformanceRecord r : records) {
            if (!r.getTopicId().isEmpty()) subjectsWithTopicData.add(r.getSubjectId());
        }
        List<Recommendation> result = new ArrayList<>();
        for (PerformanceRecord r : records) {
            if (r.getTopicId().isEmpty() && subjectsWithTopicData.contains(r.getSubjectId())) continue;
            result.add(createRecommendation(studentId, r));
        }
        return sortByPriority(result);
    }

    public Recommendation createRecommendation(String studentId, PerformanceRecord record) {
        return new Recommendation(AppConstants.newId("REC"), studentId, record.getSubjectId(),
                record.getTopicId(), record.getPriorityLevel(), buildMessage(record), buildReason(record));
    }

    public String buildMessage(PerformanceRecord record) {
        String target = target(record);
        switch (record.getPriorityLevel()) {
            case AppConstants.PRIORITY_HIGH:
                return "Revise " + target + ": review the core concepts, solve practice questions and "
                        + "schedule a short review session soon.";
            case AppConstants.PRIORITY_MEDIUM:
                return "Practice more examples of " + target + " and review the mistakes from recent assessments.";
            default:
                if (AppConstants.LEVEL_STRONG.equals(record.getPerformanceLevel())) {
                    return "Maintain your strong performance in " + target + " with periodic revision.";
                }
                return "Keep up regular practice in " + target + " and do a quick revision before the next assessment.";
        }
    }

    public String buildReason(PerformanceRecord record) {
        return String.format("Average score of %.1f%% over %d assessment%s is classified as %s (%s priority).",
                record.getAveragePercentage(), record.getAssessmentCount(),
                record.getAssessmentCount() == 1 ? "" : "s",
                record.getPerformanceLevel(), record.getPriorityLevel());
    }

    public List<Recommendation> sortByPriority(List<Recommendation> recommendations) {
        List<Recommendation> sorted = new ArrayList<>(recommendations);
        sorted.sort(Comparator.comparingInt(r -> AppConstants.priorityRank(r.getPriority())));
        return sorted;
    }

    private String target(PerformanceRecord record) {
        if (record.getTopicId().isEmpty()) {
            return record.getSubjectName() + " (overall)";
        }
        return "\"" + record.getTopicName() + "\" in " + record.getSubjectName();
    }
}
