"""Hashing, stacks, queues and linked lists."""
from collections import Counter
from ._common import problem, arr, array_validator, ints_validator, read_arr

LOWER = "import sys\nw = sys.stdin.read().split()\nassert len(w) == 1 and 1 <= len(w[0]) <= 1000 and all('a' <= c <= 'z' for c in w[0])\n"
ONE = "assert len(rest) == 1 and {} <= int(rest[0]) <= {}\n"


def word(r, letters, hi):
    return "".join(r.choice(letters) for _ in range(r.randint(1, hi))) + "\n"


def _brackets(s):
    s = s.strip()
    while True:
        t = s.replace("()", "").replace("[]", "").replace("{}", "")
        if t == s:
            return "NO" if s else "YES"
        s = t


def _rpn_gen(r):
    def expr(d):
        if d == 0 or r.random() < .3:
            return [str(r.randint(-9, 9))]
        return expr(d - 1) + expr(d - 1) + [r.choice("+-*")]
    e = expr(3)
    return f"{len(e)}\n{' '.join(e)}\n"


def _rpn_check(s):
    t = s.split()[1:]
    while len(t) > 1:
        i = next(i for i, x in enumerate(t) if x in "+-*")
        x, y = int(t[i - 2]), int(t[i - 1])
        t[i - 2:i + 1] = [str({"+": x + y, "-": x - y, "*": x * y}[t[i]])]
    return str(int(t[0]))


def _tickets(s):
    a, rest = read_arr(s)
    p = int(rest[0]) - 1
    return str(sum(min(x, a[p] if i <= p else a[p] - 1) for i, x in enumerate(a)))


def _circle(s):
    n, k = map(int, s.split())
    pos = 0
    for size in range(2, n + 1):
        pos = (pos + k) % size
    return str(pos + 1)


def _loop(s):
    a, _ = read_arr(s)
    node = 1
    for _ in range(len(a) + 1):
        if node == 0:
            return "NO"
        node = a[node - 1]
    return "YES"


def _next_greater(s):
    a, _ = read_arr(s)
    return " ".join(str(next((y for y in a[i + 1:] if y > x), -1)) for i, x in enumerate(a))


def _groups(a, k):
    out = []
    for i in range(0, len(a), k):
        out += a[i:i + k][::-1] if len(a) - i >= k else a[i:]
    return out


problem(
    slug="first-lonely-letter", title="First Lonely Letter", topic="HASHING", difficulty="EASY",
    description="Find the first letter in a word that appears exactly once.",
    input_format="One line with a word of lowercase letters.",
    output_format="Print the letter, or NONE if every letter repeats.",
    constraints="1 <= length <= 1000",
    explanation="In 'level' the letters l and e appear twice. The letter v appears once.",
    time="O(n)", space="O(1)",
    objective="Find the first character with a frequency of one.",
    concepts=["Frequency counting", "Two passes over the data"],
    edge_cases=["Every letter repeats", "Only one letter", "The lonely letter is last"],
    data_structures=["Hash map", "Array of 26 counts"],
    hints=["Can you know that a letter is lonely before you have seen the whole word?",
           "After counting, are you checking letters in the order of the word or in alphabetical order?",
           "Count every letter in one pass. Then walk through the word again and stop at the first count of one."],
    ref="s = input().strip()\ncount = {}\nfor c in s:\n    count[c] = count.get(c, 0) + 1\nanswer = 'NONE'\nfor c in s:\n    if count[c] == 1:\n        answer = c\n        break\nprint(answer)\n",
    validate=LOWER, check=lambda s: next((c for c in s.strip() if s.count(c) == 1), "NONE"),
    gen=lambda r: word(r, "abcde", 10), samples=["level\n", "aabb\n"],
    hidden=["z\n", "aab\n", "ba\n", "zzy\n", "abcabc\n"],
)

