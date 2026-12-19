package storage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import contracts.FileRepository;
import exception.InvalidScoreException;
import model.Assessment;
import model.Assignment;
import model.Exam;
import model.Quiz;
import model.Student;
import model.StudyPlan;
import model.StudySession;
import model.Subject;
import model.Topic;

/**
 * Pipe-delimited, one-record-per-line storage.
 *
 * students.txt     : S|userId|name|email|semester|program|phone|dob|gender|address|city|institute|roll|guardian|guardianPhone|bio
 *                    SUB|subjectId|name|creditHours        (belongs to the last S line)
 *                    TOP|topicId|subjectId|name|notes
 * assessments.txt  : type|id|title|subjectId|topicId|obtained|total|date|examCategory
 * studyplans.txt   : P|planId|studentId|title|createdDate
 *                    S|sessionId|studentId|subjectId|topicId|date|minutes|task|completed (last P line)
 */
public class TextFileRepository implements FileRepository {
    private final Path dataDirectory;
    private final Path studentsFile;
    private final Path assessmentsFile;
    private final Path studyPlansFile;

    public TextFileRepository(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
        this.studentsFile = dataDirectory.resolve("students.txt");
        this.assessmentsFile = dataDirectory.resolve("assessments.txt");
        this.studyPlansFile = dataDirectory.resolve("studyplans.txt");
    }

    // ---------------- students ----------------

    @Override
    public void saveStudents(List<Student> students) throws IOException {
        try (BufferedWriter w = openWriter(studentsFile)) {
            for (Student st : students) {
                writeLine(w, "S", st.getUserId(), st.getName(), st.getEmail(), st.getSemester(), st.getProgramName(),
                        st.getPhone(), st.getDateOfBirth(), st.getGender(), st.getAddress(), st.getCity(),
                        st.getInstitute(), st.getRollNumber(), st.getGuardianName(), st.getGuardianPhone(), st.getBio());
                for (Subject sub : st.getSubjects()) {
                    writeLine(w, "SUB", sub.getSubjectId(), sub.getSubjectName(), String.valueOf(sub.getCreditHours()));
                    for (Topic t : sub.getTopics()) {
                        writeLine(w, "TOP", t.getTopicId(), t.getSubjectId(), t.getTopicName(), t.getNotes());
                    }
                }
            }
        }
    }

    @Override
    public List<Student> loadStudents() throws IOException {
        List<Student> result = new ArrayList<>();
        Student current = null;
        int lineNo = 0;
        for (String line : readLines(studentsFile)) {
            lineNo++;
            try {
                String[] f = splitRecord(line);
                switch (f[0]) {
                    case "S":
                        need(f, 6);
                        current = new Student(f[1], f[2], f[3], f[4], f[5]);
                        // personal details were added later: older files simply do not have these columns
                        current.setPhone(opt(f, 6));
                        current.setDateOfBirth(opt(f, 7));
                        current.setGender(opt(f, 8));
                        current.setAddress(opt(f, 9));
                        current.setCity(opt(f, 10));
                        current.setInstitute(opt(f, 11));
                        current.setRollNumber(opt(f, 12));
                        current.setGuardianName(opt(f, 13));
                        current.setGuardianPhone(opt(f, 14));
                        current.setBio(opt(f, 15));
                        result.add(current);
                        break;
                    case "SUB":
                        need(f, 4);
                        if (current == null) throw new IllegalArgumentException("Subject before student");
                        current.addSubject(new Subject(f[1], f[2], Integer.parseInt(f[3])));
                        break;
                    case "TOP":
                        need(f, 5);
                        if (current == null) throw new IllegalArgumentException("Topic before student");
                        Subject s = current.findSubject(f[2]);
                        if (s == null) throw new IllegalArgumentException("Unknown subject " + f[2]);
                        s.addTopic(new Topic(f[1], f[2], f[3], f[4]));
                        break;
                    default:
                        throw new IllegalArgumentException("Unknown record type '" + f[0] + "'");
                }
            } catch (RuntimeException e) {
                throw new IOException("Corrupted students file at line " + lineNo + ": " + e.getMessage(), e);
            }
        }
        return result;
    }

    // ---------------- assessments ----------------

    @Override
    public void saveAssessments(List<Assessment> assessments) throws IOException {
        try (BufferedWriter w = openWriter(assessmentsFile)) {
            for (Assessment a : assessments) {
                String extra = (a instanceof Exam) ? ((Exam) a).getExamCategory() : "";
                writeLine(w, a.getAssessmentType(), a.getId(), a.getTitle(), a.getSubjectId(), a.getTopicId(),
                        String.valueOf(a.getObtainedMarks()), String.valueOf(a.getTotalMarks()),
                        a.getAssessmentDate().toString(), extra);
            }
        }
    }

