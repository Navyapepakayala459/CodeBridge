/** One moment of a dry run. The player only shows frames, so each algorithm stays a plain function. */
export interface Frame {
  line: number
  array: number[]
  pointers: Record<string, number>
  /** Positions that are being looked at now. */
  active: number[]
  /** Positions that are finished: sorted, or part of the answer. */
  done: number[]
  /** Positions that can no longer hold the answer. */
  ruledOut: number[]
  variables: Record<string, string | number>
  condition: string | null
  conditionResult: boolean | null
  iteration: number
  comparisons: number
  output: string
  note: string
}

export interface Algorithm {
  id: string
  name: string
  idea: string
  complexity: string
  needsTarget: boolean
  needsSorted: boolean
  targetLabel?: string
  example: { numbers: number[]; target: number }
  code: string[]
  run: (numbers: number[], target: number) => Frame[]
}

/** Collects frames. Every step starts from the previous one, so it lists only what changed. */
function recorder(numbers: number[]) {
  const frames: Frame[] = []
  let current: Frame = {
    line: 1, array: [...numbers], pointers: {}, active: [], done: [], ruledOut: [], variables: {},
    condition: null, conditionResult: null, iteration: 0, comparisons: 0, output: '', note: '',
  }
  return {
    frames,
    step(change: Partial<Frame>) {
      current = { ...current, active: [], condition: null, conditionResult: null, ...change }
      frames.push({ ...current, array: [...current.array] })
    },
    /** A step that compares array values. */
    compare(condition: string, result: boolean, change: Partial<Frame>) {
      this.step({ ...change, condition, conditionResult: result, comparisons: current.comparisons + 1 })
    },
  }
}

const range = (from: number, to: number) => Array.from({ length: Math.max(0, to - from) }, (_, i) => from + i)

const linearSearch: Algorithm = {
  id: 'linear-search',
  name: 'Linear search',
  idea: 'Look at each number in turn until the target appears.',
  complexity: 'O(n) time, O(1) space',
  needsTarget: true,
  needsSorted: false,
  example: { numbers: [7, 3, 9, 4, 6], target: 4 },
  code: ['for i from 0 to n - 1', '    if a[i] == target', '        print i and stop', 'print -1'],
  run(a, target) {
    const r = recorder(a)
    for (let i = 0; i < a.length; i++) {
      const base = { pointers: { i }, variables: { i, target }, iteration: i + 1, ruledOut: range(0, i) }
      r.step({ ...base, line: 1, active: [i], note: `Move to position ${i}.` })
      const found = a[i] === target
      r.compare(`${a[i]} == ${target}`, found, { ...base, line: 2, active: [i], note: found ? 'This is the target.' : 'Not the target, so go on.' })
      if (found) {
        r.step({ ...base, line: 3, done: [i], output: String(i), note: `Found at position ${i}. The search stops here.` })
        return r.frames
      }
    }
    r.step({ line: 4, pointers: {}, ruledOut: range(0, a.length), output: '-1', note: 'Every number was checked and none is the target.' })
    return r.frames
  },
}

