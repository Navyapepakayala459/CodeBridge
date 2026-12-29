import type { Totals } from '../lib/types'

const percent = (value: number | null) => (value === null ? '–' : `${Math.round(value)}%`)

export function StatRow({ totals }: { totals: Totals }) {
  const stats = [
    ['Problems solved', String(totals.solved), `${totals.attempted} started`],
    ['Reasoning score', percent(totals.reasoningAccuracy), totals.reasoningAccuracy === null ? 'No checked attempt yet' : 'Average of your best scores'],
    ['Accepted submissions', percent(totals.implementationAccuracy), totals.implementationAccuracy === null ? 'No submission yet' : 'Passed every test'],
    ['Learning streak', `${totals.streakDays} ${totals.streakDays === 1 ? 'day' : 'days'}`, totals.streakDays ? 'Keep it going today' : 'Starts with your next attempt'],
  ]
  return (
    <dl className="grid grid-cols-2 gap-px overflow-hidden rounded-lg border border-line bg-line lg:grid-cols-4">
      {stats.map(([label, value, note]) => (
        <div key={label} className="bg-surface p-4">
          <dt className="text-sm text-muted">{label}</dt>
          <dd className="mt-1 text-2xl font-semibold">{value}</dd>
          <dd className="mt-0.5 text-xs text-muted">{note}</dd>
        </div>
      ))}
    </dl>
  )
}
