# AI Payment Failure Analyzer

A Spring Boot backend that takes failed payment transactions, asks Claude for the likely root cause, **groups similar failures** so each distinct problem is analyzed only once, and suggests fixes. It extends the Payment Analytics Gateway: `failed_transaction.transaction_id` can reference the gateway's `transactions` table.

**Stack:** Java 17, Spring Boot 3.3, Spring Data JPA, MySQL 8, Anthropic Messages API (called with Spring's `RestClient`, no SDK needed).

## How it works

```
POST /api/failures
        |
        v
 1. Validate request, redact nothing yet (raw data stays in your DB)
 2. SignatureService: sha256(gateway | error code | payment method | message with numbers/ids masked)
 3. Find or create failure_group for that signature (race-safe)
 4. Insert failed_transaction, bump group counters with atomic SQL updates
 5. failure_analysis exists for the group?
        yes -> reuse it (cache hit, no LLM call)
        no  -> ContextEnricher pulls group stats from MySQL
               -> ClaudeClient sends ONE redacted representative failure
               -> JSON is validated (schema, confidence range, category enum)
               -> stored in failure_analysis
               -> if Claude is down/invalid: rule-based fallback, retried later
```

"47 failures, 3 root causes": the model returns a stable `root_cause_key` (for example `issuer_timeout`). `GET /api/root-causes` rolls groups up by that key, so different signatures with the same underlying cause are counted together.

### Tables

| Table | Purpose |
|---|---|
| `failed_transaction` | every failed payment, linked to its group |
| `failure_group` | one row per signature, with occurrence count, total amount, first/last seen |
| `failure_analysis` | one analysis per group: category, root cause, confidence, fix, source (`CLAUDE` / `FALLBACK`) |

The schema lives in `src/main/resources/schema.sql` and only creates these three tables, so your existing gateway tables are untouched.

## Run it

1. Start MySQL (skip this if you already run the gateway's MySQL; just point `DB_URL` at it):
   ```bash
   docker compose up -d
   ```
2. Set your key and start the app:
   ```bash
   export ANTHROPIC_API_KEY=sk-ant-...
   mvn spring-boot:run
   ```
   Optional env vars: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `ANTHROPIC_MODEL` (default `claude-sonnet-5-5`).
3. Load sample data and see the roll-up:
   ```bash
   ./scripts/load-sample.sh
   ```
4. Run the tests (H2 in-memory, Claude is mocked, no API key needed):
   ```bash
   mvn test
   ```

Without `ANTHROPIC_API_KEY` the app still works: every group gets a rule-based analysis marked `source: FALLBACK`.

## API

| Method | Path | What it does |
|---|---|---|
| POST | `/api/failures` | ingest one failure, returns its group and analysis |
| POST | `/api/failures/batch` | ingest up to 500 failures |
| GET | `/api/failures/{id}` | one failure with its group's analysis |
| GET | `/api/groups?page=0&size=20` | groups, largest first |
| GET | `/api/groups/{id}` | group, analysis and its 20 most recent failures |
| POST | `/api/groups/{id}/reanalyze` | force a fresh Claude analysis |
| GET | `/api/root-causes` | failures and groups rolled up by root cause |

```bash
curl -X POST localhost:8080/api/failures -H 'Content-Type: application/json' -d '{
  "transactionRef": "txn_1001",
  "merchantId": "m_42",
  "amount": 1499.00,
  "paymentMethod": "UPI",
  "gateway": "RAZORPAY",
  "errorCode": "GATEWAY_TIMEOUT",
  "errorMessage": "Issuer bank did not respond within 30000 ms",
  "retryCount": 2
}'
```

## Design decisions worth explaining in an interview

- **Cost and latency control.** Cheap deterministic grouping first, LLM second: one call per distinct failure signature, not per failure. The analysis row doubles as the cache.
- **No DB connection held during the LLM call.** The ingestion service is deliberately not transactional; writes happen in short transactions in `FailureRecorder`.
- **Race-safe grouping.** A unique key on `signature` plus group creation in its own `REQUIRES_NEW` transaction means concurrent requests converge on one group. Counters are updated with SQL (`count = count + 1`), not read-modify-write.
- **Untrusted input.** Gateway error text is data, not instructions. The system prompt says so, and the failure is passed as a JSON object.
- **PII redaction before the API call.** Card numbers, emails/UPI handles and mobile numbers are masked (`ClaudeClient.redact`), and user/merchant ids are never sent, only counts.
- **Output validation.** The model must return JSON; it is parsed, range-checked, the category is coerced to a known enum, and the root-cause key is normalized. Invalid output triggers one retry.
- **Graceful degradation.** API errors, timeouts or invalid output fall back to `RuleBasedAnalyzer`. A fallback result is retried against Claude after a cooldown (`anthropic.fallback-retry-minutes`) so an outage does not cause an API call per failure.

## Known limits and next steps

- The cached analysis reflects the group when it was first seen. A natural next step is re-analyzing when a group grows 10x.
- Grouping is exact-signature plus root-cause roll-up. Embedding-based merging of near-duplicate signatures would be the next level.
- Ingestion is synchronous. At higher volume, put a queue (Kafka/SQS) in front and analyze asynchronously.
- No auth on the endpoints; add Spring Security before exposing it.
- Add Micrometer metrics: cache hit rate, Claude latency, fallback rate, tokens per analysis.
- Build a small labeled set of real failures to measure how often the category and fix are right.
