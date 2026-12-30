import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import type { Card, GameState, Round } from '../../shared/api/types'
import { ODI_STATS, type StatKey } from '../../shared/format/stats'
import {
  fetchMatchState,
  leaveRoomApi,
  requestRoomRematch,
  sendRoomHeartbeat,
  submitComputerTurn,
  submitRoundPick,
} from '../api/matchApi'
import { normalizeRoundForViewer, selectMatchView, type MatchPhase } from '../matchState'

export type { MatchPhase }

export function useMatchController(gameId: string | undefined, roomCode: string) {
  const navigate = useNavigate()
  const roomMode = roomCode !== ''

  const [game, setGame] = useState<GameState | null>(null)
  const [yourName, setYourName] = useState('You')
  const [opponentName, setOpponentName] = useState('Opponent')
  const [opponentStatus, setOpponentStatus] = useState<'CONNECTED' | 'DISCONNECTED' | 'LEFT'>('CONNECTED')
  const [roomClosed, setRoomClosed] = useState(false)
  const [closedReason, setClosedReason] = useState<string | null>(null)
  const [youAreCaller, setYouAreCaller] = useState(false)
  const [youWonMatch, setYouWonMatch] = useState<boolean | null>(null)

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [pickingStat, setPickingStat] = useState<StatKey | null>(null)
  const [phase, setPhase] = useState<MatchPhase>('playing')
  const [revealedRound, setRevealedRound] = useState<Round | null>(null)
  const [history, setHistory] = useState<Round[]>([])
  const [streak, setStreak] = useState(0)
  const [rematchBusy, setRematchBusy] = useState(false)
  const [leavingBusy, setLeavingBusy] = useState(false)

  const inFlightRef = useRef(false)
  const viewerIsGuestRef = useRef(false)
  const phaseRef = useRef<MatchPhase>('playing')
  const timersRef = useRef<number[]>([])

  useEffect(() => {
    phaseRef.current = phase
  }, [phase])

  const clearTimers = useCallback(() => {
    for (const id of timersRef.current) window.clearTimeout(id)
    timersRef.current = []
  }, [])

  useEffect(() => () => clearTimers(), [clearTimers])

  const appendHistory = useCallback((round: Round | null) => {
    if (!round) return
    setHistory(prev => {
      if (prev.some(item => item.roundNumber === round.roundNumber)) return prev
      return [...prev, round]
    })
  }, [])

  const load = useCallback(async (silent = false) => {
    if (!gameId) return
    if (!silent) setError('')
    try {
      const normalized = await fetchMatchState(gameId, roomCode)
      viewerIsGuestRef.current = normalized.viewerIsGuest
      setGame(normalized.game)
      setYourName(normalized.yourName)
      setOpponentName(normalized.opponentName)
      setOpponentStatus(normalized.opponentStatus)
      setRoomClosed(normalized.roomClosed)
      setClosedReason(normalized.closedReason)
      setYouAreCaller(normalized.youAreCaller)
      setYouWonMatch(normalized.youWonMatch)

      if (normalized.game.lastRound) {
        appendHistory(normalized.game.lastRound)
      }
      // On fresh load or reload, never leave a previous round bleeding into the active card.
      if (phaseRef.current === 'playing') {
        setRevealedRound(null)
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load the match')
    }
  }, [appendHistory, gameId, roomCode])

  useEffect(() => {
    let active = true
    void load(true).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [load])

  // Poll & heartbeat friend rooms when active and not mid-pick
  useEffect(() => {
    if (!roomMode || !game || game.status === 'COMPLETED' || roomClosed) return
    const poll = window.setInterval(() => {
      if (!inFlightRef.current && phaseRef.current === 'playing') {
        void load(true)
      }
    }, 2500)
    const heartbeat = window.setInterval(() => {
      void sendRoomHeartbeat(roomCode).catch(() => {})
    }, 12000)
    return () => {
      window.clearInterval(poll)
      window.clearInterval(heartbeat)
    }
  }, [game, load, roomClosed, roomCode, roomMode])

  // Browser close/refresh warning while in active friend room match
  useEffect(() => {
    if (!roomMode || !game || game.status === 'COMPLETED' || roomClosed) return
    const onBeforeUnload = (event: BeforeUnloadEvent) => {
      event.preventDefault()
      event.returnValue = ''
    }
    window.addEventListener('beforeunload', onBeforeUnload)
    return () => window.removeEventListener('beforeunload', onBeforeUnload)
  }, [game, roomClosed, roomMode])

  const leaveMatchRoom = useCallback(async () => {
    if (!roomMode) {
      navigate('/')
      return
    }
    setLeavingBusy(true)
    try {
      await leaveRoomApi(roomCode)
    } catch {
      // Room may already be closed.
    } finally {
      sessionStorage.removeItem(`room-token:${roomCode}`)
      setLeavingBusy(false)
      navigate('/')
    }
  }, [navigate, roomCode, roomMode])

  const applyResolvedRound = useCallback((result: { game: GameState; round: Round }, viewerIsGuest: boolean) => {
    const normalizedRound = normalizeRoundForViewer(result.round, viewerIsGuest)
    const revealDelay = window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 40 : 280

    const t1 = window.setTimeout(() => {
      setGame(result.game)
      setRevealedRound(normalizedRound)
      appendHistory(normalizedRound)
      if (result.game.callerIsViewer !== undefined) {
        setYouAreCaller(result.game.callerIsViewer && result.game.status === 'PLAYING')
      }
      if (result.game.status === 'COMPLETED') {
        const won = result.game.winnerIsViewer
          ?? (result.game.humanCardCount > result.game.opponentCardCount
            ? true
            : result.game.humanCardCount < result.game.opponentCardCount ? false : null)
        setYouWonMatch(won)
      }
      setStreak(prev => {
        if (!normalizedRound || normalizedRound.tie) return prev
        return normalizedRound.winnerIsHuman === true ? prev + 1 : 0
      })
      setPhase('revealed')
      setPickingStat(null)
      inFlightRef.current = false
    }, revealDelay)

    timersRef.current.push(t1)
  }, [appendHistory])

  const pick = useCallback(async (statKey: StatKey) => {
    if (!game || !game.humanTopCard || inFlightRef.current || game.status === 'COMPLETED') return
    if (phaseRef.current !== 'playing' || !youAreCaller) return

    inFlightRef.current = true
    setPickingStat(statKey)
    setError('')
    setRevealedRound(null)
    setPhase('colliding')
    clearTimers()

    try {
      const roundNumber = (game.lastRound?.roundNumber ?? 0) + 1
      const idempotencyKey = `${game.gameId}-r${roundNumber}`
      const result = await submitRoundPick({
        gameId: game.gameId,
        roomCode,
        roundNumber,
        statKey,
        idempotencyKey,
      })
      applyResolvedRound(result, viewerIsGuestRef.current)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not submit your stat pick')
      setPhase('playing')
      setPickingStat(null)
      inFlightRef.current = false
      void load(true)
    }
  }, [applyResolvedRound, clearTimers, game, load, roomCode, youAreCaller])

  const triggerComputerTurn = useCallback(async () => {
    if (!game || roomMode || inFlightRef.current || game.status === 'COMPLETED') return
    if (phaseRef.current !== 'playing' || youAreCaller) return

    inFlightRef.current = true
    setError('')
    setRevealedRound(null)
    setPhase('colliding')
    clearTimers()

    try {
      const roundNumber = (game.lastRound?.roundNumber ?? 0) + 1
      const idempotencyKey = `${game.gameId}-r${roundNumber}-cpu`
      const result = await submitComputerTurn({
        gameId: game.gameId,
        roundNumber,
        idempotencyKey,
      })
      applyResolvedRound(result, false)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not resolve computer turn')
      setPhase('playing')
      inFlightRef.current = false
      void load(true)
    }
  }, [applyResolvedRound, clearTimers, game, load, roomMode, youAreCaller])

  const nextRound = useCallback(() => {
    clearTimers()
    setRevealedRound(null)
    setPickingStat(null)
    setPhase('playing')
    if (roomMode) {
      void load(true)
    }
  }, [clearTimers, load, roomMode])

  // Auto-call computer turn after a short suspense delay in solo mode; manual button remains as fallback.
  useEffect(() => {
    if (roomMode || !game || game.status !== 'PLAYING' || youAreCaller || phase !== 'playing' || error !== '') return
    const delay = window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 150 : 900
    const id = window.setTimeout(() => {
      if (!inFlightRef.current && phaseRef.current === 'playing') {
        void triggerComputerTurn()
      }
    }, delay)
    return () => window.clearTimeout(id)
  }, [error, game, phase, roomMode, triggerComputerTurn, youAreCaller])

  // Keyboard shortcuts: 1–9, 0 to call stat; Enter/Space to advance reveal
  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if (event.metaKey || event.ctrlKey || event.altKey) return
      const target = event.target as HTMLElement | null
      if (target && ['INPUT', 'SELECT', 'TEXTAREA'].includes(target.tagName)) return

      if (phaseRef.current === 'revealed' && (event.key === 'Enter' || event.key === ' ')) {
        event.preventDefault()
        nextRound()
        return
      }
      if (!game || game.status === 'COMPLETED' || !youAreCaller || phaseRef.current !== 'playing' || inFlightRef.current) return
      if (!/^[0-9]$/.test(event.key)) return
      const idx = event.key === '0' ? 9 : Number(event.key) - 1
      const stat = ODI_STATS[idx]
      if (stat) {
        event.preventDefault()
        void pick(stat.key)
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [game, nextRound, pick, youAreCaller])

  const rematch = useCallback(async () => {
    if (roomMode) {
      setRematchBusy(true)
      try {
        const nextGameId = await requestRoomRematch(roomCode)
        if (nextGameId) {
          navigate(`/game/${nextGameId}?room=${roomCode}`)
        }
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not start rematch')
      } finally {
        setRematchBusy(false)
      }
    } else {
      navigate('/game/setup')
    }
  }, [navigate, roomCode, roomMode])

  const view = useMemo(() => {
    if (!game) return null
    return selectMatchView(game, phase, revealedRound)
  }, [game, phase, revealedRound])

  const bestCard = useMemo<Card | null>(() => {
    const cards: Card[] = []
    if (game?.humanTopCard) cards.push(game.humanTopCard)
    for (const r of history) cards.push(r.humanCard)
    if (cards.length === 0) return null
    return cards.reduce((best, curr) => ((curr.overallRating ?? 0) > (best.overallRating ?? 0) ? curr : best))
  }, [game, history])

  const biggestWin = useMemo<Round | null>(() => {
    const wins = history.filter(r => !r.tie && r.winnerIsHuman === true)
    if (wins.length === 0) return null
    return wins.reduce((best, curr) => (curr.cardsTransferred > best.cardsTransferred ? curr : best))
  }, [history])

  return {
    game,
    view,
    roomMode,
    yourName,
    opponentName,
    opponentStatus,
    roomClosed,
    closedReason,
    youAreCaller,
    youWonMatch,
    loading,
    error,
    pickingStat,
    phase,
    history,
    streak,
    rematchBusy,
    leavingBusy,
    bestCard,
    biggestWin,
    load,
    pick,
    triggerComputerTurn,
    nextRound,
    rematch,
    leaveMatchRoom,
  }
}
