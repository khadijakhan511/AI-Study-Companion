package model;

import java.io.Serializable;
import java.util.List;

public class AnalyticsReport implements Serializable {
    private static final long serialVersionUID = 1L;

    private String studentId;
    private double overallScore;
    private List<String> weakTopics;
    private String aiSuggestedTip;

    public AnalyticsReport(String studentId, double overallScore, List<String> weakTopics, String aiSuggestedTip) {
        this.studentId = studentId;
        this.overallScore = overallScore;
        this.weakTopics = weakTopics;
        this.aiSuggestedTip = aiSuggestedTip;
    }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public double getOverallScore() { return overallScore; }
    public void setOverallScore(double overallScore) { this.overallScore = overallScore; }

    public List<String> getWeakTopics() { return weakTopics; }
    public void setWeakTopics(List<String> weakTopics) { this.weakTopics = weakTopics; }

    public String getAiSuggestedTip() { return aiSuggestedTip; }
    public void setAiSuggestedTip(String aiSuggestedTip) { this.aiSuggestedTip = aiSuggestedTip; }
}