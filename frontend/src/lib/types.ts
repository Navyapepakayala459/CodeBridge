// These types mirror the JSON that the backend returns. See /api/docs for the full API.

export type Role = 'STUDENT' | 'ADMIN'
export type SkillLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED'
export type Language = 'JAVA' | 'PYTHON' | 'C' | 'CPP'
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'
export type Topic =
  | 'ARRAYS' | 'STRINGS' | 'LOOPS' | 'CONDITIONS' | 'MATHEMATICS' | 'SEARCHING' | 'SORTING'
  | 'RECURSION' | 'HASHING' | 'STACKS' | 'QUEUES' | 'LINKED_LISTS' | 'DYNAMIC_PROGRAMMING'

export interface Profile {
  id: number
  email: string
  role: Role
  displayName: string
  skillLevel: SkillLevel
  preferredLanguage: Language
  learningGoal: string | null
  preferredTopics: Topic[]
}

export interface ProblemSummary {
  id: number
  slug: string
  title: string
  topic: Topic
  difficulty: Difficulty
  progress: 'NEW' | 'STARTED' | 'SOLVED'
  bookmarked: boolean
  custom: boolean
}

export interface ProblemPage {
  items: ProblemSummary[]
  page: number
  size: number
  total: number
  pages: number
}

export interface Sample {
  input: string
  expectedOutput: string
}

export interface ProblemDetail {
  id: number
  slug: string
  title: string
  topic: Topic
  difficulty: Difficulty
  description: string
  inputFormat: string
  outputFormat: string
  constraints: string
  explanation: string | null
  clarifications: string | null
  samples: Sample[]
  hiddenTestCount: number
  custom: boolean
  bookmarked: boolean
}

export type SessionState =
  | 'PROBLEM_ANALYSIS' | 'REASONING_REQUIRED' | 'REASONING_EVALUATION' | 'REVISION_REQUIRED'
  | 'HINT_AVAILABLE' | 'IMPLEMENTATION_READY' | 'CODE_EXECUTION' | 'FINAL_EVALUATION' | 'COMPLETED'

export interface Analysis {
  source: 'CURATED' | 'AI'
  objective: string
  inputAttributes: string[]
  outputRequirements: string[]
  constraints: string[]
  concepts: string[]
  edgeCases: string[]
  dataStructures: string[]
  expectedComplexity: string
  needsClarification: boolean
  clarifyingQuestions: string[]
}

export interface Counterexample {
  id: number
  category: string
  categoryLabel: string
  input: string
  expectedOutput: string
  predictedOutput: string
  pseudocodeStep: string
  explanation: string
  guidance: string
  verification: 'VERIFIED' | 'UNVERIFIED'
  verificationNote: string
}

export interface LogicalError {
  category: string
  categoryLabel: string
  severity: 'LOW' | 'MEDIUM' | 'HIGH'
  pseudocodeStep: string
  description: string
  guidance: string
}

export interface ReasoningView {
  status: 'READY' | 'NEEDS_REVISION' | 'UNCERTAIN'
  score: number
  parts: { name: string; weight: number; score: number; meaning: string }[]
  confidence: number
  strengths: string[]
  errors: LogicalError[]
  missingRequirements: string[]
  counterexamples: Counterexample[]
  improvements: string[]
  nextAction: string
  implementationReady: boolean
  limitations: string | null
}

export interface Attempt {
  attemptNo: number
  content: string
  createdAt: string
  evaluation: ReasoningView | null
}

export interface Hint {
  id: number
  level: number
  category: string
  content: string
  levelReason: string
  source: 'CURATED' | 'AI'
  createdAt: string
}

export type Verdict =
  | 'ACCEPTED' | 'WRONG_ANSWER' | 'TIME_LIMIT_EXCEEDED' | 'MEMORY_LIMIT_EXCEEDED'
  | 'OUTPUT_LIMIT_EXCEEDED' | 'COMPILATION_ERROR' | 'RUNTIME_ERROR' | 'RAN'

export interface TestResult {
  position: number
  kind: 'SAMPLE' | 'HIDDEN' | 'CUSTOM'
  verdict: Verdict
  input: string | null
  expectedOutput: string | null
  actualOutput: string | null
  errorOutput: string | null
  timeMs: number | null
  memoryKb: number | null
}

export interface Submission {
  id: number
  kind: 'RUN' | 'SUBMIT'
  language: Language
  source: string
  verdict: Verdict
  passed: number
  total: number
  compileOutput: string | null
  createdAt: string
  results: TestResult[]
}

export interface FinalEvaluation {
  id: number
  submissionId: number
  passPercentage: number
  reasoningScore: number | null
  aiReviewed: boolean
  implementationScore: number | null
  readabilityScore: number | null
  qualityScore: number | null
  consistencyScore: number | null
  consistencyNote: string | null
  approachDiffers: boolean
  approachAcknowledged: boolean
  estimatedTime: string | null
  estimatedSpace: string | null
  complexityNote: string | null
  expectedComplexity: string | null
  slowestTestMs: number | null
  peakMemoryKb: number | null
  potentialIssues: string[]
  suggestions: string[]
  summary: string | null
  rubric: { name: string; weight: number; meaning: string }[]
  createdAt: string
}

