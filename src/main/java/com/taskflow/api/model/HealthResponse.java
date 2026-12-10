package com.taskflow.api.model;

/**
 * Response payload for GET /api/health.
 */
public class HealthResponse {
    private String status;
    private String service;
    private String version;
    private int taskCount;
    private String timestamp;

    public HealthResponse() {
    }

    public HealthResponse(String status, String service, String version, int taskCount, String timestamp) {
        this.status = status;
        this.service = service;
        this.version = version;
        this.taskCount = taskCount;
        this.timestamp = timestamp;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public int getTaskCount() {
        return taskCount;
    }

    public void setTaskCount(int taskCount) {
        this.taskCount = taskCount;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
