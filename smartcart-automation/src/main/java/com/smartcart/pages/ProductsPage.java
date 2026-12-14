package com.smartcart.pages;

import com.smartcart.driver.DriverManager;
import com.smartcart.models.Product;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Page Object representing the SmartCart product listing and search results page.
 * All Selenium selectors, search, extraction, and add-to-cart actions live here.
 */
public class ProductsPage {

    public static final By SEARCH_INPUT = By.id("search-input");
    public static final By SEARCH_SUBMIT = By.id("search-submit");
    public static final By CART_BUTTON = By.id("cart-button");
    public static final By CART_COUNT = By.cssSelector("[data-testid='cart-count']");
    public static final By PRODUCT_CARDS = By.cssSelector("[data-testid='product-card']");
    public static final By PRODUCT_NAME = By.cssSelector("[data-testid='product-name']");
    public static final By PRODUCT_BRAND = By.cssSelector("[data-testid='product-brand']");
    public static final By PRODUCT_PRICE = By.cssSelector("[data-testid='product-price']");
    public static final By PRODUCT_ORIGINAL_PRICE = By.cssSelector("[data-testid='product-original-price']");
    public static final By PRODUCT_RATING = By.cssSelector("[data-testid='product-rating']");
    public static final By PRODUCT_REVIEWS = By.cssSelector("[data-testid='product-reviews'], [data-testid='review-count']");
    public static final By PRODUCT_WEIGHT = By.cssSelector("[data-testid='product-weight']");
    public static final By PRODUCT_STOCK = By.cssSelector("[data-testid='product-stock']");
    public static final By ADD_TO_CART_BUTTON = By.cssSelector("[data-testid='add-to-cart']");
    public static final By PRODUCT_COUNT = By.cssSelector("[data-testid='product-count']");
    public static final By EMPTY_PRODUCTS = By.cssSelector("[data-testid='empty-products']");
    public static final By SORT_SELECT = By.id("sort-select");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public ProductsPage(WebDriver driver) {
        if (driver == null) {
            throw new IllegalArgumentException("WebDriver instance must not be null.");
        }
        this.driver = driver;
        this.wait = DriverManager.createWait(driver);
    }

    /**
     * Enters a search keyword into the visible SmartCart navbar search bar and submits it,
     * then waits for the matching search results to finish rendering.
     *
     * @param keyword grocery search keyword (e.g. "Atta")
     * @return this ProductsPage instance
     */
    public ProductsPage searchProduct(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            throw new IllegalArgumentException("Search keyword must not be null or blank.");
        }

