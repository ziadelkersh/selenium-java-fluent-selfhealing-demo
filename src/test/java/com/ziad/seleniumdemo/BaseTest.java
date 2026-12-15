package com.ziad.seleniumdemo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import com.ziad.seleniumdemo.core.Browser;
import com.ziad.seleniumdemo.core.Credentials;
import com.ziad.seleniumdemo.core.HealingReport;
import com.ziad.seleniumdemo.pages.DemoSite;
import com.ziad.seleniumdemo.pages.SecureAreaPage;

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

    /**
     * The login every test needs, with the account from framework.properties. A test
     * that is about the login form itself can still write the chain out by hand.
     */
    protected SecureAreaPage signIn() {
        return DemoSite.open(browser).login().withCredentials(Credentials.standard()).submit();
    }
}
