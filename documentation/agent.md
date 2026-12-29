# Agent workflow and scoring

## States

```mermaid
stateDiagram-v2
    [*] --> PROBLEM_ANALYSIS
    PROBLEM_ANALYSIS --> REASONING_REQUIRED: problem is clear
    REASONING_REQUIRED --> REASONING_EVALUATION: pseudocode submitted
    REASONING_EVALUATION --> REVISION_REQUIRED: first error, proven
    REASONING_EVALUATION --> HINT_AVAILABLE: other errors
    REASONING_EVALUATION --> IMPLEMENTATION_READY: reasoning holds up
    REASONING_EVALUATION --> REASONING_REQUIRED: check failed, text is kept
    REVISION_REQUIRED --> REASONING_EVALUATION
    REVISION_REQUIRED --> HINT_AVAILABLE
    HINT_AVAILABLE --> REASONING_EVALUATION
    IMPLEMENTATION_READY --> CODE_EXECUTION: code submitted
    CODE_EXECUTION --> IMPLEMENTATION_READY: a test failed
    CODE_EXECUTION --> FINAL_EVALUATION: all tests passed
    FINAL_EVALUATION --> COMPLETED
    COMPLETED --> REASONING_REQUIRED: practise again
    COMPLETED --> CODE_EXECUTION: submit another version
```

`LearningStateMachine` holds the complete list of allowed moves. Every move is stored in `session_events`. After a first failure with a verified counterexample the student should find the mistake alone. After any other failure a hint is offered.

**Exploratory mode** lets a student code before the reasoning is confirmed. It opens when the AI could not check the reasoning, when the check was uncertain, or after three attempts. A wrong AI answer can therefore never block a student.

## Components

| Component | Class | Uses AI |
| --- | --- | --- |
| Problem analyzer | `ProblemAnalyzer` | Only for custom problems |
| Pseudocode evaluator | `PseudocodeEvaluator` | Yes |
| Logical error detector | `LogicalErrorDetector` | No, it checks the AI's findings |
| Counterexample generator | `CounterexampleGenerator` | Yes |
| Counterexample validator | `CounterexampleValidator` | No, it runs programs in the code runner |
| Hint generator | `HintGenerator`, `HintLevelPolicy` | Text only, the level follows rules |
| Socratic mentor | `SocraticMentor` | Yes |
| Code consistency | `CodeConsistencyEvaluator` | Yes |
| Complexity | `ComplexityAnalyzer` | It compares the AI's estimate with the expected one |
| Recommendations | `RecommendationEngine` | No, fixed points |
| Learning progress | `LearningProgressAnalyzer` | No |

`SolutionGuard` removes text that gives too much of the solution away before a student sees it.

## Counterexamples

1. The AI suggests an input and what the student's steps would print.
2. The input validator of the problem runs in the code runner. An input that breaks the limits is dropped.
3. The reference solution runs on the input. Its output becomes the expected output.
4. Only then is the counterexample **verified**. If a step is not possible, for example for a custom problem, it is shown as **unverified**.
5. If the reference solution shows that the student's result was right, the evaluation becomes **uncertain** instead of blaming the student.

## Scores

Reasoning score, calculated by `ScoringRubric` and not by the AI:

| Part | Weight | Question |
| --- | --- | --- |
| Logic | 40% | Is the main idea correct? |
| Completeness | 20% | Are all required steps written down? |
| Edge cases | 20% | Are unusual and boundary inputs handled? |
| Data structures | 10% | Do the chosen structures suit the task? |
| Termination | 10% | Do all loops and recursion end at the right time? |

The code stage opens at 75 or more, with no serious error and a confidence of at least 50%.

Implementation score: 70% tests passed (measured), 15% readability and 15% quality (AI review).

Topic mastery: (60% share of solved problems + 40% reasoning score) × problems tried, counted up to 3, ÷ 3.

## Hint levels

1. A question that points to an idea
2. The place in the reasoning to look at
3. Specific guidance about the missing step
4. A detailed outline, still without code

The first level depends on skill level, attempts, repeated mistakes and difficulty. Each further request goes up one level. Small slips stop at level 3, because more detail would be the answer. Without an AI key, library problems use their three written hints.

## AI usage

`LlmGateway` is the only way to the AI. It limits tokens per student and day, repeats a failed call once, caches answers for the same input, and logs each request with the tokens that the provider reported. For Anthropic, the server-side refusal fallback is on, so a declined request can be answered by another model.
