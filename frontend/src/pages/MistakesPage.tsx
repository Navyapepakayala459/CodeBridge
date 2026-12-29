import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { RecommendationList } from '../components/RecommendationList'
import { Badge, ButtonLink, Card, Empty, LoadError, Loading, PageHeader } from '../components/ui'
import { api } from '../lib/api'
import { ago, count, TOPICS } from '../lib/labels'
import type { Mistake, Recommendation } from '../lib/types'
import { useTitle } from '../lib/useTitle'

export default function MistakesPage() {
  useTitle('Mistake memory')
  const mistakes = useQuery({ queryKey: ['analytics', 'mistakes'], queryFn: () => api<Mistake[]>('/analytics/mistakes') })
  const recommended = useQuery({ queryKey: ['analytics', 'recommendations'], queryFn: () => api<Recommendation[]>('/analytics/recommendations?count=4') })
  if (mistakes.error) return <LoadError error={mistakes.error} retry={mistakes.refetch} />
  if (!mistakes.data) return <Loading />

  return (
    <>
      <PageHeader title="Mistake memory" description="The kinds of errors found in your reasoning, how often they came back and how often you corrected them." />
      {mistakes.data.length === 0 ? (
        <Card><Empty title="No mistakes recorded" action={<ButtonLink to="/problems">Choose a problem</ButtonLink>}>When the reasoning check finds an error, its kind is remembered here so you can watch for it.</Empty></Card>
      ) : (
        <div className="space-y-6">
          <ul className="grid gap-4 md:grid-cols-2">
            {mistakes.data.map((m) => (
              <li key={m.category} className="flex flex-col rounded-lg border border-line bg-surface p-5">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h2 className="font-semibold">{m.label}</h2>
                  <Badge tone={m.corrected >= m.occurrences ? 'good' : 'warn'}>{count(m.occurrences, 'time')}, {m.corrected} corrected</Badge>
                </div>
                <p className="mt-2">{m.tip}</p>
                <p className="mt-2 text-sm text-muted">
                  Last seen {ago(m.lastSeenAt)}
                  {m.lastProblemId && <> in <Link to={`/learn/${m.lastProblemId}`} className="text-accent hover:underline">{m.lastProblemTitle}</Link></>}
                </p>
                <div className="mt-auto flex flex-wrap items-center gap-2 pt-4 text-sm">
                  <span className="text-muted">Practise with</span>
                  {m.practiceTopics.map((t) => <Link key={t} to={`/problems?topic=${t}&status=UNSOLVED`} className="rounded-md border border-line px-2.5 py-1 hover:bg-surface-2">{TOPICS[t]}</Link>)}
                </div>
              </li>
            ))}
          </ul>
          {recommended.data && <Card title="Problems that target these"><RecommendationList items={recommended.data} /></Card>}
        </div>
      )}
    </>
  )
}
