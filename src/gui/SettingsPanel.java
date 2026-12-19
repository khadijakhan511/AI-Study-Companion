package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import model.UserPreferences;
import service.StudyManager;
import util.AppConstants;

/** App settings: themes, sounds, study / timer preferences, data tools and the rule reference. */
public class SettingsPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final StudyManager manager;

    // study
    private final JSpinner hours = new JSpinner(new SpinnerNumberModel(2, 1, 12, 1));
    private final JComboBox<String> time = new JComboBox<>(new String[] {"Morning", "Afternoon", "Evening", "Night"});
    private final JCheckBox reminders = new JCheckBox("Show study reminders in the notification bell");
    private final JCheckBox deadlineAlerts = new JCheckBox("Alert me about due deadlines when the app starts");
    private final JSpinner dueSoon = new JSpinner(new SpinnerNumberModel(3, 1, 30, 1));
    // timer
    private final JSpinner focusMin = new JSpinner(new SpinnerNumberModel(25, 1, 120, 1));
    private final JSpinner shortBreak = new JSpinner(new SpinnerNumberModel(5, 1, 60, 1));
    private final JSpinner longBreak = new JSpinner(new SpinnerNumberModel(15, 1, 90, 1));
    private final JSpinner roundsLong = new JSpinner(new SpinnerNumberModel(4, 2, 8, 1));
    private final JCheckBox autoStart = new JCheckBox("Start the next round automatically");
    // sound
    private final JCheckBox soundOn = new JCheckBox("Enable sounds");
    private final JCheckBox clickOn = new JCheckBox("Click sounds");
    private final JComboBox<String> clickStyle = new JComboBox<>(SoundManager.CLICK_STYLES);
    private final JCheckBox alarmOn = new JCheckBox("Timer-finished alarm");
    private final JComboBox<String> alarmSound = new JComboBox<>(SoundManager.ALARM_SOUNDS);
    private final JSpinner alarmRepeats = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));
    private final JCheckBox quizOn = new JCheckBox("Quiz right / wrong sounds");
    private final JSlider volume = new JSlider(0, 100, 70);
    private final JLabel volumeLabel = new JLabel("70%");
    // theme
    private Theme selectedTheme = Theme.current();
    private final List<ThemeCard> themeCards = new ArrayList<>();

    public SettingsPanel(StudyManager manager) {
        this.manager = manager;
        setLayout(new BorderLayout());
        setBackground(UIStyle.BACKGROUND);
        JPanel page = Pages.root();

        CardLayout cards = new CardLayout();
        JPanel body = new JPanel(cards);
        body.setOpaque(false);
        body.add(buildAppearance(), "0");
        body.add(buildSound(), "1");
        body.add(buildStudy(), "2");
        body.add(buildData(), "3");
        PillTabs tabs = new PillTabs(new String[] {"Appearance", "Sound", "Study & Timer", "Data & Reports"},
                i -> cards.show(body, String.valueOf(i)));
        page.add(tabs, BorderLayout.NORTH);
        page.add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JLabel hint = UIStyle.muted("Appearance, sound and study changes are applied when you press Save.");
        footer.add(hint, BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton resetBtn = UIStyle.secondaryButton("Restore defaults");
        resetBtn.addActionListener(e -> restoreDefaults());
        JButton save = UIStyle.primaryButton("Save Settings");
        save.addActionListener(e -> save());
        buttons.add(resetBtn);
        buttons.add(save);
        footer.add(buttons, BorderLayout.EAST);
        page.add(footer, BorderLayout.SOUTH);
        add(page, BorderLayout.CENTER);

        loadFromPreferences(manager.getPreferences());
    }

    // ---------- tabs ----------

    private JPanel buildAppearance() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 14));
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel h = UIStyle.heading("Colour theme");
        h.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = UIStyle.muted("Pick a look for the whole app. Dark themes are easier on the eyes at night.");
        sub.setAlignmentX(LEFT_ALIGNMENT);
        head.add(h);
        head.add(javax.swing.Box.createVerticalStrut(5));
        head.add(sub);
        card.add(head, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 3, 16, 16));
        grid.setOpaque(false);
        for (Theme t : Theme.all()) {
            ThemeCard tc = new ThemeCard(t);
            themeCards.add(tc);
            grid.add(tc);
        }
        card.add(grid, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildSound() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 14));
        card.add(UIStyle.heading("Sounds"), BorderLayout.NORTH);

        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        for (JCheckBox c : new JCheckBox[] {soundOn, clickOn, alarmOn, quizOn}) c.setOpaque(false);

        soundOn.setAlignmentX(LEFT_ALIGNMENT);
        rows.add(soundOn);
        rows.add(javax.swing.Box.createVerticalStrut(14));

        JButton playClick = UIStyle.secondaryButton("Play");
        playClick.addActionListener(e -> {
            pushSoundSettings();
            if (warnIfSilent()) return;
            SoundManager.playClickPreview((String) clickStyle.getSelectedItem());
        });
        rows.add(soundRow(clickOn, clickStyle, null, playClick, null));

        JButton playAlarm = UIStyle.secondaryButton("Play");
        playAlarm.addActionListener(e -> {
            pushSoundSettings();
            if (warnIfSilent()) return;
            SoundManager.playAlarmPreview((String) alarmSound.getSelectedItem(), (Integer) alarmRepeats.getValue());
        });
        JButton stopAlarm = UIStyle.ghostButton("Stop");
        stopAlarm.addActionListener(e -> SoundManager.stopAlarm());
        JPanel repeat = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        repeat.setOpaque(false);
        repeat.add(UIStyle.muted("Repeat"));
        repeat.add(alarmRepeats);
        repeat.add(UIStyle.muted("times"));
        rows.add(soundRow(alarmOn, alarmSound, repeat, playAlarm, stopAlarm));

        JButton playQuiz = UIStyle.secondaryButton("Play");
        playQuiz.addActionListener(e -> {
            pushSoundSettings();
            if (warnIfSilent()) return;
            SoundManager.playCorrect();
            javax.swing.Timer t = new javax.swing.Timer(450, ev -> SoundManager.playWrong());
            t.setRepeats(false);
            t.start();
        });
        rows.add(soundRow(quizOn, null, null, playQuiz, null));

        JPanel vol = new JPanel(new BorderLayout(14, 0));
        vol.setOpaque(false);
        vol.setAlignmentX(LEFT_ALIGNMENT);
        vol.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        JLabel vl = new JLabel("Volume");
        vl.setFont(Fx.font(Font.BOLD, 13));
        vl.setForeground(UIStyle.TEXT);
        vl.setPreferredSize(new Dimension(190, 30));
        volume.setOpaque(false);
        volume.addChangeListener(e -> volumeLabel.setText(volume.getValue() + "%"));
        volumeLabel.setFont(Fx.font(Font.BOLD, 13));
        volumeLabel.setForeground(UIStyle.BLUE);
        volumeLabel.setPreferredSize(new Dimension(46, 30));
        vol.add(vl, BorderLayout.WEST);
        vol.add(volume, BorderLayout.CENTER);
        vol.add(volumeLabel, BorderLayout.EAST);
        rows.add(javax.swing.Box.createVerticalStrut(6));
        rows.add(vol);

        if (!SoundManager.isAudioAvailable()) {
            rows.add(javax.swing.Box.createVerticalStrut(10));
            JLabel warn = new JLabel("No audio output was found on this computer, so sounds will stay silent.");
            warn.setForeground(UIStyle.ORANGE);
            warn.setFont(UIStyle.BODY_FONT);
            warn.setAlignmentX(LEFT_ALIGNMENT);
            rows.add(warn);
        }
        card.add(rows, BorderLayout.CENTER);

        soundOn.addActionListener(e -> {
            boolean on = soundOn.isSelected();
            for (JComponent c : new JComponent[] {clickOn, clickStyle, alarmOn, alarmSound, alarmRepeats, quizOn,
                    volume}) {
                c.setEnabled(on);
            }
        });
        return card;
    }

    /** One line: check box | optional combo | optional extra | buttons. */
    private JPanel soundRow(JCheckBox check, JComboBox<String> combo, JPanel extra, JButton play, JButton stop) {
        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        check.setPreferredSize(new Dimension(190, 30));
        check.setFont(Fx.font(Font.BOLD, 13));
        row.add(check, BorderLayout.WEST);
        JPanel mid = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 3));
        mid.setOpaque(false);
        if (combo != null) {
            combo.setPreferredSize(new Dimension(180, 34));
            mid.add(combo);
        }
        if (extra != null) mid.add(extra);
        row.add(mid, BorderLayout.CENTER);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 3));
        btns.setOpaque(false);
        btns.add(play);
        if (stop != null) btns.add(stop);
        row.add(btns, BorderLayout.EAST);
        row.setBorder(new EmptyBorder(0, 0, 4, 0));
        return row;
    }

    private JPanel buildStudy() {
        JPanel grid = new JPanel(new GridLayout(1, 2, 18, 0));
        grid.setOpaque(false);

        JPanel prefs = UIStyle.card();
        prefs.setLayout(new BorderLayout(0, 14));
        prefs.add(UIStyle.heading("Study preferences"), BorderLayout.NORTH);
        JPanel f = new JPanel();
        f.setOpaque(false);
        f.setLayout(new BoxLayout(f, BoxLayout.Y_AXIS));
        f.add(Pages.field("Daily study target (hours)", hours));
        f.add(javax.swing.Box.createVerticalStrut(14));
        f.add(Pages.field("Preferred study time", time));
        f.add(javax.swing.Box.createVerticalStrut(14));
        f.add(Pages.field("\"Due soon\" window for deadlines (days)", dueSoon));
        f.add(javax.swing.Box.createVerticalStrut(14));
        for (JCheckBox c : new JCheckBox[] {reminders, deadlineAlerts, autoStart}) {
            c.setOpaque(false);
            c.setAlignmentX(LEFT_ALIGNMENT);
        }
        f.add(reminders);
        f.add(javax.swing.Box.createVerticalStrut(6));
        f.add(deadlineAlerts);
        prefs.add(f, BorderLayout.CENTER);

        JPanel timer = UIStyle.card();
        timer.setLayout(new BorderLayout(0, 14));
        timer.add(UIStyle.heading("Focus timer"), BorderLayout.NORTH);
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(Pages.field("Focus length (minutes)", focusMin));
        t.add(javax.swing.Box.createVerticalStrut(14));
        t.add(Pages.field("Short break (minutes)", shortBreak));
        t.add(javax.swing.Box.createVerticalStrut(14));
        t.add(Pages.field("Long break (minutes)", longBreak));
        t.add(javax.swing.Box.createVerticalStrut(14));
        t.add(Pages.field("Focus rounds before a long break", roundsLong));
        t.add(javax.swing.Box.createVerticalStrut(14));
        t.add(autoStart);
        timer.add(t, BorderLayout.CENTER);

        grid.add(prefs);
        grid.add(timer);
        return grid;
    }

    private JPanel buildData() {
        JPanel grid = new JPanel(new GridLayout(1, 2, 18, 0));
        grid.setOpaque(false);
        grid.add(buildDataTools());
        grid.add(buildRules());
        return grid;
    }

    private JPanel buildDataTools() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(UIStyle.heading("Data & reports"), BorderLayout.NORTH);
        JPanel b = new JPanel();
        b.setOpaque(false);
        b.setLayout(new BoxLayout(b, BoxLayout.Y_AXIS));
        JButton export = UIStyle.secondaryButton("Generate / export performance report");
        export.addActionListener(e -> ReportDialog.open(this, manager));
        JButton demo = UIStyle.secondaryButton("Load demo data");
        demo.addActionListener(e -> demo());
        JButton reset = UIStyle.dangerButton("Delete all my data");
        reset.addActionListener(e -> reset());
        for (JButton x : new JButton[] {export, demo, reset}) {
            x.setAlignmentX(LEFT_ALIGNMENT);
            x.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            b.add(x);
            b.add(javax.swing.Box.createVerticalStrut(10));
        }
        card.add(b, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildRules() {
        JPanel card = UIStyle.card();
        card.setLayout(new BorderLayout(0, 10));
        card.add(UIStyle.heading("How performance is classified"), BorderLayout.NORTH);
        JPanel rows = new JPanel(new GridLayout(4, 1, 0, 6));
        rows.setOpaque(false);
        rows.add(rule("Below " + (int) AppConstants.HIGH_PRIORITY_LIMIT + "%", "Weak - High priority (" + AppConstants.HIGH_PRIORITY_MINUTES + " min)", UIStyle.RED));
        rows.add(rule((int) AppConstants.HIGH_PRIORITY_LIMIT + "-" + ((int) AppConstants.MEDIUM_PRIORITY_LIMIT - 1) + "%", "Developing - Medium (" + AppConstants.MEDIUM_PRIORITY_MINUTES + " min)", UIStyle.ORANGE));
        rows.add(rule((int) AppConstants.MEDIUM_PRIORITY_LIMIT + "-" + ((int) AppConstants.GOOD_LEVEL_LIMIT - 1) + "%", "Good - Low (" + AppConstants.LOW_PRIORITY_MINUTES + " min)", UIStyle.BLUE));
        rows.add(rule((int) AppConstants.GOOD_LEVEL_LIMIT + "%+", "Strong - Low (" + AppConstants.LOW_PRIORITY_MINUTES + " min)", UIStyle.GREEN));
        card.add(rows, BorderLayout.CENTER);
        return card;
    }

    private JPanel rule(String range, String text, Color c) {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        JLabel chip = UIStyle.chip(range, c);
        chip.setPreferredSize(new Dimension(90, 26));
        JPanel cw = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        cw.setOpaque(false);
        cw.setPreferredSize(new Dimension(104, 28));
        cw.add(chip);
        p.add(cw, BorderLayout.WEST);
        p.add(UIStyle.muted(text), BorderLayout.CENTER);
        return p;
    }

    // ---------- load / save ----------

    private void loadFromPreferences(UserPreferences p) {
        hours.setValue(p.getDailyTargetHours());
        time.setSelectedItem(p.getPreferredStudyTime());
        reminders.setSelected(p.isNotificationsEnabled());
        deadlineAlerts.setSelected(p.isDeadlineAlerts());
        dueSoon.setValue(p.getDueSoonDays());
        focusMin.setValue(p.getFocusMinutes());
        shortBreak.setValue(p.getShortBreakMinutes());
        longBreak.setValue(p.getLongBreakMinutes());
        roundsLong.setValue(p.getRoundsBeforeLongBreak());
        autoStart.setSelected(p.isAutoStartNext());
        soundOn.setSelected(p.isSoundEnabled());
        clickOn.setSelected(p.isClickSounds());
        clickStyle.setSelectedItem(p.getClickStyle());
        alarmOn.setSelected(p.isAlarmEnabled());
        alarmSound.setSelectedItem(p.getAlarmSound());
        alarmRepeats.setValue(p.getAlarmRepeats());
        quizOn.setSelected(p.isQuizSounds());
        volume.setValue(p.getVolume());
        volumeLabel.setText(p.getVolume() + "%");
        selectedTheme = Theme.byName(p.getTheme());
        for (ThemeCard c : themeCards) c.repaint();
        boolean on = p.isSoundEnabled();
        for (JComponent c : new JComponent[] {clickOn, clickStyle, alarmOn, alarmSound, alarmRepeats, quizOn, volume}) {
            c.setEnabled(on);
        }
    }

    private void restoreDefaults() {
        loadFromPreferences(new UserPreferences(manager.getCurrentStudent().getUserId(), 2, "Evening", true));
        ToastManager.info(this, "Defaults loaded - press Save Settings to keep them");
    }

    /** Pushes the values currently shown in the sound tab to the sound engine (used by the Play buttons). */
    private void pushSoundSettings() {
        SoundManager.configure(soundOn.isSelected(), clickOn.isSelected(), alarmOn.isSelected(), quizOn.isSelected(),
                volume.getValue(), (Integer) alarmRepeats.getValue(), (String) clickStyle.getSelectedItem(),
                (String) alarmSound.getSelectedItem());
    }

    private boolean warnIfSilent() {
        if (!soundOn.isSelected()) {
            ToastManager.info(this, "Sounds are switched off - tick \"Enable sounds\" first");
            return true;
        }
        return false;
    }

    private void save() {
        UserPreferences p = manager.getPreferences();
        p.setDailyTargetHours((Integer) hours.getValue());
        p.setPreferredStudyTime((String) time.getSelectedItem());
        p.setNotificationsEnabled(reminders.isSelected());
        p.setDeadlineAlerts(deadlineAlerts.isSelected());
        p.setDueSoonDays((Integer) dueSoon.getValue());
        p.setFocusMinutes((Integer) focusMin.getValue());
        p.setShortBreakMinutes((Integer) shortBreak.getValue());
        p.setLongBreakMinutes((Integer) longBreak.getValue());
        p.setRoundsBeforeLongBreak((Integer) roundsLong.getValue());
        p.setAutoStartNext(autoStart.isSelected());
        p.setSoundEnabled(soundOn.isSelected());
        p.setClickSounds(clickOn.isSelected());
        p.setClickStyle((String) clickStyle.getSelectedItem());
        p.setAlarmEnabled(alarmOn.isSelected());
        p.setAlarmSound((String) alarmSound.getSelectedItem());
        p.setAlarmRepeats((Integer) alarmRepeats.getValue());
        p.setQuizSounds(quizOn.isSelected());
        p.setVolume(volume.getValue());
        MainDashboard.applySoundPreferences(p);

        boolean themeChanged = !selectedTheme.name.equals(Theme.current().name);
        p.setTheme(selectedTheme.name);
        Pages.save(this, manager);
        if (themeChanged) {
            java.awt.Window w = SwingUtilities.getWindowAncestor(this);
            if (w instanceof MainDashboard) {
                ((MainDashboard) w).changeTheme(selectedTheme);
                return;
            }
        }
        ToastManager.success(this, "Settings saved");
    }

    private void demo() {
        boolean ok = Dialogs.confirm(this, "Load demo data?", "Your current data will be replaced with the demo dataset.",
                Dialogs.Kind.WARNING, "Load demo data", "Cancel");
        if (!ok) return;
        manager.loadSampleData();
        Pages.save(this, manager);
        ToastManager.success(this, "Demo data loaded");
    }

    private void reset() {
        boolean ok = Dialogs.confirm(this, "Delete all data?", "This permanently deletes all subjects, results, plans, "
                + "goals, deadlines, quiz questions and flashcards for this account. This cannot be undone.",
                Dialogs.Kind.DANGER, "Delete everything", "Cancel");
        if (!ok) return;
        manager.resetAllData();
        Pages.save(this, manager);
        ToastManager.info(this, "All data deleted");
    }

    // ---------- theme card ----------

    private final class ThemeCard extends JComponent {
        private static final long serialVersionUID = 1L;
        private final Theme theme;
        private boolean hover;

        ThemeCard(Theme theme) {
            this.theme = theme;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(220, 150));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    selectedTheme = ThemeCard.this.theme;
                    for (ThemeCard c : themeCards) c.repaint();
                }

                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }

                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            boolean on = selectedTheme == theme;
            g.setColor(on ? Fx.alpha(UIStyle.BLUE, 22) : (hover ? UIStyle.SURFACE_ALT : UIStyle.SURFACE));
            g.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 16, 16));
            g.setStroke(new BasicStroke(on ? 2.2f : 1f));
            g.setColor(on ? UIStyle.BLUE : UIStyle.BORDER);
            g.draw(new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 16, 16));

            // miniature of the app: sidebar, page, two cards, accent bar
            int px = 14, py = 14, pw = w - 28, ph = h - 70;
            g.setColor(theme.background);
            g.fill(new RoundRectangle2D.Float(px, py, pw, ph, 10, 10));
            g.setPaint(new java.awt.GradientPaint(px, py, theme.sidebarTop, px, py + ph, theme.sidebarBottom));
            g.fill(new RoundRectangle2D.Float(px, py, pw * 0.24f, ph, 10, 10));
            g.fillRect(px + (int) (pw * 0.24f) - 8, py, 8, ph);
            g.setColor(theme.accent);
            g.fill(new RoundRectangle2D.Float(px + 6, py + 12, pw * 0.24f - 12, 7, 6, 6));
            g.setColor(Fx.alpha(Color.WHITE, 70));
            g.fill(new RoundRectangle2D.Float(px + 6, py + 26, pw * 0.24f - 12, 5, 5, 5));
            g.fill(new RoundRectangle2D.Float(px + 6, py + 36, pw * 0.24f - 12, 5, 5, 5));
            int cx = px + (int) (pw * 0.24f) + 8, cw2 = (pw - (int) (pw * 0.24f) - 24) / 2;
            g.setColor(theme.surface);
            g.fill(new RoundRectangle2D.Float(cx, py + 10, cw2, ph - 20, 8, 8));
            g.fill(new RoundRectangle2D.Float(cx + cw2 + 8, py + 10, cw2, ph - 20, 8, 8));
            g.setColor(theme.border);
            g.draw(new RoundRectangle2D.Float(cx, py + 10, cw2, ph - 20, 8, 8));
            g.draw(new RoundRectangle2D.Float(cx + cw2 + 8, py + 10, cw2, ph - 20, 8, 8));
            g.setColor(theme.accent);
            g.fill(new RoundRectangle2D.Float(cx + 7, py + 20, cw2 - 14, 6, 6, 6));
            g.setColor(theme.accent2);
            g.fill(new RoundRectangle2D.Float(cx + cw2 + 15, py + 20, (cw2 - 14) * 0.6f, 6, 6, 6));
            g.setColor(theme.track);
            g.fill(new RoundRectangle2D.Float(cx + 7, py + 34, cw2 - 14, 5, 5, 5));
            g.fill(new RoundRectangle2D.Float(cx + cw2 + 15, py + 34, cw2 - 14, 5, 5, 5));

            g.setFont(Fx.font(Font.BOLD, 14));
            g.setColor(UIStyle.TEXT);
            g.drawString(theme.name, 16, h - 32);
            g.setFont(Fx.font(Font.PLAIN, 11));
            g.setColor(UIStyle.MUTED);
            g.drawString(theme.description, 16, h - 14);
            if (on) {
                int cxk = w - 30, cyk = h - 33;
                g.setColor(UIStyle.BLUE);
                g.fillOval(cxk, cyk, 20, 20);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[] {cxk + 5, cxk + 9, cxk + 15}, new int[] {cyk + 10, cyk + 14, cyk + 6}, 3);
            }
            g.dispose();
        }
    }
}
