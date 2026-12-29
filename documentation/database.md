# Database

PostgreSQL, created by Flyway from `backend/src/main/resources/db/migration`. The problem library is loaded from `resources/dataset/problems.json` when the backend starts. Existing problems are left as they are.

## ER diagram

Every table also has `id`, `created_at` and `updated_at`.

```mermaid
erDiagram
    users ||--|| user_profiles : has
    users ||--o{ problems : "owns custom"
    users ||--o{ bookmarks : saves
    problems ||--o{ bookmarks : "saved in"
    problems ||--o{ problem_test_cases : "tested by"
    problems ||--o| problem_analyses : "explained by"
    users ||--o{ learning_sessions : works
    problems ||--o{ learning_sessions : "worked on in"
    learning_sessions ||--o{ code_drafts : keeps
    learning_sessions ||--o{ session_events : records
    learning_sessions ||--o{ pseudocode_submissions : contains
    learning_sessions ||--o{ hints : gives
    learning_sessions ||--o{ mentor_messages : contains
    learning_sessions ||--o{ code_submissions : contains
    learning_sessions ||--o{ final_evaluations : "ends with"
    learning_sessions ||--o{ solution_explanations : contains
    learning_sessions ||--o{ what_if_answers : contains
    pseudocode_submissions ||--o| reasoning_evaluations : "checked by"
    pseudocode_submissions |o--o{ hints : "leads to"
    reasoning_evaluations ||--o{ logical_errors : finds
    reasoning_evaluations ||--o{ counterexamples : shows
    code_submissions ||--o{ execution_results : produces
    code_submissions ||--o| final_evaluations : "reviewed in"
    users ||--o{ learning_progress : builds
    users ||--o{ mistake_history : repeats
    problems |o--o{ mistake_history : "last seen in"
    users ||--o{ ai_usage_logs : causes

    users { varchar email UK "" varchar password_hash "" varchar role "" }
    user_profiles { bigint user_id FK "" varchar display_name "" varchar skill_level "" varchar preferred_language "" text preferred_topics "" }
    problems { varchar slug UK "" bigint owner_id FK "null in the library" varchar topic "" varchar difficulty "" text reference_solution "" text input_validator "" boolean published "" }
    problem_test_cases { bigint problem_id FK "" int position "" varchar kind "SAMPLE or HIDDEN" text input "" text expected_output "" }
    problem_analyses { bigint problem_id FK "" varchar source "CURATED or AI" text objective "" boolean needs_clarification "" }
    bookmarks { bigint user_id FK "" bigint problem_id FK "" }
    learning_sessions { bigint user_id FK "" bigint problem_id FK "" varchar state "" boolean exploratory "" timestamptz solved_at "" bigint version "" }
    code_drafts { bigint session_id FK "" varchar language "" text source "" }
    session_events { bigint session_id FK "" varchar type "" varchar from_state "" varchar to_state "" }
    pseudocode_submissions { bigint session_id FK "" int attempt_no "" text content "" }
    reasoning_evaluations { bigint submission_id FK "" varchar status "" int score "" int confidence "" }
    logical_errors { bigint evaluation_id FK "" varchar category "" varchar severity "" text guidance "" }
    counterexamples { bigint evaluation_id FK "" text input "" text expected_output "" varchar verification "" }
    hints { bigint session_id FK "" bigint submission_id FK "" int level "" text content "" }
    mentor_messages { bigint session_id FK "" varchar author "" text content "" }
    code_submissions { bigint session_id FK "" varchar kind "RUN or SUBMIT" varchar language "" varchar verdict "" int passed "" int total "" }
    execution_results { bigint submission_id FK "" varchar kind "" varchar verdict "" int time_ms "" int memory_kb "" }
    final_evaluations { bigint session_id FK "" bigint submission_id FK "" int implementation_score "" int consistency_score "" boolean ai_reviewed "" }
    solution_explanations { bigint session_id FK "" text why_it_works "" varchar understanding "" }
    what_if_answers { bigint session_id FK "" varchar question "" varchar understanding "" }
    learning_progress { bigint user_id FK "" varchar topic "" int solved "" int mastery "" }
    mistake_history { bigint user_id FK "" varchar category "" int occurrences "" int corrected "" bigint last_problem_id FK "" }
    ai_usage_logs { bigint user_id FK "" varchar operation "" bigint input_tokens "" bigint output_tokens "" numeric estimated_cost "" }
```

Three more tables have no relation to these: `ai_response_cache` (answers by a hash of the request), and `spring_session` with `spring_session_attributes` (signed-in browsers).

## Relationships explained

- **One session per student and problem.** `learning_sessions` has a unique pair of `user_id` and `problem_id`. "Practise again" continues the same session, so the history stays complete.
- **Attempts are never overwritten.** Each check adds a row to `pseudocode_submissions` with the next `attempt_no`. Its evaluation is one row in `reasoning_evaluations`, with many errors and counterexamples.
- **A check can fail without losing work.** A submission without an evaluation means that the text was saved but the AI could not check it.
- **Runs and submissions share one table.** `kind` tells them apart. Each test gives one row in `execution_results`.
- **Library and custom problems share one table.** `owner_id` is empty for the library. A custom problem is visible to its owner only.
- **Hints outlive a submission.** `hints.submission_id` becomes empty when the submission is removed, but the hint stays in its session.
- **Deleting a user deletes everything they own**, through `ON DELETE CASCADE`.

## Notes on normalization

- The tables are in third normal form, except for two on purpose: `learning_progress` and `mistake_history` hold totals that could be counted again. They keep the dashboard fast and are updated together with each result.
- Short lists that are only read as a whole, such as `concepts` or `strengths`, are stored as JSON text. They are never searched or joined.
- `version` in `learning_sessions` stops two browser tabs from overwriting each other's progress.
