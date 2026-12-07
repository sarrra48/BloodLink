package tn.tp.dev.common.security;

public class CurrentUser {

    private final Long userId;
    private final String email;
    private final String role;
    private final String status;
    private final String name;

    public CurrentUser(
            Long userId,
            String email,
            String role,
            String status,
            String name
    ) {
        this.userId = userId;
        this.email = email;
        this.role = role;
        this.status = status;
        this.name = name;
    }

    public Long getUserId() {
        return userId;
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

    public String getName() {
        return name;
    }
}