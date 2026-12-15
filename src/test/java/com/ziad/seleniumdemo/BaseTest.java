package com.ziad.seleniumdemo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import com.ziad.seleniumdemo.core.Browser;
import com.ziad.seleniumdemo.core.HealingReport;

/**
 * One browser per test. Every test starts with a clean healing report, so a test
 * that asserts "nothing healed" is not affected by a previous test.
 */
public abstract class BaseTest {

    protected Browser browser;

    @BeforeEach
    void openBrowser() {
        HealingReport.reset();
        browser = Browser.launch();
    }

    @AfterEach
    void closeBrowser() {
        try {
            System.out.println(HealingReport.summary());
        } finally {
            if (browser != null) {
                browser.close();
            }
        }
    }
}
