package com.ziad.seleniumdemo.pages;

import org.openqa.selenium.By;

import com.ziad.seleniumdemo.core.SelfHealingLocator;

/**
 * The locators of the login form, grouped so a test can swap the whole set.
 *
 * <p>Each locator carries its fallbacks, in priority order. The fallbacks are not
 * random guesses: they are different, stable ways to describe the same control
 * (its name attribute, its input type, its visible label).
 *
 * @param username    the username input
 * @param password    the password input
 * @param loginButton the submit button
 * @param flash       the flash banner that reports success or failure
 */
public record LoginSelectors(SelfHealingLocator username,
                             SelfHealingLocator password,
                             SelfHealingLocator loginButton,
                             SelfHealingLocator flash) {

    public static LoginSelectors standard() {
        return new LoginSelectors(
                SelfHealingLocator.of("login.username",
                        By.id("username"),
                        By.name("username"),
                        By.cssSelector("input[type='text']"),
                        By.xpath("//label[normalize-space()='Username']/following-sibling::input")),
                SelfHealingLocator.of("login.password",
                        By.id("password"),
                        By.name("password"),
                        By.cssSelector("input[type='password']")),
                SelfHealingLocator.of("login.submit",
                        By.cssSelector("button[type='submit']"),
                        By.xpath("//button[normalize-space()='Login']"),
                        By.cssSelector("button.radius")),
                SelfHealingLocator.of("login.flash",
                        By.id("flash"),
                        By.cssSelector(".flash")));
    }

    /**
     * What the page looks like to a test written against last week's front end: the
     * username input no longer has the id {@code username}. Nothing else changed.
     * The fallbacks in {@link #standard()} still describe the control correctly, which
     * is the whole point of the layer.
     */
    public static LoginSelectors afterFrontEndChange() {
        var standard = standard();
        return new LoginSelectors(
                standard.username().withPrimaryReplacedBy(By.id("user-name")),
                standard.password(),
                standard.loginButton(),
                standard.flash());
    }
}
