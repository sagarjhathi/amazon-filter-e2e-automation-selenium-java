# Amazon Filter E2E Automation

A fully engineered end to end automation framework designed to validate Amazon product listing filters with precision, reliability, and deep observability. This project demonstrates how a well structured test automation system behaves when it is treated as a software product rather than a simple collection of scripts. Everything from the execution engine to the CI notifications has been built with clarity, scalability, and maintainability in mind.

The framework performs real world validation of Amazon filter flows such as battery capacity, discount ranges, operating system, brand, delivery options, price sliders, display attributes, and more. It searches for a product category, navigates to the listing page, applies filter combinations based on configuration rules, extracts product sets, validates attributes on the product detail pages, and produces a complete visual and textual report. Every step is logged and every important action is captured through screenshots.

The sections below explain how it is built, how to run it, and how results are decided, including where it is still weak.

---


# Table of Contents

Use this index to quickly navigate the README. Click any entry to jump to that section.

- [Technology Stack](#technology-stack)
- [Key Highlights](#key-highlights)
- [Architecture](#architecture)
- [Execution Flow](#execution-flow)
- [CI and Reporting Intelligence](#ci-and-reporting-intelligence)
- [Discord Notifications](#discord-notifications)
- [Folder Structure](#folder-structure)
- [Running Tests](#running-tests)
- [Test Inputs](#test-inputs)
- [Card Filter Checks](#card-filter-checks)
- [Unit Tests](#unit-tests)
- [How Results Are Decided](#how-results-are-decided)
- [Known Limitations](#known-limitations)
- [Engineering Decisions Explained](#engineering-decisions-explained)
- [Extending the Framework](#extending-the-framework)
- [Troubleshooting](#troubleshooting)



# Technology Stack

This framework is built using a rich, modern, and production oriented technology stack. The goal of this section is to clearly showcase every major technology, tool, subsystem, and engineering concept powering the project. This is one of the strongest aspects of the framework, so this version highlights it with the visibility it deserves.

## Programming Language and Ecosystem
- **Java 21** as the core language, providing strong typing, modern syntax, and long term support.
- **Maven** as the build and dependency management system.
- **TestNG annotations and groups** for clean test orchestration.

## Automation and Browser Tooling
- **Selenium 4.40 (W3C-compliant)** for browser automation.
- **WebDriverManager 6.1.0** for automatic driver provisioning, eliminating manual driver downloads.
- **Multi-browser compatibility** built in (Chrome, Firefox, Edge).
- **Customizable browser configurations** including user agents, headless mode, window sizing, GPU control, and sandbox settings.

## Test Execution Engine
- **TestNG 7.10** used for:
  - Parallel test execution (method-level parallelism)
  - Data providers for parameterization
  - Listeners for lifecycle hooks
  - Retry analyzers for flaky test handling

## Data and Input Systems
- **JSON data files (read with Gson)**: `searchTerms.json`, `filterCoverage.json` (the search terms each filter runs for) and `filterHeadings.json` (headings that differ per search term), so a test only runs for products where its filter applies.
- **ConfigManager** for centralized configuration control.

## Stability, Reliability, and Resilience Systems
- **SafeActions (custom-built reliability abstraction)** providing:
  - Wrapped interactions for click, type, scroll, and element lookup.
  - Intelligent retries for stale or temporarily unavailable elements.
  - Centralized waiting logic.
  - Automatic screenshot capture.
  - Standardized exceptions and logs.
- **GenericUtility** for parsing, URL handling, string normalization, and product detail extraction.
- **TestNG retry analyzer** that re-runs a test once after a technical error (assertion failures are not retried).

## Logging and Diagnostics
- **Log4j2** with routing appenders that dynamically create per-run folders.
- **Per-test logs** generated automatically and independent of each other.
- **Timestamped artifact organization** for intuitive debugging.

## Reporting System
- **ExtentReports (Spark HTML)**, one per CI shard, for:
  - Visual dashboards
  - Screenshots embedded per step
  - Linked test logs
  - Sequential and chronological execution views
- **Allure**, merged across all CI shards into a single unified dashboard.

## CI/CD and DevOps Toolchain
- **GitHub Actions** running automated workflows including:
  - Push based runs
  - Pull request validations
  - Scheduled nightly CRON jobs
  - On demand manual dispatches
- **Parallel test sharding** using a matrix build: tests are split into three meaningfully named TestNG groups, each running on its own runner.
- **CI aware configuration toggling** that adjusts execution scale based on the trigger source.
- **Artifact storage** for preserving logs, screenshots, and Allure results.
- **GitHub Pages deployment** of one landing page with two sections (Main suite and Card checks). Each links its merged Allure report (with trend history) and its Extent reports (one per CI group / per search term). Each workflow publishes only its own folders: `allure/`, `extent/` for the Main suite; `card-checks/` for the card checks. Only runs on `master` publish (a push, the nightly run, or a manual run started on `master`). Pull requests and manual runs on other branches publish nothing; their reports stay downloadable under Artifacts on the run page (the merged Allure report, and for the Main suite the per-group Extent reports, which are then not deleted).
- **Downloadable merged Allure report**: each run also uploads it as a single HTML file (artifact `allure-report-merged`, kept 30 days) that opens without a server.

## Team Communication and Alerting
- **Discord Webhooks** integrated into both workflows (`main-suite.yml` and `card-checks.yml`, D70) for:
  - A start alert per shard
  - An alert when the compile or unit-test check fails (so no browser test ran)
  - A completion message with a status mark, the trigger, the commit and a link to the run
  - A link to the report hub on runs that publish (master, not a pull request); any other run gets the line "Not published (not master). Download the reports from the run page, under Artifacts." instead
  - An alert when publishing the reports fails (main suite)
  - Card checks: a start alert per shard, a "Card Checks Report Publish" message at the end (tests result, and whether the reports were published), and an alert when the compile or unit-test check fails

## Code Quality and Maintainability
- **Well-structured object oriented design** with separation of flows, pages, actions, utilities, listeners, and managers.
- **Reusable components** across filters and test flows.
- **Consistent naming conventions**, making navigation predictable.
- **Layered abstraction approach** improving adaptability and reducing coupling.

---

# Key Highlights

## Fully Isolated Per Run Artifacts
Every test run generates its own uniquely timestamped folder. Reports, logs and screenshots live side by side inside this folder, which is what lets the Extent report link to them with simple relative paths. This separation ensures predictable debugging and keeps historical artifacts cleanly organized.

```
run_<timestamp>/
   reports/ExtentReport.html
   logs/<testName>.log
   screenshots/<testName>/<step>.png
```

## Configuration Driven Execution
The framework reads from a central properties file to decide how extensively the tests should run. This allows wide flexibility. For example it can be configured to use only a few filter options for quick feedback during code pushes, or it can be configured to exhaustively test all available filters and all products during nightly regressions.

## Smart CI Decision Making
The CI pipeline identifies whether the run originated from a code push or from the nightly CRON job. Based on this, the framework automatically adjusts configuration values. Push based runs stay fast while nightly runs are thorough. This removes manual toggling and keeps the pipeline efficient.

## Real Time Discord Notifications
Whenever a shard of the main suite or of the card checks starts, a message is sent to Discord with the shard name, the triggering user, the branch, the start time and a link to the run. When the run finishes, a completion message shows the status, the trigger, the commit, the completion time, a link to the run and, on runs that publish (master, not a pull request), a link to the report hub on GitHub Pages; a run that does not publish says "Not published (not master). Download the reports from the run page, under Artifacts." instead. If the check job fails, or the publish step fails, there is a message for that too. The notification steps never fail a job: a missing webhook secret (a pull request from a fork) or an unreachable webhook is ignored. The card checks workflow sends no Discord messages.

## Parallel CI Shards
Tests are tagged with TestNG groups (`BatteryProcessorStorage`, `BrandsScreenSizeTypeCamEtc`, `DeliveryPriceOs`). CI runs one job per group in parallel, so the full suite finishes in roughly the time of its slowest shard instead of the sum of all tests. Group names describe what is being tested, so anyone can also run a single group locally.

## GitHub Pages Hosted Reports
After all shards finish, a separate publish job gathers their output and deploys a report hub to GitHub Pages: one merged Allure report covering every shard, plus each shard's own interactive Extent report with its screenshots and logs. Anyone can open it in a browser and navigate through test steps. Each deploy replaces the previous history with a single commit, so the Pages branch never grows.

---

# Architecture

```text
Test Layer
   AmazonTests and Data Providers
         |
Flow Layer
   SharedFilterFlows and specialized flows for brand, discount, OS, delivery, and pricing
         |
Page Layer
   AmazonLandingPage and ProductListingPage
         |
SafeActions Layer
   Stable interaction layer improving reliability across all flows
         |
Driver and Utility Layer
   DriverManager, GenericUtility
         |
Reporting and Logging Layer
   ExtentReports, Allure and Log4j2 managing artifacts and diagnostics
```

---

# Execution Flow

```text
Trigger (push or CRON)
        |
CI starts one parallel job per test group (3 shards)
        |
   Each shard:
      Read configuration file
      Driver initialization
      Navigate to listing page
      Identify available filters
      Apply filter one by one based on configuration
      Collect updated product list for each filter
      Open product pages and validate attributes
      Capture logs and screenshots for each stage
      Generate Extent Report + Allure results
      Upload both as artifacts
        |
Publish job (runs after all shards, even if some failed)
      Merge all Allure results into one report
      Assemble hub page + 3 Extent reports + merged Allure report
      Deploy to GitHub Pages
        |
Discord webhook publishes notification with links
```

---

# CI and Reporting Intelligence

```text
Push Event
   Uses reduced filter and product count for quick runs

Scheduled CRON Event
   Uses full filter depth and all product validations

Manual CI Dispatch
   Uses developer provided inputs
```

Each run publishes logs, screenshots, one Extent Report per shard, and a single merged Allure report. Everything is deployed to GitHub Pages behind a simple index page for immediate access.

The three shards are defined by TestNG groups on the tests in `AmazonTests.java`:

```text
BatteryProcessorStorage      Storage, Battery, Processor, Discount
BrandsScreenSizeTypeCamEtc   Brands, Display Size, Display Type, Camera
DeliveryPriceOs              Delivery options, Price slider, OS Version
```

Extent reports are kept whole per shard because they link to their logs and screenshots with relative paths. Allure stores attachments by unique ID, so its results from all shards merge safely into one report.

The two suites in numbers (read from `filterCoverage.json`; the published Allure totals of 2026-11-20 are the same):

```text
Suite         Class                Methods   Runs   Runner XML                          Workflow
Main suite    AmazonTests          14        47     AllTestsGlobal.xml (+ -Dgroups)     main-suite.yml (3 groups)
Card checks   CardFilterChecks     10        50     CardFilterChecks.xml (+ -Dgroups)   card-checks.yml (4 groups)
Unit tests    3 classes            -         53     UnitTests.xml                       check job of both workflows
```

The reports are published to GitHub Pages at https://sagarjhathi.github.io/amazon-filter-e2e-automation-selenium-java/ (the `gh-pages` branch, one landing page with a Main suite and a Card checks section). Only a run on `master` that is not a pull request publishes; a pull request or a manual run on another branch builds the same reports and uploads them as artifacts (`allure-report-merged` for the Main suite, `card-checks-site` for the card checks) without touching the site. Both workflows share that one site:

```text
gh-pages
   index.html                 landing page, copied from .github/pages/index.html by BOTH workflows
   allure/  extent/<group>/   Main suite (replaced only by main-suite.yml)
   run-info.txt               "Run #N - commit - time" of the Main suite
   enabledTests.json          copy of data/enabledTests.json used by the Main suite run
   card-checks/               Card checks: allure/, extent/<group>/, run-info.txt, enabledTests.json (replaced only by card-checks.yml)
```

The landing page reads these two `enabledTests.json` copies and lists, under each suite, the tests set to `false` ("Switched off on purpose (not in these reports)"), so a reader of the Pages site can see what was left out. Card tests are told apart by name (ending in "(cards)" or starting with "Card"). Nothing is shown when nothing is switched off or the file is missing.

Each workflow has its own publish lock (`pages-publish-main` and `pages-publish-card`), so they never queue behind or cancel each other. The push to `gh-pages` is retried (up to 6 attempts): each attempt starts from the current `gh-pages`, replaces only that workflow's folders and pushes one fresh commit with `--force-with-lease`; if the other workflow pushed first, the push is rejected and retried from the new state, so neither suite's report is lost. Because both copy the same landing page, the last one to publish decides which `index.html` is live: keep `.github/pages/index.html` identical on every branch that publishes. Pull requests build the reports (downloadable) and publish nothing.

---

# Discord Notifications

```text
Start (one per shard, main suite)
   Shard (TestNG group) name
   Triggered by
   Branch
   Start time
   Link to the run

Checks failed (only if the compile or unit tests fail)
   Branch, triggered by, commit, time
   Note that no browser test was run
   Link to the run

Completion
   Status mark and test result of the shards
   Branch, triggered by, commit, completion time
   Link to the run
   Link to the report hub (only on runs that publish, i.e. master and not a pull request, and when no step failed);
   other runs: "Not published (not master). Download the reports from the run page, under Artifacts."

Publish failed (only if a publish step fails)
   Branch, time, link to the run

Card checks (card-checks.yml): the same start and checks-failed messages, and one "Card Checks Report Publish" message from the report job
(tests result, whether the reports were published, commit, time, link). A cancelled run sends the start messages only.
```

The completion message shows the result of the test jobs: a shard with a failed test makes it read "failure" (a red run, D69). A skipped test does not; always open the report for the real passed, failed and skipped counts (see Known Limitations). The workflow files only reference the webhook secret `DISCORD_WEBHOOK` by name.

---

# Folder Structure

Below is a broad and expanded folder visualization that clearly illustrates how each layer of the framework connects. This diagram is intentionally detailed so the reader can grasp the complete structure in one view.

```text
project-root/
│
├── eclipse-workspace/Intro/            (Maven module)
│   ├── pom.xml
│   │
│   └── src/
│       ├── main/java/amazonfilterapplicatione2e/
│       │   ├── base/              BaseTest, BasePage
│       │   ├── captcha/           CaptchaHandler
│       │   ├── configManager/     ConfigManager
│       │   ├── driverManager/     DriverManager
│       │   ├── fileReader/        TestInputs
│       │   ├── flows/             SharedFilterFlows, BrandFilterFlows,
│       │   │                      PriceSliderFlows, DeliveryFilterFlows,
│       │   │                      OperatingSystemFilterFlows
│       │   ├── logger/            LoggerUtility
│       │   ├── pages/             AmazonLandingPage, ProductListingPage
│       │   ├── pathManager/       PathManager (per-run folder layout)
│       │   ├── reporting/         ReportManager, TestListenerUpdated, Attachers
│       │   ├── safeActions/       SafeActions
│       │   ├── SeleniumGrid/      GlobalGridUtility
│       │   └── utilities/         GenericUtility,
│       │                          ScreenshotUtilUpdated, ImageCompressor
│       │
│       ├── main/resources/
│       │   ├── configs/           UtilData.properties
│       │   ├── data/              searchTerms.json, filterCoverage.json, filterHeadings.json, enabledTests.json
│       │   └── log4j2.xml
│       │
│       └── test/
│           ├── java/tests/            AmazonTests (tests tagged with groups), CardFilterChecks (card checks)
│           ├── java/unit/             unit tests (no browser)
│           ├── java/retry/            RetryFailedTest, RetryListener
│           ├── testDataProvider/      TestDataProvider (TestRuns)
│           └── runners/               AllTestsGlobal.xml (default suite), CardFilterChecks.xml,
│                                      UnitTests.xml
│
├── .github/workflows/
│     main-suite.yml (matrix-sharded tests, publish job, Discord, Pages)
│     card-checks.yml (card checks in 4 shards, merged report, Pages)
│
├── LICENSE
└── README.md
```

Each test run also creates a `run_<timestamp>/` folder at execution time (see Key Highlights); it is generated output and not committed.

This structure emphasizes how every file and module participates in the broader framework. Each folder contains logically grouped responsibilities, making the entire system easy to navigate and easy to extend.

---

# Running Tests

## Quick Smoke Run
Useful during development when fast feedback is preferred.

```bash
mvn clean test -DrunForAllFilterOptions=false -DoverideFilteOptionsCount=2
```

## Full Regression Run
Executes all filter combinations and validates all products.

```bash
mvn clean test -DrunForAllFilterOptions=true -DrunForAllProductsUnderListing=true
```

## Run One Test Group (Shard)
Runs only the tests tagged with a given TestNG group, exactly as a CI shard does. Omit `-Dgroups` to run everything.

```bash
mvn clean test -Dgroups=DeliveryPriceOs
```

Available groups: `BatteryProcessorStorage`, `BrandsScreenSizeTypeCamEtc`, `DeliveryPriceOs`. Every new test should carry a `groups` tag, otherwise CI shards will skip it.

Note: the smoke-run flags are read by most filter flows; the Operating System flow reads its CI variants (`runForAllFilterOptionsCI`, `overideFilteOptionsCountDefault`) from the properties file.

---

# Test Inputs

Search terms are listed per **filter** in `src/main/resources/data/filterCoverage.json`, one line per filter:

```json
"Storage Capacity": ["Mobile", "Laptop", "Tablet"]
```

- `searchTerms.json` lists the search terms that exist.
- `filterHeadings.json` holds only the headings that differ from the filter's own name (Amazon calls the same filter "HDD Size" on laptops and "Storage Capacity" on phones).
- `TestInputs.FILTER_OF_TEST` maps each test method to its filter. The `TestRuns` data provider (older tests) and the `SearchTerms` data provider (card checks) read the terms for the test method TestNG passes in.

This keeps a filter from running on a category where Amazon does not show it, which used to end in a silent pass. To run a filter for one more product, add its search term to that filter's line. A test with no filter or no terms fails with a clear message. The unit test `CoverageConsistencyTest` checks that the files and the tests agree.

## Switching tests on and off

`src/main/resources/data/enabledTests.json` has one line per filter (the same names as `filterCoverage.json`), each `true` or `false`:

```json
"Battery": false
```

A filter set to `false` is not run for any search term: TestNG creates no run for it, so the report shows no entry for that test. Shards, groups, reports and publishing are untouched; a shard whose tests are all switched off just has nothing to run. This is not a skip: a skipped test means "checked nothing" in this project, and switching a test off is a choice. A filter missing from the file counts as ON, so a typo cannot silently disable a test, and `CoverageConsistencyTest` fails when a key in the file matches no filter used by a test. The lookup is in `TestInputs.termsFor`. Switch it back to `true` to run the test again; the 47 + 50 run counts above are with everything on.

**Currently switched off (2026-11-24), from the Allure history of the last 20 main-suite runs (2026-11-07 to 2026-11-24):** these tests could not assert the data the way the filter promises, so they either checked nothing or failed for a known data reason. That left 24 main-suite runs (of 47) plus the 50 card runs; on 2026-12-06 Storage Capacity and Processor Speed were switched off too (see the next list), which leaves 18 main-suite runs.

```text
Battery                            skipped in 20 of 20 runs (not in the left navigation, or no Battery row)
Mobile Phone Primary Camera Res.   skipped in 20 of 20 runs (not in the left navigation, or no row)
Discount (older strict test)       failed in 15 to 20 of 20 runs: cards print less than the level; the card Discount check covers it
Brands (older strict test)         failed in 13 to 20 of 20 runs: titles without the brand (reseller or typo names); the card Brands check covers it
Operating System Version           failed in 9 to 20 of 20 runs: the version text is not in the product details we read
Display Size                       Laptop failed in 20 of 20 runs ("35 to 39 cm" vs "15.6 inches"); Tablet and Mobile were mixed
Storage Capacity                   switched off 2026-12-06 (owner): no reliable way to check the value on the product pages
Processor Speed                    switched off 2026-12-06 (owner): many products have no Processor Speed row, so most runs only skipped
```

Turn one back on when its reason is fixed (a matcher change, or a coverage change for Display Size).

The Pages landing page lists the switched-off tests under each suite (see the Pages layout below); the Extent and Allure reports do not.

---

# Card Filter Checks

`tests/CardFilterChecks.java` checks the filters whose result the page states exactly (numbers, labels, product IDs) against the product cards or product pages. There are 10 kinds of check, each run for the 5 search terms in `filterCoverage.json` (50 runs). What was read is saved to `collected/` before any check. A filter the search does not show is skipped with the reason.

Each item is judged `fits`, `does not fit` or `no value` (a card that does not print the fact is listed, not judged, except for the price checks, where it fails and the message says what is missing), and the share of judged items that fit must reach the check's share (a setting, see below). If nothing can be judged the check fails.

An option counts as applied when its filter group shows its own "Clear" link, and as cleared when that link is gone. Clear is clicked first; if that fails and the group still shows Clear, the selected option is clicked again (not for Price); if that fails too, the results page is reloaded.

```text
Check                                   Judged on        Rule (every judged item must fit; the share is a setting)
Brands                                  cards            brand or a known alias is a whole word of the title
Customer Reviews                        cards            card rating is at least the option's stars
Eligible for Free Delivery              cards            card prints a "FREE delivery" line
Discount                                cards            the discount printed on the card, "(NN% off)", is the option's level or more; coupon and bank-offer text is ignored
Price range                             cards            every card price inside the applied range; a card with no price fails
Card self-check                         cards            (M.R.P. - price) / M.R.P. rounds to the printed percent; a card missing one of them is listed, not judged
Card rating vs product page             product pages    within 0.1
Pay On Delivery                         product pages    the page shows the label
Top Brands                              product pages    the page shows the label
Seller                                  product pages    every product page read must show the seller (buy box or another offer); a page that could not be read, or whose offers list was cut short, is not judged
```

How strict each check is lives in `UtilData.properties` (`cardChecks.threshold.<check>`, `cardChecks.noValueIsFailure.<check>`, `cardChecks.nothingJudged`, `cardChecks.discount.bufferPoints`), not in the code. Every share is 1.0 (every judged card must fit) unless the file says otherwise; a check where nothing could be judged fails.

```bash
mvn test "-Dsurefire.suiteXmlFiles=src/test/runners/CardFilterChecks.xml"
mvn test "-Dsurefire.suiteXmlFiles=src/test/runners/CardFilterChecks.xml" "-DcardChecks.shard=2"
mvn test "-Dsurefire.suiteXmlFiles=src/test/runners/CardFilterChecks.xml" "-DcardChecks.terms=Headphones"
```

CI (`card-checks.yml`) runs it in four shards, `-DcardChecks.shard=1` to `4`, shared by run time (`ShardPlanner` and `data/shardEstimates.json`: the longest test-and-term runs go first, each into the shard with the least total, so Seller is spread over all four). Regroup when a shard is more than 25 percent over the mean. Every card shard opens every card on the listing (Seller, rating, badges), which raises the chance of Amazon 503 pages, so use it sparingly: `-DsellerProductsPerOption=3` (or `badgeProducts`, `ratingProducts`) caps a local run. It runs on pushes and pull requests to master, by hand, and every night at 19:57 UTC (1:27 AM IST), the same time as the main suite's nightly run. Push, manual and nightly runs publish its section on the Pages site; pull requests build the reports but publish nothing. The nightly run checks the same number of filter options as a push run. Like the main suite, it retries a test once after a technical error (not after a failed assertion).

---

# Unit Tests

Tests with no browser and no Amazon (`FilterMatcherTest`, `CoverageConsistencyTest`, `CardChecksTest`; 53 tests). Both workflows run them, after a compile, in a `check` job before any browser starts. The project has no lint or style tool.

```bash
mvn test "-Dsurefire.suiteXmlFiles=src/test/runners/UnitTests.xml"
```

---

# How Results Are Decided

A result should mean something, so the tests follow these rules:

- **Skipped**: the filter (or the option) is not shown for that search term. The skip message names the filter and the search term.
- **Failed, nothing validated**: the filter exists but no products could be checked.
- **Not counted as a mismatch**: a product whose page details could not be captured. It is logged as a warning, not reported as "filter not found".
- **Delivery filters**: the option must show as selected after the click, and each option accepts only its own text (Today, Tomorrow, In 2 Days, Free Delivery). A listed card with no delivery text fails the test on purpose.
- **Soft assertions** are used inside product loops so one run reports every mismatch; hard assertions are used for preconditions.

---

# Known Limitations

- Product checks are text based. Correct data can still fail, for example "iPhone" vs "Apple", "Alienware" vs "Dell", mAh values vs a range such as "3,000 to 3,999 mAh", and Discount percentages that never appear in product text.
- Results depend on live Amazon data, so a filter option, a brand order or a price can differ from one day to the next.
- Delivery Day options (Today, Tomorrow, In 2 Days) are often not shown, so those tests skip.
- A green workflow can still hide a lot. A failed test now fails its shard job and turns the run red (D69), and the reports still upload and publish because the steps below use `if: always()`; but skipped tests do not turn a run red. For example the published Main suite run of 2026-11-20 had 47 tests: 15 passed, 18 failed and 14 were skipped (for instance Battery Capacity is not shown for four of the five search terms), so only 33 checked something. Read the passed, failed and skipped counts and the skip reasons in the Allure report, not the workflow status or the Discord message.
- The Discord completion message shows the result of the test jobs, so it can say "success" when tests failed (see above).
- Some failures come from Amazon data, not from the filters: reseller or misspelled brand names ("ist computers", "Radmi"), and a printed discount that differs from the one the filter used. Aliases for typos are deliberately not added.
- The tests are meant for occasional demonstration runs, not continuous execution against the live site.

---

# Engineering Decisions Explained

This section highlights the reasoning behind the key architectural and technical decisions made in the project. These explanations give readers, teams, and reviewers insight into how the framework was intentionally shaped to be reliable, scalable, and easy to maintain.

## SafeActions Abstraction
Direct Selenium calls are prone to flakiness, inconsistent behavior, and complex error handling. SafeActions centralizes all interactions with the browser so the framework behaves consistently across pages and flows. It introduces controlled retry logic, timeout management, standardized screenshot capture, and structured logging. This dramatically improves reliability and reduces duplicated logic across tests.

## TestNG Over JUnit
TestNG was selected due to its stronger support for parallel execution, data driven testing, custom listeners, retry analyzers, dependency hierarchies, and flexible suite configurations. These capabilities are essential for a UI automation framework that needs to scale efficiently and report results in a structured manner.

## ExtentReports and Allure Together
Each tool covers a different need. ExtentReports (Spark HTML) gives an instant, self contained dashboard per shard with screenshots and logs embedded, but it links to those files with relative paths, so each shard's report has to stay intact as a unit. Allure stores attachments by unique ID, which makes it safe to merge results from every shard into one combined dashboard. The published site offers both: the merged Allure report for the whole-run picture, and the Extent reports for per-shard debugging.

## Sharding by Meaningful TestNG Groups
Tests are split across CI jobs using TestNG groups rather than hand-maintained method lists in XML files. Group names describe the features they cover, so anyone can tell what a shard contains and run it locally with `-Dgroups=`. Shards are kept roughly balanced in runtime, but meaningful names were chosen over perfectly numbered, time-optimized buckets.

## Log4j2 Routing
Log4j2 was chosen for its performance, flexibility, and routing appenders that allow logs to be automatically directed into per run folders. This enables excellent traceability and prevents log mixing between different runs. Each test receives its own log file, which is then linked directly inside the Extent report.

## CI Mode Switching (Push vs CRON)
Automated tests for pull requests and code pushes need fast feedback. Full regressions are better suited for scheduled executions. The CI mode switching mechanism allows the framework to detect the trigger source and adapt execution depth accordingly. This balances speed, thoroughness, and resource usage without requiring any manual intervention.

## GitHub Pages for Report Hosting
Hosting test reports publicly accessible through GitHub Pages allows team members to view results with a single click from Discord or CI logs. It removes the need to download artifacts and improves visibility. GitHub Pages is stable, fast, and integrates naturally with GitHub Actions. Each deploy is pushed as a single fresh commit, so old report history never accumulates and the branch stays small.

## Discord Notifications
Email notifications are slower and often ignored. Discord provides real time notifications directly where teams communicate. The webhook integration allows the CI to send clear, actionable messages that include a link to the run and, on runs that publish, a link to the hosted report hub. This increases collaboration and makes the testing system feel alive and responsive.

---

# Extending the Framework
- Add new filters by updating flow classes and page layers
- Add new UI checks by extending GenericUtility and PDP validation methods
- Add new supported browsers by modifying DriverManager
- Add new tests by tagging them with an existing TestNG group (or a new, meaningfully named one, then add it to the matrix in `main-suite.yml`)

---

# Troubleshooting
- Captcha can appear during Amazon navigation. Retrying the test usually resolves it
- If certain report links do not open, confirm that GitHub Pages deployed all screenshots and logs
- If a test never appears in CI results, check that it has a `groups` tag matching one of the matrix shards in `main-suite.yml`
- On Windows, very long screenshot file names can exceed the path limit during git operations; run `git config core.longpaths true`
- SafeActions already mitigates stale element exceptions. Increase wait durations only when necessary

---

# Disclaimer

This project is for learning and portfolio purposes only. It is not affiliated with, endorsed by, or sponsored by Amazon in any way. Amazon's Terms of Service restrict automated access to its site; this framework is intended for occasional, low-volume demonstration runs, not for scraping or continuous/high-frequency execution against the live site.

---

# License

This project is licensed under the [MIT License](LICENSE).

---



