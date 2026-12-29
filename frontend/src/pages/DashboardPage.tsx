import { useQuery } from '@tanstack/react-query'
import { ArrowRight } from 'lucide-react'
import { lazy, Suspense } from 'react'
import { Link } from 'react-router'
import { RecommendationList } from '../components/RecommendationList'
import { StatRow } from '../components/StatRow'
import { Badge, ButtonLink, Card, DifficultyBadge, Empty, LoadError, Loading, PageHeader } from '../components/ui'
import { api, timeZone } from '../lib/api'
import { ago, count, STATES, TOPICS } from '../lib/labels'
import type { Dashboard } from '../lib/types'
import { useTitle } from '../lib/useTitle'

const ActivityChart = lazy(() => import('../components/charts').then((m) => ({ default: m.ActivityChart })))
const MasteryList = lazy(() => import('../components/charts').then((m) => ({ default: m.MasteryList })))

const ACTIVITY: Record<string, string> = {
  STARTED: 'Started',
  ANALYZED: 'Problem analysed',
  CLARIFICATION_NEEDED: 'Clarification needed',
  PSEUDOCODE_SUBMITTED: 'Approach submitted',
  REASONING_EVALUATED: 'Reasoning checked',
  EVALUATION_FAILED: 'Reasoning check failed',
  HINT_GIVEN: 'Hint opened',
  EXPLORATORY_STARTED: 'Exploratory coding started',
  CODE_SUBMITTED: 'Code submitted',
  TESTS_FAILED: 'Some tests failed',
  EXECUTION_FAILED: 'Code could not be run',
  SOLVED: 'Solved',
  FINAL_REVIEWED: 'Solution reviewed',
  SOLUTION_REVEALED: 'Reference solution opened',
  APPROACH_ACKNOWLEDGED: 'New approach confirmed',
  SOLUTION_EXPLAINED: 'Solution explained',
  WHAT_IF_ANSWERED: 'What-if question answered',
  RESTARTED: 'Practised again',
  RECOVERED: 'Resumed',
}

export function DashboardPage() {
  useTitle('Dashboard')
  const { data, error, refetch } = useQuery({
    queryKey: ['analytics', 'dashboard'],
    queryFn: () => api<Dashboard>(`/analytics/dashboard?timeZone=${timeZone}`),
  })
  if (error) return <LoadError error={error} retry={refetch} />
  if (!data) return <Loading />

  const isNew = data.totals.attempted === 0
  const [current, ...others] = data.continueLearning

  return (
    <>
      <PageHeader title={`Hello, ${data.displayName}`} description={isNew ? 'Pick a first problem. You will plan it in words before you code it.' : undefined}>
        <ButtonLink to="/problems" variant={current ? 'secondary' : 'primary'}>Browse problems</ButtonLink>
      </PageHeader>

      <div className="space-y-6">
        {current && (
          <section className="flex flex-wrap items-center justify-between gap-4 rounded-lg border border-accent/40 bg-surface p-5">
            <div className="min-w-0">
              <p className="text-sm text-muted">Continue where you stopped, {ago(current.updatedAt)}</p>
              <h2 className="mt-1 flex flex-wrap items-center gap-2 text-lg font-semibold">{current.title} <DifficultyBadge value={current.difficulty} /></h2>
              <p className="mt-1 text-sm text-muted">{STATES[current.state]}</p>
            </div>
            <ButtonLink to={`/learn/${current.problemId}`}>Continue <ArrowRight size={16} aria-hidden /></ButtonLink>
          </section>
        )}

        <StatRow totals={data.totals} />

        <Suspense fallback={<Loading />}>
          <div className="grid items-start gap-6 lg:grid-cols-5">
            <div className="space-y-6 lg:col-span-3">
              <Card title="This week">
                {data.week.some((d) => d.reasoningAttempts + d.codeSubmissions + d.solved > 0)
                  ? <ActivityChart days={data.week} />
                  : <Empty title="No activity this week">Your reasoning attempts and submissions will show up here.</Empty>}
              </Card>
              <Card title="Suggested next"><RecommendationList items={data.recommendations} /></Card>
            </div>

            <div className="space-y-6 lg:col-span-2">
              {others.length > 0 && (
                <Card title="Also in progress">
                  <ul className="space-y-3">
                    {others.map((s) => (
                      <li key={s.sessionId}>
                        <Link to={`/learn/${s.problemId}`} className="font-medium hover:text-accent hover:underline">{s.title}</Link>
                        <p className="text-sm text-muted">{TOPICS[s.topic]}, {STATES[s.state].toLowerCase()}</p>
                      </li>
                    ))}
                  </ul>
                </Card>
              )}
              <Card title="Topic mastery" action={<Link to="/analytics" className="text-sm text-accent hover:underline">All analytics</Link>}>
                {data.topics.length ? <MasteryList topics={data.topics.slice(0, 6)} /> : <Empty title="Nothing to measure yet">Mastery appears after your first problem.</Empty>}
              </Card>
              <Card title="Mistakes to watch" action={<Link to="/mistakes" className="text-sm text-accent hover:underline">Mistake memory</Link>}>
                {data.mistakes.length ? (
                  <ul className="space-y-3">
                    {data.mistakes.slice(0, 3).map((m) => (
                      <li key={m.category}>
                        <p className="flex flex-wrap items-center justify-between gap-2"><span className="font-medium">{m.label}</span><Badge tone="warn">{count(m.occurrences, 'time')}</Badge></p>
                        <p className="mt-0.5 text-sm text-muted">{m.tip}</p>
                      </li>
                    ))}
                  </ul>
                ) : <Empty title="No mistakes recorded" />}
              </Card>
              {data.activity.length > 0 && (
                <Card title="Recent activity">
                  <ol className="space-y-3 text-sm">
                    {data.activity.map((a, i) => (
                      <li key={i} className="flex justify-between gap-3">
                        <span className="min-w-0"><span className="block">{ACTIVITY[a.type] ?? a.type}</span><span className="block truncate text-muted">{a.problemTitle}</span></span>
                        <span className="shrink-0 text-muted">{ago(a.at)}</span>
                      </li>
                    ))}
                  </ol>
                </Card>
              )}
            </div>
          </div>
        </Suspense>
      </div>
    </>
  )
}

