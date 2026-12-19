package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import exception.InvalidScoreException;
import model.Assessment;
import model.Assignment;
import model.Exam;
import model.Quiz;
import model.Subject;
import model.Topic;
import service.PerformanceAnalyzer;
import service.StudyManager;
import util.AppConstants;

/** Add, filter, edit and delete quiz / assignment / exam results. */
public class AssessmentPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Topic WHOLE = new Topic("", "", "(Whole subject)", "");

    private final StudyManager manager;
    private final PerformanceAnalyzer analyzer = new PerformanceAnalyzer();
    private final JComboBox<String> typeBox = new JComboBox<>(new String[] {"Quiz", "Assignment", "Exam"});
    private final JComboBox<Subject> subjectBox = new JComboBox<>();
    private final JComboBox<Topic> topicBox = new JComboBox<>();
    private final JTextField titleField = new JTextField();
    private final JTextField obtainedField = new JTextField();
    private final JTextField totalField = new JTextField();
    private final JTextField dateField = new JTextField(LocalDate.now().toString());
    private final JTextField categoryField = new JTextField();
    private final JLabel preview = UIStyle.chip("Enter marks to preview", UIStyle.MUTED);
    private final JPanel previewHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));

    private final JComboBox<Object> filterSubject = new JComboBox<>();
    private final JComboBox<String> filterType = new JComboBox<>(new String[] {"All types", "Quiz", "Assignment", "Exam"});
    private final JTextField search = new JTextField();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] {"Type", "Title", "Subject", "Topic", "Score", "Percentage", "Level", "Date"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final List<Assessment> shown = new ArrayList<>();
    private boolean loading = false;

    public AssessmentPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();
        page.add(buildForm(), BorderLayout.NORTH);
        page.add(buildTable(), BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
        loadSubjects();
        refreshTable();
    }

    private JPanel buildForm() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 14));
        card.add(UIStyle.heading("Record a result"), BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 4, 14, 12));
        grid.setOpaque(false);
        grid.add(Pages.field("Type", typeBox));
        grid.add(Pages.field("Subject", subjectBox));
        grid.add(Pages.field("Topic (optional)", topicBox));
        grid.add(Pages.field("Title", titleField));
        grid.add(Pages.field("Obtained marks", obtainedField));
        grid.add(Pages.field("Total marks", totalField));
        grid.add(Pages.field("Date (yyyy-MM-dd)", dateField));
        grid.add(Pages.field("Exam category", categoryField));
        card.add(grid, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        previewHolder.setOpaque(false);
        previewHolder.add(preview);
        bottom.add(previewHolder, BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton clear = UIStyle.secondaryButton("Clear");
        clear.addActionListener(e -> clearForm());
        JButton add = UIStyle.primaryButton("+ Add Assessment");
        add.addActionListener(e -> addAssessment());
        buttons.add(clear);
        buttons.add(add);
        bottom.add(buttons, BorderLayout.EAST);
        card.add(bottom, BorderLayout.SOUTH);

        categoryField.setEnabled(false);
        typeBox.addActionListener(e -> categoryField.setEnabled("Exam".equals(typeBox.getSelectedItem())));
        subjectBox.addActionListener(e -> { if (!loading) loadTopics(); });
        DocumentListener dl = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updatePreview(); }

            @Override public void removeUpdate(DocumentEvent e) { updatePreview(); }

            @Override public void changedUpdate(DocumentEvent e) { updatePreview(); }
        };
        obtainedField.getDocument().addDocumentListener(dl);
        totalField.getDocument().addDocumentListener(dl);
        return card;
    }

    private JPanel buildTable() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 12));
        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.add(UIStyle.heading("Recorded results"), BorderLayout.WEST);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        search.setColumns(14);
        search.putClientProperty("JTextField.placeholderText", "Search title...");
        filters.add(search);
        filters.add(filterSubject);
        filters.add(filterType);
        head.add(filters, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        int[] widths = {90, 190, 200, 160, 90, 95, 100, 100};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        card.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton edit = UIStyle.secondaryButton("Edit Marks");
        edit.addActionListener(e -> editMarks());
        JButton del = UIStyle.dangerButton("Delete Selected");
        del.addActionListener(e -> deleteSelected());
        buttons.add(edit);
        buttons.add(del);
        card.add(buttons, BorderLayout.SOUTH);

        filterSubject.addActionListener(e -> { if (!loading) refreshTable(); });
        filterType.addActionListener(e -> { if (!loading) refreshTable(); });
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshTable(); }

            @Override public void removeUpdate(DocumentEvent e) { refreshTable(); }

            @Override public void changedUpdate(DocumentEvent e) { refreshTable(); }
        });
        return card;
    }

    private void loadSubjects() {
        loading = true;
        subjectBox.removeAllItems();
        filterSubject.removeAllItems();
        filterSubject.addItem("All subjects");
        for (Subject s : manager.getCurrentStudent().getSubjects()) {
            subjectBox.addItem(s);
            filterSubject.addItem(s);
        }
        loading = false;
        loadTopics();
    }

    private void loadTopics() {
        topicBox.removeAllItems();
        topicBox.addItem(WHOLE);
        Subject s = (Subject) subjectBox.getSelectedItem();
        if (s != null) for (Topic t : s.getTopics()) topicBox.addItem(t);
    }

    private void updatePreview() {
        try {
            double o = Double.parseDouble(obtainedField.getText().trim());
            double t = Double.parseDouble(totalField.getText().trim());
            if (t <= 0 || o < 0 || o > t) {
                setPreview("Invalid marks", UIStyle.RED);
                return;
            }
            double p = o / t * 100;
            setPreview(String.format("%.1f%% - %s", p, analyzer.classifyPerformance(p)),
                    p < AppConstants.HIGH_PRIORITY_LIMIT ? UIStyle.RED
                            : p < AppConstants.MEDIUM_PRIORITY_LIMIT ? UIStyle.ORANGE : UIStyle.GREEN);
        } catch (NumberFormatException ex) {
            setPreview("Enter marks to preview", UIStyle.MUTED);
        }
    }

    private void setPreview(String text, Color c) {
        previewHolder.removeAll();
        JLabel l = UIStyle.chip(text, c);
        previewHolder.add(l);
        previewHolder.revalidate();
        previewHolder.repaint();
    }

    private void addAssessment() {
        try {
            Subject subject = (Subject) subjectBox.getSelectedItem();
            if (subject == null) throw new IllegalArgumentException("Create a subject first (Subjects & Topics).");
            Topic topic = (Topic) topicBox.getSelectedItem();
            String topicId = topic == null ? "" : topic.getTopicId();
            String title = titleField.getText().trim();
            if (title.isEmpty()) throw new IllegalArgumentException("Assessment title cannot be blank.");
            double obtained = Double.parseDouble(obtainedField.getText().trim());
            double total = Double.parseDouble(totalField.getText().trim());
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            String id = AppConstants.newId("ASM");
            String type = (String) typeBox.getSelectedItem();
            Assessment a;
            if ("Quiz".equals(type)) a = new Quiz(id, title, subject.getSubjectId(), topicId, obtained, total, date);
            else if ("Assignment".equals(type)) a = new Assignment(id, title, subject.getSubjectId(), topicId, obtained, total, date);
            else a = new Exam(id, title, subject.getSubjectId(), topicId, obtained, total, date, categoryField.getText());
            manager.addAssessment(a);
            Pages.save(this, manager);
            clearForm();
            refreshTable();
            ToastManager.success(this, a.getAssessmentType() + " added: " + String.format("%.1f%%", a.calculatePercentage()));
        } catch (InvalidScoreException ex) {
            ToastManager.error(this, "Invalid marks: " + ex.getMessage());
        } catch (NumberFormatException ex) {
            ToastManager.error(this, "Obtained and total marks must be valid numbers");
        } catch (DateTimeParseException ex) {
            ToastManager.error(this, "Date must use the format yyyy-MM-dd");
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void clearForm() {
        titleField.setText("");
        obtainedField.setText("");
        totalField.setText("");
        categoryField.setText("");
        dateField.setText(LocalDate.now().toString());
    }

    private void refreshTable() {
        model.setRowCount(0);
        shown.clear();
        Object fs = filterSubject.getSelectedItem();
        String ft = (String) filterType.getSelectedItem();
        String q = search.getText().trim().toLowerCase();
        for (Assessment a : manager.getAssessments()) {
            if (fs instanceof Subject && !((Subject) fs).getSubjectId().equals(a.getSubjectId())) continue;
            if (ft != null && !ft.startsWith("All") && !ft.equals(a.getAssessmentType())) continue;
            if (!q.isEmpty() && !a.getTitle().toLowerCase().contains(q)) continue;
            double p = a.calculatePercentage();
            shown.add(a);
            model.addRow(new Object[] {a.getAssessmentType(), a.getTitle(),
                    manager.getSubjectName(a.getSubjectId()), manager.getTopicName(a.getSubjectId(), a.getTopicId()),
                    trim(a.getObtainedMarks()) + " / " + trim(a.getTotalMarks()),
                    String.format("%.1f%%", p), analyzer.classifyPerformance(p), a.getAssessmentDate()});
        }
    }

    private String trim(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v); }

    private Assessment selected() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= shown.size()) {
            ToastManager.error(this, "Select a result in the table first");
            return null;
        }
        return shown.get(r);
    }

    private void editMarks() {
        Assessment a = selected();
        if (a == null) return;
        String in = Dialogs.input(this, "Update marks", "New obtained marks (out of " + trim(a.getTotalMarks()) + "):",
                trim(a.getObtainedMarks()));
        if (in == null) return;
        try {
            a.setObtainedMarks(Double.parseDouble(in.trim()));
            Pages.save(this, manager);
            refreshTable();
            ToastManager.success(this, "Marks updated");
        } catch (InvalidScoreException ex) {
            ToastManager.error(this, "Invalid marks: " + ex.getMessage());
        } catch (NumberFormatException ex) {
            ToastManager.error(this, "Marks must be a valid number");
        }
    }

    private void deleteSelected() {
        Assessment a = selected();
        if (a == null) return;
        boolean ok = Dialogs.confirm(this, "Delete assessment?", "\"" + a.getTitle() + "\" will be permanently removed.",
                Dialogs.Kind.DANGER, "Delete", "Cancel");
        if (!ok) return;
        manager.removeAssessment(a.getId());
        Pages.save(this, manager);
        refreshTable();
        ToastManager.info(this, "Assessment deleted");
    }
}