problem(
    slug="pair-for-the-price", title="Pair for the Price", topic="HASHING", difficulty="MEDIUM",
    description="A shop has n items. You have a voucher worth exactly t and want two different items whose prices add up to t. Count how many pairs of positions i < j work.",
    input_format="The first line contains n. The second line contains n prices. The third line contains t.",
    output_format="Print the number of pairs.",
    constraints="1 <= n <= 3000\n-10^9 <= price <= 10^9\n-10^9 <= t <= 10^9",
    explanation="The pairs are 1 + 5, 5 + 1 and 3 + 3, which gives 3.",
    time="O(n)", space="O(n)",
    objective="Count pairs of positions whose values add up to a target.",
    concepts=["Hash map lookup", "Complement of a value"],
    edge_cases=["An item cannot be paired with itself", "Repeated prices", "No pair works", "Negative prices"],
    data_structures=["Hash map"],
    hints=["When you look at one price, which exact price would complete the pair?",
           "Could your approach pair an item with itself, or count one pair twice?",
           "Keep a count of the prices seen so far. For each item, first look up its partner, then add the item."],
    ref="n = int(input())\na = list(map(int, input().split()))\nt = int(input())\nseen = {}\npairs = 0\nfor x in a:\n    pairs += seen.get(t - x, 0)\n    seen[x] = seen.get(x, 0) + 1\nprint(pairs)\n",
    validate=array_validator(1, 3000, -10**9, 10**9, ONE.format(-10**9, 10**9)),
    check=lambda s: (lambda a, t: str(sum(a[i] + a[j] == t for i in range(len(a)) for j in range(i + 1, len(a)))))(read_arr(s)[0], int(read_arr(s)[1][0])),
    gen=lambda r: arr([r.randint(-5, 9) for _ in range(r.randint(1, 14))]) + f"{r.randint(-3, 12)}\n",
    samples=[arr([1, 5, 3, 3, 1]) + "6\n", arr([2, 4]) + "4\n"],
    hidden=[arr([3]) + "6\n", arr([3, 3, 3]) + "6\n", arr([0, 0]) + "0\n", arr([-1, 1, 0]) + "0\n"],
)

problem(
    slug="word-families", title="Word Families", topic="HASHING", difficulty="MEDIUM",
    description="Two words belong to the same family when one can be made by rearranging the letters of the other. Count how many different families are in a list of words.",
    input_format="The first line contains n. The next n lines contain one lowercase word each.",
    output_format="Print the number of families.",
    constraints="1 <= n <= 500\n1 <= length of a word <= 30",
    explanation="'tea', 'eat' and 'ate' form one family. 'bat' and 'tab' form another. 'dog' is alone.",
    time="O(n * k log k) for words of length k", space="O(n * k)",
    objective="Count the groups of words that are anagrams of each other.",
    concepts=["Hashing by a common key", "Sorting letters"],
    edge_cases=["The same word appears twice", "Words with the same letters but different counts", "Only one word"],
    data_structures=["Hash set"],
    hints=["What stays the same about a word when you shuffle its letters?",
           "Are 'aab' and 'abb' in the same family? Check that your key can tell them apart.",
           "Turn each word into a key that is equal for all rearrangements, then count the different keys."],
    ref="n = int(input())\nkeys = set()\nfor _ in range(n):\n    keys.add(''.join(sorted(input().strip())))\nprint(len(keys))\n",
    validate="import sys\nw = sys.stdin.read().split()\nassert 1 <= int(w[0]) <= 500 and len(w) == int(w[0]) + 1\nassert all(1 <= len(x) <= 30 and all('a' <= c <= 'z' for c in x) for x in w[1:])\n",
    check=lambda s: (lambda w: str(sum(all(Counter(x) != Counter(y) for y in w[:i]) for i, x in enumerate(w))))(s.split()[1:]),
    gen=lambda r: (lambda n: f"{n}\n" + "".join(word(r, "ab", 4) for _ in range(n)))(r.randint(1, 12)),
    samples=["6\ntea\neat\nbat\nate\ntab\ndog\n", "2\naab\nabb\n"],
    hidden=["1\na\n", "2\nabc\nabc\n", "3\na\naa\naaa\n"],
)

