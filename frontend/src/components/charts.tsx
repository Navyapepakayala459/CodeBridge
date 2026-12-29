import type { ReactNode } from 'react'
import { Bar, BarChart, CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { shortDate } from '../lib/labels'
import type { DayActivity, TopicMastery } from '../lib/types'
import { Meter } from './ui'

const axis = { tick: { fill: 'var(--muted)', fontSize: 12 }, tickLine: false, axisLine: { stroke: 'var(--line)' } }
const tooltip = {
  contentStyle: { background: 'var(--surface)', border: '1px solid var(--line)', borderRadius: 6, fontSize: 13 },
  labelStyle: { color: 'var(--text)', fontWeight: 500 },
  itemStyle: { color: 'var(--text)' },
  cursor: { fill: 'var(--surface-2)', stroke: 'var(--line)' },
}

/** Every chart has the same numbers as a table for screen readers and for exact reading. */
export function DataTable({ head, rows, open = false }: { head: string[]; rows: ReactNode[][]; open?: boolean }) {
  return (
    <details open={open} className="mt-3 text-sm">
      <summary className="w-fit text-muted hover:text-text">Show the numbers</summary>
      <div className="mt-2 max-h-64 overflow-auto">
        <table className="w-full text-left tabular-nums">
          <thead className="text-muted">
            <tr>{head.map((h) => <th key={h} scope="col" className="py-1.5 pr-4 font-medium">{h}</th>)}</tr>
          </thead>
          <tbody>
            {rows.map((row, i) => (
              <tr key={i} className="border-t border-line">{row.map((cell, j) => <td key={j} className="py-1.5 pr-4">{cell}</td>)}</tr>
            ))}
          </tbody>
        </table>
      </div>
    </details>
  )
}

const activitySeries = [
  { key: 'reasoningAttempts', name: 'Reasoning attempts', color: 'var(--chart-1)' },
  { key: 'codeSubmissions', name: 'Code submissions', color: 'var(--chart-2)' },
  { key: 'solved', name: 'Problems solved', color: 'var(--chart-3)' },
] as const

export function ActivityChart({ days, stacked = false }: { days: DayActivity[]; stacked?: boolean }) {
  return (
    <>
      <div className="h-60">
        <ResponsiveContainer>
          <BarChart data={days} margin={{ top: 4, right: 4, left: -24, bottom: 0 }} barGap={2}>
            <CartesianGrid vertical={false} stroke="var(--line)" />
            <XAxis dataKey="date" tickFormatter={shortDate} minTickGap={16} {...axis} />
            <YAxis allowDecimals={false} {...axis} axisLine={false} />
            <Tooltip labelFormatter={(d) => shortDate(String(d))} {...tooltip} />
            <Legend itemSorter={null} iconType="square" iconSize={10} formatter={(v) => <span className="text-sm text-muted">{v}</span>} />
            {activitySeries.map((s) => (
              <Bar key={s.key} dataKey={s.key} name={s.name} fill={s.color} stackId={stacked ? 'day' : undefined} stroke="var(--surface)" strokeWidth={stacked ? 1 : 0} maxBarSize={18} radius={stacked ? 0 : [4, 4, 0, 0]} isAnimationActive={false} />
            ))}
          </BarChart>
        </ResponsiveContainer>
      </div>
      <DataTable
        head={['Day', ...activitySeries.map((s) => s.name)]}
        rows={days.map((d) => [shortDate(d.date), d.reasoningAttempts, d.codeSubmissions, d.solved])}
      />
    </>
  )
}

/** One percentage over time, such as the reasoning score of each attempt. */
export function ScoreChart({ points, name }: { points: { at: string; label: string; value: number }[]; name: string }) {
  const data = points.map((p, i) => ({ ...p, n: i + 1 }))
  return (
    <>
      <div className="h-60">
        <ResponsiveContainer>
          <LineChart data={data} margin={{ top: 8, right: 12, left: -16, bottom: 0 }}>
            <CartesianGrid vertical={false} stroke="var(--line)" />
            <XAxis dataKey="n" minTickGap={16} {...axis} />
            <YAxis domain={[0, 100]} ticks={[0, 25, 50, 75, 100]} {...axis} axisLine={false} />
            <Tooltip
              {...tooltip}
              labelFormatter={(_, payload) => {
                const point = payload?.[0]?.payload as (typeof data)[number] | undefined
                return point ? `${point.label}, ${shortDate(point.at)}` : ''
              }}
            />
            <Line dataKey="value" name={name} unit="%" stroke="var(--chart-1)" strokeWidth={2} dot={{ r: 4, fill: 'var(--chart-1)', stroke: 'var(--surface)', strokeWidth: 2 }} activeDot={{ r: 6 }} isAnimationActive={false} />
          </LineChart>
        </ResponsiveContainer>
      </div>
      <DataTable head={['Problem', 'Date', name]} rows={points.map((p) => [p.label, shortDate(p.at), `${p.value}%`])} />
    </>
  )
}

export function MasteryList({ topics }: { topics: TopicMastery[] }) {
  return (
    <ul className="space-y-4">
      {topics.map((t) => (
        <li key={t.topic}>
          <div className="mb-1.5 flex items-baseline justify-between gap-3 text-sm">
            <span className="font-medium">{t.label}</span>
            <span className="tabular-nums text-muted">{t.solved} of {t.attempted} solved, <span className="text-text">{Math.round(t.mastery)}%</span></span>
          </div>
          <Meter value={t.mastery} label={`${t.label} mastery`} />
        </li>
      ))}
    </ul>
  )
}
