import { CheckCircle2, CircleX, Play } from 'lucide-react'
import { CodeBlock } from '../../components/RichText'
import { Badge, Button, Empty, Loading, Notice, Tabs } from '../../components/ui'
import { VERDICTS } from '../../lib/labels'
import type { Submission, TestResult } from '../../lib/types'

export type ResultsTab = 'results' | 'custom'

interface Props {
  tab: ResultsTab
  onTab: (tab: ResultsTab) => void
  result: Submission | null
  busy: boolean
  error: string | null
  customInput: string
  onCustomInput: (text: string) => void
  onRunCustom: () => void
  canRun: boolean
}

export function TestResults({ tab, onTab, result, busy, error, customInput, onCustomInput, onRunCustom, canRun }: Props) {
  return (
    <div className="flex h-full flex-col bg-surface">
      <Tabs label="Code results" active={tab} onChange={onTab} tabs={[{ id: 'results', label: 'Test results' }, { id: 'custom', label: 'Custom input' }]} />
      <div className="min-h-0 flex-1 overflow-y-auto p-4">
        {tab === 'custom' ? (
          <div className="space-y-3">
            <textarea aria-label="Custom input" value={customInput} onChange={(e) => onCustomInput(e.target.value)} rows={5} maxLength={5000} spellCheck={false} placeholder="Type the input that your program should read" className="w-full rounded-md border border-line bg-bg px-3 py-2 font-mono text-sm" />
            <Button variant="secondary" icon={Play} busy={busy} disabled={!canRun || !customInput.trim()} onClick={onRunCustom}>Run with this input</Button>
          </div>
        ) : busy ? <Loading label="Running your code" /> : error ? <Notice tone="bad">{error}</Notice> : result ? <Results result={result} /> : (
          <Empty title="No results yet">Run checks the examples. Submit checks the hidden tests as well.</Empty>
        )}
      </div>
    </div>
  )
}

function Results({ result: r }: { result: Submission }) {
  const good = r.verdict === 'ACCEPTED' || r.verdict === 'RAN'
  return (
    <div className="space-y-4">
      <p className="flex flex-wrap items-center gap-2" role="status">
        <span className={`text-lg font-semibold ${good ? 'text-good' : 'text-bad'}`}>{VERDICTS[r.verdict]}</span>
        {r.verdict !== 'RAN' && r.verdict !== 'COMPILATION_ERROR' && <span className="text-muted">{r.passed} of {r.total} tests passed{r.kind === 'RUN' ? ' (examples only)' : ''}</span>}
      </p>
      {r.compileOutput && <CodeBlock label="Compiler message">{r.compileOutput}</CodeBlock>}
      {r.verdict !== 'COMPILATION_ERROR' && <ul className="divide-y divide-line rounded-md border border-line">{r.results.map((t) => <li key={t.position}><Test test={t} /></li>)}</ul>}
    </div>
  )
}

function Test({ test: t }: { test: TestResult }) {
  const good = t.verdict === 'ACCEPTED' || t.verdict === 'RAN'
  const name = { SAMPLE: 'Example', HIDDEN: 'Hidden test', CUSTOM: 'Your input' }[t.kind]
  const head = (
    <span className="flex flex-1 flex-wrap items-center gap-x-3 gap-y-1 text-sm">
      {good ? <CheckCircle2 size={17} className="text-good" aria-hidden /> : <CircleX size={17} className="text-bad" aria-hidden />}
      <span className="font-medium">{name}{t.kind !== 'CUSTOM' && ` ${t.position}`}</span>
      <Badge tone={good ? 'good' : 'bad'}>{VERDICTS[t.verdict]}</Badge>
      <span className="ml-auto tabular-nums text-muted">
        {t.timeMs !== null && `${t.timeMs} ms`}{t.memoryKb !== null && `, ${(t.memoryKb / 1024).toFixed(1)} MB`}
      </span>
    </span>
  )
  if (t.kind === 'HIDDEN') return <div className="flex px-3 py-2.5">{head}</div>
  return (
    <details open={!good || t.kind === 'CUSTOM'}>
      <summary className="flex px-3 py-2.5 hover:bg-surface-2/50">{head}</summary>
      <div className="grid gap-3 px-3 pb-3 sm:grid-cols-3">
        {t.input !== null && <CodeBlock label="Input">{t.input}</CodeBlock>}
        {t.expectedOutput !== null && <CodeBlock label="Expected">{t.expectedOutput}</CodeBlock>}
        {t.actualOutput !== null && <CodeBlock label="Your output">{t.actualOutput}</CodeBlock>}
        {t.errorOutput && <div className="sm:col-span-3"><CodeBlock label="Error output">{t.errorOutput}</CodeBlock></div>}
      </div>
    </details>
  )
}
