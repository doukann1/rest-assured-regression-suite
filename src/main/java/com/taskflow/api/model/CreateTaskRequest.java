package com.taskflow.api.model;

/**
 * Request payload for creating a new task via POST /api/tasks.
 */
public class CreateTaskRequest {
    private String title;
    private String description;
    private String priority;
    private String assignee;

    public CreateTaskRequest() {
    }

    public CreateTaskRequest(String title, String description, String priority, String assignee) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.assignee = assignee;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getAssignee() {
        return assignee;
    }

    public void setAssignee(String assignee) {
        this.assignee = assignee;
    }
}
