import { Check } from 'lucide-react'
import { Link } from 'react-router'
import { stageOf, STAGES } from '../../lib/labels'
import type { Session } from '../../lib/types'

export type Step = 'understand' | 'reasoning' | 'code' | 'review'
const stepOfStage: Step[] = ['understand', 'reasoning', 'reasoning', 'code', 'review']

export const isCodeOpen = (s: Session) => stageOf(s.state) >= 3
export const isReviewOpen = (s: Session) => s.solvedAt !== null || s.canRevealSolution

/** Where a student continues when they open the problem. */
export function currentStep(s: Session): Step {
  if (s.state === 'COMPLETED') return 'review'
  const untouched = s.attempts.length === 0 && !s.pseudocodeDraft
  return stageOf(s.state) <= 1 && untouched ? 'understand' : stepOfStage[stageOf(s.state)]
}

/** Shows how far the session is, and opens the stages that were already reached. */
export function StageBar({ session, step }: { session: Session; step: Step }) {
  const stage = stageOf(session.state)
  return (
    <nav aria-label="Learning stages" className="min-w-0 overflow-x-auto">
      <ol className="flex items-center gap-1">
        {STAGES.map((name, i) => {
          const target = stepOfStage[i]
          const done = i < stage || session.state === 'COMPLETED'
          const open = i <= stage || (target === 'review' && isReviewOpen(session))
          const viewed = target === step && (target !== 'reasoning' || i === Math.max(1, Math.min(2, stage)))
          const marker = (
            <>
              <span className={`flex size-5 items-center justify-center rounded-full text-[11px] font-semibold ${done ? 'bg-good/20 text-good' : i === stage ? 'bg-button text-white' : 'bg-surface-2 text-muted'}`}>
                {done ? <Check size={12} strokeWidth={3} aria-label="Done" /> : i + 1}
              </span>
              {/* Small screens show the name of the open stage only. */}
              <span className={viewed ? '' : 'sr-only sm:not-sr-only'}>{name}</span>
            </>
          )
          const look = 'flex items-center gap-1.5 whitespace-nowrap rounded-md px-2.5 py-1.5 text-sm'
          return (
            <li key={name}>
              {open
                ? <Link to={`/learn/${session.problem.id}/${target}`} aria-current={viewed ? 'step' : undefined} className={`${look} font-medium text-muted hover:text-text aria-[current=step]:bg-surface-2 aria-[current=step]:text-text`}>{marker}</Link>
                : <span aria-disabled="true" className={`${look} text-muted opacity-70`}>{marker}</span>}
            </li>
          )
        })}
      </ol>
    </nav>
  )
}
