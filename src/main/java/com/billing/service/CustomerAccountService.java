package com.billing.service;

import com.billing.model.Customer;
import com.billing.repository.CustomerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class CustomerAccountService {
    private final CustomerRepository customers;
    private final PasswordEncoder encoder;

    public CustomerAccountService(CustomerRepository customers, PasswordEncoder encoder) {
        this.customers = customers;
        this.encoder = encoder;
    }

    /**
     * Creates the online account. A customer the shop already added by hand (same email, no
     * password yet) simply gets a password, so their old bills stay with them.
     */
    @Transactional
    public void register(String name, String email, String phone, String rawPassword) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("That password is too long. Use at most 72 characters.");
        }
        String address = email.trim().toLowerCase();
        Customer customer = customers.findFirstByEmailIgnoreCaseOrderByIdAsc(address).orElse(null);
        if (customer != null && customer.isOnlineAccount()) {
            throw new IllegalArgumentException("An account with this email already exists. Please sign in.");
        }
        if (customer == null) {
            customer = new Customer();
            customer.setEmail(address);
            customer.setName(name.trim());
            customer.setPhone(phone == null || phone.isBlank() ? null : phone.trim());
        }
        customer.setPasswordHash(encoder.encode(rawPassword));
        customers.save(customer);
    }
}
