package com.smartcart;

import com.smartcart.driver.DriverManager;
import com.smartcart.models.Product;
import com.smartcart.models.ShoppingMode;
import com.smartcart.models.ShoppingPreferences;
import com.smartcart.pages.CartPage;
import com.smartcart.pages.CartPage.CartItem;
import com.smartcart.pages.HomePage;
import com.smartcart.pages.ProductsPage;
import com.smartcart.services.ProductSelectionService;
import com.smartcart.services.ProductSelectionService.ScoredProduct;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import org.openqa.selenium.WebDriver;

/**
 * Interactive entry point for SmartCart intelligent grocery shopping automation.
 * Supports four preference modes (PREMIUM, BUDGET, BRAND, BALANCED) via a console startup menu,
 * executes Selenium browser automation, verifies cart & localStorage persistence across refresh,
 * and leaves Chrome open on the Cart page for manual inspection.
 */
public class Main {

    /**
     * Configurable shopping requirement pairing a product search keyword with desired quantity.
     */
    public record ShoppingRequirement(String keyword, int quantity) {
        public ShoppingRequirement {
            if (keyword == null || keyword.isBlank()) {
                throw new IllegalArgumentException("Requirement keyword must not be blank.");
            }
            if (quantity < 1) {
                throw new IllegalArgumentException("Requirement quantity must be at least 1.");
            }
        }
    }

    /**
     * Default grocery requirements and quantities retained independently from Selenium logic.
     */
    public static Map<String, Integer> getDefaultRequirementsMap() {
        Map<String, Integer> requirements = new LinkedHashMap<>();
        requirements.put("Atta", 1);
        requirements.put("Milk", 2);
        requirements.put("Sugar", 1);
        requirements.put("Rice", 1);
        requirements.put("Tea", 1);
        return requirements;
    }

    /**
     * Parses a raw menu choice string into a ShoppingMode (1-4 only).
     */
    public static Optional<ShoppingMode> parseMenuChoice(String rawChoice) {
        return ShoppingMode.fromMenuInput(rawChoice);
    }

    /**
     * Displays the interactive startup menu, validates choice (1-4) and optional brand input,
     * and returns populated {@link ShoppingPreferences}.
     */
    public static ShoppingPreferences promptForPreferences(Scanner scanner, PrintStream out) {
        printStartupMenu(out);

        ShoppingMode selectedMode = null;
        while (selectedMode == null) {
            out.print("Enter your choice (1-4): ");
            if (!scanner.hasNextLine()) {
                throw new IllegalStateException("No console input available for shopping mode selection.");
            }
            String input = scanner.nextLine();
            Optional<ShoppingMode> parsed = parseMenuChoice(input);
            if (parsed.isPresent()) {
                selectedMode = parsed.get();
            } else {
                out.println("Invalid choice '" + input.trim() + "'. Please enter 1, 2, 3, or 4.");
            }
        }

        String preferredBrand = null;
        if (selectedMode == ShoppingMode.BRAND) {
            while (preferredBrand == null) {
                out.print("Enter your preferred brand: ");
                if (!scanner.hasNextLine()) {
                    throw new IllegalStateException("No console input available for preferred brand.");
                }
                String brandInput = scanner.nextLine().trim();
                if (brandInput.isEmpty()) {
                    out.println("Brand name cannot be empty. Please enter a valid brand name.");
                } else {
                    preferredBrand = brandInput;
                }
            }
        }

        return new ShoppingPreferences(selectedMode, preferredBrand, getDefaultRequirementsMap());
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        ShoppingPreferences preferences;
        try {
            preferences = promptForPreferences(scanner, System.out);
        } catch (Exception ex) {
            System.err.println("Startup input error: " + ex.getMessage());
            System.exit(1);
            return;
        }

        executeShoppingWorkflow(preferences);
    }

