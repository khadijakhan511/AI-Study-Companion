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
import java.awt.geom.Ellipse2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.border.EmptyBorder;

/** Top bar: page title, today's date, notification bell with badge and the student's avatar. */
public class HeaderPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final int LOGO_SIZE = 42;

    private final JLabel titleLabel = new JLabel("Dashboard");
    private final JLabel subtitleLabel = new JLabel(" ");
    private String studentName = "Student";
    private List<String[]> notifications = new ArrayList<>();
    private Consumer<String> navigator;
    private final JComponent right;

    public HeaderPanel() {
        setLayout(new BorderLayout());
        setBackground(UIStyle.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIStyle.BORDER), new EmptyBorder(14, 30, 14, 26)));

        JPanel titlePanel = new JPanel();
        titlePanel.setOpaque(false);
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titleLabel.setFont(Fx.font(Font.BOLD, 24));
        titleLabel.setForeground(UIStyle.TEXT);
        subtitleLabel.setFont(UIStyle.BODY_FONT);
        subtitleLabel.setForeground(UIStyle.MUTED);
        titlePanel.add(titleLabel);
        titlePanel.add(Box.createVerticalStrut(4));
        titlePanel.add(subtitleLabel);
        add(titlePanel, BorderLayout.CENTER);

        // brand logo at the left of the title (smooth-scaled, vertically centred)
        JComponent logo = new JComponent() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Fx.drawLogo(g, 0, (getHeight() - LOGO_SIZE) / 2, LOGO_SIZE);
                g.dispose();
            }
        };
        logo.setPreferredSize(new Dimension(LOGO_SIZE + 16, LOGO_SIZE));
        add(logo, BorderLayout.WEST);

        right = new JComponent() {
            private static final long serialVersionUID = 1L;
            private boolean hoverBell;

            {
                setPreferredSize(new Dimension(330, 52));
                addMouseMotionListener(new MouseAdapter() {
                    @Override
                    public void mouseMoved(MouseEvent e) {
                        boolean h = bellHit(e.getX(), e.getY());
                        if (h != hoverBell) { hoverBell = h; repaint(); }
                        setCursor(java.awt.Cursor.getPredefinedCursor(h ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
                    }
                });
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (bellHit(e.getX(), e.getY())) showNotifications(e.getComponent());
                    }
                });
            }

            private boolean bellHit(int x, int y) { return x > 100 && x < 146 && y > 4 && y < 48; }

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Fx.quality(g);
                int w = getWidth();
                g.setColor(UIStyle.MUTED);
                g.setFont(Fx.font(Font.PLAIN, 12));
                String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"));
                g.drawString(date, 0, 31);
                // bell
                g.setColor(hoverBell ? UIStyle.SELECTION : UIStyle.BACKGROUND);
                g.fill(new Ellipse2D.Float(104, 6, 40, 40));
                Icons.draw(g, "bell", 113, 15, 22, UIStyle.TEXT);
                if (!notifications.isEmpty()) {
                    g.setColor(UIStyle.RED);
                    g.fill(new Ellipse2D.Float(128, 6, 17, 17));
                    g.setColor(Color.WHITE);
                    g.setFont(Fx.font(Font.BOLD, 10));
                    String n = String.valueOf(Math.min(9, notifications.size()));
                    g.drawString(n, 136.5f - g.getFontMetrics().stringWidth(n) / 2f, 18.5f);
                }
                // avatar + name
                Avatar.paint(g, 160, 6, 40, studentName);
                g.setColor(UIStyle.TEXT);
                g.setFont(Fx.font(Font.BOLD, 13));
                g.drawString(clip(g, studentName, w - 212), 210, 24);
                g.setColor(UIStyle.MUTED);
                g.setFont(Fx.font(Font.PLAIN, 11));
                g.drawString("Student", 210, 40);
                g.dispose();
            }

            private String clip(Graphics2D g, String s, int max) {
                while (s.length() > 3 && g.getFontMetrics().stringWidth(s) > max) s = s.substring(0, s.length() - 2);
                return s;
            }
        };
        add(right, BorderLayout.EAST);
    }

    private void showNotifications(java.awt.Component anchor) {
        JPopupMenu menu = new JPopupMenu();
        menu.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        menu.setBackground(UIStyle.SURFACE);
        JLabel head = new JLabel("  Notifications");
        head.setFont(Fx.font(Font.BOLD, 13));
        head.setBorder(new EmptyBorder(10, 8, 8, 40));
        head.setForeground(UIStyle.TEXT);
        menu.add(head);
        if (notifications.isEmpty()) {
            JMenuItem none = new JMenuItem("You are all caught up!");
            none.setEnabled(false);
            menu.add(none);
        }
        for (String[] n : notifications) {
            JMenuItem item = new JMenuItem(n[0]);
            item.setFont(UIStyle.BODY_FONT);
            item.setBackground(UIStyle.SURFACE);
            item.setForeground(UIStyle.TEXT);
            item.setOpaque(true);
            item.setBorder(new EmptyBorder(8, 14, 8, 14));
            item.addActionListener(e -> {
                if (navigator != null) navigator.accept(n[1]);
            });
            menu.add(item);
        }
        // open under the bell, right-aligned with the header so the menu always stays inside the window
        Dimension pref = menu.getPreferredSize();
        int x = Math.max(-anchor.getX(), 146 - pref.width);
        menu.show(anchor, x, anchor.getHeight() + 2);
    }

    public void setNavigator(Consumer<String> navigator) { this.navigator = navigator; }

    /** Each entry: {message, pageToOpen}. */
    public void setNotifications(List<String[]> list) {
        this.notifications = list == null ? new ArrayList<>() : list;
        right.repaint();
    }

    public void setPage(String title, String subtitle) {
        titleLabel.setText(title);
        subtitleLabel.setText(subtitle);
    }

    public void setStudentName(String name) {
        studentName = name == null || name.trim().isEmpty() ? "Student" : name;
        right.repaint();
    }
}
