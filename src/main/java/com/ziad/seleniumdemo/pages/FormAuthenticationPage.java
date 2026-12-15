package com.ziad.seleniumdemo.pages;

import com.ziad.seleniumdemo.core.Browser;

/**
 * The login form, written as a chain. Each call returns the page itself until the
 * action navigates, and then it returns the page that follows.
 */
public final class FormAuthenticationPage {

    private final Browser browser;
    private final LoginSelectors selectors;

    FormAuthenticationPage(Browser browser, LoginSelectors selectors) {
        this.browser = browser;
        this.selectors = selectors;
    }

    public FormAuthenticationPage withUsername(String username) {
        browser.type(selectors.username(), username);
        return this;
    }

    public FormAuthenticationPage withPassword(String password) {
        browser.type(selectors.password(), password);
        return this;
    }

    /** Submits and returns the secure area, because a valid login always lands there. */
    public SecureAreaPage submit() {
        browser.click(selectors.loginButton());
        return new SecureAreaPage(browser);
    }

    /** Submits expecting rejection, and waits for the banner that proves it was rejected. */
    public FormAuthenticationPage submitExpectingError() {
        browser.click(selectors.loginButton());
        browser.waitForTextContaining(selectors.flash(), "invalid");
        return this;
    }

    public String flashMessage() {
        return browser.textOf(selectors.flash());
    }
}
