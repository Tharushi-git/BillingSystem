package com.billing.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Keeps the two websites apart. This application can run as:
 *   billing.site=company   only the company (admin) pages. Any /shop address answers "not found".
 *   billing.site=customer  only the customer pages (/shop). Admin addresses answer "not found".
 *   billing.site=all       both together on one port (handy for quick testing).
 * It runs before everything else, so a page of the other site is never even reached.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SiteFilter extends OncePerRequestFilter {
    private final String site;

    public SiteFilter(@Value("${billing.site:all}") String site) {
        if (!"all".equals(site) && !"company".equals(site) && !"customer".equals(site)) {
            throw new IllegalStateException(
                    "billing.site must be company, customer or all, but it is '" + site + "'");
        }
        this.site = site;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // getServletPath() is already decoded and cleaned of "/../" tricks by the server.
        String path = request.getServletPath();
        if (!allowed(path)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean allowed(String path) {
        if ("all".equals(site)) {
            return true;
        }
        boolean shopPage = path.equals("/shop") || path.startsWith("/shop/");
        if ("company".equals(site)) {
            return !shopPage;
        }
        // customer site: its own pages plus the files they need
        boolean sharedFile = path.startsWith("/css/") || path.startsWith("/js/")
                || path.startsWith("/uploads/") || path.equals("/error") || path.equals("/favicon.ico");
        return shopPage || sharedFile || path.equals("/");
    }
}
