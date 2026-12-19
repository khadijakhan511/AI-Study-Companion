package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;

import model.Recommendation;
import service.StudyManager;

/** Priority-coded recommendation cards with filters, "done" toggles and one-click plan creation. */
public class RecommendationPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final StudyManager manager;
    private final JPanel list = new JPanel();
    private final JLabel summary = UIStyle.muted(" ");
    private String filter = "All";
    private final JButton[] chips = new JButton[4];

    public RecommendationPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();

        JPanel top = UIStyle.card();
        top.setLayout(new BorderLayout(12, 10));
        JPanel left = new JPanel(new BorderLayout(0, 4));
        left.setOpaque(false);
        left.add(UIStyle.heading("Study recommendations"), BorderLayout.NORTH);
        left.add(summary, BorderLayout.CENTER);
        top.add(left, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton regenerate = UIStyle.secondaryButton("Regenerate");
        regenerate.addActionListener(e -> { manager.refreshRecommendations(); rebuild(); ToastManager.info(this, "Recommendations refreshed"); });
        JButton plan = UIStyle.primaryButton("Create Study Plan");
        plan.addActionListener(e -> createPlan());
        actions.add(regenerate);
        actions.add(plan);
        top.add(actions, BorderLayout.EAST);
        JPanel chipRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        chipRow.setOpaque(false);
        String[] names = {"All", "High", "Medium", "Low"};
        for (int i = 0; i < 4; i++) {
            final String n = names[i];
            chips[i] = UIStyle.secondaryButton(n);
            chips[i].addActionListener(e -> { filter = n; rebuild(); });
            chipRow.add(chips[i]);
        }
        top.add(chipRow, BorderLayout.SOUTH);
        page.add(top, BorderLayout.NORTH);

        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(list, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(holder);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        page.add(sp, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        if (manager.hasAssessments() && manager.getRecommendations().isEmpty()) manager.refreshRecommendations();
        rebuild();
    }

    private void rebuild() {
        for (JButton b : chips) b.putClientProperty("fx.kind", b.getText().equals(filter) ? "primary" : "secondary");
        for (JButton b : chips) b.repaint();
        list.removeAll();
        List<Recommendation> recs = manager.getRecommendations();
        int shown = 0, done = 0;
        for (Recommendation r : recs) {
            if (r.isCompleted()) done++;
            if (!"All".equals(filter) && !filter.equals(r.getPriority())) continue;
            list.add(new Row(r));
            list.add(javax.swing.Box.createVerticalStrut(10));
            shown++;
        }
        if (!manager.hasAssessments()) {
            list.add(Pages.emptyState("No data to analyse yet", "Add quiz, assignment or exam results first."));
            summary.setText("Recommendations appear once you record assessments.");
        } else if (shown == 0) {
            list.add(Pages.emptyState("Nothing here", "No recommendations match this filter."));
            summary.setText(recs.size() + " recommendations - " + done + " completed");
        } else {
            summary.setText(recs.size() + " recommendations - " + done + " completed");
        }
        UIStyle.polish(list);
        list.revalidate();
        list.repaint();
    }

    private void createPlan() {
        try {
            manager.createStudyPlan(LocalDate.now().plusDays(1));
            Pages.save(this, manager);
            ToastManager.success(this, "Study plan created - open Study Planner to view it");
        } catch (IllegalStateException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    /** One recommendation card. */
    private class Row extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Recommendation rec;
        private final Color accent;
        private float check;

        Row(Recommendation r) {
            this.rec = r;
            this.accent = colorFor(r.getPriority());
            this.check = r.isCompleted() ? 1f : 0f;
            setOpaque(false);
            setLayout(new BorderLayout(14, 4));
            setBorder(new EmptyBorder(14, 62, 16, 18));
            setAlignmentX(LEFT_ALIGNMENT);
            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            JLabel title = new JLabel(manager.getTopicName(r.getSubjectId(), r.getTopicId()) + "  -  "
                    + manager.getSubjectName(r.getSubjectId()));
            title.setFont(Fx.font(Font.BOLD, 14));
            title.setForeground(UIStyle.TEXT);
            title.setAlignmentX(LEFT_ALIGNMENT);
            JTextArea msg = area(r.getMessage(), UIStyle.TEXT);
            JTextArea why = area(r.getReason(), UIStyle.MUTED);
            text.add(title);
            text.add(javax.swing.Box.createVerticalStrut(6));
            text.add(msg);
            text.add(javax.swing.Box.createVerticalStrut(4));
            text.add(why);
            add(text, BorderLayout.CENTER);
            JLabel chip = UIStyle.chip(r.getPriority() + " priority", accent);
            JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            east.setOpaque(false);
            east.add(chip);
            add(east, BorderLayout.NORTH);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getX() < 56) {
                        boolean now = !rec.isCompleted();
                        rec.setCompleted(now);
                        final float from = check, to = now ? 1f : 0f;
                        Fx.animate(260, p -> { check = from + (to - from) * p; repaint(); }, RecommendationPanel.this::rebuild);
                    }
                }
            });
        }

        private JTextArea area(String t, Color c) {
            JTextArea a = new JTextArea(t);
            a.setEditable(false);
            // display-only text: never let the caret scroll the surrounding list to the bottom
            UIStyle.freezeCaret(a);
            a.setOpaque(false);
            a.setLineWrap(true);
            a.setWrapStyleWord(true);
            a.setFont(Fx.font(Font.PLAIN, 13));
            a.setForeground(c);
            a.setBorder(null);
            a.setFocusable(false);
            a.setAlignmentX(LEFT_ALIGNMENT);
            return a;
        }

        @Override
        public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 16, 16));
            g.setColor(UIStyle.BORDER);
            g.draw(new RoundRectangle2D.Float(0, 0, w - 1.5f, h - 1.5f, 16, 16));
            g.setColor(accent);
            g.fill(new RoundRectangle2D.Float(0, 0, 6, h - 1, 6, 6));
            g.setColor(Fx.mix(UIStyle.SURFACE, UIStyle.GREEN, check));
            g.fillOval(22, 18, 26, 26);
            g.setColor(Fx.mix(Fx.mix(UIStyle.BORDER, UIStyle.MUTED, 0.45f), UIStyle.GREEN, check));
            g.setStroke(new java.awt.BasicStroke(2f));
            g.drawOval(22, 18, 26, 26);
            if (check > 0.05f) {
                g.setColor(Color.WHITE);
                g.setStroke(new java.awt.BasicStroke(2.6f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[] {29, 34, 42}, new int[] {31, 36, 26}, 3);
            }
            g.dispose();
        }
    }

    private static Color colorFor(String p) {
        if ("High".equals(p)) return UIStyle.RED;
        if ("Medium".equals(p)) return UIStyle.ORANGE;
        return UIStyle.GREEN;
    }
}
