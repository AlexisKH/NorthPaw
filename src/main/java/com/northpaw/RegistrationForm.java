package com.northpaw;

import jakarta.validation.constraints.*;

public class RegistrationForm {

    @NotBlank(message = "Username is required.")
    @Pattern(regexp = "|[A-Za-z0-9._-]{3,30}", message = "Username must be 3-30 letters, digits, dots, dashes or underscores.")
    private String username;

    // BCrypt only uses the first 72 bytes, so longer passwords are refused
    @NotNull
    @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters.")
    @Pattern(regexp = "(?=.*[A-Za-z])(?=.*\\d)[\\x20-\\x7E]*", message = "Use standard keyboard characters with at least one letter and one number.")
    private String password;

    private String confirmPassword;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username == null ? null : username.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