    /**
     * Runs the complete Selenium shopping workflow for the given {@link ShoppingPreferences}.
     */
    public static void executeShoppingWorkflow(ShoppingPreferences preferences) {
        ProductSelectionService selectionService = new ProductSelectionService();
        WebDriver driver = null;

        try {
            printWorkflowBanner(preferences);

            // Launch Chrome with detach=true so Chrome remains open for manual inspection
            driver = DriverManager.createChromeDriver(true);
            HomePage homePage = new HomePage(driver);
            homePage.open();

            if (!homePage.isAccessible()) {
                throw new IllegalStateException("SmartCart homepage is not accessible at " + HomePage.DEFAULT_URL);
            }

            ProductsPage productsPage = new ProductsPage(driver);
            Map<String, Integer> selectedQuantitiesById = new LinkedHashMap<>();
            List<String> skippedRequirements = new ArrayList<>();

            for (Map.Entry<String, Integer> entry : preferences.getProductRequirements().entrySet()) {
                String keyword = entry.getKey();
                int requestedQty = entry.getValue();

                productsPage.searchProduct(keyword);
                List<Product> candidates = productsPage.getAllProducts();
                List<ScoredProduct> ranked = selectionService.rankProductsForMode(
                        preferences.getMode(),
                        candidates,
                        preferences.getPreferredBrand());

                printComparisonSection(keyword, preferences, ranked);

                Optional<ScoredProduct> winnerOpt = selectionService.selectProductForMode(
                        preferences.getMode(),
                        candidates,
                        preferences.getPreferredBrand());

                if (winnerOpt.isEmpty()) {
                    String skipMessage = (preferences.getMode() == ShoppingMode.BRAND)
                            ? String.format(
                                    "No product from preferred brand '%s' is available for '%s'. Skipping requirement.",
                                    preferences.getPreferredBrand(),
                                    keyword)
                            : String.format("No eligible product found for '%s'. Skipping requirement.", keyword);
                    System.out.println(skipMessage);
                    System.out.println();
                    skippedRequirements.add(keyword);
                    continue;
                }

                ScoredProduct winner = winnerOpt.get();
                Product chosen = winner.getProduct();

                printSelectionReport(preferences, winner);

                productsPage.addProductToCart(chosen.getId());
                System.out.println("Adding to cart... SUCCESS");
                System.out.println();

                selectedQuantitiesById.merge(chosen.getId(), requestedQty, Integer::sum);
            }

            if (selectedQuantitiesById.isEmpty()) {
                System.out.println("----------------------------------------------------");
                System.out.println("No products matched your shopping preferences. Cart remains empty.");
                System.out.println("Skipped requirements: " + skippedRequirements);
                System.out.println("----------------------------------------------------");
                System.exit(0);
                return;
            }

            CartPage cartPage = productsPage.openCart();
            for (Map.Entry<String, Integer> entry : selectedQuantitiesById.entrySet()) {
                if (entry.getValue() > 1) {
                    cartPage.updateItemQuantity(entry.getKey(), entry.getValue());
                }
            }

            // Refresh cart page and verify DOM + localStorage persistence
            cartPage.refreshAndWait();

            List<CartItem> cartItems = cartPage.getCartItems();
            double subtotal = cartPage.getSubtotal();
            double deliveryCharge = cartPage.getDeliveryCharge();
            double cartTotal = cartPage.getCartTotal();

            verifyCartContents("DOM after refresh", selectedQuantitiesById, cartItems, subtotal, deliveryCharge, cartTotal);

            String localStorageJson = cartPage.getCartLocalStorageJson();
            List<CartItem> storedItems = cartPage.getCartItemsFromLocalStorage();
            verifyLocalStorageContents(selectedQuantitiesById, storedItems, subtotal);

            printFinalCartReport(preferences, cartItems, skippedRequirements, subtotal, deliveryCharge, cartTotal, localStorageJson);

            // Keep detached Chrome open at http://localhost:5173/cart without clearing localStorage
            System.exit(0);
        } catch (Exception ex) {
            System.err.println("SmartCart shopping automation failed: " + ex.getMessage());
            ex.printStackTrace(System.err);
            DriverManager.quitDriver(driver);
            System.exit(1);
        }
    }

    private static void printStartupMenu(PrintStream out) {
        out.println("================================================");
        out.println("             SMARTCART AUTOMATION");
        out.println("       Intelligent Grocery Shopping System");
        out.println("================================================");
        out.println();
        out.println("Choose your shopping preference:");
        out.println();
        for (ShoppingMode mode : ShoppingMode.values()) {
            out.println(mode.getMenuOption() + ". " + mode.getDisplayName() + (mode == ShoppingMode.BRAND ? " PREFERENCE" : " SHOPPING"));
            out.println("   " + mode.getDescription());
            out.println();
        }
        out.println("================================================");
    }

