import { useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { apiFetch } from '../shared/api/client'
import type { JoinRoomResponse } from '../shared/api/types'

export default function RoomJoinPage() {
  const { code: routeCode } = useParams()
  const navigate = useNavigate()
  const [code, setCode] = useState(routeCode?.toUpperCase() ?? '')
  const [displayName, setDisplayName] = useState('')
  const [error, setError] = useState('')
  const [joining, setJoining] = useState(false)

  async function join(event: FormEvent) {
    event.preventDefault()
    setJoining(true)
    setError('')
    try {
      const normalized = code.trim().toUpperCase()
      const response = await apiFetch<JoinRoomResponse>(`/api/rooms/${normalized}/join`, {
        method: 'POST',
        body: JSON.stringify({ displayName: displayName.trim() }),
      })
      sessionStorage.setItem(`room-token:${normalized}`, response.guestGuestToken)
      navigate(`/room/${normalized}/lobby`)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not join the room')
    } finally {
      setJoining(false)
    }
  }

  return (
    <main className="page-shell">
      <button type="button" className="back-button" onClick={() => navigate(-1)}>← Back</button>
      <header className="page-header"><p className="eyebrow">Friend match</p><h1>Join room</h1></header>
      <form className="panel setup-form" onSubmit={join}>
        <label>Room code<input value={code} onChange={event => setCode(event.target.value.toUpperCase())} maxLength={12} required /></label>
        <label>Display name<input value={displayName} onChange={event => setDisplayName(event.target.value)} maxLength={80} required /></label>
        {error && <p className="inline-error" role="alert">{error}</p>}
        <button type="submit" className="primary-action" disabled={joining}>
          {joining ? 'Joining…' : 'Join room'}
        </button>
      </form>
    </main>
  )
}
