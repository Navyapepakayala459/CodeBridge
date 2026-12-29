import { useMutation } from '@tanstack/react-query'
import type { FormEvent } from 'react'
import { Link, Navigate, useLocation } from 'react-router'
import { Button, Notice, TextField } from '../components/ui'
import { messageOf } from '../lib/api'
import { useAuth } from '../lib/auth'
import { useTitle } from '../lib/useTitle'
import { AuthLayout } from './AuthLayout'

export function LoginPage() {
  useTitle('Sign in')
  const { user, signIn } = useAuth()
  const from = (useLocation().state as { from?: string } | null)?.from ?? '/dashboard'
  const login = useMutation({ mutationFn: (f: FormData) => signIn(String(f.get('email')), String(f.get('password'))) })

  if (user) return <Navigate to={from} replace />

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    login.mutate(new FormData(event.currentTarget))
  }

  return (
    <AuthLayout title="Sign in" footer={<>New here? <Link className="font-medium text-accent hover:underline" to="/register">Create an account</Link></>}>
      <form onSubmit={submit} className="space-y-4">
        {login.isError && <Notice tone="bad">{messageOf(login.error)}</Notice>}
        <TextField label="Email" name="email" type="email" autoComplete="email" required autoFocus />
        <TextField label="Password" name="password" type="password" autoComplete="current-password" required />
        <Button type="submit" busy={login.isPending} className="w-full">Sign in</Button>
      </form>
    </AuthLayout>
  )
}
