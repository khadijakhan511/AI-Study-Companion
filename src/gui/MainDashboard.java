package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;

import model.Goal;
import model.PerformanceRecord;
import service.DeadlineItem;
import service.StudyManager;
import model.UserPreferences;

/** Application shell: sidebar + header + animated page container. */
public class MainDashboard extends JFrame {
    private static final long serialVersionUID = 1L;

    private final StudyManager studyManager;
    private final Runnable onLogout;
    private final SidebarPanel sidebarPanel;
    private final HeaderPanel headerPanel;
    private final PageContainer container = new PageContainer();
    private final Map<String, String[]> pageDetails = new LinkedHashMap<>();
    private final Map<String, Supplier<JComponent>> factories = new LinkedHashMap<>();
    private final List<String> order;
    private FocusTimerPanel timerPanel;
    private String currentPage;

    public MainDashboard(StudyManager studyManager) { this(studyManager, null); }

    public MainDashboard(StudyManager studyManager, Runnable onLogout) {
        this.studyManager = studyManager;
        this.onLogout = onLogout;

        setTitle("AI Study Companion");
        setSize(util.AppConstants.WINDOW_WIDTH, util.AppConstants.WINDOW_HEIGHT);
        setMinimumSize(new Dimension(util.AppConstants.WINDOW_MIN_WIDTH, util.AppConstants.WINDOW_MIN_HEIGHT));
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        Fx.applyWindowIcon(this);

        initializePages();
        order = new ArrayList<>(pageDetails.keySet());

        headerPanel = new HeaderPanel();
        headerPanel.setNavigator(this::navigateTo);
        sidebarPanel = new SidebarPanel(this::navigateTo, this::logout);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(UIStyle.BACKGROUND);
        main.add(headerPanel, BorderLayout.NORTH);
        main.add(container, BorderLayout.CENTER);
        add(sidebarPanel, BorderLayout.WEST);
        add(main, BorderLayout.CENTER);

        updateStudent();
        navigateTo("Dashboard");

        Timer refresh = new Timer(30_000, e -> refreshIndicators());
        refresh.start();

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { confirmExit(); }
        });
    }

    private void initializePages() {
        pageDetails.put("Dashboard", new String[] {"Dashboard", "Your academic overview"});
        pageDetails.put("Performance Analytics", new String[] {"Performance Analytics", "Review your academic performance"});
        pageDetails.put("Assessments", new String[] {"Assessments", "Manage quizzes, assignments and exams"});
        pageDetails.put("Study Planner", new String[] {"Study Planner", "Organize your study sessions"});
        pageDetails.put("Deadlines", new String[] {"Deadlines", "Never miss an assignment, exam or goal date"});
        pageDetails.put("Recommendations", new String[] {"Recommendations", "Review your academic improvement suggestions"});
        pageDetails.put("Subjects & Topics", new String[] {"Subjects & Topics", "Organize your subjects and topics"});
        pageDetails.put("Goals & Flashcards", new String[] {"Goals & Flashcards", "Track goals and revise important concepts"});
        pageDetails.put("Self Quiz", new String[] {"Self Quiz", "Test yourself and see where you stand"});
        pageDetails.put("Documents", new String[] {"Documents", "Upload and keep your study files"});
        pageDetails.put("AI Tutor", new String[] {"AI Tutor", "Ask questions about your performance and study plan"});
        pageDetails.put("Focus Timer", new String[] {"Focus Timer", "Stay focused with the Pomodoro technique"});
        pageDetails.put("Student Profile", new String[] {"Student Profile", "Manage your student information"});
        pageDetails.put("Settings", new String[] {"Settings", "Customize your study preferences"});

        factories.put("Dashboard", () -> new DashboardPanel(studyManager, this::navigateTo));
        factories.put("Performance Analytics", () -> new AnalyticsReportPanel(studyManager));
        factories.put("Assessments", () -> new AssessmentPanel(studyManager));
        factories.put("Study Planner", () -> new StudyPlanPanel(studyManager));
        factories.put("Deadlines", () -> new DeadlinePanel(studyManager));
        factories.put("Recommendations", () -> new RecommendationPanel(studyManager));
        factories.put("Subjects & Topics", () -> new SubjectPanel(studyManager));
        factories.put("Goals & Flashcards", () -> new GoalPanel(studyManager));
        factories.put("Self Quiz", () -> new SelfQuizPanel(studyManager));
        factories.put("Documents", () -> new DocumentsPanel(studyManager));
        factories.put("AI Tutor", () -> new AITutorPanel(studyManager));
        factories.put("Focus Timer", () -> {
            if (timerPanel == null) timerPanel = new FocusTimerPanel(studyManager);
            timerPanel.refreshData();
            return timerPanel;
        });
        factories.put("Student Profile", () -> new StudentPanel(studyManager));
        factories.put("Settings", () -> new SettingsPanel(studyManager));
    }

    public void navigateTo(String pageName) {
        Supplier<JComponent> f = factories.get(pageName);
        if (f == null) return;
        if (pageName.equals(currentPage) && !"Dashboard".equals(pageName)) return;
        // keep data safe whenever the user moves between pages
        try {
            studyManager.saveAll();
        } catch (IOException ex) {
            ToastManager.error(this, "Autosave failed: " + ex.getMessage());
        }
        JComponent page = PageContainer.scrollable(f.get());
        PageContainer.Effect effect = PageContainer.Effect.SLIDE_LEFT;
        if (currentPage != null) {
            int from = order.indexOf(currentPage), to = order.indexOf(pageName);
            effect = to < from ? PageContainer.Effect.SLIDE_RIGHT : PageContainer.Effect.SLIDE_LEFT;
            if (pageName.equals("Dashboard") && currentPage.equals("Dashboard")) effect = PageContainer.Effect.FADE;
        } else {
            effect = PageContainer.Effect.FADE;
        }
        container.show(page, effect);
        currentPage = pageName;
        String[] d = pageDetails.get(pageName);
        headerPanel.setPage(d[0], d[1]);
        sidebarPanel.setActivePage(pageName);
        updateStudent();
        refreshIndicators();
    }

    public void showMessage(String message) { ToastManager.info(this, message); }

    public void refreshAllPanels() {
        String p = currentPage;
        currentPage = null;
        navigateTo(p == null ? "Dashboard" : p);
    }

    private void updateStudent() {
        String name = studyManager.getCurrentStudent().getName();
        headerPanel.setStudentName(name);
        String prog = studyManager.getCurrentStudent().getProgramName();
        sidebarPanel.setUser(name, prog == null || prog.isEmpty() ? "Student" : prog);
    }

    /** Notification bell + sidebar badges. Uses analysis only (does not reset recommendation state). */
    private void refreshIndicators() {
        List<String[]> n = new ArrayList<>();
        int pending = studyManager.getPendingSessionCount();
        int high = 0;
        for (PerformanceRecord r : studyManager.analyzePerformance()) {
            if (!r.getTopicId().isEmpty() && "High".equals(r.getPriorityLevel())) high++;
        }
        if (!studyManager.hasAssessments()) {
            n.add(new String[] {"Add your first assessment to unlock analysis", "Assessments"});
        }
        if (high > 0) n.add(new String[] {high + " high-priority topic" + (high == 1 ? "" : "s") + " need attention", "Recommendations"});
        if (pending > 0) n.add(new String[] {pending + " study session" + (pending == 1 ? "" : "s") + " pending", "Study Planner"});
        int window = studyManager.getPreferences().getDueSoonDays();
        for (DeadlineItem item : studyManager.getDueSoon(window)) {
            String page = item.isGoal() ? "Goals & Flashcards" : "Deadlines";
            long d = item.daysLeft();
            String when = d < 0 ? "overdue" : d == 0 ? "due today" : d == 1 ? "due tomorrow" : "due in " + d + " days";
            n.add(new String[] {item.type + " " + when + ": " + item.title, page});
        }
        headerPanel.setNotifications(n);
        sidebarPanel.setBadge("Study Planner", pending);
        sidebarPanel.setBadge("Recommendations", high);
        sidebarPanel.setBadge("Deadlines", studyManager.getDueSoon(window).size());
    }

    /** Pushes a student's saved sound settings into the sound engine. */
    public static void applySoundPreferences(UserPreferences p) {
        SoundManager.configure(p.isSoundEnabled(), p.isClickSounds(), p.isAlarmEnabled(), p.isQuizSounds(),
                p.getVolume(), p.getAlarmRepeats(), p.getClickStyle(), p.getAlarmSound());
    }

    /** True while the focus timer is counting down. */
    public boolean isTimerRunning() { return timerPanel != null && timerPanel.isRunning(); }

    /**
     * Switches the colour theme. Every page paints with the theme tokens when it is built, so the window is rebuilt
     * (same position and size) and the Settings page is reopened.
     */
    public void changeTheme(Theme theme) {
        if (isTimerRunning()) {
            boolean ok = Dialogs.confirm(this, "Change theme", "The focus timer is running. Changing the theme restarts it.\n"
                    + "Apply the theme anyway?", Dialogs.Kind.WARNING, "Apply theme", "Keep current");
            if (!ok) {
                ToastManager.info(this, "Settings saved - the theme will apply the next time you start the app");
                return;
            }
        }
        java.awt.Rectangle bounds = getBounds();
        int state = getExtendedState();
        Theme.apply(theme);
        MainDashboard fresh = new MainDashboard(studyManager, onLogout);
        fresh.setBounds(bounds);
        fresh.setExtendedState(state);
        fresh.setVisible(true);
        fresh.navigateTo("Settings");
        dispose();
        ToastManager.success(fresh, "Theme applied: " + theme.name);
    }

    /** Called once after sign-in: tells the student about overdue and soon-due deadlines. */
    public void showStartupAlerts() {
        UserPreferences p = studyManager.getPreferences();
        if (!p.isDeadlineAlerts()) return;
        List<DeadlineItem> due = studyManager.getDueSoon(p.getDueSoonDays());
        if (due.isEmpty()) return;
        int overdue = 0;
        for (DeadlineItem d : due) if (d.isOverdue()) overdue++;
        String msg = due.size() + (due.size() == 1 ? " deadline needs" : " deadlines need") + " your attention"
                + (overdue > 0 ? " (" + overdue + " overdue)" : "");
        javax.swing.SwingUtilities.invokeLater(() -> {
            ToastManager.info(this, msg);
            SoundManager.playNotify();
        });
    }

    private void logout() {
        boolean ok = Dialogs.confirm(this, "Sign out?", "You will be signed out of your account.\nYour data is saved automatically.",
                Dialogs.Kind.QUESTION, "Sign out", "Stay signed in");
        if (!ok) return;
        try {
            studyManager.saveAll();
        } catch (IOException ex) {
            Dialogs.message(this, "Could not save: " + ex.getMessage(), "Save error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        dispose();
        if (onLogout != null) onLogout.run();
    }

    private void confirmExit() {
        int choice = Dialogs.choose(this, "Exit Study Companion?", "Do you want to save your work before closing?",
                Dialogs.Kind.QUESTION, "Cancel", "Exit without saving", "Save & exit");
        if (choice < 0 || choice == 0) return;
        if (choice == 2) {
            try {
                studyManager.saveAll();
            } catch (IOException ex) {
                Dialogs.message(this, "Could not save data: " + ex.getMessage(), "Save Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
        dispose();
        System.exit(0);
    }
}
