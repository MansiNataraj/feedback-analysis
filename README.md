# Feedback Analysis

A Spring Boot app that reads customer feedback (typed in one at a time,
or uploaded as a CSV), sends each message to OpenAI to classify it
(category, sentiment, urgency, theme), and shows the results as a
dashboard with pie charts, a written AI summary, and a list of
recurring themes.

## What it does

Opening the site shows one simple choice: "Login as User" or "Login
as CX Team" (there's no real password/authentication - it's just a
fork in the road so each type of visitor lands on the right page).

- **A regular user** only sees one page - a single form to submit one
  piece of feedback. Nothing else.
- **The CX team** gets the full dashboard:
  1. Upload a CSV file of many feedback messages at once.
  2. Click "Start Analysis" - the app sends each unprocessed message
     to OpenAI, which returns a category, sentiment, urgency level,
     short theme, and a one-line reason for its decision.
  3. Check the "Unprocessed Tickets" page any time to see what's still
     waiting to be analyzed, and export that list as a CSV file.
  4. The Analytics page lets you pick a date range (a specific day,
     between two dates, or a whole month - it defaults to the past 7
     days) and shows:
     - an AI-written plain-English summary of that period
     - a list of the themes that came up more than once
     - pie charts for sentiment, category, and urgency
     - a paginated table of the individual feedback and how it was
       classified

## Requirements

- Java 21
- Maven (the project includes `./mvnw`, so you don't need Maven
  installed separately)
- PostgreSQL running locally, with the `pgvector` extension installed
  (https://github.com/pgvector/pgvector#installation), and a database
  created for this project (the app expects it at
  `localhost:5432/feedback_analysis` - see
  `src/main/resources/application.properties` if you need to change
  this)
- An OpenAI API key with some available credit

## Setup

1. Create the Postgres database:
   ```
   createdb feedback_analysis
   ```
   (or create it however you normally manage Postgres databases)

   Then enable the extensions the vector store needs (this is what
   lets Postgres store and search embeddings, used for picking
   few-shot examples - see "How classification picks its examples"
   below). The Postgres server itself needs the `pgvector` extension
   installed first (see
   https://github.com/pgvector/pgvector#installation for your OS) -
   once that's installed, run all three of these (as a Postgres
   superuser - a regular app database user usually isn't allowed to
   create extensions):
   ```
   psql -d feedback_analysis -c "CREATE EXTENSION IF NOT EXISTS vector;"
   psql -d feedback_analysis -c "CREATE EXTENSION IF NOT EXISTS hstore;"
   psql -d feedback_analysis -c "CREATE EXTENSION IF NOT EXISTS \"uuid-ossp\";"
   ```
   (The app will also try to create these itself on startup, but
   because it connects as the app's regular `DB_USERNAME` - not a
   superuser - that only works if a superuser has already created them
   once, as above.)

2. In the project root, create a file named `.env` with:
   ```
   DB_USERNAME=your_postgres_username
   DB_PASSWORD=your_postgres_password
   OPENAI_API_KEY=sk-your-openai-key
   ```
   `.env` is already listed in `.gitignore`, so it will never be
   committed to git.

3. Run the app:
   ```
   ./mvnw spring-boot:run
   ```
   The first time it starts, Hibernate will automatically create the
   database tables for you (`spring.jpa.hibernate.ddl-auto=update`).

4. Open `http://localhost:8080/` in your browser. You'll land on the
   "Login as User" / "Login as CX Team" page.

## Pages

| Page | URL | What it's for |
|---|---|---|
| Home | `/` | The "Login as User" / "Login as CX Team" landing page |
| Submit a ticket (user) | `/user/submit` | Regular users submit one feedback message here - nothing else |
| Upload CSV (CX) | `/submit` | Upload a CSV of feedback and click "Start Analysis" |
| Unprocessed Tickets (CX) | `/submit/unprocessed` | See everything still waiting to be analyzed, and export it as a CSV |
| Analytics (CX) | `/analytics` | Dashboard: date filters, AI summary, recurring themes, pie charts, feedback table |

## How classification picks its examples

When a new feedback message is analysed, the app doesn't always show
the AI the same 3 example messages. Instead:

1. On startup, a small hand-labeled set of ~12 example messages (see
   `FewShotExampleSeeder`) is turned into embeddings and saved into a
   `vector_store` table in Postgres (using pgvector). This only
   happens once - if that table already has rows, seeding is skipped.
2. When a new message needs classifying, the app looks up the 3
   saved examples whose embeddings are closest in meaning to the new
   message, and includes those 3 as the worked examples in the prompt
   (instead of 3 fixed ones every time).

This means a login-related complaint gets shown login-related
examples, a billing complaint gets shown billing-related examples,
and so on - which should make the classification a bit more accurate
and consistent than always showing the same 3 unrelated examples.

## CSV format

The uploaded file must be a `.csv` with at least a `message` column.
An optional `date` column (ISO format, e.g. `2026-08-01T10:00:00`) can
be included too. See `sample_feedback.csv` in the project root for an
example you can upload to try the app out.

## A few API endpoints (for testing with Postman, etc.)

| Method | Path | What it does |
|---|---|---|
| `POST` | `/feedback` | Save one feedback item (JSON body: `{"message": "..."}`) |
| `GET` | `/feedback` | List all feedback |
| `POST` | `/feedback/process` | Run AI analysis on all unprocessed feedback |
| `GET` | `/feedback/analysis` | List every already-analysed feedback item |
| `GET` | `/feedback/dashboard?from=YYYY-MM-DD&to=YYYY-MM-DD` | Dashboard counts as JSON |
| `GET` | `/feedback/summary?from=YYYY-MM-DD&to=YYYY-MM-DD` | AI summary as plain text |

## Known limitations

- **Theme grouping is exact-text matching only.** "Login failure" and
  "Can't log in" are treated as two different themes, even though
  they describe the same problem, because the app only groups themes
  that are worded identically (ignoring upper/lower case). Real
  clustering (recognising that two different phrasings mean the same
  thing) would need a more advanced technique and was left out to
  keep the code simple.
- **Non-English feedback hasn't been tested.** The classification
  prompt doesn't give the AI any special instructions for other
  languages.
- **Consistency isn't guaranteed.** Normally you'd call the AI with
  `temperature = 0` to make it much more likely to give the same
  message the same classification every time. The specific model this
  project uses doesn't allow changing temperature at all (it rejects
  any value other than its own default), so consistency here relies
  only on the detailed prompt and the similar examples pulled in via
  pgvector (see "How classification picks its examples" above) - it
  isn't as strongly enforced as it would be with a model that supports
  a fixed temperature.
