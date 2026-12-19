package com.billing.controller;

import com.billing.model.Company;
import com.billing.service.CompanyService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/company")
public class CompanyController {
    private final CompanyService companies;

    public CompanyController(CompanyService companies) {
        this.companies = companies;
    }

    @InitBinder("form")
    public void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("id", "sampleItemsAdded");
    }

    @GetMapping
    public String show(Model model) {
        model.addAttribute("form", companies.get());
        return "company";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") Company form,
                       BindingResult result, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return "company";
        }
        companies.update(form);
        flash.addFlashAttribute("message", "Company details saved.");
        return "redirect:/company";
    }
}
