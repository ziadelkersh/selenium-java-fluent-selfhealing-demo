package com.ziad.seleniumdemo.pages;

import org.openqa.selenium.By;

import com.ziad.seleniumdemo.core.Browser;
import com.ziad.seleniumdemo.core.SelfHealingLocator;

public final class SecureAreaPage {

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

    public FormAuthenticationPage logout() {
        browser.click(LOGOUT);
        return new FormAuthenticationPage(browser, LoginSelectors.standard());
    }
}
