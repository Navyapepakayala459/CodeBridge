import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Bookmark, BookmarkCheck, CheckCircle2, Circle, CircleDot, Plus, Search, Trash2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { Badge, Button, ButtonLink, DifficultyBadge, Empty, IconButton, LoadError, Loading, Notice, PageHeader } from '../components/ui'
import { api, messageOf } from '../lib/api'
import { count, DIFFICULTIES, TOPICS } from '../lib/labels'
import type { ProblemPage, ProblemSummary } from '../lib/types'
import { useTitle } from '../lib/useTitle'

const progressIcon = {
  NEW: { icon: Circle, label: 'Not started', color: 'text-muted' },
  STARTED: { icon: CircleDot, label: 'In progress', color: 'text-warn' },
  SOLVED: { icon: CheckCircle2, label: 'Solved', color: 'text-good' },
}

const selectClass = 'rounded-md border border-line bg-surface px-3 py-2 text-sm'

export function ProblemsPage() {
  useTitle('Problems')
  const queryClient = useQueryClient()
  // Filters live in the address, so a filtered list can be shared and survives a reload.
  const [params, setParams] = useSearchParams()
  const [search, setSearch] = useState(params.get('search') ?? '')

  const setFilter = (name: string, value: string) =>
    setParams((previous) => {
      const next = new URLSearchParams(previous)
      if (value) next.set(name, value)
      else next.delete(name)
      if (name !== 'page') next.delete('page')
      return next
    }, { replace: true })

  useEffect(() => {
    if (search === (params.get('search') ?? '')) return
    const timer = setTimeout(() => setFilter('search', search), 300)
    return () => clearTimeout(timer)
  })

  const { data, error, refetch, isPlaceholderData } = useQuery({
    queryKey: ['problems', params.toString()],
    queryFn: () => api<ProblemPage>(`/problems?${params}`),
    placeholderData: keepPreviousData,
  })

  const bookmark = useMutation({
    mutationFn: (p: ProblemSummary) => api(`/problems/${p.id}/bookmark`, p.bookmarked ? 'DELETE' : 'PUT'),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['problems'] }),
  })

  const [deleting, setDeleting] = useState<ProblemSummary | null>(null)
  const remove = useMutation({
    mutationFn: (p: ProblemSummary) => api(`/problems/custom/${p.id}`, 'DELETE'),
    onSuccess: () => {
      setDeleting(null)
      queryClient.invalidateQueries({ queryKey: ['problems'] })
      queryClient.invalidateQueries({ queryKey: ['analytics'] })
    },
  })

  const page = data?.page ?? 0
  const filtered = params.size > 0

  return (
    <>
      <PageHeader title="Problems" description="Every problem starts with your approach. The code comes after.">
        <ButtonLink to="/problems/new" variant="secondary"><Plus size={16} aria-hidden /> Add your own</ButtonLink>
      </PageHeader>

      <div className="mb-4 flex flex-wrap gap-2">
        <label className="relative min-w-48 flex-1">
          <span className="sr-only">Search problems</span>
          <Search size={16} className="absolute left-3 top-3 text-muted" aria-hidden />
          <input type="search" value={search} onChange={(e) => setSearch(e.target.value)} maxLength={100} placeholder="Search by title" className="w-full rounded-md border border-line bg-surface py-2 pl-9 pr-3 text-sm" />
        </label>
        <select aria-label="Topic" className={selectClass} value={params.get('topic') ?? ''} onChange={(e) => setFilter('topic', e.target.value)}>
          <option value="">All topics</option>
          {Object.entries(TOPICS).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
        </select>
        <select aria-label="Difficulty" className={selectClass} value={params.get('difficulty') ?? ''} onChange={(e) => setFilter('difficulty', e.target.value)}>
          <option value="">Any difficulty</option>
          {Object.entries(DIFFICULTIES).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
        </select>
        <select aria-label="Status" className={selectClass} value={params.get('status') ?? ''} onChange={(e) => setFilter('status', e.target.value)}>
          <option value="">Any status</option>
          <option value="UNSOLVED">Not solved</option>
          <option value="SOLVED">Solved</option>
          <option value="BOOKMARKED">Bookmarked</option>
        </select>
        <select aria-label="Source" className={selectClass} value={params.get('mine') ?? ''} onChange={(e) => setFilter('mine', e.target.value)}>
          <option value="">Library</option>
          <option value="true">My problems</option>
        </select>
      </div>

      {deleting && (
        <div className="mb-4">
          <Notice
            tone="warn"
            title={`Delete ${deleting.title}?`}
            action={<div className="flex gap-2"><Button variant="danger" busy={remove.isPending} onClick={() => remove.mutate(deleting)}>Delete for good</Button><Button variant="ghost" onClick={() => setDeleting(null)}>Keep it</Button></div>}
          >
            Your attempts and code for this problem are deleted too. {remove.isError && messageOf(remove.error)}
          </Notice>
        </div>
      )}

      {error ? <LoadError error={error} retry={refetch} /> : !data ? <Loading /> : data.items.length === 0 ? (
        <Empty
          title={filtered ? 'No problem matches these filters' : 'The library is empty'}
          action={filtered && <Button variant="secondary" onClick={() => { setSearch(''); setParams({}) }}>Clear filters</Button>}
        />
      ) : (
        <>
          <ul className={`divide-y divide-line rounded-lg border border-line bg-surface ${isPlaceholderData ? 'opacity-60' : ''}`}>
            {data.items.map((p) => {
              const { icon: Icon, label, color } = progressIcon[p.progress]
              return (
                <li key={p.id} className="flex items-center gap-3 px-4 py-2 hover:bg-surface-2/50">
                  <Icon size={18} className={`shrink-0 ${color}`} aria-label={label} />
                  <Link to={`/learn/${p.id}`} className="min-w-0 flex-1 truncate py-1.5 font-medium hover:text-accent">{p.title}</Link>
                  {p.custom && <Badge tone="accent">Mine</Badge>}
                  <span className="hidden text-sm text-muted md:block">{TOPICS[p.topic]}</span>
                  <span className="w-18 text-right"><DifficultyBadge value={p.difficulty} /></span>
                  {p.custom && <IconButton label={`Delete ${p.title}`} icon={Trash2} onClick={() => setDeleting(p)} />}
                  <IconButton
                    label={`${p.bookmarked ? 'Remove bookmark from' : 'Bookmark'} ${p.title}`}
                    icon={p.bookmarked ? BookmarkCheck : Bookmark}
                    aria-pressed={p.bookmarked}
                    className={p.bookmarked ? 'text-accent' : ''}
                    onClick={() => bookmark.mutate(p)}
                  />
                </li>
              )
            })}
          </ul>
          <div className="mt-4 flex items-center justify-between text-sm text-muted">
            <span>{count(data.total, 'problem')}</span>
            {data.pages > 1 && (
              <div className="flex items-center gap-2">
                <Button variant="secondary" disabled={page === 0} onClick={() => setFilter('page', String(page - 1))}>Previous</Button>
                <span className="tabular-nums">{page + 1} of {data.pages}</span>
                <Button variant="secondary" disabled={page + 1 >= data.pages} onClick={() => setFilter('page', String(page + 1))}>Next</Button>
              </div>
            )}
          </div>
        </>
      )}
    </>
  )
}