- **The example bank is small (~12 examples).** With more labeled
  examples added over time to `FewShotExampleSeeder`, the similarity
  search has more to choose from and should get more accurate. Right
  now, some categories only have 1-2 examples to match against.
- If the OpenAI API key is missing or invalid, or OpenAI can't be
  reached, the app shows a plain error message instead of crashing -
  but obviously no AI-based feature (analysis or summaries) will work
  until a valid key is configured.

## Project structure (high level)

```
controller/   - handles web requests (pages + REST endpoints)
service/      - the actual logic (CSV reading, AI calls, dashboard math)
repository/   - database access (Spring Data JPA)
entity/       - database tables, as Java classes
dto/          - simple data-holder classes used only for API responses
enums/        - fixed lists of allowed values (Category, Sentiment, Urgency)
prompt/       - the text sent to the AI describing how to classify feedback
exception/    - custom error types (InvalidCsvException, AiServiceException)
resources/templates/ - the HTML pages (Thymeleaf)
resources/static/css - the one stylesheet used by every page
```

## Logs

Every `log.info()`/`log.warn()`/`log.error()` call in the app (CSV
uploads, AI calls, batch analysis, etc.) is written to `logs/feedbackAnalysis.log`
in the project root, in addition to still printing to the terminal.
Once that file reaches 10MB it "rolls over" into a new one, and old
rolled-over files are automatically deleted after 7 days (or sooner if
they add up to more than 100MB total) - see `application.properties`
if you want to change any of those limits. The `logs/` folder is
gitignored, so log files are never committed.
