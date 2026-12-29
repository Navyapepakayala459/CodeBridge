"""Searching and sorting."""
from bisect import bisect_left
from ._common import problem, arr, array_validator, read_arr

T = "assert len(rest) == 1 and -10**9 <= int(rest[0]) <= 10**9\n"


def _ship_ok(a, d, cap):
    days, load = 1, 0
    for x in a:
        if x > cap:
            return False
        if load + x > cap:
            days, load = days + 1, 0
        load += x
    return days <= d


problem(
    slug="find-the-locker", title="Find the Locker", topic="SEARCHING", difficulty="EASY",
    description="A corridor has n lockers in no particular order. Each has a number on it, and numbers can repeat. Find the position of the first locker that carries the number t. Positions start at 1.",
    input_format="The first line contains n. The second line contains n integers. The third line contains t.",
    output_format="Print the position of the first match, or -1 if there is none.",
    constraints="1 <= n <= 1000\n-10^9 <= number, t <= 10^9",
    explanation="The number 9 appears at positions 2 and 4, so the first position is 2.",
    time="O(n)", space="O(1)",
    objective="Find the first position of a value in an unordered list.",
    concepts=["Linear search", "Early exit"],
    edge_cases=["The number is missing", "The number appears several times", "It is in the first or last locker"],
    data_structures=["Array"],
    hints=["What should happen as soon as you find the number?",
           "Does your approach report the first match or the last one? Do positions start at 0 or 1?",
           "Walk from the first locker, stop at the first match, and print -1 only after every locker was checked."],
    ref="n = int(input())\na = list(map(int, input().split()))\nt = int(input())\nanswer = -1\nfor i in range(n):\n    if a[i] == t:\n        answer = i + 1\n        break\nprint(answer)\n",
    validate=array_validator(1, 1000, -10**9, 10**9, T),
    check=lambda s: (lambda a, t: str(a.index(t) + 1 if t in a else -1))(read_arr(s)[0], int(read_arr(s)[1][0])),
    gen=lambda r: arr([r.randint(1, 9) for _ in range(r.randint(1, 10))]) + f"{r.randint(1, 9)}\n",
    samples=[arr([4, 9, 2, 9]) + "9\n", arr([1, 2, 3]) + "7\n"],
    hidden=[arr([5]) + "5\n", arr([5]) + "4\n", arr([1, 2, 3]) + "3\n", arr([1, 2, 3]) + "1\n", arr([-1, 0, -1]) + "-1\n"],
)

problem(
    slug="first-page-of-word", title="First Page of a Word", topic="SEARCHING", difficulty="MEDIUM",
    description="An index lists n page numbers in non-decreasing order. The same page number can be listed more than once. Find the position of the first entry equal to t. Positions start at 1. Use the fact that the list is sorted.",
    input_format="The first line contains n. The second line contains n integers in non-decreasing order. The third line contains t.",
    output_format="Print the position of the first entry equal to t, or -1 if there is none.",
    constraints="1 <= n <= 1000\n-10^9 <= page, t <= 10^9",
    explanation="In 1 3 3 3 8 the first 3 is at position 2.",
    time="O(log n)", space="O(1)",
    objective="Find the first occurrence of a value in a sorted list with binary search.",
    concepts=["Binary search", "Search boundaries", "Loop invariants"],
    edge_cases=["The value repeats", "The value is missing", "The value is smaller or larger than everything", "Only one entry"],
    data_structures=["Sorted array"],
    hints=["If the middle entry is smaller than t, which half can you safely throw away?",
           "When the middle entry equals t, is it certain to be the first one?",
           "On a match, remember the position and keep searching the left half. Make sure the range shrinks every time."],
    ref="n = int(input())\na = list(map(int, input().split()))\nt = int(input())\nlow, high, answer = 0, n - 1, -1\nwhile low <= high:\n    mid = (low + high) // 2\n    if a[mid] >= t:\n        if a[mid] == t:\n            answer = mid + 1\n        high = mid - 1\n    else:\n        low = mid + 1\nprint(answer)\n",
    validate=array_validator(1, 1000, -10**9, 10**9, "assert a == sorted(a)\n" + T),
    check=lambda s: (lambda a, t: (lambda i: str(i + 1 if i < len(a) and a[i] == t else -1))(bisect_left(a, t)))(read_arr(s)[0], int(read_arr(s)[1][0])),
    gen=lambda r: arr(sorted(r.randint(1, 9) for _ in range(r.randint(1, 12)))) + f"{r.randint(1, 9)}\n",
    samples=[arr([1, 3, 3, 3, 8]) + "3\n", arr([2, 4, 6]) + "5\n"],
    hidden=[arr([7]) + "7\n", arr([7]) + "8\n", arr([2, 2, 2, 2]) + "2\n", arr([1, 2, 3]) + "0\n", arr([1, 2, 3, 9]) + "9\n"],
)

