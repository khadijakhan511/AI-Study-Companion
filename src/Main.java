import java.awt.Insets;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.swing.JOptionPane;
import gui.Dialogs;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import gui.Fx;
import gui.LoginFrame;
import gui.MainDashboard;
import gui.SoundManager;
import gui.SplashWindow;
import gui.Theme;
import model.Student;
import service.AuthenticationService;
import service.StudyManager;
import storage.ExtraRepository;
import storage.TextFileRepository;

/** Entry point: splash -> sign-in -> main dashboard (and back again on sign-out). */
public class Main {
    private static final Path DATA = Paths.get("data");

    public static void main(String[] args) {
        Theme.setLookAndFeelInstaller(Main::installLookAndFeel);
        installLookAndFeel();
        SoundManager.installGlobalClickSounds();
        // dialogs that have no parent window (startup errors etc.) use this hidden owner, so they show the app icon
        // instead of the default Java cup
        javax.swing.JFrame owner = new javax.swing.JFrame();
        Fx.applyWindowIcon(owner);
        JOptionPane.setRootFrame(owner);
        SwingUtilities.invokeLater(() -> new SplashWindow().run(Main::showLogin));
    }

    /** Uses FlatLaf when its jar is on the classpath, otherwise falls back to Nimbus. */
    private static void installLookAndFeel() {
        try {
            Class<?> c = Class.forName(Theme.current().dark ? "com.formdev.flatlaf.FlatDarkLaf"
                    : "com.formdev.flatlaf.FlatLightLaf");
            UIManager.setLookAndFeel((LookAndFeel) c.getDeclaredConstructor().newInstance());
        } catch (Throwable t) {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception ignored) {
                // default look and feel
            }
        }
        UIManager.put("defaultFont", Fx.font(java.awt.Font.PLAIN, 13));
        UIManager.put("Component.arc", 12);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 11);
        UIManager.put("ScrollBar.showButtons", false);
    }

    private static void showLogin() {
        Theme.apply(Theme.CLASSIC);   // the sign-in screen always uses the default look
        try {
            AuthenticationService auth = new AuthenticationService(DATA);
            LoginFrame login = new LoginFrame(auth, Main::launch);
            login.setVisible(true);
        } catch (IOException e) {
            Dialogs.message(null, "Could not open the data folder: " + e.getMessage(),
                    "Startup error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void launch(AuthenticationService.Account account, boolean demo) {
        try {
            Path dir = DATA.resolve(account.id.replaceAll("[^A-Za-z0-9_.-]", "_"));
            TextFileRepository repo = new TextFileRepository(dir);
            Student student = new Student(account.id, account.name, account.email, "", "");
            StudyManager manager = new StudyManager(student, repo);
            manager.setExtraRepository(new ExtraRepository(dir));
            manager.setDataDirectory(dir);
            gui.Avatar.setPhoto(storage.ProfilePhotoStore.load(dir));   // this student's profile picture (or none)
            try {
                manager.loadAll();
            } catch (IOException ex) {
                Dialogs.message(null, "Saved data could not be fully loaded; starting fresh.\n"
                        + ex.getMessage(), "Load problem", JOptionPane.WARNING_MESSAGE);
            }
            if (demo && manager.getAssessments().isEmpty() && manager.getCurrentStudent().getSubjects().isEmpty()) {
                manager.loadSampleData();
                manager.saveAll();
            } else if (demo && manager.getDeadlines().isEmpty() && manager.getQuizQuestions().isEmpty()
                    && !manager.getCurrentStudent().getSubjects().isEmpty()) {
                manager.seedDemoExtras();   // demo accounts created before deadlines / quizzes existed
                manager.saveAll();
            }
            // this student's saved look and sounds
            Theme.apply(Theme.byName(manager.getPreferences().getTheme()));
            MainDashboard.applySoundPreferences(manager.getPreferences());
            MainDashboard dash = new MainDashboard(manager, Main::showLogin);
            dash.setVisible(true);
            dash.showStartupAlerts();
        } catch (IOException ex) {
            Dialogs.message(null, "Startup error: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