    @Override
    public List<Assessment> loadAssessments() throws IOException {
        List<Assessment> result = new ArrayList<>();
        int lineNo = 0;
        for (String line : readLines(assessmentsFile)) {
            lineNo++;
            try {
                String[] f = splitRecord(line);
                need(f, 8);
                double obtained = Double.parseDouble(f[5]);
                double total = Double.parseDouble(f[6]);
                LocalDate date = LocalDate.parse(f[7]);
                String extra = f.length > 8 ? f[8] : "";
                switch (f[0]) {
                    case "Quiz":
                        result.add(new Quiz(f[1], f[2], f[3], f[4], obtained, total, date));
                        break;
                    case "Assignment":
                        result.add(new Assignment(f[1], f[2], f[3], f[4], obtained, total, date));
                        break;
                    case "Exam":
                        result.add(new Exam(f[1], f[2], f[3], f[4], obtained, total, date, extra));
                        break;
                    default:
                        throw new IllegalArgumentException("Unknown assessment type '" + f[0] + "'");
                }
            } catch (InvalidScoreException | RuntimeException e) {
                throw new IOException("Corrupted assessments file at line " + lineNo + ": " + e.getMessage(), e);
            }
        }
        return result;
    }

    // ---------------- study plans ----------------

    @Override
    public void saveStudyPlans(List<StudyPlan> plans) throws IOException {
        try (BufferedWriter w = openWriter(studyPlansFile)) {
            for (StudyPlan p : plans) {
                writeLine(w, "P", p.getPlanId(), p.getStudentId(), p.getPlanTitle(), p.getCreatedDate().toString());
                for (StudySession s : p.getSessions()) {
                    writeLine(w, "S", s.getSessionId(), s.getStudentId(), s.getSubjectId(), s.getTopicId(),
                            s.getSessionDate().toString(), String.valueOf(s.getDurationMinutes()),
                            s.getTaskDescription(), String.valueOf(s.isCompleted()));
                }
            }
        }
    }

    @Override
    public List<StudyPlan> loadStudyPlans() throws IOException {
        List<StudyPlan> result = new ArrayList<>();
        StudyPlan current = null;
        int lineNo = 0;
        for (String line : readLines(studyPlansFile)) {
            lineNo++;
            try {
                String[] f = splitRecord(line);
                switch (f[0]) {
                    case "P":
                        need(f, 5);
                        current = new StudyPlan(f[1], f[2], f[3], LocalDate.parse(f[4]));
                        result.add(current);
                        break;
                    case "S":
                        need(f, 9);
                        if (current == null) throw new IllegalArgumentException("Session before plan");
                        StudySession s = new StudySession(f[1], f[2], f[3], f[4], LocalDate.parse(f[5]),
                                Integer.parseInt(f[6]), f[7]);
                        s.setCompleted(Boolean.parseBoolean(f[8]));
                        current.addSession(s);
                        break;
                    default:
                        throw new IllegalArgumentException("Unknown record type '" + f[0] + "'");
                }
            } catch (RuntimeException e) {
                throw new IOException("Corrupted study plan file at line " + lineNo + ": " + e.getMessage(), e);
            }
        }
        return result;
    }

    // ---------------- helpers ----------------

    /** Escapes backslash, pipe and line breaks so a field can never break the record format. */
    public String escapeField(String value) {
        if (value == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : value.toCharArray()) {
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '|': sb.append("\\p"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Splits one saved line into its (unescaped) fields. */
    public String[] splitRecord(String line) {
        String[] parts = line.split("\\|", -1);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = unescape(parts[i]);
        }
        return parts;
    }

    private String unescape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                switch (n) {
                    case 'p': sb.append('|'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    default: sb.append(n);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private void writeLine(BufferedWriter w, String... fields) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append('|');
            sb.append(escapeField(fields[i]));
        }
        w.write(sb.toString());
        w.newLine();
    }

    private BufferedWriter openWriter(Path file) throws IOException {
        Files.createDirectories(dataDirectory);
        return new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file.toFile()), StandardCharsets.UTF_8));
    }

    /** Returns non-blank lines; a missing file is a safe empty state. */
    private List<String> readLines(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        File f = file.toFile();
        if (!f.exists()) return lines;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.trim().isEmpty()) lines.add(line);
            }
        }
        return lines;
    }

    /** Optional column: empty when an older file does not have it. */
    private String opt(String[] f, int index) {
        return index < f.length ? f[index] : "";
    }

    private void need(String[] fields, int count) {
        if (fields.length < count) {
            throw new IllegalArgumentException("expected " + count + " fields but found " + fields.length);
        }
    }
}
