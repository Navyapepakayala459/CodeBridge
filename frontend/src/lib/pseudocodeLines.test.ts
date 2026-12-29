import { expect, it } from 'vitest'
import { linesOfSteps } from './pseudocodeLines'

const text = 'read n\nbest = 0\nfor each number x\n   if x > best then best = x\nprint best'

it('finds a quoted line and ignores spacing and case', () => expect(linesOfSteps(text, ['IF x >  best then best = x', 'best = 0'])).toEqual([2, 4]))
it('marks the first line of a quote that covers several lines', () => expect(linesOfSteps(text, ['for each number x\nif x > best'])).toEqual([3]))
it('ignores empty and unknown steps', () => expect(linesOfSteps(text, ['', 'sort the list'])).toEqual([]))
