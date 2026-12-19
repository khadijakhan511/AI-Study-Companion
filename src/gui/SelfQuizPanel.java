package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import javax.swing.AbstractAction;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import model.Flashcard;
import model.QuizAttempt;
import model.QuizQuestion;
import model.Subject;
import model.Topic;
import service.QuizGenerator;
import service.StudyManager;

/**
 * Self-assessment quizzes: build a question bank (or reuse flashcards), take timed multiple-choice quizzes with
 * instant feedback and sounds, review the answers and keep a history. Results can feed the Assessments analytics.
 */
public class SelfQuizPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String ALL_SUBJECTS = "All subjects", ALL_TOPICS = "All topics", WHOLE = "(Whole subject)";
    private static final String[] SOURCES = {"Question bank + flashcards", "My question bank only", "My flashcards only"};

    private final StudyManager manager;
    private final Random rnd = new Random();
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private PillTabs tabs;
    private final JPanel top = new JPanel(new BorderLayout());

    // ---- setup tab ----
    private final JComboBox<Object> qSubject = new JComboBox<>();
    private final JComboBox<Object> qTopic = new JComboBox<>();
    private final JComboBox<String> qSource = new JComboBox<>(SOURCES);
    private final JSpinner qCount = new JSpinner(new SpinnerNumberModel(10, 1, 50, 1));
    private final JSpinner qSeconds = new JSpinner(new SpinnerNumberModel(0, 0, 300, 5));
    private final JCheckBox qSave = new JCheckBox("Add the result to my Assessments (feeds analytics and recommendations)");
    private final JLabel availLabel = UIStyle.muted(" ");
    private final JPanel statsRow = new JPanel(new GridLayout(1, 4, 14, 0));
    private boolean loadingCombos = false;

    // ---- bank tab ----
    private final JComboBox<Object> bSubject = new JComboBox<>();
    private final JComboBox<Object> bTopic = new JComboBox<>();
    private final JTextField bQuestion = new JTextField();
    private final JTextField bExplain = new JTextField();
    private final JTextField[] bOpt = {new JTextField(), new JTextField(), new JTextField(), new JTextField()};
    private final JRadioButton[] bCorrect = new JRadioButton[4];
    private final DefaultTableModel bankModel = new DefaultTableModel(
            new String[] {"Subject", "Topic", "Question", "Correct answer"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable bankTable = new JTable(bankModel);
    private final List<QuizQuestion> bankShown = new ArrayList<>();
    private final JLabel bankCount = UIStyle.muted(" ");

    // ---- history tab ----
    private final DefaultTableModel histModel = new DefaultTableModel(
            new String[] {"Date", "Subject", "Score", "Percentage", "Time"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable histTable = new JTable(histModel);
    private final TrendChart trend = new TrendChart();

    // ---- running quiz ----
    private final QuizRun run = new QuizRun();

    public SelfQuizPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();

        tabs = new PillTabs(new String[] {"Take a Quiz", "Question Bank", "History"}, i -> {
            cards.show(body, new String[] {"take", "bank", "history"}[i]);
            if (i == 2) refreshHistory();
        });
        top.setOpaque(false);
        top.add(tabs, BorderLayout.WEST);
        page.add(top, BorderLayout.NORTH);

        body.setOpaque(false);
        body.add(buildTake(), "take");
        body.add(buildBank(), "bank");
        body.add(buildHistory(), "history");
        body.add(run, "run");
        page.add(body, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        loadSubjectCombos();
        refreshBank();
        refreshHistory();
        refreshStats();
        updateAvailability();
    }

    // =====================================================================================
    //  Tab 1: take a quiz
    // =====================================================================================

    private JPanel buildTake() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setOpaque(false);
        statsRow.setOpaque(false);
        statsRow.setPreferredSize(new Dimension(900, 92));
        JPanel north = new JPanel(new BorderLayout(0, 16));
        north.setOpaque(false);
        north.add(statsRow, BorderLayout.NORTH);
        root.add(north, BorderLayout.NORTH);

        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 14));
        card.add(UIStyle.heading("Start a self-assessment"), BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 3, 16, 12));
        grid.setOpaque(false);
        grid.add(Pages.field("Subject", qSubject));
        grid.add(Pages.field("Topic", qTopic));
        grid.add(Pages.field("Questions come from", qSource));
        grid.add(Pages.field("Number of questions", qCount));
        grid.add(Pages.field("Seconds per question (0 = no limit)", qSeconds));
        JPanel avail = new JPanel(new BorderLayout());
        avail.setOpaque(false);
        availLabel.setBorder(new EmptyBorder(24, 0, 0, 0));
        avail.add(availLabel, BorderLayout.CENTER);
        grid.add(avail);

        JPanel mid = new JPanel(new BorderLayout(0, 10));
        mid.setOpaque(false);
        mid.add(grid, BorderLayout.NORTH);
        qSave.setOpaque(false);
        qSave.setSelected(true);
        mid.add(qSave, BorderLayout.CENTER);
        card.add(mid, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(UIStyle.muted("Keys during a quiz: 1-4 or A-D to answer, Enter for the next question."),
                BorderLayout.WEST);
        JButton start = UIStyle.primaryButton("Start Quiz");
        start.addActionListener(e -> startQuiz());
        JPanel sb = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        sb.setOpaque(false);
        sb.add(start);
        south.add(sb, BorderLayout.EAST);
        card.add(south, BorderLayout.SOUTH);
        north.add(card, BorderLayout.CENTER);

        qSubject.addActionListener(e -> {
            if (loadingCombos) return;
            loadTopics(qSubject, qTopic, ALL_TOPICS);
            updateAvailability();
        });
        qTopic.addActionListener(e -> { if (!loadingCombos) updateAvailability(); });
        qSource.addActionListener(e -> updateAvailability());
        return root;
    }

    private void loadSubjectCombos() {
        loadingCombos = true;
        qSubject.removeAllItems();
        qSubject.addItem(ALL_SUBJECTS);
        bSubject.removeAllItems();
        for (Subject s : manager.getCurrentStudent().getSubjects()) {
            qSubject.addItem(s);
            bSubject.addItem(s);
        }
        loadTopics(qSubject, qTopic, ALL_TOPICS);
        loadTopics(bSubject, bTopic, WHOLE);
        loadingCombos = false;
    }

    private void loadTopics(JComboBox<Object> subjectBox, JComboBox<Object> topicBox, String firstLabel) {
        boolean was = loadingCombos;
        loadingCombos = true;
        topicBox.removeAllItems();
        topicBox.addItem(firstLabel);
        Object s = subjectBox.getSelectedItem();
        if (s instanceof Subject) for (Topic t : ((Subject) s).getTopics()) topicBox.addItem(t);
        topicBox.setEnabled(s instanceof Subject);
        loadingCombos = was;
    }

    private String selectedSubjectId() {
        Object s = qSubject.getSelectedItem();
        return s instanceof Subject ? ((Subject) s).getSubjectId() : "";
    }

    private String selectedTopicId() {
        Object t = qTopic.getSelectedItem();
        return t instanceof Topic ? ((Topic) t).getTopicId() : "";
    }

    private int sourceMode() {
        int i = qSource.getSelectedIndex();
        return i == 1 ? QuizGenerator.SOURCE_BANK : i == 2 ? QuizGenerator.SOURCE_FLASHCARDS : QuizGenerator.SOURCE_BOTH;
    }

    private void updateAvailability() {
        int n = QuizGenerator.available(manager.getQuizQuestions(), manager.getFlashcards(), selectedSubjectId(),
                selectedTopicId(), sourceMode());
        availLabel.setText(n == 0 ? "No questions yet - add some in the Question Bank tab"
                : n + (n == 1 ? " question available" : " questions available"));
        availLabel.setForeground(n == 0 ? UIStyle.ORANGE : UIStyle.MUTED);
        SpinnerNumberModel m = (SpinnerNumberModel) qCount.getModel();
        m.setMaximum(Math.max(1, n));
        if ((Integer) m.getValue() > Math.max(1, n)) m.setValue(Math.max(1, n));
    }

    private void refreshStats() {
        List<QuizAttempt> a = manager.getQuizAttempts();
        double sum = 0, best = 0;
        for (QuizAttempt q : a) {
            sum += q.getPercentage();
            best = Math.max(best, q.getPercentage());
        }
        statsRow.removeAll();
        statsRow.add(statCard("QUIZZES TAKEN", String.valueOf(a.size()), "Self-assessments finished", UIStyle.BLUE));
        statsRow.add(statCard("AVERAGE SCORE", a.isEmpty() ? "-" : String.format("%.0f%%", sum / a.size()),
                "Across all quizzes", UIStyle.PURPLE));
        statsRow.add(statCard("BEST SCORE", a.isEmpty() ? "-" : String.format("%.0f%%", best), "Your personal best",
                UIStyle.GREEN));
        statsRow.add(statCard("QUESTION BANK", String.valueOf(manager.getQuizQuestions().size()),
                "Questions you wrote", UIStyle.ORANGE));
        statsRow.revalidate();
        statsRow.repaint();
    }

    private JPanel statCard(String title, String value, String sub, Color accent) {
        JPanel c = UIStyle.card();
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(new EmptyBorder(12, 16, 16, 12));
        JLabel t = new JLabel(title);
        t.setFont(Fx.font(Font.BOLD, 10));
        t.setForeground(UIStyle.MUTED);
        JLabel v = new JLabel(value);
        v.setFont(Fx.font(Font.BOLD, 26));
        v.setForeground(accent);
        JLabel s = new JLabel(sub);
        s.setFont(UIStyle.SMALL_FONT);
        s.setForeground(UIStyle.MUTED);
        c.add(t);
        c.add(v);
        c.add(s);
        return c;
    }

    private void startQuiz() {
        List<QuizQuestion> qs = QuizGenerator.build(manager.getQuizQuestions(), manager.getFlashcards(),
                selectedSubjectId(), selectedTopicId(), sourceMode(), (Integer) qCount.getValue(), rnd);
        if (qs.isEmpty()) {
            ToastManager.error(this, "There are no questions for this selection yet");
            return;
        }
        Object s = qSubject.getSelectedItem();
        run.begin(qs, (Integer) qSeconds.getValue(), qSave.isSelected(),
                s instanceof Subject ? ((Subject) s).getSubjectName() : ALL_SUBJECTS);
        top.setVisible(false);
        cards.show(body, "run");
    }

    /** Back to the setup screen (called by the quiz screens). */
    private void leaveQuiz(int tab) {
        top.setVisible(true);
        tabs.select(tab, true);
        refreshStats();
        updateAvailability();
        refreshBank();
        refreshHistory();
    }

    // =====================================================================================
    //  Tab 2: question bank
    // =====================================================================================

    private JPanel buildBank() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setOpaque(false);

        JPanel form = UIStyle.card();
        form.setLayout(new BorderLayout(0, 12));
        form.add(UIStyle.heading("Write a question"), BorderLayout.NORTH);

        JPanel g = new JPanel(new GridLayout(4, 2, 14, 10));
        g.setOpaque(false);
        g.add(Pages.field("Subject", bSubject));
        g.add(Pages.field("Topic (optional)", bTopic));
        JPanel qWrap = Pages.field("Question", bQuestion);
        g.add(qWrap);
        g.add(Pages.field("Explanation shown after answering (optional)", bExplain));
        ButtonGroup group = new ButtonGroup();
        String[] letters = {"A", "B", "C", "D"};
        for (int i = 0; i < 4; i++) {
            bCorrect[i] = new JRadioButton("Correct");
            bCorrect[i].setOpaque(false);
            group.add(bCorrect[i]);
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.add(bOpt[i], BorderLayout.CENTER);
            row.add(bCorrect[i], BorderLayout.EAST);
            g.add(Pages.field("Option " + letters[i] + (i >= 2 ? " (optional)" : ""), row));
        }
        bCorrect[0].setSelected(true);
        bSubject.addActionListener(e -> { if (!loadingCombos) loadTopics(bSubject, bTopic, WHOLE); });
        form.add(g, BorderLayout.CENTER);

        JPanel fb = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        fb.setOpaque(false);
        JButton clear = UIStyle.secondaryButton("Clear");
        clear.addActionListener(e -> clearBankForm());
        JButton add = UIStyle.primaryButton("+ Add Question");
        add.addActionListener(e -> addQuestion());
        fb.add(clear);
        fb.add(add);
        form.add(fb, BorderLayout.SOUTH);
        root.add(form, BorderLayout.NORTH);

        JPanel list = UIStyle.card();
        list.setLayout(new BorderLayout(0, 12));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UIStyle.heading("Your questions"), BorderLayout.WEST);
        head.add(bankCount, BorderLayout.EAST);
        list.add(head, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(bankTable);
        sp.setPreferredSize(new Dimension(600, 220));
        list.add(sp, BorderLayout.CENTER);
        JPanel lb = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        lb.setOpaque(false);
        JButton del = UIStyle.dangerButton("Delete selected");
        del.addActionListener(e -> deleteQuestion());
        lb.add(del);
        list.add(lb, BorderLayout.SOUTH);
        root.add(list, BorderLayout.CENTER);
        return root;
    }

    private void addQuestion() {
        try {
            Object s = bSubject.getSelectedItem();
            if (!(s instanceof Subject)) throw new IllegalArgumentException("Add a subject first (Subjects & Topics page).");
            Object t = bTopic.getSelectedItem();
            List<String> options = new ArrayList<>();
            int correct = 0;
            for (int i = 0; i < 4; i++) {
                options.add(bOpt[i].getText());
                if (bCorrect[i].isSelected()) correct = i;
            }
            manager.addQuizQuestion(((Subject) s).getSubjectId(), t instanceof Topic ? ((Topic) t).getTopicId() : "",
                    bQuestion.getText(), options, correct, bExplain.getText());
            Pages.save(this, manager);
            clearBankForm();
            refreshBank();
            refreshStats();
            updateAvailability();
            ToastManager.success(this, "Question added");
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void clearBankForm() {
        bQuestion.setText("");
        bExplain.setText("");
        for (JTextField f : bOpt) f.setText("");
        bCorrect[0].setSelected(true);
        bQuestion.requestFocusInWindow();
    }

    private void deleteQuestion() {
        int row = bankTable.getSelectedRow();
        if (row < 0 || row >= bankShown.size()) {
            ToastManager.info(this, "Select a question in the table first");
            return;
        }
        boolean ok = Dialogs.confirm(this, "Delete question?", "This question will be removed from your quiz bank.",
                Dialogs.Kind.DANGER, "Delete", "Cancel");
        if (!ok) return;
        manager.removeQuizQuestion(bankShown.get(row).getQuestionId());
        Pages.save(this, manager);
        refreshBank();
        refreshStats();
        updateAvailability();
    }

    private void refreshBank() {
        bankModel.setRowCount(0);
        bankShown.clear();
        for (QuizQuestion q : manager.getQuizQuestions()) {
            bankShown.add(q);
            bankModel.addRow(new Object[] {manager.getSubjectName(q.getSubjectId()),
                    manager.getTopicName(q.getSubjectId(), q.getTopicId()), q.getText(), q.getCorrectAnswer()});
        }
        bankCount.setText(bankShown.size() + (bankShown.size() == 1 ? " question" : " questions"));
    }

    // =====================================================================================
    //  Tab 3: history
    // =====================================================================================

    private JPanel buildHistory() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setOpaque(false);

        JPanel chartCard = UIStyle.card();
        chartCard.setLayout(new BorderLayout(0, 10));
        chartCard.add(UIStyle.heading("Score trend (last 12 quizzes)"), BorderLayout.NORTH);
        trend.setPreferredSize(new Dimension(600, 190));
        chartCard.add(trend, BorderLayout.CENTER);
        root.add(chartCard, BorderLayout.NORTH);

        JPanel list = UIStyle.card();
        list.setLayout(new BorderLayout(0, 12));
        list.add(UIStyle.heading("All attempts"), BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(histTable);
        sp.setPreferredSize(new Dimension(600, 220));
        list.add(sp, BorderLayout.CENTER);
        root.add(list, BorderLayout.CENTER);
        return root;
    }

    private void refreshHistory() {
        histModel.setRowCount(0);
        List<QuizAttempt> a = manager.getQuizAttempts();
        for (int i = a.size() - 1; i >= 0; i--) {
            QuizAttempt q = a.get(i);
            histModel.addRow(new Object[] {q.getTakenAt(), q.getSubjectLabel(), q.getCorrect() + " / " + q.getTotal(),
                    String.format("%.0f%%", q.getPercentage()), formatTime(q.getSeconds())});
        }
        trend.set(a);
    }

    private static String formatTime(int sec) { return String.format("%d:%02d", sec / 60, sec % 60); }

    private static final class TrendChart extends JComponent {
        private static final long serialVersionUID = 1L;
        private List<QuizAttempt> data = new ArrayList<>();

        void set(List<QuizAttempt> all) {
            data = new ArrayList<>(all.subList(Math.max(0, all.size() - 12), all.size()));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight(), left = 40, right = w - 12, top = 10, bottom = h - 24;
            g.setFont(Fx.font(Font.PLAIN, 10));
            for (int p = 0; p <= 100; p += 25) {
                int y = bottom - (bottom - top) * p / 100;
                g.setColor(UIStyle.BORDER);
                g.drawLine(left, y, right, y);
                g.setColor(UIStyle.MUTED);
                g.drawString(p + "%", 6, y + 4);
            }
            if (data.isEmpty()) {
                g.setColor(UIStyle.MUTED);
                g.setFont(Fx.font(Font.PLAIN, 12));
                g.drawString("Finish a quiz to see your progress here.", left + 12, (top + bottom) / 2);
                g.dispose();
                return;
            }
            int n = data.size(), slot = (right - left) / Math.max(1, n), bw = Math.min(36, Math.max(10, slot / 2));
            for (int i = 0; i < n; i++) {
                double pct = data.get(i).getPercentage();
                int bh = (int) ((bottom - top) * pct / 100.0);
                int x = left + i * slot + (slot - bw) / 2, y = bottom - bh;
                Color c = pct < 50 ? UIStyle.RED : pct < 70 ? UIStyle.ORANGE : pct >= 80 ? UIStyle.GREEN : UIStyle.BLUE;
                g.setColor(c);
                g.fill(new RoundRectangle2D.Float(x, y, bw, Math.max(3, bh), 8, 8));
                g.setColor(UIStyle.TEXT);
                g.setFont(Fx.font(Font.BOLD, 10));
                String s = String.format("%.0f", pct);
                g.drawString(s, x + bw / 2 - g.getFontMetrics().stringWidth(s) / 2, Math.max(top + 9, y - 4));
                g.setColor(UIStyle.MUTED);
                g.setFont(Fx.font(Font.PLAIN, 10));
                String d = data.get(i).getTakenAt().length() >= 10 ? data.get(i).getTakenAt().substring(5, 10) : "";
                g.drawString(d, x + bw / 2 - g.getFontMetrics().stringWidth(d) / 2, bottom + 15);
            }
            g.dispose();
        }
    }

    // =====================================================================================
    //  Running a quiz + results
    // =====================================================================================

    private final class QuizRun extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final String Q = "q", R = "r";

        private final CardLayout inner = new CardLayout();
        private List<QuizQuestion> questions = new ArrayList<>();
        private final List<Boolean> correct = new ArrayList<>();
        private final List<Integer> chosen = new ArrayList<>();
        private int index, secondsLimit, secondsLeft;
        private boolean answered, saveToAssessments, running;
        private long startMs;
        private String subjectLabel = ALL_SUBJECTS;
        private Timer questionTimer;

        // question screen widgets
        private final JLabel counter = new JLabel();
        private final JLabel clock = new JLabel();
        private final ProgressBar progress = new ProgressBar();
        private final JLabel subjectChip = new JLabel();
        private final JLabel questionText = new JLabel();
        private final JPanel optionsHolder = new JPanel();
        private final List<Option> options = new ArrayList<>();
        private final JLabel feedback = new JLabel(" ");
        private final JButton next = UIStyle.primaryButton("Next");
        // result screen
        private final JPanel resultHolder = new JPanel(new BorderLayout());

        QuizRun() {
            setLayout(inner);
            setOpaque(false);
            add(buildQuestionScreen(), Q);
            resultHolder.setOpaque(false);
            add(resultHolder, R);
            installKeys();
        }

        private JPanel buildQuestionScreen() {
            JPanel root = new JPanel(new BorderLayout(0, 14));
            root.setOpaque(false);

            JPanel head = UIStyle.card();
            head.setLayout(new BorderLayout(14, 8));
            counter.setFont(Fx.font(Font.BOLD, 14));
            counter.setForeground(UIStyle.TEXT);
            clock.setFont(Fx.font(Font.BOLD, 14));
            clock.setForeground(UIStyle.BLUE);
            JButton quit = UIStyle.ghostButton("Quit quiz");
            quit.addActionListener(e -> quit());
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
            right.setOpaque(false);
            right.add(clock);
            right.add(quit);
            head.add(counter, BorderLayout.WEST);
            head.add(right, BorderLayout.EAST);
            progress.setPreferredSize(new Dimension(100, 10));
            head.add(progress, BorderLayout.SOUTH);
            root.add(head, BorderLayout.NORTH);

            JPanel card = UIStyle.card();
            card.setLayout(new BorderLayout(0, 14));
            JPanel qHead = new JPanel();
            qHead.setOpaque(false);
            qHead.setLayout(new BoxLayout(qHead, BoxLayout.Y_AXIS));
            JPanel chipRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            chipRow.setOpaque(false);
            chipRow.setAlignmentX(LEFT_ALIGNMENT);
            subjectChip.setOpaque(false);
            chipRow.add(subjectChip);
            qHead.add(chipRow);
            qHead.add(javax.swing.Box.createVerticalStrut(10));
            questionText.setFont(Fx.font(Font.BOLD, 19));
            questionText.setForeground(UIStyle.TEXT);
            questionText.setAlignmentX(LEFT_ALIGNMENT);
            qHead.add(questionText);
            card.add(qHead, BorderLayout.NORTH);

            optionsHolder.setOpaque(false);
            optionsHolder.setLayout(new BoxLayout(optionsHolder, BoxLayout.Y_AXIS));
            card.add(optionsHolder, BorderLayout.CENTER);

            JPanel foot = new JPanel(new BorderLayout(14, 0));
            foot.setOpaque(false);
            feedback.setFont(Fx.font(Font.PLAIN, 13));
            foot.add(feedback, BorderLayout.CENTER);
            next.addActionListener(e -> advance());
            JPanel nb = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            nb.setOpaque(false);
            nb.add(next);
            foot.add(nb, BorderLayout.EAST);
            card.add(foot, BorderLayout.SOUTH);
            root.add(card, BorderLayout.CENTER);
            return root;
        }

        private void installKeys() {
            String[] keys = {"1", "2", "3", "4", "A", "B", "C", "D"};
            for (int i = 0; i < keys.length; i++) {
                final int opt = i % 4;
                String name = "pick" + i;
                getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keys[i]), name);
                getActionMap().put(name, new AbstractAction() {
                    private static final long serialVersionUID = 1L;

                    @Override
                    public void actionPerformed(java.awt.event.ActionEvent e) {
                        if (running && isShowing() && !answered && opt < options.size()) answer(opt);
                    }
                });
            }
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "nextQ");
            getActionMap().put("nextQ", new AbstractAction() {
                private static final long serialVersionUID = 1L;

                @Override
                public void actionPerformed(java.awt.event.ActionEvent e) {
                    if (running && isShowing() && answered) advance();
                }
            });
        }

        void begin(List<QuizQuestion> qs, int seconds, boolean save, String label) {
            questions = qs;
            secondsLimit = seconds;
            saveToAssessments = save;
            subjectLabel = label;
            correct.clear();
            chosen.clear();
            index = 0;
            running = true;
            startMs = System.currentTimeMillis();
            inner.show(this, Q);
            showQuestion();
        }

        private void showQuestion() {
            stopTimer();
            QuizQuestion q = questions.get(index);
            answered = false;
            counter.setText("Question " + (index + 1) + " of " + questions.size());
            progress.set(index / (float) questions.size());
            String subj = manager.getSubjectName(q.getSubjectId());
            String topic = q.getTopicId().isEmpty() ? "" : "  /  " + manager.getTopicName(q.getSubjectId(), q.getTopicId());
            subjectChip.setText((q.getSubjectId().isEmpty() ? "General" : subj) + topic);
            subjectChip.setFont(Fx.font(Font.BOLD, 11));
            subjectChip.setForeground(UIStyle.BLUE);
            subjectChip.setBorder(new EmptyBorder(3, 10, 3, 10));
            questionText.setText(html(q.getText(), 760));
            optionsHolder.removeAll();
            options.clear();
            String[] letters = {"A", "B", "C", "D"};
            for (int i = 0; i < q.getOptions().size(); i++) {
                final int idx = i;
                Option o = new Option(letters[i], q.getOptions().get(i), () -> { if (!answered) answer(idx); });
                options.add(o);
                optionsHolder.add(o);
                optionsHolder.add(javax.swing.Box.createVerticalStrut(10));
            }
            feedback.setText(" ");
            next.setVisible(false);
            next.setText(index == questions.size() - 1 ? "Finish" : "Next");
            clock.setText(secondsLimit > 0 ? secondsLimit + "s" : "");
            clock.setForeground(UIStyle.BLUE);
            optionsHolder.revalidate();
            optionsHolder.repaint();
            if (secondsLimit > 0) {
                secondsLeft = secondsLimit;
                questionTimer = new Timer(1000, e -> {
                    secondsLeft--;
                    clock.setText(Math.max(0, secondsLeft) + "s");
                    if (secondsLeft <= 5) clock.setForeground(UIStyle.RED);
                    if (secondsLeft <= 0 && !answered) answer(-1);
                });
                questionTimer.start();
            }
        }

        private void answer(int choice) {
            if (answered) return;
            answered = true;
            stopTimer();
            QuizQuestion q = questions.get(index);
            boolean right = choice == q.getCorrectIndex();
            correct.add(right);
            chosen.add(choice);
            for (int i = 0; i < options.size(); i++) {
                options.get(i).reveal(i == q.getCorrectIndex(), i == choice && !right);
            }
            String expl = q.getExplanation().isEmpty() ? "" : "  " + q.getExplanation();
            if (choice < 0) {
                feedback.setForeground(UIStyle.RED);
                feedback.setText(html("Time is up. The correct answer is " + (char) ('A' + q.getCorrectIndex()) + "." + expl, 640));
            } else if (right) {
                feedback.setForeground(UIStyle.GREEN);
                feedback.setText(html("Correct!" + expl, 640));
            } else {
                feedback.setForeground(UIStyle.RED);
                feedback.setText(html("Not quite. The correct answer is " + (char) ('A' + q.getCorrectIndex()) + "." + expl, 640));
            }
            if (right) SoundManager.playCorrect();
            else SoundManager.playWrong();
            progress.set((index + 1) / (float) questions.size());
            next.setVisible(true);
            next.requestFocusInWindow();
        }

        private void advance() {
            if (!answered) return;
            if (index + 1 < questions.size()) {
                index++;
                showQuestion();
            } else {
                finish();
            }
        }

        private void quit() {
            boolean ok = Dialogs.confirm(this, "Quit this quiz?", "Your answers so far will not be saved.",
                    Dialogs.Kind.WARNING, "Quit quiz", "Keep going");
            if (!ok) return;
            running = false;
            stopTimer();
            leaveQuiz(0);
        }

        private void stopTimer() {
            if (questionTimer != null) {
                questionTimer.stop();
                questionTimer = null;
            }
        }

        // ---------- results ----------

        private void finish() {
            running = false;
            stopTimer();
            int total = questions.size(), right = 0;
            for (boolean b : correct) if (b) right++;
            int seconds = (int) ((System.currentTimeMillis() - startMs) / 1000);
            manager.recordQuizAttempt(subjectLabel, total, right, seconds);
            int added = saveToAssessments ? manager.saveQuizAsAssessments(questions, correct) : 0;
            Pages.save(SelfQuizPanel.this, manager);
            double pct = right * 100.0 / total;
            SoundManager.playFinish(pct >= 60);
            buildResult(total, right, seconds, pct);
            inner.show(this, R);
            if (added > 0) {
                ToastManager.success(SelfQuizPanel.this, "Result added to Assessments (" + added + ")");
            }
        }

        private void buildResult(int total, int right, int seconds, double pct) {
            resultHolder.removeAll();
            JPanel root = new JPanel(new BorderLayout(0, 16));
            root.setOpaque(false);

            JPanel summary = UIStyle.card();
            summary.setLayout(new BorderLayout(24, 0));
            ScoreRing ring = new ScoreRing(pct);
            ring.setPreferredSize(new Dimension(150, 150));
            summary.add(ring, BorderLayout.WEST);
            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
            String verdict = pct >= 90 ? "Outstanding!" : pct >= 80 ? "Great work!" : pct >= 60 ? "Good effort"
                    : pct >= 40 ? "Keep practising" : "Time to revise this topic";
            JLabel v = new JLabel(verdict);
            v.setFont(Fx.font(Font.BOLD, 24));
            v.setForeground(UIStyle.TEXT);
            v.setAlignmentX(LEFT_ALIGNMENT);
            JLabel d = new JLabel(right + " of " + total + " correct  -  " + formatTime(seconds) + " total time");
            d.setFont(UIStyle.BODY_FONT);
            d.setForeground(UIStyle.MUTED);
            d.setAlignmentX(LEFT_ALIGNMENT);
            info.add(javax.swing.Box.createVerticalStrut(18));
            info.add(v);
            info.add(javax.swing.Box.createVerticalStrut(6));
            info.add(d);
            info.add(javax.swing.Box.createVerticalStrut(18));
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            btns.setOpaque(false);
            btns.setAlignmentX(LEFT_ALIGNMENT);
            List<QuizQuestion> wrong = new ArrayList<>();
            for (int i = 0; i < questions.size(); i++) if (!correct.get(i)) wrong.add(questions.get(i));
            if (!wrong.isEmpty()) {
                JButton retry = UIStyle.primaryButton("Retry " + wrong.size() + " missed");
                retry.addActionListener(e -> begin(new ArrayList<>(wrong), secondsLimit, false, subjectLabel));
                btns.add(retry);
            }
            JButton again = UIStyle.secondaryButton("New quiz");
            again.addActionListener(e -> leaveQuiz(0));
            JButton hist = UIStyle.secondaryButton("View history");
            hist.addActionListener(e -> leaveQuiz(2));
            btns.add(again);
            btns.add(hist);
            info.add(btns);
            summary.add(info, BorderLayout.CENTER);
            root.add(summary, BorderLayout.NORTH);

            JPanel review = UIStyle.card();
            review.setLayout(new BorderLayout(0, 10));
            review.add(UIStyle.heading("Review your answers"), BorderLayout.NORTH);
            JPanel rows = new JPanel();
            rows.setOpaque(false);
            rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
            for (int i = 0; i < questions.size(); i++) rows.add(reviewRow(i));
            JScrollPane sp = new JScrollPane(PageContainer.fitWidth(rows));
            sp.setBorder(null);
            sp.getViewport().setOpaque(false);
            sp.setOpaque(false);
            sp.setPreferredSize(new Dimension(600, 250));
            sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            review.add(sp, BorderLayout.CENTER);
            root.add(review, BorderLayout.CENTER);
            resultHolder.add(root, BorderLayout.CENTER);
            resultHolder.revalidate();
            UIStyle.polish(resultHolder);
        }

        private JComponent reviewRow(int i) {
            QuizQuestion q = questions.get(i);
            boolean ok = correct.get(i);
            int pick = chosen.get(i);
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setBorder(new EmptyBorder(8, 2, 8, 2));
            JLabel mark = UIStyle.chip(ok ? "OK" : "X", ok ? UIStyle.GREEN : UIStyle.RED);
            mark.setPreferredSize(new Dimension(40, 24));
            JPanel markWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
            markWrap.setOpaque(false);
            markWrap.add(mark);
            row.add(markWrap, BorderLayout.WEST);
            String yours = pick < 0 ? "(no answer)" : q.getOptions().get(pick);
            String text = "<b>" + esc(q.getText()) + "</b><br>"
                    + (ok ? "Your answer: " + esc(yours)
                    : "Your answer: " + esc(yours) + "<br>Correct answer: <b>" + esc(q.getCorrectAnswer()) + "</b>");
            JLabel l = new JLabel(html(text, 640, true));
            l.setFont(UIStyle.BODY_FONT);
            l.setForeground(UIStyle.TEXT);
            row.add(l, BorderLayout.CENTER);
            JPanel wrap = new JPanel(new BorderLayout());
            wrap.setOpaque(false);
            wrap.setAlignmentX(LEFT_ALIGNMENT);
            wrap.add(row, BorderLayout.CENTER);
            JPanel line = new JPanel();
            line.setBackground(UIStyle.BORDER);
            line.setPreferredSize(new Dimension(10, 1));
            wrap.add(line, BorderLayout.SOUTH);
            return wrap;
        }
    }

    // ---------- helpers & small components ----------

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String html(String text, int width) { return html(esc(text), width, true); }

    /** Wraps already-escaped markup in a fixed-width HTML block so JLabels wrap long text. */
    private static String html(String markup, int width, boolean raw) {
        return "<html><div style='width:" + width + "px'>" + markup + "</div></html>";
    }

    private static final class ProgressBar extends JComponent {
        private static final long serialVersionUID = 1L;
        private float value;
        private float shown;
        private Timer anim;

        void set(float v) {
            final float from = shown, to = Math.max(0, Math.min(1, v));
            value = to;
            if (anim != null) anim.stop();
            anim = Fx.animate(300, p -> {
                shown = from + (to - from) * p;
                repaint();
            }, null);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            g.setColor(UIStyle.TRACK);
            g.fillRoundRect(0, 0, w, h, h, h);
            if (shown > 0.001f) {
                g.setPaint(new java.awt.GradientPaint(0, 0, UIStyle.BLUE, w, 0, UIStyle.PURPLE));
                g.fillRoundRect(0, 0, Math.max(h, (int) (w * shown)), h, h, h);
            }
            g.dispose();
        }
    }

    private static final class ScoreRing extends JComponent {
        private static final long serialVersionUID = 1L;
        private final double pct;
        private float shown;

        ScoreRing(double pct) {
            this.pct = pct;
            Fx.animate(900, p -> {
                shown = p;
                repaint();
            }, null);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int d = Math.min(getWidth(), getHeight()) - 16, x = (getWidth() - d) / 2, y = (getHeight() - d) / 2;
            g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(UIStyle.TRACK);
            g.draw(new Ellipse2D.Float(x + 7, y + 7, d - 14, d - 14));
            Color c = pct < 50 ? UIStyle.RED : pct < 70 ? UIStyle.ORANGE : pct >= 80 ? UIStyle.GREEN : UIStyle.BLUE;
            g.setColor(c);
            g.draw(new Arc2D.Float(x + 7, y + 7, d - 14, d - 14, 90, (float) (-360 * pct / 100.0 * shown), Arc2D.OPEN));
            String s = String.format("%.0f%%", pct * shown);
            g.setFont(Fx.font(Font.BOLD, 30));
            g.setColor(UIStyle.TEXT);
            g.drawString(s, (getWidth() - g.getFontMetrics().stringWidth(s)) / 2, getHeight() / 2 + 11);
            g.dispose();
        }
    }

    /** One answer choice: letter badge + wrapped text; turns green / red when the answer is revealed. */
    private static final class Option extends JPanel {
        private static final long serialVersionUID = 1L;
        private final String letter;
        private final Runnable onPick;
        private boolean hover, revealed, isRight, isWrong;
        private final JLabel text = new JLabel();

        Option(String letter, String content, Runnable onPick) {
            this.letter = letter;
            this.onPick = onPick;
            setOpaque(false);
            setLayout(new BorderLayout());
            setAlignmentX(Component.LEFT_ALIGNMENT);
            text.setText(html(content, 700));
            text.setFont(Fx.font(Font.PLAIN, 15));
            text.setForeground(UIStyle.TEXT);
            text.setBorder(new EmptyBorder(14, 62, 14, 16));
            add(text, BorderLayout.CENTER);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
            MouseAdapter m = new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }

                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }

                @Override public void mouseClicked(MouseEvent e) { if (!revealed) Option.this.onPick.run(); }
            };
            addMouseListener(m);
            text.addMouseListener(m);
        }

        void reveal(boolean right, boolean wrong) {
            revealed = true;
            isRight = right;
            isWrong = wrong;
            hover = false;
            setCursor(Cursor.getDefaultCursor());
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            Color border = UIStyle.BORDER, fill = UIStyle.SURFACE_ALT, badge = UIStyle.MUTED;
            if (isRight) {
                border = UIStyle.GREEN;
                fill = Fx.alpha(UIStyle.GREEN, 32);
                badge = UIStyle.GREEN;
            } else if (isWrong) {
                border = UIStyle.RED;
                fill = Fx.alpha(UIStyle.RED, 32);
                badge = UIStyle.RED;
            } else if (hover && !revealed) {
                border = UIStyle.BLUE;
                fill = UIStyle.SELECTION;
                badge = UIStyle.BLUE;
            } else if (revealed) {
                badge = Fx.mix(UIStyle.MUTED, UIStyle.SURFACE, 0.4f);
            }
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 16, 16));
            g.setStroke(new BasicStroke(isRight || isWrong || (hover && !revealed) ? 2f : 1f));
            g.setColor(border);
            g.draw(new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 16, 16));
            int bx = 16, by = (h - 32) / 2;
            g.setColor(badge);
            g.fill(new RoundRectangle2D.Float(bx, by, 32, 32, 10, 10));
            g.setColor(Color.WHITE);
            g.setFont(Fx.font(Font.BOLD, 14));
            g.drawString(letter, bx + 16 - g.getFontMetrics().stringWidth(letter) / 2, by + 21);
            g.dispose();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width, Math.max(58, d.height));
        }
    }

    /** Used by tests / other pages: whether any question source exists. */
    public static boolean hasQuestions(StudyManager m) {
        List<Flashcard> cards = m.getFlashcards();
        return !m.getQuizQuestions().isEmpty() || cards.size() >= 2;
    }

    @SuppressWarnings("unused")
    private static List<String> asList(String... s) { return Arrays.asList(s); }
}
