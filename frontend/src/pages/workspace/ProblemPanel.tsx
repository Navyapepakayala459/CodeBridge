import { useState } from 'react'
import { CodeBlock, RichText } from '../../components/RichText'
import { BulletList, Tabs } from '../../components/ui'
import { count, TOPICS } from '../../lib/labels'
import type { Analysis, Session } from '../../lib/types'
import type { Step } from './StageBar'

type Tab = 'problem' | 'analysis' | 'approach'

export function ProblemPanel({ session, step, pseudocode }: { session: Session; step: Step; pseudocode: string }) {
  const [tab, setTab] = useState<Tab>('problem')
  const tabs: { id: Tab; label: string }[] = [{ id: 'problem', label: 'Problem' }]
  if (step !== 'understand' && session.analysis) tabs.push({ id: 'analysis', label: 'Key points' })
  if (step === 'code') tabs.push({ id: 'approach', label: 'My approach' })
  const active = tabs.some((t) => t.id === tab) ? tab : 'problem'

  return (
    <div className="flex h-full flex-col bg-surface">
      <Tabs label="Problem information" tabs={tabs} active={active} onChange={setTab} />
      <div className="min-h-0 flex-1 overflow-y-auto p-4">
        {active === 'problem' && <Statement session={session} />}
        {active === 'analysis' && session.analysis && <AnalysisView analysis={session.analysis} />}
        {active === 'approach' && <CodeBlock>{pseudocode}</CodeBlock>}
      </div>
    </div>
  )
}

function Statement({ session: { problem } }: { session: Session }) {
  return (
    <article className="space-y-5">
      <p className="text-sm text-muted">{TOPICS[problem.topic]}</p>
      <RichText text={problem.description} />
      <Section title="Input"><RichText text={problem.inputFormat || 'Not specified'} /></Section>
      <Section title="Output"><RichText text={problem.outputFormat || 'Not specified'} /></Section>
      {problem.constraints && <Section title="Constraints"><RichText text={problem.constraints} /></Section>}
      {problem.samples.map((s, i) => (
        <Section key={i} title={problem.samples.length > 1 ? `Example ${i + 1}` : 'Example'}>
          <div className="space-y-2"><CodeBlock label="Input">{s.input}</CodeBlock><CodeBlock label="Output">{s.expectedOutput}</CodeBlock></div>
        </Section>
      ))}
      {problem.explanation && <Section title="Explanation"><RichText text={problem.explanation} /></Section>}
      {problem.clarifications && <Section title="Your clarifications"><RichText text={problem.clarifications} /></Section>}
      <p className="text-sm text-muted">{problem.hiddenTestCount > 0 ? `${count(problem.hiddenTestCount, 'hidden test')} will also check your code.` : 'Your code is checked with the examples above.'}</p>
    </article>
  )
}

function Section({ title, children }: { title: string; children: React.ReactNode }) {
  return <section><h3 className="mb-1.5 text-sm font-semibold">{title}</h3>{children}</section>
}

export function AnalysisView({ analysis: a }: { analysis: Analysis }) {
  const lists: [string, string[]][] = [
    ['What you are given', a.inputAttributes],
    ['What you must produce', a.outputRequirements],
    ['Limits', a.constraints],
    ['Edge cases to think about', a.edgeCases],
    ['Useful concepts', a.concepts],
  ]
  return (
    <div className="space-y-5">
      <Section title="Objective"><RichText text={a.objective} /></Section>
      {lists.filter(([, items]) => items.length > 0).map(([title, items]) => <Section key={title} title={title}><BulletList items={items} /></Section>)}
      {a.source === 'AI' && <p className="text-sm text-muted">This analysis was written by AI. Compare it with the statement.</p>}
    </div>
  )
}
