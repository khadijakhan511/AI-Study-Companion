package service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import contracts.FileRepository;
import exception.InvalidScoreException;
import model.Assessment;
import model.AIChatMessage;
import model.Assignment;
import model.Deadline;
import model.Flashcard;
import model.QuizAttempt;
import model.QuizQuestion;
import model.Goal;
import model.UserPreferences;
import storage.ExtraRepository;
import model.Exam;
import model.PerformanceRecord;
import model.Quiz;
import model.Recommendation;
import model.Student;
import model.StudyPlan;
import model.StudySession;
import model.StudyDocument;
import model.Subject;
import model.Topic;
import util.AppConstants;

/** Facade used by the whole GUI: coordinates model, analysis, recommendations, planning and storage. */
public class StudyManager {
    private Student currentStudent;
    private final List<Assessment> assessments = new ArrayList<>();
    private List<Recommendation> recommendations = new ArrayList<>();
    private final List<StudyPlan> studyPlans = new ArrayList<>();
    private List<PerformanceRecord> latestRecords = new ArrayList<>();

    private final PerformanceAnalyzer analyzer;
    private final RecommendationEngine recommendationEngine;
    private final StudyPlanGenerator studyPlanGenerator;
    private final ReportGenerator reportGenerator;
    private final FileRepository repository;
    private ExtraRepository extraRepository;
    private final List<Goal> goals = new ArrayList<>();
    private final List<Flashcard> flashcards = new ArrayList<>();
    private final List<AIChatMessage> chatHistory = new ArrayList<>();
    private final List<StudyDocument> documents = new ArrayList<>();
    private final List<Deadline> deadlines = new ArrayList<>();
    private final List<QuizQuestion> quizQuestions = new ArrayList<>();
    private final List<QuizAttempt> quizAttempts = new ArrayList<>();
    private final java.util.Map<String, int[]> focusLog = new java.util.LinkedHashMap<>();   // date -> {minutes, rounds}
    private UserPreferences preferences;
    private java.nio.file.Path dataDirectory;

    public StudyManager(Student currentStudent, FileRepository repository) {
        this.currentStudent = currentStudent;
        this.repository = repository;
        this.analyzer = new PerformanceAnalyzer();
        this.recommendationEngine = new RecommendationEngine(analyzer);
        this.studyPlanGenerator = new StudyPlanGenerator();
        this.reportGenerator = new ReportGenerator();
    }

    // ---------- profile / subjects / topics ----------

    public Student getCurrentStudent() { return currentStudent; }

    public void updateProfile(String name, String email, String semester, String program) {
        currentStudent.setName(name);
        currentStudent.setEmail(email);
        currentStudent.setSemester(semester);
        currentStudent.setProgramName(program);
    }

    /** Applies a fully validated draft (name, e-mail, semester, program and all personal details) in one step. */
    public void updateProfile(Student draft) {
        currentStudent.copyProfileFrom(draft);
    }

    /** Folder of the signed-in student (data/&lt;id&gt;); the profile picture lives here. */
    public java.nio.file.Path getDataDirectory() { return dataDirectory; }

    public void setDataDirectory(java.nio.file.Path dataDirectory) { this.dataDirectory = dataDirectory; }

    public Subject addSubject(String name, int creditHours) {
        Subject subject = new Subject(AppConstants.newId("SUB"), name, creditHours);
        currentStudent.addSubject(subject);
        return subject;
    }

    public Topic addTopic(String subjectId, String topicName, String notes) {
        Subject subject = currentStudent.findSubject(subjectId);
        if (subject == null) {
            throw new IllegalArgumentException("A subject must exist before adding topics.");
        }
        Topic topic = new Topic(AppConstants.newId("TOP"), subjectId, topicName, notes);
        subject.addTopic(topic);
        return topic;
    }

    /** Removes the subject together with its topics and assessments. */
    public void removeSubject(String subjectId) {
        currentStudent.removeSubject(subjectId);
        assessments.removeIf(a -> a.getSubjectId().equals(subjectId));
        recommendations.clear();
        latestRecords.clear();
    }

    /** Removes the topic together with the assessments linked to it. */
    public void removeTopic(String subjectId, String topicId) {
        Subject subject = currentStudent.findSubject(subjectId);
        if (subject != null) subject.removeTopic(topicId);
        assessments.removeIf(a -> a.getTopicId().equals(topicId));
        recommendations.clear();
        latestRecords.clear();
    }

