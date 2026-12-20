package com.billing.service;

import com.billing.model.Invoice;
import com.billing.repository.InvoiceRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** Emails a bill to its customer. Never throws: it returns a readable reason when it fails. */
@Service
public class InvoiceMailer {
    private final EmailService emailService;
    private final PdfService pdfService;
    private final InvoiceRepository invoices;

    public InvoiceMailer(EmailService emailService, PdfService pdfService, InvoiceRepository invoices) {
        this.emailService = emailService;
        this.pdfService = pdfService;
        this.invoices = invoices;
    }

    /** Returns null when the email was sent, or the reason it was not. */
    public String trySend(Invoice invoice) {
        try {
            emailService.sendInvoice(invoice, pdfService.generate(invoice));
            invoice.setEmailedAt(LocalDateTime.now());
            invoices.save(invoice);
            return null;
        } catch (Exception e) {
            return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        }
    }
}
