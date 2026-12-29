"""CodeBridge code runner: compiles and runs student programs, each one in a sandbox.

It answers the part of the Judge0 API that the backend uses, so the backend can work with this runner or with a real
Judge0 server. It listens on a Unix socket only, because its container has no network at all. See
documentation/security.md for the complete list of protections.
"""
import base64
import itertools
import json
import os
import pathlib
import queue
import shutil
import signal
import socketserver
import subprocess
import sys
import tempfile
import threading
import time
import uuid
from concurrent.futures import ThreadPoolExecutor
from http.server import BaseHTTPRequestHandler
from urllib.parse import parse_qs, urlparse

SOCKET = pathlib.Path("/run/runner/runner.sock")
WORK = pathlib.Path("/work")
SANDBOX = "/usr/local/bin/sandbox"
WEB_SERVER_GROUP = 101  # nginx in the web container. Only this group may open the socket.

PARALLEL_RUNS = 3
PARALLEL_JOBS = 8
MAX_WAITING = 200
MAX_BODY = 20_000_000
KEEP_RESULTS_SECONDS = 600
COMPILE_CPU, COMPILE_WALL, COMPILE_MEMORY_KB, COMPILE_FILE_KB = 15, 30, 1_000_000, 32_000

# Status numbers of Judge0
IN_QUEUE, ACCEPTED, TIME_LIMIT, COMPILE_ERROR, OUTPUT_LIMIT, RUNTIME_ERROR, INTERNAL_ERROR = 1, 3, 5, 6, 8, 11, 13

JAVA = ["java", "-Xmx200m", "-Xss16m", "-XX:+UseSerialGC", "-XX:-UsePerfData", "-XX:MaxDirectMemorySize=16m", "-XX:-CreateCoredumpOnCrash", "-XX:ErrorFile=/dev/null"]
LANGUAGES = {
    50: ("C", "main.c", ["gcc", "-O2", "-std=c17", "-o", "main", "main.c", "-lm"], ["./main"]),
    54: ("C++", "main.cpp", ["g++", "-O2", "-std=c++17", "-o", "main", "main.cpp"], ["./main"]),
    62: ("Java", "Main.java", ["javac", "-J-Xmx256m", "-J-XX:+UseSerialGC", "-J-XX:-UsePerfData", "-proc:none", "-encoding", "UTF-8", "Main.java"], JAVA + ["Main"]),
    71: ("Python", "main.py", None, ["python3", "main.py"]),
}
# System users that exist only as numbers. Each running program has its own.
RUN_USERS, COMPILE_USERS, FIRST_GROUP = 10_000, 20_000, 30_000
WITHOUT_ADDRESS_LIMIT = {62}  # Java reserves much more address space than it uses

results = {}
lock = threading.Lock()
jobs = ThreadPoolExecutor(PARALLEL_JOBS)
groups = itertools.cycle(range(FIRST_GROUP, FIRST_GROUP + 10_000))
# A run takes a number from here and gives it back, so two runs never share a system user.
slots = queue.Queue()
for number in range(PARALLEL_RUNS):
    slots.put(number)


def encode(data):
    return base64.b64encode(data).decode() if data else None


def decode(text):
    return base64.b64decode(text or "")


def store(token, status, stdout=b"", stderr=b"", compile_output=b"", message=b"", cpu_ms=None, memory=None):
    with lock:
        results[token].update(status_id=status, stdout=encode(stdout), stderr=encode(stderr), message=encode(message),
                              compile_output=encode(compile_output), time=None if cpu_ms is None else f"{cpu_ms / 1000:.3f}", memory=memory)


def sandboxed(command, folder, private, stdin, first_uid, group, cpu, wall, memory_kb, file_kb):
    """Runs one command in the sandbox. Input and output are files in `private`, a folder that the command cannot open."""
    slot = slots.get()
    try:
        name = f"{private}/{uuid.uuid4().hex}"
        report_read, report_write = os.pipe()
        with os.fdopen(report_read) as report, open(f"{name}.in", "w+b") as source, \
                open(f"{name}.out", "w+b") as out, open(f"{name}.err", "w+b") as err:
            source.write(stdin)
            source.seek(0)
            args = map(str, [SANDBOX, report_write, first_uid + slot, group, cpu, wall, memory_kb, file_kb, *command])
            try:
                process = subprocess.Popen(list(args), cwd=folder, stdin=source, stdout=out, stderr=err, pass_fds=[report_write], env={})
            finally:
                os.close(report_write)
            line = report.read()
            process.wait()
            out.seek(0)
            err.seek(0)
            code, signal_number, timed_out, cpu_ms, memory = map(int, line.split())
            return code, signal_number, timed_out, cpu_ms, memory, out.read(), err.read()
    finally:
        slots.put(slot)


