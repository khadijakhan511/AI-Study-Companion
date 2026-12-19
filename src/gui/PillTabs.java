package gui;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.IntConsumer;

import javax.swing.JComponent;

/** Row of pill-shaped tab buttons (used by Settings and the Self Quiz page). */
public class PillTabs extends JComponent {
    private static final long serialVersionUID = 1L;

    private final String[] labels;
    private final IntConsumer onSelect;
    private int selected = 0, hover = -1;
    private final int[] xs, ws;

    public PillTabs(String[] labels, IntConsumer onSelect) {
        this.labels = labels;
        this.onSelect = onSelect;
        this.xs = new int[labels.length];
        this.ws = new int[labels.length];
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        java.awt.FontMetrics fm = getFontMetrics(Fx.font(Font.BOLD, 13));
        int total = 0;
        for (String l : labels) total += fm.stringWidth(l) + 50;
        setPreferredSize(new Dimension(total, 42));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int h = indexAt(e.getX());
                if (h != hover) {
                    hover = h;
                    repaint();
                }
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int i = indexAt(e.getX());
                if (i >= 0) select(i, true);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = -1;
                repaint();
            }
        });
    }

    private int indexAt(int x) {
        for (int i = 0; i < labels.length; i++) if (x >= xs[i] && x < xs[i] + ws[i]) return i;
        return -1;
    }

    public int getSelectedIndex() { return selected; }

    public void select(int i, boolean notify) {
        if (i < 0 || i >= labels.length) return;
        selected = i;
        repaint();
        if (notify && onSelect != null) onSelect.accept(i);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Fx.quality(g);
        g.setFont(Fx.font(Font.BOLD, 13));
        FontMetrics fm = g.getFontMetrics();
        int x = 0, h = getHeight() - 6;
        for (int i = 0; i < labels.length; i++) {
            int w = fm.stringWidth(labels[i]) + 40;
            xs[i] = x;
            ws[i] = w;
            boolean on = i == selected;
            if (on) {
                g.setPaint(new java.awt.GradientPaint(x, 0, UIStyle.BLUE, x + w, 0, UIStyle.PURPLE));
                g.fill(new RoundRectangle2D.Float(x, 0, w, h, h, h));
            } else {
                g.setColor(i == hover ? UIStyle.SELECTION : UIStyle.SURFACE);
                g.fill(new RoundRectangle2D.Float(x, 0, w, h, h, h));
                g.setColor(UIStyle.BORDER);
                g.draw(new RoundRectangle2D.Float(x + 0.5f, 0.5f, w - 1, h - 1, h, h));
            }
            g.setColor(on ? java.awt.Color.WHITE : (i == hover ? UIStyle.BLUE : UIStyle.TEXT));
            g.drawString(labels[i], x + 20, (h - fm.getHeight()) / 2 + fm.getAscent());
            x += w + 10;
        }
        g.dispose();
    }
}
