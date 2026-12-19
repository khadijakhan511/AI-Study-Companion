package gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Non-blocking notifications that slide in at the bottom-right and fade out.
 *
 * Toasts live on the window's top-most layer (DRAG_LAYER, above pop-up menus, combo boxes and tool tips),
 * are click-through, are kept per window and are re-positioned whenever the window is resized.
 */
public final class ToastManager {
    public enum Type { SUCCESS, ERROR, INFO }

    private static final int MARGIN = 24, GAP = 10, HEIGHT = 52, MAX_WIDTH = 520;

    /** Toasts currently shown, per window (keyed by its layered pane so windows never affect each other). */
    private static final Map<JLayeredPane, List<Toast>> ACTIVE = new WeakHashMap<>();
    private static final Set<JLayeredPane> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());

    private ToastManager() { }

    public static void show(Component anchor, String message, Type type) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> show(anchor, message, type));
            return;
        }
        JRootPane root = findRoot(anchor);
        if (root == null) return;
        JLayeredPane layer = root.getLayeredPane();
        String text = message == null || message.trim().isEmpty() ? " " : message.trim();

        List<Toast> list = ACTIVE.computeIfAbsent(layer, k -> new ArrayList<>());
        if (WATCHED.add(layer)) {
            layer.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) { layoutToasts(layer); }
            });
        }

        Toast t = new Toast(text, type);
        list.add(t);
        layer.add(t, JLayeredPane.DRAG_LAYER, 0);
        layer.moveToFront(t);
        layoutToasts(layer);

        Fx.animate(320, p -> { t.appear = p; t.repaint(); layoutToasts(layer); }, null);
        Timer life = new Timer(type == Type.ERROR ? 4200 : 2600, e -> {
            Fx.animate(300, p -> { t.appear = 1 - p; t.repaint(); layoutToasts(layer); }, () -> {
                java.awt.Rectangle area = t.getBounds();
                layer.remove(t);
                list.remove(t);
                layoutToasts(layer);
                layer.repaint(area.x - 4, area.y - 4, area.width + 12, area.height + 12);
            });
        });
        life.setRepeats(false);
        life.start();
    }

    public static void success(Component c, String m) { show(c, m, Type.SUCCESS); }

    public static void error(Component c, String m) { show(c, m, Type.ERROR); }

    public static void info(Component c, String m) { show(c, m, Type.INFO); }

    /** Root pane of the anchor's window; falls back to the active (or any visible) window. */
    private static JRootPane findRoot(Component anchor) {
        JRootPane root = anchor == null ? null : SwingUtilities.getRootPane(anchor);
        if (root != null && root.isShowing()) return root;
        Window active = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if (active instanceof RootPaneContainer && active.isShowing()) return ((RootPaneContainer) active).getRootPane();
        for (Window w : Window.getWindows()) {
            if (w.isShowing() && w instanceof RootPaneContainer && w.getOwner() == null) {
                return ((RootPaneContainer) w).getRootPane();
            }
        }
        return root;
    }

    private static void layoutToasts(JLayeredPane layer) {
        List<Toast> list = ACTIVE.get(layer);
        if (list == null) return;
        int y = layer.getHeight() - MARGIN;
        int maxW = Math.max(160, Math.min(MAX_WIDTH, layer.getWidth() - 2 * MARGIN));
        for (int i = list.size() - 1; i >= 0; i--) {
            Toast t = list.get(i);
            int w = t.preferredWidth(maxW), h = HEIGHT;
            int slide = (int) ((1 - t.appear) * 40);
            y -= h;
            t.setBounds(layer.getWidth() - w - 26 + slide, y, w, h);
            y -= GAP;
        }
    }

    private static final class Toast extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String text;
        private final Color accent;
        float appear = 0f;

        Toast(String text, Type type) {
            this.text = text;
            this.accent = type == Type.SUCCESS ? UIStyle.GREEN : type == Type.ERROR ? UIStyle.RED : UIStyle.BLUE;
            setOpaque(false);
            setFocusable(false);
        }

        /** Toasts never take mouse events, so they cannot block the buttons underneath them. */
        @Override
        public boolean contains(int x, int y) { return false; }

        int preferredWidth(int maxWidth) {
            FontMetrics fm = getFontMetrics(Fx.font(Font.BOLD, 13));
            return Math.min(maxWidth, fm.stringWidth(text) + 84);
        }

        private String fit(FontMetrics fm, int maxWidth) {
            if (fm.stringWidth(text) <= maxWidth) return text;
            String s = text;
            while (s.length() > 1 && fm.stringWidth(s + "...") > maxWidth) s = s.substring(0, s.length() - 1);
            return s + "...";
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            Fx.composite(g, appear);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(20, 30, 70, 30));
            g.fill(new RoundRectangle2D.Float(2, 5, w - 4, h - 4, 16, 16));
            g.setColor(UIStyle.SURFACE);
            g.fill(new RoundRectangle2D.Float(0, 0, w - 2, h - 4, 16, 16));
            g.setColor(UIStyle.BORDER);
            g.draw(new RoundRectangle2D.Float(0, 0, w - 2, h - 4, 16, 16));
            g.setColor(accent);
            g.fill(new RoundRectangle2D.Float(0, 0, 6, h - 4, 6, 6));
            g.fillOval(22, (h - 4) / 2 - 9, 18, 18);
            g.setColor(Color.WHITE);
            g.setStroke(new java.awt.BasicStroke(2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            int cy = (h - 4) / 2;
            g.drawPolyline(new int[] {27, 30, 36}, new int[] {cy, cy + 3, cy - 3}, 3);
            g.setColor(UIStyle.TEXT);
            g.setFont(Fx.font(Font.BOLD, 13));
            g.drawString(fit(g.getFontMetrics(), w - 52 - 22), 52, cy + 5);
            g.dispose();
        }
    }
}
