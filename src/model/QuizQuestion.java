package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One multiple-choice question of the self-assessment quiz (2 to 4 options, exactly one correct). */
public class QuizQuestion {
    private final String questionId;
    private String subjectId;
    private String topicId;       // "" = whole subject
    private String text;
    private final List<String> options = new ArrayList<>();
    private int correctIndex;
    private String explanation;

    public QuizQuestion(String questionId, String subjectId, String topicId, String text, List<String> options,
                        int correctIndex, String explanation) {
        if (questionId == null || questionId.trim().isEmpty()) throw new IllegalArgumentException("Question id is required.");
        this.questionId = questionId.trim();
        this.subjectId = subjectId == null ? "" : subjectId.trim();
        this.topicId = topicId == null ? "" : topicId.trim();
        if (text == null || text.trim().isEmpty()) throw new IllegalArgumentException("The question text is required.");
        this.text = text.trim();
        if (options == null) throw new IllegalArgumentException("Options are required.");
        for (String o : options) if (o != null && !o.trim().isEmpty()) this.options.add(o.trim());
        if (this.options.size() < 2) throw new IllegalArgumentException("Give at least two answer options.");
        if (correctIndex < 0 || correctIndex >= options.size() || options.get(correctIndex) == null
                || options.get(correctIndex).trim().isEmpty()) {
            throw new IllegalArgumentException("Mark one of the filled-in options as the correct answer.");
        }
        // index may have shifted if blank options were dropped
        String right = options.get(correctIndex).trim();
        this.correctIndex = this.options.indexOf(right);
        this.explanation = explanation == null ? "" : explanation.trim();
    }

    public String getQuestionId() { return questionId; }

    public String getSubjectId() { return subjectId; }

    public String getTopicId() { return topicId; }

    public String getText() { return text; }

    public List<String> getOptions() { return Collections.unmodifiableList(options); }

    public int getCorrectIndex() { return correctIndex; }

    public String getCorrectAnswer() { return options.get(correctIndex); }

    public String getExplanation() { return explanation; }
}
