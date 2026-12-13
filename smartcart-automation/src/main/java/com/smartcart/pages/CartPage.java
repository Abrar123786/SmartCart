package com.smartcart.pages;

import com.smartcart.driver.DriverManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.json.Json;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Page Object representing the SmartCart shopping cart page.
 * Handles cart item extraction, quantity updates, page refresh persistence,
 * localStorage inspection, and bill verification.
 */
public class CartPage {

    public static final String CART_STORAGE_KEY = "smartcart_cart";

    public static final By CART_ITEMS = By.cssSelector("[data-testid='cart-item']");
    public static final By ITEM_NAME = By.cssSelector("[data-testid='product-name']");
    public static final By ITEM_PRICE = By.cssSelector("[data-testid='product-price']");
    public static final By QUANTITY_SELECTOR = By.cssSelector("[data-testid='quantity-selector']");
    public static final By QUANTITY_VALUE = By.cssSelector("[data-testid='quantity-value']");
    public static final By INCREASE_QUANTITY = By.cssSelector("[data-testid='increase-quantity']");
    public static final By DECREASE_QUANTITY = By.cssSelector("[data-testid='decrease-quantity']");
    public static final By ITEM_SUBTOTAL = By.cssSelector("[data-testid='item-subtotal']");
    public static final By REMOVE_ITEM_BUTTON = By.cssSelector("[data-testid='remove-item']");
    public static final By CART_SUBTOTAL = By.cssSelector("[data-testid='cart-subtotal']");
    public static final By DELIVERY_CHARGE = By.cssSelector("[data-testid='delivery-charge']");
    public static final By CART_TOTAL = By.cssSelector("[data-testid='cart-total']");
    public static final By CHECKOUT_BUTTON = By.cssSelector("[data-testid='checkout-button']");
    public static final By CLEAR_CART_BUTTON = By.cssSelector("[data-testid='clear-cart-button']");
    public static final By EMPTY_CART_BANNER = By.cssSelector("[data-testid='empty-cart']");

    private final WebDriver driver;
    private final WebDriverWait wait;
    private final Json jsonParser = new Json();

    /**
     * Snapshot of a single rendered line item on the Shopping Cart page or stored in localStorage.
     */
    public static class CartItem {

        private final String productId;
        private final String name;
        private final double unitPrice;
        private final int quantity;
        private final double subtotal;

        public CartItem(String productId, String name, double unitPrice, int quantity, double subtotal) {
            this.productId = productId;
            this.name = name;
            this.unitPrice = unitPrice;
            this.quantity = quantity;
            this.subtotal = subtotal;
        }

        public String getProductId() {
            return productId;
        }

        public String getName() {
            return name;
        }

        public double getUnitPrice() {
            return unitPrice;
        }

        public int getQuantity() {
            return quantity;
        }

        public double getSubtotal() {
            return subtotal;
        }
    }

    public CartPage(WebDriver driver) {
        if (driver == null) {
            throw new IllegalArgumentException("WebDriver instance must not be null.");
        }
        this.driver = driver;
        this.wait = DriverManager.createWait(driver);
    }

    /**
     * Waits until either cart items or the empty-cart banner is visible.
     */
    public void waitUntilLoaded() {
        try {
            wait.until(webDriver -> "complete".equals(
                    ((JavascriptExecutor) webDriver).executeScript("return document.readyState")));
            wait.until(ExpectedConditions.or(
                    ExpectedConditions.visibilityOfElementLocated(CART_ITEMS),
                    ExpectedConditions.visibilityOfElementLocated(EMPTY_CART_BANNER)));
        } catch (TimeoutException ex) {
            throw new IllegalStateException("Timed out waiting for the SmartCart cart page to load.", ex);
        }
    }

    /**
     * Refreshes the browser on the cart page and waits for the React app to rehydrate from localStorage.
     *
     * @return this CartPage instance
     */
    public CartPage refreshAndWait() {
        driver.navigate().refresh();
        waitUntilLoaded();
        return this;
    }

