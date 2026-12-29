# API guide

The complete reference with all fields is in Swagger at `/api/docs`. This page shows the main calls with real examples.

## Rules for every call

- Requests and responses are JSON. Times are in UTC.
- Signing in sets the cookie `CODEBRIDGE_SESSION`. Scripts cannot read it.
- Every `POST`, `PUT` and `DELETE` needs the header `X-XSRF-TOKEN` with the value of the cookie `XSRF-TOKEN`. `GET /api/auth/session` sets this cookie. Call it again after signing in, because the token changes.
- Errors always look like this. `fields` names the form fields that need a correction.

```json
{ "code": "VALIDATION_FAILED", "message": "Please check the highlighted fields.", "fields": { "email": "must be a well-formed email address" } }
```

| Status | Meaning |
| --- | --- |
| 400 | The input is not valid |
| 401, 403 | Not signed in, or not allowed |
| 404 | It does not exist, or it belongs to someone else |
| 409 | The step does not fit the current learning stage |
| 429 | Too many requests |
| 503 | The AI or the code runner is not set up or not reachable |

## Endpoints

| Method and path | Purpose |
| --- | --- |
| `GET /api/auth/session` | Who is signed in |
| `POST /api/auth/register`, `/login`, `/logout` | Accounts |
| `GET, PUT /api/profile`, `PUT /api/profile/password` | Profile |
| `GET /api/problems`, `GET /api/problems/{id}` | Library with filters `topic`, `difficulty`, `search`, `status`, `mine`, `page`, `size` |
| `PUT, DELETE /api/problems/{id}/bookmark` | Bookmarks |
| `POST /api/problems/custom`, `DELETE /api/problems/custom/{id}` | Own problems |
| `POST /api/sessions`, `GET /api/sessions/{id}` | Start, continue or read a session |
| `PUT /api/sessions/{id}/draft` | Autosave |
| `POST /api/sessions/{id}/analysis` | Analyse the problem, or answer its questions |
| `POST /api/sessions/{id}/pseudocode` | Check the reasoning |
| `GET /api/sessions/{id}/counterexamples` | All counterexamples of a session |
| `POST /api/sessions/{id}/hints` | Next hint |
| `POST /api/sessions/{id}/exploratory` | Code before the reasoning is confirmed |
| `POST /api/sessions/{id}/code/run`, `/code/submit` | Run the examples, or all tests |
| `POST /api/sessions/{id}/evaluation`, `/evaluation/acknowledge` | Repeat the review, confirm a changed approach |
| `POST /api/sessions/{id}/solution`, `/restart` | Reference solution, practise again |
| `GET, POST /api/sessions/{id}/mentor` | Mentor chat |
| `GET, POST /api/sessions/{id}/explanation`, `/what-if` | Explain the solution, what-if questions |
| `GET /api/sessions/{id}/timeline` | How the reasoning developed |
| `GET /api/analytics`, `/dashboard`, `/mistakes`, `/recommendations`, `/ai-usage`, `/report` | Analytics |
| `GET, POST /api/admin/problems`, `GET, PUT, DELETE /api/admin/problems/{id}`, `POST .../{id}/validate` | Administration |

## Examples

### Register

`POST /api/auth/register`

```json
{ "displayName": "Asha", "email": "asha@example.com", "password": "correct-horse" }
```

`201 Created`

```json
{
  "id": 7, "email": "asha@example.com", "role": "STUDENT", "displayName": "Asha",
  "skillLevel": "BEGINNER", "preferredLanguage": "PYTHON", "learningGoal": "", "preferredTopics": []
}
```

### Start a problem

`POST /api/sessions` with `{ "problemId": 1 }` returns the session. Most later steps return it too. Shortened:

```json
{
  "id": 27, "state": "REASONING_REQUIRED",
  "nextAction": {
    "code": "WRITE_PSEUDOCODE", "title": "Write your approach",
    "message": "Explain in your own words or in pseudocode how you would solve this. No code yet."
  },
  "problem": { "id": 1, "title": "Peak Reading" }, "attempts": [], "hints": [], "lastSubmission": null, "finalEvaluation": null
}
```

### Check the reasoning

`POST /api/sessions/27/pseudocode`

```json
{ "content": "read n and the list\nbest = 0\nfor each number x\n    if x > best then best = x\nprint best" }
```

The session moves to `REVISION_REQUIRED`. The new entry in `attempts` contains this `evaluation`, shortened:

```json
{
  "status": "NEEDS_REVISION", "score": 62, "confidence": 90, "implementationReady": false,
  "parts": [{ "name": "Logic", "weight": 40, "score": 50, "meaning": "Is the main idea correct?" }],
  "errors": [{
    "category": "INCORRECT_INITIALIZATION", "categoryLabel": "Incorrect initialization", "severity": "HIGH",
    "pseudocodeStep": "best = 0", "description": "The starting value may be larger than every reading.",
    "guidance": "Which readings would never beat the starting value?"
  }],
  "counterexamples": [{
    "input": "3\n-8 -4 -10", "expectedOutput": "-4", "predictedOutput": "0", "pseudocodeStep": "best = 0",
    "verification": "VERIFIED", "verificationNote": "The expected output was produced by running the reference solution."
  }]
}
```

### Run code

`POST /api/sessions/27/code/run`

```json
{ "language": "PYTHON", "source": "print(input())", "customInput": "5" }
```

Leave out `customInput` to run the examples of the problem.

```json
{
  "id": 41, "kind": "RUN", "language": "PYTHON", "verdict": "RAN", "passed": 1, "total": 1, "compileOutput": "",
  "results": [{ "position": 1, "kind": "CUSTOM", "verdict": "RAN", "input": "5", "actualOutput": "5\n", "timeMs": 20, "memoryKb": 9000 }]
}
```

Hidden tests return only their verdict, time and memory. Their input and output are never sent.
