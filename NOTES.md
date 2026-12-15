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
│   ├── SelfHealingLocator.java   name + ordered strategies
│   ├── LocatorResolver.java      the try-in-order logic
│   ├── HealingEvent.java         one healing (record)
│   └── HealingReport.java        all healings in the run
└── pages/
    ├── DemoSite.java             entry point, holds the base URL
    ├── HomePage.java             links to the example pages
    ├── FormAuthenticationPage.java
    ├── SecureAreaPage.java
    ├── DynamicLoadingPage.java
    ├── DropdownPage.java
    └── LoginSelectors.java       the login locators, swappable as a set

src/test/java/com/ziad/seleniumdemo/
├── BaseTest.java                 browser per test, report reset per test
├── FormAuthenticationTest.java
├── SelfHealingTest.java
├── DynamicLoadingTest.java
└── DropdownTest.java
```

`core` knows nothing about the demo site. `pages` knows the site and never calls
WebDriver directly. The tests know only `pages` and the two report classes.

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

1. `Browser.element(locator)` calls `LocatorResolver.resolve(driver, locator, 10s)`.
2. The resolver splits the wait: 10 seconds across 4 strategies, but never less than
   2 seconds each, so 2.5 seconds per strategy here.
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

## One test end to end

`SelfHealingTest.renamedIdIsHealedByFallback`:

1. `BaseTest.openBrowser` resets the healing report and launches Chrome headless.
2. `DemoSite.open(browser)` goes to the site root; `.loginPage(selectors)` goes to
   `/login` with the "renamed id" selector set.
3. `withUsername("tomsmith")` types into the username field, which resolves through
   the fallback and records the healing.
4. `withPassword(...)` types into the password field, which resolves normally.
5. `submit()` clicks the button and returns a `SecureAreaPage`.
6. `flashMessage()` waits for the banner text and returns it; the test asserts it
   contains "You logged into a secure area!".
7. The test then asserts the healing was recorded, that the broken strategy was the
   `user-name` id, that the strategy that worked was the name attribute, and that the
   password locator was not reported.
8. `BaseTest.closeBrowser` prints the healing summary and quits the browser.

## Running it

```bash
mvn test                        # headless, Chrome
mvn test -Dheadless=false       # watch it
mvn test -Dbrowser=firefox
mvn test -Dtest=SelfHealingTest
mvn test -Dheadless=false -Dtest=FormAuthenticationTest#validCredentialsOpenTheSecureArea
```

Requirements: JDK 17, Maven, Chrome. Selenium Manager fetches the driver.

## What CI does

`.github/workflows/ci.yml`, on every push to `main`, every pull request, and
manually:

1. checkout
2. JDK 17 (Temurin) with the Maven dependency cache
3. `mvn -B -ntp verify -Dheadless=true -Dbrowser=chrome`
4. upload `target/surefire-reports/` as an artefact, even on failure

A green tick means the five tests ran against the live site in a headless browser on
a fresh machine.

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
