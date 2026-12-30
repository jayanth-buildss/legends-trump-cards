import { useCallback, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { apiFetch } from '../shared/api/client'
import { EmptyState, ErrorState, Loading } from '../shared/components/Status'
import {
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

  const [selected, setSelected] = useState<LegendDetail | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState('')

  const load = useCallback(async (silent = false) => {
    if (!silent) setError('')
    try {
      const params = new URLSearchParams({ size: '120', sort: 'name' })
      if (search.trim()) params.set('search', search.trim())
      if (role) params.set('role', role)
      if (rarity) params.set('rarity', rarity)
      const page = await apiFetch<{ content: Legend[] }>(`/api/legends?${params}`)
      setItems(page.content)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load collection')
    }
  }, [rarity, role, search])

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
                <p className="eyebrow">{selected ? selected.rarity : 'Legend'}</p>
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
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '10px 14px', borderRadius: 12, background: 'var(--surface-muted)', border: '1px solid var(--border)' }}>
                  <span style={{ fontSize: 12, fontWeight: 800, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.06em' }}>Rating</span>
                  <strong style={{ fontSize: 24, fontWeight: 900, color: 'var(--navy-950)', fontVariantNumeric: 'tabular-nums' }}>
                    {selected.stats.overallRating ?? '—'}
                  </strong>
                </div>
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
              </>
            )}
          </div>
        </div>
      )}
    </main>
  )
}
