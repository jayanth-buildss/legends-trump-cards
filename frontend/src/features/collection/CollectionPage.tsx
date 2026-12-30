import { useCallback, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { apiFetch } from '../shared/api/client'
import { EmptyState, ErrorState, Loading } from '../shared/components/Status'

type Legend = { id: number; name: string; country: string; role: string; era: string; rarity: string; imageUrl: string | null }

export default function CollectionPage() {
  const navigate = useNavigate()
  const [items, setItems] = useState<Legend[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [role, setRole] = useState('')
  const [rarity, setRarity] = useState('')
  const [era, setEra] = useState('')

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
    } finally {
      // Loading completion is handled by the effect or submitted filter action.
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

  return (
    <main className="page-shell">
      <button type="button" className="back-button" onClick={() => navigate(-1)}>← Back</button>
      <header className="page-header"><p className="eyebrow">The collection</p><h1>Legends</h1></header>
      <form className="collection-tools" onSubmit={event => { event.preventDefault(); void load() }}>
        <label className="search-label"><span className="sr-only">Search legends</span>
          <input type="search" value={search} onChange={e => setSearch(e.target.value)} placeholder="Search legends…" />
        </label>
        <select aria-label="Filter by role" value={role} onChange={e => { setRole(e.target.value); }}>
          <option value="">All roles</option>{roles.map(value => <option key={value} value={value}>{value}</option>)}
        </select>
        <select aria-label="Filter by rarity" value={rarity} onChange={e => setRarity(e.target.value)}>
          <option value="">All rarity</option><option>COMMON</option><option>RARE</option><option>EPIC</option><option>LEGENDARY</option>
        </select>
        <select aria-label="Filter by era" value={era} onChange={e => setEra(e.target.value)}>
          <option value="">All eras</option><option value="2000S">2000s</option><option value="2010S">2010s</option><option value="2020S">2020s</option><option value="CULT_HERO">Cult hero</option><option value="RISING_STAR">Rising star</option>
        </select>
        <button type="submit" className="text-button">Apply</button>
      </form>
      {loading && <Loading label="Loading legends…" />}
      {error && <ErrorState message={error} onRetry={() => void load()} />}
      {!loading && !error && items.length === 0 && <EmptyState message="No legends match these filters." />}
      {!loading && !error && items.length > 0 && (
        <section className="legend-grid" aria-label="Legend cards">
          {items.map(item => (
            <article className="legend-card" key={item.id}>
              {item.imageUrl ? <img src={item.imageUrl} alt="" /> : <div className="legend-placeholder" aria-hidden="true">{item.name.slice(0, 1)}</div>}
              <div><span className="rarity">{item.rarity}</span><strong>{item.name}</strong><small>{item.country} · {item.role}</small></div>
            </article>
          ))}
        </section>
      )}
    </main>
  )
}
