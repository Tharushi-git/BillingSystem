package com.billing.repository;

import com.billing.model.Customer;
import com.billing.model.OrderStatus;
import com.billing.model.ShopOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {
    List<ShopOrder> findAllByOrderByCreatedAtDesc();

    List<ShopOrder> findByCustomerOrderByCreatedAtDesc(Customer customer);

    Optional<ShopOrder> findByIdAndCustomer(Long id, Customer customer);

    long countByStatus(OrderStatus status);
}
