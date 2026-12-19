package model;

import java.time.LocalDate;

import contracts.Analyzable;
import exception.InvalidScoreException;

/** Abstract parent of Quiz, Assignment and Exam. Holds shared data and validation. */
public abstract class Assessment implements Analyzable {
    private final String id;
    private String title;
    private final String subjectId;
    private final String topicId;
    private double obtainedMarks;
    private final double totalMarks;
    private final LocalDate assessmentDate;

    public Assessment(String id, String title, String subjectId, String topicId,
                      double obtainedMarks, double totalMarks, LocalDate assessmentDate)
            throws InvalidScoreException {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Assessment id cannot be blank.");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Assessment title cannot be blank.");
        }
        if (subjectId == null || subjectId.trim().isEmpty()) {
            throw new IllegalArgumentException("An assessment must belong to a subject.");
        }
        if (assessmentDate == null) {
            throw new IllegalArgumentException("Assessment date is required.");
        }
        this.id = id.trim();
        this.title = title.trim();
        this.subjectId = subjectId.trim();
        this.topicId = topicId == null ? "" : topicId.trim();
        this.obtainedMarks = obtainedMarks;
        this.totalMarks = totalMarks;
        this.assessmentDate = assessmentDate;
        validateMarks();
    }

    @Override
    public double calculatePercentage() {
        return obtainedMarks / totalMarks * 100.0;
    }

    @Override
    public String getAnalysisLabel() {
        return getAssessmentType() + " - " + title;
    }

    /** Rejects NaN/infinite, negative obtained marks, total <= 0 and obtained > total. */
    public final void validateMarks() throws InvalidScoreException {
        check(obtainedMarks, totalMarks);
    }

    private static void check(double obtained, double total) throws InvalidScoreException {
        if (Double.isNaN(obtained) || Double.isInfinite(obtained)
                || Double.isNaN(total) || Double.isInfinite(total)) {
            throw new InvalidScoreException("Marks must be valid finite numbers.");
        }
        if (obtained < 0) {
            throw new InvalidScoreException("Obtained marks cannot be negative.");
        }
        if (total <= 0) {
            throw new InvalidScoreException("Total marks must be greater than zero.");
        }
        if (obtained > total) {
            throw new InvalidScoreException("Obtained marks cannot be greater than total marks.");
        }
    }

    public String getId() { return id; }

    public String getTitle() { return title; }

    public String getSubjectId() { return subjectId; }

    public String getTopicId() { return topicId; }

    public double getObtainedMarks() { return obtainedMarks; }

    public double getTotalMarks() { return totalMarks; }

    public LocalDate getAssessmentDate() { return assessmentDate; }

    public void setObtainedMarks(double marks) throws InvalidScoreException {
        check(marks, totalMarks);
        this.obtainedMarks = marks;
    }

    /** Implemented by each child class (polymorphism). */
    public abstract String getAssessmentType();
}
