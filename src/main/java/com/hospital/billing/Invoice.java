package com.hospital.billing;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Domain model representing a patient's hospital invoice and payment history.
 */
public class Invoice {
    private String id;
    private String appointmentId;
    private String consultationId;
    private String patientId;
    private String doctorId;
    private List<InvoiceItem> items;
    private double subtotal;
    private double discountAmount;
    private String discountLabel;
    private double totalAmount;
    private double amountPaid;
    private InvoiceStatus status;
    private List<PaymentRecord> payments;
    private LocalDateTime createdAt;

    public Invoice() {
        this.items = new ArrayList<>();
        this.payments = new ArrayList<>();
    }

    public Invoice(String id, String appointmentId, String consultationId, String patientId,
                   String doctorId, List<InvoiceItem> items, double subtotal,
                   double discountAmount, String discountLabel, double totalAmount,
                   LocalDateTime createdAt) {
        this.id = id;
        this.appointmentId = appointmentId;
        this.consultationId = consultationId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
        this.subtotal = round2(subtotal);
        this.discountAmount = round2(discountAmount);
        this.discountLabel = discountLabel == null ? "No Discount" : discountLabel;
        this.totalAmount = round2(totalAmount);
        this.amountPaid = 0.0;
        this.status = this.totalAmount <= 0.009 ? InvoiceStatus.PAID : InvoiceStatus.UNPAID;
        this.payments = new ArrayList<>();
        this.createdAt = createdAt;
    }

    public double getRemainingBalance() {
        return Math.max(0.0, round2(totalAmount - amountPaid));
    }

    public void recalculateStatus() {
        if (amountPaid <= 0.009 && totalAmount > 0.009) {
            this.status = InvoiceStatus.UNPAID;
        } else if (amountPaid + 0.009 >= totalAmount) {
            this.status = InvoiceStatus.PAID;
        } else {
            this.status = InvoiceStatus.PARTIALLY_PAID;
        }
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getConsultationId() {
        return consultationId;
    }

    public void setConsultationId(String consultationId) {
        this.consultationId = consultationId;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public List<InvoiceItem> getItems() {
        return items;
    }

    public void setItems(List<InvoiceItem> items) {
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
    }

    public double getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(double subtotal) {
        this.subtotal = round2(subtotal);
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(double discountAmount) {
        this.discountAmount = round2(discountAmount);
    }

    public String getDiscountLabel() {
        return discountLabel;
    }

    public void setDiscountLabel(String discountLabel) {
        this.discountLabel = discountLabel;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = round2(totalAmount);
    }

    public double getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(double amountPaid) {
        this.amountPaid = round2(amountPaid);
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public void setStatus(InvoiceStatus status) {
        this.status = status;
    }

    public List<PaymentRecord> getPayments() {
        return payments;
    }

    public void setPayments(List<PaymentRecord> payments) {
        this.payments = payments != null ? new ArrayList<>(payments) : new ArrayList<>();
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
