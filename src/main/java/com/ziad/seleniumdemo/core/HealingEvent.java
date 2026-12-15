package com.ziad.seleniumdemo.core;

/**
 * One self-healing event: a locator whose first strategy failed and which was
 * resolved by a later one.
 *
 * @param locatorName   human name of the locator, e.g. "login.username"
 * @param usedStrategy  the strategy that actually found the element
 * @param brokenStrategy the strategy that was tried first and failed
 * @param fallbackIndex 0 means the primary worked (never recorded); 1 is the first fallback
 */
public record HealingEvent(String locatorName, String usedStrategy, String brokenStrategy, int fallbackIndex) {

    @Override
    public String toString() {
        return "%s: primary %s failed, healed with %s (fallback %d)"
                .formatted(locatorName, brokenStrategy, usedStrategy, fallbackIndex);
    }
}
