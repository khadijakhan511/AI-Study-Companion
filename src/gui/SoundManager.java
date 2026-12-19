package gui;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Toolkit;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JTabbedPane;

/**
 * All application sounds. Nothing is loaded from disk: every tone is synthesised here (16-bit mono PCM), so the
 * project needs no audio files. Playback never throws - if the machine has no audio device the calls are silent.
 */
public final class SoundManager {
    public static final String[] CLICK_STYLES = {"Soft tick", "Pop", "Wood block", "Bubble"};
    public static final String[] ALARM_SOUNDS = {"Soft chime", "Bell", "Digital beep", "Gentle melody",
            "Rising tones", "Classic alarm"};

    private static final float RATE = 44100f;
    private static final AudioFormat FORMAT = new AudioFormat(RATE, 16, 1, true, false);
    private static final ExecutorService PLAYER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sound-player");
        t.setDaemon(true);
        return t;
    });

    // ---- settings (set from UserPreferences) ----
    private static volatile boolean enabled = true;
    private static volatile boolean clicks = true;
    private static volatile boolean alarm = true;
    private static volatile boolean quizSounds = true;
    private static volatile int volume = 70;              // 0..100
    private static volatile int alarmRepeats = 3;         // 1..5
    private static volatile String clickStyle = CLICK_STYLES[0];
    private static volatile String alarmSound = ALARM_SOUNDS[0];

    private static volatile long lastClick;
    private static volatile Clip alarmClip;
    private static boolean installed;
    private static volatile Boolean audioAvailable;

    private SoundManager() { }

    // ---------- configuration ----------

    public static void configure(boolean enabled, boolean clicks, boolean alarm, boolean quizSounds, int volume,
                                 int alarmRepeats, String clickStyle, String alarmSound) {
        SoundManager.enabled = enabled;
        SoundManager.clicks = clicks;
        SoundManager.alarm = alarm;
        SoundManager.quizSounds = quizSounds;
        SoundManager.volume = Math.max(0, Math.min(100, volume));
        SoundManager.alarmRepeats = Math.max(1, Math.min(5, alarmRepeats));
        SoundManager.clickStyle = Arrays.asList(CLICK_STYLES).contains(clickStyle) ? clickStyle : CLICK_STYLES[0];
        SoundManager.alarmSound = Arrays.asList(ALARM_SOUNDS).contains(alarmSound) ? alarmSound : ALARM_SOUNDS[0];
    }

    /** True when the machine has an audio output the JVM can open. */
    public static boolean isAudioAvailable() {
        if (audioAvailable == null) {
            boolean ok;
            try {
                ok = AudioSystem.getMixerInfo().length > 0 && AudioSystem.isLineSupported(
                        new javax.sound.sampled.DataLine.Info(Clip.class, FORMAT));
            } catch (Throwable t) {
                ok = false;
            }
            audioAvailable = ok;
        }
        return audioAvailable;
    }

    // ---------- public play API ----------

    /** Plays the click sound for the chosen style (respects the master and click switches). */
    public static void playClick() {
        if (!enabled || !clicks) return;
        long now = System.currentTimeMillis();
        if (now - lastClick < 45) return;
        lastClick = now;
        play(clickSamples(clickStyle), 0.55f);
    }

    /** Timer finished. Repeats the chosen alarm sound; any later click stops it. */
    public static void playAlarm() {
        if (!enabled || !alarm) return;
        playAlarmPreview(alarmSound, alarmRepeats);
    }

    /** Plays an alarm even when switched off (used by the Test button in Settings). */
    public static void playAlarmPreview(String sound, int repeats) {
        stopAlarm();
        double[] one = alarmSamples(sound);
        int gap = (int) (RATE * 0.35);
        double[] all = new double[(one.length + gap) * Math.max(1, repeats)];
        for (int r = 0; r < repeats; r++) System.arraycopy(one, 0, all, r * (one.length + gap), one.length);
        playClip(all, 0.9f, true);
    }

    public static void playClickPreview(String style) { play(clickSamples(style), 0.55f); }

    public static void stopAlarm() {
        Clip c = alarmClip;
        alarmClip = null;
        if (c != null) {
            try {
                c.stop();
                c.close();
            } catch (Throwable ignored) {
                // already closed
            }
        }
    }

    public static boolean isAlarmPlaying() {
        Clip c = alarmClip;
        return c != null && c.isRunning();
    }

    /** Quiz answer feedback. */
    public static void playCorrect() {
        if (enabled && quizSounds) play(concat(tone(660, 0.09, 0.5, 14), tone(880, 0.16, 0.5, 9)), 0.8f);
    }

    public static void playWrong() {
        if (enabled && quizSounds) play(concat(tone(300, 0.12, 0.55, 8), tone(210, 0.24, 0.55, 5)), 0.8f);
    }

    /** Quiz finished; the tune depends on the score. */
    public static void playFinish(boolean good) {
        if (!enabled || !quizSounds) return;
        if (good) {
            play(concat(tone(523, 0.12, 0.5, 8), tone(659, 0.12, 0.5, 8), tone(784, 0.12, 0.5, 8),
                    tone(1047, 0.40, 0.5, 5)), 0.85f);
        } else {
            play(concat(tone(392, 0.16, 0.5, 6), tone(349, 0.16, 0.5, 6), tone(294, 0.38, 0.5, 4)), 0.8f);
        }
    }

    /** Short two-note notification (deadline reminders etc.). */
    public static void playNotify() {
        if (enabled && alarm) play(concat(tone(784, 0.1, 0.45, 10), tone(988, 0.2, 0.45, 7)), 0.8f);
    }

    // ---------- global click hook ----------

    /** Plays the click sound for every press on a button, combo box, tab or other hand-cursor control. */
    public static synchronized void installGlobalClickSounds() {
        if (installed) return;
        installed = true;
        Toolkit.getDefaultToolkit().addAWTEventListener(ev -> {
            if (!(ev instanceof MouseEvent) || ev.getID() != MouseEvent.MOUSE_PRESSED) return;
            MouseEvent me = (MouseEvent) ev;
            if (me.getButton() != MouseEvent.BUTTON1 || !(me.getSource() instanceof Component)) return;
            Component c = (Component) me.getSource();
            if (alarmClip != null) stopAlarm();   // any click silences a ringing alarm
            if (!c.isEnabled() || !c.isShowing()) return;
            if (c instanceof AbstractButton || c instanceof JComboBox || c instanceof JTabbedPane
                    || (c.isCursorSet() && c.getCursor().getType() == Cursor.HAND_CURSOR)) {
                playClick();
            }
        }, AWTEvent.MOUSE_EVENT_MASK);
    }

    // ---------- playback ----------

    private static void play(double[] samples, float gain) { playClip(samples, gain, false); }

    private static void playClip(double[] samples, float gain, boolean isAlarm) {
        if (volume <= 0) return;
        final double scale = gain * volume / 100.0;
        PLAYER.execute(() -> {
            try {
                byte[] pcm = toPcm(samples, scale);
                Clip clip = AudioSystem.getClip();
                clip.open(FORMAT, pcm, 0, pcm.length);
                clip.addLineListener(e -> {
                    if (e.getType() == LineEvent.Type.STOP) {
                        clip.close();
                        if (alarmClip == clip) alarmClip = null;
                    }
                });
                if (isAlarm) alarmClip = clip;
                clip.start();
            } catch (Throwable t) {
                audioAvailable = Boolean.FALSE;   // no device / line busy: stay silent
            }
        });
    }

    private static byte[] toPcm(double[] s, double scale) {
        byte[] out = new byte[s.length * 2];
        for (int i = 0; i < s.length; i++) {
            int v = (int) Math.round(Math.max(-1, Math.min(1, s[i] * scale)) * 32000);
            out[2 * i] = (byte) (v & 0xff);
            out[2 * i + 1] = (byte) ((v >> 8) & 0xff);
        }
        return out;
    }

    // ---------- synthesis ----------

    /** Sine tone with a short attack and exponential decay. decay = how fast it fades (higher = shorter). */
    private static double[] tone(double freq, double seconds, double amp, double decay) {
        return tone(freq, seconds, amp, decay, 0, 0);
    }

    /** harmonic2/harmonic3 = relative level of the 2nd/3rd overtone (gives bells and woods their character). */
    private static double[] tone(double freq, double seconds, double amp, double decay, double harmonic2,
                                 double harmonic3) {
        int n = (int) (RATE * seconds);
        double[] out = new double[n];
        int attack = Math.max(1, (int) (RATE * 0.004));
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE;
            double env = Math.exp(-decay * t / seconds) * Math.min(1.0, i / (double) attack);
            double v = Math.sin(2 * Math.PI * freq * t) + harmonic2 * Math.sin(2 * Math.PI * freq * 2 * t)
                    + harmonic3 * Math.sin(2 * Math.PI * freq * 3 * t);
            out[i] = amp * env * v / (1 + harmonic2 + harmonic3);
        }
        return out;
    }

    private static double[] square(double freq, double seconds, double amp) {
        int n = (int) (RATE * seconds);
        double[] out = new double[n];
        int edge = (int) (RATE * 0.006);
        for (int i = 0; i < n; i++) {
            double v = Math.sin(2 * Math.PI * freq * i / RATE) >= 0 ? 1 : -1;
            double env = Math.min(1.0, Math.min(i, n - i) / (double) edge);
            out[i] = amp * 0.55 * v * env;
        }
        return out;
    }

    private static double[] silence(double seconds) { return new double[(int) (RATE * seconds)]; }

    private static double[] concat(double[]... parts) {
        int n = 0;
        for (double[] p : parts) n += p.length;
        double[] out = new double[n];
        int pos = 0;
        for (double[] p : parts) {
            System.arraycopy(p, 0, out, pos, p.length);
            pos += p.length;
        }
        return out;
    }

    private static double[] clickSamples(String style) {
        switch (style) {
            case "Pop": {
                int n = (int) (RATE * 0.07);
                double[] out = new double[n];
                for (int i = 0; i < n; i++) {
                    double t = i / (double) RATE;
                    double f = 900 - 6000 * t;      // quick downward sweep
                    out[i] = 0.7 * Math.exp(-55 * t) * Math.sin(2 * Math.PI * Math.max(180, f) * t);
                }
                return out;
            }
            case "Wood block":
                return tone(1250, 0.06, 1.3, 14, 0.5, 0.25);
            case "Bubble": {
                int n = (int) (RATE * 0.11);
                double[] out = new double[n];
                for (int i = 0; i < n; i++) {
                    double t = i / (double) RATE;
                    double f = 420 + 2600 * t;      // quick upward sweep
                    out[i] = 0.6 * Math.exp(-26 * t) * Math.sin(2 * Math.PI * f * t);
                }
                return out;
            }
            default:
                return tone(1800, 0.03, 1.2, 6);
        }
    }

    private static double[] alarmSamples(String sound) {
        switch (sound) {
            case "Bell":
                return concat(tone(880, 1.1, 0.7, 5, 0.55, 0.3), silence(0.1), tone(660, 1.1, 0.7, 5, 0.55, 0.3));
            case "Digital beep": {
                double[] b = square(1568, 0.11, 0.8);
                double[] s = silence(0.08);
                return concat(b, s, b, s, b, s, square(1568, 0.22, 0.8));
            }
            case "Gentle melody":
                return concat(tone(523, 0.28, 0.6, 3.5, 0.2, 0), tone(659, 0.28, 0.6, 3.5, 0.2, 0),
                        tone(784, 0.28, 0.6, 3.5, 0.2, 0), tone(659, 0.28, 0.6, 3.5, 0.2, 0),
                        tone(1047, 0.7, 0.6, 3.5, 0.2, 0));
            case "Rising tones":
                return concat(tone(440, 0.2, 0.6, 3), tone(554, 0.2, 0.6, 3), tone(659, 0.2, 0.6, 3),
                        tone(880, 0.55, 0.6, 3));
            case "Classic alarm": {
                double[] hi = square(1175, 0.16, 0.8), lo = square(880, 0.16, 0.8);
                return concat(hi, lo, hi, lo, hi, lo, hi, lo);
            }
            default: // Soft chime
                return concat(tone(1046, 0.5, 0.6, 5, 0.25, 0.1), tone(1318, 0.5, 0.6, 5, 0.25, 0.1),
                        tone(1568, 0.9, 0.6, 5, 0.25, 0.1));
        }
    }

    /** Name -> short description, used by the Settings page. */
    public static Map<String, String> alarmDescriptions() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Soft chime", "Three gentle rising notes");
        m.put("Bell", "Deep two-tone bell");
        m.put("Digital beep", "Short electronic beeps");
        m.put("Gentle melody", "A calm little tune");
        m.put("Rising tones", "Climbing scale, hard to miss");
        m.put("Classic alarm", "Old-school two-tone alarm");
        return m;
    }

    public static List<String> clickStyles() { return Arrays.asList(CLICK_STYLES); }
}
