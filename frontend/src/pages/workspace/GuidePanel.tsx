import { ArrowRight, Lightbulb, Send } from 'lucide-react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { type FormEvent, useEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import { RichText } from '../../components/RichText'
import { Badge, BulletList, Button, ButtonLink, Empty, Loading, Meter, Notice, Tabs } from '../../components/ui'
import { api, messageOf } from '../../lib/api'
import type { MentorMessage, ReasoningView, Session } from '../../lib/types'
import { isCodeOpen, type Step } from './StageBar'
import { useStep } from './useSession'

type Tab = 'feedback' | 'hints' | 'mentor'

export function GuidePanel({ session, step, onExplore }: { session: Session; step: Step; onExplore: () => void }) {
  const [tab, setTab] = useState<Tab>('feedback')
  const hint = useStep(session, 'hints')
  const exploratory = useStep(session, 'exploratory')
  const { nextAction, problem } = session

  let action = null
  if (nextAction.code === 'WRITE_PSEUDOCODE' && step !== 'reasoning') action = <ButtonLink to={`/learn/${problem.id}/reasoning`}>Write my approach</ButtonLink>
  else if (isCodeOpen(session) && nextAction.code !== 'REFLECT' && step !== 'code') action = <ButtonLink to={`/learn/${problem.id}/code`}>Open the code editor <ArrowRight size={16} aria-hidden /></ButtonLink>
  else if (nextAction.code === 'REFLECT') action = <ButtonLink to={`/learn/${problem.id}/review`}>See my evaluation <ArrowRight size={16} aria-hidden /></ButtonLink>

  return (
    <div className="flex h-full flex-col bg-surface">
      <section aria-label="Next step" className="shrink-0 border-b border-line bg-accent/8 p-4" aria-live="polite">
        <h2 className="font-semibold">{nextAction.title}</h2>
        <p className="mt-1 text-sm text-muted">{nextAction.message}</p>
        {action && <div className="mt-3">{action}</div>}
        {session.exploratoryReason && (
          <div className="mt-3 text-sm">
            <p>{session.exploratoryReason} You can also test the idea in code.</p>
            <Button variant="secondary" className="mt-2" busy={exploratory.isPending} onClick={() => exploratory.mutate(undefined, { onSuccess: onExplore })}>Code in exploratory mode</Button>
            {exploratory.isError && <p role="alert" className="mt-2 text-bad">{messageOf(exploratory.error)}</p>}
          </div>
        )}
        {session.canRevealSolution && !session.solvedAt && (
          <p className="mt-3 text-sm"><Link to={`/learn/${problem.id}/review`} className="text-accent hover:underline">Review my attempts or open the reference solution</Link></p>
        )}
      </section>
      <Tabs label="Guidance" active={tab} onChange={setTab} tabs={[{ id: 'feedback', label: 'Feedback' }, { id: 'hints', label: `Hints${session.hints.length ? ` (${session.hints.length})` : ''}` }, { id: 'mentor', label: 'Mentor' }]} />
      <div className="min-h-0 flex-1 overflow-y-auto p-4">
        {tab === 'feedback' && <Feedback session={session} />}
        {tab === 'hints' && (
          <div className="space-y-4">
            {session.hints.length === 0 && <p className="text-sm text-muted">Try it on your own first. A hint starts small and becomes clearer only when you need more.</p>}
            <ol className="space-y-4">
              {session.hints.map((h) => (
                <li key={h.id} className="rounded-md border border-line p-3">
                  <p className="mb-1.5 flex items-center gap-2 text-sm font-medium"><Lightbulb size={15} className="text-warn" aria-hidden /> Level {h.level}</p>
                  <RichText text={h.content} />
                  <p className="mt-2 text-xs text-muted">{h.levelReason}</p>
                </li>
              ))}
            </ol>
            <Button variant="secondary" icon={Lightbulb} busy={hint.isPending} disabled={!session.analysis} onClick={() => hint.mutate()}>{session.hints.length ? 'Ask for another hint' : 'Ask for a hint'}</Button>
            {hint.isError && <Notice tone="bad">{messageOf(hint.error)}</Notice>}
          </div>
        )}
        {tab === 'mentor' && <Mentor session={session} />}
      </div>
    </div>
  )
}

function Feedback({ session }: { session: Session }) {
  const latest = session.attempts.at(-1)
  if (!latest) {
    return session.aiConfigured
      ? <Empty title="No feedback yet">Write your approach and check it. The feedback appears here.</Empty>
      : <Notice tone="warn" title="The AI service is not set up">Your approach is saved, but it cannot be checked. After you submit it you can continue in exploratory mode, and the hints of library problems still work.</Notice>
  }
  if (!latest.evaluation) return <Notice tone="warn" title="This version was not checked">Your text is saved. Check it again in a moment.</Notice>
  return <Evaluation evaluation={latest.evaluation} />
}

const statusLook = {
  READY: { tone: 'good', label: 'Ready to code' },
  NEEDS_REVISION: { tone: 'warn', label: 'Needs revision' },
  UNCERTAIN: { tone: 'neutral', label: 'Not certain' },
} as const

