package com.smartcart.driver;

import io.github.bonigarcia.wdm.WebDriverManager;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.locks.LockSupport;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Centralizes Chrome browser configuration, WebDriver creation (local or RemoteWebDriver), and cleanup.
 */
public final class DriverManager {

    private static final Duration PAGE_LOAD_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration DEFAULT_WAIT_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration REMOTE_READY_TIMEOUT = Duration.ofSeconds(45);

    private DriverManager() {
        // Utility class; prevent instantiation
    }

    /**
     * Returns the configured remote Selenium URL from {@code -Dselenium.remote.url}
     * or environment variable {@code SELENIUM_REMOTE_URL}, or empty string for local mode.
     */
    public static String getRemoteSeleniumUrl() {
        String sysProp = System.getProperty("selenium.remote.url", "").trim();
        if (!sysProp.isBlank()) {
            return sysProp;
        }
        String envVar = System.getenv("SELENIUM_REMOTE_URL");
        return envVar == null ? "" : envVar.trim();
    }

    /**
     * Returns true when Selenium is configured to connect to a remote WebDriver container.
     */
    public static boolean isRemoteExecution() {
        return !getRemoteSeleniumUrl().isBlank();
    }

    /**
     * Initializes Chrome (local ChromeDriver or RemoteWebDriver depending on environment configuration).
     *
     * @return a configured WebDriver instance
     */
    public static WebDriver createChromeDriver() {
        return createChromeDriver(false);
    }

    /**
     * Initializes Chrome and configures browser options.
     *
     * @param keepOpen true to keep Chrome open after main() exits (local detach; remote session stays open by skipping quit)
     * @return a configured WebDriver instance
     */
    public static WebDriver createChromeDriver(boolean keepOpen) {
        String remoteUrl = getRemoteSeleniumUrl();
        if (!remoteUrl.isBlank()) {
            return createRemoteChromeDriver(remoteUrl);
        }
        return createLocalChromeDriver(keepOpen);
    }

    private static WebDriver createLocalChromeDriver(boolean keepOpen) {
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
        configureTimeouts(driver);
        return driver;
    }

    private static WebDriver createRemoteChromeDriver(String remoteUrl) {
        URI remoteUri = URI.create(remoteUrl);
        waitForRemoteSeleniumReady(remoteUri);

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--window-size=1920,1080");
        options.addArguments("--remote-allow-origins=*");

        try {
            WebDriver driver = new RemoteWebDriver(remoteUri.toURL(), options);
            configureTimeouts(driver);
            return driver;
        } catch (MalformedURLException ex) {
            throw new IllegalArgumentException("Invalid SELENIUM_REMOTE_URL: '" + remoteUrl + "'", ex);
        }
    }

    private static void waitForRemoteSeleniumReady(URI remoteUri) {
        String base = remoteUri.toString().replaceAll("/+$", "");
        if (base.endsWith("/wd/hub")) {
            base = base.substring(0, base.length() - "/wd/hub".length());
        }
        URI statusUri = URI.create(base + "/status");

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        Instant deadline = Instant.now().plus(REMOTE_READY_TIMEOUT);
        String lastError = "No response";

        while (Instant.now().isBefore(deadline)) {
            try {
                HttpRequest request = HttpRequest.newBuilder(statusUri)
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200 && response.body() != null
                        && response.body().replaceAll("\\s+", "").contains("\"ready\":true")) {
                    return;
                }
                lastError = "HTTP " + response.statusCode();
            } catch (Exception ex) {
                lastError = ex.getMessage();
            }
            LockSupport.parkNanos(500_000_000L);
        }

        throw new IllegalStateException(
                "Timed out waiting for Remote Selenium browser at " + statusUri + " (" + lastError + ").");
    }

    private static void configureTimeouts(WebDriver driver) {
        driver.manage().timeouts().pageLoadTimeout(PAGE_LOAD_TIMEOUT);
        // Keep implicit wait at zero so explicit WebDriverWait remains predictable
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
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
