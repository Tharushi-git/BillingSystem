package com.billing.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** An order a customer sends from the customer website. The shop turns it into a bill. */
@Entity
@Table(name = "shop_order")
public class ShopOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Customer customer;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    /** Message from the customer. */
    @Column(length = 500)
    private String note;

    /** Reason the shop gave when declining the order. */
    @Column(length = 500)
    private String adminNote;

    /** The bill made from this order, once the shop has billed it. */
    private Long invoiceId;

    private LocalDateTime handledAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ShopOrderItem> items = new ArrayList<>();

    public BigDecimal getSubtotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (ShopOrderItem item : items) {
            sum = sum.add(item.getLineTotal());
        }
        return sum;
    }

    public int getItemCount() {
        int count = 0;
        for (ShopOrderItem item : items) {
            count += item.getQuantity();
        }
        return count;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getAdminNote() { return adminNote; }
    public void setAdminNote(String adminNote) { this.adminNote = adminNote; }
    public Long getInvoiceId() { return invoiceId; }
    public void setInvoiceId(Long invoiceId) { this.invoiceId = invoiceId; }
    public LocalDateTime getHandledAt() { return handledAt; }
    public void setHandledAt(LocalDateTime handledAt) { this.handledAt = handledAt; }
    public List<ShopOrderItem> getItems() { return items; }
    public void setItems(List<ShopOrderItem> items) { this.items = items; }
}
