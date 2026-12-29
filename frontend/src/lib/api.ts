export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
    readonly fields: Record<string, string> = {},
  ) {
    super(message)
  }
}

function csrfToken(): string {
  const cookie = document.cookie.split('; ').find((c) => c.startsWith('XSRF-TOKEN='))
  return cookie ? decodeURIComponent(cookie.slice('XSRF-TOKEN='.length)) : ''
}

/** Calls the backend. The session cookie is HttpOnly, so no token is ever stored in JavaScript. */
export async function api<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  let response: Response
  try {
    // The backend hands out the CSRF cookie with this request, for example after cookies were cleared.
    if (method !== 'GET' && !csrfToken()) await fetch('/api/auth/session', { credentials: 'same-origin' })
    response = await fetch(`/api${path}`, {
      method,
      credentials: 'same-origin',
      headers: {
        Accept: 'application/json',
        ...(body !== undefined && { 'Content-Type': 'application/json' }),
        ...(method !== 'GET' && { 'X-XSRF-TOKEN': csrfToken() }),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'NETWORK', 'The server cannot be reached. Check your connection and try again.')
  }
  const text = await response.text()
  let data: unknown = null
  try {
    data = text ? JSON.parse(text) : null
  } catch {
    // A proxy can answer with an HTML page. The status code below still tells what happened.
  }
  if (!response.ok) {
    const error = (data ?? {}) as { code?: string; message?: string; fields?: Record<string, string> }
    const message = error.message ?? 'The server did not answer as expected. Try again in a moment.'
    throw new ApiError(response.status, error.code ?? 'HTTP_ERROR', message, error.fields)
  }
  return data as T
}

export const messageOf = (error: unknown): string =>
  error instanceof Error ? error.message : 'Something went wrong. Try again.'

/** The browser's time zone, so that days and streaks match the student's calendar. */
export const timeZone = encodeURIComponent(Intl.DateTimeFormat().resolvedOptions().timeZone)
