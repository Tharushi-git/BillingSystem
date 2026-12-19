package com.billing.service;

import com.billing.model.Company;
import com.billing.repository.CompanyRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {
    private final CompanyRepository repo;
    private final String defaultName;

    public CompanyService(CompanyRepository repo,
                          @Value("${billing.shop-name:My Shop}") String defaultName) {
        this.repo = repo;
        this.defaultName = defaultName;
    }

    /** Returns the company, creating it with the default name the very first time. */
    @Transactional
    public Company get() {
        return repo.findFirstByOrderByIdAsc().orElseGet(() -> repo.save(new Company(defaultName)));
    }

    @Transactional
    public Company update(Company form) {
        Company company = get();
        company.setName(form.getName().trim());
        company.setAddress(clean(form.getAddress()));
        company.setPhone(clean(form.getPhone()));
        company.setEmail(clean(form.getEmail()));
        return repo.save(company);
    }

    @Transactional
    public void markSampleItemsAdded() {
        Company company = get();
        company.setSampleItemsAdded(true);
        repo.save(company);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
