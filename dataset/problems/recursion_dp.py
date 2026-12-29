"""Recursion and basic dynamic programming."""
from functools import lru_cache
from itertools import combinations, product
from ._common import problem, arr, array_validator, ints_validator, read_arr


def _hanoi_check(s):
    """Independent iterative solution: legal move between peg pairs in a fixed cycle."""
    n = int(s)
    pegs = {"A": list(range(n, 0, -1)), "B": [], "C": []}
    cycle = [("A", "C"), ("A", "B"), ("B", "C")] if n % 2 else [("A", "B"), ("A", "C"), ("B", "C")]
    out = []
    for i in range(2 ** n - 1):
        x, y = cycle[i % 3]
        if not pegs[x] or (pegs[y] and pegs[y][-1] < pegs[x][-1]):
            x, y = y, x
        pegs[y].append(pegs[x].pop())
        out.append(f"{x} {y}")
    return "\n".join([str(len(out))] + out)


def _balanced(p):
    d = 0
    for c in p:
        d += 1 if c == "(" else -1
        if d < 0:
            return False
    return d == 0


def _coins(s):
    a, rest = read_arr(s)
    seen, frontier, steps, t = {0}, {0}, 0, int(rest[0])
    while frontier:
        if t in seen:
            return str(steps)
        frontier = {f + c for f in frontier for c in a if f + c <= t} - seen
        seen |= frontier
        steps += 1
    return str(steps) if t in seen else "-1"


def _lcs(s):
    x, y = s.split()

    @lru_cache(None)
    def go(i, j):
        if i == len(x) or j == len(y):
            return 0
        return 1 + go(i + 1, j + 1) if x[i] == y[j] else max(go(i + 1, j), go(i, j + 1))
    return str(go(0, 0))


problem(
    slug="tower-moves", title="Tower Moves", topic="RECURSION", difficulty="MEDIUM",
    description="Peg A holds n discs, the largest at the bottom. Move the whole tower to peg C, using peg B as a helper. You may move one disc at a time and may never place a larger disc on a smaller one. Print the shortest list of moves.",
    input_format="One integer n.",
    output_format="First print the number of moves. Then print each move on its own line as the peg you take from and the peg you move to, for example 'A C'.",
    constraints="1 <= n <= 8",
    explanation="With 2 discs: move the small disc A to B, the large disc A to C, then the small disc B to C.",
    time="O(2^n)", space="O(n)",
    objective="List the moves that solve the Tower of Hanoi.",
    concepts=["Recursion", "Base case", "Breaking a problem into smaller copies"],
    edge_cases=["Only one disc", "The roles of the pegs change in each smaller problem"],
    data_structures=["Call stack"],
    hints=["What must be true about the smaller discs before the largest disc can move?",
           "What is the smallest tower, and what does your recursion do with it?",
           "Move n - 1 discs to the helper peg, move the largest disc, then move the n - 1 discs on top of it."],
    ref="n = int(input())\nmoves = []\n\ndef move(k, source, target, helper):\n    if k == 0:\n        return\n    move(k - 1, source, helper, target)\n    moves.append(source + ' ' + target)\n    move(k - 1, helper, target, source)\n\nmove(n, 'A', 'C', 'B')\nprint(len(moves))\nprint('\\n'.join(moves))\n",
    validate=ints_validator((1, 8)),
    check=_hanoi_check, gen=None,
    samples=["2\n", "1\n"], hidden=["3\n", "4\n", "5\n", "8\n"],
)

problem(
    slug="gift-box-choices", title="Gift Box Choices", topic="RECURSION", difficulty="MEDIUM",
    description="You have n gifts with different or equal prices. Count in how many ways you can choose some of them, possibly none, so that the total price is exactly t. Two gifts with the same price are still different gifts.",
    input_format="The first line contains n. The second line contains n prices. The third line contains t.",
    output_format="Print the number of ways.",
    constraints="1 <= n <= 15\n0 <= price <= 1000\n0 <= t <= 15000",
    explanation="With prices 1 2 3 and a target of 3, you can choose {3} or {1, 2}.",
    time="O(2^n)", space="O(n)",
    objective="Count subsets whose sum equals a target.",
    concepts=["Recursion", "Take or skip decisions", "Base case"],
    edge_cases=["The target is 0", "A gift costs 0", "Repeated prices", "No choice works"],
    data_structures=["Call stack"],
    hints=["For one single gift, what are the only two things you can do?",
           "When is a choice finished: when the total is reached, or when every gift was considered?",
           "At each gift add the ways when you take it and the ways when you skip it. Only judge the total after the last gift."],
    ref="n = int(input())\na = list(map(int, input().split()))\nt = int(input())\n\ndef ways(i, left):\n    if i == n:\n        return 1 if left == 0 else 0\n    return ways(i + 1, left) + ways(i + 1, left - a[i])\n\nprint(ways(0, t))\n",
    validate=array_validator(1, 15, 0, 1000, "assert len(rest) == 1 and 0 <= int(rest[0]) <= 15000\n"),
    check=lambda s: (lambda a, t: str(sum(sum(c) == t for k in range(len(a) + 1) for c in combinations(a, k))))(read_arr(s)[0], int(read_arr(s)[1][0])),
    gen=lambda r: arr([r.randint(0, 6) for _ in range(r.randint(1, 10))]) + f"{r.randint(0, 15)}\n",
    samples=[arr([1, 2, 3]) + "3\n", arr([2, 4]) + "5\n"],
    hidden=[arr([1]) + "0\n", arr([0, 0]) + "0\n", arr([0, 3]) + "3\n", arr([5, 5, 5]) + "10\n"],
)

