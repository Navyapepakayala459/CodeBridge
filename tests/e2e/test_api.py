#!/usr/bin/env python3
"""Walks through the whole learning workflow over HTTP. Needs a running backend with fake_services.py behind it.

Run: python3 tests/e2e/test_api.py [http://localhost:8080]
"""
import http.cookiejar
import json
import sys
import unittest
import urllib.error
import urllib.request
import uuid

BASE = sys.argv.pop(1) if len(sys.argv) > 1 else "http://localhost:8080"
GOOD = "n = int(input())\na = list(map(int, input().split()))\nprint(max(a))\n"
WRONG = "n = int(input())\na = list(map(int, input().split()))\nbest = 0\nfor x in a:\n    best = max(best, x)\nprint(best)\n"


class Client:
    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.open = urllib.request.build_opener(urllib.request.ProxyHandler({}), urllib.request.HTTPCookieProcessor(self.jar)).open
        self.call("GET", "/api/auth/session")

    def call(self, method, path, body=None, csrf=True):
        request = urllib.request.Request(BASE + path, method=method, data=None if body is None else json.dumps(body).encode())
        request.add_header("Content-Type", "application/json")
        token = next((c.value for c in self.jar if c.name == "XSRF-TOKEN"), None)
        if token and csrf:
            request.add_header("X-XSRF-TOKEN", token)
        try:
            with self.open(request) as r:
                raw, status = r.read(), r.status
        except urllib.error.HTTPError as e:
            raw, status = e.read(), e.code
        try:
            return status, json.loads(raw) if raw else None
        except ValueError:
            return status, raw

    def ok(self, method, path, body=None):
        status, data = self.call(method, path, body)
        assert status < 300, f"{method} {path}: {status} {data}"
        return data

    @staticmethod
    def student():
        c = Client()
        c.email = f"s{uuid.uuid4().hex[:10]}@example.com"
        c.ok("POST", "/api/auth/register", {"displayName": "Asha", "email": c.email, "password": "correct-horse"})
        c.ok("GET", "/api/auth/session")
        return c

    def start(self, search="Peak Reading"):
        problem = self.ok("GET", f"/api/problems?search={search.replace(' ', '%20')}")["items"][0]
        return self.ok("POST", "/api/sessions", {"problemId": problem["id"]})


