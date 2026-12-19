package com.billing.service;

import com.billing.model.Company;
import com.billing.model.Invoice;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;

@Service
public class EmailService {
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String from;
    private final CompanyService companyService;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                        @Value("${spring.mail.username:}") String from,
                        CompanyService companyService) {
        this.mailSenderProvider = mailSenderProvider;
        this.from = from;
        this.companyService = companyService;
    }

    public void sendInvoice(Invoice inv, byte[] pdf) throws MessagingException {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || from == null || from.isBlank()) {
            throw new IllegalStateException(
                    "Email is not set up. Set the MAIL_USER and MAIL_PASSWORD environment variables.");
        }
        Company company = companyService.get();

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        try {
            helper.setFrom(from, company.getName());   // customers see the company name as the sender
        } catch (UnsupportedEncodingException e) {
            helper.setFrom(from);
        }
        helper.setTo(inv.getCustomer().getEmail());
        helper.setSubject("Your bill #" + inv.getId() + " from " + company.getName());
        helper.setText(body(inv, company));
        helper.addAttachment("invoice-" + inv.getId() + ".pdf", new ByteArrayResource(pdf));
        mailSender.send(message);
    }

    private static String body(Invoice inv, Company company) {
        StringBuilder text = new StringBuilder();
        text.append("Hello ").append(inv.getCustomer().getName()).append(",\n\n");
        text.append("Thank you for shopping at ").append(company.getName()).append(".\n");
        text.append("Your bill #").append(inv.getId()).append(" is attached as a PDF.\n");
        text.append(String.format("Total: Rs. %,.2f%n%n", inv.getTotal()));
        text.append(company.getName());
        if (company.getAddress() != null) {
            text.append("\n").append(company.getAddress());
        }
        if (company.getPhone() != null) {
            text.append("\n").append(company.getPhone());
        }
        return text.toString();
    }
}
