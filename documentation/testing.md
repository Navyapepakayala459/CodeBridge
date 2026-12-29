# Testing

| What | Command | Needs |
| --- | --- | --- |
| Dataset: 42 problems, 435 tests, each with two independent solutions | `python3 dataset/build_dataset.py` | Python 3 |
| Backend rules: scoring, states, hint levels, AI schemas, providers | `mvn test` in `backend` | Java 21 |
| Frontend logic: visualizer frames, line markers | `npm test` in `frontend` | Node.js |
| Code runner: four languages, limits and isolation | `docker compose exec runner python3 test_runner.py` | The app running in Docker |
| Complete workflow over HTTP | `python3 tests/e2e/test_api.py` | Running backend and stand-ins |
| Complete workflow in a browser | `npm run e2e` in `frontend` | Also a built frontend |

GitHub Actions runs all of them for each push to `main` and each pull request.

## Running the workflow tests

`tests/e2e/fake_services.py` stands in for the AI and the code runner, so the tests need no key and give the same result each time. It runs submitted programs directly on your computer without protection, so use it for these tests only.

```bash
python3 tests/e2e/fake_services.py          # terminal 1

cd backend && mvn -DskipTests package       # terminal 2
JUDGE0_BASE_URL=http://127.0.0.1:9100 ANTHROPIC_BASE_URL=http://127.0.0.1:9101 ANTHROPIC_API_KEY=test \
ADMIN_EMAIL=admin@example.com ADMIN_PASSWORD=admin-pass-1 java -jar target/codebridge.jar

python3 tests/e2e/test_api.py               # terminal 3
cd frontend && npx playwright install chromium && npm run build && npm run e2e
```

## What these tests do not show

The stand-in AI gives fixed answers. The quality of real feedback must be judged with a real key. A simple way: collect 20 to 30 pseudocode samples with known mistakes, submit them, and count how often the right mistake is found, how often correct pseudocode is rejected, and how many counterexamples are verified. Report the numbers that you measure.
