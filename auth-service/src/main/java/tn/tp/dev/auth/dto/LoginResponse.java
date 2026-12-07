package tn.tp.dev.auth.dto;

public class LoginResponse {

    private String token;
    private Long userId;
    private String role;
    private String status;
    private String name;

    public LoginResponse(String token, Long userId,
                         String role, String status, String name) {
        this.token = token;
        this.userId = userId;
        this.role = role;
        this.status = status;
        this.name = name;
    }

    public String getToken() {
        return token;
    }

    public Long getUserId() {
        return userId;
    }

    public String getRole() {
        return role;
    }

    public String getStatus() {
        return status;
    }

    public String getName() {
        return name;
    }
}
