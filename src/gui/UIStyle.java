package gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/** Design tokens + factory helpers. polish() restyles any existing Swing tree in one call. */
public final class UIStyle {

    // Theme colours: reassigned by Theme.apply(), so always read them at paint time (never cache in static finals).
    public static Color NAVY = new Color(24, 34, 65);
    public static Color NAVY_LIGHT = new Color(38, 51, 91);
    public static Color BLUE = new Color(76, 110, 245);        // primary accent
    public static Color PURPLE = new Color(124, 92, 240);      // secondary accent
    public static Color BACKGROUND = new Color(244, 246, 251); // page background
    public static final Color WHITE = Color.WHITE;             // literal white (text on coloured buttons)
    public static Color SURFACE = Color.WHITE;                 // cards, inputs, tables
    public static Color SURFACE_ALT = new Color(250, 251, 254);// zebra rows, soft chips, hovered rows
    public static Color TRACK = new Color(232, 237, 247);      // progress tracks, empty rings
    public static Color SELECTION = new Color(224, 233, 255);  // selected table row / hover tint
    public static Color SIDEBAR_TOP = new Color(27, 38, 74);
    public static Color SIDEBAR_BOTTOM = new Color(18, 26, 54);
    public static Color TEXT = new Color(38, 46, 66);
    public static Color MUTED = new Color(130, 140, 160);
    public static Color BORDER = new Color(226, 231, 241);
    public static Color GREEN = new Color(28, 166, 120);
    public static Color ORANGE = new Color(238, 155, 60);
    public static Color RED = new Color(225, 82, 96);
    public static boolean DARK = false;

    public static final Font TITLE_FONT = Fx.font(Font.BOLD, 25);
    public static final Font HEADING_FONT = Fx.font(Font.BOLD, 16);
    public static final Font BODY_FONT = Fx.font(Font.PLAIN, 13);
    public static final Font SMALL_FONT = Fx.font(Font.PLAIN, 11);

    private static final String DONE = "fx.polished";

    private UIStyle() { }

    public static JPanel card() {
        RoundedPanel p = new RoundedPanel(18);
        p.setBorder(new EmptyBorder(18, 18, 22, 18));
        return p;
    }

    public static JButton primaryButton(String text) { return button(text, "primary"); }

    public static JButton secondaryButton(String text) { return button(text, "secondary"); }

    public static JButton dangerButton(String text) { return button(text, "danger"); }

    public static JButton ghostButton(String text) { return button(text, "ghost"); }