    public String getSubjectName(String subjectId) {
        Subject s = currentStudent.findSubject(subjectId);
        return s == null ? "(removed)" : s.getSubjectName();
    }

    public String getTopicName(String subjectId, String topicId) {
        if (topicId == null || topicId.isEmpty()) return "Overall";
        Subject s = currentStudent.findSubject(subjectId);
        Topic t = s == null ? null : s.findTopic(topicId);
        return t == null ? "(removed)" : t.getTopicName();
    }

    // ---------- assessments ----------

    public void addAssessment(Assessment assessment) throws InvalidScoreException {
        if (assessment == null) {
            throw new IllegalArgumentException("Assessment cannot be null.");
        }
        assessment.validateMarks();
        Subject subject = currentStudent.findSubject(assessment.getSubjectId());
        if (subject == null) {
            throw new IllegalArgumentException("The selected subject does not exist.");
        }
        if (!assessment.getTopicId().isEmpty() && subject.findTopic(assessment.getTopicId()) == null) {
            throw new IllegalArgumentException("The selected topic does not belong to this subject.");
        }
        assessments.add(assessment);
    }

    public boolean removeAssessment(String assessmentId) {
        return assessments.removeIf(a -> a.getId().equals(assessmentId));
    }

    public boolean hasAssessments() { return !assessments.isEmpty(); }

    /** Average of all assessment percentages, or 0 when there is no data (check hasAssessments()). */
    public double getOverallAverage() { return analyzer.calculateAverage(assessments); }

    // ---------- analysis / recommendations / plans ----------

    public List<PerformanceRecord> analyzePerformance() {
        latestRecords = analyzer.analyzeStudent(currentStudent, assessments);
        return new ArrayList<>(latestRecords);
    }

    public List<Recommendation> refreshRecommendations() {
        List<PerformanceRecord> records = analyzePerformance();
        recommendations = recommendationEngine.generateRecommendations(currentStudent.getUserId(), records);
        return new ArrayList<>(recommendations);
    }

    public StudyPlan createStudyPlan(LocalDate startDate) {
        List<Recommendation> recs = refreshRecommendations();
        if (recs.isEmpty()) {
            throw new IllegalStateException("There is no assessment data yet. Add results before generating a plan.");
        }
        StudyPlan plan = studyPlanGenerator.generatePlan(currentStudent.getUserId(), recs, startDate);
        studyPlans.add(plan);
        return plan;
    }

    /** Most recent plan for the current student, or null. */
    public StudyPlan getLatestPlan() {
        for (int i = studyPlans.size() - 1; i >= 0; i--) {
            if (studyPlans.get(i).getStudentId().equals(currentStudent.getUserId())) return studyPlans.get(i);
        }
        return null;
    }

    public boolean markSessionCompleted(String sessionId) {
        StudyPlan plan = getLatestPlan();
        if (plan == null) return false;
        for (StudySession s : plan.getSessions()) {
            if (s.getSessionId().equals(sessionId)) {
                s.markCompleted();
                return true;
            }
        }
        return false;
    }

    public void markRecommendationCompleted(String recommendationId) {
        for (Recommendation r : recommendations) {
            if (r.getRecommendationId().equals(recommendationId)) r.markCompleted();
        }
    }

    // ---------- reports ----------

    public String generateReport() {
        refreshRecommendations();
        return reportGenerator.generatePerformanceReport(currentStudent, latestRecords, recommendations);
    }