problem(
    slug="longest-fresh-streak", title="Longest Fresh Streak", topic="HASHING", difficulty="MEDIUM",
    description="Find the length of the longest part of a word, made of neighbouring letters, in which no letter repeats.",
    input_format="One line with a word of lowercase letters.",
    output_format="Print the length.",
    constraints="1 <= length <= 1000",
    explanation="In 'abcabcbb' the part 'abc' has no repeats and nothing longer works.",
    time="O(n)", space="O(1)",
    objective="Find the longest substring with all distinct characters.",
    concepts=["Sliding window", "Last seen position"],
    edge_cases=["All letters equal", "All letters different", "A repeated letter that is already outside the window"],
    data_structures=["Hash map", "Hash set"],
    hints=["When a letter repeats, do you need to start again from nothing?",
           "Try 'abba'. Does the start of your window ever move backwards?",
           "Keep a window with no repeats. When a letter is already inside it, move the start just past its earlier position."],
    ref="s = input().strip()\nlast = {}\nstart = best = 0\nfor i, c in enumerate(s):\n    if c in last and last[c] >= start:\n        start = last[c] + 1\n    last[c] = i\n    best = max(best, i - start + 1)\nprint(best)\n",
    validate=LOWER,
    check=lambda s: (lambda t: str(max(j - i for i in range(len(t)) for j in range(i + 1, len(t) + 1) if len(set(t[i:j])) == j - i)))(s.strip()),
    gen=lambda r: word(r, "abcdef", 16), samples=["abcabcbb\n", "zzzz\n"],
    hidden=["a\n", "abba\n", "abcdefghijklmnopqrstuvwxyz\n", "dvdf\n", "tmmzuxt\n"],
)

problem(
    slug="matching-brackets", title="Matching Brackets", topic="STACKS", difficulty="EASY",
    description="A text contains only the brackets ( ) [ ] { }. It is correct when every opening bracket is closed by the same type of bracket and brackets close in the right order. Check whether a text is correct.",
    input_format="One line with the bracket text.",
    output_format="Print YES or NO.",
    constraints="1 <= length <= 1000",
    explanation="In '([)]' the round bracket closes before the square bracket inside it, so it is not correct.",
    time="O(n)", space="O(n)",
    objective="Check whether brackets are balanced and correctly nested.",
    concepts=["Stack", "Last in, first out"],
    edge_cases=["A closing bracket comes first", "Opening brackets are left over", "Wrong nesting with equal counts"],
    data_structures=["Stack"],
    hints=["When a closing bracket appears, which opening bracket must it match?",
           "What does your approach do with ')' at the very start, and with '((' at the end?",
           "Store opening brackets. Each closing bracket must match the most recent one, and none may be left at the end."],
    ref="s = input().strip()\npairs = {')': '(', ']': '[', '}': '{'}\nstack = []\nok = True\nfor c in s:\n    if c in '([{':\n        stack.append(c)\n    elif not stack or stack.pop() != pairs[c]:\n        ok = False\n        break\nprint('YES' if ok and not stack else 'NO')\n",
    validate="import sys\nw = sys.stdin.read().split()\nassert len(w) == 1 and 1 <= len(w[0]) <= 1000 and set(w[0]) <= set('()[]{}')\n",
    check=_brackets, gen=lambda r: word(r, ["()", "[]", "(", ")", "([])", "{}", "{[]}"], 4),
    samples=["{[()]}\n", "([)]\n"], hidden=[")\n", "((\n", "()\n", "(]\n", "()[]{}\n", "())(\n"],
)

problem(
    slug="next-taller-building", title="Next Taller Building", topic="STACKS", difficulty="MEDIUM",
    description="Buildings stand in a row. For each building, find the height of the first building to its right that is strictly taller.",
    input_format="The first line contains n. The second line contains n heights.",
    output_format="Print n values separated by spaces. Use -1 when no building to the right is taller.",
    constraints="1 <= n <= 3000\n1 <= height <= 10^9",
    explanation="For 4 the next taller is 5. For 5 there is none. For 2 it is 3, and for 3 there is none.",
    time="O(n)", space="O(n)",
    objective="Find the next strictly greater element for every position.",
    concepts=["Monotonic stack", "Waiting for an answer"],
    edge_cases=["Heights only decrease", "Equal heights are not taller", "Only one building"],
    data_structures=["Stack"],
    hints=["When a tall building appears, which earlier buildings have just found their answer?",
           "Does a building of the same height count as taller?",
           "Keep the buildings that are still waiting. A new building answers every waiting one that is shorter than it."],
    ref="n = int(input())\na = list(map(int, input().split()))\nanswer = [-1] * n\nwaiting = []\nfor i in range(n):\n    while waiting and a[waiting[-1]] < a[i]:\n        answer[waiting.pop()] = a[i]\n    waiting.append(i)\nprint(*answer)\n",
    validate=array_validator(1, 3000, 1, 10**9), check=_next_greater,
    gen=lambda r: arr([r.randint(1, 9) for _ in range(r.randint(1, 12))]),
    samples=[arr([4, 5, 2, 3]), arr([3, 3, 1])],
    hidden=[arr([1]), arr([5, 4, 3]), arr([1, 2, 3]), arr([5, 1, 2, 6])],
)

