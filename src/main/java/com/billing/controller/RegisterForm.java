package com.billing.controller;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** What a customer types on the Register page. */
public class RegisterForm {
    @NotBlank(message = "Enter your name")
    @Size(max = 100, message = "The name is too long")
    private String name;

    @NotBlank(message = "Enter your email address")
    @Email(message = "Enter a valid email address")
    @Size(max = 150, message = "The email is too long")
    private String email;

    @Size(max = 30, message = "The phone number is too long")
    private String phone;

    @NotBlank(message = "Choose a password")
    @Size(min = 8, max = 72, message = "Use 8 to 72 characters")
    private String password;

    @NotBlank(message = "Type the password again")
    private String confirmPassword;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
