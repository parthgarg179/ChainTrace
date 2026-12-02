# ChainTrace

**Verified ownership history for any product, read live from the manufacturer's own records.**

## The idea

When you buy a used phone or car, you usually have to trust the seller about where it came from. Is it really theirs? How many people owned it before? Was it reported stolen, or is there an open recall on it?

The manufacturer often already knows the answer. Brands keep records of who bought each unit, when, through which dealer, and any later transfers. That data just isn't available to the person who needs it.

ChainTrace is a licensed software component that a company (a phone brand, a car maker) embeds in its own website or support section. Its customers sign in with their existing account, type a product's unique ID (IMEI, VIN), and see:

- the full ownership chain: every owner, purchase date, how long they kept it, sales channel and location
- product facts: model, manufacture date, warranty status, region it was sold in
- warnings the company has raised: stolen, accident, open recall campaign
- a downloadable ownership certificate (CSV)

## What makes it different

- **No copy of the data.** ChainTrace never stores ownership records. Every lookup runs read-only queries against the company's own database and builds the answer on the fly. The only thing ChainTrace saves is an audit entry (who looked up which ID, and when).
- **One engine, any database.** Every company stores this data differently. Instead of writing custom code per company, each company gets one YAML file with its connection details and three SQL queries (`login`, `product`, `ownership`) that map its tables to a standard shape. Extra columns (odometer, dealer, storage) flow through to the UI automatically. Onboarding a new company means adding one file.
- **Embedded, not a platform.** ChainTrace isn't a public marketplace of everyone's products. Each brand licenses it and drops a widget into its own site with two lines of HTML, so customers stay on the brand's site and use the brand's accounts.
- **Privacy controls per company.** Owner names can be shown in full, masked for previous owners only, or masked entirely (`Meera Joshi` → `M**** J****`).

## How a lookup works

```mermaid
flowchart LR
    W["Widget on the company's website"] -- "licence key + customer token" --> S["ChainTrace server"]
    S -- "read-only SQL from the company's YAML" --> DB[("Company's own database")]
    S -- "audit entry" --> A[("ChainTrace DB: audit log only")]
    S -- "ownership history (JSON / CSV)" --> W
```

1. The widget sends the request with the company's licence key and the signed-in customer's token.
2. ChainTrace identifies the company, checks the session, and validates the ID format (VIN alphabet, IMEI with a Luhn check).
3. It runs that company's queries, sorts the ownership chain, works out how long each owner kept the product, and applies the company's masking rule.
4. It writes an audit entry and returns the result.

## Tech stack

Java 21, Spring Boot 3, JDBC with HikariCP, H2 for the sample databases, plain JavaScript for the embeddable widget, JUnit for tests.

## REST API

Base path `/api/v1`. Every request carries `X-ChainTrace-Key: <company licence key>`; protected ones also need `Authorization: Bearer <token>`.

| Method | Path | Purpose |
|---|---|---|
| GET | `/company` | Company name and ID label for the widget |
| POST | `/auth/login` | Sign in with the company's account → token |
| POST | `/auth/logout` | End the session |
| GET | `/products/{id}/history` | Ownership history (JSON) |
| GET | `/products/{id}/certificate.csv` | Ownership certificate (CSV) |

Interactive docs at `/swagger-ui.html` when the server is running.

## Running it

Requires JDK 21 and Maven.

```bash
mvn spring-boot:run     # or run.bat on Windows
mvn clean test          # run the tests
```

The repo ships with a sample car company configuration (`src/main/resources/companies/`) backed by an in-memory database of invented owners and vehicles. A second company with a completely different database design (phones, IMEI) is used in the tests to show the same code serving both. The sample data is fictional and the project isn't affiliated with any brand.

## Roadmap

- Official service and repair tickets per product (read-only)
- Integration through a company's REST API, not just direct SQL
- Company admin portal: usage stats, licence and key management
- Owner consent flow
- Shared sessions (Redis or JWT), per-company CORS and rate limits
- Alignment with the EU Digital Product Passport

## Status

College project prototype by Parth Garg, Thapar Institute of Engineering and Technology.
