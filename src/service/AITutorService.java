package service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import model.Goal;
import model.PerformanceRecord;
import model.Recommendation;
import model.StudyPlan;
import util.AppConstants;

/**
 * Rule-based "AI tutor". It reads the student's real data (analysis, plan, goals) and answers
 * with keyword-intent rules. No machine learning or network is used.
 * English and Roman-Urdu keywords are both understood.
 */
public class AITutorService {

    public static final String[] QUICK_PROMPTS = {
            "What are my weak topics?", "How is my performance?", "Show my study plan",
            "Give me a study tip", "How do I prepare for exams?", "Motivate me"
    };

    public String reply(StudyManager m, String input) {
        String q = input == null ? "" : input.toLowerCase(Locale.ROOT).trim();
        String name = firstName(m.getCurrentStudent().getName());
        if (q.isEmpty()) return "Please type a question and I will help, " + name + ".";

        if (has(q, "hello", "hi", "salam", "assalam", "hey")) {
            return "Hello " + name + "! I can analyse your weak topics, explain your study plan, "
                    + "share study techniques or help with exam preparation. What would you like?";
        }
        if (has(q, "weak", "kamzor", "mushkil", "improve", "behtar", "focus")) return weakTopics(m);
        if (has(q, "performance", "average", "score", "marks", "result", "percentage", "grade", "kaisa")) {
            return performance(m);
        }
        if (has(q, "plan", "schedule", "timetable", "session")) return plan(m);
        if (has(q, "goal", "target")) return goals(m);
        if (has(q, "exam", "paper", "test", "prepare", "preparation", "imtihan", "tayari")) return examAdvice();
        if (has(q, "pomodoro", "focus timer", "concentrat", "distract", "dhyan")) {
            return "Try the Pomodoro method: 25 minutes of focused work, a 5 minute break, and a longer "
                    + "break after four rounds. Open the Focus Timer page to run it with one click.";
        }
        if (has(q, "tip", "technique", "method", "how to study", "kaise parh", "study")) return tip(m);
        if (has(q, "flashcard", "revise", "revision", "memor", "yaad")) {
            return "Flashcards work best with active recall: read the question, answer out loud, then flip. "
                    + "Cards you miss should come back the next day (spaced repetition). Use Goals & Flashcards "
                    + "to build a deck for your weakest subject.";
        }
        if (has(q, "motivat", "stress", "tired", "sad", "demotivat", "himmat", "pareshan", "bore")) {
            return "You are doing better than you think, " + name + ". Progress is built from small, consistent "
                    + "sessions - even 20 focused minutes today counts. Pick your smallest pending session and "
                    + "start it now; momentum will do the rest.";
        }
        if (has(q, "thank", "shukriya", "shukria")) return "You're welcome, " + name + "! Keep going.";
        if (has(q, "help", "what can you")) {
            return "Ask me about: weak topics, performance, study plan, goals, exam preparation, study tips, "
                    + "flashcards, Pomodoro focus, or motivation.";
        }
        return "I am a rule-based study assistant, so I may not understand every question. Try asking about "
                + "your weak topics, performance, study plan, goals, exam preparation or a study tip.";
    }

    private String weakTopics(StudyManager m) {
        if (!m.hasAssessments()) return noData();
        List<PerformanceRecord> recs = topicRecords(m);
        if (recs.isEmpty()) recs = new ArrayList<>(m.analyzePerformance());
        recs.sort(Comparator.comparingDouble(PerformanceRecord::getAveragePercentage));
        StringBuilder sb = new StringBuilder("Here are your lowest-scoring areas:\n");
        int shown = 0;
        for (PerformanceRecord r : recs) {
            if (r.getAveragePercentage() >= AppConstants.MEDIUM_PRIORITY_LIMIT || shown == 3) break;
            sb.append("- ").append(label(r)).append(": ").append(String.format("%.1f%%", r.getAveragePercentage()))
                    .append(" (").append(r.getPerformanceLevel()).append(")\n");
            shown++;
        }
        if (shown == 0) return "Great news: none of your topics are below 70%. Keep revising regularly to stay strong.";
        sb.append("Suggestion: schedule a ").append(AppConstants.HIGH_PRIORITY_MINUTES)
                .append("-minute session on the first one, solve practice questions, then re-test yourself.");
        return sb.toString();
    }

