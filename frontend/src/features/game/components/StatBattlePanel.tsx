import { useState } from 'react'
import type { Card, Round } from '../../shared/api/types'
import {
  ODI_STATS,
  formatStatValue,
  getCardStatValue,
  getStatMeta,
  isUnqualifiedStat,
  predictStatStrength,
  strengthLabel,
  type StatKey,
} from '../../shared/format/stats'

type StatBattlePanelProps = {
  card: Card
  revealedRound: Round | null
  isRevealed: boolean
  canPick: boolean
  disabledReason?: string
  pickingStat: StatKey | null
  onPick: (key: StatKey) => void
}

export function StatBattlePanel({
  card,
  revealedRound,
  isRevealed,
  canPick,
  disabledReason,
  pickingStat,
  onPick,
}: StatBattlePanelProps) {
  const [hovered, setHovered] = useState<StatKey | null>(null)
  const revealedMeta = isRevealed && revealedRound ? getStatMeta(revealedRound.pickedStat) : null

  const activeStat = hovered ?? pickingStat
  const activeValue = activeStat ? getCardStatValue(card, activeStat) : null
  const strength = activeStat ? predictStatStrength(activeStat, activeValue) : 0
  const strengthInfo = strengthLabel(strength)

  return (
    <section className="battle-panel" aria-label="Choose a stat to call">
      <div className="battle-panel-top">
        <div className="strength-meter" aria-live="polite">
          {activeStat ? (
            <>
              <div className="strength-meta">
                <span className="strength-stat">{getStatMeta(activeStat).label}</span>
                <span className={`strength-tag tone-${strengthInfo.tone}`}>{strengthInfo.text}</span>
              </div>
              <div className="strength-track" aria-hidden="true">
                <div
                  className={`strength-fill tone-${strengthInfo.tone}`}
                  style={{ width: `${strength}%` }}
                />
              </div>
            </>
          ) : (
            <span className="strength-hint">
              {canPick ? 'Call your strongest ODI stat (keys 1–9, 0)' : (disabledReason ?? 'Waiting for turn…')}
            </span>
          )}
        </div>
      </div>

      <div className="stat-battle-grid" role="group" aria-label="ODI stat options">
        {ODI_STATS.map((stat, idx) => {
          const youVal = getCardStatValue(card, stat.key)
          const unqualified = isUnqualifiedStat(stat.key, youVal)
          const isMatchedReveal = isRevealed && revealedMeta?.key === stat.key
          const isSelected = pickingStat === stat.key

          let resultClass = ''
          if (isMatchedReveal && revealedRound) {
            if (revealedRound.tie) resultClass = 'is-tie'
            else if (revealedRound.winnerIsHuman === true) resultClass = 'is-win'
            else resultClass = 'is-loss'
          }

          return (
            <button
              key={stat.key}
              type="button"
              className={`stat-btn ${isSelected ? 'is-selected' : ''} ${resultClass}`}
              disabled={!canPick || pickingStat !== null}
              title={
                unqualified
                  ? 'Not qualified — insufficient bowling volume for official ODI average/economy'
                  : stat.lowerIsBetter
                    ? `${stat.label} — lower is better`
                    : `${stat.label} — higher is better`
              }
              onMouseEnter={() => setHovered(stat.key)}
              onMouseLeave={() => setHovered(null)}
              onFocus={() => setHovered(stat.key)}
              onBlur={() => setHovered(null)}
              onClick={() => onPick(stat.key)}
            >
              <span className="stat-btn-left">
                <span className="stat-key-hint" aria-hidden="true">{(idx + 1) % 10}</span>
                <span className="stat-btn-label">{stat.label}</span>
                {stat.lowerIsBetter && <span className="stat-dir" aria-label="lower is better">↓</span>}
              </span>
              <span className="stat-btn-right">
                <strong className={unqualified ? 'is-nq' : ''}>
                  {formatStatValue(stat.key, youVal, {
                    notOut: stat.key === 'highestScore' && Boolean(card.highestScoreNotOut),
                  })}
                </strong>
                {isMatchedReveal && revealedRound && (
                  <small className="stat-vs">
                    vs {formatStatValue(stat.key, revealedRound.opponentValue, {
                      notOut: stat.key === 'highestScore' && Boolean(revealedRound.opponentCard.highestScoreNotOut),
                    })}
                  </small>
                )}
              </span>
            </button>
          )
        })}
      </div>
    </section>
  )
}
