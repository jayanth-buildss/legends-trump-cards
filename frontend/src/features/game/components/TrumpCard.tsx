import type { Card } from '../../shared/api/types'
import {
  formatEraBadge,
  formatRoleLabel,
  getCountryAccent,
  getInitials,
  getJerseyNumber,
  getRarityTheme,
} from '../../shared/format/cardTheme'

type MiniBarProps = {
  label: string
  value: number | null
}

function MiniBar({ label, value }: MiniBarProps) {
  const pct = value == null ? 0 : Math.max(0, Math.min(100, value))
  return (
    <div className="tc-minibar">
      <span className="tc-minibar-label">{label}</span>
      <div className="tc-minibar-track" aria-hidden="true">
        <div className="tc-minibar-fill" style={{ width: `${pct}%` }} />
      </div>
      <span className="tc-minibar-val">{value ?? '—'}</span>
    </div>
  )
}

type TrumpCardProps = {
  card: Card
  side: 'you' | 'opponent'
  highlight?: 'win' | 'loss' | 'tie' | null
  compact?: boolean
}

export function TrumpCard({ card, side, highlight = null, compact = false }: TrumpCardProps) {
  const rarity = getRarityTheme(card.rarity)
  const country = getCountryAccent(card.country)
  const initials = getInitials(card.name)
  const jersey = getJerseyNumber(card.legendId, card.name)
  const overall = card.overallRating ?? '—'
  const isLegend = rarity.key === 'LEGEND'

  return (
    <article
      className={`tc-card tc-side-${side} tc-rarity-${rarity.key.toLowerCase()} ${highlight ? `tc-result-${highlight}` : ''} ${compact ? 'tc-compact' : ''}`}
      style={{
        ['--tc-foil' as string]: rarity.border,
        ['--tc-glow' as string]: rarity.glow,
        ['--tc-surface' as string]: rarity.surface,
        ['--tc-badge-bg' as string]: rarity.badgeBg,
        ['--tc-badge-text' as string]: rarity.badgeText,
        ['--tc-accent-1' as string]: country.primary,
        ['--tc-accent-2' as string]: country.secondary,
      }}
      aria-label={`${card.name}, ${card.country}, ${formatRoleLabel(card.role)}, ${rarity.label} rarity, overall rating ${overall}`}
    >
      <div className="tc-frame">
        <div className="tc-inner">
          {isLegend && <div className="tc-legend-shine" aria-hidden="true" />}
          <div className="tc-country-stripe" aria-hidden="true" />

          <header className="tc-head">
            <div className="tc-ovr-block">
              <strong className="tc-ovr">{overall}</strong>
              <span className="tc-ovr-label">RATING</span>
            </div>
            <div className="tc-badges">
              <span className="tc-era-badge">{formatEraBadge(card.era)}</span>
              <span className="tc-rarity-badge">{rarity.label}</span>
            </div>
          </header>

          <div className="tc-crest-wrap">
            <div className="tc-jersey-pattern" aria-hidden="true">{jersey}</div>
            <div className="tc-crest" aria-hidden="true">
              <span>{initials}</span>
            </div>
            <span className="tc-country-code">{country.code}</span>
          </div>

          <div className="tc-identity">
            <h3 className="tc-name">{card.name}</h3>
            <p className="tc-meta">
              <span>{card.country}</span>
              <span className="tc-dot" aria-hidden="true">·</span>
              <span>{formatRoleLabel(card.role)}</span>
            </p>
          </div>

          {!compact && (
            <div className="tc-ratings" aria-label="Player ratings">
              <MiniBar label="BAT" value={card.battingRating} />
              <MiniBar label="BWL" value={card.bowlingRating} />
              <MiniBar label="FLD" value={card.fieldingRating} />
              <MiniBar label="EXP" value={card.experienceRating} />
            </div>
          )}
        </div>
      </div>
    </article>
  )
}

type CardBackProps = {
  deckCount: number
  tiePotCount: number
  thinking?: boolean
  difficulty?: string
}

export function TrumpCardBack({ deckCount, tiePotCount, thinking = false, difficulty }: CardBackProps) {
  return (
    <div
      className={`tc-card tc-card-back ${thinking ? 'tc-thinking' : ''}`}
      aria-label={`Opponent hidden card, ${deckCount} cards remaining${tiePotCount > 0 ? `, tie pot ${tiePotCount}` : ''}`}
    >
      <div className="tc-back-frame">
        <div className="tc-back-inner">
          <div className="tc-back-pattern" aria-hidden="true" />
          <div className="tc-emblem" aria-hidden="true">
            <svg viewBox="0 0 64 64" width="44" height="44" fill="none">
              <path d="M32 4L56 16V34C56 47.5 45.4 56.5 32 60C18.6 56.5 8 47.5 8 34V16L32 4Z" stroke="currentColor" strokeWidth="2.5" />
              <path d="M22 42L40 18" stroke="currentColor" strokeWidth="3.5" strokeLinecap="round" />
              <circle cx="42" cy="40" r="6" fill="currentColor" />
            </svg>
          </div>
          <span className="tc-back-title">LEGENDS</span>
          <span className="tc-back-sub">2026 ODI</span>

          <div className="tc-back-stats">
            <span className="tc-deck-pill">{deckCount} left</span>
            {tiePotCount > 0 && <span className="tc-pot-pill">Pot {tiePotCount}</span>}
          </div>

          {thinking && (
            <div className="tc-thinking-badge" role="status">
              <span className="tc-pulse-dot" aria-hidden="true" />
              {difficulty ? `${difficulty} thinking…` : 'Thinking…'}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
