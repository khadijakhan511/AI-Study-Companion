package model;

import java.io.Serializable;

public class Goal implements Serializable {
    private static final long serialVersionUID = 1L;

    private String goalId;
    private String title;
    private String targetDate;
    private boolean isCompleted;

    public Goal(String goalId, String title, String targetDate, boolean isCompleted) {
        this.goalId = goalId;
        this.title = title;
        this.targetDate = targetDate;
        this.isCompleted = isCompleted;
    }

    public String getGoalId() { return goalId; }
    public void setGoalId(String goalId) { this.goalId = goalId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getTargetDate() { return targetDate; }
    public void setTargetDate(String targetDate) { this.targetDate = targetDate; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }
}