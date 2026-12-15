# Notes to myself: how this Java framework works

Written for future me, learning this design as I build it. The C# repo in my
account uses page objects; this one deliberately does not, so the two can be
compared side by side.

## The two ideas, in one paragraph each

**Fluent interface.** Instead of asking a page object for elements and then acting on
them in the test, every action returns something you can immediately act on again.
The chain is the test. `home().formAuthentication().withUsername("tomsmith")...submit()`
reads as the journey, and the return types make the order of the journey the only
order the compiler allows.

**Self-healing locators.** A locator is not one `By`; it is a named list of
strategies that all describe the same control, ordered from most to least precise.
When the first one stops matching, the next one is tried, and the fact that it was
needed is written down instead of being swallowed.

## The folders

```
src/main/java/com/ziad/seleniumdemo/
├── core/
│   ├── Browser.java              all WebDriver calls live here, nothing else
│   ├── Config.java               every value a run can change
│   ├── Credentials.java          a username and password, from the config
│   ├── SelfHealingLocator.java   name + ordered strategies
│   ├── LocatorResolver.java      the try-in-order logic
│   ├── HealingEvent.java         one healing (record)
│   └── HealingReport.java        all healings in the run
└── pages/
    ├── DemoSite.java             entry point; the base URL comes from Config
    ├── HomePage.java             links to the example pages
    ├── FormAuthenticationPage.java
    ├── SecureAreaPage.java
    ├── DynamicLoadingPage.java
    ├── DropdownPage.java
    └── LoginSelectors.java       the login locators, swappable as a set

src/main/resources/framework.properties   every value a run reads (the config seam)

src/test/java/com/ziad/seleniumdemo/
├── BaseTest.java                 browser per test, clean report per test, signIn()
├── FormAuthenticationTest.java
├── SelfHealingTest.java
├── DynamicLoadingTest.java
└── DropdownTest.java
```

`core` knows nothing about the demo site. `pages` knows the site and never calls
WebDriver directly. The tests know only `pages` and the two report classes.


### The chain, method by method

Every call returns the thing you need next. That is the whole design, so it is worth
writing out what each one hands back and why:

| Call | Returns | Why that is the next thing you need |
| --- | --- | --- |
| `Browser.launch()` | `Browser` | a browser with no page loaded yet |
| `DemoSite.open(browser)` | `DemoSite` | the site root is open; the next call chooses where to go |
| `.home()` | `HomePage` | the home page is on screen |
| `.formAuthentication()` | `FormAuthenticationPage` | the login page is on screen, and the only sensible next actions are typing and submitting |
| `.withUsername("tomsmith")` | `FormAuthenticationPage` | still on the login page, so the page hands itself back and the chain continues |
| `.withPassword("...")` | `FormAuthenticationPage` | same page, same reason |
| `.submit()` | `SecureAreaPage` | submitting navigates, so the chain continues on the page that follows |
| `.flashMessage()` | `String` | a value to assert on, so the chain ends here |

The rule behind the table: **a call returns the page you are on after it finishes.**
If the action stays on the same page, it returns `this` and the chain keeps going. If
it navigates, it returns the new page. If it produces a value, it returns the value
and the chain ends.

Two consequences worth knowing:

- You cannot call `withUsername` after `submit()`. `SecureAreaPage` has no such
  method, so the mistake is a compile error rather than a test that fails at run time
  in CI at 2am.
- A test that reads top to bottom is a user journey, and nothing in it is a variable
  that could be in the wrong state.

## What the fluent chain buys over page objects

The same login, both ways.

