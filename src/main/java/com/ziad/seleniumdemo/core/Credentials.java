package com.ziad.seleniumdemo.core;

/**
 * A username and password, read from {@code framework.properties}.
 *
 * <p>The values are the demo site's own published account, so they are not secrets.
 * They live in the config file anyway, so no test carries a credential in its body.
 */
public record Credentials(String username, String password) {

    /** The account the demo site publishes on its login page. */
    public static Credentials standard() {
        return Config.credentials("standard");
    }

    /** The same username with a password the site must reject. */
    public static Credentials standardWithWrongPassword() {
        return new Credentials(Config.get("standard.username"), Config.get("standard.wrongPassword"));
    }
}