const binarySearch: Algorithm = {
  id: 'binary-search',
  name: 'Binary search',
  idea: 'Compare with the middle of a sorted list and drop the half that cannot hold the target.',
  complexity: 'O(log n) time, O(1) space',
  needsTarget: true,
  needsSorted: true,
  example: { numbers: [2, 5, 8, 12, 16, 23, 38], target: 23 },
  code: ['low = 0, high = n - 1', 'while low <= high', '    mid = (low + high) / 2, rounded down', '    if a[mid] == target: print mid and stop', '    if a[mid] < target: low = mid + 1', '    else: high = mid - 1', 'print -1'],
  run(a, target) {
    const r = recorder(a)
    let low = 0
    let high = a.length - 1
    let iteration = 0
    const out = () => [...range(0, low), ...range(high + 1, a.length)]
    r.step({ line: 1, pointers: { low, high }, variables: { low, high, target }, note: 'The target can be anywhere.' })
    for (;;) {
      const going = low <= high
      r.step({ line: 2, pointers: going ? { low, high } : {}, variables: { low, high, target }, ruledOut: out(), condition: `${low} <= ${high}`, conditionResult: going, note: going ? 'There are still positions to search.' : 'No position is left.' })
      if (!going) break
      iteration++
      const mid = Math.floor((low + high) / 2)
      const base = { pointers: { low, mid, high }, variables: { low, mid, high, target }, iteration, active: [mid], ruledOut: out() }
      r.step({ ...base, line: 3, note: `The middle is position ${mid}.` })
      const found = a[mid] === target
      r.compare(`${a[mid]} == ${target}`, found, { ...base, line: 4, note: found ? 'This is the target.' : 'Not the target.' })
      if (found) {
        r.step({ ...base, line: 4, active: [], done: [mid], output: String(mid), note: `Found at position ${mid}.` })
        return r.frames
      }
      const smaller = a[mid] < target
      r.compare(`${a[mid]} < ${target}`, smaller, { ...base, line: 5, note: smaller ? 'The target is larger, so the left half is out.' : 'The target is smaller, so the right half is out.' })
      if (smaller) low = mid + 1
      else high = mid - 1
      r.step({ line: smaller ? 5 : 6, pointers: low <= high ? { low, high } : {}, variables: { low, mid, high, target }, ruledOut: out(), note: smaller ? `low becomes ${low}.` : `high becomes ${high}.` })
    }
    r.step({ line: 7, output: '-1', note: 'The target is not in the list.' })
    return r.frames
  },
}

const bubbleSort: Algorithm = {
  id: 'bubble-sort',
  name: 'Bubble sort',
  idea: 'Swap neighbours that are in the wrong order. After each round the largest remaining number is in place.',
  complexity: 'O(n²) time, O(1) space',
  needsTarget: false,
  needsSorted: false,
  example: { numbers: [5, 1, 4, 2, 8], target: 0 },
  code: ['for round from 1 to n - 1', '    swapped = false', '    for j from 0 to n - 1 - round', '        if a[j] > a[j + 1]', '            swap them, swapped = true', '    if not swapped: stop', 'print a'],
  run(numbers) {
    const a = [...numbers]
    const n = a.length
    const r = recorder(a)
    for (let round = 1; round < n; round++) {
      const done = range(n - round + 1, n)
      let swapped = false
      r.step({ line: 1, array: a, pointers: {}, done, iteration: round, variables: { round }, note: `Round ${round} starts.` })
      r.step({ line: 2, variables: { round, swapped: 'false' }, note: 'No swap in this round yet.' })
      for (let j = 0; j < n - round; j++) {
        const state = () => ({ array: a, pointers: { j, 'j+1': j + 1 }, active: [j, j + 1], variables: { round, j, swapped: String(swapped) } })
        const wrong = a[j] > a[j + 1]
        r.compare(`${a[j]} > ${a[j + 1]}`, wrong, { ...state(), line: 4, note: wrong ? 'Wrong order.' : 'Already in order.' })
        if (wrong) {
          ;[a[j], a[j + 1]] = [a[j + 1], a[j]]
          swapped = true
          r.step({ ...state(), line: 5, note: `Swap them, so ${a[j + 1]} moves right.` })
        }
      }
      r.step({ line: 6, pointers: {}, done: range(n - round, n), variables: { round, swapped: String(swapped) }, condition: 'not swapped', conditionResult: !swapped, note: swapped ? `${a[n - round]} is in its final place.` : 'No swap happened, so the list is sorted.' })
      if (!swapped) break
    }
    r.step({ line: 7, array: a, pointers: {}, done: range(0, n), output: a.join(' '), note: 'The list is sorted.' })
    return r.frames
  },
}

