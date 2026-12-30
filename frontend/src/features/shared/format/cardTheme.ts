export type RarityKey = 'CLASSIC' | 'RARE' | 'EPIC' | 'LEGEND'

export type RarityTheme = {
  key: RarityKey
  label: string
  border: string
  glow: string
  badgeBg: string
  badgeText: string
  surface: string
}

const RARITY_THEMES: Record<RarityKey, RarityTheme> = {
  CLASSIC: {
    key: 'CLASSIC',
    label: 'Classic',
    border: 'linear-gradient(145deg, #94a3b8 0%, #475569 50%, #cbd5e1 100%)',
    glow: 'rgba(148, 163, 184, 0.25)',
    badgeBg: 'rgba(148, 163, 184, 0.2)',
    badgeText: '#e2e8f0',
    surface: 'linear-gradient(165deg, #172438 0%, #0e1726 100%)',
  },
  RARE: {
    key: 'RARE',
    label: 'Rare',
    border: 'linear-gradient(145deg, #60a5fa 0%, #1d4ed8 48%, #93c5fd 100%)',
    glow: 'rgba(59, 130, 246, 0.38)',
    badgeBg: 'rgba(59, 130, 246, 0.24)',
    badgeText: '#bfdbfe',
    surface: 'linear-gradient(165deg, #122a4d 0%, #0a192f 100%)',
  },
  EPIC: {
    key: 'EPIC',
    label: 'Epic',
    border: 'linear-gradient(145deg, #c084fc 0%, #7e22ce 50%, #e9d5ff 100%)',
    glow: 'rgba(168, 85, 247, 0.42)',
    badgeBg: 'rgba(168, 85, 247, 0.24)',
    badgeText: '#f3e8ff',
    surface: 'linear-gradient(165deg, #271547 0%, #110b24 100%)',
  },
  LEGEND: {
    key: 'LEGEND',
    label: 'Legend',
    border: 'linear-gradient(135deg, #fde047 0%, #f59e0b 32%, #fef08a 52%, #b45309 78%, #fde047 100%)',
    glow: 'rgba(245, 158, 11, 0.5)',
    badgeBg: 'rgba(245, 158, 11, 0.24)',
    badgeText: '#fef08a',
    surface: 'linear-gradient(165deg, #2b210d 0%, #14100a 100%)',
  },
}

export function getRarityTheme(rarity: string | null | undefined): RarityTheme {
  const normalized = (rarity ?? 'CLASSIC').toUpperCase() as RarityKey
  return RARITY_THEMES[normalized] ?? RARITY_THEMES.CLASSIC
}

const COUNTRY_ACCENTS: Record<string, { primary: string; secondary: string; code: string }> = {
  india: { primary: '#2563eb', secondary: '#f97316', code: 'IND' },
  australia: { primary: '#eab308', secondary: '#15803d', code: 'AUS' },
  england: { primary: '#dc2626', secondary: '#1e3a8a', code: 'ENG' },
  'new zealand': { primary: '#94a3b8', secondary: '#0f172a', code: 'NZ' },
  pakistan: { primary: '#16a34a', secondary: '#bbf7d0', code: 'PAK' },
  'south africa': { primary: '#15803d', secondary: '#facc15', code: 'SA' },
  'sri lanka': { primary: '#1d4ed8', secondary: '#facc15', code: 'SL' },
  'west indies': { primary: '#9f1239', secondary: '#fbbf24', code: 'WI' },
  bangladesh: { primary: '#047857', secondary: '#dc2626', code: 'BAN' },
  afghanistan: { primary: '#0284c7', secondary: '#ef4444', code: 'AFG' },
  zimbabwe: { primary: '#dc2626', secondary: '#eab308', code: 'ZIM' },
  ireland: { primary: '#22c55e', secondary: '#f97316', code: 'IRE' },
}

export function getCountryAccent(country: string): { primary: string; secondary: string; code: string } {
  const key = country.trim().toLowerCase()
  return COUNTRY_ACCENTS[key] ?? {
    primary: '#38bdf8',
    secondary: '#0f766e',
    code: country.trim().slice(0, 3).toUpperCase() || 'ODI',
  }
}

export function formatRoleLabel(role: string): string {
  switch (role.toUpperCase()) {
    case 'BATTER':
      return 'Batter'
    case 'BOWLER':
      return 'Bowler'
    case 'ALL_ROUNDER':
      return 'All-rounder'
    case 'WICKETKEEPER_BATTER':
      return 'WK · Batter'
    default:
      return role.replace(/_/g, ' ')
  }
}

export function formatEraBadge(era: string | null | undefined): string {
  switch ((era ?? '').toUpperCase()) {
    case '2000S':
      return '2000s'
    case '2010S':
      return '2010s'
    case '2020S':
      return '2020s'
    case 'CULT_HERO':
      return 'Cult Hero'
    case 'RISING_STAR':
      return 'Rising Star'
    default:
      return 'ODI'
  }
}

export function getInitials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return 'L'
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase()
}

export function getJerseyNumber(legendId: number, name: string): string {
  const seed = Math.abs(legendId * 17 + name.length * 13) % 99
  return String(seed === 0 ? 7 : seed).padStart(2, '0')
}
