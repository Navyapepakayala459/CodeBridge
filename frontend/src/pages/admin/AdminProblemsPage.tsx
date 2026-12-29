import { useQuery } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { Link } from 'react-router'
import { Badge, ButtonLink, DifficultyBadge, LoadError, Loading, PageHeader } from '../../components/ui'
import { api } from '../../lib/api'
import { TOPICS } from '../../lib/labels'
import type { Difficulty, Topic } from '../../lib/types'
import { useTitle } from '../../lib/useTitle'

interface Row {
  id: number
  slug: string
  title: string
  topic: Topic
  difficulty: Difficulty
  published: boolean
  tests: number
}

export default function AdminProblemsPage() {
  useTitle('Manage problems')
  const { data, error, refetch } = useQuery({ queryKey: ['admin', 'problems'], queryFn: () => api<Row[]>('/admin/problems') })
  if (error) return <LoadError error={error} retry={refetch} />
  if (!data) return <Loading />

  return (
    <>
      <PageHeader title="Manage problems" description={`${data.length} problems in the library, ${data.filter((p) => p.published).length} published.`}>
        <ButtonLink to="/admin/problems/new"><Plus size={16} aria-hidden /> New problem</ButtonLink>
      </PageHeader>
      <div className="overflow-x-auto rounded-lg border border-line bg-surface">
        <table className="w-full text-left text-sm">
          <thead className="text-muted"><tr>{['Title', 'Topic', 'Difficulty', 'Tests', 'Status'].map((h) => <th key={h} scope="col" className="px-4 py-3 font-medium">{h}</th>)}</tr></thead>
          <tbody>
            {data.map((p) => (
              <tr key={p.id} className="border-t border-line">
                <td className="px-4 py-2.5"><Link to={`/admin/problems/${p.id}`} className="font-medium hover:text-accent hover:underline">{p.title}</Link></td>
                <td className="px-4 py-2.5 text-muted">{TOPICS[p.topic]}</td>
                <td className="px-4 py-2.5"><DifficultyBadge value={p.difficulty} /></td>
                <td className="px-4 py-2.5 tabular-nums">{p.tests}</td>
                <td className="px-4 py-2.5"><Badge tone={p.published ? 'good' : 'neutral'}>{p.published ? 'Published' : 'Hidden'}</Badge></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  )
}
