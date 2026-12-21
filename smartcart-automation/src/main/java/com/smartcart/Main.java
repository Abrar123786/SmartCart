package com.smartcart;

import com.smartcart.driver.DriverManager;
import com.smartcart.models.Product;
import com.smartcart.models.ShoppingListItem;
import com.smartcart.models.ShoppingMode;
import com.smartcart.models.ShoppingPreferences;
import com.smartcart.pages.CartPage;
import com.smartcart.pages.CartPage.CartItem;
import com.smartcart.pages.HomePage;
import com.smartcart.pages.ProductsPage;
import com.smartcart.services.CartValidationService;
import com.smartcart.services.CartValidationService.CartValidationSummary;
import com.smartcart.services.CartValidationService.ItemValidationResult;
import com.smartcart.services.CartValidationService.SelectionAttempt;
import com.smartcart.services.CsvShoppingListReader;
import com.smartcart.services.HtmlReportGenerator;
import com.smartcart.services.ProductSelectionService;
import com.smartcart.services.ProductSelectionService.ScoredProduct;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.json.Json;

/**
 * Entry point for SmartCart grocery shopping automation.
 * Reads shopping requirements from shopping-list.csv by default (non-interactive for Docker/Jenkins),
 * drives Selenium WebDriver across all four shopping modes, validates actual cart & localStorage
 * persistence, and generates SmartCart-Automation-Report.html.
 */
public class Main {

