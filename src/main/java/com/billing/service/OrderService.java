package com.billing.service;

import com.billing.model.Customer;
import com.billing.model.Invoice;
import com.billing.model.OrderStatus;
import com.billing.model.Product;
import com.billing.model.ShopOrder;
import com.billing.model.ShopOrderItem;
import com.billing.repository.ProductRepository;
import com.billing.repository.ShopOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Orders sent from the customer website. All methods throw IllegalArgumentException
 * with a message that is safe to show to the person.
 */
@Service
public class OrderService {
    private final ShopOrderRepository orders;
    private final ProductRepository products;
    private final InvoiceService invoiceService;

    public OrderService(ShopOrderRepository orders, ProductRepository products, InvoiceService invoiceService) {
        this.orders = orders;
        this.products = products;
        this.invoiceService = invoiceService;
    }

    /** Customer sends an order. productIds and quantities are parallel lists from the form. */
    @Transactional
    public ShopOrder place(Customer customer, List<Long> productIds, List<Integer> quantities, String note) {
        Map<Long, Integer> wanted = new LinkedHashMap<>();
        int rows = productIds == null ? 0 : productIds.size();
        for (int i = 0; i < rows; i++) {
            Long productId = productIds.get(i);
            if (productId == null) {
                continue;
            }
            Integer qty = (quantities != null && i < quantities.size()) ? quantities.get(i) : null;
            if (qty == null || qty < 1) {
                throw new IllegalArgumentException("Choose a quantity of 1 or more for every item.");
            }
            wanted.merge(productId, qty, Integer::sum);
        }
        if (wanted.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one item.");
        }

        ShopOrder order = new ShopOrder();
        order.setCustomer(customer);
        order.setNote(clean(note, 500));

        for (Map.Entry<Long, Integer> entry : wanted.entrySet()) {
            Product product = products.findById(entry.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("An item you chose is no longer sold."));
            int qty = entry.getValue();
            if (product.getStock() == 0) {
                throw new IllegalArgumentException(product.getName() + " is out of stock.");
            }
            if (qty > product.getStock()) {
                throw new IllegalArgumentException("Only " + product.getStock() + " of "
                        + product.getName() + " left.");
            }
            order.getItems().add(new ShopOrderItem(order, product.getId(), product.getName(),
                    product.getPrice(), qty));
        }
        return orders.save(order);
    }

    /** The shop turns a waiting order into a bill. Either everything happens or nothing does. */
    @Transactional
    public Invoice bill(Long orderId) {
        ShopOrder order = find(orderId);
        requirePending(order);

        List<Long> productIds = new ArrayList<>();
        List<Integer> quantities = new ArrayList<>();
        for (ShopOrderItem item : order.getItems()) {
            productIds.add(item.getProductId());
            quantities.add(item.getQuantity());
        }
        Invoice invoice = invoiceService.create(order.getCustomer().getId(), productIds, quantities);

        order.setStatus(OrderStatus.BILLED);
        order.setInvoiceId(invoice.getId());
        order.setHandledAt(LocalDateTime.now());
        orders.save(order);
        return invoice;
    }

    @Transactional
    public void reject(Long orderId, String reason) {
        ShopOrder order = find(orderId);
        requirePending(order);
        order.setStatus(OrderStatus.REJECTED);
        order.setAdminNote(clean(reason, 500));
        order.setHandledAt(LocalDateTime.now());
        orders.save(order);
    }

    /** The customer takes back an order the shop has not handled yet. */
    @Transactional
    public void cancel(ShopOrder order) {
        requirePending(order);
        order.setStatus(OrderStatus.CANCELLED);
        order.setHandledAt(LocalDateTime.now());
        orders.save(order);
    }

    private ShopOrder find(Long id) {
        return orders.findById(id).orElseThrow(() -> new IllegalArgumentException("That order does not exist."));
    }

    private static void requirePending(ShopOrder order) {
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalArgumentException("This order has already been handled.");
        }
    }

    private static String clean(String text, int max) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }
}
