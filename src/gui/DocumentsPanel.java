package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.TransferHandler;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

import model.StudyDocument;
import model.Subject;
import service.StudyManager;

/** "Documents" tab: students upload PDFs, Word files, slides, notes or images and keep them with their studies. */
public class DocumentsPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String GENERAL = "General (no subject)";
    private static final String ALL_SUBJECTS = "All subjects";
    private static final String ALL_CATEGORIES = "All categories";

    private final StudyManager manager;
    private final JComboBox<Object> uploadSubject = new JComboBox<>();
    private final JComboBox<String> uploadCategory = new JComboBox<>(
            StudyManager.DOCUMENT_CATEGORIES.toArray(new String[0]));
    private final JComboBox<Object> filterSubject = new JComboBox<>();
    private final JComboBox<String> filterCategory = new JComboBox<>();
    private final JTextField search = new JTextField();
    private final JLabel count = UIStyle.heading("My documents");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] {"File name", "Type", "Subject", "Category", "Size", "Uploaded"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final List<StudyDocument> shown = new ArrayList<>();
    private final DropZone dropZone = new DropZone();
    private boolean loading;

    public DocumentsPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();
        page.add(Pages.banner("hero_cards.jpg", "Your document locker",
                "Upload PDFs, notes, slides and assignments and keep them with your studies.", UIStyle.BLUE),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.add(buildUploadCard(), BorderLayout.NORTH);
        body.add(buildListCard(), BorderLayout.CENTER);
        page.add(body, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        // files can be dropped anywhere on the page
        TransferHandler drop = new FileDrop();
        setTransferHandler(drop);
        page.setTransferHandler(drop);
        body.setTransferHandler(drop);
        table.setTransferHandler(drop);

        loadSubjects();
        refreshTable();
    }

    // ---------- upload ----------

    private JPanel buildUploadCard() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(18, 0));
        card.add(dropZone, BorderLayout.CENTER);

        JPanel side = new JPanel(new GridLayout(2, 1, 0, 10));
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(300, 100));
        side.add(Pages.field("Subject", uploadSubject));
        side.add(Pages.field("Category", uploadCategory));
        JPanel right = new JPanel(new BorderLayout(0, 12));
        right.setOpaque(false);
        right.add(side, BorderLayout.CENTER);
        JButton browse = UIStyle.primaryButton("+ Upload files");
        browse.addActionListener(e -> browse());
        JPanel bw = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bw.setOpaque(false);
        bw.add(browse);
        right.add(bw, BorderLayout.SOUTH);
        right.setPreferredSize(new Dimension(300, 170));
        card.add(right, BorderLayout.EAST);
        return card;
    }

    private void browse() {
        JFileChooser ch = new JFileChooser();
        ch.setDialogTitle("Choose files to upload");
        ch.setMultiSelectionEnabled(true);
        ch.addChoosableFileFilter(new FileNameExtensionFilter(
                "Study files (PDF, Word, PowerPoint, Excel, text, images)", "pdf", "doc", "docx", "ppt", "pptx",
                "xls", "xlsx", "csv", "txt", "md", "rtf", "odt", "odp", "ods", "png", "jpg", "jpeg", "gif", "zip"));
        if (ch.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        upload(java.util.Arrays.asList(ch.getSelectedFiles()));
    }

    private void upload(List<File> files) {
        if (files == null || files.isEmpty()) return;
        String subjectId = selectedSubjectId(uploadSubject);
        String category = (String) uploadCategory.getSelectedItem();
        int ok = 0;
        String firstError = null;
        for (File f : files) {
            try {
                manager.addDocument(f.toPath(), subjectId, category);
                ok++;
            } catch (IllegalArgumentException | IOException ex) {
                if (firstError == null) firstError = ex.getMessage();
            }
        }
        if (ok > 0) {
            Pages.save(this, manager);
            refreshTable();
            ToastManager.success(this, ok == 1 ? "File uploaded" : ok + " files uploaded");
        }
        if (firstError != null) ToastManager.error(this, firstError);
    }

    // ---------- list ----------

    private JPanel buildListCard() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 12));

        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.add(count, BorderLayout.WEST);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        search.setColumns(10);
        search.putClientProperty("JTextField.placeholderText", "Search files...");
        filterCategory.addItem(ALL_CATEGORIES);
        for (String c : StudyManager.DOCUMENT_CATEGORIES) filterCategory.addItem(c);
        filters.add(search);
        filters.add(filterSubject);
        filters.add(filterCategory);
        head.add(filters, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        int[] widths = {300, 70, 170, 120, 80, 130};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) openSelected();
            }
        });
        card.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton open = UIStyle.primaryButton("Open");
        open.addActionListener(e -> openSelected());
        JButton copy = UIStyle.secondaryButton("Save a copy");
        copy.addActionListener(e -> saveCopy());
        JButton rename = UIStyle.secondaryButton("Rename");
        rename.addActionListener(e -> renameSelected());
        JButton del = UIStyle.dangerButton("Delete");
        del.addActionListener(e -> deleteSelected());
        buttons.add(open);
        buttons.add(copy);
        buttons.add(rename);
        buttons.add(del);
        card.add(buttons, BorderLayout.SOUTH);

        filterSubject.addActionListener(e -> { if (!loading) refreshTable(); });
        filterCategory.addActionListener(e -> { if (!loading) refreshTable(); });
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshTable(); }

            @Override public void removeUpdate(DocumentEvent e) { refreshTable(); }

            @Override public void changedUpdate(DocumentEvent e) { refreshTable(); }
        });
        return card;
    }

    private void loadSubjects() {
        loading = true;
        uploadSubject.removeAllItems();
        uploadSubject.addItem(GENERAL);
        filterSubject.removeAllItems();
        filterSubject.addItem(ALL_SUBJECTS);
        filterSubject.addItem(GENERAL);
        for (Subject s : manager.getCurrentStudent().getSubjects()) {
            uploadSubject.addItem(s);
            filterSubject.addItem(s);
        }
        loading = false;
    }

    private static String selectedSubjectId(JComboBox<Object> box) {
        Object o = box.getSelectedItem();
        return o instanceof Subject ? ((Subject) o).getSubjectId() : "";
    }

    private String subjectLabel(StudyDocument d) {
        if (d.getSubjectId().isEmpty()) return "General";
        Subject s = manager.getCurrentStudent().findSubject(d.getSubjectId());
        return s == null ? "General" : s.getSubjectName();
    }

    private void refreshTable() {
        shown.clear();
        model.setRowCount(0);
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        Object fs = filterSubject.getSelectedItem();
        String fc = (String) filterCategory.getSelectedItem();
        for (StudyDocument d : manager.getDocuments()) {
            if (!q.isEmpty() && !d.getDisplayName().toLowerCase(Locale.ROOT).contains(q)) continue;
            if (fs instanceof Subject && !((Subject) fs).getSubjectId().equals(d.getSubjectId())) continue;
            if (GENERAL.equals(fs) && !subjectLabel(d).equals("General")) continue;
            if (fc != null && !ALL_CATEGORIES.equals(fc) && !fc.equals(d.getCategory())) continue;
            shown.add(d);
        }
        shown.sort((a, b) -> b.getUploadedAt().compareTo(a.getUploadedAt()));
        for (StudyDocument d : shown) {
            Path p = manager.getDocumentPath(d);
            boolean missing = p == null || !java.nio.file.Files.exists(p);
            model.addRow(new Object[] {d.getDisplayName() + (missing ? "  (file missing)" : ""),
                    d.getExtension().isEmpty() ? "-" : d.getExtension().toUpperCase(Locale.ROOT),
                    subjectLabel(d), d.getCategory(), formatSize(d.getSizeBytes()), d.getUploadedAt()});
        }
        int total = manager.getDocuments().size();
        count.setText("My documents (" + total + ")");
        dropZone.repaint();
    }

    private StudyDocument selected() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= shown.size()) {
            ToastManager.error(this, "Select a file in the table first");
            return null;
        }
        return shown.get(r);
    }

    private void openSelected() {
        StudyDocument d = selected();
        if (d == null) return;
        Path p = manager.getDocumentPath(d);
        if (p == null || !java.nio.file.Files.exists(p)) {
            ToastManager.error(this, "The stored file is missing - delete this entry and upload it again");
            return;
        }
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            ToastManager.error(this, "Opening files is not supported here - use \"Save a copy\" instead");
            return;
        }
        File f = p.toFile();
        Thread t = new Thread(() -> {
            try {
                Desktop.getDesktop().open(f);
            } catch (IOException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> ToastManager.error(this,
                        "No program is installed to open this file type - use \"Save a copy\""));
            }
        }, "open-document");
        t.setDaemon(true);
        t.start();
    }

    private void saveCopy() {
        StudyDocument d = selected();
        if (d == null) return;
        JFileChooser ch = new JFileChooser();
        ch.setDialogTitle("Save a copy");
        ch.setSelectedFile(new File(d.getDisplayName()));
        if (ch.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            manager.exportDocument(d, ch.getSelectedFile().toPath());
            ToastManager.success(this, "Saved: " + ch.getSelectedFile().getName());
        } catch (IOException ex) {
            ToastManager.error(this, "Could not save the copy: " + ex.getMessage());
        }
    }

    private void renameSelected() {
        StudyDocument d = selected();
        if (d == null) return;
        Object in = Dialogs.input(this, "Rename file", "New file name:", d.getDisplayName());
        if (in == null) return;
        try {
            d.setDisplayName(in.toString());
            Pages.save(this, manager);
            refreshTable();
            ToastManager.success(this, "File renamed");
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void deleteSelected() {
        StudyDocument d = selected();
        if (d == null) return;
        boolean ok = Dialogs.confirm(this, "Delete document?", "\"" + d.getDisplayName()
                + "\" will be removed from your documents.", Dialogs.Kind.DANGER, "Delete", "Cancel");
        if (!ok) return;
        try {
            manager.removeDocument(d.getDocumentId());
            Pages.save(this, manager);
            refreshTable();
            ToastManager.info(this, "File deleted");
        } catch (IOException ex) {
            ToastManager.error(this, "Could not delete the file: " + ex.getMessage());
        }
    }

    static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.ROOT, "%.0f KB", bytes / 1024.0);
        return String.format(Locale.ROOT, "%.1f MB", bytes / 1024.0 / 1024.0);
    }

    // ---------- drag & drop ----------

    private final class FileDrop extends TransferHandler {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean canImport(TransferSupport s) {
            boolean ok = s.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
            if (ok) dropZone.setActive(true);
            return ok;
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean importData(TransferSupport s) {
            dropZone.setActive(false);
            if (!canImport(s)) return false;
            try {
                List<File> files = (List<File>) s.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                upload(files);
                return true;
            } catch (Exception ex) {
                ToastManager.error(DocumentsPanel.this, "Could not read the dropped files");
                return false;
            }
        }
    }

    /** Dashed drop area; clicking it opens the file chooser. */
    private final class DropZone extends JComponent {
        private static final long serialVersionUID = 1L;
        private boolean active, hover;
        private final Timer calm = new Timer(450, e -> setActive(false));

        DropZone() {
            calm.setRepeats(false);
            setPreferredSize(new Dimension(300, 140));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { browse(); }

                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }

                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        void setActive(boolean on) {
            if (on) calm.restart();
            if (active != on) {
                active = on;
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            boolean lit = active || hover;
            g.setColor(lit ? UIStyle.SELECTION : UIStyle.SURFACE_ALT);
            g.fill(new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 18, 18));
            g.setColor(lit ? UIStyle.BLUE : Fx.mix(UIStyle.BORDER, UIStyle.MUTED, 0.4f));
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[] {7f, 6f}, 0f));
            g.draw(new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 18, 18));
            Icons.draw(g, "Documents", w / 2f - 17, h / 2f - 50, 34, UIStyle.BLUE);
            g.setFont(Fx.font(Font.BOLD, 14));
            g.setColor(UIStyle.TEXT);
            String a = active ? "Drop to upload" : "Drag & drop files here";
            g.drawString(a, (w - g.getFontMetrics().stringWidth(a)) / 2, h / 2 + 12);
            g.setFont(Fx.font(Font.PLAIN, 12));
            g.setColor(UIStyle.MUTED);
            String b = "or click to browse";
            g.drawString(b, (w - g.getFontMetrics().stringWidth(b)) / 2, h / 2 + 32);
            g.setFont(Fx.font(Font.PLAIN, 11));
            String c = "PDF, Word, PowerPoint, Excel, text, images - max "
                    + StudyManager.MAX_DOCUMENT_BYTES / 1024 / 1024 + " MB each";
            while (c.length() > 8 && g.getFontMetrics().stringWidth(c) > w - 24) c = c.substring(0, c.length() - 1);
            g.drawString(c, (w - g.getFontMetrics().stringWidth(c)) / 2, h / 2 + 50);
            g.dispose();
        }
    }
}
