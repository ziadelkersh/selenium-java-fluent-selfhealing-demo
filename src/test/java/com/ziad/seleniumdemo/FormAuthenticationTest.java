package com.ziad.seleniumdemo;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ziad.seleniumdemo.core.Credentials;
import com.ziad.seleniumdemo.core.HealingReport;
import com.ziad.seleniumdemo.pages.DemoSite;
import com.ziad.seleniumdemo.pages.FormAuthenticationPage;
import com.ziad.seleniumdemo.pages.SecureAreaPage;

class FormAuthenticationTest extends BaseTest {

    @Test
    @DisplayName("Valid credentials open the secure area")
    void validCredentialsOpenTheSecureArea() {
        var secureArea = signIn();

        assertTrue(secureArea.flashMessage().contains(SecureAreaPage.LOGGED_IN_FLASH),
                "the secure area banner should confirm the login");
        assertTrue(secureArea.isCurrentPage(), "the URL should be the secure area");
        assertTrue(HealingReport.events().isEmpty(),
                "no locator should have needed healing on a clean run: " + HealingReport.summary());
    }

    @Test
    @DisplayName("A wrong password is rejected with an error banner")
    void wrongPasswordIsRejected() {
        var loginPage = DemoSite.open(browser)
                .login()
                .withCredentials(Credentials.standardWithWrongPassword())
                .submitExpectingError();

        assertTrue(loginPage.flashMessage().contains(FormAuthenticationPage.INVALID_PASSWORD_FLASH),
                "the banner should say the password is invalid");
    }
}
