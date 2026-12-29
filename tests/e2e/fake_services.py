#!/usr/bin/env python3
"""Test doubles for Judge0 (port 9100) and the Anthropic API (port 9101). For automated tests only.

The Judge0 double really compiles and runs the submitted code, but WITHOUT a sandbox. Never expose it or use it for
real students. The AI double gives fixed answers, so tests do not need a key and cost nothing.
"""
import base64
import json
import subprocess
import sys
import tempfile
import threading
import time
import uuid
from concurrent.futures import ThreadPoolExecutor
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

RESULTS = {}
POOL = ThreadPoolExecutor(4)
LANGUAGES = {
    50: ("main.c", ["gcc", "-O2", "-o", "main", "main.c", "-lm"], ["./main"]),
    54: ("main.cpp", ["g++", "-O2", "-o", "main", "main.cpp"], ["./main"]),
    62: ("Main.java", ["javac", "Main.java"], ["java", "-Xmx200m", "Main"]),
    71: ("main.py", None, [sys.executable, "main.py"]),
}


def b64(text):
    return base64.b64encode(text.encode()).decode() if text else None


def unb64(text):
    return base64.b64decode(text or "").decode()


def finish(token, status, stdout="", stderr="", compile_output="", seconds=None):
    RESULTS[token] = {"token": token, "status_id": status, "stdout": b64(stdout), "stderr": b64(stderr),
                      "compile_output": b64(compile_output), "message": None,
                      "time": None if seconds is None else f"{seconds:.3f}", "memory": None if seconds is None else 9000}


def execute(token, job):
    name, build, run = LANGUAGES[job["language_id"]]
    with tempfile.TemporaryDirectory() as folder:
        (Path(folder) / name).write_text(unb64(job["source_code"]))
        if build:
            built = subprocess.run(build, cwd=folder, capture_output=True, text=True)
            if built.returncode:
                return finish(token, 6, compile_output=built.stderr)
        start = time.time()
        try:
            done = subprocess.run(run, cwd=folder, input=unb64(job["stdin"]), capture_output=True, text=True,
                                  timeout=job["cpu_time_limit"])
        except subprocess.TimeoutExpired:
            return finish(token, 5, seconds=job["cpu_time_limit"])
        noise = "\n".join(x for x in done.stderr.splitlines() if not x.startswith("Picked up"))
        finish(token, 3 if done.returncode == 0 else 11, done.stdout, noise, seconds=time.time() - start)


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"  # keeps connections open, like the real services

    def log_message(self, *args):
        pass

    def reply(self, code, body):
        data = json.dumps(body).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def body(self):
        return json.loads(self.rfile.read(int(self.headers["Content-Length"])))


class Judge0(Handler):
    def do_POST(self):
        tokens = []
        for job in self.body()["submissions"]:
            token = str(uuid.uuid4())
            RESULTS[token] = {"token": token, "status_id": 2}
            POOL.submit(execute, token, job)
            tokens.append({"token": token})
        self.reply(201, tokens)

    def do_GET(self):
        tokens = parse_qs(urlparse(self.path).query)["tokens"][0].split(",")
        self.reply(200, {"submissions": [RESULTS[t] for t in tokens]})


def evaluation(data):
    text = "\n".join(data["pseudocodeLines"]).lower()
    answer = {"logicScore": 95, "completenessScore": 90, "edgeCaseScore": 90, "dataStructureScore": 95, "terminationScore": 100,
              "confidence": 90, "strengths": ["You compare every reading once."], "errors": [], "missingRequirements": [],
              "counterexamples": [], "improvements": [], "nextAction": "Turn each step into code.",
              "limitations": "This is a reading of your text, not a proof."}
    if "previousAttemptLines" in data:
        answer["improvements"] = ["The starting value now comes from the data."]
    if "best = 0" in text:
        step = next(x for x in data["pseudocodeLines"] if "best = 0" in x.lower())
        answer.update(logicScore=50, completenessScore=80, edgeCaseScore=30, errors=[{
            "category": "INCORRECT_INITIALIZATION", "severity": "HIGH", "pseudocodeStep": step,
            "description": "The starting value may be larger than every reading.",
            "guidance": "Which readings would never beat the starting value?"}],
            counterexamples=[{"category": "INCORRECT_INITIALIZATION", "input": "3\n-8 -4 -10", "expectedOutput": "-8",
                              "predictedOutput": "0", "pseudocodeStep": step,
                              "explanation": "No reading is above the starting value, so it never changes.",
                              "guidance": "Consider what happens when all readings are negative."}],
            nextAction="Trace your steps with the counterexample.")
    if "not sure" in text:
        answer["confidence"] = 30
    return answer


def ai_answer(data, fields):
    if "logicScore" in fields:
        return evaluation(data)
    if "counterexamples" in fields:
        return {"counterexamples": []}
    if "hint" in fields:
        return {"hint": f"Level {data['requestedLevel']}: what do you know before you read the first value?"}
    if "reply" in fields:
        return {"reply": "Good question. What is the smallest reading you could get?"}
    if "readabilityScore" in fields:
        return {"readabilityScore": 80, "qualityScore": 90, "consistencyScore": 70, "approachDiffers": True,
                "consistencyNote": "You planned a loop but used a library function. Both are correct.",
                "estimatedTime": "O(n)", "estimatedSpace": "O(n)", "complexityNote": "Each value is read once.",
                "potentialIssues": [], "suggestions": ["Use a descriptive name instead of a."],
                "summary": "You practised choosing a safe starting value."}
    if "understanding" in fields:
        return {"understanding": "PARTIAL", "feedback": "The main idea is right. Say more about memory.", "gaps": ["Space complexity"]}
    vague = "???" in data["problem"]["description"] and not data["problem"]["clarificationsFromStudent"]
    return {"objective": "Add two numbers.", "inputAttributes": ["Two integers"], "outputRequirements": ["Their sum"],
            "constraints": [], "concepts": ["Addition"], "edgeCases": ["Negative numbers"], "dataStructures": [],
            "expectedComplexity": "O(1)", "needsClarification": vague,
            "clarifyingQuestions": ["Can the numbers be negative?"] if vague else []}


class Anthropic(Handler):
    def do_POST(self):
        request = self.body()
        prompt = request["messages"][0]["content"]
        text = prompt if isinstance(prompt, str) else prompt[0]["text"]
        data = json.JSONDecoder().raw_decode(text)[0]
        answer = ai_answer(data, request["output_config"]["format"]["schema"]["properties"])
        self.reply(200, {"id": "msg_test", "type": "message", "role": "assistant", "model": request["model"],
                         "content": [{"type": "text", "text": json.dumps(answer)}], "stop_reason": "end_turn", "stop_sequence": None,
                         "usage": {"input_tokens": len(text) // 4, "output_tokens": 200}})


if __name__ == "__main__":
    threading.Thread(target=ThreadingHTTPServer(("127.0.0.1", 9100), Judge0).serve_forever, daemon=True).start()
    print("Judge0 test double on 9100, AI test double on 9101", flush=True)
    ThreadingHTTPServer(("127.0.0.1", 9101), Anthropic).serve_forever()
