# CLAUDE.md: read this first in every session

Stable facts and rules only. Anything that changes (test counts, run results, versions of the machine, branches, dates) lives in `docs/STATUS.md` with a source and a date, so this file does not go stale. If this file and the code disagree, the code wins; if a note and git disagree, **git wins**.

## 0. Start of session

1. Read this file.
2. Read `docs/HANDOFF.md` (where we stopped), then `docs/STATUS.md` (counts, backlog, known issues), then the titles of `docs/LESSONS.md`. Read `docs/DECISIONS.md` before changing how something works. `docs/README.md` says what to skip.
3. `docs/` and `.claude/` are git-ignored on purpose (owner decision): they exist on the owner's machine, not in a fresh clone. If `docs/HANDOFF.md` is missing, say so and ask the owner. Do not invent history.
4. Run `git status -sb` and `git log --oneline -5`. Compare with HANDOFF. Where they differ, git wins and HANDOFF gets corrected.

## 1. Project purpose

End-to-end tests for the product-list filters on Amazon India (amazon.in), written with Selenium, TestNG and Maven (Java). A test searches for a term, applies filter options in the left navigation, reads the result cards or opens products, and compares what the page shows with what the filter promised. Runs are against the live site, locally or on GitHub Actions, with reports on GitHub Pages.

- **Owner / use:** GitHub user `sagarjhathi`; a portfolio and learning project. **Educational only**: low-volume demo runs, not a product, not for commercial use, not for building datasets, no continuous scraping. Unofficial, not affiliated with Amazon (README "Disclaimer").
- **Goal:** results that mean something. A filter Amazon does not show is a **skip with a reason**; a filter that is shown but could not be checked is a **fail**; a green run is never proof of testing without the skipped count.
- **Sister project:** the same work in TypeScript (Playwright) at `C:\Sagar\amazon-e2e-filter-automation`. Separate repo and stack; never edited from here (rule 12).
- **Repo:** `sagarjhathi/amazon-filter-e2e-automation-selenium-java` (the local folder keeps the old name). Reports: https://sagarjhathi.github.io/amazon-filter-e2e-automation-selenium-java/

## 2. Tech stack

| Part | Version / note | Source |
|---|---|---|
| Java | `maven.compiler.release` 21 | `pom.xml` |
| Maven | compiler plugin 3.13.0, surefire 3.0.0-M5 (`<groups>${groups}</groups>`; the three per-group profiles were removed 2026-12-06, CI uses `-Dgroups`) | `pom.xml` |
| TestNG | 7.10.2 | `pom.xml` |
| Selenium | 4.40.0 (`selenium-java`, `selenium-devtools-v144`) | `pom.xml` |
| WebDriverManager | 6.1.0 | `pom.xml` |
| Reporting | ExtentReports 5.1.2; Allure `allure-testng` 2.29.0 (`target/allure-results`) | `pom.xml` |
| Logging | Log4j2 2.20.0, one log file per test | `pom.xml` |
| Data and helpers | Gson 2.10.1, thumbnailator 0.4.21 | `pom.xml` |
| Browser | Chrome by default; Firefox and Edge configured; optional Selenium Grid | `UtilData.properties` |
| CI | GitHub Actions on `windows-latest` (card `report` job on `ubuntu-latest`); Pages from `gh-pages` | `.github/workflows/` |
| Alerts | Discord webhook, secret `DISCORD_WEBHOOK`, both workflows (D70) | `main-suite.yml`, `card-checks.yml` |

Machine versions (JDK, Maven) and test counts are in STATUS.md, not here.

## 3. Folder map

Real project root: `eclipse-workspace/Intro/` (Maven module). Because `<sourceDirectory>` is `src`, Java packages are `main.java.amazonfilterapplicatione2e.*` and `test.java.*`. Odd but intentional; renaming is a postponed backlog item.

