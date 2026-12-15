package com.ziad.seleniumdemo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ziad.seleniumdemo.core.Credentials;
import com.ziad.seleniumdemo.core.HealingReport;
import com.ziad.seleniumdemo.pages.DemoSite;
import com.ziad.seleniumdemo.pages.LoginSelectors;
import com.ziad.seleniumdemo.pages.SecureAreaPage;

class SelfHealingTest extends BaseTest {

    @Test
    @DisplayName("A renamed id is healed by the locator's fallback, and the healing is reported")
    void renamedIdIsHealedByFallback() {
        var secureArea = DemoSite.open(browser)
                .loginPage(LoginSelectors.afterFrontEndChange())
                .withCredentials(Credentials.standard())
                .submit();

        assertTrue(secureArea.flashMessage().contains(SecureAreaPage.LOGGED_IN_FLASH),
                "the login should still work even though the primary id no longer exists");

        assertTrue(HealingReport.isHealed("login.username"),
                "the username locator should be reported as healed: " + HealingReport.summary());

        var healed = HealingReport.events().stream()
                .filter(event -> event.locatorName().equals("login.username"))
                .findFirst()
                .orElseThrow();

        assertEquals("By.id: user-name", healed.brokenStrategy(), "the broken strategy is recorded");
        assertTrue(healed.usedStrategy().contains("username"),
                "the strategy that worked is recorded: " + healed.usedStrategy());
        assertFalse(HealingReport.isHealed("login.password"),
                "the password locator is untouched and must not be reported");
    }
}