export interface Session {
  id: number
  state: SessionState
  nextAction: { code: string; title: string; message: string }
  problem: ProblemDetail
  analysis: Analysis | null
  skillLevel: SkillLevel
  language: Language
  pseudocodeDraft: string | null
  codeDrafts: Partial<Record<Language, string>>
  starterCode: Partial<Record<Language, string>>
  exploratory: boolean
  exploratoryReason: string | null
  canRevealSolution: boolean
  solutionRevealed: boolean
  hasReferenceSolution: boolean
  solvedAt: string | null
  aiConfigured: boolean
  executionConfigured: boolean
  attempts: Attempt[]
  hints: Hint[]
  lastSubmission: Submission | null
  finalEvaluation: FinalEvaluation | null
}

export interface MentorMessage {
  author: 'STUDENT' | 'MENTOR'
  content: string
  createdAt: string
}

export interface TimelineEntry {
  kind: 'REASONING' | 'HINT' | 'CODE' | 'SOLVED'
  at: string
  title: string
  content: string | null
  score: number | null
  scoreChange: number | null
  issues: string[]
  fixed: string[]
  improvements: string[]
}

export type Understanding = 'STRONG' | 'PARTIAL' | 'WEAK'

export interface Explanation {
  whyItWorks: string
  dataStructure: string
  edgeCases: string
  complexity: string
  understanding: Understanding
  feedback: string
  gaps: string[]
  createdAt: string
}

export interface WhatIf {
  questions: string[]
  answers: { question: string; answer: string; understanding: Understanding; feedback: string; createdAt: string }[]
}

export interface Totals {
  attempted: number
  solved: number
  streakDays: number
  reasoningAccuracy: number | null
  implementationAccuracy: number | null
  hintsUsed: number
}

export interface DayActivity {
  date: string
  reasoningAttempts: number
  codeSubmissions: number
  solved: number
}

export interface TopicMastery {
  topic: Topic
  label: string
  attempted: number
  solved: number
  averageReasoning: number | null
  hintsUsed: number
  mastery: number
}

export interface Mistake {
  category: string
  label: string
  tip: string
  occurrences: number
  corrected: number
  lastProblemId: number | null
  lastProblemTitle: string | null
  lastSeenAt: string
  practiceTopics: Topic[]
}

export interface Recommendation {
  problemId: number
  title: string
  topic: Topic
  difficulty: Difficulty
  points: number
  reasons: string[]
}

export interface Dashboard {
  displayName: string
  totals: Totals
  week: DayActivity[]
  topics: TopicMastery[]
  mistakes: Mistake[]
  activity: { sessionId: number; problemTitle: string; type: string; detail: string | null; at: string }[]
  continueLearning: {
    sessionId: number; problemId: number; title: string; topic: Topic
    difficulty: Difficulty; state: SessionState; updatedAt: string
  }[]
  recommendations: Recommendation[]
}

export interface Analytics {
  totals: Totals
  days: DayActivity[]
  topics: TopicMastery[]
  reasoning: { at: string; problemTitle: string; attemptNo: number; score: number }[]
  submissions: { at: string; problemTitle: string; passed: number; total: number }[]
  history: {
    sessionId: number; title: string; topic: Topic; difficulty: Difficulty; state: SessionState
    reasoningAttempts: number; firstReasoningScore: number | null; bestReasoningScore: number | null
    codeSubmissions: number; implementationScore: number | null; hintsUsed: number
    solved: boolean; solutionRevealedBeforeSolving: boolean; updatedAt: string
  }[]
}

export interface UsageNumbers {
  requests: number
  cached: number
  errors: number
  /** Null when the provider reported no tokens. */
  inputTokens: number | null
  outputTokens: number | null
  estimatedCost: number | null
  averageLatencyMs: number | null
}

export interface AiUsage extends UsageNumbers {
  configured: boolean
  provider: string
  model: string
  pricesConfigured: boolean
  tokensToday: number
  dailyTokenLimit: number
  rows: (UsageNumbers & { operation: string; model: string })[]
}

export interface AdminProblem {
  id?: number
  slug: string
  title: string
  topic: Topic
  difficulty: Difficulty
  description: string
  inputFormat: string
  outputFormat: string
  constraints: string
  explanation: string | null
  expectedTime: string
  expectedSpace: string
  objective: string
  concepts: string[]
  edgeCases: string[]
  dataStructures: string[]
  hints: string[]
  referenceSolution: string | null
  inputValidator: string | null
  published: boolean
  tests: { kind: 'SAMPLE' | 'HIDDEN'; input: string; expectedOutput: string }[]
}
