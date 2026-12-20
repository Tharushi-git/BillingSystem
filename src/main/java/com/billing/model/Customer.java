package com.billing.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Entity
public class Customer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Enter the customer's name")
    private String name;

    @NotBlank(message = "Enter an email address")
    @Email(message = "Enter a valid email address")
    private String email;

    private String phone;

    /** BCrypt hash of the password. Empty for customers the shop added by hand (they have no online account). */
    @Column(length = 100)
    private String passwordHash;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    /** True when this customer can sign in to the customer website. */
    public boolean isOnlineAccount() {
        return passwordHash != null && !passwordHash.isBlank();
    }
}