Page object style (the C# repo):

```java
var loginPage = new LoginPage(driver);
loginPage.EnterUsername("tomsmith");
loginPage.EnterPassword("SuperSecretPassword!");
var secureArea = loginPage.Submit();
```

Fluent style (this repo):

```java
var secureArea = DemoSite.open(browser)
        .home()
        .formAuthentication()
        .withUsername("tomsmith")
        .withPassword("SuperSecretPassword!")
        .submit();
```

What actually changed:

1. **No variable between steps.** In the page-object version the test holds a page
   and mutates it. In the fluent version there is no state to misuse: each call hands
   back the thing the next call needs.
2. **The navigation is in the test.** `home().formAuthentication()` says out loud how
   the user got to the login page. In the page-object version that step is usually a
   `driver.get(url)` hidden in a constructor or a `@BeforeEach`, so the test starts
   halfway through a journey.
3. **The types carry the flow.** `submit()` returns `SecureAreaPage`. There is no way
   to call `withUsername` after submitting, because `SecureAreaPage` has no such
   method. Page objects can do this too, but it is easy to bypass by keeping the page
   variable around; a chain cannot be bypassed.
4. **Less framework.** No base page, no `PageFactory`, no annotations. A page class
   is a constructor and some methods.

What it costs:

- **Debugging.** A five-call chain that fails gives one stack trace with the failing
  call inside it. I keep chains short (one screen change per chain) so the failing
  step is obvious from the method name.
- **Reuse.** A page-object suite can build helper methods that take a page and return
  it. A fluent chain is harder to interrupt. When I need a detour, I end the chain and
  start a new one from the returned page.
- **Discoverability.** `withUsername` is only visible after `formAuthentication()`.
  An IDE helps, but a page-object suite lets you browse a page class for every action
  at once.

My conclusion so far: the fluent style is better for reading tests and worse for
exploring an unfamiliar page. I would use it for a suite that has to be read by other
people, and page objects for a large suite with many shared helpers.

## How a self-healing locator resolves

A locator is declared with its strategies in priority order:

```java
SelfHealingLocator.of("login.username",
        By.id("username"),                 // primary
        By.name("username"),               // fallback 1
        By.cssSelector("input[type='text']"),   // fallback 2
        By.xpath("//label[normalize-space()='Username']/following-sibling::input"));
```

When any test does `browser.type(selectors.username(), "tomsmith")`:

1. `Browser.element(locator)` calls `LocatorResolver.resolve(driver, locator, waitSeconds)`.
2. The resolver splits the wait: `waitSeconds` across 4 strategies, but never less
   than `minPerStrategySeconds` each, so 2.5 seconds per strategy with the defaults.
3. It tries `By.id("username")` in a `WebDriverWait` that ignores
   `NoSuchElementException` and `StaleElementReferenceException`. Those two
   exceptions are the page saying "not ready yet", not "give up".
4. If that times out, it moves to the next strategy. If a later one matches, it
   records a `HealingEvent` naming the locator, the strategy that failed and the one
   that worked.
5. If all of them time out, it throws `NoSuchElementException` listing every strategy
   it tried, so the failure message tells you what the test expected to see.

The report is per test (`HealingReport.reset()` in `@BeforeEach`), and the tests use
it in both directions:

- `SelfHealingTest` asserts that a healing **did** happen, and which strategy did it.
- `FormAuthenticationTest` asserts that **no** healing happened on a normal run.

That second assertion is the important one. Without it, self-healing quietly becomes
a way to never notice that the application changed.


### The self-healing layer, in detail

Four small classes, and it is worth knowing what each one holds.

**`SelfHealingLocator`**: data only. A `name` (used in messages and in the report) and
an ordered `List<By>`. `of(name, primary, fallbacks...)` builds it. `primary()` returns
the first strategy. `withPrimaryReplacedBy(By)` returns a copy with a different first
strategy, which is how the "the front end renamed the id" scenario is produced without
touching the page class.

**`LocatorResolver`**: the algorithm, in four steps:

1. Split the total wait across the strategies:
   `perStrategy = max(total / count, minPerStrategySeconds)`. With four strategies and
   the default 10 second wait, that is 2.5 seconds each, so a completely broken locator
   fails in 10 seconds, not 40. Both numbers are in `framework.properties`.
2. For each strategy, run a `WebDriverWait` that ignores `NoSuchElementException` and
   `StaleElementReferenceException`. Both mean "not ready yet", not "give up". The wait
   returns the element once it is displayed.
3. If the strategy that worked was not the primary, record a `HealingEvent`. If it was
   the primary, record nothing: a locator that works as written is not news.
4. If every strategy times out, throw `NoSuchElementException` with the locator name
   and **every strategy tried, in order**, so the failure message says what the test
   was looking for.

**`HealingEvent`**: a Java record with four fields:
`locatorName`, `usedStrategy` (what worked), `brokenStrategy` (the primary that did not)
and `fallbackIndex` (1 for the first fallback, 2 for the second). Its `toString()` is
the line printed in the console report.

**`HealingReport`**: a static list of those events, with `reset()`, `events()`,
`isHealed(name)` and `summary()`. Static because it describes the run, not a page; reset
per test in `BaseTest` so one test cannot see another's healings.

How the tests use it, in both directions:

```java
// the healing test: it happened, and here is exactly how
assertTrue(HealingReport.isHealed("login.username"));
assertEquals("By.id: user-name", healed.brokenStrategy());
assertTrue(healed.usedStrategy().contains("username"));

// the clean test: it did not happen
assertTrue(HealingReport.events().isEmpty(), HealingReport.summary());
```

The second assertion is what stops self-healing from becoming a way to never notice a
change in the application.

### The demo of it

`LoginSelectors.afterFrontEndChange()` returns the same selectors with the primary
username strategy replaced by `By.id("user-name")`, an id that does not exist on the
page. Nothing else changes. The test then logs in normally: the resolver falls
through to `By.name("username")`, the login works, and the report says:

```
login.username: primary By.id: user-name failed, healed with By.name: username (fallback 1)
```

### What I will not do with it

- Invent fallbacks for a locator that has no honest alternative. A random xpath is
  not a fallback; it is a second fragile locator.
- Let healing replace fixing. A locator that heals on every run is a locator that
  needs updating.
- Heal silently. If a healing is not recorded and asserted somewhere, the layer is
  hiding information.


## One test end to end, from browser to assertion

`FormAuthenticationTest.validCredentialsOpenTheSecureArea`, with nothing skipped:

1. **JUnit starts the test.** `BaseTest.@BeforeEach openBrowser()` runs first.
2. **The healing report is cleared.** `HealingReport.reset()` empties the static list,
   so this test's report contains only this test's healings.
3. **`Browser.launch()` runs.** It reads `Config.headless()` and `Config.browser()`
   (from `framework.properties`, or `-Dheadless` / `-Dbrowser` if those are set), builds
   a `ChromeOptions` with `--headless=new`, `--no-sandbox`, `--disable-dev-shm-usage`,
   `--disable-gpu`, and starts a `ChromeDriver`. Selenium Manager fetches a matching
   driver on the first run. It then sets the implicit wait to **zero** (deliberately: an
   implicit wait would add its duration to every lookup and hide the real timing) and
   the page load timeout to `pageLoadSeconds` (30).
4. **`DemoSite.open(browser)`** navigates to `Config.baseUrl()`, the site named in
   `framework.properties`, and returns a `DemoSite`.
5. **`.home()`** returns a `HomePage`, which holds nothing but the browser.
6. **`.formAuthentication()`** resolves the "Form Authentication" link through the
   self-healing layer (primary `By.linkText`, fallback `a[href='/login']`), clicks it,
   and returns a `FormAuthenticationPage` carrying the standard `LoginSelectors`.
7. **`.withCredentials(Credentials.standard())`** fills both fields from
   `framework.properties`. The browser calls `LocatorResolver.resolve`, which tries
   `By.id("username")` first; it matches, so no healing is recorded.
8. **`.submit()`** clicks the submit button locator and returns a `SecureAreaPage`
   immediately, because the page object model of the world is not used here: the
   *next* call is what waits.
9. **`.flashMessage()`** calls `browser.waitForTextContaining(FLASH, "secure area")`:
   it polls `textOf(FLASH)` until the banner text contains the expected phrase or the
   `waitSeconds` budget runs out, pausing `pollMillis` between polls, and returns the
   text. The banner appears after the redirect, so this is the wait, not a sleep.
10. **The assertions run.** The banner contains `SecureAreaPage.LOGGED_IN_FLASH`, the
    browser is on the secure area (`isCurrentPage()`, which compares the page's own
    `PATH`), and `HealingReport.events()` is empty.
11. **`@AfterEach closeBrowser()`** prints `HealingReport.summary()` to the console and
    quits the browser.

The second test, `wrongPasswordIsRejected`, differs at two points: `submitExpectingError()`
clicks and then waits for a banner containing "invalid", and the assertion checks the
text says the password was invalid. Same machinery, different expectation.


## Where to add things

Four recipes: a new test, a new page, a new locator strategy, a new config value. The
rest of this file explains why the design is what it is.

### A new test

A class in `src/test/java/com/ziad/seleniumdemo/`, extending `BaseTest`:

```java
class CheckboxesTest extends BaseTest {

    @Test
    @DisplayName("A checkbox can be ticked")
    void ticksACheckbox() {
        var page = DemoSite.open(browser)
                .home()
                .dropdown()
                .selectByVisibleText(DropdownPage.OPTION_TWO);

        assertEquals(DropdownPage.OPTION_TWO, page.selectedOption());
    }
}
```

`BaseTest` gives you `browser` (fresh per test), a clean healing report, teardown, and
`signIn()` for the account in `framework.properties`. Nothing to register: Surefire
finds `*Test` classes automatically. Credentials come from `Credentials.standard()`,
never from a literal, and the site's wording comes from the page class
(`DropdownPage.OPTION_TWO`), so a test names the fact and the page owns the string.

### A new page

1. Add the class in `src/main/java/com/ziad/seleniumdemo/pages/` with its route as a
   `PATH` constant and its locators as `SelfHealingLocator` constants, one strategy per
   honest way of finding the control:

```java
public final class CheckboxesPage {

    public static final String PATH = "/checkboxes";

    private static final SelfHealingLocator HEADING = SelfHealingLocator.of(
            "checkboxes.heading",
            By.cssSelector("h3"),
            By.tagName("h3"));

    private final Browser browser;

    CheckboxesPage(Browser browser) { this.browser = browser; }

    public String heading() { return browser.textOf(HEADING); }
}
```

2. Add a method to the page that leads to it, returning the new page, so it joins the
   chain:

```java
public CheckboxesPage checkboxes() {
    browser.click(CHECKBOXES_LINK);
    return new CheckboxesPage(browser);
}
```

3. If the page needs a browser action that `Browser` does not have yet (say
   `isChecked`), add that method to `Browser`: it is the only class allowed to touch
   WebDriver, and the page uses it from there.

### A new locator strategy

Add it as another argument to the locator's `of(...)` call. Order is priority: the
first is the one that should work, the rest are honest alternatives. Do not add a
strategy that is a guess.

A whole new *set* of locators for one page is a `record` like `LoginSelectors`: group
the locators, give the record a `standard()` factory, and add a variant that models a
front-end change. That is what lets a test swap the set in one argument.

### A new config value

The value goes in `src/main/resources/framework.properties`, and a typed accessor goes
on `core/Config`:

```properties
retryCount=0
```

```java
public static int retryCount() { return (int) positiveLong("retryCount"); }
```

Use it through `Config` (`Config.retryCount()`), never by reading `System.getProperty`
or the environment inside a test or a page. It is already overridable for one run:
`-DretryCount=2` through Maven, or the environment variable `RETRY_COUNT`. If CI has to
set it, add `-DretryCount=2` to the `mvn` line in `.github/workflows/ci.yml`; the pom
maps nothing on purpose, so there is no second list of values to keep in step.

## Running it

```bash
mvn test                        # headless, Chrome
mvn test -Dheadless=false       # watch it
mvn test -Dbrowser=firefox
mvn test -Dtest=SelfHealingTest
mvn test -Dheadless=false -Dtest=FormAuthenticationTest#validCredentialsOpenTheSecureArea
mvn test -DbaseUrl=https://the-internet.herokuapp.com   # any key from the config
```

Requirements: JDK 17, Maven, Chrome. Selenium Manager fetches the driver.

Every default behind those flags is in `src/main/resources/framework.properties`, and
`-Dkey=value` (or the environment variable `KEY_VALUE`) overrides it for one run without
editing the file. The precedence is in `Config`: system property, then environment
variable, then the file.


## What CI does, step by step

`.github/workflows/ci.yml`, triggered on every push to `main`, on every pull request
and by hand from the Actions tab:

1. **`actions/checkout@v4`**: the repository at the pushed commit.
2. **`actions/setup-java@v4`**: Temurin JDK 17, with the Maven dependency cache keyed
   on `pom.xml`, so a run that does not change dependencies restores them in seconds.
3. **`mvn -B -ntp verify -Dheadless=true -Dbrowser=chrome`**: compiles, then runs the
   five tests in a headless Chrome that is preinstalled on the runner. `-B` is batch
   mode (no progress bars in the log), `-ntp` drops the download progress noise.
   Selenium Manager downloads the matching driver on the first run.
4. **`actions/upload-artifact@v4`**: `target/surefire-reports/` (the per-test XML and
   the text summary) is uploaded with `if: always()`, so a red run still hands over the
   stack trace. Kept for 14 days.

So a green tick means: the code compiled on a clean machine, and the five tests drove a
real browser against the live site and passed. Not "it builds".

## Things that surprised me

- Chrome 159 is newer than any Selenium release's DevTools bundle, so every run logs
  `Unable to find CDP implementation matching 159`. It is a warning about an optional
  DevTools feature, not a failure; the tests do not use CDP.
- The dynamic loading page is the best argument for explicit waits I have seen: the
  element genuinely does not exist until the load finishes, so any fixed sleep is
  either too short or wasted.
- Splitting the wait per strategy matters. Without it, a locator with four strategies
  and a 10 second wait takes 40 seconds to fail, which makes a broken locator feel
  like a hung test.
