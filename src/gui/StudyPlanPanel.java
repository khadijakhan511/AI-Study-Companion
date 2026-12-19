package gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import model.StudyPlan;
import model.StudySession;
import service.StudyManager;

/** Generate a plan from the recommendations, then tick sessions off and watch progress. */
public class StudyPlanPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final StudyManager manager;
    private final JTextField startDate = new JTextField(LocalDate.now().plusDays(1).toString());
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] {"#", "Date", "Subject", "Topic", "Minutes", "Task", "Status"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final List<StudySession> shown = new ArrayList<>();
    private final JLabel planTitle = UIStyle.heading("No plan yet");
    private final JLabel counts = UIStyle.muted(" ");
    private final ProgressBar progress = new ProgressBar();
    private final JLabel statSessions = new JLabel("0"), statMinutes = new JLabel("0"), statDone = new JLabel("0%");

    public StudyPlanPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();
        page.add(buildTop(), BorderLayout.NORTH);
        page.add(buildTable(), BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildTop() {
        JPanel row = new JPanel(new BorderLayout(18, 0));
        row.setOpaque(false);

        JPanel gen = UIStyle.card();
        gen.setLayout(new BorderLayout(0, 12));
        gen.add(UIStyle.heading("Generate a plan"), BorderLayout.NORTH);
        JPanel inputs = new JPanel(new BorderLayout(12, 0));
        inputs.setOpaque(false);
        inputs.add(Pages.field("Start date (yyyy-MM-dd)", startDate), BorderLayout.CENTER);
        JButton generate = UIStyle.primaryButton("Generate Plan");
        generate.addActionListener(e -> generate());
        JPanel btn = new JPanel(new BorderLayout());
        btn.setOpaque(false);
        btn.add(generate, BorderLayout.SOUTH);
        inputs.add(btn, BorderLayout.EAST);
        gen.add(inputs, BorderLayout.CENTER);
        gen.add(UIStyle.muted("High priority = 45 min, Medium = 30 min, Low = 20 min; two sessions per day."),
                BorderLayout.SOUTH);

        JPanel prog = UIStyle.card();
        prog.setLayout(new BorderLayout(0, 10));
        prog.add(planTitle, BorderLayout.NORTH);
        JPanel mid = new JPanel(new BorderLayout(0, 8));
        mid.setOpaque(false);
        mid.add(progress, BorderLayout.NORTH);
        JPanel stats = new JPanel(new GridLayout(1, 3, 10, 0));
        stats.setOpaque(false);
        stats.add(stat("Sessions", statSessions, UIStyle.BLUE));
        stats.add(stat("Total minutes", statMinutes, UIStyle.PURPLE));
        stats.add(stat("Completed", statDone, UIStyle.GREEN));
        mid.add(stats, BorderLayout.CENTER);
        prog.add(mid, BorderLayout.CENTER);
        prog.add(counts, BorderLayout.SOUTH);

        gen.setPreferredSize(new java.awt.Dimension(420, 170));
        row.add(gen, BorderLayout.WEST);
        row.add(prog, BorderLayout.CENTER);
        return row;
    }

    private JPanel stat(String name, JLabel value, java.awt.Color c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        value.setFont(Fx.font(Font.BOLD, 24));
        value.setForeground(c);
        JLabel l = UIStyle.muted(name);
        l.setFont(UIStyle.SMALL_FONT);
        p.add(value, BorderLayout.CENTER);
        p.add(l, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildTable() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(UIStyle.heading("Sessions"), BorderLayout.NORTH);
        table.getColumnModel().getColumn(0).setMaxWidth(46);
        table.getColumnModel().getColumn(4).setMaxWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(95);
        table.getColumnModel().getColumn(2).setPreferredWidth(190);
        table.getColumnModel().getColumn(3).setPreferredWidth(150);
        table.getColumnModel().getColumn(5).setPreferredWidth(380);
        table.getColumnModel().getColumn(6).setPreferredWidth(90);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton done = UIStyle.primaryButton("Mark Completed");
        done.setBackground(UIStyle.GREEN);
        done.addActionListener(e -> setCompleted(true));
        JButton undo = UIStyle.secondaryButton("Mark Pending");
        undo.addActionListener(e -> setCompleted(false));
        JButton del = UIStyle.dangerButton("Remove Session");
        del.addActionListener(e -> removeSession());
        buttons.add(undo);
        buttons.add(del);
        buttons.add(done);
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private void generate() {
        try {
            manager.createStudyPlan(LocalDate.parse(startDate.getText().trim()));
            Pages.save(this, manager);
            refresh();
            ToastManager.success(this, "Study plan generated");
        } catch (DateTimeParseException ex) {
            ToastManager.error(this, "Start date must use the format yyyy-MM-dd");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void refresh() {
        model.setRowCount(0);
        shown.clear();
        StudyPlan plan = manager.getLatestPlan();
        if (plan == null) {
            planTitle.setText("No plan yet");
            counts.setText("Add assessments, then press Generate Plan.");
            progress.set(0);
            statSessions.setText("0");
            statMinutes.setText("0");
            statDone.setText("0%");
            return;
        }
        int n = 1, minutes = 0;
        for (StudySession s : plan.getSessions()) {
            shown.add(s);
            minutes += s.getDurationMinutes();
            model.addRow(new Object[] {n++, s.getSessionDate(), manager.getSubjectName(s.getSubjectId()),
                    manager.getTopicName(s.getSubjectId(), s.getTopicId()), s.getDurationMinutes(),
                    s.getTaskDescription(), s.isCompleted() ? "Completed" : "Pending"});
        }
        planTitle.setText(plan.getPlanTitle());
        counts.setText(plan.getCompletedSessionCount() + " completed - " + plan.getPendingSessionCount() + " pending");
        progress.set((float) plan.getCompletionPercentage() / 100f);
        statSessions.setText(String.valueOf(plan.getSessions().size()));
        statMinutes.setText(String.valueOf(minutes));
        statDone.setText(String.format("%.0f%%", plan.getCompletionPercentage()));
    }

    private void setCompleted(boolean done) {
        int r = table.getSelectedRow();
        if (r < 0 || r >= shown.size()) {
            ToastManager.error(this, "Select a session first");
            return;
        }
        shown.get(r).setCompleted(done);
        Pages.save(this, manager);
        refresh();
        table.setRowSelectionInterval(r, r);
        if (done) ToastManager.success(this, "Session completed");
    }

    private void removeSession() {
        int r = table.getSelectedRow();
        StudyPlan plan = manager.getLatestPlan();
        if (r < 0 || r >= shown.size() || plan == null) {
            ToastManager.error(this, "Select a session first");
            return;
        }
        plan.removeSession(shown.get(r).getSessionId());
        Pages.save(this, manager);
        refresh();
    }

    /** Animated gradient progress bar. */
    private static class ProgressBar extends JComponent {
        private static final long serialVersionUID = 1L;
        private float value, shown;

        ProgressBar() {
            setPreferredSize(new java.awt.Dimension(100, 14));
        }

        void set(float v) {
            final float from = shown;
            value = v;
            Fx.animate(600, p -> { shown = from + (value - from) * p; repaint(); }, null);
        }

        @Override
        protected void paintComponent(java.awt.Graphics g0) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth();
            g.setColor(UIStyle.TRACK);
            g.fill(new java.awt.geom.RoundRectangle2D.Float(0, 2, w, 10, 10, 10));
            g.setPaint(new java.awt.GradientPaint(0, 0, UIStyle.BLUE, w, 0, UIStyle.GREEN));
            g.fill(new java.awt.geom.RoundRectangle2D.Float(0, 2, Math.max(10, w * shown), 10, 10, 10));
            g.dispose();
        }
    }
}
