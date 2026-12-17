# Feedback Analysis

[![CI](https://github.com/MansiNataraj/feedback-analysis/actions/workflows/ci.yml/badge.svg)](https://github.com/MansiNataraj/feedback-analysis/actions/workflows/ci.yml)

Turns a pile of customer feedback into a dashboard. Messages (typed in or uploaded as CSV) are classified by OpenAI for **category, sentiment, urgency and theme**, then summarised for a chosen date range.

## Features
- CSV upload and single-message submission
- Batch analysis: many messages classified in one OpenAI request
- Analytics dashboard: pie charts, an AI-written summary and recurring themes
- Date filtering (day, range or month) and CSV export of unprocessed items

## Stack
Java 21, Spring Boot, Spring Data JPA, PostgreSQL, Thymeleaf, OpenAI API

## Run it
Needs Java 21, PostgreSQL and an OpenAI key.

```bash
createdb feedback_analysis
# create a .env file with DB_USERNAME, DB_PASSWORD and OPENAI_API_KEY
./mvnw spring-boot:run
```
Open http://localhost:8080. A sample CSV is included (`sample_feedback.csv`).
