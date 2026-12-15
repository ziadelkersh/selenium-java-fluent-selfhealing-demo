package com.ziad.seleniumdemo.pages;

import org.openqa.selenium.By;

import com.ziad.seleniumdemo.core.Browser;
import com.ziad.seleniumdemo.core.SelfHealingLocator;

/**
 * The dynamic loading page: the result does not exist until the page has finished
 * its (artificial) load. This is the page that punishes a fixed sleep.
 */
public final class DynamicLoadingPage {

    /** The route of the example this page drives. */
    public static final String PATH = "/dynamic_loading/1";

    /** What the page shows once its load has finished. */
    public static final String FINISH_TEXT = "Hello World!";

    private static final SelfHealingLocator EXAMPLE_ONE = SelfHealingLocator.of(
            "dynamicLoading.exampleOne",
            By.cssSelector("a[href='/dynamic_loading/1']"),
            By.linkText("Example 1"));

    private static final SelfHealingLocator START = SelfHealingLocator.of(
            "dynamicLoading.start",
            By.cssSelector("#start button"),
            By.xpath("//button[normalize-space()='Start']"));

    private static final SelfHealingLocator FINISH = SelfHealingLocator.of(
            "dynamicLoading.finish",
            By.cssSelector("#finish h4"),
            By.cssSelector("#finish"));

    private final Browser browser;

    DynamicLoadingPage(Browser browser) {
        this.browser = browser;
    }

    public DynamicLoadingPage start() {
        browser.click(EXAMPLE_ONE);
        browser.click(START);
        return this;
    }

    /** Waits for the element that only exists after the load finishes. */
    public String finishText() {
        return browser.waitForTextContaining(FINISH, FINISH_TEXT);
    }
}
