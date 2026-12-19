package gui;

import java.awt.Dimension;

import javax.swing.JFrame;
import javax.swing.WindowConstants;

import service.AuthenticationService;
import util.AppConstants;

/** Window that hosts the sign-in / registration panel. It has the same size as the main window. */
public class LoginFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    public LoginFrame(AuthenticationService auth, LoginPanel.Listener listener) {
        super("AI Study Companion - Sign in");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        LoginPanel panel = new LoginPanel(auth, listener);
        panel.setOnClose(this::dispose);
        setContentPane(panel);
        setSize(AppConstants.WINDOW_WIDTH, AppConstants.WINDOW_HEIGHT);   // same as MainDashboard
        setMinimumSize(new Dimension(AppConstants.WINDOW_MIN_WIDTH, AppConstants.WINDOW_MIN_HEIGHT));
        setResizable(true);
        setLocationRelativeTo(null);
        Fx.applyWindowIcon(this);
    }
}
