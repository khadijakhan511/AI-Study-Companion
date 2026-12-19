package model;

import java.io.Serializable;

public class Flashcard implements Serializable {
    private static final long serialVersionUID = 1L;

    private String flashcardId;
    private String subjectId;
    private String question;
    private String answer;

    public Flashcard(String flashcardId, String subjectId, String question, String answer) {
        this.flashcardId = flashcardId;
        this.subjectId = subjectId;
        this.question = question;
        this.answer = answer;
    }

    public String getFlashcardId() { return flashcardId; }
    public void setFlashcardId(String flashcardId) { this.flashcardId = flashcardId; }

    public String getSubjectId() { return subjectId; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
}