    /** Snapshot of everything the PDF / CSV report needs (also refreshes the recommendations). */
    public ReportData buildReportData() {
        refreshRecommendations();
        ReportData d = new ReportData();
        d.studentName = currentStudent.getDisplayName();
        d.email = currentStudent.getEmail() == null ? "" : currentStudent.getEmail();
        d.program = currentStudent.getProgramName() == null ? "" : currentStudent.getProgramName();
        d.semester = currentStudent.getSemester() == null ? "" : currentStudent.getSemester();
        d.generatedOn = java.time.LocalDate.now().toString();
        d.assessmentCount = assessments.size();
        d.overallAverage = assessments.isEmpty() ? 0 : getOverallAverage();
        java.util.Map<String, double[]> perSubject = new java.util.LinkedHashMap<>();   // id -> {sum, count}
        for (Assessment a : assessments) {
            double pct = a.calculatePercentage();
            if (pct >= AppConstants.GOOD_LEVEL_LIMIT) d.strongCount++;
            if (pct < AppConstants.HIGH_PRIORITY_LIMIT) d.weakCount++;
            double[] acc = perSubject.computeIfAbsent(a.getSubjectId(), k -> new double[2]);
            acc[0] += pct;
            acc[1]++;
            d.assessments.add(new ReportData.AssessmentRow(a.getAssessmentType(), a.getTitle(),
                    getSubjectName(a.getSubjectId()), getTopicName(a.getSubjectId(), a.getTopicId()),
                    a.getAssessmentDate().toString(), a.getObtainedMarks(), a.getTotalMarks(), pct,
                    analyzer.classifyPerformance(pct)));
        }
        d.assessments.sort((x, y) -> y.date.compareTo(x.date));
        for (java.util.Map.Entry<String, double[]> e : perSubject.entrySet()) {
            d.subjects.add(new ReportData.SubjectRow(getSubjectName(e.getKey()), e.getValue()[0] / e.getValue()[1],
                    (int) e.getValue()[1]));
        }
        for (PerformanceRecord r : latestRecords) {
            if (r.getTopicId().isEmpty()) continue;
            d.topics.add(new ReportData.TopicRow(getSubjectName(r.getSubjectId()),
                    getTopicName(r.getSubjectId(), r.getTopicId()), r.getAveragePercentage(),
                    r.getPerformanceLevel(), r.getPriorityLevel(), r.getAssessmentCount()));
        }
        d.topics.sort((x, y) -> Double.compare(x.average, y.average));
        for (Recommendation r : recommendations) {
            d.recommendations.add(new ReportData.RecommendationRow(r.getPriority(), r.getMessage(), r.getReason(),
                    r.isCompleted()));
        }
        return d;
    }

    public void exportReportPdf(Path file, java.awt.image.BufferedImage logo) throws IOException {
        reportGenerator.savePdf(buildReportData(), logo, file);
    }

    public void exportReportCsv(Path file) throws IOException {
        reportGenerator.saveCsv(buildReportData(), file);
    }

    public void saveReport(String reportText, Path filePath) throws IOException {
        reportGenerator.saveReport(reportText, filePath);
    }

    // ---------- persistence ----------

    public void saveAll() throws IOException {
        repository.saveStudents(Collections.singletonList(currentStudent));
        repository.saveAssessments(assessments);
        repository.saveStudyPlans(studyPlans);
        if (extraRepository != null) {
            extraRepository.saveGoals(goals);
            extraRepository.saveFlashcards(flashcards);
            extraRepository.saveChat(chatHistory);
            extraRepository.savePreferences(getPreferences());
            extraRepository.saveDocuments(documents);
            extraRepository.saveDeadlines(deadlines);
            extraRepository.saveQuizQuestions(quizQuestions);
            extraRepository.saveQuizAttempts(quizAttempts);
            extraRepository.saveFocusLog(focusLog);
        }
    }

    public void loadAll() throws IOException {
        List<Student> students = repository.loadStudents();
        List<Assessment> loadedAssessments = repository.loadAssessments();
        List<StudyPlan> loadedPlans = repository.loadStudyPlans();
        if (!students.isEmpty()) {
            currentStudent = students.get(0);
        }
        assessments.clear();
        assessments.addAll(loadedAssessments);
        studyPlans.clear();
        studyPlans.addAll(loadedPlans);
        recommendations = new ArrayList<>();
        latestRecords = new ArrayList<>();
        if (extraRepository != null) {
            goals.clear();
            goals.addAll(extraRepository.loadGoals());
            flashcards.clear();
            flashcards.addAll(extraRepository.loadFlashcards());
            chatHistory.clear();
            chatHistory.addAll(extraRepository.loadChat());
            preferences = extraRepository.loadPreferences(currentStudent.getUserId());
            documents.clear();
            documents.addAll(extraRepository.loadDocuments());
            deadlines.clear();
            deadlines.addAll(extraRepository.loadDeadlines());
            quizQuestions.clear();
            quizQuestions.addAll(extraRepository.loadQuizQuestions());
            quizAttempts.clear();
            quizAttempts.addAll(extraRepository.loadQuizAttempts());
            focusLog.clear();
            focusLog.putAll(extraRepository.loadFocusLog());
        }
    }

