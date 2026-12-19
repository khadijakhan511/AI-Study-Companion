package gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JPanel;

/** White card with rounded corners, a hairline border and a soft bottom shadow. */
public class RoundedPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final int arc;

    public RoundedPanel(int arc) {
        this.arc = arc;
        setOpaque(false);
        setBackground(UIStyle.SURFACE);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Fx.quality(g);
        int w = getWidth(), h = getHeight();
        for (int i = 4; i >= 1; i--) {
            g.setColor(UIStyle.DARK ? new Color(0, 0, 0, 18) : new Color(30, 45, 90, 7));
            g.fill(new RoundRectangle2D.Float(i - 1, i + 1, w - 2 * i + 2, h - i - 1, arc + i, arc + i));
        }
        g.setColor(getBackground());
        g.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 4, arc, arc));
        g.setColor(UIStyle.BORDER);
        g.draw(new RoundRectangle2D.Float(0, 0, w - 1.5f, h - 4.5f, arc, arc));
        g.dispose();
        super.paintComponent(g0);
    }
}
