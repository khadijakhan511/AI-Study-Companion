package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Themed replacement for JOptionPane: a rounded card with a soft shadow, a coloured icon badge, a clear title,
 * the message and styled buttons. It follows the active {@link Theme} (light and dark) and fades in.
 *
 * <pre>
 *   if (Dialogs.confirm(this, "Sign out", "Sign out of your account?", Dialogs.Kind.QUESTION,
 *                       "Sign out", "Stay")) { ... }
 *   Dialogs.info(this, "Plan created", "Your weekly study plan has been generated.");
 *   String name = Dialogs.input(this, "Rename file", "New file name:", "notes.pdf");
 * </pre>
 *
 * The {@code int} overloads accept the same JOptionPane constants as before, so old call sites only change
 * their class name.
 */
public final class Dialogs {
    public enum Kind { INFO, SUCCESS, WARNING, DANGER, ERROR, QUESTION }

    private static final int SHADOW = 26, WIDTH = 420;

    private Dialogs() { }

    // ------------------------------------------------------------------ public API

    /** Two-button confirmation. Returns true when the confirm button was chosen. */
    public static boolean confirm(Component parent, String title, String message, Kind kind,
                                  String confirmText, String cancelText) {
        return show(parent, title, message, kind, null, new String[] {cancelText, confirmText}, 1,
                kind == Kind.DANGER || kind == Kind.ERROR ? 1 : -1, false) == 1;
    }

    /** Three-way choice. Returns 0, 1 or 2 for the buttons from left to right, or -1 if dismissed. */
    public static int choose(Component parent, String title, String message, Kind kind, String... buttons) {
        return show(parent, title, message, kind, null, buttons, buttons.length - 1, -1, false);
    }

    public static void info(Component parent, String title, String message) {
        show(parent, title, message, Kind.INFO, null, new String[] {"OK"}, 0, -1, false);
    }

    public static void success(Component parent, String title, String message) {
        show(parent, title, message, Kind.SUCCESS, null, new String[] {"OK"}, 0, -1, false);
    }

    public static void warning(Component parent, String title, String message) {
        show(parent, title, message, Kind.WARNING, null, new String[] {"OK"}, 0, -1, false);
    }

    public static void error(Component parent, String title, String message) {
        show(parent, title, message, Kind.ERROR, null, new String[] {"OK"}, 0, -1, false);
    }

    /** Text prompt. Returns the entered text, or null if cancelled. */
    public static String input(Component parent, String title, String message, String initial) {
        JTextField field = new JTextField(initial == null ? "" : initial);
        field.setColumns(22);
        field.putClientProperty("fx.pad", Boolean.TRUE);
        String[] out = new String[1];
        int r = show(parent, title, message, Kind.QUESTION, field, new String[] {"Cancel", "OK"}, 1, -1, true,
                () -> out[0] = field.getText());
        return r == 1 ? out[0] : null;
    }

    // ---- JOptionPane-compatible overloads (message type / option type constants) ----

    public static int confirm(Component parent, String message, String title, int optionType, int messageType) {
        Kind k = kindOf(messageType);
        if (optionType == JOptionPane.YES_NO_CANCEL_OPTION) {
            int r = choose(parent, title, message, k, "Cancel", "No", "Yes");
            return r == 2 ? JOptionPane.YES_OPTION : r == 1 ? JOptionPane.NO_OPTION : JOptionPane.CANCEL_OPTION;
        }
        int r = show(parent, title, message, k, null, new String[] {"No", "Yes"}, 1, -1, false);
        return r == 1 ? JOptionPane.YES_OPTION : JOptionPane.NO_OPTION;
    }

    public static int confirm(Component parent, String message, String title, int optionType) {
        return confirm(parent, message, title, optionType, JOptionPane.QUESTION_MESSAGE);
    }

    public static void message(Component parent, String message, String title, int messageType) {
        show(parent, title, message, kindOf(messageType), null, new String[] {"OK"}, 0, -1, false);
    }

    static Kind kindOf(int messageType) {
        switch (messageType) {
            case JOptionPane.ERROR_MESSAGE: return Kind.ERROR;
            case JOptionPane.WARNING_MESSAGE: return Kind.WARNING;
            case JOptionPane.QUESTION_MESSAGE: return Kind.QUESTION;
            default: return Kind.INFO;
        }
    }

    // ------------------------------------------------------------------ implementation

    private static int show(Component parent, String title, String message, Kind kind, JComponent extra,
                            String[] buttons, int defaultIndex, int dangerIndex, boolean focusExtra) {
        return show(parent, title, message, kind, extra, buttons, defaultIndex, dangerIndex, focusExtra, null);
    }

