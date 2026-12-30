import { API_BASE_URL } from '../../shared/api/client'

export type SyncStatus = 'connected' | 'reconnecting'

/**
 * Header-authenticated SSE subscriber for friend rooms.
 * Uses fetch() ReadableStream instead of EventSource so X-Guest-Token is sent
 * via header (never leaked in URL/proxy logs). Reconnects with bounded backoff.
 */
export function subscribeRoomEvents(params: {
  roomCode: string
  token: string
  onEvent: (eventName: string) => void
  onStatus?: (status: SyncStatus) => void
}): () => void {
  const { roomCode, token, onEvent, onStatus } = params
  if (!roomCode || !token) {
    return () => {}
  }

  let closed = false
  let attempt = 0
  let controller: AbortController | null = null
  let retryTimer: number | null = null

  async function connect() {
    if (closed) return
    controller = new AbortController()
    try {
      const response = await fetch(`${API_BASE_URL}/api/rooms/${roomCode}/events`, {
        method: 'GET',
        headers: {
          Accept: 'text/event-stream',
          'X-Guest-Token': token,
        },
        signal: controller.signal,
      })
      if (!response.ok || !response.body) {
        throw new Error(`SSE HTTP ${response.status}`)
      }
      attempt = 0
      onStatus?.('connected')

      const reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''

      while (!closed) {
        const { done, value } = await reader.read()
        if (done) break
        buffer += decoder.decode(value, { stream: true })
        const frames = buffer.split(/\r?\n\r?\n/)
        buffer = frames.pop() ?? ''
        for (const frame of frames) {
          let eventName = 'message'
          let hasData = false
          for (const line of frame.split(/\r?\n/)) {
            if (line.startsWith('event:')) {
              eventName = line.slice(6).trim()
            } else if (line.startsWith('data:')) {
              hasData = true
            }
          }
          if (hasData) {
            onEvent(eventName)
          }
        }
      }
    } catch {
      if (closed) return
      onStatus?.('reconnecting')
    }

    if (closed) return
    const delay = Math.min(4000, 1000 * Math.pow(2, attempt++))
    retryTimer = window.setTimeout(() => {
      void connect()
    }, delay)
  }

  void connect()

  return () => {
    closed = true
    if (retryTimer != null) window.clearTimeout(retryTimer)
    controller?.abort()
  }
}
