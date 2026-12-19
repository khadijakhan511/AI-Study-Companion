package util;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class LoggerUtil {
    private static final String LOG_FILE = "app_activity.log";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void logInfo(String message) {
        writeLog("INFO", message);
    }

    public static void logError(String message) {
        writeLog("ERROR", message);
    }

    private static void writeLog(String level, String message) {
        String logEntry = "[" + LocalDateTime.now().format(FORMATTER) + "] [" + level + "] " + message;
        System.out.println(logEntry); // Console print

        try (PrintWriter writer = new PrintWriter(new FileWriter(LOG_FILE, true))) {
            writer.println(logEntry); // File write
        } catch (IOException e) {
            System.err.println("Failed to write log: " + e.getMessage());
        }
    }
}