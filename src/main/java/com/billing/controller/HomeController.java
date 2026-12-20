package com.billing.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    private final String site;

    public HomeController(@Value("${billing.site:all}") String site) {
        this.site = site;
    }

    /**
     * Each website opens on its own start page. Not signed in? The sign-in page of that
     * website appears automatically. Only "all" (both sites on one port) shows a choice.
     */
    @GetMapping("/")
    public String home() {
        if ("customer".equals(site)) {
            return "redirect:/shop";
        }
        if ("company".equals(site)) {
            return "redirect:/invoices";
        }
        return "home";
    }

    /** Sign-in page for the company admin. */
    @GetMapping("/login")
    public String login() {
        return "login";
    }
}
