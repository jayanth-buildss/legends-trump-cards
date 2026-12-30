import { useCallback, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { apiFetch } from '../shared/api/client'
import { EmptyState, ErrorState, Loading } from '../shared/components/Status'
import {
  formatEraBadge,
  formatRoleLabel,
  getCountryAccent,
  getInitials,
  getJerseyNumber,
} from '../shared/format/cardTheme'
import { formatStatValue, ODI_STATS } from '../shared/format/stats'

type Legend = {
  id: number
  name: string
  country: string
  role: string
  era: string
  rarity: string
  imageUrl: string | null
  statsAsOf?: string | null
}

type LegendDetail = Legend & {
  sourceUrl: string | null
  verified: boolean
  stats: {
    matches: number | null
    runs: number | null
    battingAverage: number | null
    strikeRate: number | null
    hundreds: number | null
    highestScore: number | null
    highestScoreNotOut?: boolean | null
    wickets: number | null
    bowlingAverage: number | null
    economy: number | null
    catches: number | null
    battingRating: number | null
    bowlingRating: number | null
    fieldingRating: number | null
    experienceRating: number | null
    overallRating: number | null
  } | null
}

export default function CollectionPage() {
  const navigate = useNavigate()
  const [items, setItems] = useState<Legend[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [role, setRole] = useState('')
  const [rarity, setRarity] = useState('')
  const [era, setEra] = useState('')

  const [selected, setSelected] = useState<LegendDetail | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState('')

  const load = useCallback(async (silent = false) => {
    if (!silent) setError('')
    try {
      const params = new URLSearchParams({ size: '100', sort: 'name' })
      if (search.trim()) params.set('search', search.trim())
      if (role) params.set('role', role)
      if (rarity) params.set('rarity', rarity)
      if (era) params.set('era', era)
      const page = await apiFetch<{ content: Legend[] }>(`/api/legends?${params}`)
      setItems(page.content)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load collection')
    }
  }, [era, rarity, role, search])

  useEffect(() => {
    let active = true
    void load(true).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [load])

  const roles = useMemo(() => [...new Set(items.map(item => item.role).filter(Boolean))].sort(), [items])

  function resetFilters() {
    setSearch('')
    setRole('')
    setRarity('')
    setEra('')
  }

  async function openDetail(id: number) {
    setDetailLoading(true)
    setDetailError('')
    setSelected(null)
    try {
      const detail = await apiFetch<LegendDetail>(`/api/legends/${id}`)
      setSelected(detail)
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not load player details')
    } finally {
      setDetailLoading(false)
    }
  }

  return (
    <main className="page-container">
      <nav className="breadcrumb" aria-label="Breadcrumb">
        <button type="button" onClick={() => navigate('/')}>Home</button>
        <span aria-hidden="true">›</span>
        <strong>Collection</strong>
      </nav>

      <header className="page-heading">
        <p className="eyebrow">ODI Legend Catalog</p>
        <h1>Collection</h1>
        <p>Browse and filter players available in the catalog. Click any card to view full career stats.</p>
      </header>

      <form className="surface-card collection-filter-bar" onSubmit={event => { event.preventDefault(); void load() }}>
        <label className="sr-only" htmlFor="legend-search">Search legends</label>
        <input
          id="legend-search"
          className="field-input"
          type="search"
          value={search}
          onChange={e => setSearch(e.target.value)}
          placeholder="Search legend name…"
        />
        <select className="field-select" aria-label="Filter by role" value={role} onChange={e => setRole(e.target.value)}>
          <option value="">All Roles</option>
          {roles.map(value => <option key={value} value={value}>{formatRoleLabel(value)}</option>)}
        </select>
        <select className="field-select" aria-label="Filter by rarity" value={rarity} onChange={e => setRarity(e.target.value)}>
          <option value="">All Rarity</option>
          <option value="CLASSIC">Classic</option>
          <option value="RARE">Rare</option>
          <option value="EPIC">Epic</option>
          <option value="LEGEND">Legend</option>
        </select>
        <select className="field-select" aria-label="Filter by era" value={era} onChange={e => setEra(e.target.value)}>
          <option value="">All Eras</option>
          <option value="2000S">2000s</option>
          <option value="2010S">2010s</option>
          <option value="2020S">2020s</option>
          <option value="CULT_HERO">Cult Hero</option>
          <option value="RISING_STAR">Rising Star</option>
        </select>
        <button type="submit" className="text-button">Apply</button>
        <button type="button" className="btn btn-ghost" style={{ minHeight: 40, padding: '0 10px', fontSize: 12 }} onClick={resetFilters}>
          Reset
        </button>
      </form>

      {!loading && !error && (
        <p style={{ margin: '0 0 12px', fontSize: 12, fontWeight: 700, color: 'var(--text-muted)' }}>
          Showing {items.length} {items.length === 1 ? 'legend' : 'legends'}
        </p>
      )}

      {loading && <Loading label="Loading legends…" />}
      {error && <ErrorState message={error} onRetry={() => void load()} />}
      {!loading && !error && items.length === 0 && <EmptyState message="No legends match these filters." />}

      {!loading && !error && items.length > 0 && (
        <section className="collection-grid" aria-label="Legend cards">
          {items.map(item => {
            const country = getCountryAccent(item.country)
            const initials = getInitials(item.name)
            const jersey = getJerseyNumber(item.id, item.name)
            return (
              <button
                type="button"
                className={`col-card rarity-${item.rarity.toLowerCase()}`}
                key={item.id}
                onClick={() => void openDetail(item.id)}
              >
                <div className="col-card-inner">
                  <div className="col-card-top">
                    <span className="col-rarity-pill">{item.rarity}</span>
                    <span className="col-era-pill">{formatEraBadge(item.era)}</span>
                  </div>

                  <div className="col-crest-row">
                    <span className="col-jersey-bg" aria-hidden="true">{jersey}</span>
                    <span
                      className="col-crest"
                      style={{ background: `linear-gradient(145deg, ${country.primary}, ${country.secondary})` }}
                      aria-hidden="true"
                    >
                      {initials}
                    </span>
                  </div>

                  <div className="col-card-info">
                    <strong>{item.name}</strong>
                    <small>{item.country} · {formatRoleLabel(item.role)}</small>
                  </div>

                  <div className="col-card-foot">
                    <span>{country.code}</span>
                    <span>View stats →</span>
                  </div>
                </div>
              </button>
            )
          })}
        </section>
      )}

      {(detailLoading || detailError || selected) && (
        <div
          className="modal-backdrop"
          role="dialog"
          aria-modal="true"
          aria-label={selected ? `${selected.name} stats` : 'Legend details'}
          onClick={() => { setSelected(null); setDetailError('') }}
        >
          <div className="modal-card" onClick={e => e.stopPropagation()}>
            <div className="modal-head">
              <div>
                <p className="eyebrow">{selected ? `${selected.rarity} · ${formatEraBadge(selected.era)}` : 'Legend'}</p>
                <h2 style={{ margin: 0, fontSize: 22, fontWeight: 900 }}>
                  {selected?.name ?? (detailLoading ? 'Loading…' : 'Unavailable')}
                </h2>
                {selected && (
                  <p style={{ margin: '2px 0 0', fontSize: 13, color: 'var(--text-muted)' }}>
                    {selected.country} · {formatRoleLabel(selected.role)}
                  </p>
                )}
              </div>
              <button
                type="button"
                className="modal-close"
                aria-label="Close"
                onClick={() => { setSelected(null); setDetailError('') }}
              >
                ×
              </button>
            </div>

            {detailLoading && <Loading label="Loading career stats…" />}
            {detailError && <p className="inline-error">{detailError}</p>}

            {selected?.stats && (
              <>
                <div className="detail-stat-grid">
                  {ODI_STATS.map(stat => {
                    const raw = selected.stats?.[stat.key]
                    return (
                      <div className="detail-stat-item" key={stat.key}>
                        <span>{stat.label}</span>
                        <strong>
                          {formatStatValue(stat.key, raw, {
                            notOut: stat.key === 'highestScore' && Boolean(selected.stats?.highestScoreNotOut),
                          })}
                        </strong>
                      </div>
                    )
                  })}
                </div>
                <div className="tc-ratings" aria-label="Rating breakdown" style={{ padding: '10px 12px', borderRadius: 12, background: 'var(--surface-muted)', border: '1px solid var(--border)' }}>
                  {[
                    { label: 'Batting', value: selected.stats.battingRating },
                    { label: 'Bowling', value: selected.stats.bowlingRating },
                    { label: 'Fielding', value: selected.stats.fieldingRating },
                    { label: 'Experience', value: selected.stats.experienceRating },
                    { label: 'Overall', value: selected.stats.overallRating },
                  ].map(row => (
                    <div key={row.label} style={{ display: 'grid', gridTemplateColumns: '74px 1fr 28px', alignItems: 'center', gap: 8, fontSize: 12, fontWeight: 700 }}>
                      <span style={{ color: 'var(--text-muted)' }}>{row.label}</span>
                      <div style={{ height: 7, borderRadius: 999, background: '#dbe6ef', overflow: 'hidden' }}>
                        <div style={{ width: `${Math.max(0, Math.min(100, row.value ?? 0))}%`, height: '100%', background: row.label === 'Overall' ? 'var(--navy-900)' : 'var(--teal-500)', borderRadius: 999 }} />
                      </div>
                      <strong style={{ textAlign: 'right', fontVariantNumeric: 'tabular-nums' }}>{row.value ?? '—'}</strong>
                    </div>
                  ))}
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </main>
  )
}
