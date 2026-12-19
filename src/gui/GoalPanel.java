package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import model.Flashcard;
import model.Goal;
import model.Subject;
import service.StudyManager;

/** Two tabs: Goals (animated checklist with deadlines) and Flashcards (flip-card revision deck). */
public class GoalPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final StudyManager manager;
    private final PageContainer views = new PageContainer();
    private final JPanel goalsView = new JPanel(new BorderLayout(18, 0));
    private final JPanel cardsView = new JPanel(new BorderLayout(18, 0));
    private JButton goalsTab, cardsTab;

    // goals
    private final JPanel goalList = new JPanel();
    private final JTextField goalTitle = new JTextField();
    private final JTextField goalDate = new JTextField(LocalDate.now().plusDays(7).toString());
    private final JLabel statOpen = new JLabel("0"), statDone = new JLabel("0"), statLate = new JLabel("0");
    private ProgressBar goalProgress = new ProgressBar();

    // flashcards
    private final FlipCard flipCard = new FlipCard();
    private final JComboBox<Object> filter = new JComboBox<>();
    private final JLabel counter = new JLabel("0 / 0");
    private final JTextField question = new JTextField();
    private final JTextField answer = new JTextField();
    private final JComboBox<Subject> cardSubject = new JComboBox<>();
    private final JLabel knownLabel = new JLabel("Known 0  -  Review 0");
    private List<Flashcard> deck = new ArrayList<>();
    private int pos = 0, known = 0, review = 0;

    public GoalPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();
        page.add(Pages.banner("hero_cards.jpg", "Goals & Flashcards",
                "Set deadlines, tick them off and revise with flip cards.", UIStyle.GREEN), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tabs.setOpaque(false);
        goalsTab = UIStyle.primaryButton("Goals");
        cardsTab = UIStyle.secondaryButton("Flashcards");
        goalsTab.addActionListener(e -> switchTab(true));
        cardsTab.addActionListener(e -> switchTab(false));
        tabs.add(goalsTab);
        tabs.add(cardsTab);
        center.add(tabs, BorderLayout.NORTH);

        buildGoalsView();
        buildCardsView();
        views.setBackground(UIStyle.BACKGROUND);
        views.show(goalsView, PageContainer.Effect.FADE);
        center.add(views, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
        refreshGoals();
        rebuildDeck(true);
    }

    private void switchTab(boolean goals) {
        goalsTab.putClientProperty("fx.kind", goals ? "primary" : "secondary");
        cardsTab.putClientProperty("fx.kind", goals ? "secondary" : "primary");
        goalsTab.repaint();
        cardsTab.repaint();
        views.show(goals ? goalsView : cardsView, goals ? PageContainer.Effect.SLIDE_RIGHT : PageContainer.Effect.SLIDE_LEFT);
    }

    // ================= goals =================

    private void buildGoalsView() {
        goalsView.setOpaque(false);
        JPanel left = UIStyle.card();
        left.setLayout(new BorderLayout(0, 14));
        left.setPreferredSize(new Dimension(340, 10));
        left.add(UIStyle.heading("New Goal"), BorderLayout.NORTH);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Pages.field("What do you want to achieve?", goalTitle));
        form.add(javax.swing.Box.createVerticalStrut(12));
        form.add(Pages.field("Target date (yyyy-MM-dd)", goalDate));
        form.add(javax.swing.Box.createVerticalStrut(16));
        JButton add = UIStyle.primaryButton("+ Add Goal");
        add.setAlignmentX(LEFT_ALIGNMENT);
        add.addActionListener(e -> addGoal());
        form.add(add);
        form.add(javax.swing.Box.createVerticalStrut(22));
        JPanel stats = new JPanel(new GridLayout(1, 3, 8, 0));
        stats.setOpaque(false);
        stats.add(stat("Open", statOpen, UIStyle.BLUE));
        stats.add(stat("Done", statDone, UIStyle.GREEN));
        stats.add(stat("Overdue", statLate, UIStyle.RED));
        stats.setAlignmentX(LEFT_ALIGNMENT);
        form.add(stats);
        form.add(javax.swing.Box.createVerticalStrut(16));
        goalProgress.setAlignmentX(LEFT_ALIGNMENT);
        form.add(goalProgress);
        left.add(form, BorderLayout.CENTER);

        JPanel right = UIStyle.card();
        right.setLayout(new BorderLayout(0, 12));
        right.add(UIStyle.heading("Your Goals"), BorderLayout.NORTH);
        goalList.setLayout(new BoxLayout(goalList, BoxLayout.Y_AXIS));
        goalList.setOpaque(false);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(goalList, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(holder);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        right.add(sp, BorderLayout.CENTER);
        goalsView.add(left, BorderLayout.WEST);
        goalsView.add(right, BorderLayout.CENTER);
    }

    private JPanel stat(String name, JLabel value, Color c) {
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

    private void addGoal() {
        try {
            manager.addGoal(goalTitle.getText(), goalDate.getText().trim());
            goalTitle.setText("");
            Pages.save(this, manager);
            refreshGoals();
            ToastManager.success(this, "Goal added");
        } catch (DateTimeParseException ex) {
            ToastManager.error(this, "Date must use the format yyyy-MM-dd");
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void refreshGoals() {
        goalList.removeAll();
        int open = 0, done = 0, late = 0;
        List<Goal> sorted = new ArrayList<>(manager.getGoals());
        sorted.sort((a, b) -> a.isCompleted() == b.isCompleted() ? a.getTargetDate().compareTo(b.getTargetDate())
                : (a.isCompleted() ? 1 : -1));
        for (Goal g : sorted) {
            boolean overdue = !g.isCompleted() && isPast(g.getTargetDate());
            if (g.isCompleted()) done++;
            else open++;
            if (overdue) late++;
            goalList.add(new GoalRow(g, overdue));
            goalList.add(javax.swing.Box.createVerticalStrut(8));
        }
        if (sorted.isEmpty()) goalList.add(Pages.emptyState("No goals yet", "Add your first goal on the left."));
        statOpen.setText(String.valueOf(open));
        statDone.setText(String.valueOf(done));
        statLate.setText(String.valueOf(late));
        goalProgress.setValue(open + done == 0 ? 0f : done / (float) (open + done));
        UIStyle.polish(goalList);
        goalList.revalidate();
        goalList.repaint();
    }

    private boolean isPast(String date) {
        try {
            return LocalDate.parse(date).isBefore(LocalDate.now());
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private static class ProgressBar extends JComponent {
        private static final long serialVersionUID = 1L;
        private float value, shown;

        ProgressBar() {
            setPreferredSize(new Dimension(200, 26));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        }

        void setValue(float v) {
            final float from = shown;
            value = v;
            Fx.animate(600, p -> { shown = from + (value - from) * p; repaint(); }, null);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth();
            g.setColor(UIStyle.TRACK);
            g.fill(new RoundRectangle2D.Float(0, 10, w, 8, 8, 8));
            g.setPaint(new GradientPaint(0, 0, UIStyle.BLUE, w, 0, UIStyle.GREEN));
            g.fill(new RoundRectangle2D.Float(0, 10, Math.max(8, w * shown), 8, 8, 8));
            g.setColor(UIStyle.MUTED);
            g.setFont(Fx.font(Font.PLAIN, 11));
            g.drawString(Math.round(shown * 100) + "% of goals completed", 0, 8);
            g.dispose();
        }
    }

    /** One goal row with an animated check circle and a delete button. */
    private class GoalRow extends JComponent {
        private static final long serialVersionUID = 1L;
        private final Goal goal;
        private final boolean overdue;
        private float check;
        private boolean hoverDelete;

        GoalRow(Goal goal, boolean overdue) {
            this.goal = goal;
            this.overdue = overdue;
            this.check = goal.isCompleted() ? 1f : 0f;
            setPreferredSize(new Dimension(300, 62));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    boolean h = e.getX() > getWidth() - 44;
                    if (h != hoverDelete) { hoverDelete = h; repaint(); }
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getX() > getWidth() - 44) {
                        manager.removeGoal(goal.getGoalId());
                        Pages.save(GoalPanel.this, manager);
                        refreshGoals();
                    } else if (e.getX() < 60) {
                        boolean now = !goal.isCompleted();
                        manager.setGoalCompleted(goal.getGoalId(), now);
                        Pages.save(GoalPanel.this, manager);
                        final float from = check, to = now ? 1f : 0f;
                        Fx.animate(300, p -> { check = from + (to - from) * p; repaint(); }, GoalPanel.this::refreshGoals);
                        if (now) ToastManager.success(GoalPanel.this, "Goal completed - well done!");
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            g.setColor(UIStyle.SURFACE_ALT);
            g.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 14, 14));
            g.setColor(UIStyle.BORDER);
            g.draw(new RoundRectangle2D.Float(0, 0, w - 1.5f, h - 1.5f, 14, 14));
            // check circle
            g.setColor(Fx.mix(UIStyle.SURFACE, UIStyle.GREEN, check));
            g.fill(new Ellipse2D.Float(18, h / 2f - 13, 26, 26));
            g.setColor(Fx.mix(Fx.mix(UIStyle.BORDER, UIStyle.MUTED, 0.45f), UIStyle.GREEN, check));
            g.setStroke(new java.awt.BasicStroke(2f));
            g.draw(new Ellipse2D.Float(18, h / 2f - 13, 26, 26));
            if (check > 0.05f) {
                g.setColor(Fx.alpha(Color.WHITE, (int) (255 * check)));
                g.setStroke(new java.awt.BasicStroke(2.6f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                float cx = 31, cy = h / 2f;
                g.drawLine((int) (cx - 6), (int) cy, (int) (cx - 6 + 4 * check), (int) (cy + 4 * check));
                if (check > 0.5f) g.drawLine((int) (cx - 2), (int) (cy + 4), (int) (cx - 2 + 8 * (check - 0.5f) * 2), (int) (cy + 4 - 9 * (check - 0.5f) * 2));
            }
            // text
            g.setFont(Fx.font(Font.BOLD, 14));
            g.setColor(goal.isCompleted() ? UIStyle.MUTED : UIStyle.TEXT);
            FontMetrics fm = g.getFontMetrics();
            String t = goal.getTitle();
            int maxText = Math.max(0, w - 230);
            if (fm.stringWidth(t) > maxText) {   // shorten once, then add the ellipsis (the old loop never ended on narrow rows)
                while (t.length() > 1 && fm.stringWidth(t + "...") > maxText) t = t.substring(0, t.length() - 1);
                t += "...";
            }
            g.drawString(t, 60, h / 2 - 3);
            if (goal.isCompleted()) g.drawLine(60, h / 2 - 8, 60 + fm.stringWidth(t), h / 2 - 8);
            // due chip
            String due = dueText();
            Color cc = goal.isCompleted() ? UIStyle.GREEN : overdue ? UIStyle.RED : UIStyle.BLUE;
            g.setFont(Fx.font(Font.BOLD, 11));
            g.setColor(UIStyle.MUTED);
            g.drawString("Due " + goal.getTargetDate(), 60, h / 2 + 16);
            int cw = g.getFontMetrics().stringWidth(due) + 20;
            g.setColor(Fx.alpha(cc, 28));
            g.fill(new RoundRectangle2D.Float(w - cw - 56, h / 2f - 11, cw, 22, 22, 22));
            g.setColor(cc);
            g.drawString(due, w - cw - 46, h / 2f + 4);
            // delete x
            g.setColor(hoverDelete ? UIStyle.RED : UIStyle.MUTED);
            g.setStroke(new java.awt.BasicStroke(2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.drawLine(w - 32, h / 2 - 5, w - 22, h / 2 + 5);
            g.drawLine(w - 22, h / 2 - 5, w - 32, h / 2 + 5);
            g.dispose();
        }

        private String dueText() {
            if (goal.isCompleted()) return "Completed";
            try {
                long d = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(goal.getTargetDate()));
                if (d < 0) return Math.abs(d) + "d overdue";
                if (d == 0) return "Due today";
                return d + "d left";
            } catch (DateTimeParseException e) {
                return "No date";
            }
        }
    }

    // ================= flashcards =================

    private void buildCardsView() {
        cardsView.setOpaque(false);
        JPanel main = UIStyle.card();
        main.setLayout(new BorderLayout(0, 14));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UIStyle.heading("Revision Deck"), BorderLayout.WEST);
        JPanel tr = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tr.setOpaque(false);
        counter.setFont(Fx.font(Font.BOLD, 13));
        knownLabel.setFont(UIStyle.SMALL_FONT);
        knownLabel.setForeground(UIStyle.MUTED);
        filter.addActionListener(e -> { if (!rebuilding) rebuildDeck(false); });
        tr.add(knownLabel);
        tr.add(counter);
        tr.add(filter);
        top.add(tr, BorderLayout.EAST);
        main.add(top, BorderLayout.NORTH);
        main.add(flipCard, BorderLayout.CENTER);

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        nav.setOpaque(false);
        JButton prev = UIStyle.secondaryButton("< Previous");
        prev.addActionListener(e -> move(-1));
        JButton again = UIStyle.dangerButton("Need Review");
        again.addActionListener(e -> { review++; updateStats(); move(1); });
        JButton flip = UIStyle.secondaryButton("Flip Card");
        flip.addActionListener(e -> flipCard.flip());
        JButton got = UIStyle.primaryButton("I Know It");
        got.setBackground(UIStyle.GREEN);
        got.addActionListener(e -> { known++; updateStats(); move(1); });
        JButton next = UIStyle.secondaryButton("Next >");
        next.addActionListener(e -> move(1));
        JButton shuffle = UIStyle.ghostButton("Shuffle");
        shuffle.addActionListener(e -> { Collections.shuffle(deck); pos = 0; showCard(); });
        nav.add(prev);
        nav.add(again);
        nav.add(flip);
        nav.add(got);
        nav.add(next);
        nav.add(shuffle);
        main.add(nav, BorderLayout.SOUTH);

        JPanel side = UIStyle.card();
        side.setLayout(new BorderLayout(0, 12));
        side.setPreferredSize(new Dimension(320, 10));
        side.add(UIStyle.heading("Add a Flashcard"), BorderLayout.NORTH);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Pages.field("Subject", cardSubject));
        form.add(javax.swing.Box.createVerticalStrut(10));
        form.add(Pages.field("Question", question));
        form.add(javax.swing.Box.createVerticalStrut(10));
        form.add(Pages.field("Answer", answer));
        form.add(javax.swing.Box.createVerticalStrut(14));
        JButton add = UIStyle.primaryButton("+ Add Card");
        add.setAlignmentX(LEFT_ALIGNMENT);
        add.addActionListener(e -> addCard());
        JButton del = UIStyle.dangerButton("Delete Current Card");
        del.setAlignmentX(LEFT_ALIGNMENT);
        del.addActionListener(e -> deleteCard());
        form.add(add);
        form.add(javax.swing.Box.createVerticalStrut(8));
        form.add(del);
        side.add(form, BorderLayout.CENTER);
        cardsView.add(main, BorderLayout.CENTER);
        cardsView.add(side, BorderLayout.EAST);
    }

    private boolean rebuilding = false;

    private void rebuildDeck(boolean first) {
        rebuilding = true;
        Object selected = filter.getSelectedItem();
        filter.removeAllItems();
        filter.addItem("All subjects");
        cardSubject.removeAllItems();
        for (Subject s : manager.getCurrentStudent().getSubjects()) {
            filter.addItem(s);
            cardSubject.addItem(s);
        }
        if (selected != null) filter.setSelectedItem(selected);
        if (filter.getSelectedIndex() < 0) filter.setSelectedIndex(0);
        rebuilding = false;
        deck = new ArrayList<>();
        Object f = filter.getSelectedItem();
        for (Flashcard c : manager.getFlashcards()) {
            if (!(f instanceof Subject) || ((Subject) f).getSubjectId().equals(c.getSubjectId())) deck.add(c);
        }
        if (pos >= deck.size()) pos = 0;
        showCard();
        updateStats();
    }

    private void showCard() {
        if (deck.isEmpty()) {
            flipCard.setCard(null, "");
            counter.setText("0 / 0");
            return;
        }
        Flashcard c = deck.get(pos);
        Subject s = manager.getCurrentStudent().findSubject(c.getSubjectId());
        flipCard.setCard(c, s == null ? "General" : s.getSubjectName());
        counter.setText((pos + 1) + " / " + deck.size());
    }

    private void move(int d) {
        if (deck.isEmpty()) return;
        pos = (pos + d + deck.size()) % deck.size();
        showCard();
    }

    private void updateStats() { knownLabel.setText("Known " + known + "  -  Review " + review); }

    private void addCard() {
        Subject s = (Subject) cardSubject.getSelectedItem();
        try {
            manager.addFlashcard(s == null ? "" : s.getSubjectId(), question.getText(), answer.getText());
            question.setText("");
            answer.setText("");
            Pages.save(this, manager);
            pos = Math.max(0, deck.size());
            rebuildDeck(false);
            ToastManager.success(this, "Flashcard added");
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void deleteCard() {
        if (deck.isEmpty()) {
            ToastManager.error(this, "No card to delete");
            return;
        }
        manager.removeFlashcard(deck.get(pos).getFlashcardId());
        Pages.save(this, manager);
        rebuildDeck(false);
        ToastManager.info(this, "Flashcard deleted");
    }

    /** Big card that flips around its vertical axis when clicked. */
    private static class FlipCard extends JComponent {
        private static final long serialVersionUID = 1L;
        private Flashcard card;
        private String subject = "";
        private boolean back;
        private float angle;   // 0..1 flip progress, 0 = at rest
        private boolean flipping;

        FlipCard() {
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { flip(); }
            });
        }

        void setCard(Flashcard c, String subject) {
            this.card = c;
            this.subject = subject;
            this.back = false;
            this.angle = 0;
            repaint();
        }

        void flip() {
            if (card == null || flipping) return;
            flipping = true;
            final boolean toBack = !back;
            Fx.animate(520, t -> {
                angle = t;
                back = t > 0.5f ? toBack : !toBack;
                repaint();
            }, () -> { angle = 0; back = toBack; flipping = false; repaint(); });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            if (card == null) {
                g.setColor(UIStyle.MUTED);
                g.setFont(Fx.font(Font.PLAIN, 14));
                String m = "No flashcards yet - add one on the right.";
                g.drawString(m, (w - g.getFontMetrics().stringWidth(m)) / 2, h / 2);
                g.dispose();
                return;
            }
            int cw = Math.min(w - 20, 620), ch = Math.min(h - 10, 280);
            double scaleX = angle == 0 ? 1.0 : Math.abs(Math.cos(angle * Math.PI));
            g.translate(w / 2.0, h / 2.0);
            g.scale(Math.max(0.02, scaleX), 1 + 0.03 * Math.sin(angle * Math.PI));
            g.translate(-cw / 2.0, -ch / 2.0);
            g.setColor(new Color(30, 45, 90, 24));
            g.fill(new RoundRectangle2D.Float(4, 10, cw - 8, ch - 4, 28, 28));
            if (!back) g.setPaint(new GradientPaint(0, 0, UIStyle.BLUE, cw, ch, UIStyle.PURPLE));
            else g.setPaint(new GradientPaint(0, 0, UIStyle.SURFACE, cw, ch, UIStyle.SURFACE_ALT));
            g.fill(new RoundRectangle2D.Float(0, 0, cw, ch - 6, 28, 28));
            if (back) {
                g.setColor(UIStyle.BORDER);
                g.draw(new RoundRectangle2D.Float(0, 0, cw - 1, ch - 7, 28, 28));
            }
            Color text = back ? UIStyle.TEXT : Color.WHITE;
            g.setColor(Fx.alpha(text, 170));
            g.setFont(Fx.font(Font.BOLD, 11));
            g.drawString((back ? "ANSWER" : "QUESTION") + "  -  " + subject.toUpperCase(), 28, 34);
            g.setColor(text);
            g.setFont(Fx.font(Font.BOLD, 22));
            wrap(g, back ? card.getAnswer() : card.getQuestion(), 28, 80, cw - 56, 30);
            g.setColor(Fx.alpha(text, 130));
            g.setFont(Fx.font(Font.PLAIN, 11));
            g.drawString("Click the card to flip", cw - 28 - g.getFontMetrics().stringWidth("Click the card to flip"), ch - 24);
            g.dispose();
        }

        private void wrap(Graphics2D g, String text, int x, int y, int maxW, int lineH) {
            FontMetrics fm = g.getFontMetrics();
            StringBuilder line = new StringBuilder();
            for (String word : text.split("\\s+")) {
                String test = line.length() == 0 ? word : line + " " + word;
                if (fm.stringWidth(test) > maxW && line.length() > 0) {
                    g.drawString(line.toString(), x, y);
                    y += lineH;
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(test);
                }
            }
            g.drawString(line.toString(), x, y);
        }
    }
}