    /**
     * Reads the raw JSON string stored under {@code smartcart_cart} in browser localStorage.
     *
     * @return raw JSON string, or null if not set
     */
    public String getCartLocalStorageJson() {
        Object result = ((JavascriptExecutor) driver).executeScript(
                "return window.localStorage.getItem(arguments[0]);",
                CART_STORAGE_KEY);
        return result == null ? null : String.valueOf(result);
    }

    /**
     * Parses the persisted cart items directly from {@code window.localStorage['smartcart_cart']}.
     *
     * @return list of CartItem objects parsed from localStorage
     */
    public List<CartItem> getCartItemsFromLocalStorage() {
        String rawJson = getCartLocalStorageJson();
        if (rawJson == null || rawJson.isBlank()) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> parsedList = jsonParser.toType(rawJson, Json.LIST_OF_MAPS_TYPE);
        if (parsedList == null || parsedList.isEmpty()) {
            return Collections.emptyList();
        }

        List<CartItem> items = new ArrayList<>(parsedList.size());
        for (Map<String, Object> entry : parsedList) {
            String id = entry.get("id") == null ? "" : String.valueOf(entry.get("id")).trim();
            String name = entry.get("name") == null ? "" : String.valueOf(entry.get("name")).trim();
            double price = toDouble(entry.get("price"));
            int quantity = toInt(entry.get("quantity"));
            items.add(new CartItem(id, name, price, quantity, price * quantity));
        }
        return items;
    }

    /**
     * Reads all rendered cart items from the DOM.
     *
     * @return list of CartItem snapshots
     */
    public List<CartItem> getCartItems() {
        waitUntilLoaded();
        List<WebElement> rows = driver.findElements(CART_ITEMS);
        List<CartItem> items = new ArrayList<>(rows.size());

        for (WebElement row : rows) {
            String productId = safeDomAttribute(row, "data-product-id");
            String name = row.findElement(ITEM_NAME).getText().trim();
            double unitPrice = parseCurrency(row.findElement(ITEM_PRICE).getText());
            int quantity = parseInt(row.findElement(QUANTITY_VALUE).getText());
            double subtotal = parseCurrency(row.findElement(ITEM_SUBTOTAL).getText());
            items.add(new CartItem(productId, name, unitPrice, quantity, subtotal));
        }
        return items;
    }

    /**
     * Finds a cart item by its unique product ID.
     *
     * @param productId SmartCart product ID
     * @return optional CartItem snapshot
     */
    public Optional<CartItem> getCartItemByProductId(String productId) {
        return getCartItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();
    }

    /**
     * Adjusts the quantity of an existing cart item using the DOM +/- controls
     * until the displayed quantity matches {@code targetQuantity}.
     *
     * @param productId      unique product ID in the cart
     * @param targetQuantity desired positive quantity
     */
    public void updateItemQuantity(String productId, int targetQuantity) {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("Product ID must not be null or blank.");
        }
        if (targetQuantity < 1) {
            throw new IllegalArgumentException("Target quantity must be at least 1.");
        }

        waitUntilLoaded();
        By rowLocator = By.cssSelector(
                "[data-testid='cart-item'][data-product-id='" + productId + "']");
        By qtyLocator = By.cssSelector(
                "[data-testid='cart-item'][data-product-id='" + productId + "'] [data-testid='quantity-value']");
        By increaseLocator = By.cssSelector(
                "[data-testid='cart-item'][data-product-id='" + productId + "'] [data-testid='increase-quantity']");
        By decreaseLocator = By.cssSelector(
                "[data-testid='cart-item'][data-product-id='" + productId + "'] [data-testid='decrease-quantity']");

        wait.until(ExpectedConditions.visibilityOfElementLocated(rowLocator));
        int currentQty = readQuantity(qtyLocator);

