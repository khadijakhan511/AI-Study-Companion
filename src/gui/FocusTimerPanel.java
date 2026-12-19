package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;

import model.StudyPlan;
import model.StudySession;
import service.StudyManager;

/** Pomodoro timer with an animated ring. Finishing a focus round can complete a linked study session. */
public class FocusTimerPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String[] MODES = {"Focus", "Short break", "Long break"};

    private final StudyManager manager;
    private final Ring ring = new Ring();
    private final JButton[] modeButtons = new JButton[3];
    private final JButton startButton = UIStyle.primaryButton("Start");
    private final JSpinner focusMinutes = new JSpinner(new SpinnerNumberModel(25, 1, 120, 1));
    private final JComboBox<Object> sessionCombo = new JComboBox<>();
    private final JLabel roundsLabel = new JLabel("0");
    private final JLabel minutesLabel = new JLabel("0");
    private final JLabel goalLabel = UIStyle.muted(" ");
    private final JLabel streakLabel = UIStyle.muted(" ");
    private final GoalBar goalBar = new GoalBar();
    private int mode = 0;
    private boolean syncing = false;
    private long remainingMs, totalMs, endAt;
    private boolean running = false;
    private final Timer tick;

    private static final class SessionItem {
        final StudySession s;
        final String label;

        SessionItem(StudySession s, String label) {
            this.s = s;
            this.label = label;
        }

        @Override public String toString() { return label; }
    }

    public FocusTimerPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();
        page.add(Pages.banner("hero_focus.jpg", "Deep focus, one round at a time",
                "25 minutes of work, then a short break. Link a session to tick it off automatically.",
                new Color(244, 98, 110)), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(18, 0));
        body.setOpaque(false);

        JPanel timerCard = UIStyle.card();
        timerCard.setLayout(new BorderLayout(0, 14));
        JPanel modes = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        modes.setOpaque(false);
        for (int i = 0; i < 3; i++) {
            final int m = i;
            modeButtons[i] = UIStyle.secondaryButton(MODES[i]);
            modeButtons[i].addActionListener(e -> setMode(m));
            modes.add(modeButtons[i]);
        }
        timerCard.add(modes, BorderLayout.NORTH);
        timerCard.add(ring, BorderLayout.CENTER);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        controls.setOpaque(false);
        startButton.addActionListener(e -> toggle());
        JButton reset = UIStyle.secondaryButton("Reset");
        reset.addActionListener(e -> reset());
        JButton skip = UIStyle.ghostButton("Skip");
        skip.addActionListener(e -> finishRound(false));
        controls.add(startButton);
        controls.add(reset);
        controls.add(skip);
        timerCard.add(controls, BorderLayout.SOUTH);

        JPanel side = UIStyle.card();
        side.setLayout(new BorderLayout(0, 14));
        side.setPreferredSize(new Dimension(330, 10));
        side.add(UIStyle.heading("Session settings"), BorderLayout.NORTH);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Pages.field("Focus length (minutes)", focusMinutes));
        focusMinutes.addChangeListener(e -> {
            if (syncing) return;
            manager.getPreferences().setFocusMinutes((Integer) focusMinutes.getValue());
            if (!running && mode == 0) setMode(0);
        });
        form.add(javax.swing.Box.createVerticalStrut(14));
        form.add(Pages.field("Link to a pending study session", sessionCombo));
        form.add(javax.swing.Box.createVerticalStrut(22));
        JPanel stats = new JPanel(new GridLayout(1, 2, 10, 0));
        stats.setOpaque(false);
        stats.add(stat("Rounds today", roundsLabel, UIStyle.BLUE));
        stats.add(stat("Focused minutes", minutesLabel, UIStyle.GREEN));
        stats.setAlignmentX(LEFT_ALIGNMENT);
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        form.add(stats);
        form.add(javax.swing.Box.createVerticalStrut(18));
        goalLabel.setAlignmentX(LEFT_ALIGNMENT);
        goalBar.setAlignmentX(LEFT_ALIGNMENT);
        goalBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 12));
        goalBar.setPreferredSize(new Dimension(200, 12));
        streakLabel.setAlignmentX(LEFT_ALIGNMENT);
        form.add(goalLabel);
        form.add(javax.swing.Box.createVerticalStrut(6));
        form.add(goalBar);
        form.add(javax.swing.Box.createVerticalStrut(10));
        form.add(streakLabel);
        side.add(form, BorderLayout.CENTER);

        body.add(timerCard, BorderLayout.CENTER);
        body.add(side, BorderLayout.EAST);
        page.add(body, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        tick = new Timer(200, e -> onTick());
        // space bar starts / pauses the timer while this page is open
        javax.swing.KeyStroke space = javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_SPACE, 0);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(space, "toggleTimer");
        getActionMap().put("toggleTimer", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (!isShowing()) return;
                java.awt.Component f = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
                if (f instanceof javax.swing.text.JTextComponent || f instanceof javax.swing.JComboBox) return;
                toggle();
            }
        });
        refreshData();
        setMode(0);
    }

    public boolean isRunning() { return running; }

    private int minutesFor(int m) {
        model.UserPreferences p = manager.getPreferences();
        return m == 0 ? (Integer) focusMinutes.getValue() : m == 1 ? p.getShortBreakMinutes() : p.getLongBreakMinutes();
    }

    private JPanel stat(String name, JLabel value, Color c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        value.setFont(Fx.font(Font.BOLD, 28));
        value.setForeground(c);
        JLabel l = UIStyle.muted(name);
        l.setFont(UIStyle.SMALL_FONT);
        p.add(value, BorderLayout.CENTER);
        p.add(l, BorderLayout.SOUTH);
        return p;
    }

    /** Reloads the list of pending sessions (the panel instance lives for the whole app session). */
    public void refreshData() {
        model.UserPreferences p = manager.getPreferences();
        if (!running) {
            syncing = true;
            focusMinutes.setValue(p.getFocusMinutes());
            syncing = false;
            if (ring != null && totalMs > 0) setMode(mode);
        }
        updateStats();
        Object keep = sessionCombo.getSelectedItem();
        sessionCombo.removeAllItems();
        sessionCombo.addItem("(none)");
        StudyPlan plan = manager.getLatestPlan();
        if (plan != null) {
            for (StudySession s : plan.getSessions()) {
                if (s.isCompleted()) continue;
                String label = s.getSessionDate() + " - " + manager.getTopicName(s.getSubjectId(), s.getTopicId())
                        + " (" + manager.getSubjectName(s.getSubjectId()) + ")";
                SessionItem it = new SessionItem(s, label);
                sessionCombo.addItem(it);
                if (keep instanceof SessionItem && ((SessionItem) keep).s == s) sessionCombo.setSelectedItem(it);
            }
        }
    }

    private void setMode(int m) {
        mode = m;
        running = false;
        tick.stop();
        totalMs = minutesFor(m) * 60_000L;
        remainingMs = totalMs;
        for (int i = 0; i < 3; i++) modeButtons[i].putClientProperty("fx.kind", i == m ? "primary" : "secondary");
        startButton.setText("Start");
        updateRing();
        for (JButton b : modeButtons) b.repaint();
    }

    private void toggle() {
        if (running) {
            remainingMs = Math.max(0, endAt - System.currentTimeMillis());
            running = false;
            tick.stop();
            startButton.setText("Resume");
        } else {
            endAt = System.currentTimeMillis() + remainingMs;
            running = true;
            tick.start();
            startButton.setText("Pause");
        }
        updateRing();
    }

    private void reset() { setMode(mode); }

    private void onTick() {
        remainingMs = Math.max(0, endAt - System.currentTimeMillis());
        updateRing();
        if (remainingMs <= 0) finishRound(true);
    }

    private void finishRound(boolean natural) {
        running = false;
        tick.stop();
        model.UserPreferences p = manager.getPreferences();
        if (mode == 0) {
            if (natural) {
                manager.addFocusRound((int) (totalMs / 60_000L));
                Object sel = sessionCombo.getSelectedItem();
                if (sel instanceof SessionItem) {
                    manager.markSessionCompleted(((SessionItem) sel).s.getSessionId());
                    ToastManager.success(this, "Focus round done - study session completed!");
                    refreshData();
                } else {
                    ToastManager.success(this, "Focus round complete. Take a break!");
                }
                Pages.save(this, manager);
                updateStats();
                SoundManager.playAlarm();
            }
            int perCycle = p.getRoundsBeforeLongBreak();
            int doneToday = manager.getFocusRoundsToday();
            setMode(natural && doneToday > 0 && doneToday % perCycle == 0 ? 2 : 1);
        } else {
            if (natural) {
                ToastManager.info(this, "Break over - ready for the next focus round?");
                SoundManager.playAlarm();
            }
            setMode(0);
        }
        if (natural && p.isAutoStartNext()) toggle();
    }

    /** Today's rounds / minutes, the daily-target bar and the streak (all persisted by the manager). */
    private void updateStats() {
        int rounds = manager.getFocusRoundsToday(), minutes = manager.getFocusMinutesToday();
        roundsLabel.setText(String.valueOf(rounds));
        minutesLabel.setText(String.valueOf(minutes));
        int target = manager.getPreferences().getDailyTargetHours() * 60;
        goalLabel.setText("Daily target: " + minutes + " / " + target + " min");
        goalBar.set(target == 0 ? 0 : Math.min(1f, minutes / (float) target));
        int streak = manager.getFocusStreak();
        streakLabel.setText(streak == 0 ? "Finish a focus round to start a streak"
                : "Streak: " + streak + (streak == 1 ? " day" : " days") + " in a row");
        streakLabel.setForeground(streak == 0 ? UIStyle.MUTED : UIStyle.ORANGE);
    }

    /** Shows the countdown in the window title so it stays visible when the app is in the background. */
    private void updateWindowTitle(String time) {
        java.awt.Window w = javax.swing.SwingUtilities.getWindowAncestor(this);
        if (w instanceof java.awt.Frame) {
            ((java.awt.Frame) w).setTitle(running ? time + " " + MODES[mode] + " - AI Study Companion"
                    : "AI Study Companion");
        }
    }

    private void updateRing() {
        long sec = (remainingMs + 999) / 1000;
        String t = String.format("%02d:%02d", sec / 60, sec % 60);
        ring.set(totalMs == 0 ? 0 : 1f - remainingMs / (float) totalMs, t, MODES[mode], running);
        updateWindowTitle(t);
    }

    /** Thin progress bar for the daily study target. */
    private static class GoalBar extends JComponent {
        private static final long serialVersionUID = 1L;
        private float value;

        void set(float v) {
            value = v;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            g.setColor(UIStyle.TRACK);
            g.fillRoundRect(0, 0, w, h, h, h);
            if (value > 0) {
                g.setPaint(new GradientPaint(0, 0, UIStyle.BLUE, w, 0, value >= 1f ? UIStyle.GREEN : UIStyle.PURPLE));
                g.fillRoundRect(0, 0, Math.max(h, (int) (w * value)), h, h, h);
            }
            g.dispose();
        }
    }

    private static class Ring extends JComponent {
        private static final long serialVersionUID = 1L;
        private float progress;
        private String time = "25:00", label = "Focus";
        private boolean running;

        Ring() {
            setPreferredSize(new Dimension(340, 300));
            new Timer(50, e -> { if (running) repaint(); }).start();
        }

        void set(float p, String time, String label, boolean running) {
            this.progress = p;
            this.time = time;
            this.label = label;
            this.running = running;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            int d = Math.min(w, h) - 30;
            int x = (w - d) / 2, y = (h - d) / 2;
            if (running) {
                float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 380.0));
                g.setColor(Fx.alpha(UIStyle.BLUE, (int) (14 + 20 * pulse)));
                g.fill(new Ellipse2D.Float(x - 10 - 6 * pulse, y - 10 - 6 * pulse, d + 20 + 12 * pulse, d + 20 + 12 * pulse));
            }
            g.setStroke(new BasicStroke(16f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(UIStyle.TRACK);
            g.draw(new Ellipse2D.Float(x + 8, y + 8, d - 16, d - 16));
            g.setPaint(new GradientPaint(x, y, UIStyle.BLUE, x + d, y + d, UIStyle.PURPLE));
            g.draw(new Arc2D.Float(x + 8, y + 8, d - 16, d - 16, 90, -360 * progress, Arc2D.OPEN));
            g.setColor(UIStyle.TEXT);
            g.setFont(Fx.font(Font.BOLD, 54));
            g.drawString(time, (w - g.getFontMetrics().stringWidth(time)) / 2, h / 2 + 14);
            g.setColor(UIStyle.MUTED);
            g.setFont(Fx.font(Font.BOLD, 13));
            String l = label.toUpperCase();
            g.drawString(l, (w - g.getFontMetrics().stringWidth(l)) / 2, h / 2 + 46);
            g.dispose();
        }
    }
}
