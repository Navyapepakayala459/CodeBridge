import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { type FormEvent, useState } from 'react'
import { useNavigate } from 'react-router'
import { CodeBlock, RichText } from '../../components/RichText'
import { Badge, BulletList, Button, Card, Loading, Meter, Notice, SelectField, TextArea } from '../../components/ui'
import { api, messageOf } from '../../lib/api'
import { dateTime, LANGUAGES } from '../../lib/labels'
import type { Explanation, FinalEvaluation, Language, Session, TimelineEntry, Understanding, WhatIf } from '../../lib/types'
import { useStep } from './useSession'

export function ReviewStep({ session }: { session: Session }) {
  const navigate = useNavigate()
  const restart = useStep(session, 'restart')
  const solved = session.solvedAt !== null
  return (
    <div className="mx-auto max-w-5xl space-y-6 p-4 sm:p-8">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-xl font-semibold">{solved ? 'Your evaluation' : 'Your work so far'}</h2>
        {solved && <Button variant="secondary" busy={restart.isPending} onClick={() => restart.mutate(undefined, { onSuccess: () => navigate(`/learn/${session.problem.id}/reasoning`) })}>Practise again</Button>}
      </div>
      {restart.isError && <Notice tone="bad">{messageOf(restart.error)}</Notice>}
      {session.finalEvaluation && <Evaluation session={session} evaluation={session.finalEvaluation} />}
      {solved && <Explain session={session} />}
      {solved && <WhatIfMode session={session} />}
      <Timeline session={session} />
      <ReferenceSolution session={session} />
    </div>
  )
}

const percent = (value: number | null) => (value === null ? 'Not reviewed' : `${value}%`)

function Evaluation({ session, evaluation: e }: { session: Session; evaluation: FinalEvaluation }) {
  const review = useStep(session, 'evaluation')
  const acknowledge = useStep(session, 'evaluation/acknowledge')
  const scores: [string, number | null][] = [
    ['Tests passed', e.passPercentage],
    ['Reasoning', e.reasoningScore],
    ['Implementation', e.implementationScore],
    ['Readability', e.readabilityScore],
    ['Code quality', e.qualityScore],
    ['Match with your approach', e.consistencyScore],
  ]
  return (
    <>
      {!e.aiReviewed && (
        <Notice tone="warn" title="Your code passed, but it was not reviewed" action={session.aiConfigured && <Button variant="secondary" busy={review.isPending} onClick={() => review.mutate()}>Review it now</Button>}>
          Only measured values are shown. {review.isError && messageOf(review.error)}
        </Notice>
      )}
      <Card>
        {e.summary && <div className="mb-5"><RichText text={e.summary} /></div>}
        <dl className="grid gap-x-8 gap-y-5 sm:grid-cols-2 lg:grid-cols-3">
          {scores.map(([name, value]) => (
            <div key={name}>
              <div className="mb-1.5 flex justify-between gap-2"><dt>{name}</dt><dd className={`tabular-nums ${value === null ? 'text-muted' : 'font-semibold'}`}>{percent(value)}</dd></div>
              {value !== null && <Meter value={value} label={name} />}
            </div>
          ))}
        </dl>
        <details className="mt-5 text-sm">
          <summary className="w-fit text-muted hover:text-text">How these scores are made</summary>
          <ul className="mt-3 space-y-1.5">{e.rubric.map((r) => <li key={r.name}><span className="font-medium">{r.name}{r.weight > 0 && ` (${r.weight}%)`}.</span> <span className="text-muted">{r.meaning}</span></li>)}</ul>
        </details>
      </Card>

      {e.consistencyNote && (
        <Card title="Your code and your approach">
          <RichText text={e.consistencyNote} />
          {e.approachDiffers && (e.approachAcknowledged
            ? <p className="mt-3 text-sm text-muted">You confirmed that you changed your approach on purpose.</p>
            : <div className="mt-4 flex flex-wrap items-center gap-3"><p className="text-sm">Did you choose a different approach while coding?</p><Button variant="secondary" busy={acknowledge.isPending} onClick={() => acknowledge.mutate()}>Yes, on purpose</Button></div>)}
          {acknowledge.isError && <p role="alert" className="mt-2 text-sm text-bad">{messageOf(acknowledge.error)}</p>}
        </Card>
      )}

      <Card title="Speed and memory">
        <dl className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          <Value name="Estimated time" value={e.estimatedTime} />
          <Value name="Estimated space" value={e.estimatedSpace} />
          <Value name="Slowest test, measured" value={e.slowestTestMs === null ? null : `${e.slowestTestMs} ms`} />
          <Value name="Peak memory, measured" value={e.peakMemoryKb === null ? null : `${(e.peakMemoryKb / 1024).toFixed(1)} MB`} />
        </dl>
        <div className="mt-4 space-y-1 text-sm text-muted">
          {e.complexityNote && <RichText text={e.complexityNote} />}
          {e.expectedComplexity && <p>Expected for this problem: {e.expectedComplexity}.</p>}
          <p>Complexity is estimated from your code. Time and memory were measured by the code runner.</p>
        </div>
      </Card>

      {(e.potentialIssues.length > 0 || e.suggestions.length > 0) && (
        <Card title="Ideas for a better version">
          <div className="grid gap-6 sm:grid-cols-2">
            {e.potentialIssues.length > 0 && <div><h3 className="mb-1.5 text-sm font-semibold">Possible issues</h3><BulletList items={e.potentialIssues} /></div>}
            {e.suggestions.length > 0 && <div><h3 className="mb-1.5 text-sm font-semibold">Suggestions</h3><BulletList items={e.suggestions} /></div>}
          </div>
        </Card>
      )}
    </>
  )
}

