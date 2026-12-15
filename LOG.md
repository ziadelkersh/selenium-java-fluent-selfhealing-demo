# Build log

A dated record of what happened while building this framework, the decisions taken,
and the state of every CI run. Kept because the interesting part of a framework is
usually the choices, not the passing runs.

Environment: JDK 17 (Temurin 17.0.21), Maven 3.9.9, Selenium 4.35, JUnit 5.11,
Chrome 159, Ubuntu 22.04, headless. Site: https://the-internet.herokuapp.com.

## 2026-12-15

### Decisions before writing any code

- **Site: the-internet.herokuapp.com.** Public, stable, no sign-up, and it publishes
  its own test account (`tomsmith` / `SuperSecretPassword!`). It also has a dynamic
  loading page and a dropdown, which give the suite something real to assert on
  without inventing application behaviour.
- **Fluent interface, not page objects.** The C# repo in this account already shows
  page objects. Repeating that design in Java would have taught nothing; the point of
  this repo is the comparison, and NOTES.md writes the comparison down.
- **Self-healing as a layer, not a library.** No dependency. A locator with ordered
  strategies, a resolver that tries them in order, and a report that makes healing
  visible. The alternative (a third-party healing library) would have hidden the
  mechanism I wanted to learn.

### 1. First run: five tests, five passes

**Result.** `mvn test` with Selenium 4.27: 5 tests, 0 failures, 35 seconds total.
The self-healing test produced exactly the expected report line:

```
login.username: primary By.id: user-name failed, healed with By.name: username (fallback 1)
```

**Observation.** No test needed a retry or a fix. The wait-per-strategy design meant
the broken locator cost 2.5 seconds, not 10.

### 2. CDP warning on every browser start

**Symptom.** Every test logged:

```
WARNING: Unable to find CDP implementation matching 159
```

**Cause.** Chrome 159 is newer than the DevTools protocol bundle shipped with any
current Selenium release. The warning comes from Selenium looking for an optional
CDP implementation.

**Action.** Tried Selenium 4.35 instead of 4.27; the warning stayed (same cause, newer
bundle). It is cosmetic: the suite does not use CDP, and all five tests pass. Left it
visible rather than suppressing a warning I might want to see if I ever do use CDP.
Recorded here so it does not look like an unexplained noise.

### 3. Choosing the fallback strategies

**Decision.** Fallbacks are only used when they are a different, honest description of
the same control: the `name` attribute, the input type, or the label that points at the
input. No random xpaths.

**Reason.** A locator with four unrelated guesses will heal onto the wrong element
eventually, and a test that passes against the wrong element is worse than a test that
fails.

### CI runs

| Run | Commit | Result | Notes |
| --- | --- | --- | --- |
| #1 | 35c8119 | green | first run on a clean Ubuntu runner: JDK 17, headless Chrome, 5 tests, 0 failures |

### Things I would do differently

- Decide the healing policy before writing the tests, not after: whether a healing
  fails the run, warns, or is ignored per test. Right now it is asserted per test,
  which is explicit but repetitive; a single annotation would be cleaner.
- Add a screenshot on failure from the start. The C# repo has it, and the first time a
  test fails here without one I will miss it.
