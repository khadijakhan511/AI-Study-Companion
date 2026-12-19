package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A student's plan: a titled group of study sessions. */
public class StudyPlan {
    private final String planId;
    private final String studentId;
    private final String planTitle;
    private final LocalDate createdDate;
    private final List<StudySession> sessions = new ArrayList<>();

    public StudyPlan(String planId, String studentId, String planTitle, LocalDate createdDate) {
        this.planId = planId;
        this.studentId = studentId;
        this.planTitle = planTitle == null ? "Study Plan" : planTitle;
        this.createdDate = createdDate == null ? LocalDate.now() : createdDate;
    }

    public void addSession(StudySession session) {
        if (session == null) {
            throw new IllegalArgumentException("Session cannot be null.");
        }
        sessions.add(session);
    }

    public boolean removeSession(String sessionId) {
        return sessions.removeIf(s -> s.getSessionId().equals(sessionId));
    }

    public List<StudySession> getSessions() { return Collections.unmodifiableList(sessions); }

    public int getCompletedSessionCount() {
        int count = 0;
        for (StudySession s : sessions) {
            if (s.isCompleted()) count++;
        }
        return count;
    }

    public int getPendingSessionCount() { return sessions.size() - getCompletedSessionCount(); }

    public double getCompletionPercentage() {
        return sessions.isEmpty() ? 0.0 : getCompletedSessionCount() * 100.0 / sessions.size();
    }

    public String getPlanId() { return planId; }

    public String getStudentId() { return studentId; }

    public String getPlanTitle() { return planTitle; }

    public LocalDate getCreatedDate() { return createdDate; }
}
