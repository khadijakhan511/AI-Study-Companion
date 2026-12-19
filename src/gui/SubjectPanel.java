package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import model.Assessment;
import model.PerformanceRecord;
import model.Subject;
import model.Topic;
import service.StudyManager;

/** Subjects on the left, topics of the selected subject on the right. Full add / rename / delete. */
public class SubjectPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final StudyManager manager;
    private final DefaultListModel<Subject> subjectModel = new DefaultListModel<>();
    private final JList<Subject> subjectList = new JList<>(subjectModel);
    private final JTextField subjectName = new JTextField();
    private final JSpinner credits = new JSpinner(new SpinnerNumberModel(3, 1, 12, 1));
    private final JLabel topicsTitle = UIStyle.heading("Topics");
    private final DefaultTableModel topicModel = new DefaultTableModel(
            new String[] {"Topic", "Notes", "Assessments", "Average"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable topicTable = new JTable(topicModel);
    private final JTextField topicName = new JTextField();
    private final JTextField topicNotes = new JTextField();
    private final List<Topic> shownTopics = new ArrayList<>();
    private final Map<String, Double> subjectAvg = new HashMap<>();

    public SubjectPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();
        page.add(Pages.banner("hero_plan.jpg", "Organise what you study",
                "Create subjects, break them into topics and track each one.", UIStyle.PURPLE), BorderLayout.NORTH);

        JPanel body = new JPanel(new GridLayout(1, 2, 18, 0));
        body.setOpaque(false);
        body.add(buildSubjectsCard());
        body.add(buildTopicsCard());
        page.add(body, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
        reload(null);
    }

    private JPanel buildSubjectsCard() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 14));
        card.add(UIStyle.heading("Subjects"), BorderLayout.NORTH);

        subjectList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        subjectList.setCellRenderer(new SubjectRenderer());
        subjectList.setFixedCellHeight(70);
        subjectList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showTopics();
        });
        JScrollPane sp = new JScrollPane(subjectList);
        sp.setBorder(null);
        card.add(sp, BorderLayout.CENTER);

        JPanel form = new JPanel(new BorderLayout(10, 8));
        form.setOpaque(false);
        JPanel inputs = new JPanel(new GridLayout(1, 2, 10, 0));
        inputs.setOpaque(false);
        inputs.add(Pages.field("Subject name", subjectName));
        inputs.add(Pages.field("Credit hours", credits));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JComponent add = UIStyle.primaryButton("+ Add Subject");
        ((javax.swing.JButton) add).addActionListener(e -> addSubject());
        JComponent rename = UIStyle.secondaryButton("Rename");
        ((javax.swing.JButton) rename).addActionListener(e -> renameSubject());
        JComponent del = UIStyle.dangerButton("Delete");
        ((javax.swing.JButton) del).addActionListener(e -> deleteSubject());
        buttons.add(add);
        buttons.add(rename);
        buttons.add(del);
        form.add(inputs, BorderLayout.NORTH);
        form.add(buttons, BorderLayout.SOUTH);
        card.add(form, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildTopicsCard() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 14));
        card.add(topicsTitle, BorderLayout.NORTH);
        card.add(new JScrollPane(topicTable), BorderLayout.CENTER);
        topicTable.getColumnModel().getColumn(0).setPreferredWidth(170);
        topicTable.getColumnModel().getColumn(1).setPreferredWidth(240);
        topicTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        topicTable.getColumnModel().getColumn(3).setPreferredWidth(90);

        JPanel form = new JPanel(new BorderLayout(10, 8));
        form.setOpaque(false);
        JPanel inputs = new JPanel(new GridLayout(1, 2, 10, 0));
        inputs.setOpaque(false);
        inputs.add(Pages.field("Topic name", topicName));
        inputs.add(Pages.field("Notes / learning target", topicNotes));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        javax.swing.JButton add = UIStyle.primaryButton("+ Add Topic");
        add.addActionListener(e -> addTopic());
        javax.swing.JButton upd = UIStyle.secondaryButton("Update Selected");
        upd.addActionListener(e -> updateTopic());
        javax.swing.JButton del = UIStyle.dangerButton("Delete");
        del.addActionListener(e -> deleteTopic());
        buttons.add(add);
        buttons.add(upd);
        buttons.add(del);
        form.add(inputs, BorderLayout.NORTH);
        form.add(buttons, BorderLayout.SOUTH);
        card.add(form, BorderLayout.SOUTH);
        topicTable.getSelectionModel().addListSelectionListener(e -> {
            int r = topicTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && r >= 0 && r < shownTopics.size()) {
                topicName.setText(shownTopics.get(r).getTopicName());
                topicNotes.setText(shownTopics.get(r).getNotes());
            }
        });
        return card;
    }

    // ---------- data ----------

    private void reload(String keepSubjectId) {
        subjectAvg.clear();
        for (PerformanceRecord r : manager.analyzePerformance()) {
            if (r.getTopicId().isEmpty()) subjectAvg.put(r.getSubjectId(), r.getAveragePercentage());
        }
        subjectModel.clear();
        for (Subject s : manager.getCurrentStudent().getSubjects()) subjectModel.addElement(s);
        int sel = 0;
        for (int i = 0; i < subjectModel.size(); i++) {
            if (subjectModel.get(i).getSubjectId().equals(keepSubjectId)) sel = i;
        }
        if (!subjectModel.isEmpty()) subjectList.setSelectedIndex(sel);
        showTopics();
    }

    private void showTopics() {
        Subject s = subjectList.getSelectedValue();
        topicModel.setRowCount(0);
        shownTopics.clear();
        if (s == null) {
            topicsTitle.setText("Topics");
            return;
        }
        topicsTitle.setText("Topics of " + s.getSubjectName());
        Map<String, Double> avg = new HashMap<>();
        for (PerformanceRecord r : manager.analyzePerformance()) {
            if (!r.getTopicId().isEmpty() && r.getSubjectId().equals(s.getSubjectId())) {
                avg.put(r.getTopicId(), r.getAveragePercentage());
            }
        }
        for (Topic t : s.getTopics()) {
            int count = 0;
            for (Assessment a : manager.getAssessments()) if (t.getTopicId().equals(a.getTopicId())) count++;
            shownTopics.add(t);
            Double a = avg.get(t.getTopicId());
            topicModel.addRow(new Object[] {t.getTopicName(), t.getNotes(), count,
                    a == null ? "-" : String.format("%.1f%%", a)});
        }
    }

    private void addSubject() {
        try {
            Subject s = manager.addSubject(subjectName.getText(), (Integer) credits.getValue());
            subjectName.setText("");
            Pages.save(this, manager);
            reload(s.getSubjectId());
            ToastManager.success(this, "Subject added");
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void renameSubject() {
        Subject s = subjectList.getSelectedValue();
        if (s == null) {
            ToastManager.error(this, "Select a subject first");
            return;
        }
        String name = Dialogs.input(this, "Rename subject", "New subject name:", s.getSubjectName());
        if (name == null) return;
        try {
            s.setSubjectName(name);
            Pages.save(this, manager);
            reload(s.getSubjectId());
            ToastManager.success(this, "Subject renamed");
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void deleteSubject() {
        Subject s = subjectList.getSelectedValue();
        if (s == null) {
            ToastManager.error(this, "Select a subject first");
            return;
        }
        boolean ok = Dialogs.confirm(this, "Delete subject?", "\"" + s.getSubjectName()
                + "\" will be deleted with its topics and all linked assessments. This cannot be undone.",
                Dialogs.Kind.DANGER, "Delete", "Cancel");
        if (!ok) return;
        manager.removeSubject(s.getSubjectId());
        Pages.save(this, manager);
        reload(null);
        ToastManager.info(this, "Subject deleted");
    }

    private void addTopic() {
        Subject s = subjectList.getSelectedValue();
        if (s == null) {
            ToastManager.error(this, "Create and select a subject first");
            return;
        }
        try {
            manager.addTopic(s.getSubjectId(), topicName.getText(), topicNotes.getText());
            topicName.setText("");
            topicNotes.setText("");
            Pages.save(this, manager);
            reload(s.getSubjectId());
            ToastManager.success(this, "Topic added");
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void updateTopic() {
        int r = topicTable.getSelectedRow();
        if (r < 0 || r >= shownTopics.size()) {
            ToastManager.error(this, "Select a topic row first");
            return;
        }
        try {
            Topic t = shownTopics.get(r);
            t.setTopicName(topicName.getText());
            t.setNotes(topicNotes.getText());
            Pages.save(this, manager);
            showTopics();
            ToastManager.success(this, "Topic updated");
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void deleteTopic() {
        int r = topicTable.getSelectedRow();
        Subject s = subjectList.getSelectedValue();
        if (r < 0 || r >= shownTopics.size() || s == null) {
            ToastManager.error(this, "Select a topic row first");
            return;
        }
        manager.removeTopic(s.getSubjectId(), shownTopics.get(r).getTopicId());
        Pages.save(this, manager);
        reload(s.getSubjectId());
        ToastManager.info(this, "Topic deleted");
    }

    /** Subject "cards" inside the list. */
    private class SubjectRenderer implements ListCellRenderer<Subject> {
        @Override
        public Component getListCellRendererComponent(JList<? extends Subject> list, Subject s, int index,
                                                      boolean selected, boolean focus) {
            return new JComponent() {
                private static final long serialVersionUID = 1L;

                {
                    setPreferredSize(new Dimension(200, 70));
                }

                @Override
                protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    Fx.quality(g);
                    int w = getWidth(), h = getHeight();
                    Color accent = Pages.ACCENTS[index % Pages.ACCENTS.length];
                    g.setColor(selected ? Fx.alpha(accent, 24) : UIStyle.SURFACE);
                    g.fill(new RoundRectangle2D.Float(0, 4, w - 1, h - 8, 14, 14));
                    g.setColor(selected ? accent : UIStyle.BORDER);
                    g.draw(new RoundRectangle2D.Float(0, 4, w - 1.5f, h - 8.5f, 14, 14));
                    g.setColor(accent);
                    g.fill(new RoundRectangle2D.Float(12, 17, 36, 36, 10, 10));
                    g.setColor(Color.WHITE);
                    g.setFont(Fx.font(Font.BOLD, 15));
                    String ini = s.getSubjectName().substring(0, 1).toUpperCase();
                    g.drawString(ini, 30 - g.getFontMetrics().stringWidth(ini) / 2, 41);
                    g.setColor(UIStyle.TEXT);
                    g.setFont(Fx.font(Font.BOLD, 14));
                    g.drawString(clip(g, s.getSubjectName(), w - 150), 60, 32);
                    g.setColor(UIStyle.MUTED);
                    g.setFont(Fx.font(Font.PLAIN, 12));
                    g.drawString(s.getCreditHours() + " credits  -  " + s.getTopics().size() + " topics", 60, 50);
                    Double a = subjectAvg.get(s.getSubjectId());
                    if (a != null) {
                        g.setFont(Fx.font(Font.BOLD, 14));
                        g.setColor(a < 50 ? UIStyle.RED : a < 70 ? UIStyle.ORANGE : UIStyle.GREEN);
                        String t = String.format("%.0f%%", a);
                        g.drawString(t, w - 14 - g.getFontMetrics().stringWidth(t), 40);
                    }
                    g.dispose();
                }

                private String clip(Graphics2D g, String t, int max) {
                    while (t.length() > 3 && g.getFontMetrics().stringWidth(t) > max) t = t.substring(0, t.length() - 2);
                    return t;
                }
            };
        }
    }
}
