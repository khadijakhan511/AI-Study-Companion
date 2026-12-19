package gui;

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * Image slideshow with three transition effects (cross-fade, parallax slide, zoom-fade),
 * a Ken-Burns slow zoom, typewriter headline, dots and hover arrows.
 */
public class ImageCarousel extends JPanel {
    private static final long serialVersionUID = 1L;

    /** One slide. */
    public static final class Slide {
        final String image, title, subtitle;
        final Color tint;

        public Slide(String image, String title, String subtitle, Color tint) {
            this.image = image;
            this.title = title;
            this.subtitle = subtitle;
            this.tint = tint;
        }
    }

    private final List<Slide> slides = new ArrayList<>();
    private int index = 0, previous = -1, effect = 0;
    private float transition = 1f;       // 0..1 progress of current transition
    private float kenBurns = 0f;         // 0..1 slow zoom of the visible slide
    private long slideStart = System.currentTimeMillis();
    private boolean hover;
    private Timer auto, frame, trans;
    private final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
    private final int arc;

    public ImageCarousel(int arc) {
        this.arc = arc;
        setLayout(new BorderLayout());
        setOpaque(false);
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(0, 34, 46, 0));
        add(actions, BorderLayout.SOUTH);

        auto = new Timer(5200, e -> next());
        frame = new Timer(33, e -> {
            kenBurns = Math.min(1f, (System.currentTimeMillis() - slideStart) / 7000f);
            repaint();
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; auto.stop(); repaint(); }

            @Override public void mouseExited(MouseEvent e) { hover = false; if (isShowing()) auto.restart(); repaint(); }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getX() < 56) prev();
                else if (e.getX() > getWidth() - 56) next();
                else {
                    int n = slides.size();
                    int startX = 34;
                    for (int i = 0; i < n; i++) {
                        if (Math.abs(e.getX() - (startX + i * 22 + 5)) < 10 && Math.abs(e.getY() - (getHeight() - 24)) < 10) {
                            goTo(i);
                        }
                    }
                }
            }
        });
        addHierarchyListener(e -> {
            if (isShowing()) { auto.start(); frame.start(); } else { auto.stop(); frame.stop(); }
        });
    }

    public ImageCarousel addSlide(Slide s) { slides.add(s); return this; }

    public void addAction(JComponent c) { actions.add(c); }

    @Override
    public Dimension getPreferredSize() {
        return isPreferredSizeSet() ? super.getPreferredSize() : new Dimension(900, 230);
    }

    public void next() { goTo((index + 1) % Math.max(1, slides.size())); }

    public void prev() { goTo((index - 1 + slides.size()) % Math.max(1, slides.size())); }

    public void goTo(int i) {
        if (i == index || slides.isEmpty()) return;
        if (trans != null) trans.stop();
        previous = index;
        index = i;
        effect = (effect + 1) % 3;
        slideStart = System.currentTimeMillis();
        kenBurns = 0;
        transition = 0;
        trans = Fx.animate(900, p -> transition = p, () -> { previous = -1; transition = 1; });
        if (auto.isRunning()) auto.restart();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        if (slides.isEmpty()) return;
        Graphics2D g = (Graphics2D) g0.create();
        Fx.quality(g);
        int w = getWidth(), h = getHeight();
        g.setClip(new RoundRectangle2D.Float(0, 0, w, h, arc, arc));

        if (previous >= 0 && transition < 1f) {
            paintSlide(g, previous, w, h, 1f, 0, 1.0 + 0.06);
            float p = transition;
            switch (effect) {
                case 0:   // cross-fade
                    paintSlide(g, index, w, h, p, 0, 1.0 + 0.06 * kenBurns);
                    break;
                case 1:   // slide in from the right with parallax
                    paintSlide(g, index, w, h, 1f, (int) ((1 - p) * w), 1.0);
                    break;
                default:  // zoom + fade
                    paintSlide(g, index, w, h, p, 0, 1.25 - 0.25 * p);
            }
        } else {
            paintSlide(g, index, w, h, 1f, 0, 1.0 + 0.06 * kenBurns);
        }
        paintOverlay(g, w, h);
        g.dispose();
    }

    private void paintSlide(Graphics2D g, int i, int w, int h, float alpha, int dx, double zoom) {
        Slide s = slides.get(i);
        Graphics2D gg = (Graphics2D) g.create();
        gg.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, alpha))));
        gg.translate(dx, 0);
        gg.setClip(dx, 0, w, h);
        BufferedImage img = Fx.image(s.image);
        if (img != null) {
            Fx.drawCover(gg, img, 0, 0, w, h, zoom);
        } else {
            gg.setPaint(new GradientPaint(0, 0, s.tint, w, h, s.tint.darker()));
            gg.fillRect(0, 0, w, h);
        }
        gg.dispose();
    }

    private void paintOverlay(Graphics2D g, int w, int h) {
        g.setPaint(new GradientPaint(0, 0, new Color(10, 16, 48, 150), w * 0.55f, 0, new Color(10, 16, 48, 0)));
        g.fillRect(0, 0, w, h);
        Slide s = slides.get(index);
        long age = System.currentTimeMillis() - slideStart;
        int chars = (int) Math.min(s.title.length(), age / 28);         // typewriter
        float subA = Math.max(0f, Math.min(1f, (age - 420) / 500f));    // subtitle fade-in

        g.setFont(Fx.font(Font.BOLD, 26));
        g.setColor(Color.WHITE);
        FontMetrics fm = g.getFontMetrics();
        int ty = h / 2 - 22;
        g.drawString(s.title.substring(0, chars) + (chars < s.title.length() && (age / 250) % 2 == 0 ? "|" : ""), 34, ty);

        g.setFont(Fx.font(Font.PLAIN, 14));
        g.setColor(Fx.alpha(new Color(226, 232, 255), (int) (230 * subA)));
        g.drawString(s.subtitle, 34, ty + 30 - (int) ((1 - subA) * -8));

        // dots
        for (int i = 0; i < slides.size() && slides.size() > 1; i++) {
            boolean on = i == index;
            g.setColor(on ? Color.WHITE : new Color(255, 255, 255, 110));
            if (on) g.fill(new RoundRectangle2D.Float(34 + i * 22, h - 29, 16, 8, 8, 8));
            else g.fill(new Ellipse2D.Float(34 + i * 22 + 4, h - 29, 8, 8));
        }
        // arrows on hover
        if (hover && slides.size() > 1) {
            drawArrow(g, 24, h / 2, true);
            drawArrow(g, w - 24, h / 2, false);
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private void drawArrow(Graphics2D g, int cx, int cy, boolean left) {
        g.setColor(new Color(255, 255, 255, 70));
        g.fill(new Ellipse2D.Float(cx - 16, cy - 16, 32, 32));
        g.setColor(Color.WHITE);
        g.setStroke(new java.awt.BasicStroke(2.4f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        int d = left ? 1 : -1;
        g.drawPolyline(new int[] {cx + 3 * d, cx - 3 * d, cx + 3 * d}, new int[] {cy - 7, cy, cy + 7}, 3);
    }
}
