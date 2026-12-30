import type { Card, Round } from '../../shared/api/types'
import { formatStatValue, getStatMeta } from '../../shared/format/stats'

type MatchResultModalProps = {
  youWon: boolean | null
  youScore: number
  opponentScore: number
  rounds: Round[]
  bestCard: Card | null
  biggestWin: Round | null
  busy: boolean
  onRematch: () => void
  onChangeDeck: () => void
  onShare: () => void
  shareNotice: string
}

export function MatchResultModal({
  youWon,
  youScore,
  opponentScore,
  rounds,
  bestCard,
  biggestWin,
  busy,
  onRematch,
  onChangeDeck,
  onShare,
  shareNotice,
}: MatchResultModalProps) {
  const heading = youWon === true ? 'Victory!' : youWon === false ? 'Match Over' : 'Draw!'
  const subtitle = youWon === true
    ? 'You outplayed the deck and claimed the pot.'
    : youWon === false
      ? 'Close battle — jump back in for revenge.'
      : 'Deadlock after all rounds.'

  return (
    <section className={`match-end-panel ${youWon === true ? 'is-victory' : ''}`} aria-live="polite">
      {youWon === true && (
        <div className="confetti-layer" aria-hidden="true">
          {Array.from({ length: 14 }).map((_, i) => (
            <span key={i} className={`confetti c-${i % 4}`} style={{ left: `${6 + i * 6.8}%`, animationDelay: `${(i % 5) * 0.14}s` }} />
          ))}
        </div>
      )}

      <div className="trophy-badge" aria-hidden="true">
        {youWon === true ? '🏆' : youWon === false ? '🏏' : '⚖️'}
      </div>
      <p className="eyebrow">Final result</p>
      <h2>{heading}</h2>
      <p className="end-subtitle">{subtitle}</p>

      <div className="end-score-grid">
        <div><span>You</span><strong>{youScore}</strong></div>
        <div><span>Rounds</span><strong>{rounds.length}</strong></div>
        <div><span>Opponent</span><strong>{opponentScore}</strong></div>
      </div>

      <div className="end-highlights">
        {bestCard && (
          <div className="highlight-card">
            <small>Best card</small>
            <strong>{bestCard.name}</strong>
            <span>OVR {bestCard.overallRating ?? '—'} · {bestCard.rarity}</span>
          </div>
        )}
        {biggestWin && (
          <div className="highlight-card">
            <small>Biggest win</small>
            <strong>{getStatMeta(biggestWin.pickedStat).label}</strong>
            <span>
              {formatStatValue(biggestWin.pickedStat, biggestWin.humanValue)} vs {formatStatValue(biggestWin.pickedStat, biggestWin.opponentValue)}
              {biggestWin.cardsTransferred > 2 ? ` (+${biggestWin.cardsTransferred})` : ''}
            </span>
          </div>
        )}
      </div>

      <div className="end-actions">
        <button type="button" className="primary-action" disabled={busy} onClick={onRematch}>
          {busy ? 'Starting…' : 'Rematch'}
        </button>
        <button type="button" className="secondary-action" onClick={onChangeDeck}>
          Change deck
        </button>
        <button type="button" className="secondary-action" onClick={onShare}>
          Share result
        </button>
      </div>
      {shareNotice && <p className="share-notice" role="status">{shareNotice}</p>}
    </section>
  )
}
