package com.billing.config;

import com.billing.model.Company;
import com.billing.model.OrderStatus;
import com.billing.repository.ShopOrderRepository;
import com.billing.service.CompanyService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@ControllerAdvice
public class GlobalControllerAdvice {
    private final CompanyService companyService;
    private final ShopOrderRepository orders;

    public GlobalControllerAdvice(CompanyService companyService, ShopOrderRepository orders) {
        this.companyService = companyService;
        this.orders = orders;
    }

    /** Every page can show the company name in the top bar. */
    @ModelAttribute("company")
    public Company company() {
        return companyService.get();
    }

    /** The admin menu shows how many customer orders are waiting. */
    @ModelAttribute("pendingOrders")
    public long pendingOrders() {
        return orders.countByStatus(OrderStatus.PENDING);
    }

    /** A picture bigger than the upload limit comes back to the Items page with a message. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String pictureTooLarge() {
        return "redirect:/products?tooBig";
    }
}
