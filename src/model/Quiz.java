package model;

import java.time.LocalDate;

import exception.InvalidScoreException;

/** Represents a quiz result. */
public class Quiz extends Assessment {

    public Quiz(String id, String title, String subjectId, String topicId,
                double obtainedMarks, double totalMarks, LocalDate assessmentDate) throws InvalidScoreException {
        super(id, title, subjectId, topicId, obtainedMarks, totalMarks, assessmentDate);
    }

    @Override
    public String getAssessmentType() { return "Quiz"; }
}
