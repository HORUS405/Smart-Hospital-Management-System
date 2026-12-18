package com.hospital.billing;

import java.time.LocalDateTime;

/**
 * Immutable audit entry for a full or partial payment applied to an invoice.
 */
public class PaymentRecord {
    private String id;
    private String invoiceId;
    private double amount;
    private String paymentMethod;
    private String referenceNote;
    private String recordedBy;
    private LocalDateTime paidAt;

    public PaymentRecord() {
    }

    public PaymentRecord(String id, String invoiceId, double amount, String paymentMethod,
                         String referenceNote, String recordedBy, LocalDateTime paidAt) {
        this.id = id;
        this.invoiceId = invoiceId;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.referenceNote = referenceNote;
        this.recordedBy = recordedBy;
        this.paidAt = paidAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(String invoiceId) {
        this.invoiceId = invoiceId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getReferenceNote() {
        return referenceNote;
    }

    public void setReferenceNote(String referenceNote) {
        this.referenceNote = referenceNote;
    }

    public String getRecordedBy() {
        return recordedBy;
    }

    public void setRecordedBy(String recordedBy) {
        this.recordedBy = recordedBy;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }
}
