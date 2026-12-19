package gui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.geom.RoundRectangle2D;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

/** Modern flat button: rounded, hover/press animation. Installed on any JButton by UIStyle.polish(). */
public class FxButtonUI extends BasicButtonUI {
    private static final String HOVER = "fx.hover";

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        AbstractButton b = (AbstractButton) c;
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(Fx.font(java.awt.Font.BOLD, 12));
        if (b.getBorder() == null || !(b.getBorder() instanceof EmptyBorder)) {
            b.setBorder(new EmptyBorder(10, 18, 10, 18));
        }
        b.getModel().addChangeListener(e -> animateHover(b));
    }

    private void animateHover(AbstractButton b) {
        float target = b.getModel().isRollover() || b.getModel().isArmed() ? 1f : 0f;
        Float cur = (Float) b.getClientProperty(HOVER);
        final float from = cur == null ? 0f : cur;
        if (from == target) return;
        Timer old = (Timer) b.getClientProperty("fx.timer");
        if (old != null) old.stop();
        Timer t = Fx.animate(140, p -> {
            b.putClientProperty(HOVER, from + (target - from) * p);
            b.repaint();
        }, null);
        b.putClientProperty("fx.timer", t);
    }

    private String kind(AbstractButton b) {
        Object k = b.getClientProperty("fx.kind");
        if (k != null) return k.toString();
        Color bg = b.getBackground();
        float[] hsb = Color.RGBtoHSB(bg.getRed(), bg.getGreen(), bg.getBlue(), null);
        return (hsb[1] > 0.30f || hsb[2] < 0.45f) ? "primary" : "secondary";
    }

    @Override
    public void paint(Graphics g0, JComponent c) {
        AbstractButton b = (AbstractButton) c;
        Graphics2D g = (Graphics2D) g0.create();
        Fx.quality(g);
        Float hv = (Float) b.getClientProperty(HOVER);
        float h = hv == null ? 0f : hv;
        boolean pressed = b.getModel().isPressed();
        String kind = kind(b);
        int w = b.getWidth(), hgt = b.getHeight();
        float arc = 14f;
        Color textColor;
        boolean enabled = b.isEnabled();

        if ("secondary".equals(kind) || "ghost".equals(kind)) {
            Color base = "ghost".equals(kind) ? Fx.alpha(UIStyle.SURFACE, 0) : UIStyle.SURFACE;
            Color fill = Fx.mix(base, UIStyle.SELECTION, h);
            if ("ghost".equals(kind)) fill = Fx.alpha(UIStyle.BLUE, (int) (h * 28));
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, hgt - 1, arc, arc));
            if (!"ghost".equals(kind)) {
                g.setColor(Fx.mix(UIStyle.BORDER, UIStyle.BLUE, h));
                g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1.5f, hgt - 1.5f, arc, arc));
            }
            textColor = Fx.mix(UIStyle.TEXT, UIStyle.BLUE, h);
        } else {
            Color base = "danger".equals(kind) ? UIStyle.RED : b.getBackground();
            if (!enabled) base = new Color(190, 198, 215);
            Color fill = Fx.mix(base, base.darker(), pressed ? 0.7f : h * 0.35f);
            if (enabled) {
                g.setColor(Fx.alpha(base, (int) (30 + 40 * h)));
                g.fill(new RoundRectangle2D.Float(1, 3, w - 2, hgt - 2, arc, arc));
            }
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Float(0, pressed ? 1 : 0, w, hgt - 2, arc, arc));
            textColor = Color.WHITE;
        }
        if (!enabled) textColor = new Color(160, 170, 190);

        g.setFont(b.getFont());
        FontMetrics fm = g.getFontMetrics();
        String text = b.getText() == null ? "" : b.getText();
        Insets in = b.getInsets();
        int tx = b.getHorizontalAlignment() == SwingConstants.LEFT ? in.left : (w - fm.stringWidth(text)) / 2;
        int ty = (hgt - 2 - fm.getHeight()) / 2 + fm.getAscent() + (pressed ? 1 : 0);
        g.setColor(textColor);
        g.drawString(text, tx, ty);
        g.dispose();
    }

    @Override
    public java.awt.Dimension getPreferredSize(JComponent c) {
        AbstractButton b = (AbstractButton) c;
        FontMetrics fm = b.getFontMetrics(b.getFont());
        Insets in = b.getInsets();
        return new java.awt.Dimension(fm.stringWidth(b.getText() == null ? "" : b.getText()) + in.left + in.right,
                fm.getHeight() + in.top + in.bottom);
    }
}
