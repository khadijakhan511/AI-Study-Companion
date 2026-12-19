package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import exception.StudentNotFoundException;
import service.AuthenticationService;

/** Split-screen sign-in / registration window with an animated illustration panel. */
public class LoginPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    /** Called after a successful sign-in. demo=true when the demo account was used. */
    public interface Listener { void onLogin(AuthenticationService.Account account, boolean demo); }

    private static final int FORM_WIDTH = 460;

    private final AuthenticationService auth;
    private final Listener listener;
    private final PageContainer forms = new PageContainer();
    private JPanel loginForm, registerForm;
    private JTextField loginId, regId, regName, regEmail;
    private JPasswordField loginPass, regPass, regPass2;
    private JLabel loginError, regError;
    private long born = System.currentTimeMillis();

    private Runnable onClose;

    public void setOnClose(Runnable onClose) { this.onClose = onClose; }

    public LoginPanel(AuthenticationService auth, Listener listener) {
        this.auth = auth;
        this.listener = listener;
        setLayout(new GridLayout(1, 2));
        add(new ArtPanel());
        add(buildRight());
        UIStyle.polish(this);
        javax.swing.Timer t = new javax.swing.Timer(40, e -> repaint());
        t.start();
    }

    private JPanel buildRight() {
        // The window is large, so the form keeps a comfortable width and sits in the middle of the white half.
        JPanel right = new JPanel(new java.awt.GridBagLayout());
        right.setBackground(Color.WHITE);
        loginForm = buildLogin();
        registerForm = buildRegister();
        forms.setBackground(Color.WHITE);
        forms.setPreferredSize(new Dimension(FORM_WIDTH, 600));
        forms.show(loginForm, PageContainer.Effect.FADE);
        java.awt.GridBagConstraints gc = new java.awt.GridBagConstraints();
        gc.fill = java.awt.GridBagConstraints.VERTICAL;
        gc.weighty = 1;
        gc.insets = new java.awt.Insets(40, 40, 30, 40);
        right.add(forms, gc);
        return right;
    }

    private JPanel column() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        return p;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Fx.font(Font.BOLD, 12));
        l.setForeground(UIStyle.TEXT);
        l.setAlignmentX(LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(14, 0, 6, 0));
        return l;
    }

    private <T extends javax.swing.JComponent> T full(T c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        c.setPreferredSize(new Dimension(300, 42));
        return c;
    }

    private JPanel buildLogin() {
        JPanel p = column();
        p.add(Box.createVerticalGlue());
        JLabel h = new JLabel("Welcome back");
        h.setFont(Fx.font(Font.BOLD, 30));
        h.setForeground(UIStyle.TEXT);
        h.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = new JLabel("Sign in to continue your study journey.");
        sub.setFont(UIStyle.BODY_FONT);
        sub.setForeground(UIStyle.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        p.add(h);
        p.add(Box.createVerticalStrut(6));
        p.add(sub);
        p.add(Box.createVerticalStrut(14));

        loginId = full(new JTextField());
        loginPass = full(new JPasswordField());
        p.add(label("Student ID"));
        p.add(loginId);
        p.add(label("Password"));
        p.add(loginPass);
        JCheckBox show = new JCheckBox("Show password");
        show.setOpaque(false);
        show.setFont(UIStyle.SMALL_FONT);
        show.setAlignmentX(LEFT_ALIGNMENT);
        char echo = loginPass.getEchoChar();
        show.addActionListener(e -> loginPass.setEchoChar(show.isSelected() ? (char) 0 : echo));
        p.add(Box.createVerticalStrut(6));
        p.add(show);

        loginError = new JLabel(" ");
        loginError.setForeground(UIStyle.RED);
        loginError.setFont(UIStyle.SMALL_FONT);
        loginError.setAlignmentX(LEFT_ALIGNMENT);
        p.add(Box.createVerticalStrut(8));
        p.add(loginError);
        p.add(Box.createVerticalStrut(8));

        JButton signIn = full(UIStyle.primaryButton("Sign In"));
        signIn.addActionListener(e -> doLogin());
        JButton demo = full(UIStyle.secondaryButton("Try the Demo Account"));
        demo.addActionListener(e -> doDemo());
        JButton create = full(UIStyle.ghostButton("New here? Create an account"));
        create.addActionListener(e -> forms.show(registerForm, PageContainer.Effect.SLIDE_LEFT));
        p.add(signIn);
        p.add(Box.createVerticalStrut(10));
        p.add(demo);
        p.add(Box.createVerticalStrut(10));
        p.add(create);
        p.add(Box.createVerticalGlue());
        loginPass.addActionListener(e -> doLogin());
        loginId.addActionListener(e -> loginPass.requestFocusInWindow());
        return p;
    }

    private JPanel buildRegister() {
        JPanel p = column();
        p.add(Box.createVerticalGlue());
        JLabel h = new JLabel("Create account");
        h.setFont(Fx.font(Font.BOLD, 30));
        h.setForeground(UIStyle.TEXT);
        h.setAlignmentX(LEFT_ALIGNMENT);
        p.add(h);
        p.add(Box.createVerticalStrut(2));
        regName = full(new JTextField());
        regId = full(new JTextField());
        regEmail = full(new JTextField());
        regPass = full(new JPasswordField());
        regPass2 = full(new JPasswordField());
        p.add(label("Full name"));
        p.add(regName);
        p.add(label("Student ID (used to sign in)"));
        p.add(regId);
        p.add(label("Email (optional)"));
        p.add(regEmail);
        p.add(label("Password"));
        p.add(regPass);
        p.add(label("Confirm password"));
        p.add(regPass2);
        regError = new JLabel(" ");
        regError.setForeground(UIStyle.RED);
        regError.setFont(UIStyle.SMALL_FONT);
        regError.setAlignmentX(LEFT_ALIGNMENT);
        p.add(Box.createVerticalStrut(8));
        p.add(regError);
        p.add(Box.createVerticalStrut(6));
        JButton create = full(UIStyle.primaryButton("Create Account"));
        create.addActionListener(e -> doRegister());
        JButton back = full(UIStyle.ghostButton("Already registered? Sign in"));
        back.addActionListener(e -> forms.show(loginForm, PageContainer.Effect.SLIDE_RIGHT));
        p.add(create);
        p.add(Box.createVerticalStrut(8));
        p.add(back);
        p.add(Box.createVerticalGlue());
        regPass2.addActionListener(e -> doRegister());
        return p;
    }

    private void doLogin() {
        try {
            AuthenticationService.Account a = auth.login(loginId.getText().trim(),
                    new String(loginPass.getPassword()));
            if (a == null) {
                loginError.setText("Incorrect password. Please try again.");
                shake(loginPass);
                return;
            }
            listener.onLogin(a, false);
            if (onClose != null) onClose.run();
        } catch (StudentNotFoundException ex) {
            loginError.setText(ex.getMessage());
            shake(loginId);
        }
    }

    private void doRegister() {
        try {
            if (!new String(regPass.getPassword()).equals(new String(regPass2.getPassword()))) {
                regError.setText("Passwords do not match.");
                shake(regPass2);
                return;
            }
            AuthenticationService.Account a = auth.register(regId.getText(), regName.getText(),
                    regEmail.getText(), new String(regPass.getPassword()));
            listener.onLogin(a, false);
            if (onClose != null) onClose.run();
        } catch (IllegalArgumentException ex) {
            regError.setText(ex.getMessage());
        } catch (IOException ex) {
            regError.setText("Could not save the account: " + ex.getMessage());
        }
    }

    private void doDemo() {
        try {
            if (!auth.exists("demo")) auth.register("demo", "Khadija Khan", "k.k@example.com", "demo123");
            listener.onLogin(auth.login("demo", "demo123"), true);
            if (onClose != null) onClose.run();
        } catch (IOException ex) {
            loginError.setText("Could not create the demo account: " + ex.getMessage());
        }
    }

    /** Small horizontal shake to signal an error. */
    private void shake(javax.swing.JComponent c) {
        final java.awt.Point origin = c.getLocation();
        Fx.animate(380, t -> {
            int dx = (int) (Math.sin(t * Math.PI * 6) * 8 * (1 - t));
            c.setLocation(origin.x + dx, origin.y);
        }, () -> c.setLocation(origin));
    }

    /** Left illustration panel with a slowly floating image and staggered feature lines. */
    private class ArtPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        ArtPanel() { setPreferredSize(new Dimension(510, 650)); }   // only a hint; the grid gives it half the window

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Fx.quality(g);
            int w = getWidth(), h = getHeight();
            long age = System.currentTimeMillis() - born;
            BufferedImage img = Fx.image("login_side.jpg");
            if (img != null) {
                double zoom = 1.04 + 0.03 * Math.sin(age / 2600.0);
                g.setClip(0, 0, w, h - 190);
                Fx.drawCover(g, img, 0, 0, w, h - 190, zoom);
                g.setClip(null);
            } else {
                g.setPaint(new GradientPaint(0, 0, UIStyle.NAVY, w, h, UIStyle.PURPLE));
                g.fillRect(0, 0, w, h);
            }
            g.setPaint(new GradientPaint(0, h - 290, new Color(32, 40, 120, 0), 0, h - 190, new Color(30, 38, 110)));
            g.fillRect(0, h - 290, w, 100);
            g.setPaint(new GradientPaint(0, h - 190, new Color(30, 38, 110), w, h, new Color(88, 66, 190)));
            g.fillRect(0, h - 190, w, 190);
            g.setColor(Color.WHITE);
            g.setFont(Fx.font(Font.BOLD, 30));
            String title = "Study smarter,\nnot harder.";
            int chars = (int) Math.min(title.length(), age / 40);
            String shown = title.substring(0, chars);
            int y = h - 138;
            for (String line : shown.split("\n", -1)) {
                g.drawString(line, 44, y);
                y += 38;
            }
            String[] feats = {"Rule-based performance analysis", "Personalised weekly study plans",
                    "Flashcards, goals & AI tutor"};
            g.setFont(Fx.font(Font.PLAIN, 14));
            for (int i = 0; i < feats.length; i++) {
                float a = Math.max(0f, Math.min(1f, (age - 1200 - i * 350) / 450f));
                g.setColor(Fx.alpha(new Color(220, 228, 255), (int) (255 * a)));
                g.fill(new RoundRectangle2D.Float(44, h - 66 + i * 22 + 3 + (1 - a) * 8, 8, 8, 8, 8));
                g.drawString(feats[i], 64, h - 57 + i * 22 + (1 - a) * 8);
            }
            g.dispose();
        }
    }
}