    /**
     * Value object pairing a product search keyword with desired quantity.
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

    public static void main(String[] args) {
        List<String> argList = args == null ? Collections.emptyList() : Arrays.asList(args);

        if (argList.contains("--validate-only")) {
            runCsvValidationOnly();
            return;
        }

        int verifyIndex = argList.indexOf("--verify-report");
        if (verifyIndex >= 0) {
            String reportPath = (verifyIndex + 1 < argList.size())
                    ? argList.get(verifyIndex + 1)
                    : HtmlReportGenerator.resolveOutputDirectory()
                            .resolve(HtmlReportGenerator.VALIDATION_JSON_FILENAME)
                            .toString();
            runReportVerification(Path.of(reportPath));
            return;
        }

        if (argList.contains("--interactive")) {
            runInteractiveMode();
            return;
        }

        boolean deferValidationExit = argList.contains("--defer-validation-exit");
        runCsvAutomation(deferValidationExit);
    }

    private static void runCsvValidationOnly() {
        try {
            Path csvPath = CsvShoppingListReader.resolveDefaultPath();
            CsvShoppingListReader reader = new CsvShoppingListReader();
            List<ShoppingListItem> items = reader.readAndValidate(csvPath);

            System.out.println("CSV Input Validation PASSED: " + csvPath.toAbsolutePath());
            for (int i = 0; i < items.size(); i++) {
                ShoppingListItem item = items.get(i);
                System.out.printf("  %d. %s | Qty: %d | Mode: %s%s%n",
                        i + 1,
                        item.getProduct(),
                        item.getQuantity(),
                        item.getMode().getDisplayName(),
                        item.getBrand() != null ? " | Brand: " + item.getBrand() : "");
            }
        } catch (Exception ex) {
            System.err.println("CSV Input Validation FAILED: " + ex.getMessage());
            System.exit(1);
        }
    }

    private static void runReportVerification(Path jsonReportPath) {
        try {
            if (!Files.exists(jsonReportPath)) {
                throw new IllegalStateException("Validation result file not found: " + jsonReportPath.toAbsolutePath());
            }
            String jsonText = Files.readString(jsonReportPath, StandardCharsets.UTF_8);
            Map<String, Object> report = new Json().toType(jsonText, Json.MAP_TYPE);

            boolean overallPassed = Boolean.TRUE.equals(report.get("overallPassed"));
            boolean persistenceVerified = Boolean.TRUE.equals(report.get("persistenceVerified"));
            int totalRequested = ((Number) report.get("totalRequestedProducts")).intValue();
            int succeeded = ((Number) report.get("succeededProducts")).intValue();
            int failed = ((Number) report.get("failedProducts")).intValue();

            System.out.println("====================================================");
            System.out.println("             CART VALIDATION GATE");
            System.out.println("====================================================");
            System.out.printf("Requested: %d | Succeeded: %d | Failed: %d | Persistence: %s%n",
                    totalRequested, succeeded, failed, persistenceVerified ? "VERIFIED" : "FAILED");

            Object itemsObj = report.get("items");
            if (itemsObj instanceof List<?> rawItems) {
                for (Object rawItem : rawItems) {
                    if (rawItem instanceof Map<?, ?> map) {
                        System.out.printf(" - %s | Mode: %s | Expected: %s | Actual: %s | %s (%s)%n",
                                map.get("requestedProduct"),
                                map.get("mode"),
                                map.get("expectedQuantity"),
                                map.get("actualQuantity"),
                                map.get("status"),
                                map.get("message"));
                    }
                }
            }

            if (!overallPassed || failed > 0 || !persistenceVerified) {
                System.err.println("CART VALIDATION FAILED: Pipeline marked as FAILURE.");
                System.exit(1);
            }

            System.out.println("CART VALIDATION PASSED.");
        } catch (Exception ex) {
            System.err.println("Cart validation check failed: " + ex.getMessage());
            System.exit(1);
        }
    }

    private static void runCsvAutomation(boolean deferValidationExit) {
        Path csvPath = CsvShoppingListReader.resolveDefaultPath();
        CsvShoppingListReader reader = new CsvShoppingListReader();
        List<ShoppingListItem> shoppingList;

        try {
            shoppingList = reader.readAndValidate(csvPath);
        } catch (Exception ex) {
            System.err.println("Failed to load shopping-list.csv: " + ex.getMessage());
            System.exit(1);
            return;
        }

        CartValidationSummary summary = executeCsvShoppingWorkflow(shoppingList, csvPath);
        if (!deferValidationExit && !summary.isOverallPassed()) {
            System.err.println("Cart validation FAILED (" + summary.getFailedProducts() + " failed product(s)).");
            System.exit(1);
        }
        System.exit(0);
    }

    /**
     * Executes the complete CSV-driven Selenium shopping, cart validation, and HTML reporting workflow.
     */
    public static CartValidationSummary executeCsvShoppingWorkflow(
            List<ShoppingListItem> shoppingList,
            Path sourceCsvPath) {
        ProductSelectionService selectionService = new ProductSelectionService();
        CartValidationService validationService = new CartValidationService();
        HtmlReportGenerator reportGenerator = new HtmlReportGenerator();

        String baseUrl = HomePage.resolveBaseUrl();
        Path reportDir = HtmlReportGenerator.resolveOutputDirectory();
        WebDriver driver = null;

        try {
            printCsvBanner(shoppingList, sourceCsvPath, baseUrl);

            driver = DriverManager.createChromeDriver(true);
            HomePage homePage = new HomePage(driver, baseUrl);
            homePage.open();

            if (!homePage.isAccessible()) {
                throw new IllegalStateException("SmartCart homepage is not accessible at " + baseUrl);
            }

            ProductsPage productsPage = new ProductsPage(driver);
            List<SelectionAttempt> attempts = new ArrayList<>();
            Map<String, Integer> expectedQtyById = new LinkedHashMap<>();

            for (ShoppingListItem item : shoppingList) {
                productsPage.searchProduct(item.getProduct());
                List<Product> candidates = productsPage.getAllProducts();

                if (candidates.isEmpty()) {
                    String msg = "No matching products found on SmartCart for '" + item.getProduct() + "'.";
                    System.out.println("UNAVAILABLE: " + msg);
                    attempts.add(new SelectionAttempt(item, null, 0.0, "", msg));
                    continue;
                }

                List<ScoredProduct> ranked = selectionService.rankProductsForMode(
                        item.getMode(), candidates, item.getBrand());
                printCsvComparisonSection(item, ranked);

                Optional<ScoredProduct> winnerOpt = selectionService.selectProductForMode(
                        item.getMode(), candidates, item.getBrand());

                if (winnerOpt.isEmpty()) {
                    String msg = (item.getMode() == ShoppingMode.BRAND)
                            ? "No product from brand '" + item.getBrand() + "' available for '" + item.getProduct() + "'."
                            : "No eligible in-stock product found for '" + item.getProduct() + "'.";
                    System.out.println("UNAVAILABLE: " + msg);
                    attempts.add(new SelectionAttempt(item, null, 0.0, "", msg));
                    continue;
                }

                ScoredProduct winner = winnerOpt.get();
                Product chosen = winner.getProduct();
                printCsvSelectionReport(item, winner);

                productsPage.addProductToCart(chosen.getId());
                System.out.println("Adding to cart... SUCCESS");
                System.out.println();

                expectedQtyById.merge(chosen.getId(), item.getQuantity(), Integer::sum);
                attempts.add(new SelectionAttempt(
                        item, chosen, winner.getSmartScore(), winner.getSelectionReason(), ""));
            }

            List<CartItem> domItems = Collections.emptyList();
            List<CartItem> storageItems = Collections.emptyList();
            double subtotal = 0.0;
            double deliveryCharge = 0.0;
            double cartTotal = 0.0;
            boolean refreshCompleted = false;

            if (!expectedQtyById.isEmpty()) {
                CartPage cartPage = productsPage.openCart();
                for (Map.Entry<String, Integer> entry : expectedQtyById.entrySet()) {
                    if (entry.getValue() > 1) {
                        cartPage.updateItemQuantity(entry.getKey(), entry.getValue());
                    }
                }

                cartPage.refreshAndWait();
                refreshCompleted = true;

                domItems = cartPage.getCartItems();
                storageItems = cartPage.getCartItemsFromLocalStorage();
                subtotal = cartPage.getSubtotal();
                deliveryCharge = cartPage.getDeliveryCharge();
                cartTotal = cartPage.getCartTotal();
            }

            CartValidationSummary summary = validationService.validate(
                    baseUrl,
                    attempts,
                    domItems,
                    storageItems,
                    subtotal,
                    deliveryCharge,
                    cartTotal,
                    refreshCompleted);

            Path htmlReportPath = reportGenerator.writeReports(summary, reportDir);
            printValidationSummary(summary, htmlReportPath);

            if (!summary.isOverallPassed()) {
                DriverManager.quitDriver(driver);
            } else {
                String cartUrl = baseUrl.replaceAll("/+$", "") + "/cart";
                if (DriverManager.isRemoteExecution()) {
                    System.out.println("Remote Chrome session kept open at " + cartUrl
                            + " (noVNC: http://localhost:7900).");
                } else {
                    System.out.println("Chrome browser kept open at " + cartUrl + " for manual inspection.");
                }
            }
            return summary;
        } catch (Exception ex) {
            System.err.println("SmartCart CSV automation failed: " + ex.getMessage());
            ex.printStackTrace(System.err);
            DriverManager.quitDriver(driver);
            throw new IllegalStateException("SmartCart CSV automation failed: " + ex.getMessage(), ex);
        }
    }