        String trimmedKeyword = keyword.trim();
        try {
            WebElement searchInput = waitForVisibleElement(SEARCH_INPUT);
            searchInput.click();
            searchInput.sendKeys(Keys.chord(Keys.CONTROL, "a"));
            searchInput.sendKeys(Keys.BACK_SPACE);
            searchInput.clear();
            searchInput.sendKeys(trimmedKeyword);

            List<WebElement> submitButtons = driver.findElements(SEARCH_SUBMIT);
            WebElement visibleSubmit = submitButtons.stream()
                    .filter(WebElement::isDisplayed)
                    .findFirst()
                    .orElse(null);

            if (visibleSubmit != null) {
                visibleSubmit.click();
            } else {
                searchInput.sendKeys(Keys.ENTER);
            }

            String encoded = URLEncoder.encode(trimmedKeyword, StandardCharsets.UTF_8);
            String percentEncoded = encoded.replace("+", "%20");
            wait.until(ExpectedConditions.or(
                    ExpectedConditions.urlContains("q=" + encoded),
                    ExpectedConditions.urlContains("q=" + percentEncoded),
                    ExpectedConditions.urlContains("q=" + trimmedKeyword)));
            wait.until(ExpectedConditions.textToBePresentInElementLocated(PRODUCT_COUNT, trimmedKeyword));
            waitUntilLoaded();
            return this;
        } catch (TimeoutException ex) {
            throw new IllegalStateException(
                    "Timed out while searching for '" + trimmedKeyword + "' on SmartCart.", ex);
        } catch (NoSuchElementException ex) {
            throw new IllegalStateException(
                    "Search input or submit button could not be found on the page.", ex);
        }
    }

    /**
     * Waits until the product count banner and either product cards or empty-results banner are visible.
     */
    public void waitUntilLoaded() {
        try {
            wait.until(ExpectedConditions.visibilityOfElementLocated(PRODUCT_COUNT));
            wait.until(ExpectedConditions.or(
                    ExpectedConditions.visibilityOfElementLocated(PRODUCT_CARDS),
                    ExpectedConditions.visibilityOfElementLocated(EMPTY_PRODUCTS)));
        } catch (TimeoutException ex) {
            throw new IllegalStateException(
                    "Timed out waiting for SmartCart product results to load.", ex);
        }
    }

    /**
     * Extracts all currently displayed product cards into a list of Product objects.
     *
     * @return list of extracted products (empty list if no matching products found)
     */
    public List<Product> getAllProducts() {
        waitUntilLoaded();
        List<WebElement> cards = driver.findElements(PRODUCT_CARDS);
        List<Product> products = new ArrayList<>();

        if (cards.isEmpty()) {
            return products;
        }

        for (int i = 0; i < cards.size(); i++) {
            try {
                products.add(getProductDetails(cards.get(i)));
            } catch (StaleElementReferenceException ex) {
                List<WebElement> refreshedCards = driver.findElements(PRODUCT_CARDS);
                if (i < refreshedCards.size()) {
                    products.add(getProductDetails(refreshedCards.get(i)));
                }
            }
        }
        return products;
    }

    /**
     * Extracts product details directly from a single rendered product card element.
     * Gracefully handles optional DOM fields (original price, review count, stock status).
     *
     * @param productCard WebElement representing [data-testid='product-card']
     * @return populated Product model
     */
    public Product getProductDetails(WebElement productCard) {
        if (productCard == null) {
            throw new IllegalArgumentException("Product card element must not be null.");
        }

        String id = safeAttribute(productCard, "data-product-id", "");
        String name = extractRequiredText(productCard, PRODUCT_NAME, "product name");
        String brand = extractOptionalText(productCard, PRODUCT_BRAND, "Unknown");
        String weight = extractOptionalText(productCard, PRODUCT_WEIGHT, "");

        String priceRaw = extractRequiredText(productCard, PRODUCT_PRICE, "product price");
        double price = parseDoubleValue(priceRaw, "price (" + name + ")", 0.0);

        String originalPriceRaw = extractOptionalText(productCard, PRODUCT_ORIGINAL_PRICE, "");
        double originalPrice = originalPriceRaw.isBlank()
                ? 0.0
                : parseDoubleValue(originalPriceRaw, "originalPrice (" + name + ")", 0.0);

        String ratingRaw = extractOptionalText(productCard, PRODUCT_RATING, "0");
        double rating = parseDoubleValue(ratingRaw, "rating (" + name + ")", 0.0);

        String reviewsRaw = extractOptionalText(productCard, PRODUCT_REVIEWS, "");
        int reviewCount = reviewsRaw.isBlank()
                ? 0
                : parseIntValue(reviewsRaw, "reviewCount (" + name + ")", 0);

        boolean inStock = parseStockAvailability(productCard);

        return new Product(id, name, brand, price, originalPrice, rating, reviewCount, weight, inStock);
    }

    /**
     * Clicks the Add to Cart button for the exact product matching {@code productId}
     * and waits for the navbar cart item counter to increment.
     *
     * @param productId unique SmartCart product ID (data-product-id)
     * @return updated navbar cart item count
     */
    public int addProductToCart(String productId) {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("Product ID must not be null or blank.");
        }

        By cardLocator = By.cssSelector(
                "[data-testid='product-card'][data-product-id='" + productId + "']");
        By buttonLocator = By.cssSelector(
                "[data-testid='add-to-cart'][data-product-id='" + productId + "']");

        try {
            wait.until(ExpectedConditions.visibilityOfElementLocated(cardLocator));
            WebElement addButton = wait.until(ExpectedConditions.elementToBeClickable(buttonLocator));

            int countBefore = getNavbarCartCount();

            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block: 'center', inline: 'nearest'});",
                    addButton);
            wait.until(ExpectedConditions.elementToBeClickable(buttonLocator)).click();

            int expectedCount = countBefore + 1;
            wait.until(webDriver -> getNavbarCartCount() >= expectedCount);
            return getNavbarCartCount();
        } catch (TimeoutException ex) {
            throw new IllegalStateException(
                    "Timed out while adding product '" + productId + "' to the cart.", ex);
        }
    }

    /**
     * Reads the total item count shown on the navbar cart badge.
     *
     * @return current cart count
     */
    public int getNavbarCartCount() {
        WebElement countEl = wait.until(ExpectedConditions.visibilityOfElementLocated(CART_COUNT));
        return parseIntValue(countEl.getText(), "navbar cart count", 0);
    }

    /**
     * Clicks the navbar cart button and navigates to the Cart page.
     *
     * @return initialized CartPage instance
     */
    public CartPage openCart() {
        WebElement cartButton = wait.until(ExpectedConditions.elementToBeClickable(CART_BUTTON));
        cartButton.click();
        wait.until(ExpectedConditions.urlContains("/cart"));
        CartPage cartPage = new CartPage(driver);
        cartPage.waitUntilLoaded();
        return cartPage;
    }

    /**
     * Returns the number of product cards currently rendered on the page.
     *
     * @return visible product card count
     */
    public int getProductCount() {
        waitUntilLoaded();
        return driver.findElements(PRODUCT_CARDS).size();
    }

    /**
     * Backward-compatible alias for {@link #getProductCount()}.
     *
     * @return visible product card count
     */
    public int getDisplayedProductCount() {
        return getProductCount();
    }

    private boolean parseStockAvailability(WebElement productCard) {
        String attrStock = productCard.getDomAttribute("data-in-stock");
        if (attrStock != null && !attrStock.isBlank()) {
            return !"false".equalsIgnoreCase(attrStock.trim());
        }
        String stockText = extractOptionalText(productCard, PRODUCT_STOCK, "");
        if (!stockText.isBlank()) {
            String lower = stockText.toLowerCase();
            if (lower.contains("out of stock") || lower.contains("unavailable")) {
                return false;
            }
        }
        List<WebElement> addButtons = productCard.findElements(ADD_TO_CART_BUTTON);
        if (!addButtons.isEmpty() && !addButtons.get(0).isEnabled()) {
            return false;
        }
        return true;
    }

    private WebElement waitForVisibleElement(By locator) {
        return wait.until(webDriver -> {
            List<WebElement> candidates = webDriver.findElements(locator);
            for (WebElement candidate : candidates) {
                if (candidate.isDisplayed() && candidate.isEnabled()) {
                    return candidate;
                }
            }
            return null;
        });
    }

    private String safeAttribute(WebElement element, String attributeName, String fallback) {
        String value = element.getDomAttribute(attributeName);
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    private String extractRequiredText(WebElement parent, By locator, String fieldLabel) {
        List<WebElement> matches = parent.findElements(locator);
        if (matches.isEmpty()) {
            throw new IllegalStateException(
                    "Missing required DOM attribute '" + fieldLabel + "' inside product card.");
        }
        return matches.get(0).getText().trim();
    }

    private String extractOptionalText(WebElement parent, By locator, String fallback) {
        List<WebElement> matches = parent.findElements(locator);
        if (matches.isEmpty()) {
            return fallback;
        }
        String text = matches.get(0).getText();
        return (text == null || text.isBlank()) ? fallback : text.trim();
    }

    private double parseDoubleValue(String raw, String fieldLabel, double fallback) {
        String cleaned = raw.replaceAll("[^0-9.]", "");
        if (cleaned.isEmpty()) {
            System.err.println("Warning: Could not parse numeric value for " + fieldLabel + " from '" + raw + "'.");
            return fallback;
        }
        try {
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException ex) {
            System.err.println("Warning: Invalid decimal for " + fieldLabel + " from '" + raw + "'.");
            return fallback;
        }
    }

    private int parseIntValue(String raw, String fieldLabel, int fallback) {
        String cleaned = raw.replaceAll("[^0-9]", "");
        if (cleaned.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(cleaned);
        } catch (NumberFormatException ex) {
            System.err.println("Warning: Invalid integer for " + fieldLabel + " from '" + raw + "'.");
            return fallback;
        }
    }
}
