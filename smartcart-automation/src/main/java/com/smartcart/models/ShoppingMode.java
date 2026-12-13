package com.smartcart.models;

import java.util.Optional;

/**
 * Supported intelligent grocery shopping preference modes.
 */
public enum ShoppingMode {

    PREMIUM(1, "PREMIUM", "Prioritize highly rated, premium products."),
    BUDGET(2, "BUDGET", "Find the cheapest available products."),
    BRAND(3, "BRAND", "Purchase products from your preferred brand."),
    BALANCED(4, "BALANCED", "Balance product ratings and prices.");

    private final int menuOption;
    private final String displayName;
    private final String description;

    ShoppingMode(int menuOption, String displayName, String description) {
        this.menuOption = menuOption;
        this.displayName = displayName;
        this.description = description;
    }

    public int getMenuOption() {
        return menuOption;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Parses a console menu choice string ("1"-"4") into a {@link ShoppingMode}.
     *
     * @param rawChoice user input string
     * @return matching ShoppingMode, or empty if invalid
     */
    public static Optional<ShoppingMode> fromMenuInput(String rawChoice) {
        if (rawChoice == null) {
            return Optional.empty();
        }
        String trimmed = rawChoice.trim();
        for (ShoppingMode mode : values()) {
            if (String.valueOf(mode.menuOption).equals(trimmed)) {
                return Optional.of(mode);
            }
        }
        return Optional.empty();
    }
}
