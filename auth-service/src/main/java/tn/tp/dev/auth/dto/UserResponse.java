package tn.tp.dev.auth.dto;

public class UserResponse {

    private Long userId;
    private String name;
    private String email;
    private String role;
    private String status;

    public UserResponse(Long userId, String name, String email,
                        String role, String status) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.role = role;
        this.status = status;
    }

    public Long getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public String getStatus() {
        return status;
    }
}