problem(
    slug="bracket-builder", title="Bracket Builder", topic="RECURSION", difficulty="HARD",
    description="Print every correct arrangement of n pairs of round brackets. In a correct arrangement every closing bracket has a matching opening bracket before it. Print them in dictionary order, where '(' comes before ')'.",
    input_format="One integer n.",
    output_format="Print each arrangement on its own line in dictionary order.",
    constraints="1 <= n <= 7",
    explanation="With 2 pairs the arrangements are (()) and ()().",
    time="O(4^n / sqrt(n))", space="O(n)",
    objective="Generate all balanced bracket sequences of a given size.",
    concepts=["Backtracking", "Pruning invalid choices", "Base case"],
    edge_cases=["Only one pair", "A closing bracket must never come too early"],
    data_structures=["Call stack", "String"],
    hints=["When you are part way through an arrangement, when are you allowed to add ')'?",
           "Does your approach create wrong arrangements and remove them later, or avoid them from the start?",
           "Track how many brackets are open and closed. Try '(' first while any are left, then ')' if it has a partner."],
    ref="n = int(input())\n\ndef build(text, opened, closed):\n    if closed == n:\n        print(text)\n        return\n    if opened < n:\n        build(text + '(', opened + 1, closed)\n    if closed < opened:\n        build(text + ')', opened, closed + 1)\n\nbuild('', 0, 0)\n",
    validate=ints_validator((1, 7)),
    check=lambda s: "\n".join("".join(p) for p in product("()", repeat=2 * int(s)) if _balanced(p)), gen=None,
    samples=["2\n", "1\n"], hidden=["3\n", "4\n", "5\n", "7\n"],
)