```
.github/workflows/    main-suite.yml (older tests), card-checks.yml (card checks)
.github/pages/index.html   landing page, copied by BOTH workflows (see do-not list)
eclipse-workspace/Intro/
  pom.xml
  src/main/java/amazonfilterapplicatione2e/
    base/ pages/ flows/ safeActions/ captcha/ utilities/ driverManager/
    configManager/ fileReader/ reporting/ pathManager/ logger/ SeleniumGrid/
  src/main/resources/
    configs/UtilData.properties          all run settings
    data/  searchTerms.json, filterCoverage.json, filterHeadings.json,
           enabledTests.json (false = no runs, not a skip; missing = on)
  src/test/java/  tests/ (AmazonTests, CardFilterChecks)  unit/  retry/  testDataProvider/
  src/test/runners/   TestNG suite XMLs (AllTestsGlobal is the pom default)
README.md, LICENSE, CLAUDE.md   tracked at the repo root
```

Tracked in `docs/`: only `CI-Sharding-And-Reporting.md` and `Engineering-Notes.md`. Git-ignored: the rest of `docs/`, `.claude/`, `CLAUDE.local.md`, `run_*/`, `target/`, `collected/`, `logs/`, `screenshots/`, `test-output/`, Eclipse files, and secrets (`.env`, `.env.*`, `*.pem`, `*.key`).

## 4. Commands

Run from `eclipse-workspace/Intro/`. Anything that opens amazon.in is a **live run**: ask first (rule 2).

| Purpose | Command |
|---|---|
| Compile (CI `check`) | `mvn -q test-compile` |
| Unit tests, no browser (CI `check`) | `mvn -q test "-Dsurefire.suiteXmlFiles=src/test/runners/UnitTests.xml"` (drop `-q` to see `Tests run:` counts) |
| Main suite by group (live) | `mvn clean test -Dgroups=DeliveryPriceOs` (others: `BatteryProcessorStorage`, `BrandsScreenSizeTypeCamEtc`) |
| Card checks (live) | `mvn test "-Dsurefire.suiteXmlFiles=src/test/runners/CardFilterChecks.xml"` |
| One card shard (live) | same, plus `"-DcardChecks.shard=2"` (shards 1 to 4, shared by run time: `ShardPlanner`, `data/shardEstimates.json`) |
| One card search term (live) | same, plus `"-DcardChecks.terms=Headphones"` |
| Smoke size (live) | `mvn clean test -DrunForAllFilterOptions=false -DoverideFilteOptionsCount=2` |
| Lint / format | none exists |

`-Dtest=...` is UNVERIFIED (the pom pins `suiteXmlFiles`). Reports: Extent `run_<timestamp>/reports/ExtentReport.html` (with `logs/`, `screenshots/` beside it); Allure raw results `target/allure-results`.

**Settings.** Any key in `UtilData.properties` can be set with `-Dkey=value` or an env var in upper case with `.` replaced by `_` (`chrome.headless` -> `CHROME_HEADLESS`). Order: system property, env var, file. `-DUtilData.file=<path>` swaps the file. Keys that matter most: `groups`, `surefire.suiteXmlFiles`, `runForAllFilterOptions` / `overideFilteOptionsCount`, `runForAllProductsUnderListing`, `cardChecks.terms`, `browser`, `chrome.headless`, `pageDelayMs`, `collectDir`. Defaults and the rest: read `UtilData.properties`. `IS_CRON` (env var, `true` only on the nightly schedule) switches on the full-depth settings.

## 5. Conventions

**Layers.** Tests -> flows -> pages -> SafeActions -> driver/utilities -> reporting/logging; a layer calls only the layer below. Tests decide what to open, read and compare, and assert; they never call the WebDriver (no `driver.`, `findElement`, `By.`). Flows run multi-step procedures and return plain results. Pages hold locators (`By` fields ending in `By`) and single-page actions. `FilterMatcher`, `BrandMatcher` and `CardChecks` touch no browser, so they stay unit-testable.

**Naming.** Older tests: `verifying<Filter>FilterFunctionality`. Card tests: `<thing>FilterCheckedOn<Cards|TheProductPages>`. A new test needs: a `groups` tag matching a CI shard (else CI skips it), an entry in `TestInputs.FILTER_OF_TEST`, its terms in `filterCoverage.json` (enforced by `CoverageConsistencyTest`). To switch a test off, set its filter to `false` in `enabledTests.json`; never use a skip for that.

