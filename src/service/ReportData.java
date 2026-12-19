package service;

import java.util.ArrayList;
import java.util.List;

/** Plain snapshot of everything a report shows (built by StudyManager, written by ReportGenerator). */
public final class ReportData {
    public String studentName = "", email = "", program = "", semester = "", generatedOn = "";
    public double overallAverage;
    public int assessmentCount, strongCount, weakCount;
    public final List<SubjectRow> subjects = new ArrayList<>();
    public final List<AssessmentRow> assessments = new ArrayList<>();
    public final List<TopicRow> topics = new ArrayList<>();
    public final List<RecommendationRow> recommendations = new ArrayList<>();

    public static final class SubjectRow {
        public final String name;
        public final double average;
        public final int count;

        public SubjectRow(String name, double average, int count) {
            this.name = name;
            this.average = average;
            this.count = count;
        }
    }

    public static final class AssessmentRow {
        public final String type, title, subject, topic, date, level;
        public final double obtained, total, percentage;

        public AssessmentRow(String type, String title, String subject, String topic, String date,
                             double obtained, double total, double percentage, String level) {
            this.type = type;
            this.title = title;
            this.subject = subject;
            this.topic = topic;
            this.date = date;
            this.obtained = obtained;
            this.total = total;
            this.percentage = percentage;
            this.level = level;
        }
    }

    public static final class TopicRow {
        public final String subject, topic, level, priority;
        public final double average;
        public final int count;

        public TopicRow(String subject, String topic, double average, String level, String priority, int count) {
            this.subject = subject;
            this.topic = topic;
            this.average = average;
            this.level = level;
            this.priority = priority;
            this.count = count;
        }
    }

    public static final class RecommendationRow {
        public final String priority, message, reason;
        public final boolean completed;

        public RecommendationRow(String priority, String message, String reason, boolean completed) {
            this.priority = priority;
            this.message = message;
            this.reason = reason;
            this.completed = completed;
        }
    }
}
