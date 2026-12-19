package gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * Slim rounded scroll bar (no arrow buttons, transparent track) that matches the app theme.
 * Used instead of the bulky default bars of Nimbus / Metal so a scroll bar never eats page space
 * or looks cut off; FlatLaf already draws its own slim bars and is left alone.
 */
final class SlimScrollBarUI extends BasicScrollBarUI {
    static final int THICKNESS = 12;
    private static Color idle() { return UIStyle.DARK ? new Color(78, 90, 118) : new Color(196, 204, 221); }

    private static Color hoverColor() { return UIStyle.DARK ? new Color(112, 126, 160) : new Color(150, 163, 192); }

    private boolean hover;
    private MouseAdapter hoverWatcher;

    @Override
    protected void installListeners() {
        super.installListeners();
        hoverWatcher = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { setHover(true); }

            @Override public void mouseExited(MouseEvent e) { setHover(false); }
        };
        scrollbar.addMouseListener(hoverWatcher);
    }

    @Override
    protected void uninstallListeners() {
        if (hoverWatcher != null) scrollbar.removeMouseListener(hoverWatcher);
        super.uninstallListeners();
    }

    private void setHover(boolean h) {
        if (hover != h) {
            hover = h;
            scrollbar.repaint();
        }
    }

    @Override public Dimension getPreferredSize(JComponent c) {
        return ((JScrollBar) c).getOrientation() == JScrollBar.VERTICAL
                ? new Dimension(THICKNESS, 48) : new Dimension(48, THICKNESS);
    }

    @Override protected Dimension getMinimumThumbSize() { return new Dimension(28, 28); }

    @Override protected Dimension getMaximumThumbSize() { return new Dimension(4000, 4000); }

    @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }

    @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }

    private static JButton zeroButton() {
        JButton b = new JButton();
        Dimension zero = new Dimension(0, 0);
        b.setPreferredSize(zero);
        b.setMinimumSize(zero);
        b.setMaximumSize(zero);
        b.setFocusable(false);
        b.putClientProperty("fx.skip", Boolean.TRUE);
        return b;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
        // transparent track: the page background shows through
    }

    @Override
    protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
        if (r.isEmpty() || !c.isEnabled()) return;
        Graphics2D g = (Graphics2D) g0.create();
        Fx.quality(g);
        g.setColor(hover || isDragging ? hoverColor() : idle());
        boolean vertical = ((JScrollBar) c).getOrientation() == JScrollBar.VERTICAL;
        int inset = 2;
        float x = r.x + (vertical ? inset : 0), y = r.y + (vertical ? 0 : inset);
        float w = r.width - (vertical ? 2 * inset : 0), h = r.height - (vertical ? 0 : 2 * inset);
        float arc = Math.min(w, h);
        g.fill(new RoundRectangle2D.Float(x, y, w, h, arc, arc));
        g.dispose();
    }
}
