import { useMutation } from '@tanstack/react-query'
import type { FormEvent } from 'react'
import { Link, Navigate } from 'react-router'
import { Button, Notice, TextField } from '../components/ui'
import { ApiError, messageOf } from '../lib/api'
import { useAuth } from '../lib/auth'
import { useTitle } from '../lib/useTitle'
import { AuthLayout } from './AuthLayout'

export function RegisterPage() {
  useTitle('Create account')
  const { user, register } = useAuth()
  const create = useMutation({
    mutationFn: (f: FormData) => register(String(f.get('displayName')), String(f.get('email')), String(f.get('password'))),
  })
  const fields = create.error instanceof ApiError ? create.error.fields : {}

  // A new student sets their level first, because it decides the starter code and the hints.
  if (user) return <Navigate to={create.isSuccess ? '/profile?welcome=1' : '/dashboard'} replace />

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    create.mutate(new FormData(event.currentTarget))
  }

  return (
    <AuthLayout title="Create account" footer={<>Already registered? <Link className="font-medium text-accent hover:underline" to="/login">Sign in</Link></>}>
      <form onSubmit={submit} className="space-y-4">
        {create.isError && Object.keys(fields).length === 0 && <Notice tone="bad">{messageOf(create.error)}</Notice>}
        <TextField label="Name" name="displayName" autoComplete="name" maxLength={80} required autoFocus error={fields.displayName} />
        <TextField label="Email" name="email" type="email" autoComplete="email" maxLength={254} required error={fields.email} />
        <TextField label="Password" name="password" type="password" autoComplete="new-password" minLength={8} maxLength={72} required hint="At least 8 characters" error={fields.password} />
        <Button type="submit" busy={create.isPending} className="w-full">Create account</Button>
      </form>
    </AuthLayout>
  )
}
