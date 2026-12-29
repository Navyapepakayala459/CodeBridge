import { diffLines } from 'diff'
import { BadgeCheck, CircleHelp } from 'lucide-react'
import { useState } from 'react'
import { CodeBlock, RichText } from '../../components/RichText'
import { Badge, Button, Empty, Tabs } from '../../components/ui'
import { ago } from '../../lib/labels'
import type { Attempt, Counterexample, Session } from '../../lib/types'

type Tab = 'counterexamples' | 'revisions'

export function ReasoningResults({ session, onRestore }: { session: Session; onRestore: (content: string) => void }) {
  const [tab, setTab] = useState<Tab>('counterexamples')
  const examples = session.attempts.at(-1)?.evaluation?.counterexamples ?? []
  return (
    <div className="flex h-full flex-col bg-surface">
      <Tabs
        label="Reasoning results"
        active={tab}
        onChange={setTab}
        tabs={[
          { id: 'counterexamples', label: `Counterexamples${examples.length ? ` (${examples.length})` : ''}` },
          { id: 'revisions', label: `Revisions${session.attempts.length ? ` (${session.attempts.length})` : ''}` },
        ]}
      />
      <div className="min-h-0 flex-1 overflow-y-auto p-4">
        {tab === 'revisions' ? <Revisions attempts={session.attempts} onRestore={onRestore} /> : examples.length ? (
          <ul className="space-y-5">{examples.map((c) => <li key={c.id}><CounterexampleView example={c} /></li>)}</ul>
        ) : (
          <Empty title={session.attempts.length ? 'No counterexample for this version' : 'Inputs that break your idea appear here'}>
            {session.attempts.length ? undefined : 'Check your approach first.'}
          </Empty>
        )}
      </div>
    </div>
  )
}

export function CounterexampleView({ example: c }: { example: Counterexample }) {
  const verified = c.verification === 'VERIFIED'
  return (
    <article className="space-y-3">
      <div className="flex flex-wrap items-center gap-2">
        <h3 className="font-medium">{c.categoryLabel}</h3>
        <Badge tone={verified ? 'good' : 'warn'}>{verified ? <BadgeCheck size={13} aria-hidden /> : <CircleHelp size={13} aria-hidden />}{verified ? 'Verified' : 'Unverified'}</Badge>
        <span className="text-sm text-muted">{c.verificationNote}</span>
      </div>
      <div className="grid gap-3 sm:grid-cols-3">
        <CodeBlock label="Input">{c.input}</CodeBlock>
        <CodeBlock label="Expected output">{c.expectedOutput}</CodeBlock>
        <CodeBlock label="Your steps would give">{c.predictedOutput}</CodeBlock>
      </div>
      {c.pseudocodeStep && <p className="text-sm">Look at this step: <code className="rounded bg-surface-2 px-1.5 py-0.5 font-mono text-[13px]">{c.pseudocodeStep}</code></p>}
      <RichText text={c.explanation} />
      {c.guidance && <div className="border-l-2 border-accent pl-3"><RichText text={c.guidance} /></div>}
    </article>
  )
}

function Revisions({ attempts, onRestore }: { attempts: Attempt[]; onRestore: (content: string) => void }) {
  const [from, setFrom] = useState(Math.max(0, attempts.length - 2))
  const [to, setTo] = useState(attempts.length - 1)
  if (attempts.length === 0) return <Empty title="No version yet">Each version that you check is kept here, so you can see how your idea developed.</Empty>

  const before = attempts[from]
  const after = attempts[Math.max(0, to)]
  const name = (a: Attempt) => `Version ${a.attemptNo}${a.evaluation ? `, score ${a.evaluation.score}` : ', not checked'}`
  const pick = (label: string, value: number, set: (i: number) => void) => (
    <label className="flex items-center gap-2 text-sm">
      <span className="text-muted">{label}</span>
      <select value={value} onChange={(e) => set(Number(e.target.value))} className="rounded-md border border-line bg-surface px-2 py-1.5">
        {attempts.map((a, i) => <option key={a.attemptNo} value={i}>{name(a)}</option>)}
      </select>
    </label>
  )

  return (
    <div className="space-y-3">
      <div className="flex flex-wrap items-center gap-3">
        {attempts.length > 1 && pick('Compare', from, setFrom)}
        {pick(attempts.length > 1 ? 'with' : 'Show', Math.max(0, to), setTo)}
        <Button variant="ghost" onClick={() => onRestore(after.content)}>Put version {after.attemptNo} in the editor</Button>
      </div>
      <pre className="overflow-x-auto rounded-md border border-line bg-bg py-2 font-mono text-[13px] leading-6">
        {diffLines(attempts.length > 1 ? before.content : after.content, after.content).flatMap((part, i) => {
          const sign = part.added ? '+' : part.removed ? '-' : ' '
          const look = part.added ? 'bg-good/12' : part.removed ? 'bg-bad/12' : ''
          return part.value.replace(/\n$/, '').split('\n').map((line, j) => (
            <div key={`${i}-${j}`} className={`px-3 ${look}`}><span className="mr-3 select-none text-muted">{sign}</span>{line}</div>
          ))
        })}
      </pre>
      <p className="text-sm text-muted">Version {after.attemptNo} was checked {ago(after.createdAt)}.</p>
    </div>
  )
}
