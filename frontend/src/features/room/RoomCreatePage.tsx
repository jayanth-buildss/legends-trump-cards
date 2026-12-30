import { useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { apiFetch } from '../shared/api/client'
import type { CreateRoomResponse } from '../shared/api/types'

export default function RoomCreatePage() {
  const navigate = useNavigate()
  const [displayName, setDisplayName] = useState('')
  const [cardsEach, setCardsEach] = useState(10)
  const [deckCode, setDeckCode] = useState('LEGEND_CORE')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  async function create(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      const response = await apiFetch<CreateRoomResponse>('/api/rooms', {
        method: 'POST',
        body: JSON.stringify({
          hostDisplayName: displayName.trim(),
          cardsEach,
          deckCode,
        }),
      })
      sessionStorage.setItem(`room-token:${response.roomCode}`, response.hostGuestToken)
      navigate(`/room/${response.roomCode}/lobby`)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not create the room')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="page-shell">
      <button type="button" className="back-button" onClick={() => navigate(-1)}>← Back</button>
      <header className="page-header"><p className="eyebrow">Friend match</p><h1>Create room</h1></header>
      <form className="panel setup-form" onSubmit={create}>
        <label>Display name<input value={displayName} onChange={e => setDisplayName(e.target.value)} maxLength={80} required /></label>
        <fieldset><legend>Cards each</legend><div className="segmented">
          {[5, 10, 15, 25, 50].map(value => <label key={value}>
            <input type="radio" name="cards" checked={cardsEach === value} onChange={() => {
              setCardsEach(value)
              if (value === 50) setDeckCode('ALL_2026_ODI')
            }} /><span>{value}</span>
          </label>)}
        </div></fieldset>
        <label>Deck
          <select value={deckCode} onChange={event => setDeckCode(event.target.value)}>
            <option value="LEGEND_CORE">Legend Core</option>
            <option value="ERA_STARS">Era Stars</option>
            <option value="ALL_2026_ODI">All 2026 ODI</option>
          </select>
        </label>
        {error && <p className="inline-error" role="alert">{error}</p>}
        <button type="submit" className="primary-action" disabled={submitting}>
          {submitting ? 'Creating…' : 'Create room'}
        </button>
      </form>
    </main>
  )
}
