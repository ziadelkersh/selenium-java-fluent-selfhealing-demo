package com.ziad.seleniumdemo.pages;

import com.ziad.seleniumdemo.core.Browser;
import com.ziad.seleniumdemo.core.Config;

/**
 * Entry point for the demo application. Every journey starts here, which keeps the
 * base URL in one place and makes the fluent chains read like a sentence:
 * {@code DemoSite.open(browser).login().withCredentials(Credentials.standard())}.
 */
public final class DemoSite {

    /** The site under test, from framework.properties. No test and no page spells this out. */
    public static final String BASE_URL = Config.baseUrl();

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

    /** The login page with the standard locator set: the short path for a test that just signs in. */
    public FormAuthenticationPage login() {
        return loginPage(LoginSelectors.standard());
    }

    /** Opens the login page with a specific set of locators. */
    public FormAuthenticationPage loginPage(LoginSelectors selectors) {
        browser.goTo(BASE_URL + FormAuthenticationPage.PATH);
        return new FormAuthenticationPage(browser, selectors);
    }
}