problem(
    slug="postfix-calculator", title="Postfix Calculator", topic="STACKS", difficulty="MEDIUM",
    description="In postfix notation an operator comes after its two numbers, so '3 4 +' means 3 + 4. Work out the value of a postfix expression that uses +, - and *.",
    input_format="The first line contains n, the number of items. The second line contains the n items separated by spaces. Each is an integer or an operator.",
    output_format="Print the value of the expression.",
    constraints="1 <= n <= 99\nNumbers are between -9 and 9.\nThe expression is always valid and every intermediate value fits in 64 bits.",
    explanation="'5 1 2 + 4 * -' means 5 - ((1 + 2) * 4) = -7.",
    time="O(n)", space="O(n)",
    objective="Evaluate a postfix expression.",
    concepts=["Stack", "Order of operands"],
    edge_cases=["Only one number", "The order matters for subtraction", "Negative numbers look like the minus operator"],
    data_structures=["Stack"],
    hints=["When you meet an operator, which two values does it belong to?",
           "For subtraction, which of the two values you take out is on the left?",
           "Put numbers on a stack. For an operator take out two values, apply it with the earlier value on the left, and put the result back."],
    ref="n = int(input())\nstack = []\nfor item in input().split():\n    if item in ('+', '-', '*'):\n        right = stack.pop()\n        left = stack.pop()\n        if item == '+':\n            stack.append(left + right)\n        elif item == '-':\n            stack.append(left - right)\n        else:\n            stack.append(left * right)\n    else:\n        stack.append(int(item))\nprint(stack[0])\n",
    validate="import sys\nw = sys.stdin.read().split()\nassert 1 <= int(w[0]) <= 99 and len(w) == int(w[0]) + 1\nst = []\nfor x in w[1:]:\n    if x in ('+', '-', '*'):\n        b = st.pop()\n        a = st.pop()\n        st.append(a + b if x == '+' else a - b if x == '-' else a * b)\n        assert abs(st[-1]) < 2**63\n    else:\n        assert -9 <= int(x) <= 9\n        st.append(int(x))\nassert len(st) == 1\n",
    check=_rpn_check, gen=_rpn_gen,
    samples=["3\n3 4 +\n", "7\n5 1 2 + 4 * -\n"], hidden=["1\n-7\n", "3\n2 9 -\n", "3\n-3 -4 *\n", "5\n1 2 3 - -\n"],
)