function Evaluation({ evaluation: e }: { evaluation: ReasoningView }) {
  const { tone, label } = statusLook[e.status]
  return (
    <div className="space-y-5">
      <div className="flex items-end justify-between gap-3">
        <p><span className="text-3xl font-semibold">{e.score}</span><span className="text-muted"> / 100</span></p>
        <Badge tone={tone}>{label}</Badge>
      </div>

      {e.errors.length > 0 && (
        <section>
          <h3 className="mb-2 text-sm font-semibold">What to fix</h3>
          <ul className="space-y-4">
            {e.errors.map((error, i) => (
              <li key={i} className="border-l-2 border-warn pl-3">
                <p className="flex flex-wrap items-center gap-2 font-medium">{error.categoryLabel} {error.severity === 'HIGH' && <Badge tone="bad">Gives a wrong answer</Badge>}</p>
                {error.pseudocodeStep && <code className="mt-1 block break-words font-mono text-[13px] text-muted">{error.pseudocodeStep}</code>}
                <div className="mt-1 text-sm"><RichText text={error.description} /></div>
                <div className="mt-1.5 text-sm text-accent"><RichText text={error.guidance} /></div>
              </li>
            ))}
          </ul>
        </section>
      )}
      {e.missingRequirements.length > 0 && <Points title="Still missing" items={e.missingRequirements} />}
      {e.strengths.length > 0 && <Points title="What works" items={e.strengths} />}
      {e.improvements.length > 0 && <Points title="Could be better" items={e.improvements} />}

      <details className="text-sm">
        <summary className="font-semibold">How the score is made</summary>
        <ul className="mt-3 space-y-3">
          {e.parts.map((p) => (
            <li key={p.name}>
              <p className="mb-1 flex justify-between gap-2"><span>{p.name} <span className="text-muted">({p.weight}%)</span></span><span className="tabular-nums">{p.score}</span></p>
              <Meter value={p.score} label={p.name} />
              <p className="mt-1 text-muted">{p.meaning}</p>
            </li>
          ))}
        </ul>
        <p className="mt-3 text-muted">Confidence of this check: {e.confidence}%.</p>
      </details>
      <p className="text-xs text-muted">{e.limitations || 'An AI model wrote this feedback and it can be wrong. Trust a verified counterexample and your own trace first.'}</p>
    </div>
  )
}

function Points({ title, items }: { title: string; items: string[] }) {
  return <section className="text-sm"><h3 className="mb-1.5 font-semibold">{title}</h3><BulletList items={items} /></section>
}

function Mentor({ session }: { session: Session }) {
  const queryClient = useQueryClient()
  const key = ['mentor', session.id]
  const [text, setText] = useState('')
  const end = useRef<HTMLDivElement>(null)
  const { data, error } = useQuery({ queryKey: key, queryFn: () => api<MentorMessage[]>(`/sessions/${session.id}/mentor`) })
  const send = useMutation({
    mutationFn: (message: string) => api<MentorMessage[]>(`/sessions/${session.id}/mentor`, 'POST', { message }),
    onSuccess: (messages) => {
      queryClient.setQueryData(key, messages)
      setText('')
    },
  })
  useEffect(() => {
    end.current?.scrollIntoView({ block: 'nearest' })
  }, [data, send.isPending])

  if (error) return <Notice tone="bad">{messageOf(error)}</Notice>
  if (!data) return <Loading />

  const submit = (event?: FormEvent) => {
    event?.preventDefault()
    if (text.trim() && !send.isPending) send.mutate(text.trim())
  }

  return (
    <div className="flex min-h-full flex-col gap-4">
      {data.length === 0 && <p className="text-sm text-muted">The mentor answers with questions that move you forward. It does not write the solution for you.</p>}
      <ol className="space-y-4">
        {data.map((m, i) => (
          <li key={i} className={m.author === 'STUDENT' ? 'ml-6 rounded-md bg-surface-2 px-3 py-2' : ''}>
            <p className="mb-0.5 text-xs font-medium text-muted">{m.author === 'STUDENT' ? 'You' : 'Mentor'}</p>
            <RichText text={m.content} />
          </li>
        ))}
        {send.isPending && <li className="ml-6 rounded-md bg-surface-2 px-3 py-2 opacity-70"><p className="text-xs font-medium text-muted">You</p><p className="break-words">{send.variables}</p></li>}
      </ol>
      {send.isPending && <p role="status" className="text-sm text-muted">The mentor is thinking.</p>}
      <div ref={end} />
      {session.aiConfigured ? (
        <form onSubmit={submit} className="mt-auto space-y-2">
          {send.isError && <Notice tone="bad">{messageOf(send.error)}</Notice>}
          <textarea
            aria-label="Message to the mentor"
            rows={3}
            maxLength={2000}
            value={text}
            onChange={(e) => setText(e.target.value)}
            onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); submit() } }}
            placeholder="Which part are you unsure about?"
            className="w-full resize-none rounded-md border border-line bg-bg px-3 py-2 text-sm"
          />
          <Button type="submit" icon={Send} busy={send.isPending} disabled={!text.trim()}>Send</Button>
        </form>
      ) : <Notice tone="warn">The mentor needs the AI service, and it is not set up on this server.</Notice>}
    </div>
  )
}
