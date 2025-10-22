# 🛍️ Disbursement Processing App 🛒
[![](https://img.shields.io/badge/Java%20Version-21-blue)](/pom.xml)
[![](https://img.shields.io/badge/Kotlin%20Version-2.0.0-blue)](/pom.xml)

## How to...

Run tests❓

```sh
make tests
```

Setup environment❓

```sh
make env
```

- API documentation is available at http://localhost:8080/swagger-ui/index.html

Teardown environment❓

```sh
make teardown
```

---

## Report

| Year | Number of disbursements | Amount disbursed to merchants | Amount of order fees | Number of monthly fees charged | Amount of monthly fees charged |
|------|-------------------------|-------------------------------|----------------------|--------------------------------|--------------------------------|
| 2022 | 1,547                   | 37,513,720.63                 | 338,976.08           | 31                             | 574.16                         |
| 2023 | 10,363                  | 187,980,199.15                | 1,703,962.05         | 154                            | 2,863.56                       |

---

## Technical choices, trade-offs, and assumptions

### Low-level architecture

<img src="./assets/low-level-architecture.png" alt="Low-level architecture diagram" width="800"/>

- Considering the context, the project is modeled with a focus on **domain entities**:
    - No strict DDD or hexagonal architecture has been used, but a **vertically sliced clean architecture** that splits
      the use cases available for every domain entity and the actual interaction with the DB.
    - No framework or libraries are used at the domain level, just vanilla Kotlin. Use cases are focused on modeling
      reusable behavior.

- The **transaction management** of use cases has been delegated to the infrastructure component executing the
  corresponding use case:
    - This decision implies mixing slices in flows like calculating disbursements or generating the yearly report. It
      was chosen for simplicity over defining strict transactional boundaries at the use case level.

- The **Value Object** pattern has been used only for monetary amounts:
    - `MonetaryAmount` centralizes validation and parsing of values from order and disbursement amounts. It provides a
      simple API for comparison and calculations, using Java’s `BigInteger` internally.

- For **order commission fees**, `BigDecimal` has been used to handle decimal operations.

- Regarding time attributes, all are handled using Java’s `Instant` class (from its reference docs: *an instantaneous
  point on the time-line*):
    - For operations requiring mapping into date and time values, `OffsetDateTime` is used to safely convert `Instant`
      values considering UTC.
- The project tests are organized into four levels, from the shortest context to the widest:
    - **Unit tests** (`*Should` suffixed): Test use case slices; domain layer is tested with infrastructure mocked.
    - **Integration tests** (`*IT` suffixed): Test a specific infrastructure component (no mocks).
    - **E2E tests** (`*Feature` suffixed): Test a complete use case triggered via the application API (no mocks).
    - **Journey tests** (`*Journey` suffixed): Test full flows available in the application (no mocks).

### High-level architecture

<img src="./assets/high-level-architecture.png" alt="High-level architecture diagram" width="475"/>

- `CalculateDisbursementsInBulkTask` centralizes **how disbursement processing is implemented**:
    - Asynchronous task that runs every `N` ms on `M` rows from the `orders` table. `N` and `M` are configurable
      properties (can be tuned by profile):
        - `N` → `tasks.calculate-disbursements-in-bulk.fixed-rate`
        - `M` → `tasks.calculate-disbursements-in-bulk.batch-size`
    - All batch processing is handled as a **single transaction**. If it fails, it will be retried in the next iteration
      of the scheduled task.
    - Rows included in the batch are **locked** to avoid redundant work from concurrent tasks.
    - Rows from the `orders` table are **sorted by merchant and creation date** to group orders that may be assigned to
      the same disbursement.

- **Disbursement id** is generated from the application combining merchant id and the calculated payment date:
    - Prevents duplication of merchant disbursements per time slot.
    - Produces a **deterministic UUID**: if the use case is retried, it will always retry the same disbursement (same
      id, same attributes).

- **PostgreSQL as database**:
    - Ensures a consistent relation between entities, which is important for the nature of the task.
    - Using a relational DB (PostgreSQL or MySQL) simplifies a first-iteration project:
        - Provides a restricted environment that meets most requirements for an initial implementation.
        - Has wide reference documentation and community support to help resolve issues.
    - Iterating to a more complex model (distributed caches, physical CQRS, NoSQL) is easier from a simple starting
      point.

### Report generation

- A **single REST endpoint** exists only for this exercise, but it can be extended to include different reporting
  capabilities.
    - The app allows filtering by year and the request can be flagged to be audited. In audit mode, instead of using
      stored disbursement values, amounts are recalculated based on order amounts.
    - Audit mode is intended as a way to double-check disbursement calculations. Currently, it takes longer to respond
      and could be optimized in future iterations.

### **Assumptions**

- The existing orders snapshot didn’t include times on creation date, so it was assumed that every order was created at
  0:00 UTC.
    - For new orders, the creation date and time is taken from the UTC clock. Requests processed too close to the
      disbursement payment execution time (8:00 UTC) could be risky, potentially causing harder failure tracking or
      missed disbursement assignments.
    - To address this, a **1-hour margin** from the actual limit is defined. Orders beyond that margin are considered
      for the next disbursement. This margin has both business and technical implications, and the final value should be
      confirmed with stakeholders.
- Merchant monthly minimum fee is validated starting from the merchant `live_on` date.

### Future improvements

- **Horizontal scalability**
    - The current implementation relies on **continuous polling of the orders table using pessimistic locks**, so any
      new instance of the app would skip rows already locked.
    - Currently, disbursements are updated continuously when new orders match. Since these operations already run in
      separate transactions, the disbursement assignment could instead be modeled as an **event-driven action**
      triggered by order creation.
    - Before introducing a message broker, alternative approaches could be considered, such as changing how orders are
      read and locked from the database to distribute work across app instances. This could be similar to using a
      message broker, so the final choice should be evaluated based on the actual context.

- **Error handling**
    - Given the asynchronous nature of the work, error scenarios should be revisited. Improvements could include
      introducing **metrics for tracking errors** or setting up a **dead-letter channel** if the event-driven approach
      is adopted.
    - For this iteration, any failure while persisting disbursement calculations is simply retried in the next
      scheduled run.

### AI usage and workflow

- All the code has been written with the assistance of JetBrains AI Assistant, which works mostly for autocompletion
  similar to other copilot tools.
    - I always work under a TDD approach, so I write tests leaving out many AI suggestions, focusing on defining
      clear and simple layers.
    - Once that is done, I review AI suggestions (for new test cases, implementation ideas, or naming), which tend to
      improve over time.

- I also used the JetBrains agent mode (*Junie*) to generate a few test cases or iterate existing ones, making them more
  complex.

- For general doubts on syntax specifics or technical references, I balance between ChatGPT and Claude.
