import { ArrowRight } from 'lucide-react'
import { type FormEvent } from 'react'
import { BulletList, Button, ButtonLink, Notice, TextArea } from '../../components/ui'
import { messageOf } from '../../lib/api'
import type { Session } from '../../lib/types'
import { AnalysisView } from './ProblemPanel'
import { useStep } from './useSession'

export function UnderstandStep({ session }: { session: Session }) {
  const analyze = useStep<{ clarification: string }>(session, 'analysis')
  const { analysis } = session
  const waiting = session.state === 'PROBLEM_ANALYSIS'

  const clarify = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    analyze.mutate({ clarification: String(new FormData(event.currentTarget).get('clarification')) })
  }

  return (
    <div className="h-full overflow-y-auto p-5 sm:p-6">
      <div className="mx-auto max-w-2xl space-y-6">
        <h2 className="text-lg font-semibold">Before you plan</h2>
        {analyze.isError && <Notice tone="bad">{messageOf(analyze.error)}</Notice>}

        {!analysis && (
          session.aiConfigured
            ? <><p className="text-muted">The agent reads your problem and lists the objective, the limits and the edge cases. If something is unclear, it asks you.</p><Button busy={analyze.isPending} onClick={() => analyze.mutate({ clarification: '' })}>Analyse this problem</Button></>
            : <Notice tone="warn" title="This problem cannot be analysed yet">Your own problems need the AI service, and it is not set up on this server. Problems from the library work without it.</Notice>
        )}

        {analysis?.needsClarification && waiting && (
          <form onSubmit={clarify} className="space-y-4 rounded-lg border border-warn/40 p-4">
            <div>
              <h3 className="font-semibold">Some details are missing</h3>
              <p className="mb-3 mt-1 text-sm text-muted">Answer these questions, so that the feedback is about the right problem.</p>
              <BulletList items={analysis.clarifyingQuestions} />
            </div>
            <TextArea label="Your answers" name="clarification" rows={5} maxLength={3000} required />
            <Button type="submit" busy={analyze.isPending}>Send answers</Button>
          </form>
        )}

        {analysis && !(analysis.needsClarification && waiting) && (
          <>
            <AnalysisView analysis={analysis} />
            <ButtonLink to={`/learn/${session.problem.id}/reasoning`}>{session.attempts.length ? 'Go to my approach' : 'Write my approach'} <ArrowRight size={16} aria-hidden /></ButtonLink>
          </>
        )}
      </div>
    </div>
  )
}