problem(
    slug="ferry-capacity", title="Ferry Capacity", topic="SEARCHING", difficulty="HARD",
    description="n parcels must cross a river in the given order. Each day the ferry makes one trip and carries the next few parcels, as long as their total weight is within its capacity. Find the smallest capacity that moves every parcel within d days.",
    input_format="The first line contains n. The second line contains the n weights in order. The third line contains d.",
    output_format="Print the smallest possible capacity.",
    constraints="1 <= n <= 1000\n1 <= weight <= 10^6\n1 <= d <= 1000",
    explanation="With capacity 9, the trips are 3 2 4, then 5, then 6 1, which takes 3 days. With 8 it takes more.",
    time="O(n log S) where S is the total weight", space="O(1)",
    objective="Find the smallest capacity that satisfies a limit on days.",
    concepts=["Binary search on the answer", "Greedy check"],
    edge_cases=["Only one day", "More days than parcels", "One very heavy parcel"],
    data_structures=["Array"],
    hints=["If a capacity works, does every larger capacity work too?",
           "What is the smallest capacity that could possibly work? Think about the heaviest parcel.",
           "Write a check that counts the days for one capacity. Then search between the heaviest parcel and the total weight."],
    ref="n = int(input())\na = list(map(int, input().split()))\nd = int(input())\n\ndef days_needed(capacity):\n    days, load = 1, 0\n    for w in a:\n        if load + w > capacity:\n            days += 1\n            load = 0\n        load += w\n    return days\n\nlow, high = max(a), sum(a)\nwhile low < high:\n    mid = (low + high) // 2\n    if days_needed(mid) <= d:\n        high = mid\n    else:\n        low = mid + 1\nprint(low)\n",
    validate=array_validator(1, 1000, 1, 10**6, "assert len(rest) == 1 and 1 <= int(rest[0]) <= 1000\n"),
    check=lambda s: (lambda a, d: str(next(c for c in range(1, sum(a) + 1) if _ship_ok(a, d, c))))(read_arr(s)[0], int(read_arr(s)[1][0])),
    gen=lambda r: arr([r.randint(1, 20) for _ in range(r.randint(1, 10))]) + f"{r.randint(1, 8)}\n",
    samples=[arr([3, 2, 4, 5, 6, 1]) + "3\n", arr([5, 5]) + "1\n"],
    hidden=[arr([7]) + "1\n", arr([1, 2, 3]) + "10\n", arr([1, 1, 1, 50, 1]) + "4\n", arr([10, 1, 10, 1]) + "2\n"],
)

problem(
    slug="evens-first", title="Evens First", topic="SORTING", difficulty="EASY",
    description="Rearrange n integers so that all even numbers come before all odd numbers. Inside each group the numbers must be in increasing order. Zero is even, and negative numbers can be even or odd.",
    input_format="The first line contains n. The second line contains n integers.",
    output_format="Print the rearranged numbers separated by spaces.",
    constraints="1 <= n <= 1000\n-10^6 <= value <= 10^6",
    explanation="The even numbers 2 4 8 come first, followed by the odd numbers 1 5.",
    time="O(n log n)", space="O(n)",
    objective="Sort numbers by parity first and by value second.",
    concepts=["Sorting with a rule", "Partitioning"],
    edge_cases=["Only even or only odd numbers", "Negative odd numbers", "Repeated values"],
    data_structures=["Array"],
    hints=["Can you split this into two smaller problems you already know?",
           "How does your language report the remainder of -3 divided by 2?",
           "Separate the numbers into two lists by parity, sort each one, and join them."],
    ref="n = int(input())\na = list(map(int, input().split()))\neven = sorted(x for x in a if x % 2 == 0)\nodd = sorted(x for x in a if x % 2 != 0)\nprint(*(even + odd))\n",
    validate=array_validator(1, 1000, -10**6, 10**6),
    check=lambda s: " ".join(map(str, sorted(read_arr(s)[0], key=lambda x: (x & 1, x)))),
    gen=lambda r: arr([r.randint(-20, 20) for _ in range(r.randint(1, 12))]),
    samples=[arr([5, 2, 8, 1, 4]), arr([-3, -2, 0, 7])],
    hidden=[arr([1]), arr([2, 2, 1, 1]), arr([-1, -3, -5]), arr([4, 2])],
)