    /** Deletes every record of the current student (profile identity is kept). */
    public void resetAllData() {
        Student old = currentStudent;
        currentStudent = new Student(old.getUserId(), old.getName(),
                old.getEmail(), old.getSemester(), old.getProgramName());
        currentStudent.copyPersonalDetailsFrom(old);
        assessments.clear();
        studyPlans.clear();
        recommendations = new ArrayList<>();
        latestRecords = new ArrayList<>();
        goals.clear();
        flashcards.clear();
        chatHistory.clear();
        deadlines.clear();
        quizQuestions.clear();
        quizAttempts.clear();
        focusLog.clear();
        // uploaded documents are the student's own files and are kept
    }

    // ---------- extras: goals, flashcards, chat, preferences ----------

    public void setExtraRepository(ExtraRepository repo) { this.extraRepository = repo; }

    // ---------- documents ----------

    public static final long MAX_DOCUMENT_BYTES = 100L * 1024 * 1024;
    public static final List<String> DOCUMENT_CATEGORIES = Collections.unmodifiableList(
            Arrays.asList("Notes", "Assignment", "Slides", "Past paper", "Book / Reference", "Other"));
    private static final List<String> BLOCKED_EXTENSIONS = Arrays.asList("exe", "bat", "cmd", "com", "msi", "scr",
            "js", "jar", "vbs", "ps1", "sh", "dll", "lnk");

    public List<StudyDocument> getDocuments() { return Collections.unmodifiableList(documents); }

