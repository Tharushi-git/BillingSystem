package com.billing.model;

public enum OrderStatus {
    PENDING("Waiting for the shop", "st-pending"),
    BILLED("Bill ready", "st-billed"),
    REJECTED("Declined", "st-rejected"),
    CANCELLED("Cancelled", "st-cancelled");

    private final String label;
    private final String css;

    OrderStatus(String label, String css) {
        this.label = label;
        this.css = css;
    }

    public String getLabel() { return label; }
    public String getCss() { return css; }
}
