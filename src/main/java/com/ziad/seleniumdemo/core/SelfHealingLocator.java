package com.ziad.seleniumdemo.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.openqa.selenium.By;

/**
 * A named locator with an ordered list of strategies.
 *
 * <p>The first strategy is the one I consider correct today. The others are
 * fallbacks that describe the same element in a different way, so a change in the
 * application (a renamed id, a class that moved) degrades the locator instead of
 * breaking the test. Order matters: the resolver always tries them in the order
 * given and reports which one worked.
 *
 * <p>This is deliberately small. A locator is data, not behaviour; the resolution
 * logic lives in {@link LocatorResolver}.
 */
public final class SelfHealingLocator {

    private final String name;
    private final List<By> strategies;

    private SelfHealingLocator(String name, List<By> strategies) {
        if (strategies.isEmpty()) {
            throw new IllegalArgumentException("A locator needs at least one strategy: " + name);
        }
        this.name = name;
        this.strategies = List.copyOf(strategies);
    }

    public static SelfHealingLocator of(String name, By primary, By... fallbacks) {
        var all = new ArrayList<By>();
        all.add(primary);
        all.addAll(Arrays.asList(fallbacks));
        return new SelfHealingLocator(name, all);
    }

    /** A copy of this locator with a different primary strategy, for the "the UI changed" demo. */
    public SelfHealingLocator withPrimaryReplacedBy(By newPrimary) {
        var all = new ArrayList<>(strategies);
        all.set(0, newPrimary);
        return new SelfHealingLocator(name, all);
    }

    public String name() {
        return name;
    }

    public List<By> strategies() {
        return strategies;
    }

    public By primary() {
        return strategies.get(0);
    }

    @Override
    public String toString() {
        return name + " " + strategies;
    }
}
