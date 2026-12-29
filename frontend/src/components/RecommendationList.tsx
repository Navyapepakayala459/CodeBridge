import { Link } from 'react-router'
import { TOPICS } from '../lib/labels'
import type { Recommendation } from '../lib/types'
import { DifficultyBadge, Empty } from './ui'

export function RecommendationList({ items }: { items: Recommendation[] }) {
  if (items.length === 0) return <Empty title="No suggestion right now">You have started every problem in the library.</Empty>
  return (
    <ul className="divide-y divide-line">
      {items.map((r) => (
        <li key={r.problemId} className="py-3 first:pt-0 last:pb-0">
          <div className="flex flex-wrap items-center gap-2">
            <Link to={`/learn/${r.problemId}`} className="font-medium hover:text-accent hover:underline">{r.title}</Link>
            <DifficultyBadge value={r.difficulty} />
            <span className="text-sm text-muted">{TOPICS[r.topic]}</span>
          </div>
          <p className="mt-1 text-sm text-muted">{r.reasons.join('. ')}</p>
        </li>
      ))}
    </ul>
  )
}