function Value({ name, value }: { name: string; value: string | null }) {
  return <div><dt className="text-sm text-muted">{name}</dt><dd className={`mt-0.5 ${value ? 'font-mono font-medium' : 'text-muted'}`}>{value ?? 'Not available'}</dd></div>
}

function UnderstandingBadge({ value }: { value: Understanding }) {
  const look = { STRONG: ['good', 'Strong understanding'], PARTIAL: ['warn', 'Partly understood'], WEAK: ['bad', 'Look at this again'] } as const
  return <Badge tone={look[value][0]}>{look[value][1]}</Badge>
}

const questions = [
  ['whyItWorks', 'Why does your algorithm give the right answer?'],
  ['dataStructure', 'Why did you choose this data structure, or none?'],
  ['edgeCases', 'Which edge cases does it handle, and how?'],
  ['complexity', 'What is its time and space complexity, and why?'],
] as const

function Explain({ session }: { session: Session }) {
  const queryClient = useQueryClient()
  const key = ['explanation', session.id]
  const { data, isPending } = useQuery({ queryKey: key, queryFn: () => api<Explanation | null>(`/sessions/${session.id}/explanation`) })
  const send = useMutation({
    mutationFn: (body: object) => api<Explanation>(`/sessions/${session.id}/explanation`, 'POST', body),
    onSuccess: (result) => queryClient.setQueryData(key, result),
  })
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    send.mutate(Object.fromEntries(new FormData(event.currentTarget)))
  }
  if (isPending) return null
  return (
    <Card title="Explain your solution" action={data && <UnderstandingBadge value={data.understanding} />}>
      {data && (
        <div className="mb-5 space-y-3">
          <RichText text={data.feedback} />
          {data.gaps.length > 0 && <div><h3 className="mb-1.5 text-sm font-semibold">Think about</h3><BulletList items={data.gaps} /></div>}
        </div>
      )}
      <details open={!data}>
        <summary className={data ? 'w-fit text-sm text-muted hover:text-text' : 'hidden'}>Change my explanation</summary>
        <form onSubmit={submit} className="mt-2 grid gap-4 sm:grid-cols-2">
          {questions.map(([name, label]) => <TextArea key={name} label={label} name={name} rows={3} maxLength={2000} required defaultValue={data?.[name]} />)}
          <div className="space-y-3 sm:col-span-2">
            {send.isError && <Notice tone="bad">{messageOf(send.error)}</Notice>}
            <Button type="submit" busy={send.isPending} disabled={!session.aiConfigured}>Check my explanation</Button>
          </div>
        </form>
      </details>
    </Card>
  )
}

