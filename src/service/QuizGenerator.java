package service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import model.Flashcard;
import model.QuizQuestion;

/** Builds a quiz from the student's own question bank and/or flashcards (flashcard answers become the options). */
public final class QuizGenerator {
    public static final int SOURCE_BANK = 0, SOURCE_FLASHCARDS = 1, SOURCE_BOTH = 2;

    private QuizGenerator() { }

    /**
     * @param subjectId "" for every subject
     * @param topicId   "" for every topic (only question-bank items carry a topic)
     */
    public static List<QuizQuestion> build(List<QuizQuestion> bank, List<Flashcard> cards, String subjectId,
                                           String topicId, int source, int count, Random rnd) {
        List<QuizQuestion> pool = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (source != SOURCE_FLASHCARDS) {
            for (QuizQuestion q : bank) {
                if (!subjectId.isEmpty() && !q.getSubjectId().equals(subjectId)) continue;
                if (!topicId.isEmpty() && !q.getTopicId().equals(topicId)) continue;
                if (seen.add(q.getText().toLowerCase())) pool.add(shuffled(q, rnd));
            }
        }
        if (source != SOURCE_BANK && topicId.isEmpty()) {
            for (Flashcard c : cards) {
                if (!subjectId.isEmpty() && !c.getSubjectId().equals(subjectId)) continue;
                if (!seen.add(c.getQuestion().toLowerCase())) continue;
                QuizQuestion q = fromFlashcard(c, cards, rnd);
                if (q != null) pool.add(q);
            }
        }
        Collections.shuffle(pool, rnd);
        return new ArrayList<>(pool.subList(0, Math.min(Math.max(1, count), pool.size())));
    }

    /** How many questions a quiz with these filters could contain (used to cap the spinner). */
    public static int available(List<QuizQuestion> bank, List<Flashcard> cards, String subjectId, String topicId,
                                int source) {
        return build(bank, cards, subjectId, topicId, source, Integer.MAX_VALUE / 2, new Random(1)).size();
    }

    private static QuizQuestion fromFlashcard(Flashcard card, List<Flashcard> all, Random rnd) {
        List<String> same = new ArrayList<>(), other = new ArrayList<>();
        for (Flashcard c : all) {
            if (c == card || c.getAnswer().equalsIgnoreCase(card.getAnswer())) continue;
            (c.getSubjectId().equals(card.getSubjectId()) ? same : other).add(c.getAnswer());
        }
        Collections.shuffle(same, rnd);
        Collections.shuffle(other, rnd);
        List<String> wrong = new ArrayList<>();
        Set<String> used = new HashSet<>();
        used.add(card.getAnswer().toLowerCase());
        for (List<String> src : java.util.Arrays.asList(same, other)) {
            for (String a : src) {
                if (wrong.size() >= 3) break;
                if (used.add(a.toLowerCase())) wrong.add(a);
            }
        }
        if (wrong.isEmpty()) return null;   // a single card cannot make a multiple-choice question
        List<String> options = new ArrayList<>(wrong);
        options.add(card.getAnswer());
        Collections.shuffle(options, rnd);
        return new QuizQuestion("GEN-" + card.getFlashcardId(), card.getSubjectId(), "", card.getQuestion(),
                options, options.indexOf(card.getAnswer()), "Answer from your flashcard: " + card.getAnswer());
    }

    private static QuizQuestion shuffled(QuizQuestion q, Random rnd) {
        List<String> options = new ArrayList<>(q.getOptions());
        String right = q.getCorrectAnswer();
        Collections.shuffle(options, rnd);
        return new QuizQuestion(q.getQuestionId(), q.getSubjectId(), q.getTopicId(), q.getText(), options,
                options.indexOf(right), q.getExplanation());
    }
}
