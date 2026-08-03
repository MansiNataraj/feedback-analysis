# Accuracy & Reliability Testing Guide

This is a simple, manual guide for checking how well the AI
classification is working, without needing any extra tools. Run
through each section, fill in the blanks, and you'll have real
evidence to back up (or correct) how the app is behaving.

## 1. Classification accuracy

`sample_feedback.csv` (in the project root) has 12 feedback messages.
Below is what a reasonable person would expect the AI to say for each
one - this is a judgment call, not a hard rule, so it's fine if your
own "expected" answer differs slightly from this table. Upload the
CSV, run "Start Analysis", then open the feedback table on the
Analytics page and fill in what the AI actually said.

| # | Message (shortened) | Expected Category | Expected Sentiment | Expected Urgency | AI's Actual Category | AI's Actual Sentiment | AI's Actual Urgency | Match? |
|---|---|---|---|---|---|---|---|---|
| 1 | Charged twice, need refund | Billing | Negative | High | | | | |
| 2 | App crashes on reports page | Technical Issue | Negative | High | | | | |
| 3 | Can't log in, OTP invalid | IAM | Negative | High | | | | |
| 4 | Confusing dashboard, can't find export | UI/UX | Negative | Medium | | | | |
| 5 | Please add dark mode | Feature Request | Neutral/Positive | Low | | | | |
| 6 | Support took 3 days, didn't help | Customer Support | Negative | Medium/High | | | | |
| 7 | What plans for a team of 10? | General Inquiry | Neutral | Low | | | | |
| 8 | Page load times much faster now | Technical Issue | Positive | Low | | | | |
| 9 | Randomly logged out every few minutes | IAM | Negative | High | | | | |
| 10 | Billing shows wrong currency | Billing | Negative | Medium | | | | |
| 11 | Loved the new onboarding flow | UI/UX | Positive | Low | | | | |
| 12 | "This is useless, nothing works" (vague) | Other or Technical Issue | Negative | Medium | | | | |

**Score:** ____ / 12 matched.

Row 12 is deliberately vague - it's a good example of an edge case
where "correct" is debatable. If the AI's reasoning for that row makes
sense, don't count it against accuracy even if it picked a different
category than expected.

For a stricter test, ask your mentor to send you 10 feedback messages
you've never seen before, run them through the app, and score how many
came back with a category/sentiment/urgency you both agree with.

## 2. Consistency (same input, same output?)

1. Type a feedback message into "Submit a feedback message" (e.g.
   "The app keeps crashing when I upload a file").
2. Click "Start Analysis" and note the category/sentiment/urgency/theme
   it was given.
3. Wait 5 minutes.
4. Submit the *exact same message* again, and analyze it again.
5. Compare the two results.

Write down what happened: ___________________________

The AI is configured with `temperature = 0` (see `OpenAiService.java`)
specifically to make this kind of repeat test as consistent as
possible, but AI models are never perfectly deterministic - occasional
small differences are expected, not necessarily a bug.

## 3. Edge cases

Try each of these and note what actually happens:

- **Blank input**: Try submitting the feedback form with nothing
  typed. Expected: the browser should stop you (the text box is
  required), and even if you bypass that, the server now rejects it
  server-side with the message "Feedback message cannot be empty."
  Actual result: ___________________________

- **Very long input**: Paste in a very long block of text (over 2000
  characters - you can repeat a sentence many times to reach that).
  Expected: the app rejects it with a "message is too long" error
  instead of sending a huge amount of text to the AI.
  Actual result: ___________________________

- **Non-English input**: Try a feedback message in a language other
  than English (e.g. "La aplicación se cierra cada vez que subo un
  archivo"). Expected: unclear - this hasn't been specifically
  designed for, so note whatever the AI actually does.
  Actual result: ___________________________

## 4. API failure handling

1. Open your `.env` file and temporarily change `OPENAI_API_KEY` to
   something invalid, like `sk-invalid`.
2. Restart the app.
3. Try clicking "Start Analysis" (with at least one unprocessed
   feedback item), and try loading the Analytics page.
4. Expected: you should see a plain error message like "Could not
   reach the AI service..." - not a raw stack trace or a crashed page.
5. Put your real API key back in `.env` and restart the app again.

Actual result: ___________________________

## 5. Notes / anything surprising

Use this space to jot down anything you noticed while testing that
isn't covered above (e.g. a category that never seems to get picked,
a theme that's phrased inconsistently, etc.):

___________________________________________________________
___________________________________________________________
