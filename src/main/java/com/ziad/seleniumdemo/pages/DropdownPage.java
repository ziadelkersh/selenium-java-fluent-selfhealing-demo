package com.ziad.seleniumdemo.pages;

import org.openqa.selenium.By;

import com.ziad.seleniumdemo.core.Browser;
import com.ziad.seleniumdemo.core.SelfHealingLocator;

public final class DropdownPage {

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
