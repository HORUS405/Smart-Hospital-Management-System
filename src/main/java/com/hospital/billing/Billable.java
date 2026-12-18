package com.hospital.billing;

import java.util.List;

/**
 * Decorator Pattern (Structural, Bonus):
 * Component interface representing a billable invoice calculation that can be
 * dynamically wrapped with consultation fees, lab test charges, medication charges, and discounts.
 */
public interface Billable {
    List<InvoiceItem> getItems();

    double getSubtotal();

    double getDiscountAmount();

    String getDiscountLabel();

    default double getTotal() {
        return Math.max(0.0, getSubtotal() - getDiscountAmount());
    }
}
