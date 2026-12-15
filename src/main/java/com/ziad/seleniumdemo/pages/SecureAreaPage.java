package com.ziad.seleniumdemo.pages;

import org.openqa.selenium.By;

import com.ziad.seleniumdemo.core.Browser;
import com.ziad.seleniumdemo.core.SelfHealingLocator;

/** What a valid login lands on. */
public final class SecureAreaPage {

    /** The route this page lives at, relative to the site's base URL. */
    public static final String PATH = "/secure";

    /** What the site's banner says after a successful login. */
    public static final String LOGGED_IN_FLASH = "You logged into a secure area!";

    private static final SelfHealingLocator FLASH = SelfHealingLocator.of(
            "secure.flash", By.id("flash"), By.cssSelector(".flash"));

    private static final SelfHealingLocator LOGOUT = SelfHealingLocator.of(
            "secure.logout",
            By.cssSelector("a.button.secondary"),
            By.xpath("//a[normalize-space()='Logout']"),
            By.linkText("Logout"));

    private final Browser browser;

    SecureAreaPage(Browser browser) {
        this.browser = browser;
    }

    /** Waits for the banner, so the assertion never races the page. */
    public String flashMessage() {
        return browser.waitForTextContaining(FLASH, "secure area");
    }

    public String url() {
        return browser.url();
    }

    /** True when the browser is on this page, compared against this page's own route. */
    public boolean isCurrentPage() {
        return url().contains(PATH);
    }

    public FormAuthenticationPage logout() {
        browser.click(LOGOUT);
        return new FormAuthenticationPage(browser, LoginSelectors.standard());
    }
}