const maximum: Algorithm = {
  id: 'maximum',
  name: 'Maximum element',
  idea: 'Remember the largest number seen so far. Start with the first number, not with 0.',
  complexity: 'O(n) time, O(1) space',
  needsTarget: false,
  needsSorted: false,
  example: { numbers: [-8, -3, -10, -5], target: 0 },
  code: ['best = a[0]', 'for i from 1 to n - 1', '    if a[i] > best', '        best = a[i]', 'print best'],
  run(a) {
    const r = recorder(a)
    let best = a[0]
    let at = 0
    r.step({ line: 1, active: [0], done: [0], variables: { best }, note: 'The first number is a safe start, even when every number is negative.' })
    for (let i = 1; i < a.length; i++) {
      const state = () => ({ pointers: { i }, done: [at], iteration: i, variables: { i, best } })
      r.step({ ...state(), line: 2, active: [i], note: `Move to position ${i}.` })
      const larger = a[i] > best
      r.compare(`${a[i]} > ${best}`, larger, { ...state(), line: 3, active: [i], note: larger ? 'A new largest number.' : 'best stays the same.' })
      if (larger) {
        best = a[i]
        at = i
        r.step({ ...state(), line: 4, active: [i], note: `best becomes ${best}.` })
      }
    }
    r.step({ line: 5, pointers: {}, done: [at], variables: { best }, output: String(best), note: 'Every number was compared with best.' })
    return r.frames
  },
}

const twoPointer: Algorithm = {
  id: 'two-pointer',
  name: 'Two pointers: pair sum',
  idea: 'Start at both ends of a sorted list. A sum that is too small moves left forward, a sum that is too large moves right back.',
  complexity: 'O(n) time, O(1) space',
  needsTarget: true,
  needsSorted: true,
  targetLabel: 'Target sum',
  example: { numbers: [1, 3, 4, 6, 8, 11], target: 10 },
  code: ['left = 0, right = n - 1', 'while left < right', '    sum = a[left] + a[right]', '    if sum == target: print the pair and stop', '    if sum < target: left = left + 1', '    else: right = right - 1', 'print "no pair"'],
  run(a, target) {
    const r = recorder(a)
    let left = 0
    let right = a.length - 1
    let iteration = 0
    const out = () => [...range(0, left), ...range(right + 1, a.length)]
    r.step({ line: 1, pointers: { left, right }, variables: { left, right, target }, note: 'Start with the smallest and the largest number.' })
    for (;;) {
      const going = left < right
      r.step({ line: 2, pointers: { left, right }, variables: { left, right, target }, ruledOut: out(), condition: `${left} < ${right}`, conditionResult: going, note: going ? 'Two different positions are left.' : 'The pointers met.' })
      if (!going) break
      iteration++
      const sum = a[left] + a[right]
      const base = { pointers: { left, right }, variables: { left, right, sum, target }, iteration, active: [left, right], ruledOut: out() }
      r.step({ ...base, line: 3, note: `${a[left]} + ${a[right]} = ${sum}.` })
      const found = sum === target
      r.compare(`${sum} == ${target}`, found, { ...base, line: 4, note: found ? 'This pair works.' : 'Not the target sum.' })
      if (found) {
        r.step({ ...base, line: 4, active: [], done: [left, right], output: `${a[left]} ${a[right]}`, note: 'Pair found.' })
        return r.frames
      }
      const small = sum < target
      r.compare(`${sum} < ${target}`, small, { ...base, line: 5, note: small ? 'Too small, so a larger left number is needed.' : 'Too large, so a smaller right number is needed.' })
      if (small) left++
      else right--
      r.step({ line: small ? 5 : 6, pointers: { left, right }, variables: { left, right, sum, target }, ruledOut: out(), note: small ? `left becomes ${left}.` : `right becomes ${right}.` })
    }
    r.step({ line: 7, output: 'no pair', note: 'No two numbers have this sum.' })
    return r.frames
  },
}

export const ALGORITHMS = [linearSearch, binarySearch, bubbleSort, maximum, twoPointer]

export const MAX_NUMBERS = 12

/** Reads numbers that are separated by spaces or commas. Returns a message when the text cannot be used. */
export function parseNumbers(text: string): number[] | string {
  const parts = text.split(/[\s,]+/).filter(Boolean)
  if (parts.length < 2 || parts.length > MAX_NUMBERS) return `Enter 2 to ${MAX_NUMBERS} numbers`
  if (!parts.every((p) => /^[+-]?\d{1,3}$/.test(p))) return 'Use whole numbers between -999 and 999'
  return parts.map(Number)
}
