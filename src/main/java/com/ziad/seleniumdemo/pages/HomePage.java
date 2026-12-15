package com.ziad.seleniumdemo.pages;

import org.openqa.selenium.By;

import com.ziad.seleniumdemo.core.Browser;
import com.ziad.seleniumdemo.core.SelfHealingLocator;

/** The list of example pages. Each method navigates and hands back the next page. */
public final class HomePage {

    private static final SelfHealingLocator FORM_AUTHENTICATION = SelfHealingLocator.of(
            "home.formAuthentication",
            By.linkText("Form Authentication"),
            By.cssSelector("a[href='/login']"));

    private static final SelfHealingLocator DYNAMIC_LOADING = SelfHealingLocator.of(
            "home.dynamicLoading",
            By.linkText("Dynamic Loading"),
            By.cssSelector("a[href='/dynamic_loading']"));

    private static final SelfHealingLocator DROPDOWN = SelfHealingLocator.of(
            "home.dropdown",
            By.linkText("Dropdown"),
            By.cssSelector("a[href='/dropdown']"));

    private final Browser browser;

    HomePage(Browser browser) {
        this.browser = browser;
    }

    public FormAuthenticationPage formAuthentication() {
        browser.click(FORM_AUTHENTICATION);
        return new FormAuthenticationPage(browser, LoginSelectors.standard());
    }

    public DynamicLoadingPage dynamicLoading() {
        browser.click(DYNAMIC_LOADING);
        return new DynamicLoadingPage(browser);
    }

    public DropdownPage dropdown() {
        browser.click(DROPDOWN);
        return new DropdownPage(browser);
    }

    public String heading() {
        return browser.textOf(SelfHealingLocator.of("home.heading", By.cssSelector("h1"), By.tagName("h1")));
    }
}
