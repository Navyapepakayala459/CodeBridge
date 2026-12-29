import { useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from './api'
import type { Profile } from './types'

const SESSION_KEY = ['auth']

export function useAuth() {
  const queryClient = useQueryClient()
  const query = useQuery({
    queryKey: SESSION_KEY,
    queryFn: () => api<{ user: Profile | null }>('/auth/session').then((s) => s.user),
    staleTime: 5 * 60_000,
  })

  /** Reloads who is signed in. This also fetches the new CSRF token that a sign-in creates. */
  const refresh = async () => {
    const { user } = await api<{ user: Profile | null }>('/auth/session')
    queryClient.setQueryData(SESSION_KEY, user)
  }

  return {
    user: query.data ?? null,
    loading: query.isPending,
    error: query.error,
    retry: query.refetch,
    refresh,
    signIn: async (email: string, password: string) => {
      await api('/auth/login', 'POST', { email, password })
      queryClient.clear()
      await refresh()
    },
    register: async (displayName: string, email: string, password: string) => {
      await api('/auth/register', 'POST', { displayName, email, password })
      queryClient.clear()
      await refresh()
    },
    signOut: async () => {
      await api('/auth/logout', 'POST')
      queryClient.clear()
      await refresh()
    },
  }
}
