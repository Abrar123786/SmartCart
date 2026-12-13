package com.smartcart.models;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Encapsulates user shopping preferences including selected mode,
 * optional preferred brand, and ordered grocery item requirements with quantities.
 */
public class ShoppingPreferences {

    private final ShoppingMode mode;
    private final String preferredBrand;
    private final Map<String, Integer> productRequirements;

    public ShoppingPreferences(
            ShoppingMode mode,
            String preferredBrand,
            Map<String, Integer> productRequirements) {
        this.mode = Objects.requireNonNull(mode, "ShoppingMode must not be null.");
        String trimmedBrand = preferredBrand == null ? "" : preferredBrand.trim();
        if (mode == ShoppingMode.BRAND && trimmedBrand.isEmpty()) {
            throw new IllegalArgumentException("Preferred brand must not be empty in BRAND mode.");
        }
        this.preferredBrand = trimmedBrand.isEmpty() ? null : trimmedBrand;

        if (productRequirements == null || productRequirements.isEmpty()) {
            throw new IllegalArgumentException("Product requirements must not be null or empty.");
        }

        Map<String, Integer> validated = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : productRequirements.entrySet()) {
            String keyword = entry.getKey() == null ? "" : entry.getKey().trim();
            Integer qty = entry.getValue();
            if (keyword.isEmpty()) {
                throw new IllegalArgumentException("Requirement keyword must not be blank.");
            }
            if (qty == null || qty < 1) {
                throw new IllegalArgumentException("Requirement quantity must be >= 1 for: " + keyword);
            }
            validated.put(keyword, qty);
        }
        this.productRequirements = Collections.unmodifiableMap(validated);
    }

    public ShoppingMode getMode() {
        return mode;
    }

    public String getPreferredBrand() {
        return preferredBrand;
    }

    public Map<String, Integer> getProductRequirements() {
        return productRequirements;
    }
}
