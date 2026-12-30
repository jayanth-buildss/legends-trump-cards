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
    <main className="page-container narrow">
      <nav className="breadcrumb" aria-label="Breadcrumb">
        <button type="button" onClick={() => navigate('/')}>Home</button>
        <span aria-hidden="true">›</span>
        <strong>Join Room</strong>
      </nav>

      <header className="page-heading">
        <p className="eyebrow">Friend Match</p>
        <h1>Join Room</h1>
        <p>Enter the room code shared by the host and your display name.</p>
      </header>

      <form className="surface-card lobby-card" onSubmit={join}>
        <label className="field-label">
          Room Code
          <input
            className="field-input"
            value={code}
            onChange={event => setCode(event.target.value.toUpperCase())}
            maxLength={12}
            placeholder="e.g. ABC234"
            style={{ letterSpacing: '0.14em', fontWeight: 900, textTransform: 'uppercase' }}
            required
          />
        </label>
        <label className="field-label">
          Display Name
          <input
            className="field-input"
            value={displayName}
            onChange={event => setDisplayName(event.target.value)}
            maxLength={80}
            placeholder="Enter your name"
            required
          />
        </label>
        {error && <p className="inline-error" role="alert">{error}</p>}
        <button type="submit" className="btn btn-teal btn-block" disabled={joining}>
          {joining ? 'Joining…' : 'Join Room →'}
        </button>
      </form>
    </main>
  )
}