class Workflow(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.a = Client.student()
        cls.b = Client.student()

    def test_full_learning_path(self):
        c = self.a
        s = c.start()
        path = f"/api/sessions/{s['id']}"
        self.assertEqual("REASONING_REQUIRED", s["state"])
        self.assertEqual("CURATED", s["analysis"]["source"])
        self.assertNotIn("best = a[0]", json.dumps(s))
        self.assertGreater(s["problem"]["hiddenTestCount"], 3)

        # Coding is closed until the reasoning is checked.
        self.assertEqual(409, c.call("POST", path + "/code/submit", {"language": "PYTHON", "source": GOOD})[0])
        self.assertEqual(409, c.call("POST", path + "/exploratory")[0])
        self.assertEqual(409, c.call("POST", path + "/solution")[0])

        s = c.ok("POST", path + "/pseudocode", {"content": "1. best = 0\n2. for each reading, if it is larger, update best\n3. print best"})
        self.assertEqual("REVISION_REQUIRED", s["state"])
        self.assertEqual("STUDY_COUNTEREXAMPLE", s["nextAction"]["code"])
        e = s["attempts"][0]["evaluation"]
        self.assertEqual("NEEDS_REVISION", e["status"])
        # The AI claimed -8, but the reference solution proves that -4 is right.
        self.assertEqual("-4", e["counterexamples"][0]["expectedOutput"])
        self.assertEqual("VERIFIED", e["counterexamples"][0]["verification"])
        self.assertEqual("0", e["counterexamples"][0]["predictedOutput"])
        self.assertEqual("1. best = 0", e["errors"][0]["pseudocodeStep"])

        s = c.ok("POST", path + "/hints")
        s = c.ok("POST", path + "/hints")
        self.assertEqual([h["level"] for h in s["hints"]], sorted({h["level"] for h in s["hints"]}))

        s = c.ok("POST", path + "/pseudocode", {"content": "Take the first reading as best. Update it for every larger one. Print it."})
        self.assertEqual("IMPLEMENTATION_READY", s["state"])

        run = c.ok("POST", path + "/code/run", {"language": "PYTHON", "source": GOOD, "customInput": "2\n5 6\n"})
        self.assertEqual(("RAN", "6\n"), (run["verdict"], run["results"][0]["actualOutput"]))
        s = c.ok("POST", path + "/code/submit", {"language": "PYTHON", "source": WRONG})
        self.assertEqual("IMPLEMENTATION_READY", s["state"])
        hidden = [r for r in s["lastSubmission"]["results"] if r["kind"] == "HIDDEN"]
        self.assertTrue(hidden and all(r["input"] is None and r["expectedOutput"] is None and r["actualOutput"] is None for r in hidden))

        s = c.ok("POST", path + "/code/submit", {"language": "PYTHON", "source": GOOD})
        self.assertEqual("COMPLETED", s["state"])
        f = s["finalEvaluation"]
        self.assertEqual((100, 96), (f["passPercentage"], f["implementationScore"]))  # 70 + 12 + 13.5
        self.assertTrue(f["approachDiffers"] and not f["approachAcknowledged"])
        self.assertIsNotNone(f["slowestTestMs"])
        self.assertTrue(c.ok("POST", path + "/evaluation/acknowledge")["finalEvaluation"]["approachAcknowledged"])

        self.assertIn("best = a[0]", c.ok("POST", path + "/solution")["source"])
        self.assertEqual("PARTIAL", c.ok("POST", path + "/explanation", {"whyItWorks": "It keeps the best", "dataStructure": "list",
                         "edgeCases": "negatives", "complexity": "O(n)"})["understanding"])
        question = c.ok("GET", path + "/what-if")["questions"][0]
        self.assertEqual(1, len(c.ok("POST", path + "/what-if", {"question": question, "answer": "It would crash"})["answers"]))
        self.assertEqual(2, len(c.ok("POST", path + "/mentor", {"message": "Why is zero bad?"})))
        kinds = [i["kind"] for i in c.ok("GET", path + "/timeline")]
        self.assertEqual(["REASONING", "HINT", "HINT", "REASONING", "CODE", "SOLVED"], kinds)

        d = c.ok("GET", "/api/analytics/dashboard?timeZone=Asia/Kolkata")
        t = d["totals"]
        self.assertEqual((1, 1, 2, 50, 1), (t["attempted"], t["solved"], t["hintsUsed"], t["implementationAccuracy"], t["streakDays"]))
        self.assertEqual("INCORRECT_INITIALIZATION", d["mistakes"][0]["category"])
        self.assertEqual(1, d["mistakes"][0]["corrected"])
        self.assertNotIn(s["problem"]["id"], [r["problemId"] for r in d["recommendations"]])
        u = c.ok("GET", "/api/analytics/ai-usage")
        self.assertGreater(u["inputTokens"], 0)
        self.assertIsNone(u["estimatedCost"])
        self.assertEqual(b"%PDF", c.ok("GET", "/api/analytics/report?timeZone=Asia/Kolkata")[:4])
        self.assertEqual(1, c.ok("GET", "/api/problems?status=SOLVED")["total"])
        self.assertEqual("REASONING_REQUIRED", c.ok("POST", path + "/restart")["state"])

        # Another student can see none of it.
        for method, p, body in [("GET", "", None), ("POST", "/hints", None), ("GET", "/timeline", None),
                                ("GET", "/mentor", None), ("PUT", "/draft", {"pseudocode": "x"}), ("POST", "/solution", None)]:
            self.assertEqual(404, self.b.call(method, path + p, body)[0], p)

    def test_all_languages_and_verdicts(self):
        c = Client.student()
        s = c.start()
        path = f"/api/sessions/{s['id']}"
        c.ok("POST", path + "/pseudocode", {"content": "Start with the first reading and keep the larger one."})
        loop = "int n; {r}(n); int best; {r}(best); for (int i = 1; i < n; i++) {{ int x; {r}(x); if (x > best) best = x; }}"
        programs = {
            "C": "#include <stdio.h>\n#define R(v) scanf(\"%d\", &v)\nint main(){" + loop.format(r="R") + "printf(\"%d\\n\", best);}",
            "CPP": "#include <iostream>\n#define R(v) std::cin >> v\nint main(){" + loop.format(r="R") + "std::cout << best;}",
            "JAVA": "import java.util.*;\npublic class Main { public static void main(String[] z) { Scanner in = new Scanner(System.in); int n = in.nextInt(), best = in.nextInt(); while (--n > 0) best = Math.max(best, in.nextInt()); System.out.println(best); } }",
        }
        for language, source in programs.items():
            self.assertEqual("ACCEPTED", c.ok("POST", path + "/code/run", {"language": language, "source": source})["verdict"], language)
        for verdict, language, source in [("COMPILATION_ERROR", "C", "int main( {"), ("RUNTIME_ERROR", "PYTHON", "print(1 // 0)"),
                                          ("TIME_LIMIT_EXCEEDED", "PYTHON", "while True: pass"), ("WRONG_ANSWER", "PYTHON", "print(1)")]:
            self.assertEqual(verdict, c.ok("POST", path + "/code/run", {"language": language, "source": source})["verdict"])

    def test_custom_problem_asks_for_clarification(self):
        c = self.b
        p = c.ok("POST", "/api/problems/custom", {"title": "Sum", "topic": "MATHEMATICS", "difficulty": "EASY", "description": "Add them ???",
                 "inputFormat": "", "outputFormat": "", "constraints": "", "samples": [{"input": "1 2", "expectedOutput": "3"}]})
        s = c.ok("POST", "/api/sessions", {"problemId": p["id"]})
        self.assertEqual("PROBLEM_ANALYSIS", s["state"])
        path = f"/api/sessions/{s['id']}"
        s = c.ok("POST", path + "/analysis", {"clarification": ""})
        self.assertEqual("CLARIFY", s["nextAction"]["code"])
        s = c.ok("POST", path + "/analysis", {"clarification": "Yes, they can be negative."})
        self.assertEqual(("REASONING_REQUIRED", "AI"), (s["state"], s["analysis"]["source"]))
        s = c.ok("POST", path + "/pseudocode", {"content": "best = 0 then add both numbers"})
        x = s["attempts"][0]["evaluation"]["counterexamples"][0]
        self.assertEqual("UNVERIFIED", x["verification"])
        self.assertEqual(404, self.a.call("GET", f"/api/problems/{p['id']}")[0])

    def test_uncertain_result_opens_exploratory_mode(self):
        c = Client.student()
        s = c.start("Digit Total")
        path = f"/api/sessions/{s['id']}"
        s = c.ok("POST", path + "/pseudocode", {"content": "I am not sure, take digits and add them"})
        self.assertEqual("UNCERTAIN", s["attempts"][0]["evaluation"]["status"])
        s = c.ok("POST", path + "/exploratory")
        self.assertTrue(s["exploratory"] and s["state"] == "IMPLEMENTATION_READY")

    def test_security_rules(self):
        guest = Client()
        self.assertEqual(401, guest.call("GET", "/api/profile")[0])
        self.assertEqual(403, self.a.call("GET", "/api/admin/problems")[0])
        self.assertEqual(403, self.a.call("POST", "/api/sessions", {"problemId": 1}, csrf=False)[0])
        self.assertEqual(401, guest.call("POST", "/api/auth/login", {"email": self.a.email, "password": "wrong"})[0])
        self.assertEqual(409, guest.call("POST", "/api/auth/register", {"displayName": "x", "email": self.a.email.upper(), "password": "12345678"})[0])
        status, body = guest.call("POST", "/api/auth/register", {"displayName": "", "email": "bad", "password": "1"})
        self.assertEqual((400, {"displayName", "email", "password"}), (status, set(body["fields"])))
        self.assertEqual(0, self.a.ok("GET", "/api/problems?search=%25")["total"])
        c = Client.student()
        c.ok("POST", "/api/auth/logout")
        self.assertEqual(401, c.call("GET", "/api/profile")[0])

    def test_library_filters_and_bookmarks(self):
        c = self.b
        self.assertGreaterEqual(c.ok("GET", "/api/problems")["total"], 30)
        hard = c.ok("GET", "/api/problems?topic=QUEUES&difficulty=HARD")["items"]
        self.assertEqual(["Warmest Window"], [p["title"] for p in hard])
        c.ok("PUT", f"/api/problems/{hard[0]['id']}/bookmark")
        self.assertEqual(1, c.ok("GET", "/api/problems?status=BOOKMARKED")["total"])
        c.ok("DELETE", f"/api/problems/{hard[0]['id']}/bookmark")
        self.assertEqual(0, c.ok("GET", "/api/problems?status=BOOKMARKED")["total"])

    def test_administrator(self):
        admin = Client()
        admin.ok("POST", "/api/auth/login", {"email": "admin@example.com", "password": "admin-pass-1"})
        admin.ok("GET", "/api/auth/session")
        rows = admin.ok("GET", "/api/admin/problems")
        peak = admin.ok("GET", f"/api/admin/problems/{next(r['id'] for r in rows if r['slug'] == 'peak-reading')}")
        self.assertTrue(admin.ok("POST", f"/api/admin/problems/{peak['id']}/validate")["valid"])
        copy = dict(peak, id=None, slug=f"copy-{uuid.uuid4().hex[:8]}", published=False)
        copy["tests"] = [{"kind": "SAMPLE", "input": "1\n5\n", "expectedOutput": "6"}]
        created = admin.ok("POST", "/api/admin/problems", copy)
        self.assertFalse(admin.ok("POST", f"/api/admin/problems/{created['id']}/validate")["valid"])
        self.assertEqual(404, self.a.call("GET", f"/api/problems/{created['id']}")[0])
        admin.ok("PUT", f"/api/admin/problems/{created['id']}", dict(copy, title="Changed"))
        admin.ok("DELETE", f"/api/admin/problems/{created['id']}")

    def test_openapi_document(self):
        self.assertGreater(len(self.a.ok("GET", "/api/openapi")["paths"]), 30)


if __name__ == "__main__":
    unittest.main()
