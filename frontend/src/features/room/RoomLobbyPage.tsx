import { useCallback, useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { apiFetch } from '../shared/api/client'
import type { RoomLobby } from '../shared/api/types'
import { Loading, ErrorState } from '../shared/components/Status'

export default function RoomLobbyPage() {
  const { code = '' } = useParams()
  const navigate = useNavigate()
  const token = sessionStorage.getItem(`room-token:${code}`) ?? ''
  const [room, setRoom] = useState<RoomLobby | null>(null)
  const [loading, setLoading] = useState(true)
  const [starting, setStarting] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const load = useCallback(async (silent = false) => {
    if (!silent) setError('')
    try {
      const lobby = await apiFetch<RoomLobby>(`/api/rooms/${code}`, {
        headers: { 'X-Guest-Token': token },
      })
      setRoom(lobby)
      if (lobby.gameId && lobby.status === 'PLAYING') {
        navigate(`/game/${lobby.gameId}?room=${code}`)
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load the room')
    } finally {
      // Loading completion is handled by the effect.
    }
  }, [code, navigate, token])

  useEffect(() => {
    if (!token) {
      setError('Room token is missing. Join or create the room again.')
      setLoading(false)
      return
    }
    void load(true).finally(() => setLoading(false))
    const interval = window.setInterval(() => void load(), 3000)
    return () => window.clearInterval(interval)
  }, [load, token])

  async function copyInvite() {
    const url = `${window.location.origin}/room/join/${code}`
    try {
      if (navigator.share) await navigator.share({ title: 'Legends room', url })
      else await navigator.clipboard.writeText(url)
      setNotice('Room invite copied')
    } catch {
      setNotice('Could not share invite')
    }
  }

  async function start() {
    setStarting(true)
    setError('')
    try {
      const lobby = await apiFetch<RoomLobby>(`/api/rooms/${code}/start`, {
        method: 'POST',
        headers: { 'X-Guest-Token': token },
      })
      if (lobby.gameId) navigate(`/game/${lobby.gameId}?room=${code}`)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not start the match')
    } finally {
      setStarting(false)
    }
  }

  if (loading) return <main className="page-shell"><Loading label="Loading room…" /></main>
  if (error) return <main className="page-shell"><ErrorState message={error} onRetry={() => void load()} /></main>
  if (!room) return <main className="page-shell"><p>Room not found.</p></main>

  const host = room.players.find(player => player.role === 'HOST')
  const guest = room.players.find(player => player.role === 'GUEST')
  const isHost = host?.currentPlayer === true

  return (
    <main className="page-shell">
      <button type="button" className="back-button" onClick={() => navigate('/')}>← Home</button>
      <header className="page-header"><p className="eyebrow">Friend match</p><h1>Room lobby</h1></header>
      <section className="panel lobby-panel">
        <div className="room-code"><span>Room code</span><strong>{room.roomCode}</strong></div>
        <button type="button" className="secondary-action" onClick={() => void copyInvite()}>Share invite</button>
        <div className="player-slots">
          <div><span>Host</span><strong>{host?.displayName ?? 'Waiting…'}</strong><small>{host?.ready ? 'Ready' : 'Ready'}</small></div>
          <div><span>Guest</span><strong>{guest?.displayName ?? 'Waiting…'}</strong><small>{guest ? 'Ready' : 'Not joined'}</small></div>
        </div>
        <p className="match-meta">{room.cardsEach} cards each · {room.deckCode}</p>
        {notice && <p role="status">{notice}</p>}
        {isHost && (
          <button type="button" className="primary-action" disabled={starting || !guest} onClick={() => void start()}>
            {starting ? 'Starting…' : 'Start match'}
          </button>
        )}
      </section>
    </main>
  )
}