    /** Copies the file into the student's private document folder and records it. */
    public StudyDocument addDocument(Path source, String subjectId, String category) throws IOException {
        if (extraRepository == null) throw new IOException("Document storage is not available.");
        if (source == null || !Files.isRegularFile(source)) {
            throw new IllegalArgumentException("Choose a file (folders cannot be uploaded).");
        }
        String name = source.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String ext = dot < 0 ? "" : name.substring(dot + 1).toLowerCase();
        if (BLOCKED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Programs and scripts (." + ext + ") cannot be uploaded.");
        }
        long size = Files.size(source);
        if (size == 0) throw new IllegalArgumentException("\"" + name + "\" is empty.");
        if (size > MAX_DOCUMENT_BYTES) {
            throw new IllegalArgumentException("\"" + name + "\" is larger than " + (MAX_DOCUMENT_BYTES / 1024 / 1024) + " MB.");
        }
        String id = AppConstants.newId("DOC");
        String stored = extraRepository.storeDocument(source, id);
        StudyDocument doc = new StudyDocument(id, name, stored, subjectId, category, size,
                java.time.LocalDateTime.now().withNano(0).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        documents.add(doc);
        return doc;
    }

    public boolean removeDocument(String documentId) throws IOException {
        for (StudyDocument d : documents) {
            if (d.getDocumentId().equals(documentId)) {
                if (extraRepository != null) extraRepository.deleteDocumentFile(d.getStoredName());
                documents.remove(d);
                return true;
            }
        }
        return false;
    }

    /** Location of the stored copy (it may be missing if somebody deleted it from disk). */
    public Path getDocumentPath(StudyDocument doc) {
        return extraRepository == null ? null : extraRepository.documentPath(doc.getStoredName());
    }

    public void exportDocument(StudyDocument doc, Path target) throws IOException {
        Path from = getDocumentPath(doc);
        if (from == null || !Files.exists(from)) throw new IOException("The stored file is missing.");
        Files.copy(from, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    public List<Goal> getGoals() { return Collections.unmodifiableList(goals); }

    public Goal addGoal(String title, String targetDate) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Goal title cannot be blank.");
        }
        LocalDate.parse(targetDate);   // throws DateTimeParseException for bad dates
        Goal g = new Goal(AppConstants.newId("GOAL"), title.trim(), targetDate, false);
        goals.add(g);
        return g;
    }

    public void setGoalCompleted(String goalId, boolean done) {
        for (Goal g : goals) if (g.getGoalId().equals(goalId)) g.setCompleted(done);
    }

    public void removeGoal(String goalId) { goals.removeIf(g -> g.getGoalId().equals(goalId)); }

    public List<Flashcard> getFlashcards() { return Collections.unmodifiableList(flashcards); }

    public Flashcard addFlashcard(String subjectId, String question, String answer) {
        if (question == null || question.trim().isEmpty() || answer == null || answer.trim().isEmpty()) {
            throw new IllegalArgumentException("Both question and answer are required.");
        }
        Flashcard f = new Flashcard(AppConstants.newId("FC"), subjectId == null ? "" : subjectId,
                question.trim(), answer.trim());
        flashcards.add(f);
        return f;
    }

    public void removeFlashcard(String id) { flashcards.removeIf(f -> f.getFlashcardId().equals(id)); }

    public List<AIChatMessage> getChatHistory() { return Collections.unmodifiableList(chatHistory); }

    public AIChatMessage addChatMessage(String sender, String message) {
        AIChatMessage m = new AIChatMessage(sender, message,
                java.time.LocalTime.now().withNano(0).toString().substring(0, 5));
        chatHistory.add(m);
        return m;
    }

    public void clearChat() { chatHistory.clear(); }

    public UserPreferences getPreferences() {
        if (preferences == null) {
            preferences = new UserPreferences(currentStudent.getUserId(), 2, "Evening", true);
        }
        return preferences;
    }

    /** Pending study sessions in the latest plan (used for the notification badge). */
    public int getPendingSessionCount() {
        StudyPlan p = getLatestPlan();
        return p == null ? 0 : p.getPendingSessionCount();
    }

    /** Replaces current data with a demo dataset (handy for presentations). */
    public void loadSampleData() {
        Student previous = currentStudent;
        currentStudent = new Student("S01", "Khadija Khan", "k.k@example.com", "Semester 2",
                "BS Software Engineering");
        currentStudent.copyPersonalDetailsFrom(previous);
        assessments.clear();
        studyPlans.clear();
        recommendations = new ArrayList<>();
        latestRecords = new ArrayList<>();

        Subject oop = new Subject("SUB-OOP", "Object Oriented Programming", 3);
        oop.addTopic(new Topic("TOP-CLS", "SUB-OOP", "Classes and Objects", "Fields, constructors"));
        oop.addTopic(new Topic("TOP-INH", "SUB-OOP", "Inheritance", "extends, super"));
        oop.addTopic(new Topic("TOP-POLY", "SUB-OOP", "Polymorphism", "Overriding, interfaces"));
        Subject ds = new Subject("SUB-DS", "Data Structures", 3);
        ds.addTopic(new Topic("TOP-ARR", "SUB-DS", "Arrays", ""));
        ds.addTopic(new Topic("TOP-LL", "SUB-DS", "Linked Lists", ""));
        ds.addTopic(new Topic("TOP-STK", "SUB-DS", "Stacks and Queues", ""));
        Subject phy = new Subject("SUB-PHY", "Applied Physics", 3);
        phy.addTopic(new Topic("TOP-KIN", "SUB-PHY", "Kinematics", ""));
        phy.addTopic(new Topic("TOP-OPT", "SUB-PHY", "Optics", ""));
        currentStudent.addSubject(oop);
        currentStudent.addSubject(ds);
        currentStudent.addSubject(phy);

        LocalDate d = LocalDate.now().minusDays(14);
        try {
            assessments.add(new Quiz("A01", "OOP Quiz 1", "SUB-OOP", "TOP-CLS", 18, 20, d));
            assessments.add(new Assignment("A02", "OOP Assignment 1", "SUB-OOP", "TOP-CLS", 17, 20, d.plusDays(2)));
            assessments.add(new Exam("A03", "OOP Midterm", "SUB-OOP", "TOP-INH", 78, 100, d.plusDays(5), "Midterm"));
            assessments.add(new Quiz("A04", "OOP Quiz 2", "SUB-OOP", "TOP-POLY", 13, 20, d.plusDays(7)));
            assessments.add(new Quiz("A05", "DS Quiz 1", "SUB-DS", "TOP-ARR", 10, 20, d.plusDays(1)));
            assessments.add(new Assignment("A06", "DS Assignment 1", "SUB-DS", "TOP-LL", 8, 20, d.plusDays(3)));
            assessments.add(new Exam("A07", "DS Midterm", "SUB-DS", "TOP-STK", 55, 100, d.plusDays(6), "Midterm"));
            assessments.add(new Quiz("A08", "Physics Quiz 1", "SUB-PHY", "TOP-KIN", 15, 20, d.plusDays(2)));
            assessments.add(new Assignment("A09", "Physics Assignment 1", "SUB-PHY", "TOP-OPT", 16, 20, d.plusDays(4)));
            assessments.add(new Exam("A10", "Physics Midterm", "SUB-PHY", "TOP-KIN", 70, 100, d.plusDays(8), "Midterm"));
        } catch (InvalidScoreException e) {
            throw new IllegalStateException("Sample data is invalid: " + e.getMessage(), e);
        }
        goals.clear();
        flashcards.clear();
        chatHistory.clear();
        LocalDate now = LocalDate.now();
        goals.add(new Goal("G1", "Score 80%+ in Data Structures midterm", now.plusDays(21).toString(), false));
        goals.add(new Goal("G2", "Finish Linked Lists practice set", now.plusDays(5).toString(), false));
        goals.add(new Goal("G3", "Complete OOP assignment 2", now.minusDays(1).toString(), true));
        flashcards.add(new Flashcard("F1", "SUB-OOP", "What is polymorphism?",
                "One interface, many forms: the same call behaves according to the actual object type."));
        flashcards.add(new Flashcard("F2", "SUB-OOP", "Difference between abstract class and interface?",
                "Abstract class can hold state and partial code; interface defines a contract that many classes can implement."));
        flashcards.add(new Flashcard("F3", "SUB-DS", "Time complexity of inserting at head of a linked list?",
                "O(1) - only the head pointer changes."));
        flashcards.add(new Flashcard("F4", "SUB-DS", "What does LIFO mean?",
                "Last In, First Out - the behaviour of a stack."));
        flashcards.add(new Flashcard("F5", "SUB-PHY", "Formula for final velocity with constant acceleration?",
                "v = u + at"));
        seedDemoExtras();
    }

    /** Sample deadlines and quiz questions (relative to today) for the demo account. */
    public void seedDemoExtras() {
        deadlines.clear();
        quizQuestions.clear();
        quizAttempts.clear();
        LocalDate now = LocalDate.now();
        deadlines.add(new Deadline("DL1", "OOP Assignment 2 submission", "SUB-OOP", "Assignment", now.plusDays(2),
                "Upload on the LMS before midnight", false));
        deadlines.add(new Deadline("DL2", "Data Structures midterm", "SUB-DS", "Exam", now.plusDays(9),
                "Chapters 1-5, closed book", false));
        deadlines.add(new Deadline("DL3", "Physics lab report", "SUB-PHY", "Project", now.plusDays(5), "", false));
        deadlines.add(new Deadline("DL4", "OOP Quiz 3", "SUB-OOP", "Quiz", now.plusDays(14), "", false));
        deadlines.add(new Deadline("DL5", "Linked list worksheet", "SUB-DS", "Assignment", now.minusDays(1),
                "Hand in to the lab instructor", false));
        deadlines.add(new Deadline("DL6", "Optics problem set", "SUB-PHY", "Assignment", now.minusDays(4), "", true));
        quizQuestions.add(mcq("Q1", "SUB-OOP", "TOP-POLY", "Which keyword lets a subclass reuse its parent's constructor?",
                new String[] {"this", "super", "extends", "final"}, 1, "super(...) calls the parent constructor."));
        quizQuestions.add(mcq("Q2", "SUB-OOP", "TOP-POLY", "Method overriding is an example of...",
                new String[] {"Compile-time polymorphism", "Runtime polymorphism", "Encapsulation", "Abstraction"}, 1,
                "The method that runs is chosen from the actual object at runtime."));
        quizQuestions.add(mcq("Q3", "SUB-OOP", "TOP-CLS", "What does a constructor return?",
                new String[] {"void", "The class name", "Nothing - it has no return type", "An int"}, 2,
                "Constructors have no return type, not even void."));
        quizQuestions.add(mcq("Q4", "SUB-DS", "TOP-STK", "Which structure follows First In, First Out?",
                new String[] {"Stack", "Queue", "Tree", "Graph"}, 1, "A queue serves the oldest element first."));
        quizQuestions.add(mcq("Q5", "SUB-DS", "TOP-LL", "Searching an unsorted linked list takes...",
                new String[] {"O(1)", "O(log n)", "O(n)", "O(n log n)"}, 2, "Every node may have to be visited."));
        quizQuestions.add(mcq("Q6", "SUB-DS", "TOP-ARR", "Array elements are accessed by index in...",
                new String[] {"O(1)", "O(n)", "O(log n)", "O(n^2)"}, 0, "Index arithmetic gives direct access."));
        quizQuestions.add(mcq("Q7", "SUB-PHY", "TOP-KIN", "A car at 20 m/s brakes at 5 m/s^2. Time to stop?",
                new String[] {"2 s", "4 s", "5 s", "10 s"}, 1, "t = v / a = 20 / 5 = 4 s."));
        quizQuestions.add(mcq("Q8", "SUB-PHY", "TOP-OPT", "Light bending as it enters glass is called...",
                new String[] {"Reflection", "Diffraction", "Refraction", "Dispersion"}, 2,
                "Refraction: the speed of light changes between media."));
        quizQuestions.add(mcq("Q9", "SUB-PHY", "TOP-KIN", "Which quantity has both magnitude and direction?",
                new String[] {"Speed", "Distance", "Velocity", "Mass"}, 2, "Velocity is a vector."));
    }

    private static QuizQuestion mcq(String id, String subject, String topic, String text, String[] options, int right,
                                    String explanation) {
        return new QuizQuestion(id, subject, topic, text, Arrays.asList(options), right, explanation);
    }

    // ---------- deadlines ----------

    public List<Deadline> getDeadlines() { return Collections.unmodifiableList(deadlines); }

    public Deadline addDeadline(String title, String subjectId, String type, LocalDate due, String notes) {
        Deadline d = new Deadline(AppConstants.newId("DL"), title, subjectId, type, due, notes, false);
        deadlines.add(d);
        return d;
    }

    public void updateDeadline(String id, String title, String subjectId, String type, LocalDate due, String notes) {
        for (Deadline d : deadlines) if (d.getDeadlineId().equals(id)) d.update(title, subjectId, type, due, notes);
    }

    public void setDeadlineCompleted(String id, boolean done) {
        for (Deadline d : deadlines) if (d.getDeadlineId().equals(id)) d.setCompleted(done);
    }

    public void removeDeadline(String id) { deadlines.removeIf(d -> d.getDeadlineId().equals(id)); }

    /** Custom deadlines plus goal target dates, soonest first; finished items go to the end. */
    public List<DeadlineItem> getDeadlineItems() {
        List<DeadlineItem> items = new ArrayList<>();
        for (Deadline d : deadlines) {
            items.add(new DeadlineItem(DeadlineItem.SOURCE_DEADLINE, d.getDeadlineId(), d.getTitle(),
                    d.getSubjectId().isEmpty() ? "" : getSubjectName(d.getSubjectId()), d.getType(), d.getDueDate(),
                    d.getNotes(), d.isCompleted()));
        }
        for (Goal g : goals) {
            try {
                items.add(new DeadlineItem(DeadlineItem.SOURCE_GOAL, g.getGoalId(), g.getTitle(), "", "Goal",
                        LocalDate.parse(g.getTargetDate()), "", g.isCompleted()));
            } catch (java.time.format.DateTimeParseException ignored) {
                // goals with a malformed date are not shown here
            }
        }
        items.sort((a, b) -> {
            if (a.done != b.done) return a.done ? 1 : -1;
            int c = a.date.compareTo(b.date);
            return c != 0 ? c : a.title.compareToIgnoreCase(b.title);
        });
        return items;
    }

    /** Pending items that are overdue or fall due within the next {@code days} days. */
    public List<DeadlineItem> getDueSoon(int days) {
        List<DeadlineItem> out = new ArrayList<>();
        for (DeadlineItem i : getDeadlineItems()) if (!i.done && i.daysLeft() <= days) out.add(i);
        return out;
    }

    public void setDeadlineItemDone(DeadlineItem item, boolean done) {
        if (item.isGoal()) setGoalCompleted(item.id, done);
        else setDeadlineCompleted(item.id, done);
    }

    // ---------- self-assessment quiz ----------

    public List<QuizQuestion> getQuizQuestions() { return Collections.unmodifiableList(quizQuestions); }

    public QuizQuestion addQuizQuestion(String subjectId, String topicId, String text, List<String> options,
                                        int correctIndex, String explanation) {
        if (subjectId == null || subjectId.isEmpty() || currentStudent.findSubject(subjectId) == null) {
            throw new IllegalArgumentException("Choose the subject this question belongs to.");
        }
        QuizQuestion q = new QuizQuestion(AppConstants.newId("Q"), subjectId, topicId, text, options, correctIndex,
                explanation);
        quizQuestions.add(q);
        return q;
    }

    public void removeQuizQuestion(String id) { quizQuestions.removeIf(q -> q.getQuestionId().equals(id)); }

    public List<QuizAttempt> getQuizAttempts() { return Collections.unmodifiableList(quizAttempts); }

    public QuizAttempt recordQuizAttempt(String subjectLabel, int total, int correct, int seconds) {
        QuizAttempt a = new QuizAttempt(AppConstants.newId("QA"),
                java.time.LocalDateTime.now().withNano(0).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
                subjectLabel, total, correct, seconds);
        quizAttempts.add(a);
        return a;
    }

    /**
     * Turns a finished self-quiz into regular Quiz assessments (one per subject) so the analytics, recommendations
     * and study plan learn from it. Returns how many assessments were added.
     */
    public int saveQuizAsAssessments(List<QuizQuestion> asked, List<Boolean> wasCorrect) {
        java.util.Map<String, int[]> perSubject = new java.util.LinkedHashMap<>();   // subject -> {correct, total}
        java.util.Map<String, String> topicOf = new java.util.HashMap<>();           // subject -> single topic or ""
        for (int i = 0; i < asked.size(); i++) {
            QuizQuestion q = asked.get(i);
            if (q.getSubjectId().isEmpty() || currentStudent.findSubject(q.getSubjectId()) == null) continue;
            int[] acc = perSubject.computeIfAbsent(q.getSubjectId(), k -> new int[2]);
            acc[1]++;
            if (i < wasCorrect.size() && wasCorrect.get(i)) acc[0]++;
            String prev = topicOf.get(q.getSubjectId());
            if (prev == null) topicOf.put(q.getSubjectId(), q.getTopicId());
            else if (!prev.equals(q.getTopicId())) topicOf.put(q.getSubjectId(), "");
        }
        int added = 0;
        for (java.util.Map.Entry<String, int[]> e : perSubject.entrySet()) {
            String topic = topicOf.getOrDefault(e.getKey(), "");
            Subject subject = currentStudent.findSubject(e.getKey());
            if (!topic.isEmpty() && subject.findTopic(topic) == null) topic = "";
            try {
                assessments.add(new Quiz(AppConstants.newId("SQ"), "Self Quiz - " + subject.getSubjectName(), e.getKey(),
                        topic, e.getValue()[0], e.getValue()[1], LocalDate.now()));
                added++;
            } catch (InvalidScoreException ex) {
                // total is always > 0 and correct <= total, so this cannot happen
            }
        }
        return added;
    }

    // ---------- focus log ----------

    /** Adds a finished focus round (minutes) to today's totals. */
    public void addFocusRound(int minutes) {
        int[] today = focusLog.computeIfAbsent(LocalDate.now().toString(), k -> new int[2]);
        today[0] += Math.max(0, minutes);
        today[1]++;
        if (focusLog.size() > 120) {   // keep roughly the last four months
            java.util.Iterator<String> it = focusLog.keySet().iterator();
            while (focusLog.size() > 120 && it.hasNext()) {
                it.next();
                it.remove();
            }
        }
    }

    public int getFocusMinutesToday() {
        int[] t = focusLog.get(LocalDate.now().toString());
        return t == null ? 0 : t[0];
    }

    public int getFocusRoundsToday() {
        int[] t = focusLog.get(LocalDate.now().toString());
        return t == null ? 0 : t[1];
    }

    /** Consecutive days with at least one focus round, counting back from today (or yesterday). */
    public int getFocusStreak() {
        LocalDate day = LocalDate.now();
        int[] t = focusLog.get(day.toString());
        if (t == null || t[0] <= 0) day = day.minusDays(1);
        int streak = 0;
        while (true) {
            int[] e = focusLog.get(day.toString());
            if (e == null || e[0] <= 0) break;
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }

    // ---------- safe accessors ----------

    public List<Assessment> getAssessments() { return Collections.unmodifiableList(assessments); }

    public List<Recommendation> getRecommendations() { return Collections.unmodifiableList(recommendations); }

    public List<StudyPlan> getStudyPlans() { return Collections.unmodifiableList(studyPlans); }

    public List<PerformanceRecord> getLatestRecords() { return Collections.unmodifiableList(latestRecords); }
}