problem(
    slug="ticket-counter", title="Ticket Counter", topic="QUEUES", difficulty="EASY",
    description="n people stand in a line to buy tickets. Person i wants a certain number of tickets. A person may buy only one ticket at a time, which takes one minute, and must then go to the back of the line if more are needed. How many minutes pass until person p has all of their tickets?",
    input_format="The first line contains n. The second line contains the number of tickets each person wants. The third line contains p, counting from 1.",
    output_format="Print the number of minutes.",
    constraints="1 <= n <= 100\n1 <= tickets <= 100\n1 <= p <= n",
    explanation="After the first round of 3 minutes, person 1 and person 3 remain. Person 3 finishes at minute 5.",
    time="O(total tickets)", space="O(n)",
    objective="Simulate a waiting line until one person is done.",
    concepts=["Queue simulation", "First in, first out"],
    edge_cases=["Person p wants one ticket", "Only one person", "Others leave before p finishes"],
    data_structures=["Queue"],
    hints=["What information about a person must travel with them when they rejoin the line?",
           "Does your approach stop at the moment person p is done, or when the line is empty?",
           "Store each person's position and remaining tickets in a queue, and stop as soon as p needs none."],
    ref="from collections import deque\nn = int(input())\na = list(map(int, input().split()))\np = int(input()) - 1\nline = deque(range(n))\nminutes = 0\nwhile True:\n    person = line.popleft()\n    a[person] -= 1\n    minutes += 1\n    if a[person] > 0:\n        line.append(person)\n    elif person == p:\n        break\nprint(minutes)\n",
    validate=array_validator(1, 100, 1, 100, "assert len(rest) == 1 and 1 <= int(rest[0]) <= n\n"), check=_tickets,
    gen=lambda r: (lambda n: arr([r.randint(1, 9) for _ in range(n)]) + f"{r.randint(1, n)}\n")(r.randint(1, 8)),
    samples=[arr([2, 1, 2]) + "3\n", arr([5, 1, 1]) + "1\n"],
    hidden=[arr([1]) + "1\n", arr([4]) + "1\n", arr([3, 3, 1]) + "3\n", arr([100, 100]) + "2\n"],
)

problem(
    slug="last-one-in-the-circle", title="Last One in the Circle", topic="QUEUES", difficulty="MEDIUM",
    description="n children numbered 1 to n stand in a circle. Starting from child 1, they count aloud 1, 2, 3 and so on. The child who says k leaves, and counting starts again from 1 with the next child. Who is the last one left?",
    input_format="One line with two integers n and k.",
    output_format="Print the number of the last child.",
    constraints="1 <= n <= 1000\n1 <= k <= 1000",
    explanation="With n = 5 and k = 2 the children leave in the order 2, 4, 1, 5. Child 3 is left.",
    time="O(n * k)", space="O(n)",
    objective="Simulate elimination in a circle and find the survivor.",
    concepts=["Queue simulation", "Circular movement"],
    edge_cases=["k is 1", "Only one child", "k is larger than the number of children left"],
    data_structures=["Queue"],
    hints=["How can a straight queue behave like a circle?",
           "How many children move to the back before one leaves: k or k - 1?",
           "Move k - 1 children from the front to the back, remove the next one, and repeat until one is left."],
    ref="from collections import deque\nn, k = map(int, input().split())\ncircle = deque(range(1, n + 1))\nwhile len(circle) > 1:\n    for _ in range(k - 1):\n        circle.append(circle.popleft())\n    circle.popleft()\nprint(circle[0])\n",
    validate=ints_validator((1, 1000), (1, 1000)), check=_circle,
    gen=lambda r: f"{r.randint(1, 60)} {r.randint(1, 20)}\n",
    samples=["5 2\n", "4 1\n"], hidden=["1 7\n", "2 1\n", "2 2\n", "3 10\n", "200 7\n"],
)

problem(
    slug="warmest-window", title="Warmest Window", topic="QUEUES", difficulty="HARD",
    description="You have n daily temperatures. For every group of k days in a row, print the highest temperature in that group.",
    input_format="The first line contains n. The second line contains n integers. The third line contains k.",
    output_format="Print n - k + 1 values separated by spaces.",
    constraints="1 <= n <= 3000\n-10^6 <= temperature <= 10^6\n1 <= k <= n",
    explanation="The groups are 1 3 -1, 3 -1 2 and -1 2 5. Their highest values are 3, 3 and 5.",
    time="O(n)", space="O(k)",
    objective="Find the maximum of every window of size k.",
    concepts=["Sliding window", "Monotonic queue"],
    edge_cases=["k is 1", "k equals n", "All values negative", "The maximum leaves the window"],
    data_structures=["Double-ended queue"],
    hints=["When a warmer day arrives, can an older and cooler day ever be the highest again?",
           "How does your approach notice that the current highest day has left the window?",
           "Keep positions in a double-ended queue with decreasing temperatures. Remove cooler days at the back and expired days at the front."],
    ref="from collections import deque\nn = int(input())\na = list(map(int, input().split()))\nk = int(input())\ndays = deque()\nout = []\nfor i in range(n):\n    while days and a[days[-1]] <= a[i]:\n        days.pop()\n    days.append(i)\n    if days[0] <= i - k:\n        days.popleft()\n    if i >= k - 1:\n        out.append(a[days[0]])\nprint(*out)\n",
    validate=array_validator(1, 3000, -10**6, 10**6, "assert len(rest) == 1 and 1 <= int(rest[0]) <= n\n"),
    check=lambda s: (lambda a, k: " ".join(str(max(a[i:i + k])) for i in range(len(a) - k + 1)))(read_arr(s)[0], int(read_arr(s)[1][0])),
    gen=lambda r: (lambda n: arr([r.randint(-9, 9) for _ in range(n)]) + f"{r.randint(1, n)}\n")(r.randint(2, 14)),
    samples=[arr([1, 3, -1, 2, 5]) + "3\n", arr([4, 2]) + "1\n"],
    hidden=[arr([7]) + "1\n", arr([-3, -1, -2]) + "3\n", arr([5, 4, 3, 2, 1]) + "2\n", arr([1, 1, 1]) + "2\n"],
)

