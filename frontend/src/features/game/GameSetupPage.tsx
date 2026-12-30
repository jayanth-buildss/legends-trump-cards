import { useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { apiFetch } from '../shared/api/client'
import type { CreateGameRequest, GameState } from '../shared/api/types'
import { ErrorState } from '../shared/components/Status'

export default function GameSetupPage() {
  const navigate = useNavigate()
  const [cardsEach, setCardsEach] = useState(10)
  const [deck, setDeck] = useState('LEGEND_CORE')
  const [difficulty, setDifficulty] = useState('MEDIUM')
  const [displayName, setDisplayName] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent) {
    event.preventDefault()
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

  return (
    <main className="page-shell">
      <button type="button" className="back-button" onClick={() => navigate(-1)}>← Back</button>
      <header className="page-header"><p className="eyebrow">Solo match</p><h1>Match setup</h1></header>
      <form className="panel setup-form" onSubmit={submit}>
        <label>Display name
          <input value={displayName} onChange={e => setDisplayName(e.target.value)} maxLength={80} placeholder="Your name" />
        </label>
        <fieldset>
          <legend>Cards each</legend>
          <div className="segmented">
            {[5, 10, 15, 25, 50].map(value => (
              <label key={value}><input type="radio" name="cards" checked={cardsEach === value} onChange={() => {
                setCardsEach(value)
                if (value === 50) setDeck('ALL_2026_ODI')
              }} /><span>{value}</span></label>
            ))}
          </div>
        </fieldset>
        <label>Deck
          <select value={deck} onChange={e => setDeck(e.target.value)}>
            <option value="LEGEND_CORE">Legend Core</option>
            <option value="ERA_STARS">Era Stars</option>
            <option value="ALL_2026_ODI">All 2026 ODI</option>
          </select>
        </label>
        <fieldset>
          <legend>Difficulty</legend>
          <div className="segmented three">
            {['EASY', 'MEDIUM', 'HARD'].map(value => (
              <label key={value}><input type="radio" name="difficulty" checked={difficulty === value} onChange={() => setDifficulty(value)} /><span>{value}</span></label>
            ))}
          </div>
        </fieldset>
        {error && <ErrorState message={error} />}
        <button type="submit" className="primary-action" disabled={submitting}>{submitting ? 'Creating…' : 'Start match'}</button>
      </form>
    </main>
  )
}
