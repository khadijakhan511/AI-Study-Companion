package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import model.AIChatMessage;
import service.AITutorService;
import service.StudyManager;

/** Chat-style tutor: bubbles, typing indicator and typewriter replies. Answers come from the student's own data. */
public class AITutorPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final StudyManager manager;
    private final AITutorService tutor = new AITutorService();
    private final JPanel messages = new JPanel();
    private final JScrollPane scroll;
    private final JTextField input = new JTextField();
    private boolean busy = false;

    public AITutorPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();

        JPanel chat = UIStyle.card();
        chat.setLayout(new BorderLayout(0, 12));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UIStyle.heading("AI Study Tutor"), BorderLayout.WEST);
        head.add(UIStyle.chip("Rule-based - uses your data", UIStyle.GREEN), BorderLayout.EAST);
        chat.add(head, BorderLayout.NORTH);

        messages.setLayout(new BoxLayout(messages, BoxLayout.Y_AXIS));
        messages.setOpaque(false);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(messages, BorderLayout.NORTH);
        scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        chat.add(scroll, BorderLayout.CENTER);

        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setOpaque(false);
        input.addActionListener(e -> send(input.getText()));
        JButton send = UIStyle.primaryButton("Send");
        send.addActionListener(e -> send(input.getText()));
        bar.add(input, BorderLayout.CENTER);
        bar.add(send, BorderLayout.EAST);
        chat.add(bar, BorderLayout.SOUTH);

        JPanel side = UIStyle.card();
        side.setLayout(new BorderLayout(0, 12));
        side.setPreferredSize(new Dimension(300, 10));
        side.add(UIStyle.heading("Quick questions"), BorderLayout.NORTH);
        JPanel chips = new JPanel();
        chips.setOpaque(false);
        chips.setLayout(new BoxLayout(chips, BoxLayout.Y_AXIS));
        for (String q : AITutorService.QUICK_PROMPTS) {
            JButton b = UIStyle.secondaryButton(q);
            b.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            b.addActionListener(e -> send(q));
            chips.add(b);
            chips.add(javax.swing.Box.createVerticalStrut(8));
        }
        JButton clear = UIStyle.ghostButton("Clear conversation");
        clear.setAlignmentX(Component.LEFT_ALIGNMENT);
        clear.addActionListener(e -> {
            manager.clearChat();
            Pages.save(this, manager);
            messages.removeAll();
            greet();
            messages.revalidate();
            messages.repaint();
        });
        chips.add(clear);
        side.add(chips, BorderLayout.CENTER);

        page.add(chat, BorderLayout.CENTER);
        page.add(side, BorderLayout.EAST);
        ((BorderLayout) page.getLayout()).setHgap(18);
        add(page, BorderLayout.CENTER);

        for (AIChatMessage m : manager.getChatHistory()) {
            addBubble("User".equals(m.getSender()), m.getMessage(), m.getTimestamp());
        }
        if (manager.getChatHistory().isEmpty()) greet();

        // open on the latest message once the panel has its real size
        scroll.addComponentListener(new java.awt.event.ComponentAdapter() {
            private boolean done;

            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                if (!done && scroll.getHeight() > 0) {
                    done = true;
                    scrollDown();
                }
            }
        });
    }

    private void greet() {
        String first = manager.getCurrentStudent().getName().split(" ")[0];
        addBubble(false, "Hi " + first + "! I am your study tutor. I can analyse your weak topics, explain your "
                + "plan, share study techniques and help you prepare for exams. Try a quick question on the right.", "");
    }

    private void send(String text) {
        if (busy || text == null || text.trim().isEmpty()) return;
        busy = true;
        input.setText("");
        addBubble(true, text.trim(), now());
        manager.addChatMessage("User", text.trim());
        final Bubble typing = addTyping();
        Timer wait = new Timer(750, e -> {
            messages.remove(typing.getParent());
            String reply = tutor.reply(manager, text);
            Bubble b = addBubble(false, reply, now());
            b.reveal = 0;
            Timer type = new Timer(14, null);
            type.addActionListener(ev -> {
                b.reveal += 3;
                b.repaint();
                scrollDown();
                if (b.reveal >= reply.length()) {
                    type.stop();
                    b.reveal = Integer.MAX_VALUE;
                    manager.addChatMessage("AI", reply);
                    Pages.save(AITutorPanel.this, manager);
                    busy = false;
                    input.requestFocusInWindow();
                }
            });
            type.start();
        });
        wait.setRepeats(false);
        wait.start();
    }

    private String now() { return java.time.LocalTime.now().withNano(0).toString().substring(0, 5); }

    private Bubble addBubble(boolean user, String text, String time) {
        Bubble b = new Bubble(user, text, time, false);
        addRow(b, user);
        return b;
    }

    private Bubble addTyping() {
        Bubble b = new Bubble(false, "", "", true);
        addRow(b, false);
        Timer t = new Timer(90, e -> b.repaint());
        t.start();
        b.addHierarchyListener(e -> { if (!b.isDisplayable()) t.stop(); });
        return b;
    }

    private void addRow(Bubble b, boolean user) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 0, 4, 4));
        row.add(b, user ? BorderLayout.EAST : BorderLayout.WEST);
        messages.add(row);
        messages.revalidate();
        scrollDown();
    }

    private void scrollDown() {
        SwingUtilities.invokeLater(() -> {
            messages.revalidate();
            scroll.validate();
            javax.swing.JScrollBar bar = scroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum() - bar.getVisibleAmount());
        });
    }

    /** Self-painted chat bubble: wraps its own text so width fits the content. */
    private static class Bubble extends JComponent {
        private static final long serialVersionUID = 1L;
        private static final int MAX_W = 430;
        private final boolean user, typing;
        private final String text, time;
        int reveal = Integer.MAX_VALUE;
        private List<String> lines = new ArrayList<>();
        private int textW = 40;

        Bubble(boolean user, String text, String time, boolean typing) {
            this.user = user;
            this.text = text;
            this.time = time;
            this.typing = typing;
            FontMetrics fm = getFontMetrics(Fx.font(Font.PLAIN, 14));
            lines = wrap(fm, text, MAX_W);
            for (String l : lines) textW = Math.max(textW, fm.stringWidth(l));
            if (typing) textW = 44;
        }

        private static List<String> wrap(FontMetrics fm, String text, int max) {
            List<String> out = new ArrayList<>();
            for (String para : text.split("\n", -1)) {
                StringBuilder line = new StringBuilder();
                for (String w : para.split(" ")) {
                    String t = line.length() == 0 ? w : line + " " + w;
                    if (fm.stringWidth(t) > max && line.length() > 0) {
                        out.add(line.toString());
                        line = new StringBuilder(w);
                    } else {
                        line = new StringBuilder(t);
                    }
                }
                out.add(line.toString());
            }
            return out;
        }

        @Override
        public Dimension getPreferredSize() {
            int h = typing ? 40 : lines.size() * 21 + 22 + (time.isEmpty() ? 0 : 14);
            return new Dimension(textW + 34 + (user ? 0 : 36), h);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            int x0 = user ? 0 : 36;
            if (!user) {
                g.setPaint(new java.awt.GradientPaint(0, 0, UIStyle.BLUE, 28, 28, UIStyle.PURPLE));
                g.fillOval(0, h - 32, 28, 28);
                g.setColor(Color.WHITE);
                g.setFont(Fx.font(Font.BOLD, 10));
                g.drawString("AI", 14 - g.getFontMetrics().stringWidth("AI") / 2, h - 13);
            }
            g.setColor(user ? UIStyle.BLUE : UIStyle.SURFACE_ALT);
            g.fill(new RoundRectangle2D.Float(x0, 0, w - x0, h - 2, 18, 18));
            if (typing) {
                long t = System.currentTimeMillis() / 140;
                for (int i = 0; i < 3; i++) {
                    int dy = (int) (Math.sin((t + i * 2) * 0.9) * 3);
                    g.setColor(UIStyle.MUTED);
                    g.fillOval(x0 + 16 + i * 11, h / 2 - 3 + dy, 7, 7);
                }
                g.dispose();
                return;
            }
            g.setFont(Fx.font(Font.PLAIN, 14));
            g.setColor(user ? Color.WHITE : UIStyle.TEXT);
            int shown = 0, y = 26;
            for (String l : lines) {
                if (shown >= reveal) break;
                String part = l.substring(0, (int) Math.min(l.length(), Math.max(0L, (long) reveal - shown)));
                g.drawString(part, x0 + 17, y);
                shown += l.length() + 1;
                y += 21;
            }
            if (!time.isEmpty()) {
                g.setFont(Fx.font(Font.PLAIN, 10));
                g.setColor(user ? new Color(220, 230, 255) : UIStyle.MUTED);
                g.drawString(time, w - 14 - g.getFontMetrics().stringWidth(time), h - 8);
            }
            g.dispose();
        }
    }
}
