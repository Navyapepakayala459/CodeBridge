import type { Difficulty, Language, SessionState, SkillLevel, Topic, Verdict } from './types'

export const TOPICS: Record<Topic, string> = {
  ARRAYS: 'Arrays',
  STRINGS: 'Strings',
  LOOPS: 'Loops',
  CONDITIONS: 'Conditions',
  MATHEMATICS: 'Mathematics',
  SEARCHING: 'Searching',
  SORTING: 'Sorting',
  RECURSION: 'Recursion',
  HASHING: 'Hashing',
  STACKS: 'Stacks',
  QUEUES: 'Queues',
  LINKED_LISTS: 'Linked lists',
  DYNAMIC_PROGRAMMING: 'Dynamic programming',
}

export const DIFFICULTIES: Record<Difficulty, string> = { EASY: 'Easy', MEDIUM: 'Medium', HARD: 'Hard' }

export const LANGUAGES: Record<Language, string> = { JAVA: 'Java', PYTHON: 'Python', C: 'C', CPP: 'C++' }

export const SKILL_LEVELS: Record<SkillLevel, string> = {
  BEGINNER: 'Beginner',
  INTERMEDIATE: 'Intermediate',
  ADVANCED: 'Advanced',
}

export const VERDICTS: Record<Verdict, string> = {
  ACCEPTED: 'Passed',
  WRONG_ANSWER: 'Wrong answer',
  TIME_LIMIT_EXCEEDED: 'Time limit exceeded',
  MEMORY_LIMIT_EXCEEDED: 'Memory limit exceeded',
  OUTPUT_LIMIT_EXCEEDED: 'Too much output',
  COMPILATION_ERROR: 'Compilation error',
  RUNTIME_ERROR: 'Runtime error',
  RAN: 'Finished',
}

export const STATES: Record<SessionState, string> = {
  PROBLEM_ANALYSIS: 'Understanding the problem',
  REASONING_REQUIRED: 'Writing the approach',
  REASONING_EVALUATION: 'Checking the approach',
  REVISION_REQUIRED: 'Revising the approach',
  HINT_AVAILABLE: 'Revising, hint available',
  IMPLEMENTATION_READY: 'Ready to code',
  CODE_EXECUTION: 'Running tests',
  FINAL_EVALUATION: 'Final review',
  COMPLETED: 'Solved',
}

export const STAGES = ['Understand', 'Reason', 'Refine', 'Implement', 'Evaluate'] as const

/** The stage of the progress bar that a session state belongs to. */
export function stageOf(state: SessionState): number {
  switch (state) {
    case 'PROBLEM_ANALYSIS':
      return 0
    case 'REASONING_REQUIRED':
    case 'REASONING_EVALUATION':
      return 1
    case 'REVISION_REQUIRED':
    case 'HINT_AVAILABLE':
      return 2
    case 'IMPLEMENTATION_READY':
    case 'CODE_EXECUTION':
      return 3
    default:
      return 4
  }
}

const relative = new Intl.RelativeTimeFormat('en', { numeric: 'auto' })

export function ago(iso: string): string {
  const seconds = (new Date(iso).getTime() - Date.now()) / 1000
  const units = [['day', 86400], ['hour', 3600], ['minute', 60]] as const
  for (const [unit, size] of units) {
    if (Math.abs(seconds) >= size) return relative.format(Math.round(seconds / size), unit)
  }
  return 'just now'
}

export const dateTime = (iso: string): string =>
  new Date(iso).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' })

export const shortDate = (iso: string): string =>
  new Date(iso.length === 10 ? `${iso}T00:00` : iso).toLocaleDateString(undefined, { day: 'numeric', month: 'short' })

/** "2 attempts", "1 attempt" */
export const count = (n: number, word: string): string => `${n.toLocaleString()} ${word}${n === 1 ? '' : 's'}`
