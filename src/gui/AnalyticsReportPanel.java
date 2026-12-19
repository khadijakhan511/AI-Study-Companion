
package gui;

import model.Assessment;
import model.Student;
import model.Subject;
import service.StudyManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsReportPanel extends JPanel {

    private final StudyManager studyManager;

    private JPanel statisticsPanel;
    private JPanel chartContainer;
    private JPanel insightPanel;
    private JTable assessmentTable;
    private DefaultTableModel tableModel;
    private JLabel overallScoreLabel;
    private JLabel assessmentCountLabel;
    private JLabel strongCountLabel;
    private JLabel weakCountLabel;
    private JLabel reportDateLabel;
    private JLabel insightTitleLabel;
    private JTextArea insightTextArea;
    private BarChartPanel barChartPanel;

    private final Color backgroundColor = UIStyle.BACKGROUND;
    private final Color cardColor = UIStyle.SURFACE;
    private final Color textColor = UIStyle.TEXT;
    private final Color mutedColor = UIStyle.MUTED;
    private final Color blueColor = UIStyle.BLUE;
    private final Color greenColor = UIStyle.GREEN;
    private final Color orangeColor = UIStyle.ORANGE;
    private final Color redColor = UIStyle.RED;

    public AnalyticsReportPanel(StudyManager studyManager) {
        this.studyManager = studyManager;

        setLayout(new BorderLayout());
        setBackground(backgroundColor);

        buildInterface();
        refreshData();
    }

    private void buildInterface() {
        JPanel mainPanel = new JPanel(new BorderLayout(0, 22));
        mainPanel.setBackground(backgroundColor);
        mainPanel.setBorder(new EmptyBorder(26, 28, 28, 28));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);

        JPanel titlePanel = new JPanel();
        titlePanel.setOpaque(false);
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Performance Analytics");
        title.setFont(new Font("SansSerif", Font.BOLD, 27));
        title.setForeground(textColor);

        JLabel subtitle = new JLabel(
                "Track your progress, identify weak areas and review your results."
        );
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(mutedColor);
        subtitle.setBorder(new EmptyBorder(7, 0, 0, 0));


        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionPanel.setOpaque(false);

        reportDateLabel = new JLabel();
        reportDateLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        reportDateLabel.setForeground(mutedColor);

        JButton refreshButton = new JButton("Refresh Report");
        refreshButton.setFocusPainted(false);
        refreshButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        refreshButton.setBackground(blueColor);
        refreshButton.setForeground(Color.WHITE);
        refreshButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        refreshButton.setBorder(new EmptyBorder(10, 16, 10, 16));
        refreshButton.addActionListener(e -> refreshData());

        JButton generateButton = new JButton("Generate Report");
        generateButton.setFocusPainted(false);
        generateButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        generateButton.setBackground(UIStyle.SELECTION);
        generateButton.setForeground(blueColor);
        generateButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        generateButton.setBorder(new EmptyBorder(10, 16, 10, 16));
        generateButton.addActionListener(e -> ReportDialog.open(this, studyManager));

        actionPanel.add(reportDateLabel);
        actionPanel.add(generateButton);
        actionPanel.add(refreshButton);

        topPanel.add(titlePanel, BorderLayout.WEST);
        topPanel.add(actionPanel, BorderLayout.EAST);

        statisticsPanel = new JPanel(new GridLayout(1, 4, 15, 0));
        statisticsPanel.setOpaque(false);

        overallScoreLabel = new JLabel("0%");
        assessmentCountLabel = new JLabel("0");
        strongCountLabel = new JLabel("0");
        weakCountLabel = new JLabel("0");

        statisticsPanel.add(createStatCard(
                "Overall Average", overallScoreLabel, "Across all assessments", blueColor
        ));
        statisticsPanel.add(createStatCard(
                "Assessments", assessmentCountLabel, "Results recorded", UIStyle.PURPLE
        ));
        statisticsPanel.add(createStatCard(
                "Strong Results", strongCountLabel, "80% and above", greenColor
        ));
        statisticsPanel.add(createStatCard(
                "Needs Attention", weakCountLabel, "Below 50%", redColor
        ));

        JPanel chartCard = createCardPanel();
        chartCard.setLayout(new BorderLayout(0, 14));
        chartCard.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel chartTitle = new JLabel("Subject Performance");
        chartTitle.setFont(new Font("SansSerif", Font.BOLD, 17));
        chartTitle.setForeground(textColor);

        JLabel chartSubtitle = new JLabel(
                "Average percentage calculated from your recorded assessments."
        );
        chartSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        chartSubtitle.setForeground(mutedColor);

        JPanel chartHeading = new JPanel();
        chartHeading.setOpaque(false);
        chartHeading.setLayout(new BoxLayout(chartHeading, BoxLayout.Y_AXIS));
        chartHeading.add(chartTitle);
        chartHeading.add(Box.createVerticalStrut(5));
        chartHeading.add(chartSubtitle);

        barChartPanel = new BarChartPanel();
        barChartPanel.setPreferredSize(new Dimension(650, 275));
        barChartPanel.setBackground(UIStyle.SURFACE);

        chartCard.add(chartHeading, BorderLayout.NORTH);
        chartCard.add(barChartPanel, BorderLayout.CENTER);

        JPanel lowerPanel = new JPanel(new GridLayout(1, 2, 15, 0));
        lowerPanel.setOpaque(false);

        JPanel tableCard = createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(new EmptyBorder(18, 18, 18, 18));

        JLabel tableTitle = new JLabel("Assessment Breakdown");
        tableTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        tableTitle.setForeground(textColor);

        tableModel = new DefaultTableModel(
                new Object[]{"Assessment", "Subject", "Score", "Result"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        assessmentTable = new JTable(tableModel);
        assessmentTable.setRowHeight(31);
        assessmentTable.setFont(new Font("SansSerif", Font.PLAIN, 12));
        assessmentTable.setForeground(textColor);
        assessmentTable.setBackground(UIStyle.SURFACE);
        assessmentTable.setGridColor(UIStyle.BORDER);
        assessmentTable.setShowVerticalLines(false);
        assessmentTable.setSelectionBackground(UIStyle.SELECTION);
        assessmentTable.setSelectionForeground(textColor);
        assessmentTable.getTableHeader().setFont(
                new Font("SansSerif", Font.BOLD, 12)
        );
        assessmentTable.getTableHeader().setBackground(UIStyle.SURFACE_ALT);
        assessmentTable.getTableHeader().setForeground(mutedColor);
        assessmentTable.getTableHeader().setReorderingAllowed(false);

        JScrollPane tableScrollPane = new JScrollPane(assessmentTable);
        tableScrollPane.setBorder(BorderFactory.createEmptyBorder());
        tableScrollPane.getViewport().setBackground(UIStyle.SURFACE);

        tableCard.add(tableTitle, BorderLayout.NORTH);
        tableCard.add(tableScrollPane, BorderLayout.CENTER);

        insightPanel = createCardPanel();
        insightPanel.setLayout(new BorderLayout(0, 14));
        insightPanel.setBorder(new EmptyBorder(18, 18, 18, 18));

        JPanel insightHeading = new JPanel(new BorderLayout(8, 0));
        insightHeading.setOpaque(false);

        JLabel insightIcon = new JLabel("\u2726");
        insightIcon.setFont(new Font("SansSerif", Font.BOLD, 24));
        insightIcon.setForeground(UIStyle.PURPLE);

        insightTitleLabel = new JLabel("Study Insights");
        insightTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        insightTitleLabel.setForeground(textColor);

        insightHeading.add(insightIcon, BorderLayout.WEST);
        insightHeading.add(insightTitleLabel, BorderLayout.CENTER);

        insightTextArea = new JTextArea();
        insightTextArea.setEditable(false);
        UIStyle.freezeCaret(insightTextArea);
        insightTextArea.setLineWrap(true);
        insightTextArea.setWrapStyleWord(true);
        insightTextArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        insightTextArea.setForeground(textColor);
        insightTextArea.setBackground(UIStyle.SURFACE);
        insightTextArea.setBorder(new EmptyBorder(5, 2, 5, 2));
        insightTextArea.setText("Your study insights will appear here.");

        JScrollPane insightScrollPane = new JScrollPane(insightTextArea);
        insightScrollPane.setBorder(BorderFactory.createEmptyBorder());
        insightScrollPane.getViewport().setBackground(UIStyle.SURFACE);

        JButton recommendationButton = new JButton("Refresh Recommendations");
        recommendationButton.setFocusPainted(false);
        recommendationButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        recommendationButton.setBackground(UIStyle.SELECTION);
        recommendationButton.setForeground(blueColor);
        recommendationButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        recommendationButton.setBorder(new EmptyBorder(10, 12, 10, 12));
        recommendationButton.addActionListener(e -> refreshRecommendations());

        insightPanel.add(insightHeading, BorderLayout.NORTH);
        insightPanel.add(insightScrollPane, BorderLayout.CENTER);
        insightPanel.add(recommendationButton, BorderLayout.SOUTH);

        lowerPanel.add(tableCard);
        lowerPanel.add(insightPanel);

        JPanel contentPanel = new JPanel(new BorderLayout(0, 18));
        contentPanel.setOpaque(false);
        contentPanel.add(statisticsPanel, BorderLayout.NORTH);
        contentPanel.add(chartCard, BorderLayout.CENTER);
        contentPanel.add(lowerPanel, BorderLayout.SOUTH);

        /*
         * Keep the chart and table usable on smaller windows.
         * The page itself scrolls vertically if the window is short.
         */
        JPanel pageContent = new JPanel(new BorderLayout());
        pageContent.setBackground(backgroundColor);
        pageContent.add(topPanel, BorderLayout.NORTH);
        pageContent.add(contentPanel, BorderLayout.CENTER);
        pageContent.setBorder(new EmptyBorder(0, 0, 0, 0));

        mainPanel.add(pageContent, BorderLayout.CENTER);

        JScrollPane pageScroll = new JScrollPane(PageContainer.fitWidth(mainPanel));
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.getViewport().setBackground(backgroundColor);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);
        pageScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        add(pageScroll, BorderLayout.CENTER);
    }

    private JPanel createStatCard(
            String title,
            JLabel valueLabel,
            String description,
            Color accentColor
    ) {
        JPanel card = createCardPanel();
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(17, 17, 17, 17));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        titleLabel.setForeground(mutedColor);

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 27));
        valueLabel.setForeground(accentColor);

        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        descriptionLabel.setForeground(mutedColor);

        JPanel centerPanel = new JPanel();
        centerPanel.setOpaque(false);
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.add(valueLabel);
        centerPanel.add(Box.createVerticalStrut(5));
        centerPanel.add(descriptionLabel);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(centerPanel, BorderLayout.CENTER);

        return card;
    }

    private JPanel createCardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(cardColor);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIStyle.BORDER),
                new EmptyBorder(1, 1, 1, 1)
        ));
        return panel;
    }

    public void refreshData() {
        reportDateLabel.setText("Updated: " + java.time.LocalDate.now());

        List<Assessment> assessments = new ArrayList<>();

        if (studyManager != null && studyManager.getAssessments() != null) {
            assessments.addAll(studyManager.getAssessments());
        }

        Map<String, String> subjectNames = getSubjectNames();

        double totalPercentage = 0.0;
        int strongCount = 0;
        int weakCount = 0;

        Map<String, double[]> subjectResults = new LinkedHashMap<>();

        tableModel.setRowCount(0);

        for (Assessment assessment : assessments) {
            if (assessment == null) {
                continue;
            }

            double percentage = assessment.calculatePercentage();
            totalPercentage += percentage;

            if (percentage >= 80.0) {
                strongCount++;
            }

            if (percentage < 50.0) {
                weakCount++;
            }

            String subjectId = assessment.getSubjectId();
            String subjectName = subjectNames.getOrDefault(subjectId, subjectId);

            double[] result = subjectResults.get(subjectName);

            if (result == null) {
                result = new double[]{0.0, 0.0};
                subjectResults.put(subjectName, result);
            }

            result[0] += percentage;
            result[1]++;

            String score = formatNumber(assessment.getObtainedMarks())
                    + " / " + formatNumber(assessment.getTotalMarks());

            tableModel.addRow(new Object[]{
                    assessment.getTitle(),
                    subjectName,
                    score,
                    assessment.getAnalysisLabel()
            });
        }

        int count = assessments.size();
        double average = count == 0 ? 0.0 : totalPercentage / count;

        overallScoreLabel.setText(formatNumber(average) + "%");
        assessmentCountLabel.setText(String.valueOf(count));
        strongCountLabel.setText(String.valueOf(strongCount));
        weakCountLabel.setText(String.valueOf(weakCount));

        Map<String, Double> subjectAverages = new LinkedHashMap<>();

        for (Map.Entry<String, double[]> entry : subjectResults.entrySet()) {
            double[] result = entry.getValue();
            double subjectAverage = result[1] == 0
                    ? 0.0
                    : result[0] / result[1];

            subjectAverages.put(entry.getKey(), subjectAverage);
        }

        barChartPanel.setData(subjectAverages);
        updateInsights(assessments, average, subjectAverages);

        revalidate();
        repaint();
    }

    private Map<String, String> getSubjectNames() {
        Map<String, String> names = new LinkedHashMap<>();

        if (studyManager == null || studyManager.getCurrentStudent() == null) {
            return names;
        }

        Student student = studyManager.getCurrentStudent();

        if (student.getSubjects() == null) {
            return names;
        }

        for (Subject subject : student.getSubjects()) {
            if (subject != null) {
                names.put(subject.getSubjectId(), subject.getSubjectName());
            }
        }

        return names;
    }

    private void updateInsights(
            List<Assessment> assessments,
            double overallAverage,
            Map<String, Double> subjectAverages
    ) {
        if (assessments.isEmpty()) {
            insightTitleLabel.setText("Your Study Insights");
            insightTextArea.setText(
                    "No assessment results have been recorded yet.\n\n"
                            + "Add your quiz, assignment or exam marks to see your "
                            + "overall average, subject performance and study suggestions."
            );
            return;
        }

        String weakestSubject = null;
        double lowestAverage = Double.MAX_VALUE;

        for (Map.Entry<String, Double> entry : subjectAverages.entrySet()) {
            if (entry.getValue() < lowestAverage) {
                lowestAverage = entry.getValue();
                weakestSubject = entry.getKey();
            }
        }

        StringBuilder insights = new StringBuilder();

        insights.append("Overall performance: ")
                .append(formatNumber(overallAverage))
                .append("%.\n\n");

        if (overallAverage >= 80.0) {
            insights.append(
                    "You are performing strongly overall. Keep revising "
                            + "regularly and practise challenging questions.\n\n"
            );
        } else if (overallAverage >= 50.0) {
            insights.append(
                    "Your overall performance has room for improvement. "
                            + "Review mistakes and practise the topics where you "
                            + "lost marks.\n\n"
            );
        } else {
            insights.append(
                    "Your recorded average suggests that you should focus "
                            + "on understanding the basics, reviewing class notes "
                            + "and practising questions step by step.\n\n"
            );
        }

        if (weakestSubject != null) {
            insights.append("Priority subject: ")
                    .append(weakestSubject)
                    .append(" (")
                    .append(formatNumber(lowestAverage))
                    .append("% average).\n\n");
        }

        insights.append("Strong results: ");
        int strong = 0;
        int weak = 0;

        for (Assessment assessment : assessments) {
            if (assessment.calculatePercentage() >= 80.0) {
                strong++;
            }
            if (assessment.calculatePercentage() < 50.0) {
                weak++;
            }
        }

        insights.append(strong)
                .append(" assessment(s) at 80% or above.\n");

        insights.append("Needs attention: ")
                .append(weak)
                .append(" assessment(s) below 50%.\n\n");

        insights.append(
                "Suggested action: set a realistic study target, revise "
                        + "your lowest-performing subject and record your next "
                        + "assessment to monitor progress."
        );

        insightTitleLabel.setText("Study Insights");
        insightTextArea.setText(insights.toString());
        insightTextArea.setCaretPosition(0);
    }

    private void refreshRecommendations() {
        if (studyManager == null) {
            Dialogs.message(
                    this,
                    "Study Manager is not available.",
                    "Unable to Refresh",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {
            studyManager.refreshRecommendations();
            refreshData();

            Dialogs.message(
                    this,
                    "Recommendations have been refreshed using your current assessment data.",
                    "Recommendations Updated",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (Exception ex) {
            Dialogs.message(
                    this,
                    "Could not refresh recommendations:\n" + ex.getMessage(),
                    "Refresh Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private String formatNumber(double value) {
        return String.format(java.util.Locale.US, "%.1f", value)
                .replaceAll("\\.0$", "");
    }

    private class BarChartPanel extends JPanel {

        private Map<String, Double> data = new LinkedHashMap<>();

        public BarChartPanel() {
            setOpaque(true);
            setBackground(UIStyle.SURFACE);
        }

        public void setData(Map<String, Double> newData) {
            data = new LinkedHashMap<>(newData);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int width = getWidth();
            int height = getHeight();

            int left = 48;
            int right = 22;
            int top = 20;
            int bottom = 48;

            int chartWidth = width - left - right;
            int chartHeight = height - top - bottom;

            if (chartWidth <= 0 || chartHeight <= 0) {
                g2.dispose();
                return;
            }

            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));

            for (int percentage = 0; percentage <= 100; percentage += 20) {
                int y = top + chartHeight
                        - (int) (chartHeight * percentage / 100.0);

                g2.setColor(UIStyle.BORDER);
                g2.drawLine(left, y, width - right, y);

                g2.setColor(mutedColor);
                g2.drawString(String.valueOf(percentage) + "%", 7, y + 4);
            }

            if (data.isEmpty()) {
                g2.setColor(mutedColor);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
                g2.drawString(
                        "Add assessments to view your subject performance.",
                        left + 10,
                        top + chartHeight / 2
                );
                g2.dispose();
                return;
            }

            int count = data.size();
            int slotWidth = Math.max(1, chartWidth / count);
            int barWidth = Math.max(12, Math.min(48, slotWidth / 2));

            int index = 0;

            for (Map.Entry<String, Double> entry : data.entrySet()) {
                double value = Math.max(0.0, Math.min(100.0, entry.getValue()));

                int barHeight = (int) (chartHeight * value / 100.0);
                int x = left + index * slotWidth
                        + (slotWidth - barWidth) / 2;
                int y = top + chartHeight - barHeight;

                Color barColor;

                if (value >= 80.0) {
                    barColor = greenColor;
                } else if (value >= 50.0) {
                    barColor = blueColor;
                } else {
                    barColor = orangeColor;
                }

                g2.setColor(new Color(
                        barColor.getRed(),
                        barColor.getGreen(),
                        barColor.getBlue(),
                        35
                ));

                g2.fill(new RoundRectangle2D.Double(
                        x - 3, y - 3, barWidth + 6, barHeight + 6, 12, 12
                ));

                g2.setColor(barColor);
                g2.fill(new RoundRectangle2D.Double(
                        x, y, barWidth, Math.max(0, barHeight), 9, 9
                ));

                g2.setColor(textColor);
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));

                String valueText = formatNumber(value) + "%";
                FontMetrics metrics = g2.getFontMetrics();
                int valueX = x + (barWidth - metrics.stringWidth(valueText)) / 2;
                int valueY = Math.max(top + 12, y - 7);

                g2.drawString(valueText, valueX, valueY);

                g2.setColor(mutedColor);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));

                String subjectName = entry.getKey();
                int maxLabelWidth = Math.max(30, slotWidth - 4);

                while (g2.getFontMetrics().stringWidth(subjectName) > maxLabelWidth
                        && subjectName.length() > 4) {
                    subjectName = subjectName.substring(
                            0, subjectName.length() - 2
                    );
                }

                if (!subjectName.equals(entry.getKey())) {
                    subjectName += "...";
                }

                int labelWidth = g2.getFontMetrics().stringWidth(subjectName);
                int labelX = left + index * slotWidth
                        + (slotWidth - labelWidth) / 2;

                g2.drawString(
                        subjectName,
                        labelX,
                        top + chartHeight + 20
                );

                index++;
            }

            g2.dispose();
        }
    }
}
