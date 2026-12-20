package com.billing.controller;

import com.billing.model.Invoice;
import com.billing.model.ShopOrder;
import com.billing.repository.ShopOrderRepository;
import com.billing.service.InvoiceMailer;
import com.billing.service.OrderService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** The company (admin) side of customer orders. */
@Controller
@RequestMapping("/orders")
public class OrderController {
    private final ShopOrderRepository orders;
    private final OrderService orderService;
    private final InvoiceMailer mailer;
    private final boolean autoEmail;

    public OrderController(ShopOrderRepository orders, OrderService orderService, InvoiceMailer mailer,
                           @Value("${billing.auto-email:true}") boolean autoEmail) {
        this.orders = orders;
        this.orderService = orderService;
        this.mailer = mailer;
        this.autoEmail = autoEmail;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("orders", orders.findAllByOrderByCreatedAtDesc());
        return "orders";
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model, RedirectAttributes flash) {
        ShopOrder order = orders.findById(id).orElse(null);
        if (order == null) {
            flash.addFlashAttribute("error", "That order does not exist.");
            return "redirect:/orders";
        }
        model.addAttribute("order", order);
        model.addAttribute("autoEmail", autoEmail);
        return "order-view";
    }

    /** Turns the order into a bill, and emails the bill to the customer. */
    @PostMapping("/{id}/bill")
    public String bill(@PathVariable Long id, RedirectAttributes flash) {
        try {
            Invoice invoice = orderService.bill(id);
            String where = invoice.getCustomer().getEmail();
            if (!autoEmail) {
                flash.addFlashAttribute("message", "Order #" + id + " was billed as bill #" + invoice.getId() + ".");
            } else {
                String problem = mailer.trySend(invoice);
                if (problem == null) {
                    flash.addFlashAttribute("message", "Order #" + id + " was billed and the bill was emailed to "
                            + where + ".");
                } else {
                    flash.addFlashAttribute("error", "Order #" + id + " was billed as bill #" + invoice.getId()
                            + ", but the email was not sent: " + problem);
                }
            }
            return "redirect:/invoices/" + invoice.getId();
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/orders/" + id;
        }
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id,
                         @RequestParam(required = false) String reason,
                         RedirectAttributes flash) {
        try {
            orderService.reject(id, reason);
            flash.addFlashAttribute("message", "Order #" + id + " was declined.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/orders/" + id;
    }
}