**Code style.** Simple, clear code with short plain-language comments. Replaced code is deleted, not kept as a `// OLD:` comment (rule changed 2026-12-06, D42): git history and `docs/cleanup/removed-comments.txt` keep it, and a short comment says WHY the current code is the way it is. Every class has a header comment saying what it is for and where it fits in the flow. No formatter: match the file you edit. New code logs through `LoggerUtility.getLogger(...)`, not `System.out`.

**Test patterns.**
- A filter or option Amazon does not show: `throw new SkipException(reason)`, never a bare `return` (TestNG counts it as a pass). Flows must not swallow `SkipException`.
- A filter shown but nothing validated is a fail. Products with no captured details are not mismatches. Soft asserts inside loops, hard asserts for preconditions.
- Card checks judge each item `FITS`, `DOES_NOT_FIT` or `NO_VALUE` (`NO_VALUE` is listed, not judged) and need a share of fits per check. The rules live in `utilities/CardChecks.java`; every share and the no-value policy are settings (`cardChecks.*` in `UtilData.properties`, default strict, D50); read them there.
- `RetryListener` retries once on a non-assertion error only.
- Waits are explicit (the `wait` field in BasePage, SafeActions; the unused WaitUtility was removed 2026-12-06); `Thread.sleep` only through `BasePage.pause`.
- Brand aliases are for real alternative names (iPhone for Apple), never for Amazon typos or reseller names (DECISIONS D5).

**Git.** `master` is the default branch. `gh-pages` holds published reports only (rewritten as one parentless commit per publish): never work on it. The branch `arch-improvement` is retired: never use it.

**CI.** Two workflows, each with its own publish lock and a retried compare-and-swap push to `gh-pages` (DECISIONS D32). A failed test fails the shard job, so the run turns red (D69, as in the TypeScript twin); the steps below still run (`if: always()`), so reports upload and publish. Triggers, cron times and job order: read the workflow files.

## 6. Rules for agents

1. **Never guess.** Search the code, run it, or ask. A command, path, number or version must come from something read or run in this session.
2. **Cheap checks first, real numbers.** Run `mvn -q test-compile` and the unit suite before claiming something works, and report real passed / failed / skipped counts. Anything that touches amazon.in: ask first, and run **one** search term and **one** group only.
3. **Focused changes only.** No dependency, config, `pom.xml`, runner, CI or workflow edits as a side effect of another task. No reformatting, no drive-by refactors.
4. **Ask before** deleting, changing configs or workflows, publishing, force-pushing, or anything hard to reverse. Approval for one thing does not extend to the next.
5. **The owner makes every commit and push.** The agent never runs `git commit` or `git push` (settings deny them). Show `git status` or the diff and say what is ready.
6. **Never add `Co-Authored-By` or "generated by Claude" lines** anywhere: commits, code, docs, PR text.
7. **Do not name a cause you did not see.** Say UNVERIFIED or "likely", and say what you could not read (GitHub job logs need a login; `gh` is not installed).
8. **Deferred work** goes in the STATUS backlog as `B-n | date | item | status`, in the same turn. IDs are never reused.
9. **Checkpoint as you go.** Record findings, decisions and deferred work in `docs/` in the same turn they happen, not at the end.
10. **No secrets** (tokens, webhook URLs) in any file or log. Never read `.env` or key files. The Discord secret is `DISCORD_WEBHOOK`.
11. **A skip is not a pass, and a green CI run is not proof of testing.** Always give passed / failed / skipped counts and the skip reasons (skill `assess-ci-run`).
12. **The TypeScript sibling is never edited from here.** Write a prompt for its own session in TypeScript terms (skill `port-to-ts-prompt`).
13. **End of session:** use the skill `handoff` (wrap-up mode): update HANDOFF and STATUS, add decisions and lessons, say what is ready to commit.
14. **Keep the README true.** When test counts, workflows, triggers, the Pages layout or the URL change, update the README in the same session.

## 7. Do-not list

