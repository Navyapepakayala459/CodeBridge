import { useMutation } from '@tanstack/react-query'
import type { FormEvent } from 'react'
import { useNavigate, useSearchParams } from 'react-router'
import { Button, Card, Notice, PageHeader, SelectField, TextArea, TextField } from '../components/ui'
import { api, ApiError, messageOf } from '../lib/api'
import { useAuth } from '../lib/auth'
import { LANGUAGES, SKILL_LEVELS, TOPICS } from '../lib/labels'
import { useTitle } from '../lib/useTitle'

export default function ProfilePage() {
  useTitle('Profile')
  const { user, refresh } = useAuth()
  const navigate = useNavigate()
  const welcome = useSearchParams()[0].has('welcome')

  const save = useMutation({
    mutationFn: async (body: object) => {
      await api('/profile', 'PUT', body)
      await refresh()
    },
    onSuccess: () => { if (welcome) navigate('/dashboard') },
  })
  const password = useMutation({ mutationFn: (body: object) => api('/profile/password', 'PUT', body) })
  const passwordFields = password.error instanceof ApiError ? password.error.fields : {}

  if (!user) return null

  const submitProfile = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const f = new FormData(event.currentTarget)
    save.mutate({
      displayName: f.get('displayName'),
      skillLevel: f.get('skillLevel'),
      preferredLanguage: f.get('preferredLanguage'),
      learningGoal: f.get('learningGoal'),
      preferredTopics: f.getAll('preferredTopics'),
    })
  }

  const submitPassword = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = event.currentTarget
    password.mutate(Object.fromEntries(new FormData(form)), { onSuccess: () => form.reset() })
  }

  return (
    <>
      <PageHeader title={welcome ? 'Set up your learning profile' : 'Profile'} description="Your level decides how much starter code and how much detail in hints you get." />
      <div className="max-w-2xl space-y-6">
        <Card>
          <form onSubmit={submitProfile} className="space-y-5">
            <TextField label="Name" name="displayName" defaultValue={user.displayName} maxLength={80} required />
            {!welcome && <TextField label="Email" value={user.email} disabled readOnly />}
            <div className="grid gap-4 sm:grid-cols-2">
              <SelectField label="Skill level" name="skillLevel" options={SKILL_LEVELS} defaultValue={user.skillLevel} />
              <SelectField label="Preferred language" name="preferredLanguage" options={LANGUAGES} defaultValue={user.preferredLanguage} />
            </div>
            <TextArea label="Learning goal" name="learningGoal" rows={2} maxLength={300} defaultValue={user.learningGoal ?? ''} placeholder="For example, prepare for placement interviews" />
            <fieldset>
              <legend className="mb-2 text-sm font-medium">Topics you want to practise</legend>
              <div className="flex flex-wrap gap-2">
                {Object.entries(TOPICS).map(([value, label]) => (
                  <label key={value} className="cursor-pointer rounded-md border border-line px-3 py-1.5 text-sm text-muted transition-colors hover:bg-surface-2 has-checked:border-accent has-checked:bg-accent/12 has-checked:text-accent has-focus-visible:outline-2 has-focus-visible:outline-accent">
                    <input type="checkbox" name="preferredTopics" value={value} defaultChecked={user.preferredTopics.includes(value as never)} className="sr-only" />
                    {label}
                  </label>
                ))}
              </div>
            </fieldset>
            {save.isError && <Notice tone="bad">{messageOf(save.error)}</Notice>}
            {save.isSuccess && !welcome && <Notice tone="good">Your profile is saved.</Notice>}
            <Button type="submit" busy={save.isPending}>{welcome ? 'Save and continue' : 'Save profile'}</Button>
          </form>
        </Card>
        {!welcome && (
          <Card title="Change password">
            <form onSubmit={submitPassword} className="space-y-4">
              <TextField label="Current password" name="currentPassword" type="password" autoComplete="current-password" required error={passwordFields.currentPassword} />
              <TextField label="New password" name="newPassword" type="password" autoComplete="new-password" minLength={8} maxLength={72} required hint="At least 8 characters" error={passwordFields.newPassword} />
              {password.isError && <Notice tone="bad">{messageOf(password.error)}</Notice>}
              {password.isSuccess && <Notice tone="good">Your password is changed.</Notice>}
              <Button type="submit" variant="secondary" busy={password.isPending}>Change password</Button>
            </form>
          </Card>
        )}
      </div>
    </>
  )
}
