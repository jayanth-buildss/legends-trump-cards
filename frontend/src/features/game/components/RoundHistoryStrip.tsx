import type { Round } from '../../shared/api/types'
import { formatStatValue, getStatMeta } from '../../shared/format/stats'

export function RoundHistoryStrip({ rounds }: { rounds: Round[] }) {
  if (rounds.length === 0) return null
  const recent = rounds.slice(-8).reverse()

  return (
    <section className="history-strip" aria-label="Recent rounds">
      <span className="history-title">History</span>
      <div className="history-items">
        {recent.map(r => {
          const meta = getStatMeta(r.pickedStat)
          const outcome = r.tie ? 'tie' : r.winnerIsHuman === true ? 'win' : 'loss'
          return (
            <div
              key={r.roundNumber}
              className={`history-chip outcome-${outcome}`}
              title={`Round ${r.roundNumber}: ${meta.label} (${formatStatValue(r.pickedStat, r.humanValue)} vs ${formatStatValue(r.pickedStat, r.opponentValue)})`}
            >
              <span className="hc-round">R{r.roundNumber}</span>
              <span className="hc-stat">{meta.shortLabel}</span>
              <span className="hc-badge">{r.tie ? '=' : r.winnerIsHuman ? 'W' : 'L'}</span>
            </div>
          )
        })}
      </div>
    </section>
  )
}
