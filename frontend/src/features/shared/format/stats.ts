import type { Card } from '../api/types'

export type StatKey =
  | 'matches'
  | 'runs'
  | 'battingAverage'
  | 'strikeRate'
  | 'hundreds'
  | 'highestScore'
  | 'wickets'
  | 'bowlingAverage'
  | 'economy'
  | 'catches'

export type StatMeta = {
  key: StatKey
  backendKey: string
  label: string
  shortLabel: string
  group: 'batting' | 'bowling' | 'fielding' | 'career'
  format: 'integer' | 'decimal2' | 'highestScore'
  lowerIsBetter: boolean
  /** Benchmark range used for client-only predicted strength meter (never sees opponent). */
  minBenchmark: number
  maxBenchmark: number
}

export const ODI_STATS: readonly StatMeta[] = [
  { key: 'matches', backendKey: 'MATCHES', label: 'Matches', shortLabel: 'MAT', group: 'career', format: 'integer', lowerIsBetter: false, minBenchmark: 25, maxBenchmark: 350 },
  { key: 'runs', backendKey: 'RUNS', label: 'Runs', shortLabel: 'RUNS', group: 'batting', format: 'integer', lowerIsBetter: false, minBenchmark: 200, maxBenchmark: 15000 },
  { key: 'battingAverage', backendKey: 'BATTING_AVERAGE', label: 'Batting Avg', shortLabel: 'AVG', group: 'batting', format: 'decimal2', lowerIsBetter: false, minBenchmark: 10, maxBenchmark: 56 },
  { key: 'strikeRate', backendKey: 'STRIKE_RATE', label: 'Strike Rate', shortLabel: 'SR', group: 'batting', format: 'decimal2', lowerIsBetter: false, minBenchmark: 60, maxBenchmark: 112 },
  { key: 'hundreds', backendKey: 'HUNDREDS', label: 'Hundreds', shortLabel: '100s', group: 'batting', format: 'integer', lowerIsBetter: false, minBenchmark: 0, maxBenchmark: 35 },
  { key: 'highestScore', backendKey: 'HIGHEST_SCORE', label: 'Highest Score', shortLabel: 'HS', group: 'batting', format: 'highestScore', lowerIsBetter: false, minBenchmark: 20, maxBenchmark: 220 },
  { key: 'wickets', backendKey: 'WICKETS', label: 'Wickets', shortLabel: 'WKT', group: 'bowling', format: 'integer', lowerIsBetter: false, minBenchmark: 0, maxBenchmark: 320 },
  { key: 'bowlingAverage', backendKey: 'BOWLING_AVERAGE', label: 'Bowling Avg', shortLabel: 'BWL AVG', group: 'bowling', format: 'decimal2', lowerIsBetter: true, minBenchmark: 20, maxBenchmark: 50 },
  { key: 'economy', backendKey: 'ECONOMY', label: 'Economy', shortLabel: 'ECON', group: 'bowling', format: 'decimal2', lowerIsBetter: true, minBenchmark: 4.0, maxBenchmark: 6.8 },
  { key: 'catches', backendKey: 'CATCHES', label: 'Catches', shortLabel: 'CT', group: 'fielding', format: 'integer', lowerIsBetter: false, minBenchmark: 5, maxBenchmark: 220 },
] as const

const BY_ANY_KEY = new Map<string, StatMeta>()
for (const meta of ODI_STATS) {
  BY_ANY_KEY.set(meta.key.toLowerCase(), meta)
  BY_ANY_KEY.set(meta.backendKey.toLowerCase(), meta)
  BY_ANY_KEY.set(meta.key.replace(/[A-Z]/g, ch => `_${ch}`).toLowerCase(), meta)
}

export function getStatMeta(key: string): StatMeta {
  return BY_ANY_KEY.get(key.toLowerCase()) ?? {
    key: 'runs',
    backendKey: key.toUpperCase(),
    label: key.replace(/_/g, ' ').replace(/\b\w/g, ch => ch.toUpperCase()),
    shortLabel: key.slice(0, 6).toUpperCase(),
    group: 'career',
    format: 'integer',
    lowerIsBetter: false,
    minBenchmark: 0,
    maxBenchmark: 100,
  }
}

export function formatStatValue(
  statKey: string,
  value: number | null | undefined,
  options?: { notOut?: boolean },
): string {
  const meta = getStatMeta(statKey)
  if (value == null || Number.isNaN(Number(value))) {
    if (meta.key === 'bowlingAverage' || meta.key === 'economy') {
      return 'N/Q'
    }
    return '—'
  }
  const num = Number(value)
  if (meta.format === 'decimal2') {
    return num.toFixed(2)
  }
  const formatted = Math.round(num).toLocaleString('en-US')
  if (meta.format === 'highestScore' && options?.notOut) {
    return `${formatted}*`
  }
  return formatted
}

export function isUnqualifiedStat(statKey: string, value: number | null | undefined): boolean {
  const meta = getStatMeta(statKey)
  return (meta.key === 'bowlingAverage' || meta.key === 'economy') && (value == null || Number.isNaN(Number(value)))
}

export function getCardStatValue(card: Card, key: StatKey): number | null {
  const val = card[key]
  return val == null ? null : Number(val)
}

/**
 * Predicts relative strength of YOUR card's stat (0–100) using only fixed ODI benchmarks.
 * Never reads or leaks the opponent's hidden card.
 */
export function predictStatStrength(key: StatKey, value: number | null): number {
  if (value == null || Number.isNaN(value)) return 0
  const meta = getStatMeta(key)
  const span = meta.maxBenchmark - meta.minBenchmark
  if (span <= 0) return 50
  const raw = meta.lowerIsBetter
    ? (meta.maxBenchmark - value) / span
    : (value - meta.minBenchmark) / span
  return Math.max(4, Math.min(100, Math.round(raw * 100)))
}

export function strengthLabel(score: number): { text: string; tone: 'elite' | 'strong' | 'fair' | 'risky' } {
  if (score >= 78) return { text: 'Elite call', tone: 'elite' }
  if (score >= 55) return { text: 'Strong edge', tone: 'strong' }
  if (score >= 32) return { text: 'Coin flip', tone: 'fair' }
  return { text: 'Risky call', tone: 'risky' }
}

export function formatBannerText(
  pickedStat: string,
  humanValue: number | null,
  opponentValue: number | null,
  winnerIsHuman: boolean | null,
  tie: boolean,
  options?: { humanNotOut?: boolean; opponentNotOut?: boolean },
): string {
  const meta = getStatMeta(pickedStat)
  const youVal = formatStatValue(pickedStat, humanValue, { notOut: options?.humanNotOut })
  const oppVal = formatStatValue(pickedStat, opponentValue, { notOut: options?.opponentNotOut })
  const statName = meta.label.toLowerCase()
  if (tie) {
    return `Tie! ${meta.label} ${youVal} vs ${oppVal} — Pot grows`
  }
  if (winnerIsHuman === true) {
    return `You win ${statName} ${youVal} vs ${oppVal}`
  }
  return `Opponent wins ${statName} ${oppVal} vs ${youVal}`
}
