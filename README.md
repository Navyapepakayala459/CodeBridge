[README.md](https://github.com/user-attachments/files/36972348/README.md)
# CodeBridge

**An AI-powered agent for algorithmic reasoning and code learning.** Think. Reason. Code. Master.

Many beginners start typing code before they have a working idea. CodeBridge turns this around. A student first explains the approach in pseudocode. The agent checks the reasoning, shows an input that breaks it, and gives small hints. The code editor opens when the idea holds up, and the final review compares the code with the plan.

![The reasoning workspace](documentation/images/reasoning.png)

## What it does

| Stage | What happens |
| --- | --- |
| Understand | Objective, limits, concepts and edge cases of the problem. Unclear custom problems lead to questions first. |
| Reason | The student writes pseudocode. It is saved while typing. |
| Refine | A score with reasons, logical errors, counterexamples (verified or clearly marked as unverified), four hint levels, a Socratic mentor and a comparison of versions. |
| Implement | Java, Python, C or C++ in the Monaco editor. Programs run in a protected container against example and hidden tests. |
| Evaluate | Scores, measured time and memory, estimated complexity, a check of code against plan, "explain your solution" and what-if questions. |

Around this there is a dashboard, analytics with a PDF report, a mistake memory, rule-based recommendations, an algorithm visualizer, an AI usage page and problem management for administrators. The library has 42 original problems with 435 checked tests.

## Start with Docker

You need Docker with Compose.

```bash
cp .env.example .env      # set DB_PASSWORD, and ADMIN_EMAIL / ADMIN_PASSWORD for an administrator
docker compose up --build
```

Open <http://localhost:3000>. The database tables and the problems are created on the first start.

Running code works at once, without an account. The AI needs a key in `.env`:

| Service | Without it | How to set it |
| --- | --- | --- |
| AI provider | No reasoning check, mentor or code review. The problem analyses and hints of the library still work, and students can code in exploratory mode. | Set `AI_PROVIDER` and the key of that provider. |

[documentation/setup.md](documentation/setup.md) explains it step by step, and how to run the parts without Docker while you develop.

## Technology

- **Frontend:** React, TypeScript, Vite, Tailwind CSS, Monaco Editor, React Router, TanStack Query, Recharts, Lucide
- **Backend:** Java 21, Spring Boot (Web, Data JPA, Security, Validation), Maven, Swagger
- **Database:** PostgreSQL with Flyway migrations
- **AI:** Anthropic, Google Gemini or OpenAI behind one interface
- **Code execution:** own runner container with Java, Python, C and C++. A Judge0 server can be used instead.
- **Delivery:** Docker Compose, GitHub Actions

## Project structure

```
backend/          Spring Boot API, agent, database migrations
frontend/         React app and its browser tests (frontend/e2e)
dataset/          Problem sources and the script that checks them
runner/           Runs student programs in a container without network
tests/e2e/        API tests and stand-ins for the AI and the code runner
infrastructure/   Web server image and configuration
documentation/    Architecture, database, API, agent, security, testing
```

## Team and module ownership

| Member | Registration number | Module | Main folders |
| --- | --- | --- | --- |
| Parvataneni Nitya Santhoshi | 24B01A05C3 | AI agent, LLM integration, reasoning evaluation, adaptive hints | `backend/.../agent`, `backend/.../llm`, `backend/.../evaluation`, `resources/schemas` |
| Pepakayala Navya | 24B01A05C7 | Backend, REST APIs, authentication, database | `backend/.../auth`, `users`, `security`, `problems`, `learning`, `analytics`, `resources/db` |
| Narayana Kundana | 24B01A05B2 | Code execution, dataset, test cases, evaluation | `backend/.../execution`, `dataset/`, `tests/` |
| Muppidi Madhuri | 24B01A05A2 | Frontend, UI and UX, Monaco integration | `frontend/` |

Guide: Mr. P. Ramesh, Assistant Professor.

## Documentation

- [Setup and keys](documentation/setup.md)
- [Architecture](documentation/architecture.md)
- [Agent workflow and scoring](documentation/agent.md)
- [Database and ER diagram](documentation/database.md)
- [API guide with examples](documentation/api.md)
- [Security](documentation/security.md)
- [Testing](documentation/testing.md)
- [Dataset](dataset/README.md)

## Known limits

- AI feedback can be wrong. The app says so, keeps an "uncertain" result, and lets a student continue in exploratory mode.
- Complexity is estimated by the AI from the code. Time and memory are measured by the code runner.
- The visualizer shows five fixed algorithms. It does not trace the student's own code.
- Request limits are kept in memory, which is right for one backend server.
