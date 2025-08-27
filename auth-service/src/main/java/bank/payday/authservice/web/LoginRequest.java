package bank.payday.authservice.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class LoginRequest {

    @NotBlank
    private String username;

    @NotBlank
    @Pattern(
            regexp = "^[A-Za-z0-9]{6,}$",
            message = "Password must be at least 6 characters and contain only letters and digits"
    )
    private String password;

    // --- getters/setters (manuel) ---
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}