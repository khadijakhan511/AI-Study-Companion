package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import service.StudyManager;

/** Shared building blocks for the page panels. */
final class Pages {
    static Color[] ACCENTS = buildAccents();

    private static Color[] buildAccents() {
        return new Color[] {UIStyle.BLUE, UIStyle.PURPLE, UIStyle.GREEN, UIStyle.ORANGE,
                new Color(20, 160, 190), UIStyle.RED};
    }

    /** Called by Theme.apply so the accent palette follows the active theme. */
    static void refreshAccents() { ACCENTS = buildAccents(); }

    private Pages() { }

    static JPanel root() {
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setBackground(UIStyle.BACKGROUND);
        p.setBorder(new EmptyBorder(24, 30, 28, 30));
        return p;
    }

    /** Silent autosave; shows a toast only on failure. */
    static void save(Component c, StudyManager m) {
        try {
            m.saveAll();
        } catch (IOException e) {
            ToastManager.error(c, "Could not save: " + e.getMessage());
        }
    }

    static JPanel field(String label, JComponent input) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(label);
        l.setFont(Fx.font(Font.BOLD, 12));
        l.setForeground(UIStyle.MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(0, 0, 6, 0));
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        p.add(l);
        p.add(input);
        return p;
    }

    static JComponent emptyState(String title, String message) {
        return new JComponent() {
            private static final long serialVersionUID = 1L;

            {
                setPreferredSize(new Dimension(300, 250));
            }

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Fx.quality(g);
                int w = getWidth(), h = getHeight();
                BufferedImage img = Fx.image("empty.png");
                int ih = Math.min(150, h - 90);
                if (img != null) {
                    int iw = img.getWidth() * ih / img.getHeight();
                    g.drawImage(img, (w - iw) / 2, 8, iw, ih, null);
                }
                g.setColor(UIStyle.TEXT);
                g.setFont(Fx.font(Font.BOLD, 15));
                g.drawString(title, (w - g.getFontMetrics().stringWidth(title)) / 2, ih + 34);
                g.setColor(UIStyle.MUTED);
                g.setFont(Fx.font(Font.PLAIN, 12));
                g.drawString(message, (w - g.getFontMetrics().stringWidth(message)) / 2, ih + 56);
                g.dispose();
            }
        };
    }

    /** Hero banner using one of the generated images. */
    static ImageCarousel banner(String image, String title, String subtitle, Color tint) {
        ImageCarousel c = new ImageCarousel(20);
        c.addSlide(new ImageCarousel.Slide(image, title, subtitle, tint));
        c.setPreferredSize(new Dimension(900, 150));
        c.setMinimumSize(new Dimension(300, 150));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        return c;
    }
}