    private String performance(StudyManager m) {
        if (!m.hasAssessments()) return noData();
        double avg = m.getOverallAverage();
        String level = avg >= AppConstants.GOOD_LEVEL_LIMIT ? "excellent"
                : avg >= AppConstants.MEDIUM_PRIORITY_LIMIT ? "good"
                : avg >= AppConstants.HIGH_PRIORITY_LIMIT ? "average and improving" : "below target";
        List<PerformanceRecord> recs = topicRecords(m);
        recs.sort(Comparator.comparingDouble(PerformanceRecord::getAveragePercentage));
        String extra = "";
        if (!recs.isEmpty()) {
            PerformanceRecord best = recs.get(recs.size() - 1);
            extra = " Your strongest area is " + label(best) + " at "
                    + String.format("%.1f%%", best.getAveragePercentage()) + ".";
        }
        return String.format("Your overall average across %d assessments is %.1f%%, which is %s.%s",
                m.getAssessments().size(), avg, level, extra);
    }

    private String plan(StudyManager m) {
        StudyPlan p = m.getLatestPlan();
        if (p == null) {
            return "You do not have a study plan yet. Open Study Planner and press Generate Plan; "
                    + "I will schedule High-priority topics first.";
        }
        return String.format("Your plan \"%s\" has %d sessions: %d completed, %d pending (%.0f%% done). "
                        + "Finish the pending High-priority sessions first.",
                p.getPlanTitle(), p.getSessions().size(), p.getCompletedSessionCount(),
                p.getPendingSessionCount(), p.getCompletionPercentage());
    }

    private String goals(StudyManager m) {
        int open = 0, done = 0;
        String next = null;
        for (Goal g : m.getGoals()) {
            if (g.isCompleted()) done++;
            else {
                open++;
                if (next == null) next = g.getTitle() + " (due " + g.getTargetDate() + ")";
            }
        }
        if (open + done == 0) return "You have no goals yet. Set one specific, measurable goal with a date.";
        return "You have " + open + " open and " + done + " completed goals."
                + (next == null ? "" : " Next up: " + next + ".");
    }

    private String examAdvice() {
        return "Exam plan: 1) List topics and rate them Weak/OK/Strong. 2) Spend most time on Weak ones. "
                + "3) Practice past papers under timed conditions. 4) Review mistakes the same day. "
                + "5) Sleep well the night before - memory consolidates during sleep.";
    }

    private String tip(StudyManager m) {
        String[] tips = {
                "Active recall: close the book and write down everything you remember, then check gaps.",
                "Spaced repetition: revise after 1 day, 3 days, 7 days and 14 days.",
                "Feynman technique: explain the topic in simple words as if teaching a friend.",
                "Interleaving: mix different topics in one session instead of one topic for hours.",
                "Pomodoro: 25 minutes focus + 5 minutes break keeps your attention fresh."
        };
        int i = (int) ((System.currentTimeMillis() / 1000) % tips.length);
        return "Study tip: " + tips[i];
    }

    private String noData() {
        return "I have no assessment data yet. Add quiz, assignment or exam results in Assessments "
                + "and I can analyse them.";
    }

    private List<PerformanceRecord> topicRecords(StudyManager m) {
        List<PerformanceRecord> out = new ArrayList<>();
        for (PerformanceRecord r : m.analyzePerformance()) if (!r.getTopicId().isEmpty()) out.add(r);
        return out;
    }

    private String label(PerformanceRecord r) {
        return r.getTopicId().isEmpty() ? r.getSubjectName() : r.getTopicName() + " (" + r.getSubjectName() + ")";
    }

    private boolean has(String q, String... keys) {
        for (String k : keys) if (q.contains(k)) return true;
        return false;
    }

    private String firstName(String full) {
        int i = full.indexOf(' ');
        return i > 0 ? full.substring(0, i) : full;
    }
}
