# Casekaro QA Automation

End-to-end test automation for [casekaro.com](https://casekaro.com) built with Java 17, Playwright, Cucumber BDD, TestNG, and AssertJ.

**GitHub:** https://github.com/sattvik-shukla/casekaro-automation

---

## Tech Stack

| Tool | Version | Purpose |
|------|---------|---------|
| Java | 17 | Runtime and language level |
| Maven | 3.9+ | Build and dependency management |
| Playwright | 1.44.0 | Browser automation |
| Cucumber | 7.18.0 | BDD execution |
| TestNG | 7.10.2 | Cucumber runner |
| AssertJ | 3.26.0 | Fluent and soft assertions |
| Allure | 2.30.0 / 2.12.0 | Test reporting |
| SLF4J + Logback | 2.0.13 / 1.5.6 | Structured logging |

---

## Prerequisites

- Java 17
- Maven 3.9+
- Git
- Internet access to reach the live Casekaro website

---

## How To Run

**Clone and run:**

```bash
git clone https://github.com/sattvik-shukla/casekaro-automation.git
cd casekaro-automation
mvn test
```

**Run by tag:**

```bash
mvn test -Dcucumber.filter.tags="@smoke"
mvn test -Dcucumber.filter.tags="@negative"
mvn test -Dcucumber.filter.tags="@cart"
```

**Run headless:**

```bash
mvn test -Dheadless=true
```

**View Allure report:**

```bash
mvn allure:serve
```

**Windows with IntelliJ-bundled Maven (if `mvn` is not on PATH):**

```powershell
& "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition <version>\plugins\maven\lib\maven3\bin\mvn.cmd" test
```

> Use headed mode for live evaluation. Headless execution can trigger Cloudflare more aggressively.

---

## How To Read Results

| Status | Meaning |
|--------|---------|
| PASSED | Live site allowed automation and the scenario completed normally |
| FAILED | A real assertion, locator, or automation-flow issue occurred |
| SKIPPED | Framework detected a Cloudflare verification interstitial — live-site access issue, not a framework defect |

---

## Test Coverage

| Scenario | Tags |
|----------|------|
| Navigate and search Apple brand | `@smoke @search` |
| Autocomplete selects exact model (not Pro Max) | `@smoke @autocomplete` |
| Add all 3 materials (Hard, Soft, Glass) in one flow | `@smoke @cart` |
| Validate 3 items in cart and print details | `@cart @validation` |
| Search Samsung shows no matching results | `@negative` |
| Search OnePlus shows no matching results | `@negative` |
| Search Xiaomi shows no matching results | `@negative` |
| Empty search does not crash | `@negative` |
| Invalid model shows no matching autocomplete suggestions | `@negative` |

---

## Assignment Coverage

| Step | Implementation |
|------|---------------|
| Navigate to casekaro.com | Real navigation via `HomePage`, URL asserted |
| Click Mobile Covers from top nav | Real nav click, not a URL shortcut |
| Search for Apple using search button | Explicit submit + post-submit assertion |
| Negative validation — other brands not visible | Samsung, OnePlus, Xiaomi each asserted absent |
| Search iPhone 16 Pro, click exact autocomplete option | Exact text match + regex negative lookahead on URL to confirm not Pro Max |
| Click Choose Options on first product | First visible product card on collection page |
| Validate 3 material variants available | Hard, Soft, Glass asserted before any cart action |
| Add all 3 materials for same case in one flow | Single continuous scenario, cart count asserted after each add |
| Open cart | Through visible cart UI |
| Validate all 3 items in cart | Material presence + same product asserted via SoftAssertions |
| Print Material, Price, Link to console | Formatted aligned table with full URLs, printed via `ConsoleTablePrinter` |
| Java + Playwright | ✅ |
| No try-catch | ✅ |
| Assertions throughout | ✅ AssertJ used across all page objects and steps |
| Cucumber feature file | ✅ `src/test/resources/features/shopping.feature` |

---

## Project Structure

```
casekaro-automation/
├── pom.xml
├── testng.xml
├── README.md
├── .github/
│   └── workflows/
│       └── test.yml
└── src/test/
    ├── java/com/casekaro/
    │   ├── hooks/         Hooks.java
    │   ├── pages/         CartPage, HomePage, MobileCoversPage, ProductDetailPage
    │   ├── runner/        TestRunner.java
    │   ├── steps/         ShoppingSteps.java
    │   └── utils/         ConfigManager, ConsoleTablePrinter, PlaywrightManager
    └── resources/
        ├── config.properties
        ├── logback.xml
        └── features/
            └── shopping.feature
```

---

## Evidence Locations

| Artifact | Path |
|----------|------|
| Cucumber HTML report | `target/cucumber-reports/report.html` |
| Cucumber JSON report | `target/cucumber-reports/report.json` |
| Allure results | `allure-results/` |
| Failure screenshots | `screenshots/` |
| Recorded videos | `videos/` |
| Execution logs | `logs/test-run.log` |

---

## Design

- **Page Object Model** — locators and UI behaviour are separate from step definitions
- **AssertJ** — used for both hard assertions and soft cart-material validation
- **ThreadLocal Playwright** — parallel-safe browser session management
- **Cloudflare handling** — detected and skipped gracefully with a clear reason attached to the scenario report; never misreported as a framework failure
- **Cart cleanup** — cart cleared before each scenario via Shopify's `/cart/clear` endpoint so sessions don't leak state

> Casekaro is a live external website. If Cloudflare blocks the automated session, affected scenarios show as SKIPPED with a clear reason in the logs and report — this is a live-site access issue, not a framework defect.
