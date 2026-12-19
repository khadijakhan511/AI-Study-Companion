package service;

import model.AnalyticsReport;
import java.util.ArrayList;
import java.util.List;

public class InsightGenerator {

    public String generateSmartTip(AnalyticsReport report) {
        if (report.getOverallScore() < 50.0) {
            return "Aapko basic concepts revise karne ki zaroorat hai. Daily practice time 1 hour barha dein.";
        } else if (report.getOverallScore() < 75.0) {
            return "Achhi progress hai! Apne weak topics par zyada focus karein.";
        } else {
            return "Shandar performance! Aap advanced topics aur mock exams try kar sakte hain.";
        }
    }

    public List<String> getWeakAreasSummary(List<String> weakTopics) {
        List<String> summaryLines = new ArrayList<>();
        if (weakTopics == null || weakTopics.isEmpty()) {
            summaryLines.add("Koi major weak topic nahi mila. Great job!");
        } else {
            for (String topic : weakTopics) {
                summaryLines.add("- " + topic);
            }
        }
        return summaryLines;
    }
}