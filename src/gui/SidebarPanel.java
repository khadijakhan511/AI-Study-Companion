package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

/** Dark navigation rail with vector icons, hover glow, animated active indicator and user card. */
public class SidebarPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final Map<String, NavItem> items = new LinkedHashMap<>();
    private final Consumer<String> navigationAction;
    private String activePage = "Dashboard";
    private UserCard userCard;

    public SidebarPanel(Consumer<String> navigationAction, Runnable onLogout) {
        this.navigationAction = navigationAction;
        setLayout(new BorderLayout());
        setBackground(UIStyle.NAVY);
        setPreferredSize(new Dimension(250, 0));
        add(createBrand(), BorderLayout.NORTH);
        JScrollPane navScroll = new JScrollPane(createNavigation(), JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        navScroll.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        navScroll.setViewportBorder(javax.swing.BorderFactory.createEmptyBorder());
        navScroll.putClientProperty("Nimbus.Overridden", Boolean.TRUE);
        navScroll.setOpaque(false);
        navScroll.getViewport().setOpaque(false);
        navScroll.getVerticalScrollBar().setUnitIncrement(18);
        navScroll.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        navScroll.getVerticalScrollBar().setOpaque(false);
        navScroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        add(navScroll, BorderLayout.CENTER);
        userCard = new UserCard(onLogout);
        add(userCard, BorderLayout.SOUTH);
    }

    public void setUser(String name, String subtitle) { userCard.set(name, subtitle); }

    public void setBadge(String page, int count) {
        NavItem n = items.get(page);
        if (n != null) {
            n.badge = count;
            n.repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setPaint(new GradientPaint(0, 0, UIStyle.SIDEBAR_TOP, 0, getHeight(), UIStyle.SIDEBAR_BOTTOM));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    private JPanel createBrand() {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(22, 20, 16, 16));

        JComponent logo = new JComponent() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Fx.drawLogo(g, 0, 0, 44);
                g.dispose();
            }
        };
        logo.setPreferredSize(new Dimension(44, 44));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Study Companion");
        title.setFont(Fx.font(Font.BOLD, 16));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("ACADEMIC WORKSPACE");
        sub.setFont(Fx.font(Font.BOLD, 9));
        sub.setForeground(new Color(150, 165, 205));
        text.add(Box.createVerticalStrut(4));
        text.add(title);
        text.add(Box.createVerticalStrut(4));
        text.add(sub);
        panel.add(logo, BorderLayout.WEST);
        panel.add(text, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createNavigation() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(0, 12, 10, 12));
        panel.add(section("WORKSPACE", 6));
        for (String p : new String[] {"Dashboard", "Performance Analytics", "Assessments", "Study Planner",
                "Deadlines", "Recommendations", "Subjects & Topics"}) {
            addNavItem(panel, p);
        }
        panel.add(section("PERSONAL", 18));
        for (String p : new String[] {"Goals & Flashcards", "Self Quiz", "Documents", "AI Tutor", "Focus Timer",
                "Student Profile", "Settings"}) {
            addNavItem(panel, p);
        }
        return panel;
    }

    private JLabel section(String text, int top) {
        JLabel l = new JLabel(text);
        l.setFont(Fx.font(Font.BOLD, 10));
        l.setForeground(new Color(128, 143, 184));
        l.setBorder(new EmptyBorder(top, 12, 8, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void addNavItem(JPanel parent, String page) {
        NavItem item = new NavItem(page);
        items.put(page, item);
        parent.add(item);
        parent.add(javax.swing.Box.createVerticalStrut(2));
    }

    public void setActivePage(String page) {
        activePage = page;
        for (Map.Entry<String, NavItem> e : items.entrySet()) e.getValue().setActive(e.getKey().equals(page));
    }

    private class NavItem extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String page;
        private float hover = 0f, active = 0f;
        int badge = 0;
        private javax.swing.Timer hoverTimer;

        NavItem(String page) {
            this.page = page;
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            setPreferredSize(new Dimension(220, 36)); setMinimumSize(new Dimension(100, 36));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { animateHover(1f); }

                @Override public void mouseExited(MouseEvent e) { animateHover(0f); }

                @Override public void mouseClicked(MouseEvent e) { navigationAction.accept(page); }
            });
            active = page.equals(activePage) ? 1f : 0f;
        }

        private void animateHover(float target) {
            if (hoverTimer != null) hoverTimer.stop();
            final float from = hover;
            hoverTimer = Fx.animate(160, p -> { hover = from + (target - from) * p; repaint(); }, null);
        }

        void setActive(boolean on) {
            final float from = active, to = on ? 1f : 0f;
            if (from == to) return;
            Fx.animate(260, p -> { active = from + (to - from) * p; repaint(); }, null);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            g.setColor(Fx.alpha(Color.WHITE, (int) (hover * 14)));
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, 12, 12));
            if (active > 0) {
                g.setPaint(new GradientPaint(0, 0, Fx.alpha(UIStyle.BLUE, (int) (active * 110)),
                        w, 0, Fx.alpha(UIStyle.PURPLE, (int) (active * 70))));
                g.fill(new RoundRectangle2D.Float(0, 0, w, h, 12, 12));
                g.setColor(Fx.alpha(Color.WHITE, (int) (active * 255)));
                g.fill(new RoundRectangle2D.Float(0, h * 0.22f, 4, h * 0.56f * active, 4, 4));
            }
            Color fg = Fx.mix(new Color(176, 189, 222), Color.WHITE, Math.max(hover * 0.6f, active));
            Icons.draw(g, page, 16 + hover * 2, (h - 20) / 2f, 20, fg);
            g.setFont(Fx.font(active > 0.5f ? Font.BOLD : Font.PLAIN, 13));
            g.setColor(fg);
            g.drawString(page, 48 + hover * 2, h / 2 + 5);
            if (badge > 0) {
                String s = badge > 99 ? "99+" : String.valueOf(badge);
                g.setFont(Fx.font(Font.BOLD, 10));
                int bw = Math.max(20, g.getFontMetrics().stringWidth(s) + 12);
                g.setColor(UIStyle.ORANGE);
                g.fill(new RoundRectangle2D.Float(w - bw - 12, h / 2f - 9, bw, 18, 18, 18));
                g.setColor(Color.WHITE);
                g.drawString(s, w - bw - 12 + (bw - g.getFontMetrics().stringWidth(s)) / 2f, h / 2f + 4);
            }
            g.dispose();
        }
    }

    /** Avatar + name + logout at the bottom of the rail. */
    private static class UserCard extends JComponent {
        private static final long serialVersionUID = 1L;
        private String name = "Student", sub = "";
        private boolean hoverLogout;
        private final Runnable onLogout;

        UserCard(Runnable onLogout) {
            this.onLogout = onLogout;
            setPreferredSize(new Dimension(250, 76));
            addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    boolean h = e.getX() > getWidth() - 54;
                    if (h != hoverLogout) { hoverLogout = h; repaint(); }
                    setCursor(java.awt.Cursor.getPredefinedCursor(h ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getX() > getWidth() - 54 && UserCard.this.onLogout != null) UserCard.this.onLogout.run();
                }

                @Override
                public void mouseExited(MouseEvent e) { hoverLogout = false; repaint(); }
            });
        }

        void set(String name, String sub) {
            this.name = name;
            this.sub = sub == null ? "" : sub;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth();
            g.setColor(new Color(255, 255, 255, 22));
            g.drawLine(16, 0, w - 16, 0);
            Avatar.paint(g, 18, 20, 44, name);
            g.setColor(Color.WHITE);
            g.setFont(Fx.font(Font.BOLD, 13));
            g.drawString(clip(g, name, w - 140), 72, 38);
            g.setColor(new Color(150, 165, 205));
            g.setFont(Fx.font(Font.PLAIN, 11));
            g.drawString(clip(g, sub, w - 140), 72, 56);
            Icons.draw(g, "logout", w - 40, 31, 22, hoverLogout ? Color.WHITE : new Color(150, 165, 205));
            g.dispose();
        }

        private String clip(Graphics2D g, String s, int max) {
            while (s.length() > 3 && g.getFontMetrics().stringWidth(s) > max) s = s.substring(0, s.length() - 2);
            return s;
        }
    }
}