problem(
    slug="remove-the-carriages", title="Remove the Carriages", topic="LINKED_LISTS", difficulty="EASY",
    description="A train is a chain of numbered carriages. Remove every carriage with number x and keep the order of the others. Think of the train as a linked list, where removing a carriage means joining its two neighbours.",
    input_format="The first line contains n. The second line contains the n carriage numbers from front to back. The third line contains x.",
    output_format="Print the remaining numbers separated by spaces, or EMPTY if nothing is left.",
    constraints="1 <= n <= 1000\n1 <= number, x <= 10^6",
    explanation="Removing both carriages with number 6 leaves 1 2 3.",
    time="O(n)", space="O(1) extra for a linked list",
    objective="Delete all nodes with a given value from a linked list.",
    concepts=["Linked list traversal", "Pointer updates", "Dummy head node"],
    edge_cases=["The first carriage is removed", "Several in a row are removed", "Everything is removed", "Nothing matches"],
    data_structures=["Linked list"],
    hints=["To remove a carriage, which carriage has to change its connection?",
           "What does your approach do when the very first carriage must go?",
           "Place a dummy carriage in front. Look at the next carriage each time, and only step forward when you keep it."],
    ref="class Node:\n    def __init__(self, value, next=None):\n        self.value = value\n        self.next = next\n\nn = int(input())\nvalues = list(map(int, input().split()))\nx = int(input())\ndummy = Node(0)\ntail = dummy\nfor v in values:\n    tail.next = Node(v)\n    tail = tail.next\nnode = dummy\nwhile node.next:\n    if node.next.value == x:\n        node.next = node.next.next\n    else:\n        node = node.next\nout = []\nnode = dummy.next\nwhile node:\n    out.append(node.value)\n    node = node.next\nprint(*out) if out else print('EMPTY')\n",
    validate=array_validator(1, 1000, 1, 10**6, ONE.format(1, 10**6)),
    check=lambda s: (lambda a, x: " ".join(str(v) for v in a if v != x) or "EMPTY")(read_arr(s)[0], int(read_arr(s)[1][0])),
    gen=lambda r: arr([r.randint(1, 4) for _ in range(r.randint(1, 10))]) + f"{r.randint(1, 4)}\n",
    samples=[arr([1, 6, 2, 6, 3]) + "6\n", arr([5, 5]) + "5\n"],
    hidden=[arr([1]) + "1\n", arr([1]) + "2\n", arr([2, 2, 1]) + "2\n", arr([1, 2, 2]) + "2\n"],
)

