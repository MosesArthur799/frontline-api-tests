# Frontline Tickets: API Test Plan

Version 1.2 · Last updated: 24 Dec 2026 · Owner: Moses Arthur

## 1. Introduction

The Frontline Tickets API lets a buyer claim a ticket for an event. The website
uses it for every sale. This plan covers **every endpoint** of the API: claims, events
and ticket types. The claim feature was added in the Spring Web Fundamentals lab and
gets the most tests, because the business depends on it:
[spring-web-b-frontline-tickets](https://github.com/MosesArthur799/spring-web-b-frontline-tickets).

Contract: the API's OpenAPI description at `/v3/api-docs`
(readable at `/swagger-ui/index.html`).

Why we test: a retried request once issued two tickets for one purchase, and
nothing checks the API automatically. This suite proves two guarantees on every push:

1. **A repeated claim never issues a second ticket** (retry safety).
2. **A sold-out ticket type refuses new claims** (conflict, 409).

## 2. Scope & objectives

**In scope:** all 15 endpoints, across GET, POST, PUT and DELETE:

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/events/{eventId}/ticket-types/{ticketTypeId}/claims` | Claim one ticket |
| GET | `/api/events/{eventId}/ticket-types/{ticketTypeId}/claims` | Claim history (staff only) |
| GET | `/api/claims/{claimId}` | One claim (details masked unless staff) |
| GET | `/api/claims?buyerEmail=` | Claims by buyer email (staff only) |
| POST | `/api/claims/{claimId}/cancellation` | Cancel a claim (staff only) |
| GET, POST | `/api/events` | List the events, create one |
| GET, PUT, DELETE | `/api/events/{id}` | Read, update or delete one event |
| GET, POST | `/api/events/{eventId}/ticket-types` | List the ticket types of an event, create one |
| GET, PUT, DELETE | `/api/events/{eventId}/ticket-types/{id}` | Read, update or delete one ticket type |

For each: status codes, the headers that matter (`Location`, `Idempotent-Replayed`,
`Content-Type`) and the response body against the OpenAPI contract.

**Out of scope:**
- The website UI, load and performance testing.
- Ticket tiers (standard/VIP), which are not built yet.

**Done when:**
- every in-scope endpoint has happy-path and error tests
- the retry-safety test and the sold-out test pass and are shown to fail when the rule is broken
- the suite runs green in GitHub Actions on every push and goes red on any failure
- an Allure report is published for every run

## 3. Test approach

**Types of test** (at least one of each per guarantee):
- **Positive:** valid input, the happy path (claim → 201).
- **Negative:** input or state that must be refused (bad phone → 400, sold out → 409,
  no staff token → 401, unknown id → 404).
- **Edge:** values and situations at the limits (phone with exactly 9 and 15 digits,
  a retry after the claim was cancelled, the last seat).

**Boundary values:** phone 8 / 9 / 15 / 16 digits; buyer name 100 / 101 characters;
ticket type capacity 1 (for sold out).

**What every test checks:**
1. **Status code**
2. **Headers that matter:** `Location` on 201, `Idempotent-Replayed` on a replay,
   `Content-Type` is JSON
3. **Body:** the shape against a JSON Schema built from the OpenAPI, plus the values
   that prove the right thing happened
4. **State afterwards** where it matters: for retry and sold out, the claim history
   is counted, because a status code alone cannot prove no duplicate was made

**Contract, not snapshot:** tests check the fields the contract promises. They never
compare the whole body, so a new field (ticket tiers) does not break them.

**Independent tests:** each test creates its own event (start date in the future),
its own ticket type and a new Idempotency-Key, with a unique buyer email. Tests never
rely on seeded data or on another test, so they run in any order and on a fresh server.

**Tools:**
- **REST Assured + JUnit 5:** the automated suite that runs in the pipeline.
- **Postman:** used to explore and sanity-check the endpoints by hand.

## 4. Test cases

★ = the two key guarantees. The last column says what has to go wrong in the API for the test to fail.

| ID | Endpoint | Scenario | Type | Expected | Fails if… |
|---|---|---|---|---|---|
| TC-CLM-001 | POST claim | Valid claim | Positive | 201, `Location` ends with `/api/claims/{id}`, status ACTIVE, event/ticket name and price copied, body matches schema | the claim is not saved, or the Location or fields are wrong |
| **TC-CLM-002 ★** | POST claim | **Same key + same body sent twice (retry)** | Edge | 1st: 201. 2nd: **200**, `Idempotent-Replayed: true`, **same id**. History count = **1** | **the API issues a second ticket for the same purchase** |
| TC-CLM-003 | POST claim | Same key, different buyer details | Negative | 422, error shape. History count = 1 | the API accepts a used key for a new purchase |
| **TC-CLM-004 ★** | POST claim | **Capacity 1: claim, then a second buyer claims** | Negative | 1st: 201. 2nd: **409**, error shape. History count = **1** | **the API sells more tickets than the capacity** |
| TC-CLM-005 | POST claim | Event already started | Negative | 409 | the API allows claims after the event starts |
| TC-CLM-006 | POST claim | No Idempotency-Key | Negative | 400. History count = 0 | the API accepts a claim without a key |
| TC-CLM-007 | POST claim | Phone 8 or 16 digits, bad email, blank name, name 101 characters | Negative | 400, the failing field named in `fields` | the API accepts bad buyer details |
| TC-CLM-008 | POST claim | Phone 9 and 15 digits, name 100 characters | Edge | 201 | the API refuses valid details at the limits |
| TC-CLM-009 | POST claim | Unknown event | Negative | 404 | the API claims on an event that doesn't exist |
| TC-CLM-010 | GET claim by id | No staff token | Positive | 200, name, phone and email **masked** (`Ama M.`, `********4567`, `a***@example.com`) | the API shows buyer details to the public |
| TC-CLM-011 | GET claim by id | Unknown id | Negative | 404, error shape | the API returns the wrong status for a missing claim |
| TC-CLM-012 | GET history | With staff token | Positive | 200, list of the claims, oldest first | the API loses claims or returns them in the wrong order |
| TC-CLM-013 | GET history | No token | Negative | 401, error shape | the API shows the history to anyone |
| TC-CLM-014 | GET history | Unknown ticket type (staff token) | Negative | 404, error shape | the API returns a history for something that doesn't exist |
| TC-CLM-015 | GET by email | Buyer's email, with staff token | Positive | 200, list contains the buyer's claims | the API returns the wrong claims |
| TC-CLM-016 | GET by email | Email nobody used, with staff token | Positive | 200, empty list `[]` | the API errors instead of returning an empty list |
| TC-CLM-017 | GET by email | No `buyerEmail` (staff token) | Negative | 400, error shape | the API accepts a lookup with no email |
| TC-CLM-018 | GET by email | No token | Negative | 401, error shape | the API lets anyone look up a buyer |
| TC-CLM-019 | POST cancel | Cancel with staff token | Positive | 200, status CANCELLED, `cancelledAt` set | the cancel is not saved |
| TC-CLM-020 | POST cancel | Cancel the same claim again | Edge | 200, `cancelledAt` unchanged | cancelling twice changes the claim |
| TC-CLM-021 | POST cancel | No token | Negative | 401, error shape | anyone can cancel a claim |
| TC-CLM-022 | POST cancel | Unknown id (staff token) | Negative | 404, error shape | the API cancels something that doesn't exist |
| TC-CLM-023 | POST cancel + claim | Capacity 1: claim, cancel, new claim | Edge | New claim 201 | a cancelled seat is never freed |
| TC-CLM-024 | POST claim + cancel | Retry the original claim after it was cancelled | Edge | 200 replay, still CANCELLED. History count = 1 | a late retry brings back a cancelled ticket |
| TC-CLM-025 | GET claim by id | With staff token | Positive | 200, name, phone and email in full | staff cannot see who the buyer is |
| TC-CLM-026 | GET history | Wrong staff token | Negative | 401, error shape | the API accepts any token |
| TC-CLM-027 | POST claim | Idempotency-Key is not a UUID | Negative | 400. History count = 0 | the API accepts a badly formed key |
| TC-CLM-028 | POST claim | Unknown ticket type | Negative | 404 | the API claims on a ticket type that doesn't exist |
| TC-CLM-029 | POST claim | Ticket type of another event | Negative | 404. History count = 0 | the API sells a ticket under the wrong event |
| TC-EVT-001 | POST event | Valid event | Positive | 201, `Location` ends with `/api/events/{id}`, reading it back gives the same details | the event is not saved, or the Location is wrong |
| TC-EVT-002 | POST event | Blank name, no venue, no start time | Negative | 400, the failing field named in `fields` | the API accepts an incomplete event |
| TC-EVT-003 | GET events | List after creating an event | Positive | 200, the list contains the new event | the list loses events |
| TC-EVT-004 | GET event by id | Existing event | Positive | 200, the details that were sent | the API returns the wrong event |
| TC-EVT-005 | GET event by id | Unknown id | Negative | 404, error shape | the API returns the wrong status for a missing event |
| TC-EVT-006 | PUT event | New valid details | Positive | 200, reading it back gives the new details | the update is not saved |
| TC-EVT-007 | PUT event | Blank name | Negative | 400, `name` in `fields`, the event is unchanged | a refused update still changes the event |
| TC-EVT-008 | PUT event | Unknown id | Negative | 404, error shape | the API updates or creates something that did not exist |
| TC-EVT-009 | DELETE event | Existing event | Positive | 204, then reading it gives 404 | the event is still there after the delete |
| TC-EVT-010 | DELETE event | Unknown id | Negative | 404, error shape | the API reports success for something that did not exist |
| TC-EVT-011 | DELETE event | Event that already has a claim | Edge | 204, and the claim can still be read with its event name | deleting an event destroys buyers' claims |
| TC-TKT-001 | POST ticket type | Valid ticket type | Positive | 201, `Location` ends with the new id, reading it back gives the same details | the ticket type is not saved, or the Location is wrong |
| TC-TKT-002 | POST ticket type | Blank name, price below 0, capacity 0 | Negative | 400, the failing field named in `fields` | the API accepts a ticket type that cannot be sold |
| TC-TKT-003 | POST ticket type | Unknown event | Negative | 404, error shape | a ticket type is created without an event |
| TC-TKT-004 | GET ticket types | Two events, one ticket type each | Positive | 200, only this event's ticket type | the list mixes events |
| TC-TKT-005 | GET ticket type by id | Existing ticket type | Positive | 200, the details that were sent | the API returns the wrong ticket type |
| TC-TKT-006 | GET ticket type by id | Unknown id | Negative | 404, error shape | the API returns the wrong status for a missing ticket type |
| TC-TKT-007 | GET ticket type by id | Ticket type of another event | Negative | 404, error shape | a ticket type shows under the wrong event |
| TC-TKT-008 | PUT ticket type | New valid details | Positive | 200, reading it back gives the new details | the update is not saved |
| TC-TKT-009 | PUT ticket type | Capacity 0 | Negative | 400, `capacity` in `fields`, the ticket type is unchanged | a refused update still changes the ticket type |
| TC-TKT-010 | PUT ticket type | Unknown id | Negative | 404, error shape | the API updates or creates something that did not exist |
| TC-TKT-011 | DELETE ticket type | Existing ticket type | Positive | 204, then reading it gives 404 | the ticket type is still there after the delete |
| TC-TKT-012 | DELETE ticket type | Unknown id | Negative | 404, error shape | the API reports success for something that did not exist |
| TC-TKT-013 | PUT ticket type | Price changed after a claim | Edge | The claim keeps its old name and price | a price change rewrites what a buyer already paid |

## 5. Environment & tools

**API under test:** the Frontline Tickets API from the Spring Web Fundamentals lab,
unchanged: [spring-web-b-frontline-tickets](https://github.com/MosesArthur799/spring-web-b-frontline-tickets).
- Locally: started from its own project at `http://localhost:8080`, with `STAFF_TOKEN` set.
- In the pipeline: GitHub Actions checks it out, builds it and starts it before the tests.

**Configuration (no hard coding):** the suite reads the address and the staff token from
settings:
- `api.baseUri` (local default `http://localhost:8080`)
- `staff.token` (no default: set `STAFF_TOKEN` to the value the API was started with)

**Test data:** created by each test through the API: a new event (starting in 30 days,
or in the past for TC-CLM-005), a new ticket type, a unique buyer email and a new
Idempotency-Key (UUID). No seeded data is used.

| Tool | Used for | Version |
|---|---|---|
| Java | Language of the suite | 21 |
| Maven | Build and run the tests | 3.9+ |
| REST Assured + JUnit 5 | The automated tests | Pinned in `pom.xml` |
| JSON Schema Validator | Check response bodies against the contract | Pinned in `pom.xml` |
| Allure Report | Readable test report | Allure 3, pinned in `pom.xml` |
| Docker | Run the suite the same way everywhere | Image tag pinned in `Dockerfile` |
| GitHub Actions | Run the suite on every push | `ubuntu-latest` |
| Postman | Explore and sanity-check by hand | Desktop app |

## 6. Deliverables

| Deliverable | Where |
|---|---|
| This test plan | `TESTPLAN.md` (committed before the first test) |
| Automated test suite | `src/test/java/...` |
| JSON Schemas | `src/test/resources/schemas/` |
| Postman collection | `postman/` |
| Dockerfile | `Dockerfile` |
| Pipeline | `.github/workflows/api-tests.yml` |
| Allure report | Each pipeline run (artifact), GitHub Pages, and a sample in `sample-report/` |
| Proof the pipeline fails on a failing test | Link to a red run in `README.md` |
| How to run everything | `README.md` |

## 7. Contract differences found

Found while reading the OpenAPI description and exploring the API. The tests follow what
the API actually does, and each difference is noted here.

| # | The contract says | The API does |
|---|---|---|
| 1 | `cancelledAt` is a date-time | It is `null` on an active claim |
| 2 | The claim response lists no required fields | All fields are always sent; our schema marks the promised ones as required |
| 3 | Not listed | 400 for a non-number id, 406 for a non-JSON `Accept`, 415 for a wrong content type |
| 4 | GET claim by id: "phone and email masked unless staff" | The **name** is masked too (`Ama M.`) |
| 5 | Creating an event or a ticket type answers 200 | It answers 201 with a `Location` header |
| 6 | Deleting an event or a ticket type answers 200 | It answers 204 with no body |
| 7 | The event and ticket type endpoints list no error responses | They answer 400 and 404 in the same error shape as the claim endpoints |
| 8 | Nothing about who may change events and ticket types | **No staff token is needed** to create, update or delete them. Reported here as a risk; no test expects it, so adding a token check later will not break the suite |