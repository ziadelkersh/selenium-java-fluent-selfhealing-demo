package com.ziad.seleniumdemo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ziad.seleniumdemo.pages.DemoSite;
import com.ziad.seleniumdemo.pages.DropdownPage;

class DropdownTest extends BaseTest {

    @Test
    @DisplayName("Selecting an option by its visible text updates the select")
    void selectsAnOptionByVisibleText() {
        var page = DemoSite.open(browser)
                .home()
                .dropdown()
                .selectByVisibleText(DropdownPage.OPTION_TWO);

        assertEquals(DropdownPage.OPTION_TWO, page.selectedOption(),
                "the dropdown should hold the chosen option");
    }
}