    private static int show(Component parent, String title, String message, Kind kind, JComponent extra,
                            String[] buttons, int defaultIndex, int dangerIndex, boolean focusExtra,
                            Runnable onAccept) {
        if (!SwingUtilities.isEventDispatchThread()) {
            int[] r = new int[] {-1};
            try {
                SwingUtilities.invokeAndWait(() -> r[0] = show(parent, title, message, kind, extra, buttons,
                        defaultIndex, dangerIndex, focusExtra, onAccept));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            return r[0];
        }
        if (GraphicsEnvironment.isHeadless()) return -1;

        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        if (owner == null && parent instanceof Window) owner = (Window) parent;
        JDialog dlg = new JDialog(owner, title, JDialog.DEFAULT_MODALITY_TYPE);
        dlg.setUndecorated(true);
        boolean translucent = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                .isWindowTranslucencySupported(java.awt.GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT);
        if (translucent) {
            try {
                dlg.setBackground(new Color(0, 0, 0, 0));
            } catch (UnsupportedOperationException ex) {
                translucent = false;
            }
        }
        int pad = translucent ? SHADOW : 0;
        Fx.applyWindowIcon(dlg);
        int[] result = {-1};

        Color accent = accentFor(kind);
        Card card = new Card(translucent);
        card.setLayout(new BorderLayout(0, 0));
        card.setBorder(new EmptyBorder(pad + 26, pad + 28, pad + 22, pad + 28));

        // header: badge + title
        JPanel head = new JPanel(new BorderLayout(14, 0));
        head.setOpaque(false);
        head.add(new Badge(kind, accent), BorderLayout.WEST);
        JLabel t = new JLabel(title == null ? "" : title);
        t.setFont(Fx.font(java.awt.Font.BOLD, 17));
        t.setForeground(UIStyle.TEXT);
        head.add(t, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(14, 0, 18, 0));
        JLabel m = new JLabel("<html><div style='width:" + (WIDTH - 120) + "px'>" + html(message) + "</div></html>");
        m.setFont(Fx.font(java.awt.Font.PLAIN, 13));
        m.setForeground(UIStyle.MUTED.equals(UIStyle.TEXT) ? UIStyle.TEXT : mutedText());
        body.add(m, BorderLayout.NORTH);
        if (extra != null) body.add(extra, BorderLayout.CENTER);

        // buttons
        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        row.setOpaque(false);
        JButton[] btn = new JButton[buttons.length];
        for (int i = 0; i < buttons.length; i++) {
            final int idx = i;
            boolean isDefault = i == defaultIndex;
            JButton b = i == dangerIndex ? UIStyle.dangerButton(buttons[i])
                    : isDefault ? UIStyle.primaryButton(buttons[i]) : UIStyle.secondaryButton(buttons[i]);
            b.putClientProperty("fx.kind", i == dangerIndex ? "danger" : isDefault ? "primary" : "secondary");
            b.setBackground(UIStyle.BLUE);
            b.setBorder(new EmptyBorder(10, 22, 10, 22));
            b.addActionListener(e -> {
                result[0] = idx;
                if (onAccept != null && idx == defaultIndex) onAccept.run();
                dlg.dispose();
            });
            btn[i] = b;
            row.add(b);
        }

        card.add(head, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.add(row, BorderLayout.SOUTH);
        dlg.setContentPane(card);
        if (extra instanceof JTextField) {
            UIStyle.polish(extra);
            extra.setPreferredSize(new Dimension(extra.getPreferredSize().width, 40));
        }
        dlg.getRootPane().setDefaultButton(btn[Math.max(0, Math.min(defaultIndex, btn.length - 1))]);

        // Esc = dismiss (same as the left-most cancel button for two-button dialogs; OK-only dialogs just close)
        dlg.getRootPane().registerKeyboardAction(e -> dlg.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        // Left/Right arrows move between buttons
        for (int i = 0; i < btn.length; i++) {
            final int idx = i;
            btn[i].getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "next");
            btn[i].getActionMap().put("next", new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                    btn[Math.min(btn.length - 1, idx + 1)].requestFocusInWindow();
                }
            });
            btn[i].getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "prev");
            btn[i].getActionMap().put("prev", new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                    btn[Math.max(0, idx - 1)].requestFocusInWindow();
                }
            });
        }

        dlg.pack();
        Dimension size = dlg.getSize();
        dlg.setSize(Math.max(size.width, WIDTH + pad * 2), size.height);
        center(dlg, owner);
        dlg.addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) {
                if (focusExtra && extra != null) {
                    extra.requestFocusInWindow();
                    if (extra instanceof JTextField) ((JTextField) extra).selectAll();
                } else {
                    btn[Math.max(0, Math.min(defaultIndex, btn.length - 1))].requestFocusInWindow();
                }
            }
        });

        // fade + slight rise on open
        if (translucent) {
            try {
                dlg.setOpacity(0f);
                Point end = dlg.getLocation();
                dlg.setLocation(end.x, end.y + 10);
                Fx.animate(170, p -> {
                    try {
                        dlg.setOpacity(Math.max(0f, Math.min(1f, p)));
                    } catch (Exception ignored) { /* opacity unsupported */ }
                    dlg.setLocation(end.x, end.y + Math.round(10 * (1 - p)));
                }, null);
            } catch (Exception ignored) {
                // run without animation
            }
        }
        dlg.setVisible(true);   // blocks until disposed
        return result[0];
    }

    private static void center(JDialog d, Window owner) {
        if (owner != null && owner.isShowing()) {
            d.setLocationRelativeTo(owner);
        } else {
            d.setLocationRelativeTo(null);
        }
    }

    private static Color mutedText() {
        return Fx.mix(UIStyle.TEXT, UIStyle.SURFACE, UIStyle.DARK ? 0.25f : 0.30f);
    }

    private static Color accentFor(Kind k) {
        switch (k) {
            case SUCCESS: return UIStyle.GREEN;
            case WARNING: return UIStyle.ORANGE;
            case DANGER:
            case ERROR: return UIStyle.RED;
            default: return UIStyle.BLUE;
        }
    }

    private static String html(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    // ------------------------------------------------------------------ painted pieces

    /** Rounded card with a soft drop shadow, drawn inside a transparent window. */
    @SuppressWarnings("serial")
    private static final class Card extends JPanel {
        private final boolean translucent;

        Card(boolean translucent) {
            this.translucent = translucent;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            if (!translucent) {
                g.setColor(UIStyle.SURFACE);
                g.fillRect(0, 0, w, h);
                g.setColor(UIStyle.BORDER);
                g.drawRect(0, 0, w - 1, h - 1);
                g.dispose();
                return;
            }
            Rectangle r = new Rectangle(SHADOW, SHADOW - 6, w - SHADOW * 2, h - SHADOW * 2);
            for (int i = 0; i < 12; i++) {
                float f = i / 12f;
                g.setColor(new Color(0, 0, 0, (int) ((UIStyle.DARK ? 11 : 7) * (1 - f) + 1)));
                int grow = (int) ((SHADOW - 8) * (1 - f)) ;
                g.fill(new RoundRectangle2D.Float(r.x - grow, r.y - grow + 6, r.width + grow * 2,
                        r.height + grow * 2, 26 + grow, 26 + grow));
            }
            RoundRectangle2D shape = new RoundRectangle2D.Float(SHADOW, SHADOW - 6, w - SHADOW * 2,
                    h - SHADOW * 2, 22, 22);
            g.setColor(UIStyle.SURFACE);
            g.fill(shape);
            g.setColor(UIStyle.BORDER);
            g.setStroke(new BasicStroke(1f));
            g.draw(new RoundRectangle2D.Float(SHADOW + 0.5f, SHADOW - 5.5f, w - SHADOW * 2 - 1,
                    h - SHADOW * 2 - 1, 22, 22));
            // thin accent strip along the top edge
            g.setClip(shape);
            g.setPaint(new java.awt.GradientPaint(SHADOW, 0, UIStyle.BLUE, w - SHADOW, 0, UIStyle.PURPLE));
            g.fillRect(SHADOW, SHADOW - 6, w - SHADOW * 2, 4);
            g.dispose();
        }
    }

    /** Round tinted badge with a glyph: ! for warnings/errors, i for info, ? for questions, tick for success. */
    @SuppressWarnings("serial")
    private static final class Badge extends JComponent {
        private final Kind kind;
        private final Color accent;

        Badge(Kind kind, Color accent) {
            this.kind = kind;
            this.accent = accent;
            setPreferredSize(new Dimension(46, 46));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            g.setColor(Fx.alpha(accent, UIStyle.DARK ? 48 : 34));
            g.fill(new Ellipse2D.Float(0, 0, 46, 46));
            g.setColor(accent);
            g.fill(new Ellipse2D.Float(7, 7, 32, 32));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            float cx = 23;
            switch (kind) {
                case SUCCESS: {
                    Path2D p = new Path2D.Float();
                    p.moveTo(16, 23.5);
                    p.lineTo(21, 28.5);
                    p.lineTo(30.5, 17.5);
                    g.draw(p);
                    break;
                }
                case WARNING:
                case DANGER:
                case ERROR:
                    g.draw(new java.awt.geom.Line2D.Float(cx, 15, cx, 25));
                    g.fill(new Ellipse2D.Float(cx - 1.8f, 28.3f, 3.6f, 3.6f));
                    break;
                case QUESTION: {
                    g.setFont(Fx.font(java.awt.Font.BOLD, 20));
                    java.awt.FontMetrics fm = g.getFontMetrics();
                    g.drawString("?", cx - fm.stringWidth("?") / 2f, 23 + (fm.getAscent() - fm.getDescent()) / 2f);
                    break;
                }
                default:
                    g.fill(new Ellipse2D.Float(cx - 1.8f, 14.2f, 3.6f, 3.6f));
                    g.draw(new java.awt.geom.Line2D.Float(cx, 21, cx, 31));
            }
            g.dispose();
        }
    }
}
