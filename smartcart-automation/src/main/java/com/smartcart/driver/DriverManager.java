package com.smartcart.driver;

import io.github.bonigarcia.wdm.WebDriverManager;
import java.time.Duration;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Centralizes Chrome browser configuration, WebDriver creation, and cleanup.
 */
public final class DriverManager {

    private static final Duration PAGE_LOAD_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration DEFAULT_WAIT_TIMEOUT = Duration.ofSeconds(15);

    private DriverManager() {
        // Utility class; prevent instantiation
    }

    /**
     * Initializes Google Chrome using WebDriverManager for automated test runs.
     *
     * @return a configured Chrome WebDriver instance
     */
    public static WebDriver createChromeDriver() {
        return createChromeDriver(false);
    }

    /**
     * Initializes Google Chrome using WebDriverManager and configures browser options.
     *
     * @param keepOpen true to detach Chrome so the browser window stays open after main() exits
     * @return a configured Chrome WebDriver instance
     */
    public static WebDriver createChromeDriver(boolean keepOpen) {
        WebDriverManager.chromedriver().setup();

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        options.addArguments("--remote-allow-origins=*");

        String userDataDir = System.getProperty("chrome.user.data.dir", "").trim();
        if (!userDataDir.isBlank()) {
            options.addArguments("--user-data-dir=" + userDataDir);
            String profileDir = System.getProperty("chrome.profile.directory", "").trim();
            if (!profileDir.isBlank()) {
                options.addArguments("--profile-directory=" + profileDir);
            }
        }

        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "false"));
        if (headless && !keepOpen) {
            options.addArguments("--headless=new");
            options.addArguments("--window-size=1440,900");
        }

        if (keepOpen) {
            options.setExperimentalOption("detach", true);
        }

        WebDriver driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(PAGE_LOAD_TIMEOUT);
        // Keep implicit wait at zero so explicit WebDriverWait remains predictable
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        return driver;
    }

    /**
     * Creates a WebDriverWait with the default timeout.
     *
     * @param driver active WebDriver instance
     * @return configured WebDriverWait
     */
    public static WebDriverWait createWait(WebDriver driver) {
        return createWait(driver, DEFAULT_WAIT_TIMEOUT);
    }

    /**
     * Creates a WebDriverWait with a custom timeout.
     *
     * @param driver  active WebDriver instance
     * @param timeout wait duration
     * @return configured WebDriverWait
     */
    public static WebDriverWait createWait(WebDriver driver, Duration timeout) {
        if (driver == null) {
            throw new IllegalArgumentException("WebDriver instance must not be null.");
        }
        return new WebDriverWait(driver, timeout);
    }

    /**
     * Safely quits the WebDriver instance and releases browser resources
     * without clearing localStorage or cart state beforehand.
     *
     * @param driver WebDriver instance to close (nullable)
     */
    public static void quitDriver(WebDriver driver) {
        if (driver != null) {
            try {
                driver.quit();
            } catch (Exception ex) {
                System.err.println("Warning: Failed to quit WebDriver cleanly: " + ex.getMessage());
            }
        }
    }
}
