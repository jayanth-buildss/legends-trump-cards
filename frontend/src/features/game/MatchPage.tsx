import { useCallback, useEffect, useState } from 'react'
import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { apiFetch } from '../shared/api/client'
import type { Card, GameState, RoomLobby, Round } from '../shared/api/types'
import { EmptyState, ErrorState, Loading } from '../shared/components/Status'

const stats: Array<{ key: string; label: string; field: keyof Card }> = [
  { key: 'matches', label: 'Matches', field: 'matches' },
  { key: 'runs', label: 'Runs', field: 'runs' },
  { key: 'battingAverage', label: 'Batting avg', field: 'battingAverage' },
  { key: 'strikeRate', label: 'Strike rate', field: 'strikeRate' },
  { key: 'hundreds', label: 'Hundreds', field: 'hundreds' },
  { key: 'highestScore', label: 'Highest score', field: 'highestScore' },
  { key: 'wickets', label: 'Wickets', field: 'wickets' },
  { key: 'bowlingAverage', label: 'Bowling avg', field: 'bowlingAverage' },
  { key: 'economy', label: 'Economy', field: 'economy' },
  { key: 'catches', label: 'Catches', field: 'catches' },
]

function value(card: Card, field: keyof Card) {
  const result = card[field]
  return result == null ? '—' : String(result)
}

export default function MatchPage() {
  const { gameId } = useParams()
  const [searchParams] = useSearchParams()
  const roomCode = searchParams.get('room') ?? ''
  const roomMode = roomCode !== ''
  const navigate = useNavigate()
  const [game, setGame] = useState<GameState | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [picking, setPicking] = useState(false)

  const load = useCallback(async (silent = false) => {
    if (!gameId) return
    if (!silent) setError('')
    try {
      if (roomMode) {
        const token = sessionStorage.getItem(`room-token:${roomCode}`) ?? ''
        const lobby = await apiFetch<RoomLobby>(`/api/rooms/${roomCode}`, {
          headers: { 'X-Guest-Token': token },
        })
        setGame({
          gameId: lobby.gameId ?? gameId,
          status: lobby.status,
          cardsEach: lobby.cardsEach,
          difficulty: lobby.difficulty,
          humanCardCount: lobby.callerCardCount,
          opponentCardCount: lobby.opponentCardCount,
          tiePotCardCount: lobby.tiePotCardCount,
          callerPlayerId: lobby.currentTurnPlayerId,
          winnerPlayerId: null,
          humanTopCard: lobby.callerTopCard,
          lastRound: lobby.lastRound,
        })
      } else {
        setGame(await apiFetch<GameState>(`/api/games/${gameId}`))
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load the match')
    } finally {
      // Loading completion is handled by the effect or explicit retry.
    }
  }, [gameId, roomCode, roomMode])

  useEffect(() => {
    void load(true).finally(() => setLoading(false))
  }, [load])

  async function pick(key: string) {
    if (!game || !game.humanTopCard || picking) return
    setPicking(true)
    setError('')
    try {
      const roundNumber = (game.lastRound?.roundNumber ?? 0) + 1
      if (roomMode) {
        const token = sessionStorage.getItem(`room-token:${roomCode}`) ?? ''
        const result = await apiFetch<{ game: GameState; round: Round }>(
          `/api/rooms/${roomCode}/games/${gameId}/rounds/${roundNumber}/pick`,
          {
            method: 'POST',
            body: JSON.stringify({ stat: key }),
            headers: {
              'X-Guest-Token': token,
              'Idempotency-Key': `${gameId}-${roundNumber}`,
            },
          })
        await load()
        setGame(result.game)
      } else {
        const result = await apiFetch<{ game: GameState; round: Round }>(`/api/games/${game.gameId}/rounds/${roundNumber}/pick`, {
          method: 'POST',
          body: JSON.stringify({ stat: key }),
          headers: { 'Idempotency-Key': `${game.gameId}-${roundNumber}` },
        })
        setGame(result.game)
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not pick the stat')
    } finally {
      setPicking(false)
    }
  }

  if (loading) return <main className="page-shell"><Loading label="Loading match…" /></main>
  if (error) return <main className="page-shell"><ErrorState message={error} onRetry={() => void load()} /></main>
  if (!game) return <main className="page-shell"><EmptyState message="Match not found." /></main>

  const card = game.humanTopCard
  const last = game.lastRound
  const roundOver = game.status === 'COMPLETED'

  return (
    <main className="match-shell">
      <header className="match-header">
        <button type="button" className="icon-button" aria-label="Back to home" onClick={() => navigate('/')}>←</button>
        <div><span>Match</span><strong>{game.status === 'COMPLETED' ? 'Complete' : 'In play'}</strong></div>
        <span className="round-number">Round {(last?.roundNumber ?? 0) + (roundOver ? 0 : 1)}</span>
      </header>

      <section className="score-row" aria-label="Card counts">
        <div><span>You</span><strong>{game.humanCardCount}</strong></div>
        <div className="pot"><span>Tie pot</span><strong>{game.tiePotCardCount}</strong></div>
        <div><span>Opponent</span><strong>{game.opponentCardCount}</strong></div>
      </section>

      <section className="cards-table" aria-label="Current cards">
        <article className="player-card opponent-card">
          <div className="card-back" aria-label="Opponent card hidden"><span>LEGENDS</span></div>
          {last && <div className="reveal-values"><strong>{last.opponentCard.name}</strong>{last.pickedStat && <span>{last.pickedStat}: {last.opponentValue}</span>}</div>}
        </article>
        {card && (
          <article className="player-card">
            <div className="card-image" role="img" aria-label={card.name}><span>{card.name.slice(0, 1)}</span></div>
            <div className="card-title"><strong>{card.name}</strong><span>{card.country} · {card.role}</span></div>
          </article>
        )}
      </section>

      {!roundOver ? (
        <section className="stat-grid" aria-label="Choose a stat">
          {stats.map(stat => (
            <button type="button" key={stat.key} disabled={picking || !card} onClick={() => void pick(stat.key)}>
              <span>{stat.label}</span><strong>{card ? value(card, stat.field) : '—'}</strong>
            </button>
          ))}
        </section>
      ) : (
        <section className="result-panel" aria-live="polite">
          <p className="eyebrow">Result</p>
          <h2>{game.winnerPlayerId ? 'Match complete' : 'Match complete'}</h2>
            <button type="button" className="primary-action" onClick={async () => {
              if (roomMode) {
                const token = sessionStorage.getItem(`room-token:${roomCode}`) ?? ''
                const lobby = await apiFetch<RoomLobby>(`/api/rooms/${roomCode}/rematch`, {
                  method: 'POST',
                  headers: { 'X-Guest-Token': token },
                })
                if (lobby.gameId) navigate(`/game/${lobby.gameId}?room=${roomCode}`)
              } else {
                navigate('/game/setup')
              }
            }}>Rematch</button>
        </section>
      )}

      {last && (
        <aside className="round-result" aria-live="polite">
          <span>{last.tie ? 'Tie — pot grows' : 'Round resolved'}</span>
          {last.pickedStat && <strong>{last.pickedStat}: {last.humanValue} vs {last.opponentValue}</strong>}
        </aside>
      )}
      {game.callerPlayerId && <p className="caller">Caller: {game.callerPlayerId}</p>}
    </main>
  )
}
