package gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

import javax.swing.JPanel;
import javax.swing.JWindow;

/** Start-up splash: logo pop-in, animated progress bar, status text, fade-in / fade-out. */
public class SplashWindow extends JWindow {
    private static final long serialVersionUID = 1L;
    private static final String[] STEPS = {"Loading resources...", "Preparing workspace...",
            "Starting analysis engine...", "Almost ready..."};

    private float progress = 0f, logoScale = 0f;

    public SplashWindow() {
        setSize(560, 340);
        Fx.applyWindowIcon(this);
        setLocationRelativeTo(null);
        JPanel p = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Fx.quality(g);
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, new Color(36, 48, 140), w, h, new Color(124, 88, 240)));
                g.fillRect(0, 0, w, h);
                g.setColor(new Color(255, 255, 255, 22));
                g.fill(new Ellipse2D.Float(w - 220, -90, 330, 330));
                g.fill(new Ellipse2D.Float(-80, h - 140, 260, 260));
                BufferedImage logo = Fx.image("logo.png");
                int s = (int) (84 * Fx.easeOut(logoScale));
                if (logo != null) g.drawImage(logo, (w - s) / 2, 62 + (84 - s) / 2, s, s, null);
                g.setColor(Color.WHITE);
                g.setFont(Fx.font(Font.BOLD, 28));
                String t = "AI Study Companion";
                g.drawString(t, (w - g.getFontMetrics().stringWidth(t)) / 2, 192);
                g.setFont(Fx.font(Font.PLAIN, 13));
                g.setColor(new Color(225, 230, 255));
                String sub = "Smart Student Academic & Priority Performance Management";
                g.drawString(sub, (w - g.getFontMetrics().stringWidth(sub)) / 2, 216);
                g.setColor(new Color(255, 255, 255, 60));
                g.fill(new RoundRectangle2D.Float(90, 262, w - 180, 6, 6, 6));
                g.setColor(Color.WHITE);
                g.fill(new RoundRectangle2D.Float(90, 262, (w - 180) * progress, 6, 6, 6));
                g.setFont(Fx.font(Font.PLAIN, 11));
                g.setColor(new Color(225, 230, 255));
                g.drawString(STEPS[Math.min(STEPS.length - 1, (int) (progress * STEPS.length))], 90, 288);
                g.dispose();
            }
        };
        p.setPreferredSize(new Dimension(560, 340));
        setContentPane(p);
    }

    /** Shows the splash, runs ~1.8s of animation, fades out, then runs onDone. */
    public void run(Runnable onDone) {
        try {
            setOpacity(0f);
        } catch (Exception ignored) {
            // translucency unsupported: skip fade
        }
        setVisible(true);
        Fx.animate(1900, t -> {
            progress = t;
            logoScale = Math.min(1f, t * 3f);
            try {
                setOpacity(Math.min(1f, t * 6f));
            } catch (Exception ignored) {
                // ignore
            }
            repaint();
        }, () -> Fx.animate(300, t -> {
            try {
                setOpacity(1f - t);
            } catch (Exception ignored) {
                // ignore
            }
        }, () -> {
            dispose();
            onDone.run();
        }));
    }
}
