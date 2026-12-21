package com.smartcart.tests;

import com.smartcart.models.Product;
import com.smartcart.models.ShoppingListItem;
import com.smartcart.models.ShoppingMode;
import com.smartcart.pages.CartPage.CartItem;
import com.smartcart.services.CartValidationService;
import com.smartcart.services.CartValidationService.CartValidationSummary;
import com.smartcart.services.CartValidationService.SelectionAttempt;
import com.smartcart.services.CsvShoppingListReader;
import com.smartcart.services.HtmlReportGenerator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Unit tests for CSV shopping list parsing/validation, cart validation rules,
 * and SmartCart-Automation-Report.html generation (no browser required).
 */
public class CsvAndCartValidationTest {

    private final CsvShoppingListReader csvReader = new CsvShoppingListReader();
    private final CartValidationService validationService = new CartValidationService();
    private final HtmlReportGenerator reportGenerator = new HtmlReportGenerator();

    @Test(groups = "unit", description = "Valid shopping-list.csv rows parse into ShoppingListItem objects")
    public void testValidCsvParsing() {
        List<String> lines = List.of(
                "product,quantity,mode,brand",
                "Atta,2,BUDGET,",
                "Rice,3,BALANCED,",
                "Butter,1,PREMIUM,",
                "Oil,2,BRAND,Fortune");

        List<ShoppingListItem> items = csvReader.parseAndValidateLines(lines);

        Assert.assertEquals(items.size(), 4);
        Assert.assertEquals(items.get(0).getProduct(), "Atta");
        Assert.assertEquals(items.get(0).getQuantity(), 2);
        Assert.assertEquals(items.get(0).getMode(), ShoppingMode.BUDGET);
        Assert.assertNull(items.get(0).getBrand());

        Assert.assertEquals(items.get(3).getProduct(), "Oil");
        Assert.assertEquals(items.get(3).getQuantity(), 2);
        Assert.assertEquals(items.get(3).getMode(), ShoppingMode.BRAND);
        Assert.assertEquals(items.get(3).getBrand(), "Fortune");
    }

    @Test(groups = "unit", description = "Invalid CSV inputs (empty, bad header, zero qty, invalid mode, missing brand) throw errors")
    public void testInvalidCsvInputsRejected() {
        Assert.assertThrows(IllegalArgumentException.class,
                () -> csvReader.parseAndValidateLines(List.of()));
        Assert.assertThrows(IllegalArgumentException.class,
                () -> csvReader.parseAndValidateLines(List.of("name,qty,mode", "Atta,1,BUDGET,")));
        Assert.assertThrows(IllegalArgumentException.class,
                () -> csvReader.parseAndValidateLines(List.of("product,quantity,mode,brand", "Atta,0,BUDGET,")));
        Assert.assertThrows(IllegalArgumentException.class,
                () -> csvReader.parseAndValidateLines(List.of("product,quantity,mode,brand", "Atta,2,UNKNOWN,")));
        Assert.assertThrows(IllegalArgumentException.class,
                () -> csvReader.parseAndValidateLines(List.of("product,quantity,mode,brand", "Oil,2,BRAND,")));
        Assert.assertThrows(IllegalArgumentException.class,
                () -> csvReader.parseAndValidateLines(List.of("product,quantity,mode,brand", ",2,BUDGET,")));
    }

    @Test(groups = "unit", description = "CartValidationService passes when DOM, localStorage, quantities, and totals match CSV")
    public void testCartValidationPassesWhenAllItemsMatch() {
        ShoppingListItem reqAtta = new ShoppingListItem("Atta", 2, ShoppingMode.BUDGET, null);
        ShoppingListItem reqOil = new ShoppingListItem("Oil", 2, ShoppingMode.BRAND, "Fortune");

        Product prodAtta = new Product("sc-122", "Patanjali Whole Wheat Chakki Atta", "Patanjali", 205, 240, 4.2, 1620, "5 kg");
        Product prodOil = new Product("sc-130", "Fortune Kachi Ghani Pure Mustard Oil", "Fortune", 162, 195, 4.7, 3420, "1 L");

        List<SelectionAttempt> attempts = List.of(
                new SelectionAttempt(reqAtta, prodAtta, 100.0, "Lowest price", ""),
                new SelectionAttempt(reqOil, prodOil, 95.2, "Preferred brand Fortune", ""));

        List<CartItem> domItems = List.of(
                new CartItem("sc-122", "Patanjali Whole Wheat Chakki Atta", 205, 2, 410),
                new CartItem("sc-130", "Fortune Kachi Ghani Pure Mustard Oil", 162, 2, 324));

        CartValidationSummary summary = validationService.validate(
                "http://frontend",
                attempts,
                domItems,
                domItems,
                734.0,
                0.0,
                734.0,
                true);

        Assert.assertTrue(summary.isOverallPassed());
        Assert.assertTrue(summary.isPersistenceVerified());
        Assert.assertEquals(summary.getTotalRequestedProducts(), 2);
        Assert.assertEquals(summary.getSucceededProducts(), 2);
        Assert.assertEquals(summary.getFailedProducts(), 0);
        Assert.assertTrue(summary.getCartErrors().isEmpty());
    }