    private static void printWorkflowBanner(ShoppingPreferences preferences) {
        System.out.println();
        System.out.println("====================================================");
        System.out.println("             SMARTCART AUTOMATION");
        System.out.println("====================================================");
        System.out.println("Active Mode: " + preferences.getMode().getDisplayName());
        if (preferences.getMode() == ShoppingMode.BRAND) {
            System.out.println("Preferred Brand: " + preferences.getPreferredBrand());
        }
        System.out.println();
        System.out.println("Shopping Requirements:");
        int idx = 1;
        for (Map.Entry<String, Integer> entry : preferences.getProductRequirements().entrySet()) {
            System.out.printf("%d. %s - Quantity: %d%n", idx++, entry.getKey(), entry.getValue());
        }
        System.out.println();
    }

    private static void printComparisonSection(
            String keyword,
            ShoppingPreferences preferences,
            List<ScoredProduct> ranked) {
        System.out.println("----------------------------------------------------");
        System.out.println("PRODUCT COMPARISON: " + keyword.toUpperCase(Locale.ROOT)
                + " (" + preferences.getMode().getDisplayName() + " MODE)");
        System.out.println("----------------------------------------------------");
        System.out.println();

        if (ranked.isEmpty()) {
            System.out.println("No matching eligible alternatives found.");
            System.out.println();
            return;
        }

        for (ScoredProduct scored : ranked) {
            Product p = scored.getProduct();
            System.out.println("Product: " + p.getName() + " (ID: " + p.getId() + ")");
            System.out.println("Brand: " + p.getBrand() + " | Weight: " + p.getWeight());
            System.out.println("Price: Rs. " + formatMoney(p.getPrice()));
            System.out.printf(Locale.ROOT, "Rating: %.1f/5%n", p.getRating());
            System.out.printf(Locale.ROOT, "Smart Score: %.2f%n", scored.getSmartScore());
            System.out.println();
        }
    }

    private static void printSelectionReport(ShoppingPreferences preferences, ScoredProduct winner) {
        Product p = winner.getProduct();
        System.out.println("================================================");
        System.out.println("             SHOPPING SELECTION REPORT");
        System.out.println("================================================");
        System.out.println();
        System.out.println("Shopping Mode: " + preferences.getMode().getDisplayName());
        if (preferences.getMode() == ShoppingMode.BRAND) {
            System.out.println("Preferred Brand: " + preferences.getPreferredBrand());
        }
        System.out.println();
        System.out.println("Product: " + p.getName() + " (ID: " + p.getId() + ")");
        System.out.println("Brand: " + p.getBrand());
        System.out.println("Price: Rs. " + formatMoney(p.getPrice()));
        System.out.printf(Locale.ROOT, "Rating: %.1f/5%n", p.getRating());
        System.out.printf(Locale.ROOT, "Smart Score: %.2f%n", winner.getSmartScore());
        System.out.println();
        System.out.println("Selection Reason:");
        System.out.println(winner.getSelectionReason());
        System.out.println();
        System.out.println("================================================");
    }

    private static void verifyCartContents(
            String stage,
            Map<String, Integer> expectedQuantities,
            List<CartItem> actualItems,
            double subtotal,
            double deliveryCharge,
            double cartTotal) {

        if (actualItems.size() != expectedQuantities.size()) {
            throw new IllegalStateException(String.format(
                    "[%s] Cart product count mismatch. Expected %d distinct products, found %d.",
                    stage, expectedQuantities.size(), actualItems.size()));
        }

        double computedSubtotal = 0.0;
        for (CartItem item : actualItems) {
            Integer expectedQty = expectedQuantities.get(item.getProductId());
            if (expectedQty == null) {
                throw new IllegalStateException(
                        "[" + stage + "] Unexpected product in cart: " + item.getName() + " (" + item.getProductId() + ")");
            }
            if (item.getQuantity() != expectedQty) {
                throw new IllegalStateException(String.format(
                        "[%s] Quantity mismatch for %s: expected %d, actual %d.",
                        stage, item.getName(), expectedQty, item.getQuantity()));
            }
            double expectedLineSubtotal = item.getUnitPrice() * item.getQuantity();
            if (Math.abs(item.getSubtotal() - expectedLineSubtotal) > 0.01) {
                throw new IllegalStateException(String.format(
                        "[%s] Subtotal mismatch for %s: expected %.2f, actual %.2f.",
                        stage, item.getName(), expectedLineSubtotal, item.getSubtotal()));
            }
            computedSubtotal += item.getSubtotal();
        }

        if (Math.abs(computedSubtotal - subtotal) > 0.01) {
            throw new IllegalStateException(String.format(
                    "[%s] Cart subtotal mismatch: computed %.2f vs DOM %.2f.",
                    stage, computedSubtotal, subtotal));
        }
        if (Math.abs((subtotal + deliveryCharge) - cartTotal) > 0.01) {
            throw new IllegalStateException(String.format(
                    "[%s] Cart grand total mismatch: expected %.2f vs DOM %.2f.",
                    stage, subtotal + deliveryCharge, cartTotal));
        }
    }

