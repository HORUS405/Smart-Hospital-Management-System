package com.hospital.pharmacy;

/**
 * Domain model representing a medication in the hospital pharmacy inventory.
 */
public class Medication {
    private String id;
    private String name;
    private String genericName;
    private String category;
    private double unitPrice;
    private int stockQuantity;
    private int reorderThreshold;
    private String unit;
    private boolean active;

    public Medication() {
    }

    public Medication(String id, String name, String genericName, String category,
                      double unitPrice, int stockQuantity, int reorderThreshold,
                      String unit, boolean active) {
        this.id = id;
        this.name = name;
        this.genericName = genericName;
        this.category = category;
        this.unitPrice = unitPrice;
        this.stockQuantity = stockQuantity;
        this.reorderThreshold = reorderThreshold;
        this.unit = unit;
        this.active = active;
    }

    public boolean isLowStock() {
        return stockQuantity > 0 && stockQuantity <= reorderThreshold;
    }

    public boolean isOutOfStock() {
        return stockQuantity <= 0;
    }

    public String getStockStatusLabel() {
        if (isOutOfStock()) {
            return "OUT OF STOCK";
        }
        if (isLowStock()) {
            return "LOW STOCK";
        }
        return "IN STOCK";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGenericName() {
        return genericName;
    }

    public void setGenericName(String genericName) {
        this.genericName = genericName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public int getReorderThreshold() {
        return reorderThreshold;
    }

    public void setReorderThreshold(int reorderThreshold) {
        this.reorderThreshold = reorderThreshold;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return name + " (" + stockQuantity + " " + unit + " avail.)";
    }
}
