package com.billing.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The shop/company that owns this billing system. There is only ever one row. */
@Entity
public class Company {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Enter the company name")
    @Size(max = 120, message = "The company name is too long")
    private String name;

    @Size(max = 255, message = "The address is too long")
    private String address;

    @Size(max = 60, message = "The phone number is too long")
    private String phone;

    @Email(message = "Enter a valid email address")
    private String email;

    /** Set once the sample items have been added, so they are never added twice. */
    private Boolean sampleItemsAdded;

    public Company() { }

    public Company(String name) {
        this.name = name;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Boolean getSampleItemsAdded() { return sampleItemsAdded; }
    public void setSampleItemsAdded(Boolean sampleItemsAdded) { this.sampleItemsAdded = sampleItemsAdded; }
}