    private static void verifyLocalStorageContents(
            Map<String, Integer> expectedQuantities,
            List<CartItem> storedItems,
            double expectedSubtotal) {

        if (storedItems.isEmpty()) {
            throw new IllegalStateException("localStorage['smartcart_cart'] is empty!");
        }
        if (storedItems.size() != expectedQuantities.size()) {
            throw new IllegalStateException(String.format(
                    "localStorage product count mismatch. Expected %d, found %d.",
                    expectedQuantities.size(), storedItems.size()));
        }

        double storedSubtotal = 0.0;
        for (CartItem stored : storedItems) {
            Integer expectedQty = expectedQuantities.get(stored.getProductId());
            if (expectedQty == null) {
                throw new IllegalStateException(
                        "Unexpected product ID in localStorage: " + stored.getProductId());
            }
            if (stored.getQuantity() != expectedQty) {
                throw new IllegalStateException(String.format(
                        "localStorage quantity mismatch for %s: expected %d, found %d.",
                        stored.getProductId(), expectedQty, stored.getQuantity()));
            }
            storedSubtotal += stored.getSubtotal();
        }

        if (Math.abs(storedSubtotal - expectedSubtotal) > 0.01) {
            throw new IllegalStateException(String.format(
                    "localStorage subtotal (%.2f) does not match cart subtotal (%.2f).",
                    storedSubtotal, expectedSubtotal));
        }
    }

    private static void printFinalCartReport(
            ShoppingPreferences preferences,
            List<CartItem> cartItems,
            List<String> skippedRequirements,
            double subtotal,
            double deliveryCharge,
            double cartTotal,
            String localStorageJson) {
        System.out.println("----------------------------------------------------");
        System.out.println("FINAL SHOPPING CART (" + preferences.getMode().getDisplayName() + " MODE)");
        System.out.println("----------------------------------------------------");
        System.out.println();

        int totalQuantity = 0;
        for (int i = 0; i < cartItems.size(); i++) {
            CartItem item = cartItems.get(i);
            totalQuantity += item.getQuantity();
            System.out.println((i + 1) + ". " + item.getName() + " (ID: " + item.getProductId() + ")");
            System.out.println("   Quantity: " + item.getQuantity()
                    + " | Unit Price: Rs. " + formatMoney(item.getUnitPrice())
                    + " | Subtotal: Rs. " + formatMoney(item.getSubtotal()));
            System.out.println();
        }

        if (!skippedRequirements.isEmpty()) {
            System.out.println("Skipped Requirements (not available in selected brand): " + skippedRequirements);
        }
        System.out.println("----------------------------------------------------");
        System.out.println("Total Products: " + cartItems.size());
        System.out.println("Total Quantity: " + totalQuantity);
        System.out.println("Items Subtotal: Rs. " + formatMoney(subtotal));
        System.out.println("Delivery Charges: " + (deliveryCharge == 0.0 ? "FREE" : "Rs. " + formatMoney(deliveryCharge)));
        System.out.println("Total Cart Value: Rs. " + formatMoney(cartTotal));
        System.out.println("----------------------------------------------------");
        System.out.println("localStorage['" + CartPage.CART_STORAGE_KEY + "']: " + localStorageJson);
        System.out.println("----------------------------------------------------");
        System.out.println();
        System.out.println("Chrome browser kept open at http://localhost:5173/cart for manual inspection.");
        System.out.println("SHOPPING AUTOMATION COMPLETED SUCCESSFULLY.");
    }

    private static String formatMoney(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
