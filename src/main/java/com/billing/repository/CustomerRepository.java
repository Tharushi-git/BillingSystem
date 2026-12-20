package com.billing.repository;

import com.billing.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    List<Customer> findAllByOrderByNameAsc();

    Optional<Customer> findFirstByEmailIgnoreCaseOrderByIdAsc(String email);
}
