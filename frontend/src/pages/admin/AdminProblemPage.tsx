import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus, Trash2 } from 'lucide-react'
import { type FormEvent, useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import { BulletList, Button, Card, LoadError, Loading, Notice, PageHeader, SelectField, TextArea, TextField } from '../../components/ui'
import { api, ApiError, messageOf } from '../../lib/api'
import { DIFFICULTIES, TOPICS } from '../../lib/labels'
import type { AdminProblem } from '../../lib/types'
import { useTitle } from '../../lib/useTitle'

const blank: AdminProblem = {
  slug: '', title: '', topic: 'ARRAYS', difficulty: 'EASY', description: '', inputFormat: '', outputFormat: '', constraints: '',
  explanation: '', expectedTime: '', expectedSpace: '', objective: '', concepts: [], edgeCases: [], dataStructures: [], hints: [],
  referenceSolution: '', inputValidator: '', published: false, tests: [{ kind: 'SAMPLE', input: '', expectedOutput: '' }],
}

export default function AdminProblemPage() {
  const id = useParams().id!
  const isNew = id === 'new'
  const { data, error, refetch } = useQuery({
    queryKey: ['admin', 'problem', id],
    queryFn: () => api<AdminProblem>(`/admin/problems/${id}`),
    enabled: !isNew,
  })
  useTitle(isNew ? 'New problem' : (data?.title ?? 'Problem'))
  if (error) return <LoadError error={error} retry={refetch} />
  if (!isNew && !data) return <Loading />
  return <ProblemForm key={id} problem={data ?? blank} />
}

const lines = (value: FormDataEntryValue | null) => String(value ?? '').split('\n').map((l) => l.trim()).filter(Boolean)

function ProblemForm({ problem }: { problem: AdminProblem }) {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [tests, setTests] = useState(problem.tests)
  const [confirming, setConfirming] = useState(false)
  const path = `/admin/problems/${problem.id}`

  const changed = () => Promise.all([queryClient.invalidateQueries({ queryKey: ['admin'] }), queryClient.invalidateQueries({ queryKey: ['problems'] })])
  const save = useMutation({
    mutationFn: (body: AdminProblem) => (problem.id ? api<AdminProblem>(path, 'PUT', body) : api<AdminProblem>('/admin/problems', 'POST', body)),
    onSuccess: async (saved) => {
      await changed()
      if (!problem.id) navigate(`/admin/problems/${saved.id}`, { replace: true })
    },
  })
  const remove = useMutation({ mutationFn: () => api(path, 'DELETE'), onSuccess: async () => { navigate('/admin/problems'); await changed() } })
  const validate = useMutation({ mutationFn: () => api<{ valid: boolean; problems: string[] }>(`${path}/validate`, 'POST') })
  const fields = save.error instanceof ApiError ? save.error.fields : {}

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const f = new FormData(event.currentTarget)
    const text = (name: string) => String(f.get(name) ?? '')
    validate.reset()
    save.mutate({
      slug: text('slug'), title: text('title'), topic: text('topic') as AdminProblem['topic'], difficulty: text('difficulty') as AdminProblem['difficulty'],
      description: text('description'), inputFormat: text('inputFormat'), outputFormat: text('outputFormat'), constraints: text('constraints'),
      explanation: text('explanation'), expectedTime: text('expectedTime'), expectedSpace: text('expectedSpace'), objective: text('objective'),
      concepts: lines(f.get('concepts')), edgeCases: lines(f.get('edgeCases')), dataStructures: lines(f.get('dataStructures')), hints: lines(f.get('hints')),
      referenceSolution: text('referenceSolution'), inputValidator: text('inputValidator'), published: f.has('published'), tests,
    })
  }

  const setTest = (index: number, change: Partial<AdminProblem['tests'][number]>) => setTests(tests.map((t, i) => (i === index ? { ...t, ...change } : t)))
  const area = (name: keyof AdminProblem, label: string, rows: number, extra: object = {}) => {
    const value = problem[name]
    return <TextArea label={label} name={name} rows={rows} defaultValue={Array.isArray(value) ? value.join('\n') : String(value ?? '')} error={fields[name]} {...extra} />
  }

  return (
    <>
      <PageHeader title={problem.id ? problem.title : 'New problem'} description="Write original statements only. Do not copy problems from other sites.">
        {problem.id && <Button variant="secondary" busy={validate.isPending} onClick={() => validate.mutate()}>Check saved tests</Button>}
      </PageHeader>
      {validate.data && (
        <div className="mb-6">
          {validate.data.valid
            ? <Notice tone="good">The reference solution passes every saved test.</Notice>
            : <Notice tone="bad" title="Some tests do not hold"><BulletList items={validate.data.problems} /></Notice>}
        </div>
      )}
      {validate.isError && <div className="mb-6"><Notice tone="bad">{messageOf(validate.error)}</Notice></div>}

      <form onSubmit={submit} className="space-y-6">
        <Card title="Statement" className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <TextField label="Title" name="title" defaultValue={problem.title} required maxLength={120} error={fields.title} />
            <TextField label="Short name for the address" name="slug" defaultValue={problem.slug} required maxLength={80} pattern="[a-z0-9]+(-[a-z0-9]+)*" hint="Lowercase words joined by hyphens" error={fields.slug} />
            <SelectField label="Topic" name="topic" options={TOPICS} defaultValue={problem.topic} />
            <SelectField label="Difficulty" name="difficulty" options={DIFFICULTIES} defaultValue={problem.difficulty} />
          </div>
          {area('description', 'Description', 6, { required: true })}
          <div className="grid gap-4 sm:grid-cols-2">
            {area('inputFormat', 'Input format', 3, { required: true })}
            {area('outputFormat', 'Output format', 3, { required: true })}
            {area('constraints', 'Constraints', 3, { required: true })}
            {area('explanation', 'Explanation of the samples', 3, { required: true })}
          </div>
        </Card>
        <Card title="Teaching notes" className="space-y-4">
          <TextField label="Objective" name="objective" defaultValue={problem.objective} required error={fields.objective} />
          <div className="grid gap-4 sm:grid-cols-2">
            <TextField label="Expected time" name="expectedTime" defaultValue={problem.expectedTime} placeholder="O(n)" />
            <TextField label="Expected space" name="expectedSpace" defaultValue={problem.expectedSpace} placeholder="O(1)" />
            {area('concepts', 'Concepts, one per line', 3)}
            {area('dataStructures', 'Data structures, one per line', 3)}
            {area('edgeCases', 'Edge cases, one per line', 4)}
            {area('hints', 'Hints, one per line', 4, { hint: 'From a small nudge to more detail, at most 4' })}
          </div>
        </Card>
        <Card title="Reference programs" className="space-y-4">
          <p className="text-sm text-muted">Both are Python programs that read standard input. Students see the solution only after they solve the problem or fail three times.</p>
          {area('referenceSolution', 'Reference solution', 10, { required: true, className: 'font-mono text-sm', spellCheck: false })}
          {area('inputValidator', 'Input validator', 8, { className: 'font-mono text-sm', spellCheck: false, hint: 'Exits with an error when an input breaks the constraints. It is needed to verify counterexamples.' })}
        </Card>
        <Card title="Tests" action={<Button variant="ghost" icon={Plus} onClick={() => setTests([...tests, { kind: 'HIDDEN', input: '', expectedOutput: '' }])}>Add test</Button>}>
          {fields.tests && <p role="alert" className="mb-3 text-sm text-bad">{fields.tests}</p>}
          <div className="space-y-4">
            {tests.map((t, i) => (
              <div key={i} className="grid gap-3 border-t border-line pt-4 first:border-0 first:pt-0 sm:grid-cols-[8rem_1fr_1fr_auto]">
                <SelectField label={`Test ${i + 1}`} options={{ SAMPLE: 'Sample', HIDDEN: 'Hidden' }} value={t.kind} onChange={(e) => setTest(i, { kind: e.target.value as 'SAMPLE' | 'HIDDEN' })} />
                <TextArea label="Input" rows={3} className="font-mono text-sm" value={t.input} onChange={(e) => setTest(i, { input: e.target.value })} />
                <TextArea label="Expected output" rows={3} className="font-mono text-sm" value={t.expectedOutput} onChange={(e) => setTest(i, { expectedOutput: e.target.value })} />
                <Button variant="ghost" icon={Trash2} className="sm:mt-7" disabled={tests.length === 1} onClick={() => setTests(tests.filter((_, j) => j !== i))}>Remove</Button>
              </div>
            ))}
          </div>
        </Card>

        <label className="flex w-fit items-center gap-2"><input type="checkbox" name="published" defaultChecked={problem.published} className="size-4 accent-[var(--accent)]" /> Show this problem to students</label>
        {save.isError && <Notice tone="bad">{messageOf(save.error)}</Notice>}
        {save.isSuccess && <Notice tone="good">The problem is saved.</Notice>}
        {remove.isError && <Notice tone="bad">{messageOf(remove.error)}</Notice>}
        <div className="flex flex-wrap gap-2">
          <Button type="submit" busy={save.isPending}>Save problem</Button>
          {problem.id && (confirming ? (
            <>
              <Button variant="danger" busy={remove.isPending} onClick={() => remove.mutate()}>Delete for good</Button>
              <Button variant="ghost" onClick={() => setConfirming(false)}>Keep it</Button>
            </>
          ) : <Button variant="ghost" onClick={() => setConfirming(true)}>Delete</Button>)}
        </div>
      </form>
    </>
  )
}
