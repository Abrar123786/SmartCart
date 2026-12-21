package com.smartcart.tests;

import com.smartcart.Main;
import com.smartcart.models.Product;
import com.smartcart.models.ShoppingMode;
import com.smartcart.models.ShoppingPreferences;
import com.smartcart.services.ProductSelectionService;
import com.smartcart.services.ProductSelectionService.ScoredProduct;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Pure unit tests verifying all four shopping preference modes, edge cases,
 * and interactive console menu validation without launching Chrome.
 */
public class ProductSelectionServiceTest {

    private ProductSelectionService service;

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        service = new ProductSelectionService();
    }

    @Test(groups = "unit", description = "Scenario 1: Premium mode prioritizes highly rated products with 80/20 weighting")
    public void testPremiumModePrioritizesHighlyRatedProducts() {
        // High rating + mid-high price vs mediocre rating + highest price vs cheap low rating
        Product topRatedPremium = new Product("p1", "Royal Gold Atta", "Brand A", 290, 320, 4.9, 2000, "5 kg");
        Product overpricedLowRating = new Product("p2", "Expensive Meh Atta", "Brand B", 320, 350, 3.2, 100, "5 kg");
        Product cheapLowRating = new Product("p3", "Budget Atta", "Brand C", 200, 220, 3.8, 300, "5 kg");

        Optional<ScoredProduct> selected = service.selectPremiumProduct(
                List.of(overpricedLowRating, cheapLowRating, topRatedPremium));

        Assert.assertTrue(selected.isPresent());
        Assert.assertEquals(selected.get().getProduct().getId(), "p1",
                "High rating must outweigh raw higher price in Premium mode.");
        // p1: ratingScore = 98.0 * 0.80 = 78.4; priceScore = ((290-200)/(320-200))*100 = 75.0 * 0.20 = 15.0 => 93.4
        Assert.assertEquals(selected.get().getSmartScore(), 93.40, 0.01);
        Assert.assertTrue(selected.get().getSelectionReason().toLowerCase().contains("rating"));
    }

    @Test(groups = "unit", description = "Scenario 2: Budget mode selects cheapest product regardless of rating")
    public void testBudgetModeSelectsCheapestProductRegardlessOfRating() {
        Product cheapestLowRating = new Product("p1", "Economy Rice", "Brand A", 95, 110, 3.5, 90, "1 kg");
        Product pricierTopRating = new Product("p2", "Royal Rice", "Brand B", 180, 210, 4.9, 5000, "1 kg");
        Product midPrice = new Product("p3", "Standard Rice", "Brand C", 120, 140, 4.6, 800, "1 kg");

        Optional<ScoredProduct> selected = service.selectBudgetProduct(
                List.of(pricierTopRating, midPrice, cheapestLowRating));

        Assert.assertTrue(selected.isPresent());
        Assert.assertEquals(selected.get().getProduct().getId(), "p1");
        Assert.assertTrue(selected.get().getSelectionReason().toLowerCase().contains("lowest"));
    }

    @Test(groups = "unit", description = "Scenario 3 & 4: Brand mode filters strictly by brand and matches case-insensitively with trimming")
    public void testBrandModeFiltersAndMatchesCaseInsensitively() {
        Product fortuneAtta = new Product("p1", "Fortune Chakki Atta", "FORTUNE", 229, 270, 4.6, 3000, "5 kg");
        Product aashirvaadAtta = new Product("p2", "Aashirvaad Atta", "AASHIRVAAD", 245, 285, 4.9, 6000, "5 kg");
        Product fortuneAttaPricier = new Product("p3", "Fortune Premium Atta", "Fortune", 260, 295, 4.4, 500, "5 kg");

        Optional<ScoredProduct> selected = service.selectBrandProduct(
                List.of(aashirvaadAtta, fortuneAttaPricier, fortuneAtta),
                "  fortune  ");

        Assert.assertTrue(selected.isPresent());
        Assert.assertEquals(selected.get().getProduct().getId(), "p1");
        Assert.assertTrue(selected.get().getProduct().getBrand().equalsIgnoreCase("fortune"));
        Assert.assertTrue(selected.get().getSelectionReason().toLowerCase().contains("fortune"));
    }

    @Test(groups = "unit", description = "Scenario 5: Brand mode returns empty when requested brand is unavailable (never selects another brand)")
    public void testBrandModeHandlesUnavailableBrand() {
        Product amulMilk = new Product("p1", "Amul Taaza", "AMUL", 72, 76, 4.9, 4000, "1 L");
        Product nandiniMilk = new Product("p2", "Nandini Goodlife", "NANDINI", 64, 70, 4.6, 2000, "1 L");

        Optional<ScoredProduct> selected = service.selectBrandProduct(
                List.of(amulMilk, nandiniMilk),
                "Fortune");
        Assert.assertTrue(selected.isEmpty(), "Brand mode must not fall back to another brand.");

        Optional<ScoredProduct> blankBrand = service.selectBrandProduct(List.of(amulMilk), "   ");
        Assert.assertTrue(blankBrand.isEmpty(), "Blank brand preference must return empty.");
    }

    @Test(groups = "unit", description = "Scenario 6: Out-of-stock products are excluded across all modes")
    public void testOutOfStockProductsExcluded() {
        Product outOfStockCheapTopRated = new Product("p1", "Out Stock Tea", "Tata", 50, 80, 4.9, 999, "500 g", false);
        Product inStockOption = new Product("p2", "In Stock Tea", "Tata", 115, 135, 4.6, 500, "500 g", true);

        List<Product> candidates = List.of(outOfStockCheapTopRated, inStockOption);

        Assert.assertEquals(service.selectPremiumProduct(candidates).orElseThrow().getProduct().getId(), "p2");
        Assert.assertEquals(service.selectBudgetProduct(candidates).orElseThrow().getProduct().getId(), "p2");
        Assert.assertEquals(service.selectBrandProduct(candidates, "Tata").orElseThrow().getProduct().getId(), "p2");
        Assert.assertEquals(service.selectBalancedProduct(candidates).orElseThrow().getProduct().getId(), "p2");
    }

    @Test(groups = "unit", description = "Scenario 7 & 8: Equal prices use higher rating tie-breaker and never divide by zero")
    public void testIdenticalAndEqualPricesAcrossModes() {
        Product lowerRated = new Product("p1", "Sugar One", "Trust", 55, 65, 4.1, 100, "1 kg");
        Product higherRated = new Product("p2", "Sugar Two", "Madhur", 55, 65, 4.8, 300, "1 kg");
        List<Product> equalPrices = List.of(lowerRated, higherRated);

        for (ShoppingMode mode : List.of(ShoppingMode.PREMIUM, ShoppingMode.BUDGET, ShoppingMode.BALANCED)) {
            Optional<ScoredProduct> chosen = service.selectProductForMode(mode, equalPrices, null);
            Assert.assertTrue(chosen.isPresent());
            Assert.assertEquals(chosen.get().getProduct().getId(), "p2",
                    "Higher rating should break price ties cleanly in mode " + mode);
            Assert.assertEquals(chosen.get().getPriceScore(), 100.0, 0.001);
        }
    }

    @Test(groups = "unit", description = "Scenario 9 & 10: Empty, null, invalid price, and missing rating products are handled safely")
    public void testEmptyNullAndInvalidProducts() {
        Assert.assertTrue(service.selectPremiumProduct(null).isEmpty());
        Assert.assertTrue(service.selectBudgetProduct(Collections.emptyList()).isEmpty());
        Assert.assertTrue(service.selectBrandProduct(Collections.emptyList(), "Amul").isEmpty());
        Assert.assertTrue(service.selectBalancedProduct(Collections.emptyList()).isEmpty());

        Product zeroPrice = new Product("p1", "Free Milk", "Brand", 0.0, 0.0, 4.5, 10, "1 L", true);
        Product blankName = new Product("p2", "   ", "Brand", 60.0, 70.0, 4.5, 10, "1 L", true);
        Product blankId = new Product("  ", "Valid Name", "Brand", 60.0, 70.0, 4.5, 10, "1 L", true);
        Product missingRating = new Product("p3", "No Rating Milk", "Brand", 65.0, 75.0, 0.0, 0, "1 L", true);

        List<Product> mixed = Arrays.asList(null, zeroPrice, blankName, blankId, missingRating);
        Optional<ScoredProduct> result = service.selectBalancedProduct(mixed);

        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(result.get().getProduct().getId(), "p3");
        Assert.assertEquals(result.get().getRatingScore(), 0.0, 0.001);
    }

    @Test(groups = "unit", description = "Scenario 11: Balanced mode retains existing 60/40 rating-price scoring and tie-breakers")
    public void testBalancedModeRetainsExistingBehavior() {
        Product expensiveHighRating = new Product("p1", "Brand A Atta", "Brand A", 300, 340, 4.9, 1000, "5 kg");
        Product balancedBestValue = new Product("p2", "Brand B Atta", "Brand B", 220, 260, 4.7, 900, "5 kg");
        Product cheapLowRating = new Product("p3", "Brand C Atta", "Brand C", 200, 240, 3.5, 200, "5 kg");

        Optional<ScoredProduct> selected = service.selectBalancedProduct(
                List.of(expensiveHighRating, balancedBestValue, cheapLowRating));

        Assert.assertTrue(selected.isPresent());
        Assert.assertEquals(selected.get().getProduct().getId(), "p2");
        Assert.assertEquals(selected.get().getSmartScore(), 88.40, 0.01);
        Assert.assertEquals(service.selectBestProduct(List.of(expensiveHighRating, balancedBestValue, cheapLowRating))
                .orElseThrow().getId(), "p2");
    }

    @Test(groups = "unit", description = "Scenario 12: Invalid console menu selections and empty brand names are rejected")
    public void testConsoleMenuInputValidation() {
        Assert.assertTrue(Main.parseMenuChoice(null).isEmpty());
        Assert.assertTrue(Main.parseMenuChoice("").isEmpty());
        Assert.assertTrue(Main.parseMenuChoice("0").isEmpty());
        Assert.assertTrue(Main.parseMenuChoice("5").isEmpty());
        Assert.assertTrue(Main.parseMenuChoice("abc").isEmpty());
        Assert.assertEquals(Main.parseMenuChoice(" 1 ").orElseThrow(), ShoppingMode.PREMIUM);
        Assert.assertEquals(Main.parseMenuChoice("2").orElseThrow(), ShoppingMode.BUDGET);
        Assert.assertEquals(Main.parseMenuChoice("3").orElseThrow(), ShoppingMode.BRAND);
        Assert.assertEquals(Main.parseMenuChoice("4").orElseThrow(), ShoppingMode.BALANCED);

        // Simulate invalid menu inputs ("0", "abc", "9"), then "3" (BRAND), then empty brand, then "  Amul  "
        String simulatedInput = "0\nabc\n9\n3\n   \n  Amul  \n";
        Scanner scanner = new Scanner(new ByteArrayInputStream(simulatedInput.getBytes(StandardCharsets.UTF_8)));
        ByteArrayOutputStream outBuffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(outBuffer, true, StandardCharsets.UTF_8);

        java.util.Map<String, Integer> sampleRequirements = java.util.Map.of("Milk", 2, "Butter", 1);
        ShoppingPreferences prefs = Main.promptForModeAndPreferences(scanner, out, sampleRequirements);
        String consoleText = outBuffer.toString(StandardCharsets.UTF_8);

        Assert.assertEquals(prefs.getMode(), ShoppingMode.BRAND);
        Assert.assertEquals(prefs.getPreferredBrand(), "Amul");
        Assert.assertTrue(consoleText.contains("Invalid choice"));
        Assert.assertTrue(consoleText.contains("Brand name cannot be empty"));
        Assert.assertEquals(prefs.getProductRequirements().get("Milk"), Integer.valueOf(2));
    }

    @Test(groups = "unit", description = "Scenario 13: Dynamic product list parsing and quantity validation handle invalid inputs cleanly")
    public void testDynamicProductListAndQuantityInputValidation() {
        // Direct parsing checks
        Assert.assertEquals(
                Main.parseProductNames("Atta, Rice, Cooking Oil, Sugar"),
                List.of("Atta", "Rice", "Cooking Oil", "Sugar"));
        Assert.assertEquals(
                Main.parseProductNames("  atta , Rice, ATTA "),
                List.of("atta", "Rice"));

        Assert.assertThrows(IllegalArgumentException.class, () -> Main.parseProductNames(null));
        Assert.assertThrows(IllegalArgumentException.class, () -> Main.parseProductNames("   "));
        Assert.assertThrows(IllegalArgumentException.class, () -> Main.parseProductNames("Atta, , Rice"));
        Assert.assertThrows(IllegalArgumentException.class, () -> Main.parseProductNames("Atta, "));

        Assert.assertTrue(Main.parsePositiveQuantity(null).isEmpty());
        Assert.assertTrue(Main.parsePositiveQuantity("").isEmpty());
        Assert.assertTrue(Main.parsePositiveQuantity("0").isEmpty());
        Assert.assertTrue(Main.parsePositiveQuantity("-3").isEmpty());
        Assert.assertTrue(Main.parsePositiveQuantity("1.5").isEmpty());
        Assert.assertTrue(Main.parsePositiveQuantity("abc").isEmpty());
        Assert.assertEquals(Main.parsePositiveQuantity(" 2 ").orElseThrow(), Integer.valueOf(2));

        // Full interactive recovery:
        // 1. Empty list -> "   "
        // 2. Blank entry in list -> "Atta, , Rice"
        // 3. Valid list -> "Atta, Rice, Cooking Oil"
        // 4. Quantities: Atta ("0", "-1", "2"), Rice ("abc", "1"), Cooking Oil ("3")
        // 5. Mode: "5" (invalid) -> "4" (BALANCED)
        String simulatedFlow = String.join("\n",
                "   ",
                "Atta, , Rice",
                "Atta, Rice, Cooking Oil",
                "0", "-1", "2",
                "abc", "1",
                "3",
                "5", "4") + "\n";

        Scanner scanner = new Scanner(new ByteArrayInputStream(simulatedFlow.getBytes(StandardCharsets.UTF_8)));
        ByteArrayOutputStream outBuffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(outBuffer, true, StandardCharsets.UTF_8);

        ShoppingPreferences prefs = Main.promptForPreferences(scanner, out);
        String consoleText = outBuffer.toString(StandardCharsets.UTF_8);

        Assert.assertEquals(prefs.getMode(), ShoppingMode.BALANCED);
        Assert.assertNull(prefs.getPreferredBrand());
        Assert.assertEquals(prefs.getProductRequirements().size(), 3);
        Assert.assertEquals(prefs.getProductRequirements().get("Atta"), Integer.valueOf(2));
        Assert.assertEquals(prefs.getProductRequirements().get("Rice"), Integer.valueOf(1));
        Assert.assertEquals(prefs.getProductRequirements().get("Cooking Oil"), Integer.valueOf(3));
        Assert.assertTrue(consoleText.contains("Invalid input"));
        Assert.assertTrue(consoleText.contains("Invalid quantity"));
        Assert.assertTrue(consoleText.contains("Invalid choice"));
    }
}
