# Security

| Risk | Protection | Where |
| --- | --- | --- |
| Stolen passwords | BCrypt hashes. Passwords are never logged or returned. | `SecurityConfig`, `UserService` |
| Stolen sessions | The session lives on the server. Its cookie is HttpOnly and SameSite, and Secure with HTTPS. Signing out ends it at once. | `application.yml`, `SecurityConfig` |
| Cross-site request forgery | Each changing request needs a CSRF token. | `SecurityConfig` |
| Reading other students' data | Each query uses the signed-in user's id. Foreign data answers 404. Administration needs the ADMIN role. | `SessionStore`, `ProblemService` |
| SQL injection | Only JPA queries with parameters. | repositories |
| Cross-site scripting | React escapes text. Problem and AI text is turned into React elements, never into HTML. A Content-Security-Policy allows scripts from our own address only. | `RichText.tsx`, `nginx.conf` |
| Dangerous student code | It runs only in the code runner, never in the backend. See below. | `runner/`, `docker-compose.yml` |
| Leaked keys | Keys are read from the environment on the server. `.env` is ignored by Git. The browser never receives a key. | `.env.example` |
| Leaked solutions | Hidden tests and the reference solution stay on the server until the student may see them. | `ExecutionDtos`, `AgentController` |
| Prompt injection | Student text is sent to the AI as JSON data, apart from the instructions. Answers must match a schema, and scores are calculated in our code. `SolutionGuard` blocks answers that contain too much of the solution. | `Prompts`, `LlmGateway` |
| Abuse and cost | Limits per minute for sign-in, AI and code runs, and a daily token limit per student. | `RateLimiter`, `LlmGateway` |
| Invalid input | Every request is validated, with a maximum length for each text. | request records |

## How the code runner protects the computer

- **Its container has no network.** It cannot reach the internet, the database or the backend, and it gets no value from `.env`. Requests arrive through a socket file that only the web server may open.
- **Each program has its own system user** without any rights. It cannot see the files, tests or output of another program, and it cannot write any file.
- **Limits:** 3 seconds of processor time, 10 seconds in total, 256 MB of memory (200 MB of heap for Java), 1 MB of output and 64 processes. The whole container has 1.5 GB of memory and 400 processes.
- **Nothing stays behind.** All processes of the program are stopped and its folder is deleted after the run.
- The container is read-only and has only the four rights that it needs to switch users.

`runner/test_runner.py` checks these points. The runner still shares the kernel of Docker with the other containers. For a public website with unknown users, put it on a separate machine.

## Before you publish the app on the internet

- Serve it over HTTPS and set `COOKIE_SECURE=true`.
- Use long, random values for `DB_PASSWORD` and `ADMIN_PASSWORD`.
- Do not open the ports of PostgreSQL and the code runner to the internet.
- Tell students that their pseudocode and code are sent to the chosen AI provider.

No system can fully prevent prompt injection. The design therefore limits what a tricked AI could do: it has no tools, it cannot change scores directly, and it cannot mark a problem as solved. Only passing tests can do that.
