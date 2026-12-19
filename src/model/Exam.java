package model;

import java.time.LocalDate;

import exception.InvalidScoreException;

/** Represents a midterm, final or other exam result. */
public class Exam extends Assessment {
    private final String examCategory;

    public Exam(String id, String title, String subjectId, String topicId,
                double obtainedMarks, double totalMarks, LocalDate assessmentDate,
                String examCategory) throws InvalidScoreException {
        super(id, title, subjectId, topicId, obtainedMarks, totalMarks, assessmentDate);
        this.examCategory = examCategory == null ? "" : examCategory.trim();
    }

    @Override
    public String getAssessmentType() { return "Exam"; }

    public String getExamCategory() { return examCategory; }
}
