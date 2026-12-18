package com.hospital.billing;

import com.hospital.exception.ValidationException;

/**
 * Strategy Pattern (Behavioral) + Liskov Substitution Principle (LSP):
 * Interchangeable discount calculation rules. Every concrete strategy obeys the contract
 * that the returned discount is always in {@code [0, subtotal]}.
 */
public interface DiscountStrategy {
    String getName();

    double calculateDiscount(double subtotal);

    class NoDiscountStrategy implements DiscountStrategy {
        @Override
        public String getName() {
            return "No Discount (0%)";
        }

        @Override
        public double calculateDiscount(double subtotal) {
            return 0.0;
        }
    }

    class PercentageDiscountStrategy implements DiscountStrategy {
        private final double percentage;
        private final String label;

        public PercentageDiscountStrategy(String label, double percentage) {
            if (percentage < 0 || percentage > 100) {
                throw new ValidationException("Discount percentage must be between 0 and 100.");
            }
            this.label = label;
            this.percentage = percentage;
        }

        @Override
        public String getName() {
            return label + " (" + String.format("%.0f%%", percentage) + ")";
        }

        @Override
        public double calculateDiscount(double subtotal) {
            return Math.max(0.0, subtotal * (percentage / 100.0));
        }
    }

    class InsuranceDiscountStrategy implements DiscountStrategy {
        private final double coveragePercent;

        public InsuranceDiscountStrategy(double coveragePercent) {
            if (coveragePercent < 0 || coveragePercent > 90) {
                throw new ValidationException("Insurance coverage must be between 0% and 90%.");
            }
            this.coveragePercent = coveragePercent;
        }

        @Override
        public String getName() {
            return "Insurance Coverage (" + String.format("%.0f%%", coveragePercent) + ")";
        }

        @Override
        public double calculateDiscount(double subtotal) {
            return Math.max(0.0, subtotal * (coveragePercent / 100.0));
        }
    }

    class SeniorCitizenDiscountStrategy implements DiscountStrategy {
        @Override
        public String getName() {
            return "Senior Citizen Discount (15%)";
        }

        @Override
        public double calculateDiscount(double subtotal) {
            return Math.max(0.0, subtotal * 0.15);
        }
    }
}
