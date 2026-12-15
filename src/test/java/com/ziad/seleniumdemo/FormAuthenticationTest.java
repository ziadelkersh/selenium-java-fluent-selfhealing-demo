package com.ziad.seleniumdemo;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ziad.seleniumdemo.core.HealingReport;
import com.ziad.seleniumdemo.pages.DemoSite;

class FormAuthenticationTest extends BaseTest {

    @Test
    @DisplayName("Valid credentials open the secure area")
    void validCredentialsOpenTheSecureArea() {
        var secureArea = DemoSite.open(browser)
                .home()
                .formAuthentication()
                .withUsername("tomsmith")
                .withPassword("SuperSecretPassword!")
                .submit();

        assertTrue(secureArea.flashMessage().contains("You logged into a secure area!"),
                "the secure area banner should confirm the login");
        assertTrue(secureArea.url().contains("/secure"), "the URL should be the secure area");
        assertTrue(HealingReport.events().isEmpty(),
                "no locator should have needed healing on a clean run: " + HealingReport.summary());
    }

    @Test
    @DisplayName("A wrong password is rejected with an error banner")
    void wrongPasswordIsRejected() {
        var loginPage = DemoSite.open(browser)
                .home()
                .formAuthentication()
                .withUsername("tomsmith")
                .withPassword("not-the-password")
                .submitExpectingError();

        assertTrue(loginPage.flashMessage().contains("Your password is invalid!"),
                "the banner should say the password is invalid");
    }
}
