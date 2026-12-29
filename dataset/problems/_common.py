"""Helpers shared by the problem files. Keep reference programs Python 3.8 compatible."""

PROBLEMS = []


def problem(**fields):
    """Register one problem. See dataset/README.md for the meaning of each field."""
    PROBLEMS.append(fields)


def arr(values):
    """Format a list as the usual two-line input: count, then the values."""
    return f"{len(values)}\n{' '.join(map(str, values))}\n"


def array_validator(min_n, max_n, lo, hi, extra=""):
    """Program that fails (non-zero exit) when stdin is not 'n' followed by n integers in range.

    `extra` may use t (all tokens), n, a and rest (tokens after the array).
    """
    return (
        "import sys\n"
        "t = sys.stdin.read().split()\n"
        "n = int(t[0])\n"
        "a = [int(x) for x in t[1:n + 1]]\n"
        "rest = t[n + 1:]\n"
        f"assert {min_n} <= n <= {max_n} and len(a) == n\n"
        f"assert all({lo} <= x <= {hi} for x in a)\n"
        + (extra if extra else "assert not rest\n")
    )


def ints_validator(*ranges, extra=""):
    """Program that checks stdin is exactly len(ranges) integers, each inside its range."""
    checks = "".join(f"assert {lo} <= v[{i}] <= {hi}\n" for i, (lo, hi) in enumerate(ranges))
    return (
        "import sys\n"
        "v = [int(x) for x in sys.stdin.read().split()]\n"
        f"assert len(v) == {len(ranges)}\n" + checks + extra
    )


def read_arr(text):
    t = text.split()
    n = int(t[0])
    return [int(x) for x in t[1:n + 1]], t[n + 1:]
