package service;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import model.PerformanceRecord;
import model.Recommendation;
import model.Student;

/** Creates the performance report as readable text, CSV (for Excel) or a formatted PDF. */
public class ReportGenerator {

    public ReportGenerator() { }

    public String generatePerformanceReport(Student student, List<PerformanceRecord> records,
                                            List<Recommendation> recommendations) {
        StringBuilder sb = new StringBuilder();
        sb.append("==============================================\n");
        sb.append("        AI STUDY COMPANION - PERFORMANCE REPORT\n");
        sb.append("==============================================\n");
        sb.append("Student  : ").append(student.getDisplayName()).append('\n');
        sb.append("Program  : ").append(student.getProgramName()).append('\n');
        sb.append("Semester : ").append(student.getSemester()).append('\n');
        sb.append("Date     : ").append(LocalDate.now()).append("\n\n");

        sb.append("--- PERFORMANCE ANALYSIS ---\n");
        if (records.isEmpty()) {
            sb.append("No assessment data available yet.\n");
        } else {
            for (PerformanceRecord r : records) sb.append(formatRecord(r)).append('\n');
        }

        sb.append("\n--- RECOMMENDATIONS ---\n");
        if (recommendations.isEmpty()) {
            sb.append("No recommendations yet.\n");
        } else {
            int n = 1;
            for (Recommendation r : recommendations) {
                sb.append(n++).append(". ").append(r).append('\n');
                sb.append("   Reason: ").append(r.getReason()).append('\n');
            }
        }
        sb.append("\nNote: analysis uses project-defined rule-based thresholds (no machine learning).\n");
        return sb.toString();
    }

    public String formatRecord(PerformanceRecord record) {
        return " * " + record.getSummary();
    }

    public void saveReport(String reportText, Path filePath) throws IOException {
        Path parent = filePath.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        Files.write(filePath, reportText.getBytes(StandardCharsets.UTF_8));
    }

    // ---------- CSV ----------