    private static JButton button(String text, String kind) {
        JButton b = new JButton(text);
        b.putClientProperty("fx.kind", kind);
        b.setBackground(BLUE);
        b.setUI(new FxButtonUI());
        return b;
    }

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(HEADING_FONT);
        label.setForeground(TEXT);
        return label;
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(BODY_FONT);
        label.setForeground(MUTED);
        return label;
    }

    /** Small pill-shaped label. */
    public static JLabel chip(String text, Color color) {
        JLabel l = new JLabel(text, JLabel.CENTER) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Fx.quality(g);
                g.setColor(Fx.alpha(getForeground(), 28));
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                g.dispose();
                super.paintComponent(g0);
            }
        };
        l.setOpaque(false);
        l.setForeground(color);
        l.setFont(Fx.font(Font.BOLD, 11));
        l.setBorder(new EmptyBorder(3, 10, 3, 10));
        return l;
    }

    // ---------- global polish ----------

    /** Rounded 1px border used for text inputs. */
    public static class RoundBorder extends AbstractBorder {
        private static final long serialVersionUID = 1L;
        private final Color color;

        public RoundBorder(Color color) { this.color = color; }

        @Override
        public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            g.setColor(c.hasFocus() ? BLUE : color);
            g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1.5f, h - 1.5f, 10, 10));
            g.dispose();
        }

        @Override
        public java.awt.Insets getBorderInsets(Component c) { return new java.awt.Insets(8, 11, 8, 11); }
    }

    /** Restyles buttons, tables, inputs and scroll panes below c. Safe to call repeatedly. */
    public static void polish(Component c) {
        if (c instanceof JButton) {
            JButton b = (JButton) c;
            if (!(b.getUI() instanceof FxButtonUI) && b.getClientProperty("fx.skip") == null) {
                b.setUI(new FxButtonUI());
            }
        } else if (c instanceof JPasswordField || (c instanceof JTextField && !(c.getParent() instanceof JComboBox))) {
            JTextField f = (JTextField) c;
            if (f.getClientProperty(DONE) == null && f.getClientProperty("fx.skip") == null) {
                f.putClientProperty(DONE, Boolean.TRUE);
                f.setBorder(new RoundBorder(BORDER));
                f.setFont(BODY_FONT);
                f.setBackground(SURFACE);
                f.setForeground(TEXT);
                f.setCaretColor(TEXT);
                f.addFocusListener(new java.awt.event.FocusAdapter() {
                    @Override
                    public void focusGained(java.awt.event.FocusEvent e) { f.repaint(); }

                    @Override
                    public void focusLost(java.awt.event.FocusEvent e) { f.repaint(); }
                });
            }
        } else if (c instanceof JTable) {
            styleTable((JTable) c);
        } else if (c instanceof JScrollPane) {
            JScrollPane sp = (JScrollPane) c;
            Component v = sp.getViewport().getView();
            if (v instanceof JTable || v instanceof javax.swing.JList || v instanceof javax.swing.JTree) {
                sp.setBorder(BorderFactory.createLineBorder(BORDER));
                sp.getViewport().setBackground(SURFACE);
            }
            sp.setViewportBorder(null);
            sp.getVerticalScrollBar().setUnitIncrement(18);
            slimScrollBars(sp);
        } else if (c instanceof javax.swing.JCheckBox || c instanceof javax.swing.JRadioButton) {
            c.setForeground(TEXT);
        } else if (c instanceof JComboBox) {
            ((JComboBox<?>) c).setFont(BODY_FONT);
            c.setBackground(SURFACE);
            c.setForeground(TEXT);
            c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) polish(child);
        }
    }

    /** For display-only text: a caret that never calls scrollRectToVisible, so a read-only text area inside a
     *  list cannot drag the surrounding scroll pane to its bottom when it is laid out. */
    @SuppressWarnings("serial")
    public static void freezeCaret(javax.swing.text.JTextComponent t) {
        t.setCaret(new javax.swing.text.DefaultCaret() {
            @Override
            protected void adjustVisibility(java.awt.Rectangle nloc) { /* keep the scroll position untouched */ }
        });
    }

    /** Installs the slim themed scroll bars on a scroll pane (skipped under FlatLaf, which has its own). */
    public static void slimScrollBars(JScrollPane sp) {
        if (sp.getClientProperty("fx.slimBars") != null) return;
        sp.putClientProperty("fx.slimBars", Boolean.TRUE);
        String laf = javax.swing.UIManager.getLookAndFeel().getClass().getName();
        if (laf.contains("flatlaf")) return;
        sp.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new SlimScrollBarUI());
        boolean solid = sp.getViewport().isOpaque();   // match the surface the bar sits on
        for (javax.swing.JScrollBar bar : new javax.swing.JScrollBar[] {sp.getVerticalScrollBar(), sp.getHorizontalScrollBar()}) {
            bar.setOpaque(solid);
            if (solid) bar.setBackground(sp.getViewport().getBackground());
        }
        sp.setCorner(JScrollPane.LOWER_RIGHT_CORNER, null);
        sp.revalidate();
    }

    public static void styleTable(JTable t) {
        if (t.getClientProperty(DONE) != null) return;
        t.putClientProperty(DONE, Boolean.TRUE);
        t.setRowHeight(38);
        t.setFont(BODY_FONT);
        t.setForeground(TEXT);
        t.setBackground(SURFACE);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(false);
        t.setIntercellSpacing(new java.awt.Dimension(0, 0));
        t.setFillsViewportHeight(true);
        t.setSelectionBackground(SELECTION);
        t.setSelectionForeground(TEXT);
        t.setDefaultRenderer(Object.class, new CellRenderer());
        t.setDefaultRenderer(Number.class, new CellRenderer());
        JTableHeader h = t.getTableHeader();
        if (h != null) {
            h.setReorderingAllowed(false);
            h.setPreferredSize(new java.awt.Dimension(100, 38));
            h.setDefaultRenderer(new DefaultTableCellRenderer() {
                private static final long serialVersionUID = 1L;

                @Override
                public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int col) {
                    JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, false, false, r, col);
                    l.setOpaque(true);
                    l.setBackground(SURFACE_ALT);
                    l.setForeground(MUTED);
                    l.setFont(Fx.font(Font.BOLD, 11));
                    l.setText(v == null ? "" : v.toString().toUpperCase());
                    l.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER), new EmptyBorder(0, 12, 0, 12)));
                    return l;
                }
            });
        }
    }

    /** Zebra rows + coloured status words and percentages. */
    private static class CellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, false, r, c);
            l.setBorder(new EmptyBorder(0, 12, 0, 12));
            l.setFont(BODY_FONT);
            if (!sel) l.setBackground(r % 2 == 0 ? SURFACE : SURFACE_ALT);
            String s = v == null ? "" : v.toString();
            Color fg = TEXT;
            boolean bold = false;
            switch (s) {
                case "High": case "Weak": case "Overdue": fg = RED; bold = true; break;
                case "Medium": case "Developing": case "Pending": fg = new Color(201, 125, 20); bold = true; break;
                case "Low": case "Strong": case "Completed": case "Done": fg = GREEN; bold = true; break;
                case "Good": fg = BLUE; bold = true; break;
                default:
                    if (s.endsWith("%")) {
                        try {
                            double p = Double.parseDouble(s.substring(0, s.length() - 1).trim());
                            fg = p < 50 ? RED : p < 70 ? new Color(201, 125, 20) : p >= 80 ? GREEN : BLUE;
                            bold = true;
                        } catch (NumberFormatException ignored) {
                            // keep default colour
                        }
                    }
            }
            if (!sel) l.setForeground(fg);
            if (bold) l.setFont(Fx.font(Font.BOLD, 13));
            return l;
        }
    }
}
