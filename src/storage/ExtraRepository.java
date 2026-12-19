package storage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import model.AIChatMessage;
import model.Deadline;
import model.Flashcard;
import model.Goal;
import model.QuizAttempt;
import model.QuizQuestion;
import model.StudyDocument;
import model.UserPreferences;

/** Persists the "extra" features: goals, flashcards, AI chat history, preferences and uploaded documents. */
public class ExtraRepository {
    private final Path dir;

    public ExtraRepository(Path dir) throws IOException {
        this.dir = dir;
        Files.createDirectories(dir);
    }

    public void saveGoals(List<Goal> goals) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Goal g : goals) {
            lines.add(PipeFormat.join(g.getGoalId(), g.getTitle(), g.getTargetDate(), String.valueOf(g.isCompleted())));
        }
        write("goals.txt", lines);
    }

    public List<Goal> loadGoals() throws IOException {
        List<Goal> result = new ArrayList<>();
        for (String line : read("goals.txt")) {
            String[] f = PipeFormat.split(line);
            if (f.length >= 4) result.add(new Goal(f[0], f[1], f[2], Boolean.parseBoolean(f[3])));
        }
        return result;
    }

    public void saveFlashcards(List<Flashcard> cards) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Flashcard c : cards) {
            lines.add(PipeFormat.join(c.getFlashcardId(), c.getSubjectId(), c.getQuestion(), c.getAnswer()));
        }
        write("flashcards.txt", lines);
    }

    public List<Flashcard> loadFlashcards() throws IOException {
        List<Flashcard> result = new ArrayList<>();
        for (String line : read("flashcards.txt")) {
            String[] f = PipeFormat.split(line);
            if (f.length >= 4) result.add(new Flashcard(f[0], f[1], f[2], f[3]));
        }
        return result;
    }

    public void saveChat(List<AIChatMessage> chat) throws IOException {
        List<String> lines = new ArrayList<>();
        int from = Math.max(0, chat.size() - 200);   // keep the last 200 messages
        for (int i = from; i < chat.size(); i++) {
            AIChatMessage m = chat.get(i);
            lines.add(PipeFormat.join(m.getSender(), m.getMessage(), m.getTimestamp()));
        }
        write("chat.txt", lines);
    }

    public List<AIChatMessage> loadChat() throws IOException {
        List<AIChatMessage> result = new ArrayList<>();
        for (String line : read("chat.txt")) {
            String[] f = PipeFormat.split(line);
            if (f.length >= 3) result.add(new AIChatMessage(f[0], f[1], f[2]));
        }
        return result;
    }

    /** First four fields are fixed (older versions); everything after them is stored as key=value pairs. */
    public void savePreferences(UserPreferences p) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(PipeFormat.join(p.getStudentId(), String.valueOf(p.getDailyTargetHours()),
                p.getPreferredStudyTime(), String.valueOf(p.isNotificationsEnabled()),
                "theme=" + p.getTheme(),
                "soundEnabled=" + p.isSoundEnabled(),
                "clickSounds=" + p.isClickSounds(),
                "alarmEnabled=" + p.isAlarmEnabled(),
                "quizSounds=" + p.isQuizSounds(),
                "volume=" + p.getVolume(),
                "alarmRepeats=" + p.getAlarmRepeats(),
                "clickStyle=" + p.getClickStyle(),
                "alarmSound=" + p.getAlarmSound(),
                "focusMinutes=" + p.getFocusMinutes(),
                "shortBreak=" + p.getShortBreakMinutes(),
                "longBreak=" + p.getLongBreakMinutes(),
                "roundsBeforeLong=" + p.getRoundsBeforeLongBreak(),
                "autoStartNext=" + p.isAutoStartNext(),
                "deadlineAlerts=" + p.isDeadlineAlerts(),
                "dueSoonDays=" + p.getDueSoonDays()));
        write("preferences.txt", lines);
    }

    public UserPreferences loadPreferences(String studentId) throws IOException {
        for (String line : read("preferences.txt")) {
            String[] f = PipeFormat.split(line);
            if (f.length >= 4) {
                try {
                    UserPreferences p = new UserPreferences(f[0], Integer.parseInt(f[1]), f[2], Boolean.parseBoolean(f[3]));
                    Map<String, String> kv = new LinkedHashMap<>();
                    for (int i = 4; i < f.length; i++) {
                        int eq = f[i].indexOf('=');
                        if (eq > 0) kv.put(f[i].substring(0, eq), f[i].substring(eq + 1));
                    }
                    applyExtras(p, kv);
                    return p;
                } catch (NumberFormatException ignored) {
                    // fall through to defaults
                }
            }
        }
        return new UserPreferences(studentId, 2, "Evening", true);
    }

    private static void applyExtras(UserPreferences p, Map<String, String> kv) {
        if (kv.containsKey("theme")) p.setTheme(kv.get("theme"));
        if (kv.containsKey("soundEnabled")) p.setSoundEnabled(Boolean.parseBoolean(kv.get("soundEnabled")));
        if (kv.containsKey("clickSounds")) p.setClickSounds(Boolean.parseBoolean(kv.get("clickSounds")));
        if (kv.containsKey("alarmEnabled")) p.setAlarmEnabled(Boolean.parseBoolean(kv.get("alarmEnabled")));
        if (kv.containsKey("quizSounds")) p.setQuizSounds(Boolean.parseBoolean(kv.get("quizSounds")));
        if (kv.containsKey("clickStyle")) p.setClickStyle(kv.get("clickStyle"));
        if (kv.containsKey("alarmSound")) p.setAlarmSound(kv.get("alarmSound"));
        if (kv.containsKey("autoStartNext")) p.setAutoStartNext(Boolean.parseBoolean(kv.get("autoStartNext")));
        if (kv.containsKey("deadlineAlerts")) p.setDeadlineAlerts(Boolean.parseBoolean(kv.get("deadlineAlerts")));
        try {
            if (kv.containsKey("volume")) p.setVolume(Integer.parseInt(kv.get("volume")));
            if (kv.containsKey("alarmRepeats")) p.setAlarmRepeats(Integer.parseInt(kv.get("alarmRepeats")));
            if (kv.containsKey("focusMinutes")) p.setFocusMinutes(Integer.parseInt(kv.get("focusMinutes")));
            if (kv.containsKey("shortBreak")) p.setShortBreakMinutes(Integer.parseInt(kv.get("shortBreak")));
            if (kv.containsKey("longBreak")) p.setLongBreakMinutes(Integer.parseInt(kv.get("longBreak")));
            if (kv.containsKey("roundsBeforeLong")) p.setRoundsBeforeLongBreak(Integer.parseInt(kv.get("roundsBeforeLong")));
            if (kv.containsKey("dueSoonDays")) p.setDueSoonDays(Integer.parseInt(kv.get("dueSoonDays")));
        } catch (NumberFormatException ignored) {
            // keep the defaults for damaged numbers
        }
    }

    // ---------- deadlines ----------

    public void saveDeadlines(List<Deadline> list) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Deadline d : list) {
            lines.add(PipeFormat.join(d.getDeadlineId(), d.getTitle(), d.getSubjectId(), d.getType(),
                    d.getDueDate().toString(), d.getNotes(), String.valueOf(d.isCompleted())));
        }
        write("deadlines.txt", lines);
    }

    public List<Deadline> loadDeadlines() throws IOException {
        List<Deadline> result = new ArrayList<>();
        for (String line : read("deadlines.txt")) {
            String[] f = PipeFormat.split(line);
            if (f.length < 7) continue;
            try {
                result.add(new Deadline(f[0], f[1], f[2], f[3], LocalDate.parse(f[4]), f[5], Boolean.parseBoolean(f[6])));
            } catch (RuntimeException ignored) {
                // skip a damaged line
            }
        }
        return result;
    }

    // ---------- self-assessment quiz ----------

    public void saveQuizQuestions(List<QuizQuestion> list) throws IOException {
        List<String> lines = new ArrayList<>();
        for (QuizQuestion q : list) {
            List<String> f = new ArrayList<>();
            f.add(q.getQuestionId());
            f.add(q.getSubjectId());
            f.add(q.getTopicId());
            f.add(q.getText());
            f.add(String.valueOf(q.getCorrectIndex()));
            f.add(q.getExplanation());
            f.addAll(q.getOptions());
            lines.add(PipeFormat.join(f.toArray(new String[0])));
        }
        write("quizbank.txt", lines);
    }

    public List<QuizQuestion> loadQuizQuestions() throws IOException {
        List<QuizQuestion> result = new ArrayList<>();
        for (String line : read("quizbank.txt")) {
            String[] f = PipeFormat.split(line);
            if (f.length < 8) continue;
            try {
                List<String> options = new ArrayList<>();
                for (int i = 6; i < f.length; i++) options.add(f[i]);
                result.add(new QuizQuestion(f[0], f[1], f[2], f[3], options, Integer.parseInt(f[4]), f[5]));
            } catch (RuntimeException ignored) {
                // skip a damaged line
            }
        }
        return result;
    }

    public void saveQuizAttempts(List<QuizAttempt> list) throws IOException {
        List<String> lines = new ArrayList<>();
        int from = Math.max(0, list.size() - 200);   // keep the last 200 attempts
        for (int i = from; i < list.size(); i++) {
            QuizAttempt a = list.get(i);
            lines.add(PipeFormat.join(a.getAttemptId(), a.getTakenAt(), a.getSubjectLabel(),
                    String.valueOf(a.getTotal()), String.valueOf(a.getCorrect()), String.valueOf(a.getSeconds())));
        }
        write("quizattempts.txt", lines);
    }

    public List<QuizAttempt> loadQuizAttempts() throws IOException {
        List<QuizAttempt> result = new ArrayList<>();
        for (String line : read("quizattempts.txt")) {
            String[] f = PipeFormat.split(line);
            if (f.length < 6) continue;
            try {
                result.add(new QuizAttempt(f[0], f[1], f[2], Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                        Integer.parseInt(f[5])));
            } catch (NumberFormatException ignored) {
                // skip a damaged line
            }
        }
        return result;
    }

    // ---------- focus log (one line per day: date|minutes|rounds) ----------

    public void saveFocusLog(Map<String, int[]> log) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, int[]> e : log.entrySet()) {
            lines.add(PipeFormat.join(e.getKey(), String.valueOf(e.getValue()[0]), String.valueOf(e.getValue()[1])));
        }
        write("focuslog.txt", lines);
    }

    public Map<String, int[]> loadFocusLog() throws IOException {
        Map<String, int[]> result = new LinkedHashMap<>();
        for (String line : read("focuslog.txt")) {
            String[] f = PipeFormat.split(line);
            if (f.length < 3) continue;
            try {
                result.put(f[0], new int[] {Integer.parseInt(f[1]), Integer.parseInt(f[2])});
            } catch (NumberFormatException ignored) {
                // skip a damaged line
            }
        }
        return result;
    }

    // ---------- documents (files the student uploads) ----------

    private static final String DOCS_DIR = "documents";

    public void saveDocuments(List<StudyDocument> docs) throws IOException {
        List<String> lines = new ArrayList<>();
        for (StudyDocument d : docs) {
            lines.add(PipeFormat.join(d.getDocumentId(), d.getDisplayName(), d.getStoredName(), d.getSubjectId(),
                    d.getCategory(), String.valueOf(d.getSizeBytes()), d.getUploadedAt()));
        }
        write("documents.txt", lines);
    }

    public List<StudyDocument> loadDocuments() throws IOException {
        List<StudyDocument> result = new ArrayList<>();
        for (String line : read("documents.txt")) {
            String[] f = PipeFormat.split(line);
            if (f.length < 7) continue;
            try {
                result.add(new StudyDocument(f[0], f[1], f[2], f[3], f[4], Long.parseLong(f[5]), f[6]));
            } catch (IllegalArgumentException ignored) {
                // skip a damaged line
            }
        }
        return result;
    }

    /** Copies a file into this account's documents folder and returns the stored file name. */
    public String storeDocument(Path source, String documentId) throws IOException {
        Path folder = dir.resolve(DOCS_DIR);
        Files.createDirectories(folder);
        String clean = source.getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
        String stored = documentId + "_" + clean;
        Files.copy(source, folder.resolve(stored), StandardCopyOption.REPLACE_EXISTING);
        return stored;
    }

    public Path documentPath(String storedName) {
        return dir.resolve(DOCS_DIR).resolve(storedName).normalize();
    }

    public void deleteDocumentFile(String storedName) throws IOException {
        Files.deleteIfExists(documentPath(storedName));
    }

    private void write(String name, List<String> lines) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(dir.resolve(name), StandardCharsets.UTF_8)) {
            for (String l : lines) {
                w.write(l);
                w.newLine();
            }
        }
    }

    private List<String> read(String name) throws IOException {
        List<String> lines = new ArrayList<>();
        Path p = dir.resolve(name);
        if (!Files.exists(p)) return lines;
        try (BufferedReader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            String l;
            while ((l = r.readLine()) != null) if (!l.trim().isEmpty()) lines.add(l);
        }
        return lines;
    }
}
