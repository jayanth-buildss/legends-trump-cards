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
  onHome: () => void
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
  onHome,
}: MatchResultModalProps) {
  const heading = youWon === true ? 'Victory!' : youWon === false ? 'Defeat' : 'Draw!'
  const subtitle = youWon === true
    ? 'You claimed the opponent deck and conquered the battlefield.'
    : youWon === false
      ? 'A fierce clash — return to the arena for revenge.'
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
        <svg viewBox="0 0 48 48" width="38" height="38" fill="none">
          <path d="M14 8H34V22C34 27.5 29.5 32 24 32C18.5 32 14 27.5 14 22V8Z" stroke="#f5cb6c" strokeWidth="2.8" fill="rgba(245,203,108,0.18)" />
          <path d="M24 32V40M16 40H32" stroke="#f5cb6c" strokeWidth="2.8" strokeLinecap="round" />
          <path d="M14 12H8C8 18 10 22 14 22M34 12H40C40 18 38 22 34 22" stroke="#d4a24c" strokeWidth="2.4" strokeLinecap="round" />
        </svg>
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
            <span>Rating {bestCard.overallRating ?? '—'} · {bestCard.rarity}</span>
          </div>
        )}
        {biggestWin && (
          <div className="highlight-card">
            <small>Biggest win</small>
            <strong>{getStatMeta(biggestWin.pickedStat).label}</strong>
            <span>
              {formatStatValue(biggestWin.pickedStat, biggestWin.humanValue, {
                notOut: biggestWin.pickedStat === 'HIGHEST_SCORE' && Boolean(biggestWin.humanCard.highestScoreNotOut),
              })} vs {formatStatValue(biggestWin.pickedStat, biggestWin.opponentValue, {
                notOut: biggestWin.pickedStat === 'HIGHEST_SCORE' && Boolean(biggestWin.opponentCard.highestScoreNotOut),
              })}
              {biggestWin.cardsTransferred > 2 ? ` (+${biggestWin.cardsTransferred})` : ''}
            </span>
          </div>
        )}
      </div>

      <div className="end-actions">
        <button type="button" className="btn btn-teal" disabled={busy} onClick={onRematch}>
          {busy ? 'Starting…' : 'Rematch'}
        </button>
        <button type="button" className="btn btn-outline" onClick={onHome}>
          Return Home
        </button>
      </div>
    </section>
  )
}
