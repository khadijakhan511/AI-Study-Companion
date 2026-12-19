package model;

import java.time.LocalDate;

import exception.InvalidScoreException;

/** Represents an assignment result. */
public class Assignment extends Assessment {

    public Assignment(String id, String title, String subjectId, String topicId,
                      double obtainedMarks, double totalMarks, LocalDate assessmentDate) throws InvalidScoreException {
        super(id, title, subjectId, topicId, obtainedMarks, totalMarks, assessmentDate);
    }

    @Override
    public String getAssessmentType() { return "Assignment"; }
}
