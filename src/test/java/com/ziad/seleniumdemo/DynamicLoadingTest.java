package com.ziad.seleniumdemo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ziad.seleniumdemo.pages.DemoSite;

class DynamicLoadingTest extends BaseTest {

    @Test
    @DisplayName("The element that appears after loading is waited for, not slept through")
    void waitsForTheElementThatAppearsLater() {
        var page = DemoSite.open(browser)
                .home()
                .dynamicLoading()
                .start();

        assertEquals("Hello World!", page.finishText(), "the finished element should show its text");
    }
}
