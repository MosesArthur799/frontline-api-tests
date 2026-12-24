# Frontline Tickets: Claim API tests

Automated API tests for the **claim feature** of the Frontline Tickets API, added in the Spring Web Fundamentals lab:
[spring-web-b-frontline-tickets](https://github.com/MosesArthur799/spring-web-b-frontline-tickets).

The API's code is **not** in this repository and is never changed. The tests only send HTTP requests to a
running copy of it and check the answers.

The test plan, scope and every test case are in [TESTPLAN.md](TESTPLAN.md).

## What the suite proves

| # | Guarantee | Test |
|---|---|---|
| 1 | A repeated claim (same `Idempotency-Key`, same body) never issues a second ticket | `RetrySafetyTest` › TC-CLM-002 |
| 2 | A claim that clashes with what exists (sold out) is refused with 409 | `ConflictTest` › TC-CLM-004 |

Each of these checks the **state afterwards** (the staff history must hold exactly one claim), not only the
status code. That's why they would fail if the rule broke.

## Tools (versions pinned in `pom.xml` / `Dockerfile`)

Java 21 · Maven · REST Assured 6.3.0 · JUnit 5.13.4 · Jackson · Allure Java 3.2.0 (`allure-jupiter`,
`allure-rest-assured`) · Allure Report 3 CLI · Docker · GitHub Actions · Postman (companion only).

## Project structure

```
src/test/java/com/frontline/apitests/
├── config/     Config (reads settings), Endpoints (every path and header name, written once)
├── base/       BaseTest (specs, log on failure, "how many claims" check)
├── specs/      RequestSpecs (public caller, staff), ResponseSpecs (claim, list, error shape)
├── models/     ClaimRequest, ClaimResponse (POJOs), test-data rows
├── utils/      TestData (unique keys + emails, masking rules), TestDataReader, TestSetup
└── tests/
    ├── claims/   CreateClaimTest, RetrySafetyTest, ConflictTest
    ├── lookup/   GetClaimTest, ClaimHistoryTest, BuyerEmailLookupTest
    └── cancel/   CancelClaimTest
src/test/resources/
├── config/dev.properties      base URL, staff token, test-event settings
├── testdata/                  buyers, invalid claims, boundary values (data-driven tests)
├── schemas/                   JSON Schemas for a claim and for an error
├── allure.properties
└── junit-platform.properties  random test order, 30 s timeout per test
```

## No hard coding

| Value | Comes from |
|---|---|
| API address | `config/dev.properties`, overridden by `-Dapi.baseUri=` or `API_BASE_URI` |
| Staff token | `config/dev.properties`, overridden by `-Dstaff.token=` or `STAFF_TOKEN` |
| Paths and header names | `Endpoints.java` |
| Event and ticket type | created fresh by each test (`TestSetup`), their ids read from the responses |
| Idempotency-Key | a new UUID for every request |
| Buyer details | `testdata/buyers.json`, with a unique email per test |
| Claim ids | read from the response (`extract()`) |

## Independent tests

Every test creates its **own** event and ticket type (through the inherited endpoints, used only for setup;
they are not under test), so no test depends on seeded data or on another test. JUnit runs classes and
methods in a **random order** (`junit-platform.properties`). The suite works on a fresh API it has never
seen.

## Run it on your laptop

1. Start the API with a staff token that matches `config/dev.properties`:
   in IntelliJ, Run › Edit Configurations › Environment variables: `STAFF_TOKEN=local-staff-token`, then run it.
   Check that `http://localhost:8080/swagger-ui.html` opens.
2. In this project's folder:
   ```
   mvn clean test
   ```
3. See the report (needs Node.js and the Allure 3 CLI: `npm install -g allure`):
   ```
   allure generate target/allure-results
   allure open
   ```

## Run it in Docker

```
docker build -t frontline-api-tests .
docker run --rm -e API_BASE_URI=http://host.docker.internal:8080 -e STAFF_TOKEN=local-staff-token -v "${PWD}/target:/suite/target" frontline-api-tests
```
A failing test makes `docker run` exit with a non-zero code. The results land in your own `target/allure-results`.

## The pipeline (`.github/workflows/api-tests.yml`)

On every push and pull request:

1. Checks out this repo and the API repo (read only), sets up Java 21.
2. Builds and starts the API in the background with `STAFF_TOKEN=ci-staff-token`, then waits until it answers.
3. Builds the Docker image and runs the suite against the API. **Any failing test turns the run red.**
4. Always (even after a failure) generates the Allure report and uploads it as the `allure-report` artifact.
5. On pushes to `main`, publishes the report to GitHub Pages.

One-time setup for Pages: repository **Settings › Pages › Source: GitHub Actions**.

- Latest report: `https://mosesarthur799.github.io/frontline-api-tests/`
- **Proof that the pipeline gates (a red run):** _add the link to the run where a test was broken on purpose_
- Green run after the fix: _add the link_

## Postman

`postman/frontline-claims.postman_collection.json` is a companion for exploring the claim endpoints by hand,
with simple tests on each request. Import it, set the collection variables and run it. The REST Assured suite is
the real test.

## Contract differences found

See TESTPLAN.md, section 7. These were noted, not fixed (the API's code is not ours to change here).
