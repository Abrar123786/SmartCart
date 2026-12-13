package com.smartcart.tests;

import com.smartcart.Main.ShoppingRequirement;
import com.smartcart.driver.DriverManager;
import com.smartcart.models.Product;
import com.smartcart.pages.CartPage;
import com.smartcart.pages.CartPage.CartItem;
import com.smartcart.pages.HomePage;
import com.smartcart.pages.ProductsPage;
import com.smartcart.services.ProductSelectionService;
import com.smartcart.services.ProductSelectionService.ScoredProduct;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * End-to-end Selenium + TestNG integration suite using a single browser session
 * to verify homepage accessibility, search, extraction, selection, add-to-cart,
 * quantity updates, cart total verification, browser refresh persistence, and localStorage.
 */
public class SmartCartTest {

    private WebDriver driver;
    private HomePage homePage;
    private ProductsPage productsPage;
    private CartPage cartPage;
    private ProductSelectionService selectionService;

    private final List<ShoppingRequirement> requirements = List.of(
            new ShoppingRequirement("Atta", 1),
            new ShoppingRequirement("Milk", 2),
            new ShoppingRequirement("Sugar", 1),
            new ShoppingRequirement("Rice", 1),
            new ShoppingRequirement("Tea", 1)
    );

    private final Map<String, Product> selectedProductsById = new LinkedHashMap<>();
    private final Map<String, Integer> expectedQuantitiesById = new LinkedHashMap<>();

    @BeforeClass
    public void setUpClass() {
        driver = DriverManager.createChromeDriver();
        homePage = new HomePage(driver);
        productsPage = new ProductsPage(driver);
        cartPage = new CartPage(driver);
        selectionService = new ProductSelectionService();
    }

    @Test(priority = 1, description = "Verify SmartCart homepage loads and core controls are accessible")
    public void testHomepageAccessibility() {
        homePage.open();

        String pageTitle = homePage.getPageTitle();
        String heroHeading = homePage.getHeroHeadingText();

        Assert.assertNotNull(pageTitle, "Page title should not be null.");
        Assert.assertTrue(pageTitle.contains("SmartCart"), "Title should contain SmartCart.");
        Assert.assertEquals(heroHeading, "Your Smart Way to Shop.");
        Assert.assertTrue(homePage.isAccessible(), "SmartCart homepage should be accessible.");
    }

    @Test(priority = 2, dependsOnMethods = "testHomepageAccessibility",
            description = "Verify product search and DOM extraction for Atta alternatives")
    public void testProductSearchAndExtraction() {
        productsPage.searchProduct("Atta");
        List<Product> products = productsPage.getAllProducts();
        int displayedCount = productsPage.getProductCount();

        Assert.assertEquals(products.size(), displayedCount);
        Assert.assertTrue(products.size() >= 3, "Expected at least 3 Atta alternatives.");

        Set<String> seenIds = new HashSet<>();
        for (Product product : products) {
            Assert.assertFalse(product.getId().isBlank(), "Product ID must not be blank.");
            Assert.assertTrue(seenIds.add(product.getId()), "Duplicate ID: " + product.getId());
            Assert.assertFalse(product.getName().isBlank(), "Product name must not be blank.");
            Assert.assertFalse(product.getBrand().isBlank(), "Product brand must not be blank.");
            Assert.assertTrue(product.getPrice() > 0, "Price must be > 0.");
            Assert.assertTrue(product.getRating() >= 1.0 && product.getRating() <= 5.0,
                    "Rating must be between 1.0 and 5.0.");
        }
    }

    @Test(priority = 3, dependsOnMethods = "testProductSearchAndExtraction",
            description = "Verify price/rating comparison, intelligent selection, and adding only selected products to cart")
    public void testSelectBestProductsAndAddToCart() {
        selectedProductsById.clear();
        expectedQuantitiesById.clear();

        int expectedNavbarAdds = 0;

        for (ShoppingRequirement req : requirements) {
            productsPage.searchProduct(req.keyword());
            List<Product> candidates = productsPage.getAllProducts();
            Assert.assertFalse(candidates.isEmpty(), "Expected products for keyword: " + req.keyword());

            List<ScoredProduct> ranked = selectionService.rankProducts(candidates);
            Assert.assertFalse(ranked.isEmpty(), "Expected ranked candidates for: " + req.keyword());

            for (int i = 0; i < ranked.size() - 1; i++) {
                Assert.assertTrue(
                        ranked.get(i).getSmartScore() >= ranked.get(i + 1).getSmartScore() - 1e-9,
                        "Ranked products must be ordered from highest Smart Score to lowest.");
            }

            Optional<ScoredProduct> bestOpt = selectionService.selectBestScoredProduct(candidates);
            Assert.assertTrue(bestOpt.isPresent(), "Expected selected product for: " + req.keyword());

            Product selected = bestOpt.get().getProduct();
            Assert.assertEquals(selected.getId(), ranked.get(0).getProduct().getId());

            int updatedCartCount = productsPage.addProductToCart(selected.getId());
            expectedNavbarAdds++;
            Assert.assertEquals(
                    updatedCartCount,
                    expectedNavbarAdds,
                    "Navbar cart count should increment by 1 when adding " + selected.getName());

            selectedProductsById.put(selected.getId(), selected);
            expectedQuantitiesById.merge(selected.getId(), req.quantity(), Integer::sum);
        }
    }

