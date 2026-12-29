import { ChevronFirst, Pause, Play, SkipBack, SkipForward } from 'lucide-react'
import { type FormEvent, useEffect, useState } from 'react'
import { useSearchParams } from 'react-router'
import { Badge, Button, Card, IconButton, PageHeader, TextField } from '../../components/ui'
import { useTitle } from '../../lib/useTitle'
import { type Algorithm, ALGORITHMS, type Frame, parseNumbers } from './algorithms'

const speeds = { '0.5': 'Slow', '1': 'Normal', '2': 'Fast' }

export default function VisualizerPage() {
  useTitle('Visualizer')
  const [params, setParams] = useSearchParams()
  const algorithm = ALGORITHMS.find((a) => a.id === params.get('algorithm')) ?? ALGORITHMS[0]
  return (
    <>
      <PageHeader title="Algorithm visualizer" description="Watch one of five algorithms run on your own numbers. It shows these algorithms only and does not trace other code." />
      <div className="mb-6 flex flex-wrap gap-2" role="group" aria-label="Algorithm">
        {ALGORITHMS.map((a) => (
          <button key={a.id} type="button" aria-pressed={a === algorithm} onClick={() => setParams({ algorithm: a.id }, { replace: true })} className="rounded-md border border-line bg-surface px-3 py-2 text-sm font-medium text-muted hover:bg-surface-2 aria-pressed:border-accent aria-pressed:text-accent">
            {a.name}
          </button>
        ))}
      </div>
      <Player key={algorithm.id} algorithm={algorithm} />
    </>
  )
}

