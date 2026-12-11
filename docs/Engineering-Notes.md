# Engineering notes

Background for people who open this project later: known weak spots, repo hygiene and how the config works.
Only facts that stay true are kept here. Counts, run results and open work are not (see the README and the workflow files).
Bug fixes are not listed: the fixed code is in git history. For CI sharding and publishing, see `CI-Sharding-And-Reporting.md`.

---

## 1. Known weak spots

### Filter-value matching can fail correct data
Older tests compare filter text with scraped product text. Observed failure modes:
- **Abbreviations**: Amazon writes "Win" for Windows or "Moto" for Motorola, so a plain text check fails a correct product.
- **Unit mismatch**: a size filter such as "up to 12.9 cm" against a page that only says "4.05 inches" needs a unit conversion.
- **Reseller and typo brands** ("Radmi" for Redmi): real Amazon data, deliberately not aliased (D5). Aliases are for real alternative names only.
- `GenericUtility.containsCheck` (word-split matching) trades false negatives for false positives (a "4 GB" filter would match "64GB"). A proper fix needs word-boundary and unit-aware matching.

The card checks avoid some of this by judging a share of cards per rule (`FITS` / `DOES_NOT_FIT` / `NO_VALUE`, thresholds in `utilities/CardChecks.java`). `FilterMatcher`, `BrandMatcher` and `CardChecks` touch no browser and are unit-tested.

### A green run is not proof of testing
A skipped test (Amazon did not show the filter) and a shard job that finished green after failed tests both look fine at a glance. Always read passed / failed / skipped and the skip reasons.

### Amazon pages change
Locators, the delivery-date options, the price block and the filter groups differ by search term, time of day and account. A failure is not automatically a bug in the filter, and a pass is not automatically a good filter: check the log and screenshot.

### A test without a `groups` tag runs in no CI shard
See `CI-Sharding-And-Reporting.md` section 2 for the guards.

---

## 2. Repo hygiene (public repo)

- `LICENSE` (MIT) and a README disclaimer: educational use, unofficial, low volume, not for building datasets (Amazon restricts automated access).
- A secrets scan of tracked files and of all filenames ever committed found nothing (one-time). Secrets stay out of git: `.env`, `.env.*`, `*.pem`, `*.key` are ignored, and the Discord webhook is the Actions secret `DISCORD_WEBHOOK`.
- `gh-pages` once grew to about 9 GB because each publish added a commit. It is now one parentless commit per publish.
- Old screenshot and log commits from the first weeks are still in `master` history (removing them would need `git filter-repo`; not wanted so far).
- `docs/` (except this file and `CI-Sharding-And-Reporting.md`), `.claude/`, `run_*/`, `target/`, `collected/`, `logs/`, `screenshots/` and `test-output/` are git-ignored. A tracked file stays tracked after it is added to `.gitignore`.

---

## 3. Config system, quick reference

- `ConfigManager.get(key)` resolves, first non-blank wins: system property (`-Dkey=value`) -> environment variable (upper case, `.` replaced by `_`) -> `UtilData.properties`.
- `-DUtilData.file=<path>` points `ConfigManager` at another properties file.
- `DriverManager` picks the browser from `-Dbrowser=<x>`, else the `browser` key, default Chrome. Firefox and Edge can use a Selenium Grid through `firefox.gridHubUrl` / `edge.gridHubUrl` (keys are in `UtilData.properties`).
- Retry counts live in the file as `retries.SafeActions.<action>`; `SafeActions` reads them with a built-in default when a key is missing. Required lookups throw `ElementNotFoundException`; optional ones (`...IfPresent`) return nothing without refreshing the page.
- `enabledTests.json` switches a filter off (no runs, not a skip). A missing entry means on.
- Search terms come from `filterCoverage.json` through `TestInputs.FILTER_OF_TEST`.
