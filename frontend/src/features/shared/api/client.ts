export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/$/, '') ?? ''
const inFlightGetRequests = new Map<string, Promise<unknown>>()

export async function apiFetch<T>(path: string, init?: RequestInit): Promise<T> {
  const headers = new Headers(init?.headers)
  if (init?.body != null && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  const method = (init?.method ?? 'GET').toUpperCase()
  const url = `${API_BASE_URL}${path}`

  if (method === 'GET' && init?.body == null) {
    const existing = inFlightGetRequests.get(url)
    if (existing) {
      return existing as Promise<T>
    }
  }

  const request = (async (): Promise<T> => {
    const response = await fetch(url, {
      ...init,
      headers,
    })
    if (!response.ok) {
      let message = `Request failed (${response.status})`
      try {
        const body = await response.json() as
          | { message?: string; detail?: string; error?: string }
          | string
        if (typeof body === 'string') {
          message = body
        } else {
          message = body.message ?? body.detail ?? body.error ?? message
        }
      } catch {
        // Keep the status-based message.
      }
      throw new Error(message)
    }
    return response.status === 204 ? (undefined as T) : response.json() as Promise<T>
  })()

  if (method === 'GET' && init?.body == null) {
    inFlightGetRequests.set(url, request)
    void request.then(
      () => {
        if (inFlightGetRequests.get(url) === request) inFlightGetRequests.delete(url)
      },
      () => {
        if (inFlightGetRequests.get(url) === request) inFlightGetRequests.delete(url)
      },
    )
  }

  return request
}