- **Never build or tune anything to evade Amazon's bot detection.** The code clicks "Continue shopping", reloads a 503 page once, and otherwise skips with "Blocked by Amazon" (`BlockerHandler`). No stealth settings, user-agent or fingerprint changes, proxies, challenge solving or human-like input tricks. The `--disable-blink-features=AutomationControlled` argument was removed from `DriverManager` on 2026-12-11 (B-23): do not add it back. The unread fixed `userAgent` key was removed from `UtilData.properties` (cleanup, 2026-12-06).
- **Never run two Maven builds at once.** They share `target/` and the `run_*` folders.
- **Do not run tests in a loop, in big parallel batches, or to collect data.** One search term and one group at a time, only when the owner approves.
- **Never use a bare `return` for a missing filter;** throw `SkipException`.
- **Do not use `${{ github.* }}` inside a workflow `run:` script;** pass it through `env:`. Some older Discord steps still do this (backlog); do not copy it.
- **Do not leave "TEMPORARY" branch triggers or temp files** in a workflow or on `master`.
- **Do not publish to `gh-pages` by hand,** and do not let a branch with an old `.github/pages/index.html` publish: both workflows copy that one file and the last publisher wins.
- **Do not add aliases for Amazon typos or reseller brand names** (D5).
- **Do not make the card Discount threshold depend on the option level** (`CardChecks.DISCOUNT`, D9).
- **Do not decide a filter was applied by comparing the card list before and after a click.** The filter group's own "Clear" link is the signal (D28).
- **Do not rely on `.gitignore` to untrack a file:** a tracked file stays tracked (L11).
- **Do not rename packages, or edit `pom.xml`, runners or workflows** as a side effect (rule 3).
- **Do not use the branch `arch-improvement`,** and do not run `git push --force`, `git reset --hard` or delete branches without being asked.

## 8. Glossary

| Term | Meaning |
|---|---|
| Main suite / older tests | `AmazonTests`: apply a filter, open products, compare details; workflow `main-suite.yml` |
| Card checks | `CardFilterChecks`: filters judged on result cards or product pages; workflow `card-checks.yml` |
| Card | one product tile on the results page (`Card`) |
| Option | one value of a filter ("4 Stars & Up", "Samsung") |
| Shard / group | one parallel CI job = one TestNG **group** tag (not a numbered slice) |
| Runner | a TestNG suite XML in `src/test/runners/` (AllTestsGlobal, CardFilterChecks, UnitTests) |
| Data provider | `TestRuns` (older tests) and `SearchTerms` (card checks); terms come from `filterCoverage.json` via `TestInputs.FILTER_OF_TEST` |
| Verdict / threshold | `FITS` / `DOES_NOT_FIT` / `NO_VALUE` per item; share of judged items that must fit (`CardChecks`) |
| Blocker | captcha, "Continue shopping" or 503 page (`BlockerHandler`, `CaptchaHandler`) |
| Run folder | `run_<timestamp>/` with `reports/`, `logs/`, `screenshots/` |
| Collected | JSON saved to `collected/` before a card check judges, so a failed check keeps its data |
| IS_CRON | env var, `true` only on the nightly schedule |
| Landing page | `.github/pages/index.html`, the root `index.html` on `gh-pages` |
| Report hub | the Pages site root |

## 9. Pointers

- `docs/` (local): `README.md` (read order), `HANDOFF.md`, `STATUS.md`, `HISTORY.md`, `LESSONS.md`, `DECISIONS.md`. Tracked: `CI-Sharding-And-Reporting.md`, `Engineering-Notes.md` (may be stale: check against the code).
- Skills (`.claude/skills/`): `session-start`, `handoff`, `assess-ci-run`, `merge-readiness`, `port-to-ts-prompt`. Subagents: `code-reviewer`, `test-runner` (both read-only).
- Settings: `.claude/settings.json` (allow safe commands, ask for live runs and risky ones, deny commit, push and reading secrets; a SessionStart hook prints `docs/HANDOFF.md`).
- External: Selenium https://www.selenium.dev/documentation/ , TestNG https://testng.org/ , Surefire https://maven.apache.org/surefire/maven-surefire-plugin/ , GitHub Actions https://docs.github.com/actions , Allure TestNG https://allurereport.org/docs/testng/
