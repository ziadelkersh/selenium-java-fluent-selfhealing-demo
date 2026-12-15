package com.ziad.seleniumdemo.pages;

import com.ziad.seleniumdemo.core.Browser;
import com.ziad.seleniumdemo.core.Credentials;

/**
 * The login form, written as a chain. Each call returns the page itself until the
 * action navigates, and then it returns the page that follows.
 */
public final class FormAuthenticationPage {

    /** The route this page lives at, relative to the site's base URL. */
    public static final String PATH = "/login";

    /** What the site's banner says when a password is wrong. */
    public static final String INVALID_PASSWORD_FLASH = "Your password is invalid!";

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

    /** Fills the form from the config, without submitting. */
    public FormAuthenticationPage withCredentials(Credentials credentials) {
        return withUsername(credentials.username()).withPassword(credentials.password());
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
