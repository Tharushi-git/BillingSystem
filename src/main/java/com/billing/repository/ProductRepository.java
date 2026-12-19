package com.billing.repository;

import com.billing.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findAllByOrderByNameAsc();

    Optional<Product> findFirstByNameIgnoreCase(String name);

    @Query("select distinct p.category from Product p "
            + "where p.category is not null and p.category <> '' order by p.category")
    List<String> findCategories();
}