def run_test(token, job, language, folder, private, group):
    try:
        cpu, wall, memory_kb, file_kb = (int(job[k]) for k in ("cpu_time_limit", "wall_time_limit", "memory_limit", "max_file_size"))
        code, killed_by, timed_out, cpu_ms, memory, out, err = sandboxed(
            LANGUAGES[language][3], folder, private, decode(job.get("stdin")), RUN_USERS, group,
            cpu, wall, 0 if language in WITHOUT_ADDRESS_LIMIT else memory_kb, file_kb)
        message = b""
        if timed_out or killed_by == signal.SIGXCPU or (killed_by == signal.SIGKILL and cpu_ms >= cpu * 1000):
            status = TIME_LIMIT
        elif killed_by == signal.SIGXFSZ or max(len(out), len(err)) >= file_kb * 1024:
            status = OUTPUT_LIMIT
        elif killed_by:
            status, message = RUNTIME_ERROR, f"The program was stopped: {signal.strsignal(killed_by)}".encode()
        elif code:
            status, message = RUNTIME_ERROR, f"The program ended with exit code {code}".encode()
        else:
            status = ACCEPTED
        # The backend shows 20,000 characters at most.
        store(token, status, out[:100_000], err[:20_000], message=message, cpu_ms=cpu_ms, memory=memory)
    except Exception as error:  # a fault of the runner, so the student is not blamed
        print(f"run failed: {error!r}", file=sys.stderr, flush=True)
        store(token, INTERNAL_ERROR)


def run_job(tokens, submissions):
    """All submissions of a job have the same program, so it is compiled once."""
    folder = None
    try:
        language, source = submissions[0]["language_id"], submissions[0]["source_code"]
        _, file_name, compiler, _ = LANGUAGES[language]
        group = next(groups)
        # Only this job's group can enter `folder`, and only the server can enter `private`.
        folder = pathlib.Path(tempfile.mkdtemp(dir=WORK))
        os.chown(folder, 0, group)
        folder.chmod(0o710)
        program, private = folder / "program", folder / "private"
        private.mkdir(mode=0o700)
        program.mkdir(mode=0o755)
        (program / file_name).write_bytes(decode(source))
        if compiler:
            program.chmod(0o777)  # other users are stopped by `folder`
            code, killed_by, timed_out, _, _, out, err = sandboxed(
                compiler, program, private, b"", COMPILE_USERS, group, COMPILE_CPU, COMPILE_WALL,
                0 if language in WITHOUT_ADDRESS_LIMIT else COMPILE_MEMORY_KB, COMPILE_FILE_KB)
            program.chmod(0o755)
            os.chown(program, 0, 0)  # a running program cannot change its own files
            if code or killed_by or timed_out:
                text = b"The compiler needed too much time or memory." if killed_by or timed_out else out + err
                for token in tokens:
                    store(token, COMPILE_ERROR, compile_output=text[:20_000])
                return
        with ThreadPoolExecutor(PARALLEL_RUNS) as tests:
            for token, job in zip(tokens, submissions):
                tests.submit(run_test, token, job, language, program, private, group)
    except Exception as error:
        print(f"job failed: {error!r}", file=sys.stderr, flush=True)
        for token in tokens:
            store(token, INTERNAL_ERROR)
    finally:
        if folder:
            shutil.rmtree(folder, ignore_errors=True)


def accept(submissions):
    """Puts a batch in the queue and returns its tokens, or None when too much is waiting."""
    batches = {}
    now = time.monotonic()
    with lock:
        for token in [t for t, r in results.items() if now - r["created"] > KEEP_RESULTS_SECONDS]:
            del results[token]
        if sum(r["status_id"] == IN_QUEUE for r in results.values()) + len(submissions) > MAX_WAITING:
            return None
        tokens = []
        for submission in submissions:
            token = uuid.uuid4().hex
            tokens.append(token)
            results[token] = {"token": token, "status_id": IN_QUEUE, "created": now}
            batches.setdefault((submission["language_id"], submission["source_code"]), []).append((token, submission))
    for batch in batches.values():
        jobs.submit(run_job, [t for t, _ in batch], [s for _, s in batch])
    return tokens


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, *args):
        pass

    def reply(self, code, body):
        data = json.dumps(body).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        url = urlparse(self.path)
        if url.path == "/submissions/batch":
            tokens = parse_qs(url.query).get("tokens", [""])[0].split(",")
            with lock:
                found = [{k: v for k, v in results[t].items() if k != "created"} if t in results else None for t in tokens]
            self.reply(200, {"submissions": found})
        elif url.path == "/languages":
            self.reply(200, [{"id": number, "name": language[0]} for number, language in LANGUAGES.items()])
        else:
            self.reply(404, {"error": "not found"})

    def do_POST(self):
        size = int(self.headers.get("Content-Length") or 0)
        if urlparse(self.path).path != "/submissions/batch" or not 0 < size <= MAX_BODY:
            self.close_connection = True
            return self.reply(400, {"error": "bad request"})
        try:
            submissions = json.loads(self.rfile.read(size))["submissions"]
            if not submissions or any(s["language_id"] not in LANGUAGES or not s["source_code"] for s in submissions):
                raise ValueError("unknown language or empty program")
        except (ValueError, KeyError, TypeError) as error:
            return self.reply(422, {"error": str(error)})
        tokens = accept(submissions)
        if tokens is None:
            return self.reply(429, {"error": "too many programs are waiting"})
        self.reply(201, [{"token": t} for t in tokens])


class Server(socketserver.ThreadingMixIn, socketserver.UnixStreamServer):
    daemon_threads = True
    request_queue_size = 64


def main():
    for leftover in WORK.iterdir():
        shutil.rmtree(leftover, ignore_errors=True)
    SOCKET.unlink(missing_ok=True)
    os.chown(SOCKET.parent, 0, WEB_SERVER_GROUP)
    SOCKET.parent.chmod(0o750)
    server = Server(str(SOCKET), Handler)
    SOCKET.chmod(0o666)  # the folder above decides who can reach it
    print("Code runner is ready", flush=True)
    server.serve_forever()


if __name__ == "__main__":
    main()
