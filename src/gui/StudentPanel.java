package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;

import model.Student;
import service.StudyManager;
import storage.ProfilePhotoStore;

/** Profile page: photo card with live stats, and the editable personal / academic / guardian information. */
public class StudentPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String[] GENDERS = {"Not specified", "Female", "Male", "Other"};
    private static File lastFolder;

    private final StudyManager manager;
    private final JTextField name = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField phone = new JTextField();
    private final JTextField dob = new JTextField();
    private final JComboBox<String> gender = new JComboBox<>(GENDERS);
    private final JTextField city = new JTextField();
    private final JTextField address = new JTextField();
    private final JTextField roll = new JTextField();
    private final JTextField institute = new JTextField();
    private final JTextField semester = new JTextField();
    private final JTextField program = new JTextField();
    private final JTextField guardianName = new JTextField();
    private final JTextField guardianPhone = new JTextField();
    private final JTextArea bio = new JTextArea(4, 20);
    private final JLabel bioCount = new JLabel("0 / " + Student.BIO_MAX);
    private boolean hoverPhoto;

    public StudentPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();
        ((BorderLayout) page.getLayout()).setHgap(18);

        Student s = manager.getCurrentStudent();
        final int avatarSize = 110, avatarY = 40;
        JComponent hero = new JComponent() {
            private static final long serialVersionUID = 1L;

            {
                setPreferredSize(new Dimension(340, 390));
                MouseAdapter mouse = new MouseAdapter() {
                    @Override
                    public void mouseMoved(MouseEvent e) {
                        boolean over = onAvatar(e);
                        if (over != hoverPhoto) {
                            hoverPhoto = over;
                            setCursor(Cursor.getPredefinedCursor(over ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                            repaint();
                        }
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        if (hoverPhoto) {
                            hoverPhoto = false;
                            setCursor(Cursor.getDefaultCursor());
                            repaint();
                        }
                    }

                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (onAvatar(e)) choosePhoto();
                    }
                };
                addMouseListener(mouse);
                addMouseMotionListener(mouse);
            }

            private boolean onAvatar(MouseEvent e) {
                int cx = getWidth() / 2, cy = avatarY + avatarSize / 2;
                double dx = e.getX() - cx, dy = e.getY() - cy;
                return dx * dx + dy * dy <= (avatarSize / 2.0) * (avatarSize / 2.0);
            }

            private String clip(Graphics2D g, String t, int max) {
                while (t.length() > 3 && g.getFontMetrics().stringWidth(t) > max) t = t.substring(0, t.length() - 2);
                return t;
            }

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Fx.quality(g);
                int w = getWidth(), h = getHeight();
                g.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h - 4, 20, 20));
                g.setPaint(new GradientPaint(0, 0, UIStyle.NAVY, w, h, UIStyle.PURPLE));
                g.fillRect(0, 0, w, h);
                g.setColor(new Color(255, 255, 255, 22));
                g.fillOval(w - 170, -70, 260, 260);
                g.fillOval(-90, h - 200, 280, 280);
                g.setColor(new Color(255, 255, 255, 28));
                g.drawLine(24, h - 96, w - 24, h - 96);

                int ax = w / 2 - avatarSize / 2;
                Avatar.paint(g, ax, avatarY, avatarSize, s.getName());
                if (hoverPhoto) {   // "change photo" hint over the picture
                    g.setClip(new Ellipse2D.Float(ax, avatarY, avatarSize, avatarSize));
                    g.setColor(new Color(0, 0, 0, 120));
                    g.fillRect(ax, avatarY, avatarSize, avatarSize);
                    g.setClip(null);
                    g.setColor(Color.WHITE);
                    g.setFont(Fx.font(Font.BOLD, 12));
                    String t = "Change photo";
                    g.drawString(t, w / 2 - g.getFontMetrics().stringWidth(t) / 2, avatarY + avatarSize / 2 + 4);
                }
                // small "+" badge on the avatar edge
                int bx = ax + avatarSize - 26, by = avatarY + avatarSize - 26;
                g.setClip(null);
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Float(bx, by, 28, 28));
                g.setColor(UIStyle.BLUE);
                g.fill(new Ellipse2D.Float(bx + 3, by + 3, 22, 22));
                g.setColor(Color.WHITE);
                g.setStroke(new java.awt.BasicStroke(2f));
                g.drawLine(bx + 14, by + 8, bx + 14, by + 20);
                g.drawLine(bx + 8, by + 14, bx + 20, by + 14);

                g.setColor(Color.WHITE);
                g.setFont(Fx.font(Font.BOLD, 20));
                String n = clip(g, s.getName(), w - 40);
                g.drawString(n, (w - g.getFontMetrics().stringWidth(n)) / 2, 202);
                g.setFont(Fx.font(Font.PLAIN, 13));
                g.setColor(new Color(220, 228, 255));
                String sub = s.getProgramName().isEmpty() ? "Student" : clip(g, s.getProgramName(), w - 40);
                g.drawString(sub, (w - g.getFontMetrics().stringWidth(sub)) / 2, 226);
                String id = "ID: " + s.getUserId() + (s.getSemester().isEmpty() ? "" : "  -  " + s.getSemester());
                g.setFont(Fx.font(Font.PLAIN, 12));
                id = clip(g, id, w - 40);
                g.drawString(id, (w - g.getFontMetrics().stringWidth(id)) / 2, 248);
                if (!s.getInstitute().isEmpty()) {
                    g.setColor(new Color(200, 210, 245));
                    String inst = clip(g, s.getInstitute(), w - 40);
                    g.drawString(inst, (w - g.getFontMetrics().stringWidth(inst)) / 2, 268);
                }
                g.setColor(Color.WHITE);
                int[] vals = {s.getSubjects().size(), manager.getAssessments().size(), manager.getGoals().size()};
                String[] labels = {"Subjects", "Results", "Goals"};
                for (int i = 0; i < 3; i++) {
                    int cx = w / 6 + i * w / 3;
                    g.setFont(Fx.font(Font.BOLD, 24));
                    String v = String.valueOf(vals[i]);
                    g.drawString(v, cx - g.getFontMetrics().stringWidth(v) / 2, h - 70);
                    g.setFont(Fx.font(Font.PLAIN, 11));
                    g.setColor(new Color(200, 210, 245));
                    g.drawString(labels[i], cx - g.getFontMetrics().stringWidth(labels[i]) / 2, h - 50);
                    g.setColor(Color.WHITE);
                }
                g.dispose();
            }
        };

        // left column: hero + photo buttons
        JPanel photoCard = UIStyle.card();
        photoCard.setLayout(new BoxLayout(photoCard, BoxLayout.Y_AXIS));
        JLabel photoTitle = UIStyle.heading("Profile picture");
        photoTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel photoHint = UIStyle.muted("JPG / PNG / GIF / BMP, cropped to a square.");
        photoHint.setFont(UIStyle.SMALL_FONT);
        photoHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel photoButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        photoButtons.setOpaque(false);
        photoButtons.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton upload = UIStyle.primaryButton("Upload Photo");
        upload.addActionListener(e -> choosePhoto());
        JButton remove = UIStyle.ghostButton("Remove");
        remove.addActionListener(e -> removePhoto());
        photoButtons.add(upload);
        photoButtons.add(Box.createHorizontalStrut(8));
        photoButtons.add(remove);
        photoCard.add(photoTitle);
        photoCard.add(Box.createVerticalStrut(4));
        photoCard.add(photoHint);
        photoCard.add(Box.createVerticalStrut(12));
        photoCard.add(photoButtons);
        JPanel photoWrap = new JPanel(new BorderLayout());
        photoWrap.setOpaque(false);
        photoWrap.add(photoCard, BorderLayout.NORTH);
        JPanel left = new JPanel(new BorderLayout(0, 14));
        left.setOpaque(false);
        left.add(hero, BorderLayout.NORTH);
        left.add(photoWrap, BorderLayout.CENTER);
        page.add(left, BorderLayout.WEST);

        // right column: the form
        JPanel form = UIStyle.card();
        form.setLayout(new BorderLayout(0, 14));
        form.add(UIStyle.heading("Personal information"), BorderLayout.NORTH);

        phone.putClientProperty("JTextField.placeholderText", "e.g. +92 300 1234567");
        dob.putClientProperty("JTextField.placeholderText", "e.g. 2004-05-21");
        guardianPhone.putClientProperty("JTextField.placeholderText", "e.g. +92 300 1234567");

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(section("Basic information", true));
        body.add(grid(Pages.field("Full name", name), Pages.field("Email address", email),
                Pages.field("Phone number", phone), Pages.field("Date of birth (YYYY-MM-DD)", dob),
                Pages.field("Gender", gender), Pages.field("City", city)));
        body.add(Box.createVerticalStrut(14));
        JPanel addressField = Pages.field("Home address", address);
        addressField.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(addressField);
        body.add(section("Academic information", false));
        body.add(grid(Pages.field("Roll / registration number", roll), Pages.field("University / institute", institute),
                Pages.field("Degree program", program), Pages.field("Semester", semester)));
        body.add(section("Guardian / emergency contact", false));
        body.add(grid(Pages.field("Guardian name", guardianName), Pages.field("Guardian phone", guardianPhone)));
        body.add(section("About me", false));
        body.add(bioField());

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(body, BorderLayout.NORTH);
        form.add(wrap, BorderLayout.CENTER);
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        south.setOpaque(false);
        JButton save = UIStyle.primaryButton("Save Profile");
        save.addActionListener(e -> save());
        south.add(save);
        form.add(south, BorderLayout.SOUTH);
        page.add(form, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        loadFromStudent(s);
    }

    // ---------- layout helpers ----------

    private JComponent section(String title, boolean first) {
        JLabel l = new JLabel(title);
        l.setFont(Fx.font(Font.BOLD, 13));
        l.setForeground(UIStyle.BLUE);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createCompoundBorder(new EmptyBorder(first ? 4 : 22, 0, 12, 0),
                BorderFactory.createMatteBorder(0, 0, 0, 0, UIStyle.BORDER)));
        return l;
    }

    private JPanel grid(JComponent... cells) {
        JPanel g = new JPanel(new GridLayout(0, 2, 16, 14));
        g.setOpaque(false);
        g.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (JComponent c : cells) g.add(c);
        if (cells.length % 2 == 1) {
            JPanel filler = new JPanel();
            filler.setOpaque(false);
            g.add(filler);
        }
        return g;
    }

    private JPanel bioField() {
        bio.setLineWrap(true);
        bio.setWrapStyleWord(true);
        bio.setFont(UIStyle.BODY_FONT);
        bio.setBackground(UIStyle.SURFACE);
        bio.setForeground(UIStyle.TEXT);
        bio.setCaretColor(UIStyle.TEXT);
        bio.setBorder(new UIStyle.RoundBorder(UIStyle.BORDER));
        bio.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) { bio.repaint(); }

            @Override
            public void focusLost(FocusEvent e) { bio.repaint(); }
        });
        bio.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { updateBioCount(); }

            @Override
            public void removeUpdate(DocumentEvent e) { updateBioCount(); }

            @Override
            public void changedUpdate(DocumentEvent e) { updateBioCount(); }
        });
        bioCount.setFont(UIStyle.SMALL_FONT);
        bioCount.setForeground(UIStyle.MUTED);
        bioCount.setAlignmentX(Component.RIGHT_ALIGNMENT);

        JLabel l = new JLabel("A few lines about yourself (interests, goals ...)");
        l.setFont(Fx.font(Font.BOLD, 12));
        l.setForeground(UIStyle.MUTED);
        l.setBorder(new EmptyBorder(0, 0, 6, 0));
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l, BorderLayout.NORTH);
        p.add(bio, BorderLayout.CENTER);
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        foot.setOpaque(false);
        foot.add(bioCount);
        p.add(foot, BorderLayout.SOUTH);
        return p;
    }

    private void updateBioCount() {
        int n = bio.getText().length();
        bioCount.setText(n + " / " + Student.BIO_MAX);
        bioCount.setForeground(n > Student.BIO_MAX ? UIStyle.RED : UIStyle.MUTED);
    }

    // ---------- data ----------

    private void loadFromStudent(Student s) {
        name.setText(s.getName());
        email.setText(s.getEmail());
        phone.setText(s.getPhone());
        dob.setText(s.getDateOfBirth());
        city.setText(s.getCity());
        address.setText(s.getAddress());
        roll.setText(s.getRollNumber());
        institute.setText(s.getInstitute());
        semester.setText(s.getSemester());
        program.setText(s.getProgramName());
        guardianName.setText(s.getGuardianName());
        guardianPhone.setText(s.getGuardianPhone());
        bio.setText(s.getBio());
        String gv = s.getGender();
        if (gv.isEmpty()) {
            gender.setSelectedIndex(0);
        } else {
            boolean found = false;
            for (int i = 0; i < gender.getItemCount(); i++) {
                if (gender.getItemAt(i).equalsIgnoreCase(gv)) {
                    gender.setSelectedIndex(i);
                    found = true;
                }
            }
            if (!found) {
                gender.addItem(gv);
                gender.setSelectedItem(gv);
            }
        }
        updateBioCount();
    }

    private void save() {
        try {
            Student cur = manager.getCurrentStudent();
            // everything is checked on a draft first, so a wrong value never leaves the profile half-saved
            Student draft = new Student(cur.getUserId(), name.getText(), email.getText(), semester.getText(),
                    program.getText());
            draft.setPhone(phone.getText());
            draft.setDateOfBirth(dob.getText());
            String g = (String) gender.getSelectedItem();
            draft.setGender(g == null || g.equals(GENDERS[0]) ? "" : g);
            draft.setCity(city.getText());
            draft.setAddress(address.getText());
            draft.setRollNumber(roll.getText());
            draft.setInstitute(institute.getText());
            draft.setGuardianName(guardianName.getText());
            draft.setGuardianPhone(guardianPhone.getText());
            draft.setBio(bio.getText());
            manager.updateProfile(draft);
            Pages.save(this, manager);
            ToastManager.success(this, "Profile saved");
            refreshWindow();
        } catch (IllegalArgumentException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    // ---------- profile picture ----------

    private void choosePhoto() {
        Path dir = manager.getDataDirectory();
        if (dir == null) {
            ToastManager.error(this, "Profile picture cannot be saved for this account.");
            return;
        }
        JFileChooser ch = new JFileChooser(lastFolder);
        ch.setDialogTitle("Choose a profile picture");
        ch.setAcceptAllFileFilterUsed(false);
        ch.addChoosableFileFilter(new FileNameExtensionFilter("Images (JPG, PNG, GIF, BMP)",
                "jpg", "jpeg", "png", "gif", "bmp"));
        if (ch.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = ch.getSelectedFile();
        lastFolder = f.getParentFile();
        try {
            BufferedImage img = ProfilePhotoStore.save(dir, f);
            Avatar.setPhoto(img);
            ToastManager.success(this, "Profile picture updated");
            refreshWindow();
        } catch (IOException ex) {
            ToastManager.error(this, ex.getMessage());
        }
    }

    private void removePhoto() {
        if (!Avatar.hasPhoto()) {
            ToastManager.info(this, "You have not added a profile picture yet");
            return;
        }
        try {
            if (manager.getDataDirectory() != null) ProfilePhotoStore.delete(manager.getDataDirectory());
            Avatar.setPhoto(null);
            ToastManager.info(this, "Profile picture removed");
            refreshWindow();
        } catch (IOException ex) {
            ToastManager.error(this, "Could not remove the picture: " + ex.getMessage());
        }
    }

    /** Repaints the whole window so the header and sidebar avatars follow the change. */
    private void refreshWindow() {
        repaint();
        java.awt.Window w = SwingUtilities.getWindowAncestor(this);
        if (w != null) w.repaint();
    }
}
