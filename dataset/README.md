# Dataset

42 original problems in 13 topics with 435 tests. The statements were written for this project and not copied from other sites.

```bash
python3 dataset/build_dataset.py
```

The script checks every problem and writes `backend/src/main/resources/dataset/problems.json`, which the backend loads at startup. Commit both the source and the JSON file.

## How a test is checked

1. The input validator accepts the input, so it obeys the constraints.
2. The reference solution runs as a separate program.
3. A second solution, written in a different way, must give the same output.

Any difference stops the build. Random inputs with a fixed seed are added to the written tests, so each build gives the same file.

## Adding a problem

Add a `problem(...)` call to the matching file in `dataset/problems`.

| Field | Meaning |
| --- | --- |
| `slug`, `title`, `topic`, `difficulty` | Short name for addresses, title, one of the 13 topics, `EASY`, `MEDIUM` or `HARD` |
| `description`, `input_format`, `output_format`, `constraints` | The statement |
| `explanation` | Why the first sample has its output |
| `time`, `space` | Expected complexity |
| `objective`, `concepts`, `edge_cases`, `data_structures` | The analysis that students see |
| `hints` | Three hints, from a small nudge to more detail |
| `ref` | Reference solution as Python source, compatible with Python 3.8 |
| `validate` | Python source that fails when an input breaks the constraints. `_common.py` has helpers. |
| `check` | A second, different solution as a Python function |
| `gen` | Makes a random valid input |
| `samples`, `hidden` | Visible and hidden inputs. The outputs are calculated. |

Restart the backend to load new problems. A problem that is already in the database is not changed, so edit it on the "Manage problems" page.
