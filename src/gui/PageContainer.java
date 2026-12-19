package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/** Hosts one page at a time and animates between pages (fade / slide / zoom). */
public class PageContainer extends JPanel {
    private static final long serialVersionUID = 1L;

    public enum Effect { FADE, SLIDE_LEFT, SLIDE_RIGHT, SLIDE_UP, ZOOM }

    private JComponent current;
    private BufferedImage from, to;
    private float progress;
    private boolean animating;
    private Effect effect = Effect.FADE;
    private Timer timer;

    public PageContainer() {
        super(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
    }

    public JComponent getCurrent() { return current; }

    /** Replaces the visible page; animates when the container is already on screen. */
    public void show(JComponent next, Effect e) {
        if (next == current) return;
        if (timer != null) timer.stop();
        animating = false;
        boolean canAnimate = isShowing() && getWidth() > 0 && getHeight() > 0 && current != null;
        BufferedImage old = canAnimate ? Fx.snapshot(this) : null;
        if (current != null) remove(current);
        current = next;
        UIStyle.polish(next);
        add(next, BorderLayout.CENTER);
        revalidate();
        if (!canAnimate) {
            repaint();
            return;
        }
        validate();
        from = old;
        to = Fx.snapshot(this);
        effect = e;
        animating = true;
        progress = 0;
        timer = Fx.animate(340, p -> {
            progress = p;
            repaint();
        }, () -> {
            animating = false;
            from = null;
            to = null;
            revalidate();   // re-measure the live page so scroll bars match the final layout
            repaint();
        });
    }

    @Override
    public void paint(Graphics g0) {
        if (!animating || from == null || to == null) {
            super.paint(g0);
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        Fx.quality(g);
        int w = getWidth(), h = getHeight();
        g.setColor(UIStyle.BACKGROUND);
        g.fillRect(0, 0, w, h);
        float p = Fx.easeOut(progress);
        switch (effect) {
            case SLIDE_LEFT:
                Fx.composite(g, 1 - p);
                g.drawImage(from, (int) (-p * w * 0.12), 0, null);
                Fx.composite(g, p);
                g.drawImage(to, (int) ((1 - p) * w * 0.12), 0, null);
                break;
            case SLIDE_RIGHT:
                Fx.composite(g, 1 - p);
                g.drawImage(from, (int) (p * w * 0.12), 0, null);
                Fx.composite(g, p);
                g.drawImage(to, (int) (-(1 - p) * w * 0.12), 0, null);
                break;
            case SLIDE_UP:
                Fx.composite(g, 1 - p);
                g.drawImage(from, 0, (int) (-p * 24), null);
                Fx.composite(g, p);
                g.drawImage(to, 0, (int) ((1 - p) * 34), null);
                break;
            case ZOOM:
                Fx.composite(g, 1 - p);
                g.drawImage(from, 0, 0, null);
                Fx.composite(g, p);
                double s = 0.94 + 0.06 * p;
                g.translate(w * (1 - s) / 2, h * (1 - s) / 2);
                g.scale(s, s);
                g.drawImage(to, 0, 0, null);
                break;
            default:
                g.drawImage(from, 0, 0, null);
                Fx.composite(g, p);
                g.drawImage(to, 0, 0, null);
        }
        g.dispose();
    }

    /** Wraps a page so it scrolls vertically and stretches to the viewport when short. */
    public static JComponent scrollable(JComponent page) {
        for (java.awt.Component c : page.getComponents()) {
            if (c instanceof JScrollPane) return page;   // page already manages its own scrolling
        }
        capNestedScrollPanes(page);
        ScrollPage sp = new ScrollPage(page);
        JScrollPane scroll = new JScrollPane(sp);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getViewport().setBackground(UIStyle.BACKGROUND);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        UIStyle.slimScrollBars(scroll);
        JPanel holder = new JPanel(new BorderLayout());
        holder.add(scroll, BorderLayout.CENTER);
        return holder;
    }

    /** Nested list / table / chat scroll panes must not grow the page with their content, otherwise the
     *  outer page scrolls and the inner scroll bar (and the controls under it) get pushed out of sight. */
    private static void capNestedScrollPanes(java.awt.Component c) {
        if (c instanceof JScrollPane) {
            JScrollPane sp = (JScrollPane) c;
            if (!sp.isPreferredSizeSet()) {
                java.awt.Dimension d = sp.getPreferredSize();
                sp.setPreferredSize(new java.awt.Dimension(d.width, Math.max(NESTED_MIN, Math.min(d.height, NESTED_MAX))));
            }
            return;
        }
        if (c instanceof java.awt.Container) {
            for (java.awt.Component child : ((java.awt.Container) c).getComponents()) capNestedScrollPanes(child);
        }
    }

    private static final int NESTED_MIN = 160, NESTED_MAX = 260;

    /** Wraps a scroll-pane view so it always follows the viewport width (no clipped / hidden right edge,
     *  no stray horizontal bar on small windows) while still scrolling vertically when it is taller. */
    public static JComponent fitWidth(JComponent view) { return new ScrollPage(view); }

    private static class ScrollPage extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        ScrollPage(JComponent inner) {
            super(new BorderLayout());
            setBackground(UIStyle.BACKGROUND);
            add(inner, BorderLayout.CENTER);
        }

        @Override public java.awt.Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }

        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }

        @Override public boolean getScrollableTracksViewportWidth() { return true; }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getPreferredSize().height <= getParent().getHeight();
        }
    }
}
