import { useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { apiFetch } from '../shared/api/client'
import type { CreateGameRequest, GameState } from '../shared/api/types'
import { ErrorState } from '../shared/components/Status'

const DECK_OPTIONS = [
  { code: 'LEGEND_CORE', name: 'Legend Core', tag: 'Core', desc: 'Iconic ODI greats from the core deck.' },
  { code: 'ERA_STARS', name: 'Era Stars', tag: 'Eras', desc: 'Standout stars across modern ODI eras.' },
  { code: 'ALL_2026_ODI', name: 'All 2026 ODI', tag: 'Full Set', desc: 'Required for 50 cards per player.' },
] as const

const DIFFICULTY_OPTIONS = [
  { code: 'EASY', name: 'Easy', tag: 'Casual', desc: 'Computer picks stats randomly.' },
  { code: 'MEDIUM', name: 'Medium', tag: 'Recommended', desc: 'Mostly picks its strongest rating.' },
  { code: 'HARD', name: 'Hard', tag: 'Tough', desc: 'Always targets its highest rating.' },
] as const

const CARD_COUNTS = [
  { value: 5, hint: 'Quick' },
  { value: 10, hint: 'Short' },
  { value: 15, hint: 'Balanced' },
  { value: 25, hint: 'Classic' },
  { value: 50, hint: 'Full' },
] as const

export default function GameSetupPage() {
  const navigate = useNavigate()
  const [cardsEach, setCardsEach] = useState(10)
  const [deck, setDeck] = useState('LEGEND_CORE')
  const [difficulty, setDifficulty] = useState('MEDIUM')
  const [displayName, setDisplayName] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  function handleCardsEach(value: number) {
    setCardsEach(value)
    if (value === 50) {
      setDeck('ALL_2026_ODI')
    }
  }

  function handleDeck(code: string) {
    if (cardsEach === 50 && code !== 'ALL_2026_ODI') return
    setDeck(code)
  }

  function reset() {
    setDisplayName('')
    setCardsEach(10)
    setDeck('LEGEND_CORE')
    setDifficulty('MEDIUM')
    setError('')
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (cardsEach === 50 && deck !== 'ALL_2026_ODI') {
      setError('50 cards each requires the All 2026 ODI deck.')
      return
    }
    setSubmitting(true)
    setError('')
    try {
      const body: CreateGameRequest = { deck, cardsEach, difficulty, displayName: displayName.trim() }
      const game = await apiFetch<GameState>('/api/games', { method: 'POST', body: JSON.stringify(body) })
      navigate(`/game/${game.gameId}`)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not create the match')
    } finally {
      setSubmitting(false)
    }
  }

  const selectedDeck = DECK_OPTIONS.find(d => d.code === deck) ?? DECK_OPTIONS[0]
  const selectedDifficulty = DIFFICULTY_OPTIONS.find(d => d.code === difficulty) ?? DIFFICULTY_OPTIONS[1]

  return (
    <main className="page-container">
      <nav className="breadcrumb" aria-label="Breadcrumb">
        <button type="button" onClick={() => navigate('/')}>Home</button>
        <span aria-hidden="true">›</span>
        <strong>Match Setup</strong>
      </nav>

      <header className="page-heading">
        <p className="eyebrow">Play vs Computer</p>
        <h1>Match Setup</h1>
        <p>Choose your deck, cards per player, and AI difficulty to start.</p>
      </header>

      <form className="setup-layout" onSubmit={submit}>
        <div className="setup-steps">
          <section className="surface-card setup-section">
            <div className="step-head">
              <span className="step-badge">1</span>
              <h2>Choose Your Deck</h2>
            </div>
            <div className="option-grid-3">
              {DECK_OPTIONS.map(option => {
                const locked = cardsEach === 50 && option.code !== 'ALL_2026_ODI'
                const selected = deck === option.code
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
              <span className="step-badge">2</span>
              <h2>Cards Each</h2>
            </div>
            <div className="cards-each-grid">
              {CARD_COUNTS.map(item => (
                <button
                  key={item.value}
                  type="button"
                  aria-pressed={cardsEach === item.value}
                  className={`count-pill ${cardsEach === item.value ? 'is-selected' : ''}`}
                  onClick={() => handleCardsEach(item.value)}
                >
                  <strong>{item.value}</strong>
                  <small>{item.hint}</small>
                </button>
              ))}
            </div>
            {cardsEach === 50 && (
              <p style={{ margin: '10px 0 0', fontSize: 12, color: '#0f766e', fontWeight: 700 }}>
                All 2026 ODI is automatically selected for 50-card matches.
              </p>
            )}
          </section>

          <section className="surface-card setup-section">
            <div className="step-head">
              <span className="step-badge">3</span>
              <h2>AI Difficulty</h2>
            </div>
            <div className="option-grid-3">
              {DIFFICULTY_OPTIONS.map(option => (
                <button
                  key={option.code}
                  type="button"
                  aria-pressed={difficulty === option.code}
                  className={`choice-card ${difficulty === option.code ? 'is-selected' : ''}`}
                  onClick={() => setDifficulty(option.code)}
                >
                  <strong>{option.name}</strong>
                  <span className="choice-tag">{option.tag}</span>
                  <small>{option.desc}</small>
                </button>
              ))}
            </div>
          </section>

          <section className="surface-card setup-section">
            <div className="step-head">
              <span className="step-badge">4</span>
              <h2>Display Name</h2>
            </div>
            <label className="field-label">
              <span className="sr-only">Display name</span>
              <input
                className="field-input"
                value={displayName}
                onChange={e => setDisplayName(e.target.value)}
                maxLength={80}
                placeholder="Your name (optional)"
              />
            </label>
          </section>
        </div>

        <aside className="surface-card summary-panel" aria-label="Match summary">
          <h2>Match Summary</h2>
          <dl className="summary-list">
            <div className="summary-row"><dt>Deck</dt><dd>{selectedDeck.name}</dd></div>
            <div className="summary-row"><dt>Cards each</dt><dd>{cardsEach}</dd></div>
            <div className="summary-row"><dt>Total in match</dt><dd>{cardsEach * 2}</dd></div>
            <div className="summary-row"><dt>Difficulty</dt><dd>{selectedDifficulty.name}</dd></div>
            <div className="summary-row"><dt>Opponent</dt><dd>Computer</dd></div>
          </dl>

          {error && <ErrorState message={error} />}

          <button type="submit" className="btn btn-teal btn-block" disabled={submitting}>
            {submitting ? 'Starting…' : 'Start Match →'}
          </button>
          <button type="button" className="btn btn-outline btn-block" onClick={reset}>
            Reset
          </button>
        </aside>
      </form>
    </main>
  )
}
