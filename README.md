# Selenium Java: fluent interface and self-healing locators (demo)

A small UI test framework in Java, built around two ideas that make a suite easier
to read and harder to break:

- a **fluent interface** instead of page objects, so a test reads as one sentence
- **self-healing locators**, so a changed id degrades a test instead of killing it

Five tests run against [the-internet.herokuapp.com](https://the-internet.herokuapp.com),
a public demo site with a login form, a dynamic loading page and a dropdown. All
five pass, locally and in CI.

## Stack

| Piece | Choice | Version |
| --- | --- | --- |
| Language | Java | 17 |
| Build | Maven | 3.9 |
| Browser automation | Selenium WebDriver | 4.35 |
| Test framework | JUnit 5 (Jupiter) | 5.11 |
| CI | GitHub Actions | - |

No driver binaries in the repository: Selenium 4 downloads the matching driver with
Selenium Manager on the first run.

## What it looks like

```java
var secureArea = DemoSite.open(browser)
        .home()
        .formAuthentication()
        .withCredentials(Credentials.standard())
        .submit();

assertTrue(secureArea.flashMessage().contains(SecureAreaPage.LOGGED_IN_FLASH));
```

The account is read from `framework.properties`, and the wording of the banner belongs
to `SecureAreaPage`. A test holds neither.

And the self-healing case, where the page has been renamed underneath the test:

```java
var secureArea = DemoSite.open(browser)
        .loginPage(LoginSelectors.afterFrontEndChange())   // primary id no longer exists
        .withCredentials(Credentials.standard())
        .submit();                                          // still works, and says how

assertTrue(HealingReport.isHealed("login.username"));
```

## Why a fluent interface instead of page objects

Page objects answer "where is this element" and "what can I do on this page". A
fluent interface answers the same questions but keeps the answer in the chain:

- **A test reads like the user's journey.** `withUsername(..).withPassword(..).submit()`
  is the journey. In a page-object suite the same test is four statements with a page
  variable between each one, and the journey is implied rather than written.
- **The chain enforces the order.** `submit()` returns `SecureAreaPage`, so a test
  cannot assert on the secure area before it has submitted. Nothing checks that at
  run time; the compiler does it.
- **Less ceremony.** No base page class to inherit, no page factory annotations, no
  `PageFactory.initElements`. Pages are plain classes with a `Browser` field.
- **The cost, honestly:** a long chain can hide where a failure happened, and it is
  easy to write a chain that is too clever. I keep chains to one screen change and
  break longer journeys into named steps.

## How the self-healing layer works

A locator is a named object holding an ordered list of strategies:

```java
SelfHealingLocator.of("login.username",
        By.id("username"),                 // primary: what the page has today
        By.name("username"),               // fallback: same control, different attribute
        By.cssSelector("input[type='text']"),
        By.xpath("//label[normalize-space()='Username']/following-sibling::input"));
```

`LocatorResolver` then:

1. tries each strategy in order, giving each one a slice of the total wait
   (`waitSeconds` split across the strategies, never less than `minPerStrategySeconds`);
2. treats "not found yet" and "stale" as "keep trying", exactly like a normal
   explicit wait;
3. when a fallback is what worked, records a `HealingEvent` with the locator name,
   the strategy that failed and the strategy that worked;
4. when nothing works, fails with every strategy listed in the message.

`HealingReport` collects those events per test. Healing is never silent: the test
that expects it asserts on it, and the test that does not expect it asserts the
report is empty. That is the difference between self-healing and hiding a bug.

The strategies are not random guesses. Each fallback is a different, stable way to
describe the same control: its name attribute, its input type, its visible label.
A locator with no such alternative should not be given invented ones.

## Project structure

```
selenium-java-fluent-demo/
├── .github/workflows/ci.yml
├── pom.xml
├── src/main/resources/framework.properties   every value a run reads (the config seam)
├── src/main/java/com/ziad/seleniumdemo/
│   ├── core/Browser.java              the only class that touches WebDriver
│   ├── core/Config.java               reads framework.properties; -D and env override it
│   ├── core/Credentials.java          a username and password, from the config
│   ├── core/SelfHealingLocator.java   a named locator with ordered strategies
│   ├── core/LocatorResolver.java      tries them in order, records what worked
│   ├── core/HealingEvent.java         one healing, as a record
│   ├── core/HealingReport.java        every healing in the run
│   └── pages/                         DemoSite, HomePage, FormAuthenticationPage,
│                                      SecureAreaPage, DynamicLoadingPage, DropdownPage,
│                                      LoginSelectors
└── src/test/java/com/ziad/seleniumdemo/
    ├── BaseTest.java                  one browser per test, clean report per test, signIn()
    ├── FormAuthenticationTest.java
    ├── SelfHealingTest.java
    ├── DynamicLoadingTest.java
    └── DropdownTest.java
```

Every page class declares its route once (`public static final String PATH = "/login";`)
and its own application text as constants, so a test names the fact rather than the
string. `NOTES.md` has the three recipes: where a new test, a new page and a new config
value go.

## Tests

| Test | What it covers |
| --- | --- |
| `FormAuthenticationTest.validCredentialsOpenTheSecureArea` | Fluent login chain reaches the secure area; no locator needed healing |
| `FormAuthenticationTest.wrongPasswordIsRejected` | Negative login: the error banner appears and says why |
| `SelfHealingTest.renamedIdIsHealedByFallback` | A broken primary id is healed by a fallback, and the healing is recorded and asserted |
| `DynamicLoadingTest.waitsForTheElementThatAppearsLater` | Waits for an element that only exists after loading, with no fixed sleep |
| `DropdownTest.selectsAnOptionByVisibleText` | Selecting by visible text updates the select |

The login account is the one the demo site publishes on its own page. It lives in
`framework.properties` and is reached as `Credentials.standard()`, so no test carries a
credential. No real credentials anywhere.

## Running it

Requirements: JDK 17 and Chrome (or Firefox).

```bash
mvn test                          # all five, headless
mvn test -Dheadless=false         # watch the browser
mvn test -Dbrowser=firefox        # Firefox instead of Chrome
mvn test -Dtest=SelfHealingTest   # one class
mvn test -DbaseUrl=https://the-internet.herokuapp.com   # any key from the config
```

Every default is in `src/main/resources/framework.properties`. A `-Dkey=value` (or the
environment variable `KEY_VALUE`) overrides it for one run without editing the file:
system property, then environment variable, then the file.

Each test prints its self-healing report at the end, so a healed locator is visible
in the console even when the test passes:

```
Self-healing report: 1 locator(s) needed a fallback
  - login.username: primary By.id: user-name failed, healed with By.name: username (fallback 1)
```

## CI

`.github/workflows/ci.yml` runs on every push to `main`, every pull request and on
demand: JDK 17 with the Maven cache, `mvn -B verify` headless, then the Surefire
reports uploaded as an artefact even when the run fails.

## What I would add next

- A per-run healing summary written to a file, so healing can be tracked over time
  and a locator that heals repeatedly gets fixed instead of tolerated.
- A hard limit per locator: after N healings in a run, fail the test and force the
  locator to be updated.
- Parallel execution with a browser per thread, once the suite is bigger.
- A browser matrix (Chrome and Firefox) in CI.
- Screenshots on failure, saved next to the Surefire report.
