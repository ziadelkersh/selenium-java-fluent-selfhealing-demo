package com.ziad.seleniumdemo.pages;

import org.openqa.selenium.By;

import com.ziad.seleniumdemo.core.Browser;
import com.ziad.seleniumdemo.core.SelfHealingLocator;

public final class DropdownPage {

    /** The route this page lives at, relative to the site's base URL. */
    public static final String PATH = "/dropdown";

    /** The options the page offers, by the text a person sees. */
    public static final String OPTION_ONE = "Option 1";
    public static final String OPTION_TWO = "Option 2";

    private static final SelfHealingLocator DROPDOWN = SelfHealingLocator.of(
            "dropdown.select",
            By.id("dropdown"),
            By.cssSelector("select"),
            By.xpath("//select[@id='dropdown' or not(@id)]"));

    private final Browser browser;

    DropdownPage(Browser browser) {
        this.browser = browser;
    }

    public DropdownPage selectByVisibleText(String option) {
        browser.selectByVisibleText(DROPDOWN, option);
        return this;
    }

    public String selectedOption() {
        return browser.selectedOption(DROPDOWN);
    }
}
