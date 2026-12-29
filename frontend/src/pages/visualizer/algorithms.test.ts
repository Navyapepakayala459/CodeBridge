import { describe, expect, it } from 'vitest'
import { ALGORITHMS, parseNumbers } from './algorithms'

const get = (id: string) => ALGORITHMS.find((a) => a.id === id)!
const outputOf = (id: string, numbers: number[], target = 0) => get(id).run(numbers, target).at(-1)!.output

/** Small deterministic generator, so a failure can be repeated. */
function* randomCases() {
  let seed = 7
  const next = (limit: number) => (seed = (seed * 1103515245 + 12345) % 2147483648) % limit
  for (let i = 0; i < 300; i++) {
    yield { numbers: Array.from({ length: 2 + next(11) }, () => next(41) - 20), target: next(41) - 20 }
  }
}

describe('algorithm frames end with the correct output', () => {
  it('matches the built-in operations for many inputs', () => {
    for (const { numbers, target } of randomCases()) {
      const sorted = [...numbers].sort((a, b) => a - b)
      expect(outputOf('linear-search', numbers, target)).toBe(String(numbers.indexOf(target)))
      expect(outputOf('maximum', numbers)).toBe(String(Math.max(...numbers)))
      expect(outputOf('bubble-sort', numbers)).toBe(sorted.join(' '))

      const found = Number(outputOf('binary-search', sorted, target))
      expect(found === -1 ? sorted.includes(target) : sorted[found] !== target).toBe(false)

      const pair = outputOf('two-pointer', sorted, target)
      const exists = sorted.some((a, i) => sorted.some((b, j) => i < j && a + b === target))
      expect(pair !== 'no pair').toBe(exists)
      if (exists) expect(pair.split(' ').map(Number).reduce((a, b) => a + b)).toBe(target)
    }
  })
})

describe('algorithm frames', () => {
  it('point to existing lines and positions, and never change an earlier frame', () => {
    for (const algorithm of ALGORITHMS) {
      const { numbers, target } = algorithm.example
      const frames = algorithm.run(numbers, target)
      expect(frames[0].array).toEqual(numbers)
      for (const f of frames) {
        expect(f.line).toBeGreaterThan(0)
        expect(f.line).toBeLessThanOrEqual(algorithm.code.length)
        for (const position of [...Object.values(f.pointers), ...f.active, ...f.done]) expect(numbers[position]).toBeDefined()
      }
    }
  })

  it('count comparisons', () => {
    expect(get('linear-search').run([1, 2, 3], 3).at(-1)!.comparisons).toBe(3)
    expect(get('bubble-sort').run([1, 2, 3], 0).at(-1)!.comparisons).toBe(2)
  })
})

describe('parseNumbers', () => {
  it('accepts spaces and commas', () => expect(parseNumbers(' 3, -1  4')).toEqual([3, -1, 4]))
  it.each(['5', '1 two', '1.5 2', '1000 2', Array(13).fill('1').join(' ')])('rejects %s', (text) => expect(parseNumbers(text)).toBeTypeOf('string'))
})
