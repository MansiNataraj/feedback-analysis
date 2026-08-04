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
  2. Click "Start Analysis" - the app sends a whole batch of
     unprocessed messages to OpenAI in a single request, which returns
     a category, sentiment, urgency level, short theme, and a one-line
     reason for its decision for each one.
  3. Check the "Unprocessed Tickets" page any time to see what's still
     waiting to be analyzed, and export that list as a CSV file.
  4. The Analytics page lets you pick a date range (a specific day,
     between two dates, or a whole month - it defaults to the past 7
     days). This filters by when feedback was **imported into the
     app** (uploaded/submitted), not by any original date a CSV row
     might have had - see "How the date filter works" below. It shows:
     - an AI-written plain-English summary of that period
     - a list of the themes that came up more than once
     - pie charts for sentiment, category, and urgency
     - a paginated table of the individual feedback and how it was
       classified

## Requirements

- Java 21
- Maven (the project includes `./mvnw`, so you don't need Maven
  installed separately)
- PostgreSQL running locally, with a database created for this project
  (the app expects it at `localhost:5432/feedback_analysis` - see
  `src/main/resources/application.properties` if you need to change
  this)
- An OpenAI API key with some available credit

## Setup

1. Create the Postgres database:
   ```
   createdb feedback_analysis
   ```
   (or create it however you normally manage Postgres databases)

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

## How batch analysis works

Clicking "Start Analysis" doesn't send one request per feedback
message - it sends the *whole batch* to OpenAI in a single request
(see `OpenAiService.analyzeFeedbackBatch()`), which is much cheaper
and faster than one AI call per message:

1. Every message in the batch is numbered ("1. ...", "2. ...") and
   sent together in one prompt, along with a few fixed worked examples
   (see `FeedbackAnalysisPrompt`).
2. The AI is asked to return a JSON *array* with one result per
   message, and each result includes an `"index"` field matching the
   message number it belongs to.
3. The app uses that `index` to match each result back to the right
   Feedback row - not just the order the AI happened to list them in.
4. If the AI ever returns the wrong number of results, or a
   missing/duplicate index, the whole batch fails with a clear error
   instead of silently saving mismatched results.

`feedback.processing.batch-size` (in `application.properties`)
controls how many messages go into each request - a smaller batch
size means more (but smaller/cheaper) requests; a bigger batch size
means fewer, larger requests.

## CSV format

The uploaded file must be a `.csv` with at least a `message` column.
An optional `date` column (ISO format, e.g. `2026-08-01T10:00:00`, or
just a plain date like `2026-08-01`) can be included too. See
`sample_feedback.csv` in the project root for an example you can
upload to try the app out.

Note: this `date` column is just stored alongside the feedback for
your own reference - it is **not** what the Analytics page filters
by. See "How the date filter works" below.

## How the date filter works

Every Feedback row actually has two different dates:

- `feedbackDate` - the OPTIONAL original date, only set if a CSV
  upload included a `date` column with a value in it. This can be
  missing (`null`) for plenty of feedback, especially anything
  submitted through the user page, which has no date to give.
- `importedAt` - the moment the feedback was brought into this app
  (uploaded or submitted). This is always set automatically and is
  never missing.

The Analytics page's date filter (day / range / month, and the "past
7 days" default) and the AI summary both filter by **`importedAt`**,
not `feedbackDate`. This matters because a `NULL` value can never
match a "between these two dates" filter - so if filtering used
`feedbackDate`, any feedback without an original date would silently
never show up on the Analytics page under ANY date range, even though
it was fully analysed. Filtering by `importedAt` instead guarantees
every analysed feedback item shows up under whichever day it was
actually imported, regardless of whether it came with its own date.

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
  only on the detailed prompt and worked examples in
  `FeedbackAnalysisPrompt` - it isn't as strongly enforced as it would
  be with a model that supports a fixed temperature.
- **A very large batch size means a very large single prompt.**
  Since the whole batch is sent as one request, an unusually large
  `feedback.processing.batch-size` combined with long messages could
  approach the model's context limit. The default batch size keeps
  this comfortably out of range.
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
