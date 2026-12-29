import { useQuery } from '@tanstack/react-query'
import { Download } from 'lucide-react'
import { ActivityChart, MasteryList, ScoreChart } from '../components/charts'
import { StatRow } from '../components/StatRow'
import { Badge, ButtonLink, Card, Empty, LoadError, Loading, PageHeader } from '../components/ui'
import { api, timeZone } from '../lib/api'
import { shortDate, STATES, TOPICS } from '../lib/labels'
import type { Analytics } from '../lib/types'
import { useTitle } from '../lib/useTitle'

const score = (value: number | null) => (value === null ? '–' : `${Math.round(value)}%`)

export default function AnalyticsPage() {
  useTitle('Analytics')
  const { data, error, refetch } = useQuery({
    queryKey: ['analytics', 'full'],
    queryFn: () => api<Analytics>(`/analytics?timeZone=${timeZone}`),
  })
  if (error) return <LoadError error={error} retry={refetch} />
  if (!data) return <Loading />

  if (data.totals.attempted === 0) {
    return (
      <>
        <PageHeader title="Analytics" />
        <Card><Empty title="No learning data yet" action={<ButtonLink to="/problems">Choose a problem</ButtonLink>}>Work on one problem and your progress will appear here.</Empty></Card>
      </>
    )
  }

  return (
    <>
      <PageHeader title="Analytics" description="Everything here is counted from your own attempts and test runs.">
        <a href={`/api/analytics/report?timeZone=${timeZone}`} download className="inline-flex items-center gap-2 rounded-md border border-line bg-surface px-3.5 py-2 text-sm font-medium hover:bg-surface-2">
          <Download size={16} aria-hidden /> Download report
        </a>
      </PageHeader>
      <div className="space-y-6">
        <StatRow totals={data.totals} />
        <Card title="Activity in the last 28 days"><ActivityChart days={data.days} stacked /></Card>
        <div className="grid items-start gap-6 lg:grid-cols-2">
          <Card title="Reasoning score by attempt">
            {data.reasoning.length ? <ScoreChart name="Reasoning score" points={data.reasoning.map((r) => ({ at: r.at, label: `${r.problemTitle}, attempt ${r.attemptNo}`, value: r.score }))} /> : <Empty title="No checked attempt yet" />}
          </Card>
          <Card title="Tests passed by submission">
            {data.submissions.length ? <ScoreChart name="Tests passed" points={data.submissions.map((s) => ({ at: s.at, label: s.problemTitle, value: s.total ? Math.round((100 * s.passed) / s.total) : 0 }))} /> : <Empty title="No submission yet" />}
          </Card>
        </div>
        <Card title="Topic mastery">
          <p className="mb-4 text-sm text-muted">Mastery combines solved problems (60%) and reasoning scores (40%). It reaches full weight after three problems in a topic.</p>
          <MasteryList topics={data.topics} />
        </Card>
        <Card title="Learning history">
          <div className="overflow-x-auto">
            <table className="w-full min-w-3xl text-left text-sm tabular-nums">
              <thead className="text-muted">
                <tr>{['Problem', 'Topic', 'Attempts', 'First score', 'Best score', 'Submissions', 'Code score', 'Hints', 'Result', 'Last worked on'].map((h) => <th key={h} scope="col" className="whitespace-nowrap py-2 pr-4 font-medium">{h}</th>)}</tr>
              </thead>
              <tbody>
                {data.history.map((h) => (
                  <tr key={h.sessionId} className="border-t border-line">
                    <td className="py-2.5 pr-4 font-medium">{h.title}</td>
                    <td className="py-2.5 pr-4 text-muted">{TOPICS[h.topic]}</td>
                    <td className="py-2.5 pr-4">{h.reasoningAttempts}</td>
                    <td className="py-2.5 pr-4">{score(h.firstReasoningScore)}</td>
                    <td className="py-2.5 pr-4">{score(h.bestReasoningScore)}</td>
                    <td className="py-2.5 pr-4">{h.codeSubmissions}</td>
                    <td className="py-2.5 pr-4">{score(h.implementationScore)}</td>
                    <td className="py-2.5 pr-4">{h.hintsUsed}</td>
                    <td className="py-2.5 pr-4">{h.solved ? <Badge tone="good">{h.solutionRevealedBeforeSolving ? 'Solved after solution' : 'Solved'}</Badge> : <Badge>{STATES[h.state]}</Badge>}</td>
                    <td className="whitespace-nowrap py-2.5 text-muted">{shortDate(h.updatedAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      </div>
    </>
  )
}
