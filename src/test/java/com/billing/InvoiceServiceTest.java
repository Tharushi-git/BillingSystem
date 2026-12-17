package com.billing;

import com.billing.model.Customer;
import com.billing.model.Invoice;
import com.billing.model.Product;
import com.billing.repository.CustomerRepository;
import com.billing.repository.InvoiceRepository;
import com.billing.repository.ProductRepository;
import com.billing.service.InvoiceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InvoiceServiceTest {

    private CustomerRepository customerRepo;
    private ProductRepository productRepo;
    private InvoiceRepository invoiceRepo;
    private InvoiceService service;
    private Product rice;

    @BeforeEach
    void setUp() {
        customerRepo = mock(CustomerRepository.class);
        productRepo = mock(ProductRepository.class);
        invoiceRepo = mock(InvoiceRepository.class);
        service = new InvoiceService(customerRepo, productRepo, invoiceRepo, new BigDecimal("0.10"));

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test Customer");
        customer.setEmail("test@example.com");
        when(customerRepo.findById(1L)).thenReturn(Optional.of(customer));

        rice = new Product("Rice 1kg", new BigDecimal("500.00"), 10);
        rice.setId(1L);
        when(productRepo.findById(1L)).thenReturn(Optional.of(rice));
        when(invoiceRepo.save(any(Invoice.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void totalIncludesTax() {
        Invoice invoice = service.create(1L, List.of(1L), List.of(2));

        assertEquals(0, new BigDecimal("1000.00").compareTo(invoice.getSubtotal()));
        assertEquals(0, new BigDecimal("100.00").compareTo(invoice.getTax()));
        assertEquals(0, new BigDecimal("1100.00").compareTo(invoice.getTotal()));
    }

    @Test
    void reducesStockAfterBilling() {
        service.create(1L, List.of(1L), List.of(3));
        assertEquals(7, rice.getStock());
    }

    @Test
    void sameProductTwiceBecomesOneLine() {
        Invoice invoice = service.create(1L, List.of(1L, 1L), List.of(1, 2));
        assertEquals(1, invoice.getItems().size());
        assertEquals(3, invoice.getItems().get(0).getQuantity());
    }

    @Test
    void rejectsMoreThanStock() {
        assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, List.of(1L), List.of(11)));
    }

    @Test
    void rejectsEmptyBill() {
        assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, List.of(), List.of()));
    }
}