    /** Assessment table as CSV (UTF-8 with BOM so Excel shows every character correctly). */
    public String generateCsv(ReportData d) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Type,Title,Subject,Topic,Date,Obtained,Total,Percentage,Level\r\n");
        for (ReportData.AssessmentRow r : d.assessments) {
            sb.append(csv(r.type)).append(',').append(csv(r.title)).append(',').append(csv(r.subject)).append(',')
                    .append(csv(r.topic)).append(',').append(csv(r.date)).append(',')
                    .append(num(r.obtained)).append(',').append(num(r.total)).append(',')
                    .append(String.format(Locale.ROOT, "%.1f", r.percentage)).append(',').append(csv(r.level))
                    .append("\r\n");
        }
        return sb.toString();
    }

    private static String num(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.2f", v);
    }

    private static String csv(String s) {
        String v = s == null ? "" : s;
        if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) v = "'" + v;   // stop spreadsheet formula injection
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    public void saveCsv(ReportData d, Path filePath) throws IOException {
        saveReport(generateCsv(d), filePath);
    }

    // ---------- PDF ----------

    private static final Color INK = new Color(38, 46, 66), MUTED = new Color(110, 120, 142),
            HEADER = new Color(48, 62, 160), PANEL = new Color(244, 246, 251), RULE = new Color(220, 225, 236),
            GREEN = new Color(28, 166, 120), BLUE = new Color(76, 110, 245), ORANGE = new Color(226, 140, 40),
            RED = new Color(225, 82, 96);
    private static final float LEFT = 40, RIGHT = SimplePdf.WIDTH - 40, CONTENT = RIGHT - LEFT, BOTTOM = 800;

    private static Color levelColor(String level) {
        if ("Strong".equals(level)) return GREEN;
        if ("Good".equals(level)) return BLUE;
        if ("Developing".equals(level)) return ORANGE;
        return RED;
    }

    private static Color priorityColor(String p) {
        return "High".equals(p) ? RED : "Medium".equals(p) ? ORANGE : GREEN;
    }

    /** Writes a formatted multi-page PDF report. The logo (may be null) is drawn in the header. */
    public void savePdf(ReportData d, BufferedImage logo, Path filePath) throws IOException {
        SimplePdf pdf = new SimplePdf();
        pdf.setLogo(logo);

        // header band
        pdf.fillRect(0, 0, SimplePdf.WIDTH, 96, HEADER);
        pdf.logo(LEFT, 22, 52, 52);
        pdf.text("Performance Report", LEFT + 68, 46, 22, true, Color.WHITE);
        pdf.text("AI Study Companion", LEFT + 68, 66, 11, false, new Color(206, 214, 246));
        pdf.textRight("Generated " + d.generatedOn, RIGHT, 46, 10, false, new Color(206, 214, 246));

        // student block
        float y = 124;
        String[][] info = {{"STUDENT", d.studentName}, {"PROGRAM", d.program.isEmpty() ? "-" : d.program},
                {"SEMESTER", d.semester.isEmpty() ? "-" : d.semester}, {"EMAIL", d.email.isEmpty() ? "-" : d.email}};
        float colW = CONTENT / 4f;
        for (int i = 0; i < info.length; i++) {
            pdf.text(info[i][0], LEFT + i * colW, y, 8, true, MUTED);
            pdf.text(pdf.fit(info[i][1], colW - 10, 11, true), LEFT + i * colW, y + 16, 11, true, INK);
        }

        // KPI tiles
        y = 160;
        String[][] kpi = {{String.format(Locale.ROOT, "%.1f%%", d.overallAverage), "Overall average"},
                {String.valueOf(d.assessmentCount), "Assessments recorded"},
                {String.valueOf(d.strongCount), "Strong results (80%+)"}, {String.valueOf(d.weakCount), "Needs attention (<50%)"}};
        Color[] kc = {BLUE, new Color(124, 92, 240), GREEN, RED};
        float tw = (CONTENT - 3 * 12) / 4f;
        for (int i = 0; i < 4; i++) {
            float x = LEFT + i * (tw + 12);
            pdf.fillRect(x, y, tw, 62, PANEL);
            pdf.fillRect(x, y, 3, 62, kc[i]);
            pdf.text(kpi[i][0], x + 14, y + 33, 22, true, kc[i]);
            pdf.text(kpi[i][1], x + 14, y + 51, 8.5f, false, MUTED);
        }
        y = 252;

        // subject performance
        y = section(pdf, "Subject performance", y);
        if (d.subjects.isEmpty()) {
            pdf.text("No assessment data recorded yet.", LEFT, y + 12, 10, false, MUTED);
            y += 30;
        }
        for (ReportData.SubjectRow s : d.subjects) {
            y = ensure(pdf, y, 26);
            pdf.text(pdf.fit(s.name, 170, 10, false), LEFT, y + 10, 10, false, INK);
            float barX = LEFT + 180, barW = 230;
            pdf.fillRect(barX, y + 2, barW, 10, new Color(233, 237, 246));
            pdf.fillRect(barX, y + 2, (float) (barW * Math.max(0, Math.min(100, s.average)) / 100.0), 10,
                    levelColor(levelOf(s.average)));
            pdf.text(String.format(Locale.ROOT, "%.1f%%", s.average) + "  (" + s.count + (s.count == 1 ? " result)" : " results)"),
                    barX + barW + 10, y + 10, 9.5f, true, INK);
            y += 24;
        }
        y += 10;

        // assessment table
        y = section(pdf, "Assessment results", y);
        float[] aw = {54, 122, 112, 60, 48, 40, 78};
        String[] ah = {"TYPE", "TITLE", "SUBJECT", "DATE", "SCORE", "%", "LEVEL"};
        y = tableHeader(pdf, y, aw, ah);
        if (d.assessments.isEmpty()) {
            pdf.text("No assessments recorded yet.", LEFT + 6, y + 14, 10, false, MUTED);
            y += 28;
        }
        int row = 0;
        for (ReportData.AssessmentRow r : d.assessments) {
            if (y + 19 > BOTTOM) {
                pdf.newPage();
                y = tableHeader(pdf, 50, aw, ah);
            }
            if (row++ % 2 == 1) pdf.fillRect(LEFT, y, CONTENT, 19, new Color(250, 251, 254));
            String[] cells = {r.type, r.title, r.subject, r.date, num(r.obtained) + "/" + num(r.total),
                    String.format(Locale.ROOT, "%.1f", r.percentage), r.level};
            float x = LEFT + 6;
            for (int c = 0; c < cells.length; c++) {
                boolean strong = c == 5 || c == 6;
                pdf.text(pdf.fit(cells[c], aw[c] - 8, 9, strong), x, y + 13, 9, strong,
                        strong ? levelColor(r.level) : INK);
                x += aw[c];
            }
            y += 19;
        }
        y += 14;

        // topic analysis
        if (!d.topics.isEmpty()) {
            y = ensure(pdf, y, 70);
            y = section(pdf, "Topic analysis", y);
            float[] tws = {130, 150, 55, 75, 55, 50};
            String[] th = {"SUBJECT", "TOPIC", "AVERAGE", "LEVEL", "PRIORITY", "RESULTS"};
            y = tableHeader(pdf, y, tws, th);
            row = 0;
            for (ReportData.TopicRow t : d.topics) {
                if (y + 19 > BOTTOM) {
                    pdf.newPage();
                    y = tableHeader(pdf, 50, tws, th);
                }
                if (row++ % 2 == 1) pdf.fillRect(LEFT, y, CONTENT, 19, new Color(250, 251, 254));
                String[] cells = {t.subject, t.topic, String.format(Locale.ROOT, "%.1f%%", t.average), t.level,
                        t.priority, String.valueOf(t.count)};
                float x = LEFT + 6;
                for (int c = 0; c < cells.length; c++) {
                    Color col = c == 3 ? levelColor(t.level) : c == 4 ? priorityColor(t.priority) : INK;
                    pdf.text(pdf.fit(cells[c], tws[c] - 8, 9, c >= 2 && c <= 4), x, y + 13, 9, c >= 2 && c <= 4, col);
                    x += tws[c];
                }
                y += 19;
            }
            y += 14;
        }

        // recommendations
        y = ensure(pdf, y, 80);
        y = section(pdf, "Recommendations", y);
        if (d.recommendations.isEmpty()) {
            pdf.text("No recommendations yet - record some assessments first.", LEFT, y + 12, 10, false, MUTED);
            y += 28;
        }
        int n = 1;
        for (ReportData.RecommendationRow r : d.recommendations) {
            List<String> msg = pdf.wrap(r.message, CONTENT - 70, 10, false);
            List<String> why = pdf.wrap(r.reason, CONTENT - 70, 9, false);
            float need = 14 + msg.size() * 13 + why.size() * 12 + 12;
            y = ensure(pdf, y, need);
            Color pc = priorityColor(r.priority);
            pdf.fillRect(LEFT, y, 3, need - 8, pc);
            pdf.text(n++ + ".", LEFT + 12, y + 12, 10, true, INK);
            pdf.text(r.priority.toUpperCase(Locale.ROOT) + (r.completed ? " - DONE" : ""), LEFT + 32, y + 12, 8, true, pc);
            float ty = y + 26;
            for (String l : msg) {
                pdf.text(l, LEFT + 32, ty, 10, false, INK);
                ty += 13;
            }
            for (String l : why) {
                pdf.text(l, LEFT + 32, ty, 9, false, MUTED);
                ty += 12;
            }
            y += need;
        }
        y = ensure(pdf, y + 6, 24);
        pdf.text("Note: analysis uses project-defined rule-based thresholds (no machine learning).", LEFT, y + 8, 8.5f, false, MUTED);

        // footers with page numbers
        int total = pdf.pageCount();
        for (int i = 0; i < total; i++) {
            pdf.selectPage(i);
            pdf.line(LEFT, 814, RIGHT, 814, RULE, 0.7f);
            pdf.text("AI Study Companion - Performance Report - " + d.studentName, LEFT, 828, 8, false, MUTED);
            pdf.textRight("Page " + (i + 1) + " of " + total, RIGHT, 828, 8, false, MUTED);
        }

        Path parent = filePath.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        Files.write(filePath, pdf.build());
    }

    private static String levelOf(double pct) {
        if (pct >= 80) return "Strong";
        if (pct >= 70) return "Good";
        if (pct >= 50) return "Developing";
        return "Weak";
    }

    private static float section(SimplePdf pdf, String title, float y) {
        pdf.text(title, LEFT, y + 12, 13, true, INK);
        pdf.line(LEFT, y + 20, RIGHT, y + 20, RULE, 0.8f);
        return y + 30;
    }

    private static float ensure(SimplePdf pdf, float y, float need) {
        if (y + need <= BOTTOM) return y;
        pdf.newPage();
        return 50;
    }

    private static float tableHeader(SimplePdf pdf, float y, float[] widths, String[] heads) {
        pdf.fillRect(LEFT, y, CONTENT, 20, new Color(236, 240, 249));
        float x = LEFT + 6;
        for (int i = 0; i < heads.length; i++) {
            pdf.text(heads[i], x, y + 13.5f, 7.5f, true, MUTED);
            x += widths[i];
        }
        return y + 20;
    }
}
