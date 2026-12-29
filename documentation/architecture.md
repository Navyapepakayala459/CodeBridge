# Architecture

```mermaid
flowchart LR
    Browser["React app<br/>Monaco editor"] -->|"same address, /api"| Web["nginx"]
    Web --> API["Spring Boot API"]
    API --> Agent["Agent controller"]
    Agent --> LLM["LLM gateway"] --> AI["Anthropic, Gemini or OpenAI"]
    Agent --> Exec["Execution service"] --> R["Code runner<br/>no network"]
    API --> DB[("PostgreSQL")]
```

The browser only talks to our own server. Keys, reference solutions and hidden tests never leave the backend, and student programs only run inside the code runner.

## Backend packages (`com.codebridge`)

| Package | Responsibility |
| --- | --- |
| `auth`, `security`, `users` | Accounts, sessions, CSRF, roles, request limits, profiles |
| `problems` | Library, custom problems, bookmarks, administration, loading the dataset |
| `learning` | Sessions, the state machine, drafts, hints, mentor chat, timeline |
| `agent` | Decides the next step and calls the evaluators |
| `llm` | One interface for three AI providers, schema checks, retries, cache, usage log |
| `evaluation` | Scoring rubric and the stored results |
| `execution` | Client of the code runner, tests and verdicts |
| `analytics` | Dashboard, mastery, mistakes, usage and the PDF report |
| `configuration`, `common` | Settings, HTTP clients, errors |

## Frontend folders (`frontend/src`)

| Folder | Content |
| --- | --- |
| `lib` | API client, types, sign-in, theme, labels |
| `components` | Buttons, forms, charts, editor, page frame |
| `pages` | One file per page |
| `pages/workspace` | The learning workspace and its panels |
| `pages/visualizer` | Algorithms as plain functions that return frames, and the player |

## Design decisions

- **The backend decides the next step.** Every step returns the whole session with a `nextAction`. The frontend shows it and never works out the workflow itself.
- **Slow calls stay outside database transactions.** The session first moves to a busy state in a short transaction. The AI or the code runner is called, and a second transaction stores the result. If that fails, the session goes back to the state it came from.
- **The code runner speaks the language of Judge0.** `runner/server.py` answers the same requests as Judge0, so one setting switches between them. Its container has no network, so nginx passes the requests of the backend to a socket file that both containers share. [security.md](security.md) lists the protections.
- **AI answers are checked like user input.** Each answer must match a JSON schema and pass rules, such as "the quoted step really occurs in the pseudocode". An invalid answer is requested once more and then rejected.
- **Honest states.** Without a key, a service or a measurement, the app says so. It never fills the gap with an invented number.