problem(
    slug="merge-two-queues", title="Merge Two Sorted Lines", topic="SORTING", difficulty="EASY",
    description="Two lines of people are each sorted by height, shortest first. Join them into one line that is also sorted by height. Use the fact that both lines are already sorted. A line can be empty.",
    input_format="The first line contains n and m. The second line contains the n heights of the first line. The third line contains the m heights of the second line. When a count is 0 its line is blank.",
    output_format="Print the n + m heights in non-decreasing order.",
    constraints="0 <= n, m <= 1000\n1 <= n + m\n1 <= height <= 10^6",
    explanation="Taking the shorter person from the front each time gives 1 2 3 5 8.",
    time="O(n + m)", space="O(n + m)",
    objective="Merge two sorted lists into one sorted list.",
    concepts=["Two pointers", "Merging"],
    edge_cases=["One line is empty", "Everyone in one line is shorter", "Equal heights"],
    data_structures=["Array"],
    hints=["Which two people are the only candidates for the next place?",
           "What happens after one of the lines runs out?",
           "Keep one position in each line, take the smaller front value, then copy whatever is left over."],
    ref="import sys\nt = list(map(int, sys.stdin.read().split()))\nn, m = t[0], t[1]\na, b = t[2:2 + n], t[2 + n:]\ni = j = 0\nout = []\nwhile i < n and j < m:\n    if a[i] <= b[j]:\n        out.append(a[i])\n        i += 1\n    else:\n        out.append(b[j])\n        j += 1\nout += a[i:] + b[j:]\nprint(*out)\n",
    validate="import sys\nt = [int(x) for x in sys.stdin.read().split()]\nn, m = t[0], t[1]\nassert 0 <= n <= 1000 and 0 <= m <= 1000 and n + m >= 1 and len(t) == n + m + 2\na, b = t[2:2 + n], t[2 + n:]\nassert a == sorted(a) and b == sorted(b)\nassert all(1 <= x <= 10**6 for x in a + b)\n",
    check=lambda s: " ".join(map(str, sorted(map(int, s.split()[2:])))),
    gen=lambda r: (lambda a, b: f"{len(a)} {len(b)}\n{' '.join(map(str, a))}\n{' '.join(map(str, b))}\n")(sorted(r.randint(1, 30) for _ in range(r.randint(1, 8))), sorted(r.randint(1, 30) for _ in range(r.randint(0, 8)))),
    samples=["3 2\n1 3 8\n2 5\n", "0 2\n\n4 6\n"],
    hidden=["2 0\n1 1\n\n", "2 2\n1 2\n3 4\n", "2 2\n3 4\n1 2\n", "1 1\n5\n5\n"],
)

problem(
    slug="out-of-order-pairs", title="Out of Order Pairs", topic="SORTING", difficulty="HARD",
    description="In a list of n numbers, two positions i < j are out of order when the number at i is greater than the number at j. Count all such pairs. This tells you how far the list is from being sorted.",
    input_format="The first line contains n. The second line contains n integers.",
    output_format="Print the number of out of order pairs.",
    constraints="1 <= n <= 3000\n-10^9 <= value <= 10^9",
    explanation="In 3 1 2 the pairs (3, 1) and (3, 2) are out of order.",
    time="O(n log n)", space="O(n)",
    objective="Count inversions in a list.",
    concepts=["Merge sort", "Divide and conquer", "Counting while merging"],
    edge_cases=["Already sorted", "Sorted in reverse", "Equal values are not out of order", "Only one number"],
    data_structures=["Array"],
    hints=["Are two equal numbers out of order according to the definition?",
           "Checking every pair is correct but slow. Which sorting method compares two sorted halves?",
           "While merging, when a value from the right half is taken first, every value left in the left half forms a pair with it."],
    ref="n = int(input())\na = list(map(int, input().split()))\n\ndef count(v):\n    if len(v) < 2:\n        return v, 0\n    mid = len(v) // 2\n    left, x = count(v[:mid])\n    right, y = count(v[mid:])\n    merged, total, i, j = [], x + y, 0, 0\n    while i < len(left) and j < len(right):\n        if left[i] <= right[j]:\n            merged.append(left[i])\n            i += 1\n        else:\n            merged.append(right[j])\n            j += 1\n            total += len(left) - i\n    return merged + left[i:] + right[j:], total\n\nprint(count(a)[1])\n",
    validate=array_validator(1, 3000, -10**9, 10**9),
    check=lambda s: (lambda a: str(sum(a[i] > a[j] for i in range(len(a)) for j in range(i + 1, len(a)))))(read_arr(s)[0]),
    gen=lambda r: arr([r.randint(-9, 9) for _ in range(r.randint(2, 15))]),
    samples=[arr([3, 1, 2]), arr([1, 2, 2, 5])],
    hidden=[arr([1]), arr([5, 4, 3, 2, 1]), arr([2, 2, 2]), arr(list(range(400, 0, -1)))],
)
