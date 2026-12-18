package com.hospital.billing;

import com.hospital.consultation.LabTestRequest;
import com.hospital.pharmacy.DispenseRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * Decorator Pattern (Structural, Bonus):
 * Concrete component ({@link BaseInvoiceBill}) and charge/discount decorators that dynamically
 * assemble hospital invoices without subclass explosion.
 */
public final class InvoiceDecorators {
    private InvoiceDecorators() {
    }

    public static class BaseInvoiceBill implements Billable {
        @Override
        public List<InvoiceItem> getItems() {
            return new ArrayList<>();
        }

        @Override
        public double getSubtotal() {
            return 0.0;
        }

        @Override
        public double getDiscountAmount() {
            return 0.0;
        }

        @Override
        public String getDiscountLabel() {
            return "No Discount (0%)";
        }
    }

    public abstract static class AbstractInvoiceDecorator implements Billable {
        protected final Billable wrapped;

        protected AbstractInvoiceDecorator(Billable wrapped) {
            this.wrapped = wrapped;
        }

        @Override
        public List<InvoiceItem> getItems() {
            return new ArrayList<>(wrapped.getItems());
        }

        @Override
        public double getSubtotal() {
            return wrapped.getSubtotal();
        }

        @Override
        public double getDiscountAmount() {
            return wrapped.getDiscountAmount();
        }

        @Override
        public String getDiscountLabel() {
            return wrapped.getDiscountLabel();
        }
    }

    public static class ConsultationFeeDecorator extends AbstractInvoiceDecorator {
        private final InvoiceItem item;

        public ConsultationFeeDecorator(Billable wrapped, String doctorName, double consultationFee) {
            super(wrapped);
            this.item = new InvoiceItem("Medical Consultation - " + doctorName, "Consultation", 1, consultationFee);
        }

        @Override
        public List<InvoiceItem> getItems() {
            List<InvoiceItem> list = super.getItems();
            list.add(item);
            return list;
        }

        @Override
        public double getSubtotal() {
            return super.getSubtotal() + item.getLineTotal();
        }
    }

    public static class LabTestChargeDecorator extends AbstractInvoiceDecorator {
        private final List<InvoiceItem> testItems = new ArrayList<>();

        public LabTestChargeDecorator(Billable wrapped, List<LabTestRequest> labTests) {
            super(wrapped);
            if (labTests != null) {
                for (LabTestRequest test : labTests) {
                    testItems.add(new InvoiceItem("Lab Test: " + test.getTestName(), "Lab Test", 1, test.getFee()));
                }
            }
        }

        @Override
        public List<InvoiceItem> getItems() {
            List<InvoiceItem> list = super.getItems();
            list.addAll(testItems);
            return list;
        }

        @Override
        public double getSubtotal() {
            return super.getSubtotal() + testItems.stream().mapToDouble(InvoiceItem::getLineTotal).sum();
        }
    }

    public static class MedicationChargeDecorator extends AbstractInvoiceDecorator {
        private final List<InvoiceItem> medItems = new ArrayList<>();

        public MedicationChargeDecorator(Billable wrapped, List<DispenseRecord> dispensedRecords) {
            super(wrapped);
            if (dispensedRecords != null) {
                for (DispenseRecord rec : dispensedRecords) {
                    medItems.add(new InvoiceItem(
                            "Medication: " + rec.getMedicationName(),
                            "Medication",
                            rec.getQuantityDispensed(),
                            rec.getUnitPrice()
                    ));
                }
            }
        }

        @Override
        public List<InvoiceItem> getItems() {
            List<InvoiceItem> list = super.getItems();
            list.addAll(medItems);
            return list;
        }

        @Override
        public double getSubtotal() {
            return super.getSubtotal() + medItems.stream().mapToDouble(InvoiceItem::getLineTotal).sum();
        }
    }

    public static class DiscountDecorator extends AbstractInvoiceDecorator {
        private final DiscountStrategy discountStrategy;

        public DiscountDecorator(Billable wrapped, DiscountStrategy discountStrategy) {
            super(wrapped);
            this.discountStrategy = discountStrategy != null
                    ? discountStrategy
                    : new DiscountStrategy.NoDiscountStrategy();
        }

        @Override
        public double getDiscountAmount() {
            double computed = discountStrategy.calculateDiscount(wrapped.getSubtotal());
            return Math.min(wrapped.getSubtotal(), Math.max(0.0, computed));
        }

        @Override
        public String getDiscountLabel() {
            return discountStrategy.getName();
        }
    }
}
