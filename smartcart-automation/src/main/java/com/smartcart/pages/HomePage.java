package com.smartcart.pages;

import com.smartcart.driver.DriverManager;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Page Object representing the SmartCart homepage.
 */
public class HomePage {

    public static final String DEFAULT_URL = "http://localhost:5173/";

    private static final By BRAND_LOGO = By.cssSelector("[data-testid='brand-logo']");
    private static final By SEARCH_INPUT = By.id("search-input");
    private static final By CART_BUTTON = By.id("cart-button");
    private static final By HERO_HEADING = By.cssSelector("h1");
    private static final By SHOP_NOW_BUTTON = By.cssSelector("[data-testid='shop-now-button']");

    private final WebDriver driver;
    private final WebDriverWait wait;
    private final String baseUrl;

    public HomePage(WebDriver driver) {
        this(driver, resolveBaseUrl());
    }

    /**
     * Resolves the SmartCart frontend URL from {@code -Dsmartcart.url},
     * environment variable {@code SMARTCART_URL}, or {@link #DEFAULT_URL}.
     */
    public static String resolveBaseUrl() {
        String sysProp = System.getProperty("smartcart.url", "").trim();
        String envVar = System.getenv("SMARTCART_URL");
        String trimmedEnv = envVar == null ? "" : envVar.trim();

        if (!sysProp.isBlank() && !sysProp.equals(DEFAULT_URL)) {
            return sysProp;
        }
        if (!trimmedEnv.isBlank()) {
            return trimmedEnv;
        }
        if (!sysProp.isBlank()) {
            return sysProp;
        }
        return DEFAULT_URL;
    }

    public HomePage(WebDriver driver, String baseUrl) {
        if (driver == null) {
            throw new IllegalArgumentException("WebDriver instance must not be null.");
        }
        this.driver = driver;
        this.wait = DriverManager.createWait(driver);
        this.baseUrl = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_URL : baseUrl;
    }

    /**
     * Navigates to the SmartCart homepage and waits until key UI elements are visible.
     *
     * @return this HomePage instance for fluent chaining
     */
    public HomePage open() {
        driver.get(baseUrl);
        waitUntilLoaded();
        return this;
    }

    /**
     * Waits until the document is ready and core SmartCart homepage elements are rendered.
     */
    public void waitUntilLoaded() {
        wait.until(webDriver -> "complete".equals(
                ((JavascriptExecutor) webDriver).executeScript("return document.readyState")));
        wait.until(ExpectedConditions.visibilityOfElementLocated(BRAND_LOGO));
        wait.until(ExpectedConditions.visibilityOfElementLocated(SEARCH_INPUT));
        wait.until(ExpectedConditions.visibilityOfElementLocated(CART_BUTTON));
        wait.until(ExpectedConditions.visibilityOfElementLocated(HERO_HEADING));
    }

    /**
     * Returns the browser document title.
     *
     * @return current page title
     */
    public String getPageTitle() {
        return driver.getTitle();
    }

    /**
     * Returns the hero section main heading text.
     *
     * @return hero heading text
     */
    public String getHeroHeadingText() {
        WebElement heading = wait.until(ExpectedConditions.visibilityOfElementLocated(HERO_HEADING));
        return heading.getText().trim();
    }

    /**
     * Verifies that the SmartCart homepage loaded properly and core interactive elements are accessible.
     *
     * @return true if the homepage is accessible and rendered properly
     */
    public boolean isAccessible() {
        try {
            waitUntilLoaded();
            String title = getPageTitle();
            WebElement searchInput = driver.findElement(SEARCH_INPUT);
            WebElement cartButton = driver.findElement(CART_BUTTON);
            WebElement shopNow = wait.until(ExpectedConditions.visibilityOfElementLocated(SHOP_NOW_BUTTON));

            return title != null
                    && title.contains("SmartCart")
                    && searchInput.isDisplayed()
                    && searchInput.isEnabled()
                    && cartButton.isDisplayed()
                    && shopNow.isDisplayed();
        } catch (TimeoutException ex) {
            return false;
        }
    }
}