    @Test(groups = "unit", description = "CartValidationService fails on unavailable product, quantity mismatch, or missing localStorage")
    public void testCartValidationFailsOnMismatchOrUnavailableProduct() {
        ShoppingListItem reqAtta = new ShoppingListItem("Atta", 2, ShoppingMode.BUDGET, null);
        ShoppingListItem reqMissing = new ShoppingListItem("UnicornItem", 1, ShoppingMode.BALANCED, null);

        Product prodAtta = new Product("sc-122", "Patanjali Whole Wheat Chakki Atta", "Patanjali", 205, 240, 4.2, 1620, "5 kg");

        List<SelectionAttempt> attempts = List.of(
                new SelectionAttempt(reqAtta, prodAtta, 100.0, "Lowest price", ""),
                new SelectionAttempt(reqMissing, null, 0.0, "", "No matching products found on SmartCart."));

        // Wrong quantity (1 instead of 2) and missing from localStorage
        List<CartItem> domItems = List.of(
                new CartItem("sc-122", "Patanjali Whole Wheat Chakki Atta", 205, 1, 205));

        CartValidationSummary summary = validationService.validate(
                "http://frontend",
                attempts,
                domItems,
                List.of(),
                205.0,
                25.0,
                230.0,
                true);

        Assert.assertFalse(summary.isOverallPassed());
        Assert.assertFalse(summary.isPersistenceVerified());
        Assert.assertEquals(summary.getTotalRequestedProducts(), 2);
        Assert.assertEquals(summary.getSucceededProducts(), 0);
        Assert.assertEquals(summary.getFailedProducts(), 2);
        Assert.assertEquals(summary.getItemResults().get(0).getStatus(), "FAILED");
        Assert.assertEquals(summary.getItemResults().get(1).getStatus(), "FAILED");
    }

    @Test(groups = "unit", description = "HtmlReportGenerator produces SmartCart-Automation-Report.html and companion JSON")
    public void testHtmlAndJsonReportGeneration() throws Exception {
        ShoppingListItem reqAtta = new ShoppingListItem("Atta", 2, ShoppingMode.BUDGET, null);
        Product prodAtta = new Product("sc-122", "Patanjali Whole Wheat Chakki Atta", "Patanjali", 205, 240, 4.2, 1620, "5 kg");

        List<SelectionAttempt> attempts = List.of(
                new SelectionAttempt(reqAtta, prodAtta, 100.0, "Lowest price", ""));
        List<CartItem> domItems = List.of(
                new CartItem("sc-122", "Patanjali Whole Wheat Chakki Atta", 205, 2, 410));

        CartValidationSummary summary = validationService.validate(
                "http://frontend", attempts, domItems, domItems, 410.0, 25.0, 435.0, true);

        Path tempDir = Files.createTempDirectory("smartcart-report-test");
        Path htmlFile = reportGenerator.writeReports(summary, tempDir);
        Path jsonFile = tempDir.resolve(HtmlReportGenerator.VALIDATION_JSON_FILENAME);

        Assert.assertTrue(Files.exists(htmlFile));
        Assert.assertTrue(Files.exists(jsonFile));

        String htmlContent = Files.readString(htmlFile);
        Assert.assertTrue(htmlContent.contains("SmartCart Shopping Automation Report"));
        Assert.assertTrue(htmlContent.contains("Patanjali Whole Wheat Chakki Atta"));
        Assert.assertTrue(htmlContent.contains("OVERALL: PASSED"));

        String jsonContent = Files.readString(jsonFile);
        Assert.assertTrue(jsonContent.contains("\"overallPassed\": true"));
        Assert.assertTrue(jsonContent.contains("\"persistenceVerified\": true"));
    }
}
