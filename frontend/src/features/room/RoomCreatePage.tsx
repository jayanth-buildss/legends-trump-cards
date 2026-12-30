import { useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { apiFetch } from '../shared/api/client'
import type { CreateRoomResponse } from '../shared/api/types'

const DECK_OPTIONS = [
  { code: 'LEGEND_CORE', name: 'Legend Core', tag: 'Core', desc: 'Iconic ODI greats from the core deck.' },
  { code: 'ERA_STARS', name: 'Era Stars', tag: 'Eras', desc: 'Standout stars across modern ODI eras.' },
  { code: 'ALL_2026_ODI', name: 'All 2026 ODI', tag: 'Full Set', desc: 'Required for 50 cards per player.' },
] as const

const CARD_COUNTS = [5, 10, 15, 25, 50] as const

export default function RoomCreatePage() {
  const navigate = useNavigate()
  const [displayName, setDisplayName] = useState('')
  const [cardsEach, setCardsEach] = useState(10)
  const [deckCode, setDeckCode] = useState('LEGEND_CORE')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  function handleCardsEach(value: number) {
    setCardsEach(value)
    if (value === 50) setDeckCode('ALL_2026_ODI')
  }

  function handleDeck(code: string) {
    if (cardsEach === 50 && code !== 'ALL_2026_ODI') return
    setDeckCode(code)
  }

  async function create(event: FormEvent) {
    event.preventDefault()
    if (cardsEach === 50 && deckCode !== 'ALL_2026_ODI') {
      setError('50 cards each requires the All 2026 ODI deck.')
      return
    }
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

  const selectedDeck = DECK_OPTIONS.find(d => d.code === deckCode) ?? DECK_OPTIONS[0]

  return (
    <main className="page-container">
      <nav className="breadcrumb" aria-label="Breadcrumb">
        <button type="button" onClick={() => navigate('/')}>Home</button>
        <span aria-hidden="true">›</span>
        <strong>Create Room</strong>
      </nav>

      <header className="page-heading">
        <p className="eyebrow">Friend Match</p>
        <h1>Create Room</h1>
        <p>Set up an online room and invite a friend using your room code.</p>
      </header>

      <form className="setup-layout" onSubmit={create}>
        <div className="setup-steps">
          <section className="surface-card setup-section">
            <div className="step-head">
              <span className="step-badge">1</span>
              <h2>Your Display Name</h2>
            </div>
            <label className="field-label">
              <span className="sr-only">Display name</span>
              <input
                className="field-input"
                value={displayName}
                onChange={e => setDisplayName(e.target.value)}
                maxLength={80}
                placeholder="Enter your name"
                required
              />
            </label>
          </section>

          <section className="surface-card setup-section">
            <div className="step-head">
              <span className="step-badge">2</span>
              <h2>Choose Deck</h2>
            </div>
            <div className="option-grid-3">
              {DECK_OPTIONS.map(option => {
                const locked = cardsEach === 50 && option.code !== 'ALL_2026_ODI'
                const selected = deckCode === option.code
                return (
                  <button
                    key={option.code}
                    type="button"
                    disabled={locked}
                    aria-pressed={selected}
                    className={`choice-card ${selected ? 'is-selected' : ''}`}
                    style={locked ? { opacity: 0.45, cursor: 'not-allowed' } : undefined}
                    onClick={() => handleDeck(option.code)}
                  >
                    <strong>{option.name}</strong>
                    <span className="choice-tag">{locked ? 'Needs ≤25' : option.tag}</span>
                    <small>{option.desc}</small>
                  </button>
                )
              })}
            </div>
          </section>

          <section className="surface-card setup-section">
            <div className="step-head">
              <span className="step-badge">3</span>
              <h2>Cards Each</h2>
            </div>
            <div className="cards-each-grid">
              {CARD_COUNTS.map(value => (
                <button
                  key={value}
                  type="button"
                  aria-pressed={cardsEach === value}
                  className={`count-pill ${cardsEach === value ? 'is-selected' : ''}`}
                  onClick={() => handleCardsEach(value)}
                >
                  <strong>{value}</strong>
                </button>
              ))}
            </div>
          </section>
        </div>

        <aside className="surface-card summary-panel" aria-label="Room summary">
          <h2>Room Summary</h2>
          <dl className="summary-list">
            <div className="summary-row"><dt>Host</dt><dd>{displayName.trim() || '—'}</dd></div>
            <div className="summary-row"><dt>Deck</dt><dd>{selectedDeck.name}</dd></div>
            <div className="summary-row"><dt>Cards each</dt><dd>{cardsEach}</dd></div>
          </dl>
          {error && <p className="inline-error" role="alert">{error}</p>}
          <button type="submit" className="btn btn-teal btn-block" disabled={submitting}>
            {submitting ? 'Creating…' : 'Create Room →'}
          </button>
          <button type="button" className="btn btn-outline btn-block" onClick={() => navigate('/room/join')}>
            Join Existing Room
          </button>
        </aside>
      </form>
    </main>
  )
}
