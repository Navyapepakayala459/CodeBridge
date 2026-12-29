import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useRef, useState } from 'react'
import { api } from '../../lib/api'
import type { Language, Session, SessionState } from '../../lib/types'

const BUSY: SessionState[] = ['REASONING_EVALUATION', 'CODE_EXECUTION', 'FINAL_EVALUATION']
const keyOf = (problemId: number) => ['session', problemId]

/** Opens the student's session for a problem. The backend creates it on the first visit. */
export function useSession(problemId: number) {
  const queryClient = useQueryClient()
  return useQuery({
    queryKey: keyOf(problemId),
    queryFn: () => {
      const known = queryClient.getQueryData<Session>(keyOf(problemId))
      return known ? api<Session>(`/sessions/${known.id}`) : api<Session>('/sessions', 'POST', { problemId })
    },
    // After a reload during a check, this picks up the result when it is ready.
    refetchInterval: (query) => (query.state.data && BUSY.includes(query.state.data.state) ? 3000 : false),
  })
}

/** A step of the workflow. It answers with the new session, which then updates every panel. */
export function useStep<Body = void>(session: Session, path: string) {
  const queryClient = useQueryClient()
  const key = keyOf(session.problem.id)
  return useMutation({
    mutationFn: (body: Body) => api<Session>(`/sessions/${session.id}/${path}`, 'POST', body ?? undefined),
    onSuccess: (next) => {
      queryClient.setQueryData(key, next)
      queryClient.invalidateQueries({ queryKey: ['analytics'] })
      queryClient.invalidateQueries({ queryKey: ['problems'] })
      queryClient.invalidateQueries({ queryKey: ['timeline', session.id] })
    },
    // A failed check can still change the session, for example to offer exploratory mode.
    onError: () => queryClient.invalidateQueries({ queryKey: key }),
  })
}

export type SaveStatus = 'saved' | 'unsaved' | 'saving' | 'failed'
export type Drafts = ReturnType<typeof useDrafts>

const SAVE_DELAY_MS = 1000

/** Holds what the student types and saves it one second after the last change. */
export function useDrafts(session: Session) {
  const [pseudocode, setPseudocodeState] = useState(session.pseudocodeDraft ?? session.attempts.at(-1)?.content ?? '')
  const [sources, setSources] = useState(session.codeDrafts)
  const [language, setLanguageState] = useState<Language>(session.language)
  const [status, setStatus] = useState<SaveStatus>('saved')

  const pending = useRef<{ pseudocode?: string; language?: Language; source?: string }>({})
  const timer = useRef<ReturnType<typeof setTimeout>>(undefined)

  const flush = useCallback(async () => {
    clearTimeout(timer.current)
    const body = pending.current
    if (Object.keys(body).length === 0) return
    pending.current = {}
    setStatus('saving')
    try {
      await api(`/sessions/${session.id}/draft`, 'PUT', body)
      setStatus(Object.keys(pending.current).length ? 'unsaved' : 'saved')
    } catch {
      // Keep the text for the next try, but let newer typing win.
      pending.current = { ...body, ...pending.current }
      setStatus('failed')
    }
  }, [session.id])

  const change = (part: typeof pending.current) => {
    pending.current = { ...pending.current, ...part }
    setStatus('unsaved')
    clearTimeout(timer.current)
    timer.current = setTimeout(flush, SAVE_DELAY_MS)
  }

  useEffect(() => {
    const saveWhenHidden = () => { if (document.visibilityState === 'hidden') void flush() }
    document.addEventListener('visibilitychange', saveWhenHidden)
    return () => {
      document.removeEventListener('visibilitychange', saveWhenHidden)
      void flush()
    }
  }, [flush])

  const starter = session.starterCode[language] ?? ''
  return {
    pseudocode,
    setPseudocode: (text: string) => {
      if (text === pseudocode) return
      setPseudocodeState(text)
      change({ pseudocode: text })
    },
    language,
    setLanguage: async (next: Language) => {
      await flush()
      setLanguageState(next)
      change({ language: next })
    },
    source: sources[language] ?? starter,
    setSource: (text: string) => {
      if (text === (sources[language] ?? starter)) return
      setSources((all) => ({ ...all, [language]: text }))
      change({ language, source: text })
    },
    starter,
    status,
    flush,
  }
}
