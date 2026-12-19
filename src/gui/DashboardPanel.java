package gui;

import model.Assessment;
import model.Student;
import model.Subject;
import model.StudyPlan;
import model.Recommendation;
import service.StudyManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class DashboardPanel extends JPanel {

    private final StudyManager studyManager;
    private final Consumer<String> navigationAction;

    private final JLabel subjectsValue = new CountUpLabel("0");
    private final JLabel assessmentsValue = new CountUpLabel("0");
    private final JLabel recommendationsValue = new CountUpLabel("0");
    private final JLabel plansValue = new CountUpLabel("0");

    private final JPanel chartContainer = new JPanel(new BorderLayout());
    private final JPanel recommendationContainer =
            new JPanel(new BorderLayout());

    public DashboardPanel(
            StudyManager studyManager,
            Consumer<String> navigationAction) {

        this.studyManager = studyManager;
        this.navigationAction = navigationAction;

        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);

        add(createDashboardContent(), BorderLayout.CENTER);

        refreshData();
    }

    private JScrollPane createDashboardContent() {

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UIStyle.BACKGROUND);
        content.setBorder(new EmptyBorder(26, 30, 30, 30));

        content.add(createWelcomePanel());
        content.add(Box.createVerticalStrut(25));
        content.add(createMetricsPanel());
        content.add(Box.createVerticalStrut(25));
        content.add(createMiddleSection());
        content.add(Box.createVerticalStrut(25));
        content.add(createDeadlineFocusSection());
        content.add(Box.createVerticalStrut(25));
        content.add(createQuickActionsPanel());

        JScrollPane scrollPane = new JScrollPane(PageContainer.fitWidth(content));
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(UIStyle.BACKGROUND);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        return scrollPane;
    }

    private JComponent createWelcomePanel() {

        String name = studyManager.getCurrentStudent() == null
                ? "Student" : studyManager.getCurrentStudent().getName();
        String first = name.trim().isEmpty() ? "Student" : name.trim().split("\\s+")[0];

        ImageCarousel carousel = new ImageCarousel(22);
        carousel.addSlide(new ImageCarousel.Slide("hero_plan.jpg", "Welcome back, " + first + "!",
                "Your learning journey starts here - plan, practise, improve.", UIStyle.PURPLE));
        carousel.addSlide(new ImageCarousel.Slide("hero_analytics.jpg", "Know exactly where you stand",
                "Topic-level analysis highlights weak areas before exams do.", UIStyle.BLUE));
        carousel.addSlide(new ImageCarousel.Slide("hero_focus.jpg", "Stay focused, finish sessions",
                "Use the Pomodoro timer and tick off your study plan.", UIStyle.RED));
        carousel.addSlide(new ImageCarousel.Slide("hero_cards.jpg", "Revise with flashcards",
                "Flip cards, set goals and keep your streak alive.", UIStyle.GREEN));

        JButton assessmentButton = UIStyle.primaryButton("+ Add Assessment");
        assessmentButton.addActionListener(event -> navigationAction.accept("Assessments"));
        JButton tutorButton = UIStyle.secondaryButton("Ask AI Tutor");
        tutorButton.addActionListener(event -> navigationAction.accept("AI Tutor"));
        carousel.addAction(assessmentButton);
        carousel.addAction(tutorButton);

        carousel.setPreferredSize(new Dimension(900, 230));
        carousel.setMinimumSize(new Dimension(300, 230));
        carousel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 230));
        carousel.setAlignmentX(Component.CENTER_ALIGNMENT);
        return carousel;
    }

    private JPanel createMetricsPanel() {

        JPanel panel = new JPanel(new GridLayout(1, 4, 16, 0));
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));

        panel.add(createMetricCard(
                "SUBJECTS", subjectsValue, "Academic subjects", UIStyle.BLUE
        ));

        panel.add(createMetricCard(
                "ASSESSMENTS", assessmentsValue, "Recorded assessments",
                UIStyle.PURPLE
        ));

        panel.add(createMetricCard(
                "RECOMMENDATIONS", recommendationsValue,
                "Actionable study suggestions", UIStyle.ORANGE
        ));

        panel.add(createMetricCard(
                "STUDY PLANS", plansValue, "Generated study plans",
                UIStyle.GREEN
        ));

        return panel;
    }

    private JPanel createMetricCard(
            String title,
            JLabel value,
            String description,
            Color accent) {

        JPanel card = UIStyle.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
        titleLabel.setForeground(UIStyle.MUTED);

        value.setFont(new Font("SansSerif", Font.BOLD, 29));
        value.setForeground(accent);

        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setFont(UIStyle.SMALL_FONT);
        descriptionLabel.setForeground(UIStyle.MUTED);

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(12));
        card.add(value);
        card.add(Box.createVerticalStrut(6));
        card.add(descriptionLabel);

        return card;
    }

    private JPanel createMiddleSection() {

        JPanel panel = new JPanel(new GridLayout(1, 2, 18, 0));
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(900, 330));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));

        JPanel chartCard = UIStyle.card();
        chartCard.setLayout(new BorderLayout(0, 15));

        JLabel chartTitle = UIStyle.heading("Subject Performance");
        JLabel chartSubtitle = UIStyle.muted(
                "Average assessment percentage by subject"
        );

        JPanel chartHeading = new JPanel();
        chartHeading.setOpaque(false);
        chartHeading.setLayout(new BoxLayout(
                chartHeading, BoxLayout.Y_AXIS
        ));

        chartHeading.add(chartTitle);
        chartHeading.add(Box.createVerticalStrut(6));
        chartHeading.add(chartSubtitle);

        chartContainer.setBackground(UIStyle.SURFACE);
        chartContainer.setBorder(null);

        chartCard.add(chartHeading, BorderLayout.NORTH);
        chartCard.add(chartContainer, BorderLayout.CENTER);

        JPanel recommendationCard = UIStyle.card();
        recommendationCard.setLayout(new BorderLayout(0, 15));

        JLabel recommendationTitle =
                UIStyle.heading("Priority Focus");

        JLabel recommendationSubtitle = UIStyle.muted(
                "Recommended next steps"
        );

        JPanel recommendationHeading = new JPanel();
        recommendationHeading.setOpaque(false);
        recommendationHeading.setLayout(new BoxLayout(
                recommendationHeading, BoxLayout.Y_AXIS
        ));

        recommendationHeading.add(recommendationTitle);
        recommendationHeading.add(Box.createVerticalStrut(6));
        recommendationHeading.add(recommendationSubtitle);

        recommendationContainer.setLayout(new BoxLayout(
                recommendationContainer, BoxLayout.Y_AXIS
        ));
        recommendationContainer.setBackground(UIStyle.SURFACE);

        recommendationCard.add(
                recommendationHeading, BorderLayout.NORTH
        );
        // the list can be longer than the fixed-height card, so it scrolls inside the card
        JComponent recommendationView = PageContainer.fitWidth(recommendationContainer);
        recommendationView.setBackground(UIStyle.SURFACE);
        JScrollPane recommendationScroll = new JScrollPane(recommendationView);
        recommendationScroll.setBorder(null);
        recommendationScroll.getViewport().setBackground(UIStyle.SURFACE);
        recommendationScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        recommendationScroll.getVerticalScrollBar().setUnitIncrement(16);
        recommendationCard.add(recommendationScroll, BorderLayout.CENTER);

        panel.add(chartCard);
        panel.add(recommendationCard);

        return panel;
    }

    /** Upcoming deadlines (left) and today's focus progress + latest quiz (right). */
    private JPanel createDeadlineFocusSection() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 18, 0));
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(900, 250));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));

        JPanel dl = UIStyle.card();
        dl.setLayout(new BorderLayout(0, 10));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UIStyle.heading("Upcoming Deadlines"), BorderLayout.WEST);
        JButton all = UIStyle.ghostButton("See all");
        all.addActionListener(e -> navigationAction.accept("Deadlines"));
        head.add(all, BorderLayout.EAST);
        dl.add(head, BorderLayout.NORTH);
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        int shown = 0;
        for (service.DeadlineItem item : studyManager.getDeadlineItems()) {
            if (item.done) continue;
            long d = item.daysLeft();
            Color c = d < 0 ? UIStyle.RED : d <= 1 ? UIStyle.ORANGE : d <= 7 ? UIStyle.BLUE : UIStyle.MUTED;
            JPanel r = new JPanel(new BorderLayout(10, 0));
            r.setOpaque(false);
            r.setBorder(new EmptyBorder(5, 0, 5, 0));
            r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            JLabel t = new JLabel(item.title);
            t.setFont(UIStyle.BODY_FONT);
            t.setForeground(UIStyle.TEXT);
            JLabel chip = UIStyle.chip(item.countdownText(), c);
            r.add(t, BorderLayout.CENTER);
            r.add(chip, BorderLayout.EAST);
            rows.add(r);
            if (++shown == 4) break;
        }
        if (shown == 0) rows.add(UIStyle.muted("Nothing pending - you are all caught up."));
        dl.add(rows, BorderLayout.CENTER);

        JPanel focus = UIStyle.card();
        focus.setLayout(new BoxLayout(focus, BoxLayout.Y_AXIS));
        focus.add(UIStyle.heading("Today's Progress"));
        focus.add(Box.createVerticalStrut(14));
        int minutes = studyManager.getFocusMinutesToday();
        int target = studyManager.getPreferences().getDailyTargetHours() * 60;
        JLabel big = new JLabel(minutes + " / " + target + " min focused");
        big.setFont(Fx.font(Font.BOLD, 20));
        big.setForeground(UIStyle.BLUE);
        focus.add(big);
        focus.add(Box.createVerticalStrut(8));
        final float frac = target == 0 ? 0 : Math.min(1f, minutes / (float) target);
        JComponent bar = new JComponent() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Fx.quality(g);
                g.setColor(UIStyle.TRACK);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                if (frac > 0) {
                    g.setPaint(new GradientPaint(0, 0, UIStyle.BLUE, getWidth(), 0, UIStyle.PURPLE));
                    g.fillRoundRect(0, 0, Math.max(getHeight(), (int) (getWidth() * frac)), getHeight(),
                            getHeight(), getHeight());
                }
                g.dispose();
            }
        };
        bar.setPreferredSize(new Dimension(200, 10));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        big.setAlignmentX(Component.LEFT_ALIGNMENT);
        focus.add(bar);
        focus.add(Box.createVerticalStrut(14));
        int streak = studyManager.getFocusStreak();
        JLabel st = UIStyle.muted(studyManager.getFocusRoundsToday() + " focus rounds today  -  streak: " + streak
                + (streak == 1 ? " day" : " days"));
        st.setAlignmentX(Component.LEFT_ALIGNMENT);
        focus.add(st);
        focus.add(Box.createVerticalStrut(8));
        java.util.List<model.QuizAttempt> att = studyManager.getQuizAttempts();
        JLabel qz = UIStyle.muted(att.isEmpty() ? "No self quiz taken yet"
                : String.format("Last self quiz: %d/%d (%.0f%%)", att.get(att.size() - 1).getCorrect(),
                att.get(att.size() - 1).getTotal(), att.get(att.size() - 1).getPercentage()));
        qz.setAlignmentX(Component.LEFT_ALIGNMENT);
        focus.add(qz);

        panel.add(dl);
        panel.add(focus);
        return panel;
    }

    private JPanel createQuickActionsPanel() {

        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 18));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 155));

        JLabel heading = UIStyle.heading("Quick Actions");

        JPanel buttons = new JPanel(new FlowLayout(
                FlowLayout.LEFT, 12, 0
        ));
        buttons.setOpaque(false);

        JButton addAssessment =
                UIStyle.primaryButton("+ New Assessment");

        addAssessment.addActionListener(event ->
                navigationAction.accept("Assessments")
        );

        JButton viewSubjects =
                UIStyle.secondaryButton("Manage Subjects");

        viewSubjects.addActionListener(event ->
                navigationAction.accept("Subjects & Topics")
        );

        JButton openPlanner =
                UIStyle.secondaryButton("Open Study Planner");

        openPlanner.addActionListener(event ->
                navigationAction.accept("Study Planner")
        );

        JButton generatePlan =
                UIStyle.secondaryButton("Generate Weekly Plan");

        generatePlan.addActionListener(event -> generateStudyPlan());

        buttons.add(addAssessment);
        buttons.add(viewSubjects);
        buttons.add(openPlanner);
        buttons.add(generatePlan);

        JButton quiz = UIStyle.secondaryButton("Take a Self Quiz");
        quiz.addActionListener(event -> navigationAction.accept("Self Quiz"));
        JButton deadlines = UIStyle.secondaryButton("View Deadlines");
        deadlines.addActionListener(event -> navigationAction.accept("Deadlines"));
        buttons.add(quiz);
        buttons.add(deadlines);

        card.add(heading, BorderLayout.NORTH);
        card.add(buttons, BorderLayout.CENTER);

        return card;
    }

    public void refreshData() {

        Student student = studyManager.getCurrentStudent();

        int subjectCount = 0;

        if (student != null && student.getSubjects() != null) {
            subjectCount = student.getSubjects().size();
        }

        subjectsValue.setText(String.valueOf(subjectCount));
        assessmentsValue.setText(
                String.valueOf(studyManager.getAssessments().size())
        );
        recommendationsValue.setText(
                String.valueOf(studyManager.getRecommendations().size())
        );
        plansValue.setText(
                String.valueOf(studyManager.getStudyPlans().size())
        );

        refreshChart(student);
        refreshRecommendations();
    }

    private void refreshChart(Student student) {

        chartContainer.removeAll();

        if (student == null || student.getSubjects().isEmpty()) {
            chartContainer.add(
                    createEmptyState(
                            "No subjects yet",
                            "Add subjects to start tracking performance."
                    ),
                    BorderLayout.CENTER
            );
        } else {
            List<String> labels = new ArrayList<String>();
            List<Double> scores = new ArrayList<Double>();

            for (Subject subject : student.getSubjects()) {

                if (subject == null) {
                    continue;
                }

                double total = 0.0;
                int count = 0;

                for (Assessment assessment : studyManager.getAssessments()) {

                    if (assessment != null
                            && subject.getSubjectId().equals(
                            assessment.getSubjectId())) {

                        total += assessment.calculatePercentage();
                        count++;
                    }
                }

                labels.add(subject.getSubjectName());
                scores.add(count == 0 ? 0.0 : total / count);
            }

            chartContainer.add(
                    new SubjectBarChart(labels, scores),
                    BorderLayout.CENTER
            );
        }

        chartContainer.revalidate();
        chartContainer.repaint();
    }

    private void refreshRecommendations() {

        recommendationContainer.removeAll();

        List<Recommendation> recommendations =
                studyManager.getRecommendations();

        int displayed = 0;

        for (Recommendation recommendation : recommendations) {

            if (recommendation == null || recommendation.isCompleted()) {
                continue;
            }

            JPanel item = new JPanel(new BorderLayout(8, 5));
            item.setOpaque(false);
            item.setBorder(new EmptyBorder(10, 0, 10, 0));

            JLabel priority = new JLabel(
                    recommendation.getPriority().toUpperCase()
            );

            priority.setFont(new Font("SansSerif", Font.BOLD, 10));
            priority.setForeground(
                    "High".equalsIgnoreCase(recommendation.getPriority())
                            ? UIStyle.RED
                            : UIStyle.ORANGE
            );

            JLabel message = new JLabel(
                    "<html><div style='width:210px'>"
                            + escapeHtml(recommendation.getMessage())
                            + "</div></html>"
            );
            message.setFont(UIStyle.BODY_FONT);
            message.setForeground(UIStyle.TEXT);

            item.add(priority, BorderLayout.NORTH);
            item.add(message, BorderLayout.CENTER);

            recommendationContainer.add(item);
            recommendationContainer.add(new JSeparator());

            displayed++;

            if (displayed == 3) {
                break;
            }
        }

        if (displayed == 0) {
            recommendationContainer.add(
                    createEmptyState(
                            "No pending recommendations",
                            "Add assessments to generate performance insights."
                    )
            );
        }

        recommendationContainer.revalidate();
        recommendationContainer.repaint();
    }

    private JPanel createEmptyState(String title, String description) {

        JPanel panel = new JPanel();
        panel.setBackground(UIStyle.SURFACE);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UIStyle.HEADING_FONT);
        titleLabel.setForeground(UIStyle.TEXT);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel descriptionLabel = new JLabel(
                "<html><div style='width:260px'>"
                        + escapeHtml(description)
                        + "</div></html>"
        );
        descriptionLabel.setFont(UIStyle.BODY_FONT);
        descriptionLabel.setForeground(UIStyle.MUTED);
        descriptionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(Box.createVerticalGlue());
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(8));
        panel.add(descriptionLabel);
        panel.add(Box.createVerticalGlue());

        return panel;
    }

    private String escapeHtml(String text) {

        if (text == null) {
            return "";
        }

        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private void generateStudyPlan() {

        if (studyManager.getCurrentStudent() == null) {
            Dialogs.message(
                    this,
                    "Please set up a student profile first.",
                    "Student Required",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {
            studyManager.refreshRecommendations();

            if (studyManager.getRecommendations().isEmpty()) {
                Dialogs.message(
                        this,
                        "No recommendations are available yet. Add assessments first.",
                        "No Study Tasks",
                        JOptionPane.INFORMATION_MESSAGE
                );
                return;
            }

            studyManager.createStudyPlan(LocalDate.now());

            studyManager.saveAll();

            Dialogs.message(
                    this,
                    "Your weekly study plan has been generated.",
                    "Plan Created",
                    JOptionPane.INFORMATION_MESSAGE
            );

            refreshData();
            navigationAction.accept("Study Planner");

        } catch (Exception ex) {
            Dialogs.message(
                    this,
                    "Could not create the study plan: " + ex.getMessage(),
                    "Operation Failed",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private static class SubjectBarChart extends JPanel {

        private final List<String> labels;
        private final List<Double> scores;

        public SubjectBarChart(
                List<String> labels, List<Double> scores) {

            this.labels = labels;
            this.scores = scores;

            setBackground(UIStyle.SURFACE);
            setPreferredSize(new Dimension(350, 230));
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int left = 42;
            int right = getWidth() - 15;
            int top = 18;
            int bottom = getHeight() - 45;

            int chartHeight = bottom - top;
            int chartWidth = right - left;

            g.setFont(new Font("SansSerif", Font.PLAIN, 10));

            for (int i = 0; i <= 4; i++) {

                int y = bottom - (chartHeight * i / 4);
                int percentage = i * 25;

                g.setColor(UIStyle.BORDER);
                g.drawLine(left, y, right, y);

                g.setColor(UIStyle.MUTED);
                g.drawString(percentage + "%", 4, y + 4);
            }

            if (scores.isEmpty()) {
                g.setColor(UIStyle.MUTED);
                g.drawString(
                        "Add subjects and assessments to view your chart.",
                        left + 5,
                        top + 35
                );
                g.dispose();
                return;
            }

            int slotWidth = Math.max(1, chartWidth / scores.size());
            int barWidth = Math.min(34, Math.max(12, slotWidth / 2));

            for (int i = 0; i < scores.size(); i++) {

                double score = Math.max(
                        0.0, Math.min(100.0, scores.get(i))
                );

                int barHeight = (int) (chartHeight * score / 100.0);
                int x = left + i * slotWidth
                        + (slotWidth - barWidth) / 2;
                int y = bottom - barHeight;

                g.setColor(UIStyle.BLUE);
                g.fillRoundRect(x, y, barWidth, barHeight, 8, 8);

                g.setColor(UIStyle.TEXT);
                g.setFont(new Font("SansSerif", Font.BOLD, 10));
                g.drawString(
                        String.format("%.0f%%", score),
                        x - 3,
                        Math.max(top + 10, y - 5)
                );

                g.setColor(UIStyle.MUTED);
                g.setFont(new Font("SansSerif", Font.PLAIN, 9));

                String label = labels.get(i);

                if (label.length() > 9) {
                    label = label.substring(0, 8) + "...";
                }

                g.drawString(
                        label,
                        x - 7,
                        bottom + 18
                );
            }

            g.dispose();
        }
    }
}