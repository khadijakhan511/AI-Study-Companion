package service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import model.Recommendation;
import model.StudyPlan;
import model.StudySession;
import util.AppConstants;

/** Builds a simple, explainable schedule: one session per recommendation, High priority first. */
public class StudyPlanGenerator {

    public StudyPlanGenerator() { }

    public StudyPlan generatePlan(String studentId, List<Recommendation> recommendations, LocalDate startDate) {
        if (startDate == null) {
            throw new IllegalArgumentException("Start date is required.");
        }
        StudyPlan plan = new StudyPlan(AppConstants.newId("PLAN"), studentId,
                "Study Plan starting " + startDate, LocalDate.now());
        for (StudySession s : createSessions(studentId, recommendations, startDate)) {
            plan.addSession(s);
        }
        return plan;
    }

    public List<StudySession> createSessions(String studentId, List<Recommendation> recommendations,
                                             LocalDate startDate) {
        List<Recommendation> pending = new ArrayList<>();
        for (Recommendation r : recommendations) {
            if (!r.isCompleted()) pending.add(r);
        }
        pending.sort(Comparator.comparingInt(r -> AppConstants.priorityRank(r.getPriority())));

        List<StudySession> sessions = new ArrayList<>();
        Set<String> seen = new HashSet<>();   // prevents duplicate sessions for the same subject/topic
        int index = 0;
        for (Recommendation r : pending) {
            if (!seen.add(r.getSubjectId() + "|" + r.getTopicId())) continue;
            sessions.add(new StudySession(AppConstants.newId("SES"), studentId, r.getSubjectId(), r.getTopicId(),
                    chooseSessionDate(startDate, index), chooseDurationMinutes(r), r.getMessage()));
            index++;
        }
        return sessions;
    }

    public int chooseDurationMinutes(Recommendation recommendation) {
        switch (recommendation.getPriority()) {
            case AppConstants.PRIORITY_HIGH: return AppConstants.HIGH_PRIORITY_MINUTES;
            case AppConstants.PRIORITY_MEDIUM: return AppConstants.MEDIUM_PRIORITY_MINUTES;
            default: return AppConstants.LOW_PRIORITY_MINUTES;
        }
    }

    public LocalDate chooseSessionDate(LocalDate startDate, int sessionIndex) {
        return startDate.plusDays(sessionIndex / AppConstants.SESSIONS_PER_DAY);
    }
}