    @Test(priority = 4, dependsOnMethods = "testSelectBestProductsAndAddToCart",
            description = "Verify updating cart quantities, cart contents, and exact bill total calculations")
    public void testUpdateQuantitiesAndVerifyCartAndTotals() {
        cartPage = productsPage.openCart();

        for (Map.Entry<String, Integer> entry : expectedQuantitiesById.entrySet()) {
            if (entry.getValue() > 1) {
                cartPage.updateItemQuantity(entry.getKey(), entry.getValue());
            }
        }

        assertCartMatchesSelections(cartPage);
    }

    @Test(priority = 5, dependsOnMethods = "testUpdateQuantitiesAndVerifyCartAndTotals",
            description = "Verify cart items survive page refresh and match browser localStorage['smartcart_cart']")
    public void testCartPersistsAfterRefreshAndMatchesLocalStorage() {
        cartPage.refreshAndWait();

        int expectedTotalQty = expectedQuantitiesById.values().stream().mapToInt(Integer::intValue).sum();
        Assert.assertEquals(
                productsPage.getNavbarCartCount(),
                expectedTotalQty,
                "Navbar cart badge count must persist after browser refresh.");

        // 1. Re-verify rendered DOM cart items after browser refresh
        assertCartMatchesSelections(cartPage);

        // 2. Read raw JSON directly from window.localStorage['smartcart_cart']
        String rawLocalStorage = cartPage.getCartLocalStorageJson();
        Assert.assertNotNull(rawLocalStorage, "localStorage['smartcart_cart'] must not be null.");
        Assert.assertFalse(rawLocalStorage.isBlank(), "localStorage['smartcart_cart'] must not be blank.");

        // 3. Parse localStorage items and verify every product ID, quantity, unit price, and subtotal
        List<CartItem> storedItems = cartPage.getCartItemsFromLocalStorage();
        Assert.assertEquals(
                storedItems.size(),
                selectedProductsById.size(),
                "localStorage must contain all 5 selected product IDs.");

        double storedSubtotal = 0.0;
        for (CartItem stored : storedItems) {
            Product expectedProduct = selectedProductsById.get(stored.getProductId());
            Integer expectedQty = expectedQuantitiesById.get(stored.getProductId());

            Assert.assertNotNull(expectedProduct, "Unexpected product ID in localStorage: " + stored.getProductId());
            Assert.assertNotNull(expectedQty);
            Assert.assertEquals(stored.getName(), expectedProduct.getName());
            Assert.assertEquals(stored.getUnitPrice(), expectedProduct.getPrice(), 0.01);
            Assert.assertEquals(stored.getQuantity(), expectedQty.intValue(),
                    "Persisted quantity mismatch in localStorage for " + stored.getProductId());

            storedSubtotal += stored.getSubtotal();
        }

        Assert.assertEquals(storedSubtotal, cartPage.getSubtotal(), 0.01,
                "Calculated localStorage subtotal must match CartPage subtotal.");
    }

    private void assertCartMatchesSelections(CartPage page) {
        List<CartItem> actualItems = page.getCartItems();
        Assert.assertEquals(
                actualItems.size(),
                selectedProductsById.size(),
                "Cart must contain only the selected product alternatives.");

        double computedSubtotal = 0.0;
        int computedTotalQty = 0;

        for (CartItem item : actualItems) {
            Product expectedProduct = selectedProductsById.get(item.getProductId());
            Integer expectedQty = expectedQuantitiesById.get(item.getProductId());

            Assert.assertNotNull(expectedProduct, "Unexpected item in cart: " + item.getName());
            Assert.assertNotNull(expectedQty);

            Assert.assertEquals(item.getName(), expectedProduct.getName());
            Assert.assertEquals(item.getUnitPrice(), expectedProduct.getPrice(), 0.01);
            Assert.assertEquals(item.getQuantity(), expectedQty.intValue(),
                    "Cart quantity mismatch for " + item.getName());
            Assert.assertEquals(item.getSubtotal(), item.getUnitPrice() * item.getQuantity(), 0.01,
                    "Item subtotal mismatch for " + item.getName());

            computedSubtotal += item.getSubtotal();
            computedTotalQty += item.getQuantity();
        }

        int expectedTotalQty = expectedQuantitiesById.values().stream().mapToInt(Integer::intValue).sum();
        Assert.assertEquals(computedTotalQty, expectedTotalQty);
        Assert.assertEquals(page.getTotalQuantity(), expectedTotalQty);

        double domSubtotal = page.getSubtotal();
        double domDelivery = page.getDeliveryCharge();
        double domTotal = page.getCartTotal();

        Assert.assertEquals(domSubtotal, computedSubtotal, 0.01, "DOM cart subtotal mismatch.");
        Assert.assertEquals(domTotal, domSubtotal + domDelivery, 0.01,
                "DOM grand total must equal subtotal + delivery charges.");
    }

    @AfterClass(alwaysRun = true)
    public void tearDownClass() {
        // Quit test browser cleanly without clearing localStorage
        DriverManager.quitDriver(driver);
    }
}
