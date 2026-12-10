package com.taskflow.api.model;

/**
 * Response payload returned upon successful authentication.
 */
public class LoginResponse {
    private String token;
    private String tokenType;
    private long expiresInSeconds;
    private String username;

    public LoginResponse() {
    }

    public LoginResponse(String token, String tokenType, long expiresInSeconds, String username) {
        this.token = token;
        this.tokenType = tokenType;
        this.expiresInSeconds = expiresInSeconds;
        this.username = username;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public void setExpiresInSeconds(long expiresInSeconds) {
        this.expiresInSeconds = expiresInSeconds;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
