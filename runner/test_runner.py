"""Checks the runner from the inside: languages, limits and isolation.

Run while the app is running: docker compose exec runner python3 test_runner.py
"""
import base64
import http.client
import json
import socket
import time
import unittest

C, CPP, JAVA, PYTHON = 50, 54, 62, 71
OK, TIME, COMPILE, OUTPUT, RUNTIME = 3, 5, 6, 8, 11
SUM = {
    C: '#include <stdio.h>\nint main(){int a,b;scanf("%d %d",&a,&b);printf("%d\\n",a+b);}',
    CPP: '#include <iostream>\nint main(){int a,b;std::cin>>a>>b;std::cout<<a+b<<"\\n";}',
    JAVA: 'import java.util.*;\nclass Main{public static void main(String[] x){var s=new Scanner(System.in);System.out.println(s.nextInt()+s.nextInt());}}',
    PYTHON: "a, b = map(int, input().split())\nprint(a + b)",
}


class Connection(http.client.HTTPConnection):
    def connect(self):
        self.sock = socket.socket(socket.AF_UNIX)
        self.sock.connect("/run/runner/runner.sock")


def call(method, path, body=None):
    connection = Connection("runner")
    connection.request(method, path, None if body is None else json.dumps(body))
    response = connection.getresponse()
    try:
        return response.status, json.loads(response.read())
    finally:
        connection.close()


def run(language, source, *inputs, wall=10):
    jobs = [{"language_id": language, "source_code": base64.b64encode(source.encode()).decode(), "stdin": base64.b64encode(i.encode()).decode(),
             "cpu_time_limit": 3, "wall_time_limit": wall, "memory_limit": 256000, "max_file_size": 1024} for i in inputs or [""]]
    status, created = call("POST", "/submissions/batch", {"submissions": jobs})
    assert status == 201, created
    while True:
        answer = call("GET", "/submissions/batch?tokens=" + ",".join(c["token"] for c in created))[1]["submissions"]
        if all(a["status_id"] > 2 for a in answer):
            for a in answer:
                for key in ("stdout", "stderr", "compile_output", "message"):
                    a[key] = base64.b64decode(a[key] or "").decode(errors="replace")
            return answer
        time.sleep(0.05)


class Languages(unittest.TestCase):
    def test_every_language_gives_one_answer_for_each_input(self):
        for language, source in SUM.items():
            with self.subTest(language):
                answers = run(language, source, "1 2", "-5 3", "100 200", "0 0", "7 8")
                self.assertEqual(["3", "-2", "300", "0", "15"], [a["stdout"].strip() for a in answers], answers)
                self.assertTrue(all(a["memory"] > 0 and float(a["time"]) >= 0 for a in answers))

    def test_compiler_messages(self):
        for language in (C, CPP, JAVA):
            with self.subTest(language):
                answer = run(language, "this is not a program")[0]
                self.assertEqual(COMPILE, answer["status_id"])
                self.assertIn("error", answer["compile_output"])

    def test_deep_recursion_in_java(self):
        source = "class Main{static int f(int n){return n==0?0:1+f(n-1);}public static void main(String[] a){System.out.println(f(50000));}}"
        self.assertEqual("50000", run(JAVA, source)[0]["stdout"].strip())


class Limits(unittest.TestCase):
    def test_endless_loops(self):
        self.assertEqual(TIME, run(C, "int main(){for(volatile int i=0;;i++);}")[0]["status_id"])
        self.assertEqual(TIME, run(JAVA, "class Main{public static void main(String[] a){while(true);}}")[0]["status_id"])
        self.assertEqual(TIME, run(PYTHON, "import time\ntime.sleep(60)", wall=1)[0]["status_id"])

    def test_crashes(self):
        self.assertEqual(RUNTIME, run(C, "int main(){int *p=0;*p=1;}")[0]["status_id"])
        self.assertIn("ZeroDivisionError", run(PYTHON, "print(1 // 0)")[0]["stderr"])

    def test_memory(self):
        self.assertIn("MemoryError", run(PYTHON, "a = bytearray(10**9)")[0]["stderr"])
        self.assertIn("bad_alloc", run(CPP, "#include <vector>\nint main(){std::vector<int> v(500000000,1);return v[5];}")[0]["stderr"])
        self.assertIn("OutOfMemoryError", run(JAVA, "class Main{public static void main(String[] a){long[] b=new long[100000000];}}")[0]["stderr"])

    def test_too_much_output(self):
        self.assertEqual(OUTPUT, run(PYTHON, "while True: print('x' * 1000)")[0]["status_id"])
        self.assertEqual(OUTPUT, run(C, '#include <stdio.h>\nint main(){for(;;)puts("xxxxxxxxxxxxxxxxxxxx");}')[0]["status_id"])

    def test_many_processes_do_not_stop_the_runner(self):
        run(C, "#include <unistd.h>\nint main(){for(;;)fork();}", wall=2)
        self.assertEqual("3", run(PYTHON, SUM[PYTHON], "1 2")[0]["stdout"].strip())

    def test_nothing_keeps_running_after_the_end(self):
        run(PYTHON, "import os, time\nif os.fork() == 0:\n    os.setsid()\n    time.sleep(600)")
        listing = run(PYTHON, "import os\nprint(sum(open(f'/proc/{p}/cmdline').read().startswith('python3\\0main') for p in os.listdir('/proc') if p.isdigit()))")
        self.assertEqual("1", listing[0]["stdout"].strip(), listing)


class Isolation(unittest.TestCase):
    def python(self, source):
        answer = run(PYTHON, source)[0]
        self.assertEqual(OK, answer["status_id"], answer)
        return answer["stdout"].strip()

    def test_no_network(self):
        self.assertEqual("['lo']", self.python("import socket\nprint([n for _, n in socket.if_nameindex()])"))

    def test_no_rights_and_no_settings(self):
        self.assertNotIn("0", self.python("import os\nprint(os.getuid() // 10000, os.getgroups() or 'none')").split())
        self.assertEqual("0000000000000000", self.python("print(next(l for l in open('/proc/self/status') if l.startswith('CapEff')).split()[1])"))
        self.assertEqual("['HOME', 'LANG', 'PATH', 'PYTHONDONTWRITEBYTECODE', 'TMPDIR']", self.python("import os\nprint(sorted(k for k in os.environ if k != 'LC_CTYPE'))"))

    def test_private_places_are_closed(self):
        self.assertEqual("closed closed closed closed", self.python("""
import os, socket
def closed(action):
    try:
        action()
        return "open"
    except OSError:
        return "closed"
print(closed(lambda: os.listdir("/work")), closed(lambda: os.listdir("../private")), closed(lambda: open("/proc/1/environ").read()),
      closed(lambda: socket.socket(socket.AF_UNIX).connect("/run/runner/runner.sock")))"""))

    def test_nothing_can_be_written(self):
        self.assertEqual("[]", self.python("""
import os
found = []
for folder, _, _ in os.walk("/"):
    if folder.startswith(("/proc", "/sys")):
        continue
    if os.access(folder, os.W_OK):
        found.append(folder)
if os.access(".", os.W_OK) or os.access("main.py", os.W_OK):
    found.append("own folder")
print([f for f in found if f != "/dev/mqueue"])"""))

    def test_no_shared_memory(self):
        self.assertEqual("-1", self.python("import ctypes\nprint(ctypes.CDLL(None).shmget(1234, 4096, 0o1666))"))


if __name__ == "__main__":
    unittest.main(verbosity=2)
