package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import model.Deadline;
import model.Subject;
import service.DeadlineItem;
import service.StudyManager;

/** Deadlines page: add assignments / exams / projects, see what is overdue or due soon, tick them off. */
public class DeadlinePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String[] FILTERS = {"All", "Overdue", "Today", "This week", "Later", "Done"};
    private static final Object GENERAL = "(General)";

    private final StudyManager manager;
    private final JTextField titleField = new JTextField();
    private final JComboBox<Object> subjectBox = new JComboBox<>();
    private final JComboBox<String> typeBox = new JComboBox<>(Deadline.TYPES);
    private final JTextField dateField = new JTextField(LocalDate.now().plusDays(1).toString());
    private final JTextField notesField = new JTextField();
    private final JPanel list = new JPanel();
    private final JPanel summary = new JPanel(new GridLayout(1, 4, 14, 0));
    private final MiniCalendar calendar = new MiniCalendar();
    private final JLabel formTitle = UIStyle.heading("Add a deadline");
    private final JButton addButton = UIStyle.primaryButton("+ Add Deadline");
    private final JButton cancelEdit = UIStyle.secondaryButton("Cancel");
    private String editingId;
    private int filter = 0;
    private PillTabs filterTabs;

    public DeadlinePanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();

        JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setOpaque(false);
        summary.setOpaque(false);
        summary.setPreferredSize(new Dimension(900, 92));
        top.add(summary, BorderLayout.NORTH);
        top.add(buildForm(), BorderLayout.CENTER);
        page.add(top, BorderLayout.NORTH);
        page.add(buildListCard(), BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        loadSubjects();
        refresh();
    }

    // ---------- UI ----------

    private JPanel buildForm() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(formTitle, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 4, 14, 10));
        grid.setOpaque(false);
        grid.add(Pages.field("Title", titleField));
        grid.add(Pages.field("Subject", subjectBox));
        grid.add(Pages.field("Type", typeBox));
        grid.add(Pages.field("Due date (yyyy-MM-dd)", dateField));
        grid.add(Pages.field("Notes (optional)", notesField));
        JPanel quick = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        quick.setOpaque(false);
        quick.add(quickDate("Tomorrow", 1));
        quick.add(quickDate("+3 days", 3));
        quick.add(quickDate("+1 week", 7));
        grid.add(Pages.field("Quick dates", quick));
        card.add(grid, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        cancelEdit.addActionListener(e -> clearForm());
        cancelEdit.setVisible(false);
        addButton.addActionListener(e -> submit());
        buttons.add(cancelEdit);
        buttons.add(addButton);
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(UIStyle.muted("Tip: click a day in the calendar to use it as the due date."), BorderLayout.WEST);
        south.add(buttons, BorderLayout.EAST);
        card.add(south, BorderLayout.SOUTH);

        calendar.setOnPick(d -> dateField.setText(d.toString()));
        return card;
    }

    private JButton quickDate(String label, int days) {
        JButton b = UIStyle.ghostButton(label);
        b.addActionListener(e -> dateField.setText(LocalDate.now().plusDays(days).toString()));
        return b;
    }

    private JPanel buildListCard() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 12));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UIStyle.heading("Your deadlines"), BorderLayout.WEST);
        filterTabs = new PillTabs(FILTERS, i -> {
            filter = i;
            refresh();
        });
        
        JPanel tabsWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        tabsWrap.setOpaque(false);
        tabsWrap.add(filterTabs);
        head.add(tabsWrap, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        JScrollPane sp = new JScrollPane(PageContainer.fitWidth(list));
        sp.setBorder(null);
        sp.getViewport().setOpaque(false);
        sp.setOpaque(false);
        sp.setPreferredSize(new Dimension(600, 300));
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel center = new JPanel(new BorderLayout(18, 0));
        center.setOpaque(false);
        center.add(sp, BorderLayout.CENTER);
        calendar.setPreferredSize(new Dimension(290, 280));
        center.add(calendar, BorderLayout.EAST);
        card.add(center, BorderLayout.CENTER);
        return card;
    }

    private void loadSubjects() {
        subjectBox.removeAllItems();
        subjectBox.addItem(GENERAL);
        for (Subject s : manager.getCurrentStudent().getSubjects()) subjectBox.addItem(s);
    }

    // ---------- data ----------

    private void submit() {
        try {
            String title = titleField.getText().trim();
            if (title.isEmpty()) throw new IllegalArgumentException("Give the deadline a title.");
            LocalDate due = LocalDate.parse(dateField.getText().trim());
            Object sel = subjectBox.getSelectedItem();
            String subjectId = sel instanceof Subject ? ((Subject) sel).getSubjectId() : "";
            String type = (String) typeBox.getSelectedItem();
            if (editingId == null) {
                manager.addDeadline(title, subjectId, type, due, notesField.getText());
                ToastManager.success(this, "Deadline added");
            } else {
                manager.updateDeadline(editingId, title, subjectId, type, due, notesField.getText());
                ToastManager.success(this, "Deadline updated");
            }
            Pages.save(this, manager);
            clearForm();
            refresh();
        } catch (DateTimeParseException ex) {
            ToastManager.error(this, "Use the date format yyyy-MM-dd, e.g. " + LocalDate.now().plusDays(7));
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void clearForm() {
        editingId = null;
        titleField.setText("");
        notesField.setText("");
        dateField.setText(LocalDate.now().plusDays(1).toString());
        typeBox.setSelectedIndex(0);
        subjectBox.setSelectedIndex(0);
        formTitle.setText("Add a deadline");
        addButton.setText("+ Add Deadline");
        cancelEdit.setVisible(false);
    }

    private void startEdit(DeadlineItem item) {
        editingId = item.id;
        titleField.setText(item.title);
        notesField.setText(item.notes);
        dateField.setText(item.date.toString());
        typeBox.setSelectedItem(item.type);
        subjectBox.setSelectedItem(GENERAL);
        for (Deadline d : manager.getDeadlines()) {
            if (!d.getDeadlineId().equals(item.id)) continue;
            for (int i = 0; i < subjectBox.getItemCount(); i++) {
                Object o = subjectBox.getItemAt(i);
                if (o instanceof Subject && ((Subject) o).getSubjectId().equals(d.getSubjectId())) subjectBox.setSelectedIndex(i);
            }
        }
        formTitle.setText("Edit deadline");
        addButton.setText("Save Changes");
        cancelEdit.setVisible(true);
        titleField.requestFocusInWindow();
    }

    private boolean matches(DeadlineItem i) {
        long d = i.daysLeft();
        switch (filter) {
            case 1: return !i.done && d < 0;
            case 2: return !i.done && d == 0;
            case 3: return !i.done && d >= 0 && d <= 7;
            case 4: return !i.done && d > 7;
            case 5: return i.done;
            default: return true;
        }
    }

    /** Rebuilds the summary cards, the list and the calendar dots. */
    private void refresh() {
        List<DeadlineItem> all = manager.getDeadlineItems();
        int overdue = 0, today = 0, week = 0, done = 0;
        Map<LocalDate, Integer> perDay = new HashMap<>();
        for (DeadlineItem i : all) {
            if (i.done) {
                done++;
                continue;
            }
            long d = i.daysLeft();
            if (d < 0) overdue++;
            else if (d == 0) today++;
            if (d >= 0 && d <= 7) week++;
            perDay.merge(i.date, 1, Integer::sum);
        }
        summary.removeAll();
        summary.add(summaryCard("OVERDUE", overdue, "Needs action now", UIStyle.RED));
        summary.add(summaryCard("DUE TODAY", today, "Finish before midnight", UIStyle.ORANGE));
        summary.add(summaryCard("NEXT 7 DAYS", week, "Coming up this week", UIStyle.BLUE));
        summary.add(summaryCard("COMPLETED", done, "Ticked off so far", UIStyle.GREEN));
        summary.revalidate();
        summary.repaint();

        list.removeAll();
        int shown = 0;
        for (DeadlineItem i : all) {
            if (!matches(i)) continue;
            list.add(new Row(i));
            list.add(javax.swing.Box.createVerticalStrut(8));
            shown++;
        }
        if (shown == 0) {
            JPanel empty = new JPanel(new BorderLayout());
            empty.setOpaque(false);
            empty.setBorder(new EmptyBorder(40, 0, 0, 0));
            JLabel l = UIStyle.muted(all.isEmpty() ? "No deadlines yet - add your first one above."
                    : "Nothing in this view.");
            l.setHorizontalAlignment(JLabel.CENTER);
            empty.add(l, BorderLayout.CENTER);
            list.add(empty);
        }
        list.revalidate();
        list.repaint();
        calendar.setMarks(perDay);
    }

    private JPanel summaryCard(String title, int value, String sub, Color accent) {
        JPanel c = UIStyle.card();
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(new EmptyBorder(12, 16, 16, 12));
        JLabel t = new JLabel(title);
        t.setFont(Fx.font(Font.BOLD, 10));
        t.setForeground(UIStyle.MUTED);
        JLabel v = new JLabel(String.valueOf(value));
        v.setFont(Fx.font(Font.BOLD, 26));
        v.setForeground(value == 0 && accent == UIStyle.RED ? UIStyle.GREEN : accent);
        JLabel s = new JLabel(sub);
        s.setFont(UIStyle.SMALL_FONT);
        s.setForeground(UIStyle.MUTED);
        c.add(t);
        c.add(v);
        c.add(s);
        return c;
    }

    // ---------- one deadline row ----------

    private final class Row extends JComponent {
        private static final long serialVersionUID = 1L;
        private final DeadlineItem item;
        private boolean hover, hoverCheck, hoverEdit, hoverDelete;

        Row(DeadlineItem item) {
            this.item = item;
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(400, 62));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
            setMinimumSize(new Dimension(200, 62));
            setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            MouseAdapter m = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    boolean c = inCheck(e.getX()), ed = inEdit(e.getX()), de = inDelete(e.getX());
                    if (c != hoverCheck || ed != hoverEdit || de != hoverDelete) {
                        hoverCheck = c;
                        hoverEdit = ed;
                        hoverDelete = de;
                        repaint();
                    }
                    setCursor(Cursor.getPredefinedCursor(c || ed || de ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                }

                @Override
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = hoverCheck = hoverEdit = hoverDelete = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (inCheck(e.getX())) {
                        manager.setDeadlineItemDone(item, !item.done);
                        Pages.save(DeadlinePanel.this, manager);
                        if (!item.done) {
                            SoundManager.playCorrect();
                            ToastManager.success(DeadlinePanel.this, "Marked as done");
                        }
                        refresh();
                    } else if (inEdit(e.getX()) && !item.isGoal()) {
                        startEdit(item);
                    } else if (inDelete(e.getX())) {
                        delete();
                    }
                }
            };
            addMouseListener(m);
            addMouseMotionListener(m);
        }

        private boolean inCheck(int x) { return x >= 12 && x <= 44; }

        private boolean inDelete(int x) { return x >= getWidth() - 40 && x <= getWidth() - 10; }

        private boolean inEdit(int x) { return !item.isGoal() && x >= getWidth() - 76 && x < getWidth() - 40; }

        private void delete() {
            String what = item.isGoal() ? "goal" : "deadline";
            boolean ok = Dialogs.confirm(DeadlinePanel.this, "Delete " + what + "?", "\"" + item.title
                    + "\" will be permanently removed.", Dialogs.Kind.DANGER, "Delete", "Cancel");
            if (!ok) return;
            if (item.isGoal()) manager.removeGoal(item.id);
            else manager.removeDeadline(item.id);
            Pages.save(DeadlinePanel.this, manager);
            refresh();
        }

        private Color urgencyColor() {
            if (item.done) return UIStyle.GREEN;
            long d = item.daysLeft();
            if (d < 0) return UIStyle.RED;
            if (d <= 1) return UIStyle.ORANGE;
            if (d <= 7) return UIStyle.BLUE;
            return UIStyle.MUTED;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            Color accent = urgencyColor();
            g.setColor(hover ? UIStyle.SELECTION : UIStyle.SURFACE_ALT);
            g.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 14, 14));
            g.setColor(UIStyle.BORDER);
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 2, h - 2, 14, 14));
            g.setColor(accent);
            g.fill(new RoundRectangle2D.Float(0, 10, 5, h - 20, 5, 5));

            // check circle
            int cx = 16, cy = (h - 22) / 2;
            if (item.done) {
                g.setColor(UIStyle.GREEN);
                g.fillOval(cx, cy, 22, 22);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[] {cx + 6, cx + 10, cx + 16}, new int[] {cy + 11, cy + 15, cy + 7}, 3);
            } else {
                g.setStroke(new BasicStroke(2f));
                g.setColor(hoverCheck ? UIStyle.GREEN : Fx.mix(UIStyle.BORDER, UIStyle.MUTED, 0.5f));
                g.drawOval(cx, cy, 22, 22);
            }

            // title + meta
            int tx = 58, right = w - 80 - 150;
            g.setFont(Fx.font(Font.BOLD, 14));
            g.setColor(item.done ? UIStyle.MUTED : UIStyle.TEXT);
            String title = clip(g, item.title, Math.max(60, right - tx));
            g.drawString(title, tx, 26);
            if (item.done) {
                g.setColor(UIStyle.MUTED);
                int tw = g.getFontMetrics().stringWidth(title);
                g.drawLine(tx, 21, tx + tw, 21);
            }
            g.setFont(Fx.font(Font.PLAIN, 12));
            g.setColor(UIStyle.MUTED);
            StringBuilder meta = new StringBuilder(item.type);
            if (!item.subject.isEmpty()) meta.append("  -  ").append(item.subject);
            meta.append("  -  ").append(item.date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")));
            if (!item.notes.isEmpty()) meta.append("  -  ").append(item.notes);
            g.drawString(clip(g, meta.toString(), Math.max(60, right - tx)), tx, 45);

            // countdown chip
            g.setFont(Fx.font(Font.BOLD, 11));
            String chip = item.countdownText();
            int cw = g.getFontMetrics().stringWidth(chip) + 24;
            int chipX = w - 80 - cw - 10 - (item.isGoal() ? 0 : 0), chipY = (h - 24) / 2;
            g.setColor(Fx.alpha(accent, 34));
            g.fill(new RoundRectangle2D.Float(chipX, chipY, cw, 24, 24, 24));
            g.setColor(accent);
            g.drawString(chip, chipX + 12, chipY + 16);

            // edit + delete icons
            if (!item.isGoal()) {
                g.setColor(hoverEdit ? UIStyle.BLUE : UIStyle.MUTED);
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int ex = w - 62, ey = h / 2 - 7;
                g.drawLine(ex, ey + 14, ex + 3, ey + 9);
                g.drawLine(ex + 3, ey + 9, ex + 12, ey);
                g.drawLine(ex + 5, ey + 12, ex + 14, ey + 3);
                g.drawLine(ex, ey + 14, ex + 5, ey + 12);
            }
            g.setColor(hoverDelete ? UIStyle.RED : UIStyle.MUTED);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int dx = w - 30, dy = h / 2 - 6;
            g.drawLine(dx, dy, dx + 12, dy + 12);
            g.drawLine(dx + 12, dy, dx, dy + 12);
            g.dispose();
        }

        private String clip(Graphics2D g, String s, int max) {
            java.awt.FontMetrics fm = g.getFontMetrics();
            if (fm.stringWidth(s) <= max) return s;
            while (s.length() > 2 && fm.stringWidth(s + "...") > max) s = s.substring(0, s.length() - 1);
            return s + "...";
        }
    }

    // ---------- month calendar with deadline dots ----------

    private static final class MiniCalendar extends JComponent {
        private static final long serialVersionUID = 1L;
        private YearMonth month = YearMonth.now();
        private Map<LocalDate, Integer> marks = new HashMap<>();
        private java.util.function.Consumer<LocalDate> onPick;
        private int hoverDay = -1;
        private boolean hoverPrev, hoverNext;
        private final int headH = 44, cellH = 36;

        MiniCalendar() {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter m = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int d = dayAt(e.getX(), e.getY());
                    boolean p = e.getY() < headH && e.getX() < 44, n = e.getY() < headH && e.getX() > getWidth() - 44;
                    if (d != hoverDay || p != hoverPrev || n != hoverNext) {
                        hoverDay = d;
                        hoverPrev = p;
                        hoverNext = n;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hoverDay = -1;
                    hoverPrev = hoverNext = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getY() < headH) {
                        if (e.getX() < 44) month = month.minusMonths(1);
                        else if (e.getX() > getWidth() - 44) month = month.plusMonths(1);
                        repaint();
                        return;
                    }
                    int d = dayAt(e.getX(), e.getY());
                    if (d > 0 && onPick != null) onPick.accept(month.atDay(d));
                }
            };
            addMouseListener(m);
            addMouseMotionListener(m);
        }

        void setOnPick(java.util.function.Consumer<LocalDate> c) { onPick = c; }

        void setMarks(Map<LocalDate, Integer> marks) {
            this.marks = marks;
            repaint();
        }

        /** Day of month (1..n) under the point, or -1. */
        private int dayAt(int x, int y) {
            if (y < headH + 22) return -1;
            int col = x * 7 / Math.max(1, getWidth());
            int row = (y - headH - 22) / cellH;
            int first = month.atDay(1).getDayOfWeek().getValue() - 1;   // Monday = 0
            int day = row * 7 + col - first + 1;
            return day >= 1 && day <= month.lengthOfMonth() ? day : -1;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth();
            g.setColor(UIStyle.SURFACE_ALT);
            g.fill(new RoundRectangle2D.Float(0, 0, w - 1, getHeight() - 1, 16, 16));
            g.setColor(UIStyle.BORDER);
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 2, getHeight() - 2, 16, 16));

            g.setFont(Fx.font(Font.BOLD, 14));
            String title = month.getMonth().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
                    + " " + month.getYear();
            g.setColor(UIStyle.TEXT);
            g.drawString(title, (w - g.getFontMetrics().stringWidth(title)) / 2, 28);
            g.setColor(hoverPrev ? UIStyle.BLUE : UIStyle.MUTED);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawPolyline(new int[] {24, 18, 24}, new int[] {20, 26, 32}, 3);
            g.setColor(hoverNext ? UIStyle.BLUE : UIStyle.MUTED);
            g.drawPolyline(new int[] {w - 24, w - 18, w - 24}, new int[] {20, 26, 32}, 3);

            String[] dn = {"M", "T", "W", "T", "F", "S", "S"};
            g.setFont(Fx.font(Font.BOLD, 10));
            g.setColor(UIStyle.MUTED);
            for (int i = 0; i < 7; i++) {
                int cx = (int) ((i + 0.5) * w / 7.0);
                g.drawString(dn[i], cx - g.getFontMetrics().stringWidth(dn[i]) / 2, headH + 10);
            }
            int first = month.atDay(1).getDayOfWeek().getValue() - 1;
            LocalDate today = LocalDate.now();
            for (int day = 1; day <= month.lengthOfMonth(); day++) {
                int idx = first + day - 1, col = idx % 7, row = idx / 7;
                int cx = (int) ((col + 0.5) * w / 7.0), cy = headH + 22 + row * cellH + cellH / 2;
                LocalDate date = month.atDay(day);
                boolean isToday = date.equals(today);
                if (isToday) {
                    g.setColor(UIStyle.BLUE);
                    g.fillOval(cx - 14, cy - 14, 28, 28);
                } else if (day == hoverDay) {
                    g.setColor(UIStyle.SELECTION);
                    g.fillOval(cx - 14, cy - 14, 28, 28);
                }
                g.setFont(Fx.font(isToday ? Font.BOLD : Font.PLAIN, 12));
                g.setColor(isToday ? Color.WHITE : UIStyle.TEXT);
                String ds = String.valueOf(day);
                g.drawString(ds, cx - g.getFontMetrics().stringWidth(ds) / 2, cy + 4);
                Integer count = marks.get(date);
                if (count != null) {
                    Color dot = date.isBefore(today) ? UIStyle.RED : (date.equals(today) ? Color.WHITE : UIStyle.ORANGE);
                    if (isToday) dot = Color.WHITE;
                    g.setColor(dot);
                    int n = Math.min(3, count);
                    for (int k = 0; k < n; k++) g.fillOval(cx - (n * 6 - 2) / 2 + k * 6, cy + 9, 4, 4);
                }
            }
            g.dispose();
        }
    }
}