function Player({ algorithm }: { algorithm: Algorithm }) {
  const { example } = algorithm
  const [frames, setFrames] = useState(() => algorithm.run(example.numbers, example.target))
  const [index, setIndex] = useState(0)
  const [playing, setPlaying] = useState(false)
  const [speed, setSpeed] = useState('1')
  const [errors, setErrors] = useState<{ numbers?: string; target?: string }>({})
  const [sorted, setSorted] = useState(false)

  const last = frames.length - 1
  const frame = frames[index]

  useEffect(() => {
    if (!playing) return
    if (index >= last) return setPlaying(false)
    const timer = setTimeout(() => setIndex(index + 1), 1100 / Number(speed))
    return () => clearTimeout(timer)
  }, [playing, index, last, speed])

  const go = (to: number) => {
    setPlaying(false)
    setIndex(Math.max(0, Math.min(last, to)))
  }

  const load = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const numbers = parseNumbers(String(form.get('numbers')))
    const targetText = String(form.get('target') ?? '0').trim()
    const next = {
      numbers: typeof numbers === 'string' ? numbers : undefined,
      target: /^[+-]?\d{1,4}$/.test(targetText) ? undefined : 'Enter a whole number',
    }
    setErrors(next)
    if (typeof numbers === 'string' || next.target) return
    const ordered = algorithm.needsSorted ? [...numbers].sort((a, b) => a - b) : numbers
    setSorted(ordered.some((n, i) => n !== numbers[i]))
    setFrames(algorithm.run(ordered, Number(targetText)))
    setIndex(0)
    setPlaying(false)
  }

  return (
    <div className="space-y-6">
      <Card>
        <p>{algorithm.idea} <span className="text-muted">{algorithm.complexity}</span></p>
        <form onSubmit={load} className="mt-4 flex flex-wrap items-start gap-3">
          <div className="min-w-56 flex-1"><TextField label="Numbers" name="numbers" defaultValue={example.numbers.join(' ')} error={errors.numbers} className="font-mono" /></div>
          {algorithm.needsTarget && <div className="w-32"><TextField label={algorithm.targetLabel ?? 'Target'} name="target" defaultValue={example.target} error={errors.target} className="font-mono" /></div>}
          <Button type="submit" variant="secondary" className="mt-7">Use these numbers</Button>
        </form>
        {sorted && <p role="status" className="mt-2 text-sm text-muted">Your numbers were sorted first, because this algorithm needs a sorted list.</p>}
      </Card>

      <div className="grid gap-6 lg:grid-cols-[3fr_2fr]">
        <Card className="flex flex-col">
          <ArrayView frame={frame} />
          <p className="mt-2 min-h-12 text-center" aria-live={playing ? 'off' : 'polite'}>{frame.note}</p>
          <div className="mt-auto border-t border-line pt-4">
            <input type="range" aria-label="Step" min={0} max={last} value={index} onChange={(e) => go(Number(e.target.value))} className="w-full accent-[var(--accent)]" />
            <div className="mt-2 flex flex-wrap items-center gap-1">
              <IconButton label="First step" icon={ChevronFirst} onClick={() => go(0)} disabled={index === 0} />
              <IconButton label="Previous step" icon={SkipBack} onClick={() => go(index - 1)} disabled={index === 0} />
              <Button icon={playing ? Pause : Play} onClick={() => { if (!playing && index === last) setIndex(0); setPlaying(!playing) }}>{playing ? 'Pause' : 'Play'}</Button>
              <IconButton label="Next step" icon={SkipForward} onClick={() => go(index + 1)} disabled={index === last} />
              <span className="ml-2 text-sm tabular-nums text-muted">Step {index + 1} of {frames.length}</span>
              <select aria-label="Speed" value={speed} onChange={(e) => setSpeed(e.target.value)} className="ml-auto rounded-md border border-line bg-surface px-2 py-1.5 text-sm">
                {Object.entries(speeds).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
              </select>
            </div>
          </div>
        </Card>

        <Card>
          <ol className="overflow-x-auto rounded-md border border-line bg-bg py-2 font-mono text-[13px] leading-7">
            {algorithm.code.map((line, i) => (
              <li key={line} aria-current={frame.line === i + 1 ? 'step' : undefined} className="flex gap-3 whitespace-pre px-3 aria-[current=step]:bg-accent/15">
                <span className="select-none text-muted">{i + 1}</span>{line}
              </li>
            ))}
          </ol>
          <dl className="mt-4 grid grid-cols-2 gap-x-4 gap-y-3 text-sm">
            <Fact name="Condition">{frame.condition ? <><code className="font-mono">{frame.condition}</code> <Badge tone={frame.conditionResult ? 'good' : 'neutral'}>{frame.conditionResult ? 'true' : 'false'}</Badge></> : '–'}</Fact>
            <Fact name="Output"><code className="font-mono">{frame.output || '–'}</code></Fact>
            <Fact name="Iteration">{frame.iteration || '–'}</Fact>
            <Fact name="Comparisons">{frame.comparisons}</Fact>
          </dl>
          <h2 className="mt-4 text-sm text-muted">Variables</h2>
          <dl className="mt-1 flex min-h-8 flex-wrap gap-2 font-mono text-sm">
            {Object.entries(frame.variables).map(([name, value]) => (
              <div key={name} className="flex gap-1.5 rounded border border-line px-2 py-0.5"><dt className="text-muted">{name}</dt><dd>{value}</dd></div>
            ))}
          </dl>
        </Card>
      </div>
    </div>
  )
}

function Fact({ name, children }: { name: string; children: React.ReactNode }) {
  return <div className="min-h-11"><dt className="text-muted">{name}</dt><dd className="mt-0.5 break-words">{children}</dd></div>
}

function ArrayView({ frame }: { frame: Frame }) {
  const names = frame.array.map((_, i) => Object.keys(frame.pointers).filter((name) => frame.pointers[name] === i))
  return (
    <ol className="flex flex-wrap justify-center gap-x-1.5 gap-y-3 py-6" aria-label="Array">
      {frame.array.map((value, i) => {
        const look = frame.active.includes(i)
          ? 'border-accent bg-accent/20 font-semibold'
          : frame.done.includes(i)
            ? 'border-good bg-good/12'
            : frame.ruledOut.includes(i)
              ? 'border-dashed border-line text-muted opacity-60'
              : 'border-line bg-surface-2'
        return (
          <li key={i} className="w-12 text-center font-mono">
            <span className="block text-xs text-muted">{i}</span>
            <span className={`mt-1 flex h-12 items-center justify-center rounded-md border-2 transition-colors ${look}`}>{value}</span>
            <span className="mt-1 block min-h-8 text-xs leading-4 text-accent">{names[i].map((n) => <span key={n} className="block">{n}</span>)}</span>
          </li>
        )
      })}
    </ol>
  )
}
