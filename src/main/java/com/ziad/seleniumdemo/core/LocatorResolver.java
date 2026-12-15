package com.ziad.seleniumdemo.core;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Resolves a {@link SelfHealingLocator} against the page.
 *
 * <p>The rules, in order:
 * <ol>
 *   <li>Try the strategies in the order the locator declares them.</li>
 *   <li>Give each strategy a slice of the total wait, so a page that is still
 *       loading gets the same patience as before and a broken locator cannot eat
 *       the whole timeout on its own.</li>
 *   <li>If a fallback is what worked, record a {@link HealingEvent}. The test still
 *       passes, but the healing is written down and can be asserted on.</li>
 *   <li>If nothing works, fail with every strategy that was tried, in the message.</li>
 * </ol>
 *
 * <p>The per-strategy floor comes from {@code minPerStrategySeconds} in the config.
 */
public final class LocatorResolver {

    private static final Duration MINIMUM_PER_STRATEGY = Config.minPerStrategy();

    private LocatorResolver() {
    }

    public static WebElement resolve(WebDriver driver, SelfHealingLocator locator, Duration totalWait) {
        List<By> strategies = locator.strategies();
        Duration perStrategy = perStrategyTimeout(totalWait, strategies.size());

        for (int index = 0; index < strategies.size(); index++) {
            By strategy = strategies.get(index);
            try {
                WebElement element = new WebDriverWait(driver, perStrategy)
                        .ignoring(NoSuchElementException.class)
                        .ignoring(StaleElementReferenceException.class)
                        .until(d -> {
                            WebElement candidate = d.findElement(strategy);
                            return candidate.isDisplayed() ? candidate : null;
                        });

                if (index > 0) {
                    HealingReport.record(new HealingEvent(
                            locator.name(), strategy.toString(), locator.primary().toString(), index));
                }
                return element;
            } catch (org.openqa.selenium.TimeoutException ignored) {
                // Try the next strategy.
            }
        }

        throw new NoSuchElementException(
                "Locator '%s' did not resolve. Strategies tried, in order: %s"
                        .formatted(locator.name(), strategies));
    }

    /**
     * Whether any strategy matches right now, without waiting. Used for the "is this on
     * the page at all" questions, which should not record healing: nothing was healed,
     * the element was simply looked for.
     */
    public static boolean isPresent(WebDriver driver, SelfHealingLocator locator) {
        for (By strategy : locator.strategies()) {
            if (!driver.findElements(strategy).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static Duration perStrategyTimeout(Duration totalWait, int strategyCount) {
        Duration slice = totalWait.dividedBy(strategyCount);
        return slice.compareTo(MINIMUM_PER_STRATEGY) < 0 ? MINIMUM_PER_STRATEGY : slice;
    }
}
