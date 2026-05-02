package com.smartcampus.exception;

import java.util.HashMap;
import java.util.Map;

public class ErrorResponse {
    private int status;
    private String error;
    private String message;
    private long timestamp;
    private Map<String, Object> details = new HashMap<>();

    public ErrorResponse() {}

    public ErrorResponse(int status, String error, String message) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.timestamp = System.currentTimeMillis();
    }

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public Map<String, Object> getDetails() { return details; }
    public void setDetails(Map<String, Object> details) { this.details = details; }

    public ErrorResponse withDetail(String key, Object value) {
        this.details.put(key, value);
        return this;
    }
}
