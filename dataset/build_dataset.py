#!/usr/bin/env python3
"""Validate every problem and write the seed file that the backend loads.

For each test input this script
  1. runs the input validator, so the input obeys the stated constraints,
  2. runs the reference solution as a separate program, and
  3. compares the result with a second, independently written solution.
Any difference stops the build. Run: python3 dataset/build_dataset.py
"""
import importlib
import json
import pathlib
import random
import subprocess
import sys

HERE = pathlib.Path(__file__).parent
OUT = HERE.parent / "backend/src/main/resources/dataset/problems.json"
MODULES = ["arrays", "strings", "basics", "search_sort", "recursion_dp", "structures"]
RANDOM_TESTS = 4


def run(program, stdin):
    done = subprocess.run([sys.executable, "-c", program], input=stdin, capture_output=True, text=True, timeout=10)
    if done.returncode:
        raise SystemExit(f"program failed on {stdin!r}:\n{done.stderr}")
    return done.stdout


def clean(text):
    return "\n".join(line.rstrip() for line in text.rstrip().split("\n"))


def make_test(p, stdin, kind, expected=None):
    run(p["validate"], stdin)
    actual = clean(run(p["ref"], stdin))
    expected = clean(expected if expected is not None else p["check"](stdin))
    if actual != expected:
        raise SystemExit(f"{p['slug']}: reference gives {actual!r}, checker gives {expected!r} for {stdin!r}")
    return {"kind": kind, "input": stdin, "expectedOutput": actual}


def build(p):
    rng = random.Random(p["slug"])  # fixed seed, so every build gives the same file
    tests = [make_test(p, s, "SAMPLE") for s in p["samples"]]
    seen = set(p["samples"])
    generated = [p["gen"](rng) for _ in range(RANDOM_TESTS)] if p["gen"] else []
    for s in p["hidden"] + generated:
        if s not in seen:
            seen.add(s)
            tests.append(make_test(p, s, "HIDDEN"))
    for s, expected in p.get("trusted", []):  # too slow for the checker, known value instead
        tests.append(make_test(p, s, "HIDDEN", expected))
    return {
        "slug": p["slug"], "title": p["title"], "topic": p["topic"], "difficulty": p["difficulty"],
        "description": p["description"], "inputFormat": p["input_format"], "outputFormat": p["output_format"],
        "constraints": p["constraints"], "explanation": p["explanation"],
        "expectedTime": p["time"], "expectedSpace": p["space"], "objective": p["objective"],
        "concepts": p["concepts"], "edgeCases": p["edge_cases"], "dataStructures": p["data_structures"],
        "hints": p["hints"], "referenceSolution": p["ref"], "inputValidator": p["validate"], "tests": tests,
    }


def main():
    sys.path.insert(0, str(HERE))
    for name in MODULES:
        importlib.import_module(f"problems.{name}")
    from problems._common import PROBLEMS
    slugs = [p["slug"] for p in PROBLEMS]
    assert len(slugs) == len(set(slugs)), "duplicate slug"
    built = [build(p) for p in PROBLEMS]
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(built, indent=1, ensure_ascii=False) + "\n")
    print(f"{len(built)} problems, {sum(len(p['tests']) for p in built)} tests, {len({p['topic'] for p in built})} topics -> {OUT}")


if __name__ == "__main__":
    main()
