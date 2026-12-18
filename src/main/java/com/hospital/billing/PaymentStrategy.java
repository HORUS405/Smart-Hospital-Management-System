package com.hospital.billing;

import com.hospital.exception.ValidationException;

/**
 * Strategy Pattern (Behavioral) + Liskov Substitution Principle (LSP):
 * Interchangeable payment processing strategies. Each strategy validates method-specific
 * rules and returns a normalized confirmation note without violating the base contract.
 */
public interface PaymentStrategy {
    String getMethodName();

    String processPayment(double amount, String referenceNote);

    class CashPaymentStrategy implements PaymentStrategy {
        @Override
        public String getMethodName() {
            return "Cash";
        }

        @Override
        public String processPayment(double amount, String referenceNote) {
            if (amount <= 0) {
                throw new ValidationException("Cash payment amount must be positive.");
            }
            return (referenceNote == null || referenceNote.isBlank()) ? "Cash received at counter" : referenceNote.trim();
        }
    }

    class CardPaymentStrategy implements PaymentStrategy {
        @Override
        public String getMethodName() {
            return "Credit/Debit Card";
        }

        @Override
        public String processPayment(double amount, String referenceNote) {
            if (amount <= 0) {
                throw new ValidationException("Card payment amount must be positive.");
            }
            String ref = (referenceNote == null || referenceNote.isBlank()) ? "POS-APPROVED" : referenceNote.trim();
            return "Card Auth: " + ref;
        }
    }

    class InsurancePaymentStrategy implements PaymentStrategy {
        @Override
        public String getMethodName() {
            return "Insurance Claim";
        }

        @Override
        public String processPayment(double amount, String referenceNote) {
            if (amount <= 0) {
                throw new ValidationException("Insurance claim amount must be positive.");
            }
            String ref = (referenceNote == null || referenceNote.isBlank()) ? "INS-CLAIM" : referenceNote.trim();
            return "Insurance Policy Ref: " + ref;
        }
    }

    class MobileWalletPaymentStrategy implements PaymentStrategy {
        @Override
        public String getMethodName() {
            return "Mobile Wallet (InstaPay / Vodafone Cash)";
        }

        @Override
        public String processPayment(double amount, String referenceNote) {
            if (amount <= 0) {
                throw new ValidationException("Mobile wallet amount must be positive.");
            }
            String ref = (referenceNote == null || referenceNote.isBlank()) ? "WALLET-TXN" : referenceNote.trim();
            return "Wallet Ref: " + ref;
        }
    }
}