        while (currentQty != targetQuantity) {
            By actionLocator = currentQty < targetQuantity ? increaseLocator : decreaseLocator;
            int nextExpected = currentQty < targetQuantity ? currentQty + 1 : currentQty - 1;

            WebElement actionButton = wait.until(ExpectedConditions.elementToBeClickable(actionLocator));
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block: 'center', inline: 'nearest'});",
                    actionButton);
            wait.until(ExpectedConditions.elementToBeClickable(actionLocator)).click();

            wait.until(webDriver -> readQuantity(qtyLocator) == nextExpected);
            currentQty = nextExpected;
        }
    }

    /**
     * Removes an item from the cart by its product ID.
     *
     * @param productId unique product ID
     */
    public void removeItem(String productId) {
        By removeLocator = By.cssSelector(
                "[data-testid='cart-item'][data-product-id='" + productId + "'] [data-testid='remove-item']");
        wait.until(ExpectedConditions.elementToBeClickable(removeLocator)).click();
        wait.until(ExpectedConditions.numberOfElementsToBe(
                By.cssSelector("[data-testid='cart-item'][data-product-id='" + productId + "']"),
                0));
    }

    /**
     * Clears all items from the cart if the Clear Cart button is displayed.
     */
    public void clearCartIfNotEmpty() {
        waitUntilLoaded();
        List<WebElement> clearButtons = driver.findElements(CLEAR_CART_BUTTON);
        if (!clearButtons.isEmpty() && clearButtons.get(0).isDisplayed()) {
            clearButtons.get(0).click();
            wait.until(ExpectedConditions.visibilityOfElementLocated(EMPTY_CART_BANNER));
        }
    }

    public int getCartItemCount() {
        waitUntilLoaded();
        return driver.findElements(CART_ITEMS).size();
    }

    public int getTotalQuantity() {
        return getCartItems().stream()
                .mapToInt(CartItem::getQuantity)
                .sum();
    }

    public double getSubtotal() {
        waitUntilLoaded();
        if (driver.findElements(CART_SUBTOTAL).isEmpty()) {
            return 0.0;
        }
        return parseCurrency(driver.findElement(CART_SUBTOTAL).getText());
    }

    public double getDeliveryCharge() {
        waitUntilLoaded();
        if (driver.findElements(DELIVERY_CHARGE).isEmpty()) {
            return 0.0;
        }
        String text = driver.findElement(DELIVERY_CHARGE).getText().trim();
        if ("FREE".equalsIgnoreCase(text)) {
            return 0.0;
        }
        return parseCurrency(text);
    }

    public double getCartTotal() {
        waitUntilLoaded();
        if (driver.findElements(CART_TOTAL).isEmpty()) {
            return 0.0;
        }
        return parseCurrency(driver.findElement(CART_TOTAL).getText());
    }

    public boolean isCartEmpty() {
        waitUntilLoaded();
        return !driver.findElements(EMPTY_CART_BANNER).isEmpty();
    }

    private int readQuantity(By qtyLocator) {
        WebElement qtyEl = wait.until(ExpectedConditions.visibilityOfElementLocated(qtyLocator));
        return parseInt(qtyEl.getText());
    }

    private String safeDomAttribute(WebElement element, String attr) {
        String val = element.getDomAttribute(attr);
        return val == null ? "" : val.trim();
    }

    private double toDouble(Object raw) {
        if (raw instanceof Number number) {
            return number.doubleValue();
        }
        return raw == null ? 0.0 : parseCurrency(String.valueOf(raw));
    }

    private int toInt(Object raw) {
        if (raw instanceof Number number) {
            return number.intValue();
        }
        return raw == null ? 0 : parseInt(String.valueOf(raw));
    }

    private double parseCurrency(String raw) {
        String cleaned = raw.replaceAll("[^0-9.]", "");
        if (cleaned.isEmpty()) {
            throw new IllegalStateException("Unable to parse currency amount from '" + raw + "'.");
        }
        return Double.parseDouble(cleaned);
    }

    private int parseInt(String raw) {
        String cleaned = raw.replaceAll("[^0-9]", "");
        if (cleaned.isEmpty()) {
            throw new IllegalStateException("Unable to parse integer from '" + raw + "'.");
        }
        return Integer.parseInt(cleaned);
    }
}