problem(
    slug="flip-in-groups", title="Flip in Groups", topic="LINKED_LISTS", difficulty="HARD",
    description="A linked list has n nodes. Reverse the nodes in groups of k, starting from the front. If fewer than k nodes are left at the end, leave them as they are.",
    input_format="The first line contains n. The second line contains the n node values. The third line contains k.",
    output_format="Print the node values after the change, separated by spaces.",
    constraints="1 <= n <= 1000\n1 <= value <= 10^6\n1 <= k <= n",
    explanation="With k = 2, the pairs 1 2 and 3 4 are flipped and 5 stays, giving 2 1 4 3 5.",
    time="O(n)", space="O(1) extra for a linked list",
    objective="Reverse a linked list in blocks of k nodes.",
    concepts=["Reversing pointers", "Working in blocks"],
    edge_cases=["k is 1", "k equals n", "The last group is incomplete"],
    data_structures=["Linked list"],
    hints=["Before you flip a group, how can you be sure it has k nodes?",
           "After a group is flipped, which node must connect to the next group?",
           "Check for k nodes ahead, reverse their links, connect the previous part to the new front, and continue from the old front."],
    ref="n = int(input())\na = list(map(int, input().split()))\nk = int(input())\nnext_node = list(range(1, n)) + [-1]\nhead, before, start = -1, -1, 0\nleft = n\nif left < k:\n    head = 0\nwhile left >= k:\n    prev, node = -1, start\n    for _ in range(k):\n        after = next_node[node]\n        next_node[node] = prev\n        prev, node = node, after\n    if before == -1:\n        head = prev\n    else:\n        next_node[before] = prev\n    next_node[start] = node\n    before, start = start, node\n    left -= k\nout = []\nnode = head\nwhile node != -1:\n    out.append(a[node])\n    node = next_node[node]\nprint(*out)\n",
    validate=array_validator(1, 1000, 1, 10**6, "assert len(rest) == 1 and 1 <= int(rest[0]) <= n\n"),
    check=lambda s: " ".join(map(str, _groups(read_arr(s)[0], int(read_arr(s)[1][0])))),
    gen=lambda r: (lambda n: arr([r.randint(1, 50) for _ in range(n)]) + f"{r.randint(1, n)}\n")(r.randint(2, 12)),
    samples=[arr([1, 2, 3, 4, 5]) + "2\n", arr([1, 2, 3]) + "3\n"],
    hidden=[arr([9]) + "1\n", arr([1, 2, 3, 4]) + "1\n", arr([1, 2, 3, 4]) + "3\n", arr([1, 2, 3, 4, 5, 6]) + "3\n"],
)

problem(
    slug="treasure-trail-loop", title="Treasure Trail Loop", topic="LINKED_LISTS", difficulty="MEDIUM",
    description="A treasure trail has n clues. Clue i tells you which clue to read next, or 0 if the trail ends there. You start at clue 1. Decide whether you would walk in a loop forever. This is the same as checking a linked list for a cycle.",
    input_format="The first line contains n. The second line contains n integers. The i-th is the next clue after clue i, or 0.",
    output_format="Print YES if you would walk forever, otherwise NO.",
    constraints="1 <= n <= 1000\n0 <= next clue <= n",
    explanation="The trail goes 1, 2, 3 and back to 2, so it never ends.",
    time="O(n)", space="O(1)",
    objective="Detect whether following links from the start ends in a cycle.",
    concepts=["Cycle detection", "Slow and fast pointers"],
    edge_cases=["A clue points to itself", "A loop exists but cannot be reached from clue 1", "Only one clue"],
    data_structures=["Linked list", "Hash set"],
    hints=["How could you notice that you have been at a clue before?",
           "Does a loop matter if you never reach it from clue 1?",
           "Mark visited clues, or move two walkers at different speeds and see whether they meet."],
    ref="n = int(input())\nnxt = [0] + list(map(int, input().split()))\nslow = fast = 1\nloop = False\nwhile fast and nxt[fast]:\n    slow = nxt[slow]\n    fast = nxt[nxt[fast]]\n    if slow == fast and slow != 0:\n        loop = True\n        break\nprint('YES' if loop else 'NO')\n",
    validate="import sys\nt = [int(x) for x in sys.stdin.read().split()]\nassert 1 <= t[0] <= 1000 and len(t) == t[0] + 1 and all(0 <= x <= t[0] for x in t[1:])\n",
    check=_loop, gen=lambda r: (lambda n: arr([r.choice([0, r.randint(1, n), min(i + 2, n)]) for i in range(n)]))(r.randint(1, 9)),
    samples=[arr([2, 3, 2]), arr([2, 3, 0])],
    hidden=[arr([1]), arr([0]), arr([0, 3, 2]), arr([2, 1]), arr([3, 0, 2])],
)
