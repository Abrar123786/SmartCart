package com.smartcart.services;

import com.smartcart.models.ShoppingListItem;
import com.smartcart.models.ShoppingMode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads and validates grocery shopping requirements from shopping-list.csv.
 */
public class CsvShoppingListReader {

    public static final String DEFAULT_CSV_FILENAME = "shopping-list.csv";

    /**
     * Resolves the shopping-list.csv path from {@code -Dshopping.list.path},
     * {@code SHOPPING_LIST_PATH} env var, or standard project locations.
     */
    public static Path resolveDefaultPath() {
        String sysProp = System.getProperty("shopping.list.path", "").trim();
        if (!sysProp.isBlank()) {
            return Path.of(sysProp);
        }
        String envVar = System.getenv("SHOPPING_LIST_PATH");
        if (envVar != null && !envVar.isBlank()) {
            return Path.of(envVar.trim());
        }

        Path direct = Path.of(DEFAULT_CSV_FILENAME);
        if (Files.exists(direct)) {
            return direct;
        }
        Path parent = Path.of("..", DEFAULT_CSV_FILENAME);
        if (Files.exists(parent)) {
            return parent;
        }
        Path dockerDefault = Path.of("/app/data", DEFAULT_CSV_FILENAME);
        if (Files.exists(dockerDefault)) {
            return dockerDefault;
        }
        return direct;
    }

    /**
     * Reads and validates all shopping list rows from the given CSV file path.
     *
     * @param csvPath path to shopping-list.csv
     * @return immutable list of validated {@link ShoppingListItem} objects
     */
    public List<ShoppingListItem> readAndValidate(Path csvPath) {
        if (csvPath == null) {
            throw new IllegalArgumentException("CSV path must not be null.");
        }
        if (!Files.exists(csvPath) || !Files.isRegularFile(csvPath)) {
            throw new IllegalStateException("Shopping list CSV file not found at: " + csvPath.toAbsolutePath());
        }

        List<String> lines;
        try {
            lines = Files.readAllLines(csvPath, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read shopping list CSV: " + csvPath, ex);
        }

        return parseAndValidateLines(lines);
    }

    /**
     * Parses and validates CSV lines (also reusable for unit testing).
     *
     * @param lines raw CSV lines
     * @return immutable list of validated {@link ShoppingListItem} objects
     */
    public List<ShoppingListItem> parseAndValidateLines(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("Shopping list CSV is empty.");
        }

        List<String> nonBlankLines = new ArrayList<>();
        for (String line : lines) {
            if (line != null && !line.trim().isEmpty()) {
                nonBlankLines.add(stripBom(line));
            }
        }

        if (nonBlankLines.size() < 2) {
            throw new IllegalArgumentException(
                    "Shopping list CSV must contain a header row and at least one product row.");
        }

        validateHeader(nonBlankLines.get(0));

        List<ShoppingListItem> items = new ArrayList<>();
        for (int i = 1; i < nonBlankLines.size(); i++) {
            String row = nonBlankLines.get(i);
            int rowNumber = i + 1;
            items.add(parseRow(row, rowNumber));
        }

        return List.copyOf(items);
    }

    private void validateHeader(String headerLine) {
        String[] cols = headerLine.split(",", -1);
        if (cols.length < 3 || cols.length > 4) {
            throw new IllegalArgumentException(
                    "Invalid CSV header '" + headerLine + "'. Expected: product,quantity,mode,brand");
        }
        String c0 = cols[0].trim().toLowerCase(Locale.ROOT);
        String c1 = cols[1].trim().toLowerCase(Locale.ROOT);
        String c2 = cols[2].trim().toLowerCase(Locale.ROOT);
        String c3 = cols.length == 4 ? cols[3].trim().toLowerCase(Locale.ROOT) : "brand";

        if (!"product".equals(c0) || !"quantity".equals(c1) || !"mode".equals(c2) || !"brand".equals(c3)) {
            throw new IllegalArgumentException(
                    "Invalid CSV header '" + headerLine + "'. Expected columns: product,quantity,mode,brand");
        }
    }

    private ShoppingListItem parseRow(String row, int rowNumber) {
        String[] cols = row.split(",", -1);
        if (cols.length < 3 || cols.length > 4) {
            throw new IllegalArgumentException(
                    "Invalid CSV format at line " + rowNumber + ": '" + row
                            + "'. Expected 4 columns: product,quantity,mode,brand");
        }

        String product = cols[0].trim();
        if (product.isEmpty()) {
            throw new IllegalArgumentException("Empty product name at CSV line " + rowNumber + ".");
        }

        String qtyRaw = cols[1].trim();
        int quantity;
        if (!qtyRaw.matches("\\d+")) {
            throw new IllegalArgumentException(
                    "Invalid quantity '" + qtyRaw + "' for '" + product + "' at CSV line " + rowNumber
                            + ". Quantity must be a positive integer.");
        }
        try {
            quantity = Integer.parseInt(qtyRaw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Quantity out of range '" + qtyRaw + "' at CSV line " + rowNumber + ".", ex);
        }
        if (quantity < 1) {
            throw new IllegalArgumentException(
                    "Quantity must be >= 1 for '" + product + "' at CSV line " + rowNumber + ".");
        }

        String modeRaw = cols[2].trim().toUpperCase(Locale.ROOT);
        ShoppingMode mode;
        try {
            mode = ShoppingMode.valueOf(modeRaw);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid shopping mode '" + cols[2].trim() + "' at CSV line " + rowNumber
                            + ". Allowed modes: PREMIUM, BUDGET, BRAND, BALANCED.");
        }

        String brand = cols.length == 4 ? cols[3].trim() : "";
        if (mode == ShoppingMode.BRAND && brand.isEmpty()) {
            throw new IllegalArgumentException(
                    "Preferred brand is required for BRAND mode at CSV line " + rowNumber
                            + " (product: '" + product + "').");
        }

        return new ShoppingListItem(product, quantity, mode, brand);
    }

    private String stripBom(String value) {
        if (value.startsWith("\uFEFF")) {
            return value.substring(1);
        }
        return value;
    }
}