problem(
    slug="stair-steps", title="Ways to Climb", topic="DYNAMIC_PROGRAMMING", difficulty="EASY",
    description="A staircase has n steps. You climb 1 or 2 steps at a time. Count the different ways to reach the top.",
    input_format="One integer n.",
    output_format="Print the number of ways.",
    constraints="1 <= n <= 80",
    explanation="For 3 steps the ways are 1+1+1, 1+2 and 2+1.",
    time="O(n)", space="O(1)",
    objective="Count ordered ways to write n as a sum of 1s and 2s.",
    concepts=["Dynamic programming", "Reusing smaller answers", "Base cases"],
    edge_cases=["n is 1", "n is 2", "The answer needs 64 bits for large n"],
    data_structures=["Array"],
    hints=["Just before the last move, which steps could you be standing on?",
           "What are the answers for 1 step and for 2 steps? Does your rule give them correctly?",
           "The ways to reach a step are the ways to reach the step below plus the ways to reach the one below that."],
    ref="n = int(input())\nprevious, current = 1, 1\nfor _ in range(n - 1):\n    previous, current = current, previous + current\nprint(current)\n",
    validate=ints_validator((1, 80)),
    check=lambda s: str(sum(__import__("math").comb(int(s) - k, k) for k in range(int(s) // 2 + 1))),
    gen=lambda r: f"{r.randint(4, 60)}\n",
    samples=["3\n", "1\n"], hidden=["2\n", "5\n", "45\n", "80\n"],
)

problem(
    slug="fewest-coins", title="Fewest Coins", topic="DYNAMIC_PROGRAMMING", difficulty="MEDIUM",
    description="A machine has n kinds of coins and an unlimited supply of each. Pay exactly t using as few coins as possible.",
    input_format="The first line contains n. The second line contains the n coin values. The third line contains t.",
    output_format="Print the smallest number of coins, or -1 if the amount cannot be paid exactly.",
    constraints="1 <= n <= 20\n1 <= coin value <= 1000\n0 <= t <= 5000",
    explanation="For 6 with coins 1, 3 and 4, two coins of 3 are enough. Taking the largest coin first would need three.",
    time="O(n * t)", space="O(t)",
    objective="Find the minimum number of coins that sum to an amount.",
    concepts=["Dynamic programming", "Why greedy can fail"],
    edge_cases=["The amount is 0", "The amount cannot be paid", "Taking the largest coin first is not optimal"],
    data_structures=["Array"],
    hints=["Does always taking the largest coin give the best answer? Try 6 with coins 1, 3 and 4.",
           "How does your approach mark an amount that cannot be paid at all?",
           "Work out the best answer for every amount from 0 to t. Each one looks back by the value of one coin."],
    ref="n = int(input())\ncoins = list(map(int, input().split()))\nt = int(input())\nbig = t + 1\nbest = [0] + [big] * t\nfor amount in range(1, t + 1):\n    for c in coins:\n        if c <= amount and best[amount - c] + 1 < best[amount]:\n            best[amount] = best[amount - c] + 1\nprint(best[t] if best[t] < big else -1)\n",
    validate=array_validator(1, 20, 1, 1000, "assert len(rest) == 1 and 0 <= int(rest[0]) <= 5000\n"),
    check=_coins,
    gen=lambda r: arr([r.randint(2, 12) for _ in range(r.randint(1, 4))]) + f"{r.randint(0, 60)}\n",
    samples=[arr([1, 3, 4]) + "6\n", arr([5, 10]) + "3\n"],
    hidden=[arr([2]) + "0\n", arr([7]) + "7\n", arr([2, 5]) + "1\n", arr([1, 5, 11]) + "15\n", arr([1]) + "5000\n"],
)

problem(
    slug="no-neighbour-stalls", title="No Neighbouring Stalls", topic="DYNAMIC_PROGRAMMING", difficulty="MEDIUM",
    description="A street has n food stalls in a row and each offers a number of reward points. You may visit any stalls you like, but never two that are next to each other. Find the most points you can collect.",
    input_format="The first line contains n. The second line contains n integers.",
    output_format="Print the largest total.",
    constraints="1 <= n <= 1000\n0 <= points <= 10^6",
    explanation="Visiting the first and third stalls gives 6 + 7 = 13.",
    time="O(n)", space="O(1)",
    objective="Find the maximum sum of values with no two adjacent.",
    concepts=["Dynamic programming", "Take or skip decisions"],
    edge_cases=["Only one stall", "Two stalls", "The best choice skips two stalls in a row"],
    data_structures=["Array"],
    hints=["If you visit the last stall, which stall is ruled out?",
           "Is choosing all odd or all even positions always best? Try 9 1 1 9.",
           "For each stall compare skipping it with taking it plus the best total up to two stalls earlier."],
    ref="n = int(input())\na = list(map(int, input().split()))\nskip, take = 0, 0\nfor x in a:\n    skip, take = max(skip, take), skip + x\nprint(max(skip, take))\n",
    validate=array_validator(1, 1000, 0, 10**6),
    check=lambda s: (lambda a: str(max(sum(a[i] for i in range(len(a)) if m >> i & 1) for m in range(1 << len(a)) if not m & m >> 1)))(read_arr(s)[0]),
    gen=lambda r: arr([r.randint(0, 20) for _ in range(r.randint(1, 11))]),
    samples=[arr([6, 5, 7, 2]), arr([9, 1, 1, 9])],
    hidden=[arr([4]), arr([1, 2]), arr([0, 0, 0]), arr([5, 5, 5, 5, 5])],
)

problem(
    slug="shared-trail", title="Shared Trail", topic="DYNAMIC_PROGRAMMING", difficulty="HARD",
    description="Two hikers each wrote down the landmarks they passed as a word, one letter per landmark. Find the length of the longest sequence of landmarks that both passed in the same order. Other landmarks may appear in between.",
    input_format="Two lines, each with one word of lowercase letters.",
    output_format="Print the length of the longest shared sequence.",
    constraints="1 <= length of each word <= 500",
    explanation="'abcde' and 'ace' share 'ace'.",
    time="O(n * m)", space="O(n * m)",
    objective="Find the length of the longest common subsequence.",
    concepts=["Dynamic programming", "Two-dimensional table"],
    edge_cases=["Nothing in common", "The words are equal", "Repeated letters"],
    data_structures=["2D array"],
    hints=["If both words end with the same letter, what does that say about the answer?",
           "The shared letters do not need to be next to each other. Does your approach allow gaps?",
           "Fill a table for every pair of prefixes. On equal letters extend the diagonal, otherwise take the better neighbour."],
    ref="x = input().strip()\ny = input().strip()\nprevious = [0] * (len(y) + 1)\nfor c in x:\n    row = [0]\n    for j, d in enumerate(y, 1):\n        row.append(previous[j - 1] + 1 if c == d else max(previous[j], row[j - 1]))\n    previous = row\nprint(previous[-1])\n",
    validate="import sys\nw = sys.stdin.read().split()\nassert len(w) == 2 and all(1 <= len(x) <= 500 and all('a' <= c <= 'z' for c in x) for x in w)\n",
    check=_lcs,
    gen=lambda r: "".join("".join(r.choice("abcd") for _ in range(r.randint(1, 12))) + "\n" for _ in range(2)),
    samples=["abcde\nace\n", "abc\nxyz\n"],
    hidden=["a\na\n", "aaaa\naa\n", "abcba\nabcba\n", "ab\nba\n"],
)
