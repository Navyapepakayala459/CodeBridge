import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Plus, Trash2 } from 'lucide-react'
import { type FormEvent, useState } from 'react'
import { useNavigate } from 'react-router'
import { Button, Card, Notice, PageHeader, SelectField, TextArea, TextField } from '../components/ui'
import { api, ApiError, messageOf } from '../lib/api'
import { DIFFICULTIES, TOPICS } from '../lib/labels'
import type { ProblemDetail } from '../lib/types'
import { useTitle } from '../lib/useTitle'

export default function CustomProblemPage() {
  useTitle('Add your own problem')
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [samples, setSamples] = useState([{ input: '', expectedOutput: '' }])

  const create = useMutation({
    mutationFn: (body: object) => api<ProblemDetail>('/problems/custom', 'POST', body),
    onSuccess: (problem) => {
      queryClient.invalidateQueries({ queryKey: ['problems'] })
      navigate(`/learn/${problem.id}`)
    },
  })
  const fields = create.error instanceof ApiError ? create.error.fields : {}

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = Object.fromEntries(new FormData(event.currentTarget))
    const { title, topic, difficulty, description, inputFormat, outputFormat, constraints } = form
    create.mutate({ title, topic, difficulty, description, inputFormat, outputFormat, constraints, samples })
  }

  const setSample = (index: number, change: Partial<(typeof samples)[number]>) =>
    setSamples(samples.map((s, i) => (i === index ? { ...s, ...change } : s)))

  return (
    <>
      <PageHeader title="Add your own problem" description="Paste a problem from class or write one. Only you can see it. If something is unclear, you will be asked before the reasoning starts." />
      <form onSubmit={submit} className="space-y-6">
        {create.isError && <Notice tone="bad">{messageOf(create.error)}</Notice>}
        <Card className="space-y-4">
          <TextField label="Title" name="title" maxLength={120} required error={fields.title} />
          <div className="grid gap-4 sm:grid-cols-2">
            <SelectField label="Topic" name="topic" options={TOPICS} required />
            <SelectField label="Difficulty" name="difficulty" options={DIFFICULTIES} required />
          </div>
          <TextArea label="Problem statement" name="description" rows={7} maxLength={5000} required error={fields.description} />
          <div className="grid gap-4 sm:grid-cols-2">
            <TextArea label="Input format" name="inputFormat" rows={3} maxLength={1000} hint="What the program reads" error={fields.inputFormat} />
            <TextArea label="Output format" name="outputFormat" rows={3} maxLength={1000} hint="What the program prints" error={fields.outputFormat} />
          </div>
          <TextArea label="Constraints" name="constraints" rows={2} maxLength={1000} placeholder="1 ≤ n ≤ 1000" error={fields.constraints} />
        </Card>

        <Card
          title="Sample tests"
          action={samples.length < 2 && <Button variant="ghost" icon={Plus} onClick={() => setSamples([...samples, { input: '', expectedOutput: '' }])}>Add a second test</Button>}
        >
          <p className="mb-4 text-sm text-muted">Your code will be tested with these, so check that each output is correct.</p>
          <div className="space-y-5">
            {samples.map((s, i) => (
              <div key={i} className="grid gap-4 sm:grid-cols-[1fr_1fr_auto]">
                <TextArea label={`Input ${i + 1}`} rows={3} className="font-mono text-sm" maxLength={5000} value={s.input} onChange={(e) => setSample(i, { input: e.target.value })} />
                <TextArea label={`Expected output ${i + 1}`} rows={3} className="font-mono text-sm" maxLength={5000} required value={s.expectedOutput} onChange={(e) => setSample(i, { expectedOutput: e.target.value })} />
                {samples.length > 1 && <Button variant="ghost" icon={Trash2} className="sm:mt-7" onClick={() => setSamples(samples.filter((_, j) => j !== i))}>Remove</Button>}
              </div>
            ))}
          </div>
        </Card>
        <Button type="submit" busy={create.isPending}>Save and start</Button>
      </form>
    </>
  )
}
