package com.ziad.seleniumdemo.core;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.support.ui.Select;

/**
 * The only class that touches WebDriver directly.
 *
 * <p>Every method returns the browser (or the value asked for), so a test can be
 * written as one readable sentence. Each interaction goes through the
 * self-healing resolver, which means no test and no page class ever calls
 * {@code driver.findElement} on its own.
 */
public final class Browser implements AutoCloseable {

    private static final Duration DEFAULT_WAIT = Duration.ofSeconds(10);

    private final WebDriver driver;
    private final Duration wait;

    private Browser(WebDriver driver, Duration wait) {
        this.driver = driver;
        this.wait = wait;
    }

    /** Chrome by default, Firefox with -Dbrowser=firefox, headless unless -Dheadless=false. */
    public static Browser launch() {
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "true"));
        String browser = System.getProperty("browser", "chrome").toLowerCase();

        WebDriver driver = browser.equals("firefox") ? firefox(headless) : chrome(headless);

        // Explicit waits only: an implicit wait would quietly add its duration to
        // every single lookup and hide the real timing of the page.
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        return new Browser(driver, DEFAULT_WAIT);
    }

    private static WebDriver chrome(boolean headless) {
        var options = new ChromeOptions();
        if (headless) {
            options.addArguments("--headless=new", "--window-size=1440,900");
        }
        options.addArguments("--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu");
        options.addArguments("--disable-search-engine-choice-screen");
        return new ChromeDriver(options);
    }

    private static WebDriver firefox(boolean headless) {
        var options = new FirefoxOptions();
        if (headless) {
            options.addArguments("-headless", "--width=1440", "--height=900");
        }
        return new FirefoxDriver(options);
    }

    public Browser goTo(String url) {
        driver.get(url);
        return this;
    }

    public Browser type(SelfHealingLocator locator, String text) {
        element(locator).sendKeys(text);
        return this;
    }

    public Browser click(SelfHealingLocator locator) {
        element(locator).click();
        return this;
    }

    public String textOf(SelfHealingLocator locator) {
        return element(locator).getText().trim();
    }

    public boolean isVisible(SelfHealingLocator locator) {
        return !driver.findElements(locator.primary()).isEmpty();
    }

    public Browser selectByVisibleText(SelfHealingLocator locator, String option) {
        new Select(element(locator)).selectByVisibleText(option);
        return this;
    }

    public String selectedOption(SelfHealingLocator locator) {
        return new Select(element(locator)).getFirstSelectedOption().getText().trim();
    }

    /** Waits until the element's text contains what is expected, then returns the text. */
    public String waitForTextContaining(SelfHealingLocator locator, String expected) {
        var deadline = System.nanoTime() + wait.toNanos();
        String last = "";
        while (System.nanoTime() < deadline) {
            try {
                last = textOf(locator);
                if (last.contains(expected)) {
                    return last;
                }
            } catch (RuntimeException notYetThere) {
                last = "";
            }
        }
        throw new AssertionError(
                "Expected '%s' to contain '%s' but the text was '%s'".formatted(locator.name(), expected, last));
    }

    public String url() {
        return driver.getCurrentUrl();
    }

    public List<WebElement> findAll(By by) {
        return driver.findElements(by);
    }

    public WebDriver raw() {
        return driver;
    }

    private WebElement element(SelfHealingLocator locator) {
        return LocatorResolver.resolve(driver, locator, wait);
    }

    @Override
    public void close() {
        try {
            driver.quit();
        } finally {
            if (driver instanceof AutoCloseable closeable) {
                try {
                    closeable.close();
                } catch (Exception ignored) {
                    // quitting is enough
                }
            }
        }
    }
}
