package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

import service.StudyManager;

/** "Generate report" window: preview of the report plus export to PDF, CSV (Excel) or plain text. */
public final class ReportDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static File lastFolder;

    private final StudyManager manager;
    private final JLabel status = new JLabel(" ");
    private final JButton openButton = UIStyle.secondaryButton("Open file");
    private File lastFile;

    private ReportDialog(java.awt.Window owner, StudyManager manager) {
        super(owner, "Performance report", ModalityType.APPLICATION_MODAL);
        this.manager = manager;
        Fx.applyWindowIcon(this);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(UIStyle.BACKGROUND);
        root.setBorder(new EmptyBorder(20, 22, 18, 22));

        // title row with the logo
        JPanel head = new JPanel(new BorderLayout(14, 0));
        head.setOpaque(false);
        JComponent logo = new JComponent() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Fx.drawLogo(g, 0, 0, 40);
                g.dispose();
            }
        };
        logo.setPreferredSize(new Dimension(40, 40));
        JPanel titles = new JPanel(new BorderLayout(0, 2));
        titles.setOpaque(false);
        JLabel title = new JLabel("Performance report");
        title.setFont(Fx.font(Font.BOLD, 20));
        title.setForeground(UIStyle.TEXT);
        titles.add(title, BorderLayout.NORTH);
        titles.add(UIStyle.muted("Review the report, then export it as PDF, CSV (Excel) or plain text."), BorderLayout.CENTER);
        head.add(logo, BorderLayout.WEST);
        head.add(titles, BorderLayout.CENTER);
        root.add(head, BorderLayout.NORTH);

        // preview
        JTextArea preview = new JTextArea(manager.generateReport());
        preview.setEditable(false);
        preview.setLineWrap(true);
        preview.setWrapStyleWord(true);
        preview.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        preview.setForeground(UIStyle.TEXT);
        preview.setBackground(UIStyle.SURFACE);
        preview.setBorder(new EmptyBorder(12, 14, 12, 14));
        UIStyle.freezeCaret(preview);
        preview.setCaretPosition(0);
        JScrollPane sp = new JScrollPane(preview);
        sp.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        sp.getViewport().setBackground(UIStyle.SURFACE);
        sp.setPreferredSize(new Dimension(640, 330));
        root.add(sp, BorderLayout.CENTER);

        // actions
        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        status.setFont(UIStyle.BODY_FONT);
        status.setForeground(UIStyle.MUTED);
        status.setVisible(false);
        south.add(status, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton pdf = UIStyle.primaryButton("Export PDF");
        pdf.addActionListener(e -> export("pdf", "PDF document", () -> {
            return (Path p) -> manager.exportReportPdf(p, Fx.scaledImage("logo.png", 128));
        }));
        JButton csv = UIStyle.secondaryButton("Export CSV");
        csv.addActionListener(e -> export("csv", "CSV spreadsheet", () -> (Path p) -> manager.exportReportCsv(p)));
        JButton txt = UIStyle.secondaryButton("Export Text");
        txt.addActionListener(e -> export("txt", "Text file", () -> (Path p) -> manager.saveReport(preview.getText(), p)));
        JButton close = UIStyle.ghostButton("Close");
        close.addActionListener(e -> dispose());
        openButton.setVisible(false);
        openButton.addActionListener(e -> openLast());
        buttons.add(openButton);
        buttons.add(pdf);
        buttons.add(csv);
        buttons.add(txt);
        buttons.add(close);
        south.add(buttons, BorderLayout.SOUTH);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        UIStyle.polish(root);
        pack();
        setMinimumSize(new Dimension(620, 480));
        setLocationRelativeTo(owner);
    }

    /** Opens the dialog. Does nothing (shows a toast) when there is no assessment data yet. */
    public static void open(Component anchor, StudyManager manager) {
        if (!manager.hasAssessments()) {
            ToastManager.error(anchor, "Add some assessments first - there is nothing to report yet");
            return;
        }
        java.awt.Window owner = SwingUtilities.getWindowAncestor(anchor);
        new ReportDialog(owner, manager).setVisible(true);
    }

    private interface Writer { void write(Path file) throws IOException; }

    private void export(String ext, String label, Supplier<Writer> writer) {
        JFileChooser ch = new JFileChooser(lastFolder);
        ch.setDialogTitle("Export report");
        ch.setFileFilter(new FileNameExtensionFilter(label + " (*." + ext + ")", ext));
        String who = manager.getCurrentStudent().getName().trim().replaceAll("[^A-Za-z0-9]+", "_");
        ch.setSelectedFile(new File("study_report_" + (who.isEmpty() ? "student" : who) + "_" + LocalDate.now() + "." + ext));
        if (ch.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = ch.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith("." + ext)) f = new File(f.getParentFile(), f.getName() + "." + ext);
        if (f.exists() && !Dialogs.confirm(this, "Replace file?", "\"" + f.getName() + "\" already exists. Do you want to replace it?",
                Dialogs.Kind.WARNING, "Replace", "Cancel")) return;
        try {
            writer.get().write(f.toPath());
            lastFolder = f.getParentFile();
            lastFile = f;
            status.setForeground(UIStyle.GREEN);
            status.setText("Saved: " + f.getAbsolutePath());
            status.setVisible(true);
            openButton.setVisible(true);
            UIStyle.polish(openButton);
            revalidate();
        } catch (IOException | RuntimeException ex) {
            status.setForeground(UIStyle.RED);
            status.setText("Could not save the report: " + ex.getMessage());
            status.setVisible(true);
        }
    }

    private void openLast() {
        if (lastFile == null) return;
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(lastFile);
            } else {
                status.setText("Saved: " + lastFile.getAbsolutePath() + "  (open it from your file manager)");
            }
        } catch (IOException | RuntimeException ex) {
            status.setForeground(UIStyle.RED);
            status.setText("No program found to open this file - open it from your file manager.");
        }
    }
}
