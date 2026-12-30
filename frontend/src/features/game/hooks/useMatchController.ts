import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import type { Card, GameState, Round } from '../../shared/api/types'
import { ODI_STATS, type StatKey } from '../../shared/format/stats'
import { fetchMatchState, requestRoomRematch, submitRoundPick } from '../api/matchApi'

export type BattlePhase = 'idle' | 'colliding' | 'revealing' | 'settled'

export function useMatchController(gameId: string | undefined, roomCode: string) {
  const navigate = useNavigate()
  const roomMode = roomCode !== ''

  const [game, setGame] = useState<GameState | null>(null)
  const [yourName, setYourName] = useState('You')
  const [opponentName, setOpponentName] = useState('Opponent')
  const [opponentConnected, setOpponentConnected] = useState(true)
  const [youAreCaller, setYouAreCaller] = useState(true)
  const [youWonMatch, setYouWonMatch] = useState<boolean | null>(null)

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [pickingStat, setPickingStat] = useState<StatKey | null>(null)
  const [phase, setPhase] = useState<BattlePhase>('idle')
  const [displayRound, setDisplayRound] = useState<Round | null>(null)
  const [history, setHistory] = useState<Round[]>([])
  const [streak, setStreak] = useState(0)
  const [rematchBusy, setRematchBusy] = useState(false)
  const [shareNotice, setShareNotice] = useState('')

  const inFlightPickRef = useRef(false)
  const timersRef = useRef<number[]>([])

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
      setGame(normalized.game)
      setYourName(normalized.yourName)
      setOpponentName(normalized.opponentName)
      setOpponentConnected(normalized.opponentConnected)
      setYouAreCaller(normalized.youAreCaller)
      setYouWonMatch(normalized.youWonMatch)
      if (normalized.game.lastRound) {
        appendHistory(normalized.game.lastRound)
        setDisplayRound(prev => prev ?? normalized.game.lastRound)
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

  // Keep friend rooms in sync via short polling
  useEffect(() => {
    if (!roomMode || !game || game.status === 'COMPLETED') return
    const interval = window.setInterval(() => {
      if (!inFlightPickRef.current) {
        void load(true)
      }
    }, 2500)
    return () => window.clearInterval(interval)
  }, [game, load, roomMode])

  const pick = useCallback(async (statKey: StatKey) => {
    if (!game || !game.humanTopCard || inFlightPickRef.current || game.status === 'COMPLETED') return
    if (!youAreCaller) return

    inFlightPickRef.current = true
    setPickingStat(statKey)
    setError('')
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

      const revealDelay = window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 40 : 280
      const settleDelay = window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 80 : 1200

      const t1 = window.setTimeout(() => {
        setDisplayRound(result.round)
        appendHistory(result.round)
        setPhase('revealing')
        setStreak(prev => {
          if (result.round.tie) return prev
          return result.round.winnerIsHuman === true ? prev + 1 : 0
        })
      }, revealDelay)

      const t2 = window.setTimeout(() => {
        setGame(result.game)
        if (result.game.callerIsViewer !== undefined) {
          setYouAreCaller(result.game.callerIsViewer)
        }
        if (result.game.status === 'COMPLETED') {
          const won = result.game.winnerIsViewer
            ?? (result.game.humanCardCount > result.game.opponentCardCount
              ? true
              : result.game.humanCardCount < result.game.opponentCardCount ? false : null)
          setYouWonMatch(won)
        }
        setPhase('settled')
        setPickingStat(null)
        inFlightPickRef.current = false
        if (roomMode) {
          void load(true)
        }
      }, settleDelay)

      timersRef.current.push(t1, t2)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not submit your stat pick')
      setPhase('idle')
      setPickingStat(null)
      inFlightPickRef.current = false
    }
  }, [appendHistory, clearTimers, game, load, roomCode, roomMode, youAreCaller])

  // Keyboard shortcuts 1–9, 0 for calling stats
  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if (event.metaKey || event.ctrlKey || event.altKey) return
      const target = event.target as HTMLElement | null
      if (target && ['INPUT', 'SELECT', 'TEXTAREA'].includes(target.tagName)) return
      if (!game || game.status === 'COMPLETED' || !youAreCaller || inFlightPickRef.current) return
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
  }, [game, pick, youAreCaller])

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

  const shareResult = useCallback(async () => {
    if (!game) return
    const status = youWonMatch === true ? 'Won' : youWonMatch === false ? 'Lost' : 'Drew'
    const text = `Legends Trump Cards — I ${status} ${game.humanCardCount}–${game.opponentCardCount} (${history.length} rounds)!`
    try {
      if (navigator.share) {
        await navigator.share({ title: 'Legends Trump Cards', text })
      } else {
        await navigator.clipboard.writeText(text)
      }
      setShareNotice('Result copied!')
      const id = window.setTimeout(() => setShareNotice(''), 2500)
      timersRef.current.push(id)
    } catch {
      setShareNotice('Could not copy result')
    }
  }, [game, history.length, youWonMatch])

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
    roomMode,
    yourName,
    opponentName,
    opponentConnected,
    youAreCaller,
    youWonMatch,
    loading,
    error,
    pickingStat,
    phase,
    displayRound,
    history,
    streak,
    rematchBusy,
    shareNotice,
    bestCard,
    biggestWin,
    load,
    pick,
    rematch,
    shareResult,
  }
}