    private static void runInteractiveMode() {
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

    // ==================== INTERACTIVE HELPERS (PRESERVED) ====================

    public static List<String> parseProductNames(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Shopping list cannot be empty. Please enter at least one product name.");
        }

        String[] segments = rawInput.split(",", -1);
        Map<String, String> uniqueOrdered = new LinkedHashMap<>();
        for (String segment : segments) {
            String trimmed = segment.trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException(
                        "Empty product name found. Please enter valid product names separated by commas.");
            }
            uniqueOrdered.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }

        if (uniqueOrdered.isEmpty()) {
            throw new IllegalArgumentException(
                    "Shopping list cannot be empty. Please enter at least one product name.");
        }
        return List.copyOf(uniqueOrdered.values());
    }

    public static Optional<Integer> parsePositiveQuantity(String rawQuantity) {
        if (rawQuantity == null) {
            return Optional.empty();
        }
        String trimmed = rawQuantity.trim();
        if (!trimmed.matches("\\d+")) {
            return Optional.empty();
        }
        try {
            int parsed = Integer.parseInt(trimmed);
            return parsed > 0 ? Optional.of(parsed) : Optional.empty();
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }

    public static Optional<ShoppingMode> parseMenuChoice(String rawChoice) {
        return ShoppingMode.fromMenuInput(rawChoice);
    }

    public static List<String> promptForProductNames(Scanner scanner, PrintStream out) {
        out.println("========== SMARTCART AUTOMATION ==========");
        out.println();
        out.println("Enter the products you want to purchase.");
        out.println();

        while (true) {
            out.println("Enter product names separated by commas:");
            out.println("Example: Atta, Rice, Cooking Oil, Sugar");
            out.print("> ");
            if (!scanner.hasNextLine()) {
                throw new IllegalStateException("No console input available for product list.");
            }
            String raw = scanner.nextLine();
            try {
                return parseProductNames(raw);
            } catch (IllegalArgumentException ex) {
                out.println("Invalid input: " + ex.getMessage());
                out.println();
            }
        }
    }

    public static Map<String, Integer> promptForProductQuantities(
            Scanner scanner,
            PrintStream out,
            List<String> productNames) {
        if (productNames == null || productNames.isEmpty()) {
            throw new IllegalArgumentException("Product list must not be empty.");
        }

        Map<String, Integer> requirements = new LinkedHashMap<>();
        out.println();
        for (String productName : productNames) {
            out.println("Product: " + productName);
            Integer validQty = null;
            while (validQty == null) {
                out.print("Quantity: ");
                if (!scanner.hasNextLine()) {
                    throw new IllegalStateException(
                            "No console input available for quantity of '" + productName + "'.");
                }
                String rawQty = scanner.nextLine();
                Optional<Integer> parsed = parsePositiveQuantity(rawQty);
                if (parsed.isPresent()) {
                    validQty = parsed.get();
                } else {
                    out.println("Invalid quantity '" + rawQty.trim()
                            + "'. Please enter a positive whole number (1 or greater).");
                }
            }
            out.println();
            requirements.put(productName, validQty);
        }
        return requirements;
    }

    public static ShoppingPreferences promptForModeAndPreferences(
            Scanner scanner,
            PrintStream out,
            Map<String, Integer> requirements) {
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

        return new ShoppingPreferences(selectedMode, preferredBrand, requirements);
    }

    public static ShoppingPreferences promptForPreferences(Scanner scanner, PrintStream out) {
        List<String> productNames = promptForProductNames(scanner, out);
        Map<String, Integer> requirements = promptForProductQuantities(scanner, out, productNames);
        return promptForModeAndPreferences(scanner, out, requirements);
    }

    public static void executeShoppingWorkflow(ShoppingPreferences preferences) {
        List<ShoppingListItem> items = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : preferences.getProductRequirements().entrySet()) {
            items.add(new ShoppingListItem(
                    entry.getKey(),
                    entry.getValue(),
                    preferences.getMode(),
                    preferences.getPreferredBrand()));
        }
        CartValidationSummary summary = executeCsvShoppingWorkflow(items, Path.of("interactive-input"));
        if (!summary.isOverallPassed()) {
            System.exit(1);
        }
        System.exit(0);
    }

    // ==================== REPORTING & LOGGING HELPERS ====================

    private static void printCsvBanner(
            List<ShoppingListItem> shoppingList,
            Path sourceCsvPath,
            String baseUrl) {
        System.out.println("====================================================");
        System.out.println("             SMARTCART AUTOMATION (CSV)");
        System.out.println("====================================================");
        System.out.println("CSV Source: " + sourceCsvPath.toAbsolutePath());
        System.out.println("Target Frontend: " + baseUrl);
        System.out.println("Shopping Requirements (" + shoppingList.size() + "):");
        for (int i = 0; i < shoppingList.size(); i++) {
            ShoppingListItem item = shoppingList.get(i);
            System.out.printf("  %d. %s - Qty: %d - Mode: %s%s%n",
                    i + 1,
                    item.getProduct(),
                    item.getQuantity(),
                    item.getMode().getDisplayName(),
                    item.getBrand() != null ? " (" + item.getBrand() + ")" : "");
        }
        System.out.println();
    }

    private static void printCsvComparisonSection(ShoppingListItem item, List<ScoredProduct> ranked) {
        System.out.println("----------------------------------------------------");
        System.out.println("PRODUCT COMPARISON: " + item.getProduct().toUpperCase(Locale.ROOT)
                + " (" + item.getMode().getDisplayName() + " MODE)");
        System.out.println("----------------------------------------------------");
        if (ranked.isEmpty()) {
            System.out.println("No matching eligible alternatives found.");
            System.out.println();
            return;
        }
        for (ScoredProduct scored : ranked) {
            Product p = scored.getProduct();
            System.out.printf(Locale.ROOT, " - %s (%s) | Brand: %s | Price: Rs. %s | Rating: %.1f | Score: %.2f%n",
                    p.getName(), p.getId(), p.getBrand(), formatMoney(p.getPrice()),
                    p.getRating(), scored.getSmartScore());
        }
        System.out.println();
    }

    private static void printCsvSelectionReport(ShoppingListItem item, ScoredProduct winner) {
        Product p = winner.getProduct();
        System.out.println("================================================");
        System.out.println("             SHOPPING SELECTION REPORT");
        System.out.println("================================================");
        System.out.println("Mode: " + item.getMode().getDisplayName()
                + (item.getBrand() != null ? " (" + item.getBrand() + ")" : ""));
        System.out.println("Selected: " + p.getName() + " (ID: " + p.getId() + ")");
        System.out.println("Brand: " + p.getBrand() + " | Price: Rs. " + formatMoney(p.getPrice())
                + String.format(Locale.ROOT, " | Rating: %.1f/5 | Score: %.2f", p.getRating(), winner.getSmartScore()));
        System.out.println("Reason: " + winner.getSelectionReason());
        System.out.println("================================================");
    }

    private static void printValidationSummary(CartValidationSummary summary, Path htmlReportPath) {
        System.out.println("====================================================");
        System.out.println("             FINAL CART VALIDATION SUMMARY");
        System.out.println("====================================================");
        for (ItemValidationResult r : summary.getItemResults()) {
            System.out.printf(" - %-14s | Expected: %2d | Actual: %2d | %-7s | %s (%s)%n",
                    r.getRequestedProduct(),
                    r.getExpectedQuantity(),
                    r.getActualQuantity(),
                    r.getStatus(),
                    r.getSelectedProductName(),
                    r.getMessage());
        }
        if (!summary.getCartErrors().isEmpty()) {
            System.out.println("Cart Errors: " + summary.getCartErrors());
        }
        System.out.println("----------------------------------------------------");
        System.out.println("Items Subtotal: Rs. " + formatMoney(summary.getCartSubtotal()));
        System.out.println("Delivery Charges: "
                + (summary.getDeliveryCharge() == 0.0 ? "FREE" : "Rs. " + formatMoney(summary.getDeliveryCharge())));
        System.out.println("Grand Total: Rs. " + formatMoney(summary.getCartTotal()));
        System.out.println("Refresh & localStorage Persistence: "
                + (summary.isPersistenceVerified() ? "VERIFIED" : "FAILED"));
        System.out.println("Overall Status: " + (summary.isOverallPassed() ? "PASSED" : "FAILED"));
        System.out.println("HTML Report Generated: " + htmlReportPath.toAbsolutePath());
        System.out.println("====================================================");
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
            out.println(mode.getMenuOption() + ". " + mode.getDisplayName());
            out.println("   " + mode.getDescription());
            out.println();
        }
        out.println("================================================");
    }

    private static String formatMoney(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
