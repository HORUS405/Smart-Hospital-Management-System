package com.hospital.consultation;

/**
 * Focused interface (Interface Segregation Principle - ISP) allowing
 * {@link ConsultationFacade} to trigger invoice generation without depending
 * on payment processing or reporting methods of the Billing module.
 */
@FunctionalInterface
public interface InvoiceTrigger {
    String createInvoiceForConsultation(ConsultationRecord record);
}
