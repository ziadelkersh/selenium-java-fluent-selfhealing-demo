package com.ziad.seleniumdemo.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Collects every self-healing event during a test run.
 *
 * <p>The point of a self-healing layer is that it must never be silent. A healed
 * locator means the application changed and the test survived, which is useful
 * information, not something to hide. This report is what makes it visible: tests
 * can assert on it, and the end of a run can print it.
 */
public final class HealingReport {

    private static final List<HealingEvent> EVENTS = Collections.synchronizedList(new ArrayList<>());

    private HealingReport() {
    }

    public static void record(HealingEvent event) {
        EVENTS.add(event);
    }

    /** Called before each test so one test's healing never leaks into another's assertions. */
    public static void reset() {
        EVENTS.clear();
    }

    public static List<HealingEvent> events() {
        synchronized (EVENTS) {
            return List.copyOf(EVENTS);
        }
    }

    public static boolean isHealed(String locatorName) {
        return events().stream().anyMatch(event -> event.locatorName().equals(locatorName));
    }

    public static String summary() {
        var events = events();
        if (events.isEmpty()) {
            return "Self-healing report: every locator resolved on its primary strategy.";
        }

        var builder = new StringBuilder("Self-healing report: %d locator(s) needed a fallback%n"
                .formatted(events.size()));
        events.forEach(event -> builder.append("  - ").append(event).append(System.lineSeparator()));
        return builder.toString();
    }
}
