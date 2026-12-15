package com.ziad.seleniumdemo.pages;

import com.ziad.seleniumdemo.core.Browser;

/**
 * Entry point for the demo application. Every journey starts here, which keeps the
 * base URL in one place and makes the fluent chains read like a sentence:
 * {@code DemoSite.open(browser).home().formAuthentication().withUsername(..)}.
 */
public final class DemoSite {

    public static final String BASE_URL = "https://the-internet.herokuapp.com";

    private final Browser browser;

    private DemoSite(Browser browser) {
        this.browser = browser;
    }

    public static DemoSite open(Browser browser) {
        browser.goTo(BASE_URL);
        return new DemoSite(browser);
    }

    public HomePage home() {
        return new HomePage(browser);
    }

    /** Opens the login page with a specific set of locators. */
    public FormAuthenticationPage loginPage(LoginSelectors selectors) {
        browser.goTo(BASE_URL + "/login");
        return new FormAuthenticationPage(browser, selectors);
    }
}