function WhatIfMode({ session }: { session: Session }) {
  const queryClient = useQueryClient()
  const key = ['what-if', session.id]
  const { data } = useQuery({ queryKey: key, queryFn: () => api<WhatIf>(`/sessions/${session.id}/what-if`) })
  const send = useMutation({
    mutationFn: (body: object) => api<WhatIf>(`/sessions/${session.id}/what-if`, 'POST', body),
    onSuccess: (result) => queryClient.setQueryData(key, result),
  })
  if (!data) return null
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = event.currentTarget
    send.mutate(Object.fromEntries(new FormData(form)), { onSuccess: () => { (form.elements.namedItem('answer') as HTMLTextAreaElement).value = '' } })
  }
  return (
    <Card title="What if the problem changed?">
      <form onSubmit={submit} className="space-y-4">
        <SelectField label="Challenge" name="question" options={Object.fromEntries(data.questions.map((q) => [q, q]))} />
        <TextArea label="How would your solution change?" name="answer" rows={3} maxLength={2000} required />
        {send.isError && <Notice tone="bad">{messageOf(send.error)}</Notice>}
        <Button type="submit" busy={send.isPending} disabled={!session.aiConfigured}>Check my answer</Button>
      </form>
      {data.answers.length > 0 && (
        <ul className="mt-6 space-y-5 border-t border-line pt-5">
          {data.answers.map((a, i) => (
            <li key={i} className="space-y-1.5">
              <p className="flex flex-wrap items-center gap-2 font-medium">{a.question} <UnderstandingBadge value={a.understanding} /></p>
              <p className="whitespace-pre-line break-words text-sm text-muted">{a.answer}</p>
              <RichText text={a.feedback} />
            </li>
          ))}
        </ul>
      )}
    </Card>
  )
}

const dotColor = { REASONING: 'bg-accent', HINT: 'bg-warn', CODE: 'bg-muted', SOLVED: 'bg-good' }

function Timeline({ session }: { session: Session }) {
  const { data } = useQuery({ queryKey: ['timeline', session.id], queryFn: () => api<TimelineEntry[]>(`/sessions/${session.id}/timeline`) })
  return (
    <Card title="How your reasoning developed">
      {!data ? <Loading /> : (
        <ol className="space-y-5 border-l border-line pl-5">
          {data.map((t, i) => (
            <li key={i} className="relative">
              <span className={`absolute -left-[25.5px] top-1.5 size-2.5 rounded-full ring-4 ring-surface ${dotColor[t.kind]}`} aria-hidden />
              <p className="flex flex-wrap items-center gap-x-3 gap-y-1">
                <span className="font-medium">{t.title}</span>
                {t.score !== null && <span className="text-sm text-muted">Score {t.score}{t.scoreChange ? ` (${t.scoreChange > 0 ? '+' : ''}${t.scoreChange})` : ''}</span>}
                <time dateTime={t.at} className="text-sm text-muted">{dateTime(t.at)}</time>
              </p>
              <div className="mt-1.5 flex flex-wrap gap-1.5">
                {t.fixed.map((f) => <Badge key={f} tone="good">Fixed: {f}</Badge>)}
                {t.issues.map((f) => <Badge key={f} tone="warn">Found: {f}</Badge>)}
              </div>
              {t.improvements.length > 0 && <div className="mt-2 text-sm text-muted"><BulletList items={t.improvements} /></div>}
              {t.content && (t.kind === 'HINT'
                ? <div className="mt-1.5 text-sm"><RichText text={t.content} /></div>
                : <details className="mt-1.5"><summary className="w-fit text-sm text-muted hover:text-text">Show {t.kind === 'REASONING' ? 'the approach' : 'the code'}</summary><div className="mt-2"><CodeBlock>{t.content}</CodeBlock></div></details>)}
            </li>
          ))}
        </ol>
      )}
    </Card>
  )
}

export function ReferenceSolution({ session }: { session: Session }) {
  const [asked, setAsked] = useState(false)
  const show = useMutation({ mutationFn: () => api<{ language: Language; source: string }>(`/sessions/${session.id}/solution`, 'POST') })
  if (!session.hasReferenceSolution || !session.canRevealSolution) return null
  const early = session.solvedAt === null
  return (
    <Card title="Reference solution">
      {show.data ? <CodeBlock label={LANGUAGES[show.data.language]}>{show.data.source}</CodeBlock> : early && asked ? (
        <div className="space-y-3">
          <p>You have not solved this yet. Your report will say that you saw the solution first.</p>
          <div className="flex flex-wrap gap-2"><Button busy={show.isPending} onClick={() => show.mutate()}>Show it anyway</Button><Button variant="ghost" onClick={() => setAsked(false)}>Keep trying</Button></div>
        </div>
      ) : <Button variant="secondary" busy={show.isPending} onClick={() => (early ? setAsked(true) : show.mutate())}>Show the reference solution</Button>}
      {show.isError && <p role="alert" className="mt-3 text-sm text-bad">{messageOf(show.error)}</p>}
    </Card>
  )
}
