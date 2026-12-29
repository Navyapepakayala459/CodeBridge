import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Card, Empty, LoadError, Loading, Meter, Notice, PageHeader } from '../components/ui'
import { api } from '../lib/api'
import { useAuth } from '../lib/auth'
import type { AiUsage } from '../lib/types'
import { useTitle } from '../lib/useTitle'

const number = (n: number | null) => (n === null ? '–' : n.toLocaleString())
const cost = (n: number | null) => (n === null ? 'Not available' : `$${n.toFixed(n < 1 ? 4 : 2)}`)
const latency = (ms: number | null) => (ms === null ? '–' : `${(ms / 1000).toFixed(1)} s`)
const operationName = (key: string) => key.charAt(0) + key.slice(1).toLowerCase().replaceAll('_', ' ')

export default function UsagePage() {
  useTitle('AI usage')
  const { user } = useAuth()
  const [everyone, setEveryone] = useState(false)
  const [days, setDays] = useState(30)
  const { data, error, refetch } = useQuery({
    queryKey: ['analytics', 'usage', everyone, days],
    queryFn: () => api<AiUsage>(`/analytics/ai-usage?everyone=${everyone}&days=${days}`),
  })
  if (error) return <LoadError error={error} retry={refetch} />
  if (!data) return <Loading />

  const tiles = [
    ['Requests', number(data.requests)],
    ['Answered from cache', number(data.cached)],
    ['Input tokens', number(data.inputTokens)],
    ['Output tokens', number(data.outputTokens)],
    ['Estimated cost', cost(data.estimatedCost)],
    ['Average time', latency(data.averageLatencyMs)],
    ['Errors', number(data.errors)],
  ]

  return (
    <>
      <PageHeader title="AI usage" description={data.configured ? `Provider ${data.provider}, model ${data.model}. Tokens come from the provider's own reports.` : undefined}>
        <select aria-label="Period" value={days} onChange={(e) => setDays(Number(e.target.value))} className="rounded-md border border-line bg-surface px-3 py-2 text-sm">
          <option value={1}>Last 24 hours</option>
          <option value={7}>Last 7 days</option>
          <option value={30}>Last 30 days</option>
          <option value={90}>Last 90 days</option>
        </select>
        {user?.role === 'ADMIN' && (
          <select aria-label="Whose usage" value={String(everyone)} onChange={(e) => setEveryone(e.target.value === 'true')} className="rounded-md border border-line bg-surface px-3 py-2 text-sm">
            <option value="false">Only me</option>
            <option value="true">All students</option>
          </select>
        )}
      </PageHeader>
      <div className="space-y-6">
        {!data.configured && <Notice tone="warn" title="No AI provider is connected">Reasoning checks, mentor answers and AI hints stay off until an administrator adds an API key on the server.</Notice>}
        {data.configured && !data.pricesConfigured && <Notice title="Cost is not calculated">Set the token prices of your model in the server settings to see an estimate.</Notice>}
        <dl className="grid grid-cols-2 gap-px overflow-hidden rounded-lg border border-line bg-line sm:grid-cols-4 lg:grid-cols-7">
          {tiles.map(([label, value]) => (
            <div key={label} className="bg-surface p-4 last:col-span-2 lg:last:col-span-1"><dt className="text-sm text-muted">{label}</dt><dd className="mt-1 text-lg font-semibold tabular-nums">{value}</dd></div>
          ))}
        </dl>
        {data.dailyTokenLimit > 0 && (
          <Card title="Your limit today">
            <p className="mb-2 text-sm text-muted">{number(data.tokensToday)} of {number(data.dailyTokenLimit)} tokens used</p>
            <Meter value={(100 * data.tokensToday) / data.dailyTokenLimit} label="Tokens used today" />
          </Card>
        )}
        <Card title="By task">
          {data.rows.length === 0 ? <Empty title="No AI requests in this period" /> : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-2xl text-left text-sm tabular-nums">
                <thead className="text-muted"><tr>{['Task', 'Model', 'Requests', 'Cached', 'Errors', 'Input tokens', 'Output tokens', 'Cost', 'Time'].map((h) => <th key={h} scope="col" className="py-2 pr-4 font-medium">{h}</th>)}</tr></thead>
                <tbody>
                  {data.rows.map((r) => (
                    <tr key={r.operation + r.model} className="border-t border-line">
                      <td className="py-2.5 pr-4 font-medium">{operationName(r.operation)}</td>
                      <td className="py-2.5 pr-4 font-mono text-xs">{r.model}</td>
                      <td className="py-2.5 pr-4">{number(r.requests)}</td>
                      <td className="py-2.5 pr-4">{number(r.cached)}</td>
                      <td className="py-2.5 pr-4">{number(r.errors)}</td>
                      <td className="py-2.5 pr-4">{number(r.inputTokens)}</td>
                      <td className="py-2.5 pr-4">{number(r.outputTokens)}</td>
                      <td className="py-2.5 pr-4">{cost(r.estimatedCost)}</td>
                      <td className="py-2.5">{latency(r.averageLatencyMs)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      </div>
    </>
  )
}
