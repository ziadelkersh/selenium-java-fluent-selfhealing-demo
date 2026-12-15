package com.ziad.seleniumdemo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ziad.seleniumdemo.pages.DemoSite;

class DropdownTest extends BaseTest {

    @Test
    @DisplayName("Selecting an option by its visible text updates the select")
    void selectsAnOptionByVisibleText() {
        var page = DemoSite.open(browser)
                .home()
                .dropdown()
                .selectByVisibleText("Option 2");

        assertEquals("Option 2", page.selectedOption(), "the dropdown should hold the chosen option");
    }
}
