package com.smartcart.models;

import java.util.Objects;

/**
 * Represents a single row parsed from shopping-list.csv.
 */
public class ShoppingListItem {

    private final String product;
    private final int quantity;
    private final ShoppingMode mode;
    private final String brand;

    public ShoppingListItem(String product, int quantity, ShoppingMode mode, String brand) {
        if (product == null || product.isBlank()) {
            throw new IllegalArgumentException("Product name must not be blank.");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1 for product: " + product);
        }
        this.mode = Objects.requireNonNull(mode, "ShoppingMode must not be null.");
        String trimmedBrand = brand == null ? "" : brand.trim();
        if (mode == ShoppingMode.BRAND && trimmedBrand.isEmpty()) {
            throw new IllegalArgumentException(
                    "Preferred brand is required for BRAND mode on product: " + product);
        }
        this.product = product.trim();
        this.quantity = quantity;
        this.brand = trimmedBrand.isEmpty() ? null : trimmedBrand;
    }

    public String getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public ShoppingMode getMode() {
        return mode;
    }

    public String getBrand() {
        return brand;
    }

    @Override
    public String toString() {
        return "ShoppingListItem{"
                + "product='" + product + '\''
                + ", quantity=" + quantity
                + ", mode=" + mode
                + ", brand='" + brand + '\''
                + '}';
    }
}
