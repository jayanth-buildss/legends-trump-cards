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

  async function copyCode() {
    try {
      await navigator.clipboard.writeText(code)
      setNotice('Room code copied')
    } catch {
      setNotice('Could not copy room code')
    }
  }

  async function copyInvite() {
    const url = `${window.location.origin}/room/join/${code}`
    try {
      if (navigator.share) await navigator.share({ title: 'Legends room', url })
      else await navigator.clipboard.writeText(url)
      setNotice('Invite link copied')
    } catch {
      setNotice('Could not copy invite link')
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

  if (loading) return <main className="page-container narrow"><Loading label="Loading room…" /></main>
  if (error) return <main className="page-container narrow"><ErrorState message={error} onRetry={() => void load()} /></main>
  if (!room) return <main className="page-container narrow"><p>Room not found.</p></main>

  const host = room.players.find(player => player.role === 'HOST')
  const guest = room.players.find(player => player.role === 'GUEST')
  const isHost = room.viewerRole === 'HOST' || host?.currentPlayer === true || host?.isCaller === true
  const canStart = isHost && Boolean(guest) && (room.status === 'READY' || room.status === 'WAITING')

  return (
    <main className="page-container">
      <div className="arena-title-row" style={{ marginBottom: 18 }}>
        <div>
          <nav className="breadcrumb" aria-label="Breadcrumb">
            <button type="button" onClick={() => navigate('/')}>Home</button>
            <span aria-hidden="true">›</span>
            <strong>Friend Room Lobby</strong>
          </nav>
          <h1 className="arena-heading">Friend Room Lobby</h1>
        </div>
        <span className="live-match-pill">{guest ? 'Ready to Start' : 'Waiting for Guest'}</span>
      </div>

      <section className="lobby-layout">
        <div className="surface-card lobby-card">
          <div className="room-code-box">
            <span>Room Code</span>
            <strong>{room.roomCode}</strong>
          </div>
          <button type="button" className="btn btn-outline btn-block" onClick={() => void copyCode()}>
            Copy Code
          </button>
          <button type="button" className="btn btn-navy btn-block" onClick={() => void copyInvite()}>
            Share Invite Link
          </button>
          {notice && <p className="invite-notice" role="status">{notice}</p>}
          <button type="button" className="btn btn-ghost btn-block" onClick={() => navigate('/')}>
            Leave Room
          </button>
        </div>

        <div className="lobby-steps" style={{ display: 'grid', gap: 16 }}>
          <div className="surface-card lobby-card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <strong style={{ fontSize: 16 }}>Players</strong>
              <span style={{ fontSize: 12, color: 'var(--text-soft)', fontWeight: 700 }}>
                {guest ? '2 / 2 joined' : '1 / 2 joined'}
              </span>
            </div>

            <div className="players-grid">
              <div className={`player-slot-card ${host ? 'is-filled' : ''}`}>
                <span className="slot-avatar">{host?.displayName?.slice(0, 2).toUpperCase() ?? 'H'}</span>
                <span className="slot-role">Host</span>
                <strong>{host?.displayName ?? 'Waiting…'}</strong>
                <span className="slot-status">{host?.connectionStatus === 'DISCONNECTED' ? 'Disconnected' : 'Connected'}</span>
              </div>

              <div className="lobby-vs" aria-hidden="true">VS</div>

              <div className={`player-slot-card ${guest ? 'is-filled' : ''}`}>
                <span className={`slot-avatar ${guest ? '' : 'is-empty'}`}>
                  {guest?.displayName?.slice(0, 2).toUpperCase() ?? '?'}
                </span>
                <span className="slot-role">Guest</span>
                <strong>{guest?.displayName ?? 'Waiting…'}</strong>
                <span className="slot-status">
                  {guest ? (guest.connectionStatus === 'DISCONNECTED' ? 'Disconnected' : 'Connected') : 'Not joined yet'}
                </span>
              </div>
            </div>
          </div>

          <div className="surface-card lobby-card">
            <strong style={{ fontSize: 16 }}>Match Settings</strong>
            <dl className="summary-list">
              <div className="summary-row"><dt>Cards each</dt><dd>{room.cardsEach}</dd></div>
              <div className="summary-row"><dt>Status</dt><dd>{room.status}</dd></div>
            </dl>

            {isHost ? (
              <button type="button" className="btn btn-teal btn-block" disabled={starting || !canStart} onClick={() => void start()}>
                {starting ? 'Starting…' : guest ? 'Start Match →' : 'Waiting for guest to join…'}
              </button>
            ) : (
              <p style={{ margin: 0, textAlign: 'center', fontSize: 13, color: 'var(--text-muted)', fontWeight: 600 }}>
                Waiting for the host to start the match…
              </p>
            )}
          </div>
        </div>
      </section>
    </main>
  )
}
