# Setup

## 1. The settings file

Copy `.env.example` to `.env` in the project root. Git ignores `.env`, so keys stay on your computer. Never paste a key into code, chat or a report.

## 2. AI provider

Choose one provider, set `AI_PROVIDER` and add its key.

| `AI_PROVIDER` | Key | Model setting |
| --- | --- | --- |
| `anthropic` (default) | `ANTHROPIC_API_KEY` from the [Claude Console](https://platform.claude.com) | `ANTHROPIC_MODEL`, default `claude-opus-5-6` |
| `gemini` | `GEMINI_API_KEY` from [Google AI Studio](https://aistudio.google.com) | `GEMINI_MODEL` |
| `openai` | `OPENAI_API_KEY` from the [OpenAI platform](https://platform.openai.com) | `OPENAI_MODEL` |

- `claude-opus-5-6` needs an Anthropic organization with 30-day data retention. A cheaper model such as `claude-haiku-5-5` can be set with `ANTHROPIC_MODEL`. Compare the quality of the feedback before you switch.
- `AI_DAILY_TOKEN_LIMIT` limits what one student can use in 24 hours.
- Set `AI_INPUT_PRICE_PER_MILLION` and `AI_OUTPUT_PRICE_PER_MILLION` from the provider's price page to see an estimated cost. Empty prices show "Not available".

## 3. Code runner

There is nothing to set up. Docker starts a code runner on your own computer, with Java, Python, C and C++. It needs no account, no key and no internet. `docker compose up --build` downloads its compilers the first time, which takes a few minutes and about 1 GB of disk space. While it runs programs, it can use up to 1.5 GB of memory.

Check the runner while the app is running:

```bash
docker compose exec runner python3 test_runner.py
```

**Judge0 instead (optional).** The runner answers the same requests as [Judge0](https://github.com/judge0/judge0), so the app can also use a Judge0 server:

- **Your own server.** Set `CODE_RUNNER_URL=http://<address>:2358`, and `JUDGE0_API_KEY` if you turned on its token. For a server on the same computer use `http://host.docker.internal:2358` (Docker Desktop).
- **RapidAPI.** Set `CODE_RUNNER_URL=https://judge0-ce.p.rapidapi.com`, `JUDGE0_RAPIDAPI_HOST=judge0-ce.p.rapidapi.com` and `JUDGE0_API_KEY`. RapidAPI can ask for a payment card.

Servers can use different language numbers. Open `<CODE_RUNNER_URL>/languages` and correct `JUDGE0_JAVA_ID`, `JUDGE0_PYTHON_ID`, `JUDGE0_C_ID` and `JUDGE0_CPP_ID` if needed.

With Docker, the older setting `JUDGE0_BASE_URL` is ignored. An old `.env` file can stay as it is.

## 4. Run with Docker

```bash
docker compose up --build        # http://localhost:3000
docker compose down              # stop, keep the data
docker compose down --volumes    # stop and delete all data
```

**Update to a newer version:** put the new files over the old ones in the same folder, keep your `.env`, and run `docker compose up --build` again. Accounts and progress stay, because they are in a Docker volume.

## 5. Run without Docker while developing

You need Java 21, Maven, Node.js 24 and PostgreSQL 16 or newer.

```bash
# once: create the database, with the user and password from .env
createuser codebridge --pwprompt
createdb codebridge --owner codebridge

cd backend && mvn spring-boot:run          # http://localhost:8080, reads ../.env
cd frontend && npm install && npm run dev  # http://localhost:5173
```

The code runner works with Docker only. To run student code in this setup, set `CODE_RUNNER_URL` to a Judge0 server.

Swagger is at `/api/docs` on either address.

## Problems and solutions

| What you see | What to do |
| --- | --- |
| "AI features are not set up yet" | The key of the chosen `AI_PROVIDER` is empty. Set it and restart the backend. |
| "The AI service did not accept the request" | The key or the model name is wrong. |
| "The code runner is not available right now" | Run `docker compose ps`. The `runner` line must say "Up". If not, look at `docker compose logs runner`. |
| Every submission fails with a compilation error | Only with a Judge0 server: the language numbers do not match it. |
| Sign-in does not last | `COOKIE_SECURE=true` needs HTTPS. Use `false` on localhost. |
| The administrator is missing | Both `ADMIN_EMAIL` and `ADMIN_PASSWORD` must be set before the backend starts. |
