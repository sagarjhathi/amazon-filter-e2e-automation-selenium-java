# CI sharding, reports and GitHub Pages

How the two workflows split tests into parallel jobs, collect the reports and publish them.
The workflow files are the source of truth: `.github/workflows/main-suite.yml` and `.github/workflows/card-checks.yml`.
Times, run counts and results are not kept here (they change); see the workflow files and the published reports.

Report hub: https://sagarjhathi.github.io/amazon-filter-e2e-automation-selenium-java/

---

## 1. Two workflows

| | Main suite | Card checks |
|---|---|---|
| File | `main-suite.yml` | `card-checks.yml` |
| Tests | `AmazonTests` (runner `AllTestsGlobal.xml`, the pom default) | `CardFilterChecks` (runner `CardFilterChecks.xml`) |
| Shards (TestNG groups) | `BatteryProcessorStorage`, `BrandsScreenSizeTypeCamEtc`, `DeliveryPriceOs` | `CardSeller`, `CardBrandsReviewsDelivery`, `CardTopBrandsPayOnDelivery`, `CardRatingPriceDiscountSelfCheck` |
| Jobs | `check` -> `test` (one job per group) -> `publish` | `check` -> `card-checks` (one job per group) -> `report` |
| Publish lock | `pages-publish-main` | `pages-publish-card` |
| Triggers | push and pull request to `master`, manual, nightly cron | same |

Both run on `windows-latest`. `check` compiles and runs the unit suite (no browser) before any shard starts.
Cron times are set in the workflow files (main-suite and card checks are 50 minutes apart since D70, so the two do not hit amazon.in together) and GitHub can start a scheduled run many hours late (see STATUS B-42 in the local notes).
Both workflows have a workflow-level `concurrency` group: a newer push or pull request update cancels the older run of the same ref (a cancelled run publishes no report for its commit); nightly and manual runs are never cancelled by a push.

## 2. How a test joins a shard

Every `@Test` carries a `groups = { ... }` tag. CI runs one group per job with `mvn test -Dgroups=<group>`; the pom has
`<groups>${groups}</groups>` and an empty default, so a plain `mvn test` runs everything in the runner XML.

- A test with no group tag (or a group no workflow lists) runs in no shard. Guards in the unit suite: `CardChecksTest` checks that every card test is in exactly one shard group and in `CardChecks`; `CoverageConsistencyTest` checks the terms of every test in both classes.
- The old per-shard XML files and Maven profiles are gone (removed 2026-12-06). There is one runner XML per suite.
- A new test needs a group tag that matches a shard, an entry in `TestInputs.FILTER_OF_TEST` and its terms in `filterCoverage.json`.

## 3. Test jobs

`fail-fast: false`, so one failing shard does not cancel the others. A failed test fails the Maven step and so
the shard job: the run turns red (D69, owner decision 2026-12-19, as in the TypeScript twin). The steps below use `if: always()`, so the reports are still
uploaded and the publish job (which runs when no shard was skipped or cancelled) still publishes. A skipped test does not turn a run red. Each shard uploads its
`run_<timestamp>/` folder (reports, logs, screenshots together) and its raw Allure results as artifacts named by group.
Shards never touch `gh-pages`.

## 4. Publish job

Runs after all shards, also when a shard failed (`!cancelled()`).

1. Downloads the shard artifacts.
2. Builds one merged Allure report from all shards (Allure CLI takes several result folders). The previous report's history is copied in for trend graphs.
3. Does **not** merge the Extent reports. Each report links to `../logs/...` and `../screenshots/...`, so each shard's folder is copied whole into `extent/<group>/` (or the card equivalent) and the links keep working.
4. Publishes only when the run is a push, nightly or manual run on `master` (not a pull request, not another branch). Other runs build the reports and keep them as downloadable artifacts, and say "Not published" in Discord (main suite).

## 5. How it is deployed to `gh-pages`

`gh-pages` is a branch that holds only published reports, rewritten as one parentless commit per publish. Nobody works on it by hand.

Both workflows publish to the same branch, so each publish is a retried compare-and-swap (up to 6 attempts): fetch the current `gh-pages`,
replace only this workflow's folders, make one fresh commit, push with `--force-with-lease` pinned to the commit it started from.
If the other workflow pushed in between, the push is rejected and the next attempt starts from the new state. The main suite owns
`allure/`, `extent/`, `run-info.txt` and `enabledTests.json`; the card checks own `card-checks/`. Both copy the same landing page
`.github/pages/index.html` to the root, so the last publisher's copy wins: a branch with an old landing page must not publish.

Why one parentless commit: an older deploy added a commit per run and `gh-pages` grew to about 9 GB of history. One commit per publish cannot grow.

## 6. Other notes

- `git config core.longpaths true` is set in the publish job because test names plus the `run_<timestamp>/logs/<test>/` nesting can pass the old 260-character Windows limit.
- Discord messages are sent by both workflows (secret `DISCORD_WEBHOOK`; `card-checks.yml` since D70: start per shard, checks failed, report publish). A few older steps still write `${{ github.* }}` inside `run:` scripts (backlog B-4 and B-21); pass such values through `env:` instead.
- Job logs on GitHub need a login. From a plain clone, the published reports and the public API are what can be read.

## 7. Known limitations

- If a shard fails before it uploads its artifact (build or driver set-up fails, not just a test), the publish job's download of that artifact fails and nothing is published that run.
- Job and step time limits: a killed job uploads nothing. The main suite has no test or surefire timeout (backlog B-1).
