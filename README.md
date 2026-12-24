# Frontline Tickets: API Tests

An automated API test suite (REST Assured, JUnit 5, Java 21) for the Frontline Tickets API: **claims, events and ticket types**. The claim feature gets the most tests, because the business depends on it. The suite sends real HTTP requests to a running copy of the API and checks the status code, the headers, the body and what was really stored. It runs from Maven, in Docker, and in GitHub Actions on every push, and it publishes an Allure report.

- **API under test:** [spring-web-b-frontline-tickets](https://github.com/MosesArthur799/spring-web-b-frontline-tickets), built in the Spring Web Fundamentals lab. Its code is **not** in this repository and is never changed.
- **Latest report:** <https://mosesarthur799.github.io/frontline-api-tests/>

> **Plan first:** [TESTPLAN.md](TESTPLAN.md) was written and committed before any test code. It holds the scope, the approach, every test case and the contract differences found. This README describes what was built, where to find it and how to run it.

## 1. Deliverables map

| # | Deliverable | Where it is |
|---|---|---|
| 1 | Test plan, written before the tests | [TESTPLAN.md](TESTPLAN.md) |
| 2 | Automated test suite | [`src/test/java`](src/test/java/com/frontline/apitests); sections 3, 4 and 6 |
| 3 | Retry safety test (key guarantee 1) | [`RetrySafetyTest`](src/test/java/com/frontline/apitests/tests/claims/RetrySafetyTest.java), TC-CLM-002 |
| 4 | Sold-out conflict test (key guarantee 2) | [`ConflictTest`](src/test/java/com/frontline/apitests/tests/claims/ConflictTest.java), TC-CLM-004 |
| 5 | Contract checks | [`schemas/`](src/test/resources/schemas), used by [`ResponseSpecs`](src/test/java/com/frontline/apitests/specs/ResponseSpecs.java) |
| 6 | Docker image that runs the suite | [Dockerfile](Dockerfile); section 7 |
| 7 | Pipeline that fails when a test fails | [api-tests.yml](.github/workflows/api-tests.yml); section 8 |
| 8 | Allure report on every run | [Live report](https://mosesarthur799.github.io/frontline-api-tests/), the `allure-report` artifact on each run, and a [sample](sample-report/index.html) to download and open in a browser |
| 9 | Proof that the pipeline goes red | Section 8 |
| 10 | Postman collection for exploring by hand | [`postman/`](postman/frontline-claims.postman_collection.json) |

## 2. What is tested

**The two key guarantees**

1. **A repeated claim never issues a second ticket.** The same `Idempotency-Key` and the same body sent twice give 201, then 200 with the same claim id, and only one claim is stored.
2. **A sold-out ticket type refuses new claims.** With one seat, the first buyer gets 201, the next buyer gets 409, and still only one claim is stored.

**Every endpoint, across GET, POST, PUT and DELETE**

| Method | Path | Who | Tested in |
|---|---|---|---|
| POST | `/api/events/{eventId}/ticket-types/{ticketTypeId}/claims` | Anyone | `CreateClaimTest`, `RetrySafetyTest`, `ConflictTest` |
| GET | `/api/events/{eventId}/ticket-types/{ticketTypeId}/claims` | Staff | `ClaimHistoryTest` |
| GET | `/api/claims/{claimId}` | Anyone (masked) | `GetClaimTest` |
| GET | `/api/claims?buyerEmail=...` | Staff | `BuyerEmailLookupTest` |
| POST | `/api/claims/{claimId}/cancellation` | Staff | `CancelClaimTest` |
| GET, POST | `/api/events` | Anyone | `EventTest` |
| GET, PUT, DELETE | `/api/events/{id}` | Anyone | `EventTest` |
| GET, POST | `/api/events/{eventId}/ticket-types` | Anyone | `TicketTypeTest` |
| GET, PUT, DELETE | `/api/events/{eventId}/ticket-types/{id}` | Anyone | `TicketTypeTest` |

"Staff" means the request has the `X-Staff-Token` header with the token the API was started with.

**Not tested here:** the event and ticket type endpoints. The suite only uses them to create its own test data. PUT and DELETE exist only on those endpoints, so this suite has no PUT or DELETE test (see the scope in [TESTPLAN.md](TESTPLAN.md)).

## 3. Project structure

```
frontline-api-tests/
├── .github/workflows/api-tests.yml       the pipeline
├── postman/                              collection for exploring by hand
├── sample-report/index.html              one Allure report in a single file
├── src/test/java/com/frontline/apitests/
│   ├── base/
│   │   ├── BaseTest.java                 the two callers (public, staff) every test uses
│   │   └── BaseClaimTest.java            claim requests and the stored-claims check
│   ├── config/
│   │   ├── Config.java                   reads the settings (address, staff token, test values)
│   │   └── Endpoints.java                every path and header name, written once
│   ├── models/
│   │   ├── ClaimRequest.java             what a buyer sends
│   │   ├── ClaimResponse.java            what the API sends back
│   │   ├── EventRequest.java / EventResponse.java
│   │   ├── TicketTypeRequest.java / TicketTypeResponse.java
│   │   ├── TicketTarget.java             the event and ticket type one test works on
│   │   └── Invalid...Case.java / BoundaryCase.java        rows of the test data files
│   ├── specs/
│   │   ├── RequestSpecs.java             the public caller and the staff caller
│   │   └── ResponseSpecs.java            the expected shape of each kind of response
│   ├── tests/
│   │   ├── claims/                       CreateClaimTest, RetrySafetyTest ★, ConflictTest ★
│   │   ├── lookup/                       GetClaimTest, ClaimHistoryTest, BuyerEmailLookupTest
│   │   ├── cancel/                       CancelClaimTest
│   │   ├── events/                       EventTest
│   │   └── tickettypes/                  TicketTypeTest
│   └── utils/
│       ├── TestData.java                 new buyers, events, ticket types and keys
│       ├── TestDataReader.java           reads the JSON test data files
│       └── TestSetup.java                creates a fresh event, ticket type or claim
├── src/test/resources/
│   ├── config/dev.properties             local default settings
│   ├── schemas/                          JSON Schemas for claims, events, ticket types and errors
│   ├── testdata/                         buyers, invalid bodies, boundary values
│   ├── allure.properties
│   └── junit-platform.properties         random test order, 30 second limit per test
├── Dockerfile / .dockerignore
├── allurerc.mjs                          report name and output folder
├── pom.xml                               library versions
└── TESTPLAN.md
```

★ = holds a key guarantee.

## 4. How a test works

Every test follows **given / when / then**. For example, the retry safety test (TC-CLM-002):

1. **Given:** `TestSetup` creates a new event and ticket type, `TestData` gives a buyer with a unique email and one new `Idempotency-Key`, and a first claim is made (201).
2. **When:** exactly the same request is sent again, as if the network had retried it.
3. **Then:** the answer is 200 with `Idempotent-Replayed: true`, the same `Location` and the same claim id.
4. **And the state afterwards:** the staff history for that ticket type holds exactly **one** claim.

Step 4 matters most. A status code alone cannot prove that no second ticket was issued.

## 5. Key decisions and why

| Problem | Decision |
|---|---|
| A test that needs another test's data breaks when the order changes | Every test creates its own event and ticket type. Classes and methods run in **random order**, so a hidden dependency shows up as a failure. |
| The suite must work on a fresh copy of the API | No test uses seeded data or a typed-in id. Ids are read from the responses. |
| The address and token differ between a laptop, Docker and the pipeline | `Config` looks for a `-D` property, then an environment variable, then `dev.properties`. The same tests run everywhere without a code change. |
| A status code can look right while the data is wrong | Where it matters, the test also counts the stored claims or reads the claim again. |
| The API will grow (ticket tiers are coming) | Bodies are checked against a JSON Schema and the promised fields, never against a full copy of the response. A new field does not break the suite. |
| Many bad inputs, one rule | Data-driven tests: each row in `testdata/` runs as its own test with its own name in the report. |
| A stuck request could hang the pipeline | Each test has a 30 second limit. |

## 6. Tests

**Results:** 70 tests, 0 failures (2026-12-24). The [live report](https://mosesarthur799.github.io/frontline-api-tests/) shows the latest run.

| Test class | Tests | What it proves |
|---|---|---|
| `CreateClaimTest` | 21 | A valid claim gets 201, `Location` and the copied names and price; a missing key or a key that is not a UUID gets 400; 9 kinds of bad buyer details get 400 naming the field; values on the limits; unknown event, unknown ticket type and a ticket type of another event get 404 |
| `RetrySafetyTest` ★ | 3 | A retry returns the same claim and stores only one; the same key with different details gets 422; a late retry never brings back a cancelled claim |
| `ConflictTest` ★ | 3 | Sold out gets 409 and nothing extra is stored; a started event gets 409; a cancelled seat can be claimed again |
| `GetClaimTest` | 3 | Name, phone and email are masked for the public and shown in full to staff; an unknown claim gets 404 |
| `ClaimHistoryTest` | 4 | Staff see every claim, oldest first; no token or a wrong token gets 401; an unknown ticket type gets 404 |
| `BuyerEmailLookupTest` | 4 | Staff find a buyer's claims; an unused email gives an empty list; a missing email gets 400; no token gets 401 |
| `CancelClaimTest` | 4 | Cancelling sets `CANCELLED` and `cancelledAt`; cancelling twice changes nothing; no token gets 401 and the claim stays active; an unknown claim gets 404 |
| `EventTest` | 13 | Create, read, list, update and delete an event; bad details get 400 naming the field and change nothing; an unknown event gets 404; deleting an event keeps its claims |
| `TicketTypeTest` | 15 | The same for ticket types; a ticket type is only found under its own event; a price change does not change a claim already made |

Test case ids look like `TC-CLM-002`: **T**est **C**ase, **Cl**ai**m**, number. `EVT` means event and `TKT` means ticket type. The same id is in [TESTPLAN.md](TESTPLAN.md), in the code and in the Allure report.

**Contract differences found** while exploring the API are listed in [TESTPLAN.md, section 7](TESTPLAN.md#7-contract-differences-found). They were noted, not fixed, because the API's code is not changed in this lab.

## 7. Requirements and commands

Needs Java 21 and Maven, or only Docker. The API must be running first.

**1. Start the API** from its own project with a staff token. In IntelliJ: Run → Edit Configurations → Environment variables → `STAFF_TOKEN=<your token>` (any value you choose). Check that <http://localhost:8080/swagger-ui.html> opens.

**2. Run the suite with Maven**, giving it the same token (PowerShell):

```
$env:STAFF_TOKEN = "<your token>"
mvn clean test
```

**3. Or run it in Docker**

```
docker build -t frontline-api-tests .
docker run --rm -e API_BASE_URI=http://host.docker.internal:8080 -e STAFF_TOKEN="<your token>" -v "${PWD}/target:/suite/target" frontline-api-tests
```

The API is not inside the image. The `-v` part copies the results into your own `target` folder. If a test fails, the build fails and `docker run` ends with a non-zero exit code.

**4. Open the report on your laptop** (needs Node.js)

```
npx allure@3.34.1 generate target/allure-results
npx allure@3.34.1 open
```

**5. Explore by hand with Postman** (optional). Import [`postman/frontline-claims.postman_collection.json`](postman/frontline-claims.postman_collection.json), open the collection's **Variables** tab, and check these before running the requests in order:

| Variable | Value |
|---|---|
| `baseUrl` | `http://localhost:8080` (already set) |
| `staffToken` | The `STAFF_TOKEN` the API was started with. **You must fill this in** |
| `eventId` | `2`, the "Tech in Kumasi" event on a fresh API (already set) |
| `ticketTypeId` | `3`, its "Conference pass" with 5 seats (already set) |
| `idempotencyKey`, `claimId` | Leave empty: request 1 fills them in |
| `newEventId`, `newTicketTypeId` | Leave empty: requests 9 and 12 fill them in |

**Settings**

| Setting | `-D` property | Environment variable | Local default |
|---|---|---|---|
| API address | `api.baseUri` | `API_BASE_URI` | `http://localhost:8080` |
| Staff token | `staff.token` | `STAFF_TOKEN` | none: you must set it |

No token is kept in this repository. The token given to the tests must match the one the API was started with; without one, the tests stop with a "Missing setting" message. The pipeline makes a new random token for every run, and the `X-Staff-Token` header is hidden in the Allure report.

**Versions:** REST Assured 6.3.0, JUnit 5.13.4, Jackson 2.20.1, Allure Java 3.2.0 (all in `pom.xml`), Allure Report 3.34.1 (in the workflow), base image `maven:3.9.11-eclipse-temurin-21` (in the `Dockerfile`).

## 8. The pipeline

[api-tests.yml](.github/workflows/api-tests.yml) runs on every push and pull request:

1. Checks out this repository and the API repository.
2. Builds the API, starts it with a random staff token made for that run, and waits until it answers.
3. Builds the Docker image and runs the suite against the API. **One failing test turns the run red.**
4. Builds the Allure report and uploads it, even when tests fail.
5. On `main`, publishes the report to GitHub Pages, even when tests fail.

**Proof that it catches a failure**

| Run | Link |
|---|---|
| Red: the retry safety test broken on purpose (1 of the 42 tests at that commit failed) | [run 51604889410](https://github.com/MosesArthur799/frontline-api-tests/actions/runs/51604889410/attempts/1) |
| Green: the same test put back (42 of 42 passed) | [run 51609567372](https://github.com/MosesArthur799/frontline-api-tests/actions/runs/51609567372) |

Commit `0d657a8` broke `RetrySafetyTest` on purpose: it expected two stored claims after a retry instead of one. Commit `3299de8` restored the assertion once the red run was recorded. Neither one is a fix to a real fault.

## 9. Known limits

- **No test sends two claims at the same moment.** The sold-out test sends them one after the other. Many buyers at once is covered by the API project's own `ClaimServiceConcurrencyTest`.
- **Test data stays in the API** until it restarts, because each run creates new events and claims. This does not affect later runs, since every test uses its own.
- **Creating, updating and deleting events and ticket types needs no staff token** in the API. This is written down as a risk in the test plan, section 7, and no test depends on it.
- **Three behaviours were found but have no automated test:** 400 for an id that is not a number, 406 for an `Accept` header without JSON, and 415 for a wrong content type.
- **No performance, load or website tests.** They are outside the scope in the test plan.
