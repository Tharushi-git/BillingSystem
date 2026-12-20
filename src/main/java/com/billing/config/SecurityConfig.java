package com.billing.config;

import com.billing.model.Customer;
import com.billing.repository.CustomerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sign-in rules for the two websites (see SiteFilter for how they are kept apart):
 *  - the customer website (/shop/...): customers register and sign in with their email.
 *  - the company website (everything else): one admin account.
 * Which of them exist depends on billing.site, so the customer copy of the application
 * does not even contain the admin login, and the company copy has no customer login.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private static final String COMPANY_SIDE = "'${billing.site:all}' != 'customer'";
    private static final String CUSTOMER_SIDE = "'${billing.site:all}' != 'company'";
    private static final String CUSTOMER_ONLY = "'${billing.site:all}' == 'customer'";

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ------------------------------------------------------------------ company website

    /** Checks the admin sign-in against ADMIN_USERNAME / ADMIN_PASSWORD. */
    @Bean
    @ConditionalOnExpression(COMPANY_SIDE)
    public DaoAuthenticationProvider adminAuthProvider(
            PasswordEncoder encoder,
            @Value("${billing.admin.username:admin}") String adminUser,
            @Value("${billing.admin.password:admin123}") String adminPassword) {
        if ("admin123".equals(adminPassword)) {
            log.warn("The admin password is still the default 'admin123'. "
                    + "Set ADMIN_PASSWORD to something private before sharing this site.");
        }
        String hash = encoder.encode(adminPassword);

        UserDetailsService adminUsers = username -> {
            if (username == null || !username.equals(adminUser)) {
                throw new UsernameNotFoundException("Unknown admin");
            }
            // A new object every time: Spring wipes the password from the one it is given.
            return User.withUsername(adminUser).password(hash).roles("ADMIN").build();
        };
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(adminUsers);
        provider.setPasswordEncoder(encoder);
        return provider;
    }

    @Bean
    @Order(2)
    @ConditionalOnExpression(COMPANY_SIDE)
    public SecurityFilterChain adminChain(
            HttpSecurity http,
            @Qualifier("adminAuthProvider") DaoAuthenticationProvider adminAuthProvider) throws Exception {
        http
                .authenticationProvider(adminAuthProvider)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/error", "/favicon.ico",
                                "/css/**", "/js/**", "/uploads/**").permitAll()
                        .anyRequest().hasRole("ADMIN"))
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/invoices", true)
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?loggedOut"))
                .exceptionHandling(ex -> ex.accessDeniedHandler((request, response, denied) ->
                        response.sendRedirect(request.getContextPath() + "/login?denied")));
        return http.build();
    }

    // ------------------------------------------------------------------ customer website

    /** Checks customer sign-ins against the customers table (email + password). */
    @Bean
    @ConditionalOnExpression(CUSTOMER_SIDE)
    public DaoAuthenticationProvider customerAuthProvider(PasswordEncoder encoder, CustomerRepository customers) {
        UserDetailsService customerUsers = email -> {
            String address = email == null ? "" : email.trim();
            Customer customer = customers.findFirstByEmailIgnoreCaseOrderByIdAsc(address).orElse(null);
            if (customer == null || !customer.isOnlineAccount()) {
                throw new UsernameNotFoundException("No account for " + address);
            }
            return User.withUsername(customer.getEmail())
                    .password(customer.getPasswordHash())
                    .roles("CUSTOMER")
                    .build();
        };
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customerUsers);
        provider.setPasswordEncoder(encoder);
        return provider;
    }

    @Bean
    @Order(1)
    @ConditionalOnExpression(CUSTOMER_SIDE)
    public SecurityFilterChain shopChain(
            HttpSecurity http,
            @Qualifier("customerAuthProvider") DaoAuthenticationProvider customerAuthProvider) throws Exception {
        http
                .securityMatcher("/shop", "/shop/**")
                .authenticationProvider(customerAuthProvider)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/shop/login", "/shop/register").permitAll()
                        .anyRequest().hasRole("CUSTOMER"))
                .formLogin(form -> form
                        .loginPage("/shop/login")
                        .loginProcessingUrl("/shop/login")
                        .defaultSuccessUrl("/shop", true)
                        .failureUrl("/shop/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/shop/logout")
                        .logoutSuccessUrl("/shop/login?loggedOut"))
                .exceptionHandling(ex -> ex.accessDeniedHandler((request, response, denied) ->
                        response.sendRedirect(request.getContextPath() + "/shop/login?denied")));
        return http.build();
    }

    /** In the customer copy, anything that is not a customer page or a shared file is refused. */
    @Bean
    @Order(2)
    @ConditionalOnExpression(CUSTOMER_ONLY)
    public SecurityFilterChain customerSiteFallbackChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/error", "/favicon.ico", "/css/**", "/js/**", "/uploads/**").permitAll()
                .anyRequest().denyAll());
        return http.build();
    }
}