package com.billing.controller;

import com.billing.model.Customer;
import com.billing.model.Invoice;
import com.billing.model.ShopOrder;
import com.billing.repository.CustomerRepository;
import com.billing.repository.InvoiceRepository;
import com.billing.repository.ProductRepository;
import com.billing.repository.ShopOrderRepository;
import com.billing.service.CustomerAccountService;
import com.billing.service.EmailService;
import com.billing.service.OrderService;
import com.billing.service.PdfService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** The customer website: register, sign in, choose items, send an order, follow it, get the bill. */
@Controller
@RequestMapping("/shop")
public class ShopController {
    private final CustomerRepository customers;
    private final ProductRepository products;
    private final ShopOrderRepository orders;
    private final InvoiceRepository invoices;
    private final OrderService orderService;
    private final CustomerAccountService accounts;
    private final PdfService pdfService;
    private final EmailService emailService;
    private final BigDecimal taxRate;

    public ShopController(CustomerRepository customers, ProductRepository products,
                          ShopOrderRepository orders, InvoiceRepository invoices,
                          OrderService orderService, CustomerAccountService accounts,
                          PdfService pdfService, EmailService emailService,
                          @Value("${billing.tax-rate:0.10}") BigDecimal taxRate) {
        this.customers = customers;
        this.products = products;
        this.orders = orders;
        this.invoices = invoices;
        this.orderService = orderService;
        this.accounts = accounts;
        this.pdfService = pdfService;
        this.emailService = emailService;
        this.taxRate = taxRate;
    }

    /** The signed-in customer's name, shown in the top bar of every shop page. */
    @ModelAttribute("customerName")
    public String customerName(Authentication authentication) {
        if (!isCustomer(authentication)) {
            return null;
        }
        return customers.findFirstByEmailIgnoreCaseOrderByIdAsc(authentication.getName())
                .map(Customer::getName).orElse(null);
    }

    // ---- sign in / register -------------------------------------------------

    @GetMapping("/login")
    public String login() {
        return "shop-login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegisterForm());
        return "shop-register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult result,
                           RedirectAttributes flash) {
        if (!result.hasFieldErrors("password") && !result.hasFieldErrors("confirmPassword")
                && !Objects.equals(form.getPassword(), form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "The two passwords are not the same");
        }
        if (result.hasErrors()) {
            return "shop-register";
        }
        try {
            accounts.register(form.getName(), form.getEmail(), form.getPhone(), form.getPassword());
        } catch (IllegalArgumentException e) {
            result.reject("register", e.getMessage());
            return "shop-register";
        }
        flash.addFlashAttribute("message", "Your account is ready. Please sign in.");
        return "redirect:/shop/login";
    }

    // ---- choose items and send an order -------------------------------------

    @GetMapping
    public String catalog(Model model) {
        fillCatalog(model);
        return "shop";
    }

    @PostMapping("/orders")
    public String placeOrder(Authentication authentication,
                             @RequestParam(required = false) List<Long> productId,
                             @RequestParam(required = false) List<Integer> quantity,
                             @RequestParam(required = false) String note,
                             Model model, RedirectAttributes flash) {
        Customer customer = current(authentication);
        try {
            ShopOrder order = orderService.place(customer, productId, quantity, note);
            emailService.sendOrderAlert(order);   // tells the company; never blocks the order
            flash.addFlashAttribute("message", "Your order #" + order.getId()
                    + " was sent. The shop will prepare your bill soon.");
            return "redirect:/shop/orders/" + order.getId();
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            fillCatalog(model);
            return "shop";
        }
    }

    // ---- my orders ----------------------------------------------------------

    @GetMapping("/orders")
    public String myOrders(Authentication authentication, Model model) {
        model.addAttribute("orders", orders.findByCustomerOrderByCreatedAtDesc(current(authentication)));
        return "shop-orders";
    }

    @GetMapping("/orders/{id}")
    public String myOrder(@PathVariable Long id, Authentication authentication,
                          Model model, RedirectAttributes flash) {
        ShopOrder order = orders.findByIdAndCustomer(id, current(authentication)).orElse(null);
        if (order == null) {
            flash.addFlashAttribute("error", "We could not find that order.");
            return "redirect:/shop/orders";
        }
        model.addAttribute("order", order);
        return "shop-order";
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id, Authentication authentication, RedirectAttributes flash) {
        ShopOrder order = orders.findByIdAndCustomer(id, current(authentication)).orElse(null);
        if (order == null) {
            flash.addFlashAttribute("error", "We could not find that order.");
            return "redirect:/shop/orders";
        }
        try {
            orderService.cancel(order);
            flash.addFlashAttribute("message", "Order #" + id + " was cancelled.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/shop/orders/" + id;
    }

    /** The customer downloads the bill the shop made from their order. */
    @GetMapping("/orders/{id}/bill")
    public ResponseEntity<byte[]> bill(@PathVariable Long id, Authentication authentication) {
        Customer customer = current(authentication);
        ShopOrder order = orders.findByIdAndCustomer(id, customer).orElse(null);
        if (order == null || order.getInvoiceId() == null) {
            return ResponseEntity.notFound().build();
        }
        Invoice invoice = invoices.findById(order.getInvoiceId()).orElse(null);
        if (invoice == null || !invoice.getCustomer().getId().equals(customer.getId())) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=bill-" + invoice.getId() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfService.generate(invoice));
    }

    // ---- helpers ------------------------------------------------------------

    private void fillCatalog(Model model) {
        model.addAttribute("products", products.findAllByOrderByNameAsc());
        model.addAttribute("categories", products.findCategories());
        model.addAttribute("taxRate", taxRate);
    }

    private Customer current(Authentication authentication) {
        if (!isCustomer(authentication)) {
            throw new AccessDeniedException("Please sign in as a customer.");
        }
        return customers.findFirstByEmailIgnoreCaseOrderByIdAsc(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("This account no longer exists."));
    }

    private static boolean isCustomer(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()));
    }
}
