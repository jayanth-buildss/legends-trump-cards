import { apiFetch } from '../../shared/api/client'
import type { GameState, RoomLobby, Round } from '../../shared/api/types'
import { computeCallerIsViewer, normalizeRoundForViewer } from '../matchState'

export type NormalizedMatch = {
  game: GameState
  roomMode: boolean
  viewerIsGuest: boolean
  opponentName: string
  yourName: string
  opponentStatus: 'CONNECTED' | 'DISCONNECTED' | 'LEFT'
  roomClosed: boolean
  closedReason: string | null
  youAreCaller: boolean
  youWonMatch: boolean | null
}

export async function fetchMatchState(gameId: string, roomCode: string): Promise<NormalizedMatch> {
  if (roomCode) {
    const token = sessionStorage.getItem(`room-token:${roomCode}`) ?? ''
    const lobby = await apiFetch<RoomLobby>(`/api/rooms/${roomCode}`, {
      headers: { 'X-Guest-Token': token },
    })
    const me = lobby.players.find(p => p.currentPlayer === true || p.isCaller === true)
    const opp = lobby.players.find(p => p !== me)
    const viewerIsGuest = (lobby.viewerRole ?? me?.role) === 'GUEST'
    const lastRound = normalizeRoundForViewer(lobby.lastRound, viewerIsGuest)
    const isCompleted = lobby.status === 'COMPLETED'
    const roomClosed = lobby.status === 'CLOSED' || lobby.status === 'ABANDONED' || lobby.status === 'EXPIRED'
    const youWonMatch = isCompleted
      ? (lobby.callerCardCount > lobby.opponentCardCount ? true : lobby.callerCardCount < lobby.opponentCardCount ? false : null)
      : null

    const game: GameState = {
      gameId: lobby.gameId ?? gameId,
      status: lobby.status,
      cardsEach: lobby.cardsEach,
      difficulty: lobby.difficulty,
      humanCardCount: lobby.callerCardCount,
      opponentCardCount: lobby.opponentCardCount,
      tiePotCardCount: lobby.tiePotCardCount,
      callerPlayerId: lobby.currentTurnPlayerId,
      winnerPlayerId: null,
      callerIsViewer: lobby.currentTurnIsViewer === true,
      winnerIsViewer: youWonMatch,
      humanTopCard: lobby.callerTopCard,
      lastRound,
    }

    return {
      roomMode: true,
      viewerIsGuest: viewerIsGuest === true,
      yourName: me?.displayName || 'You',
      opponentName: opp?.displayName || 'Opponent',
      opponentStatus: opp?.connectionStatus ?? 'CONNECTED',
      roomClosed,
      closedReason: lobby.closedReason ?? null,
      youAreCaller: computeCallerIsViewer({
        roomMode: true,
        game,
        lobbyCurrentTurnIsViewer: lobby.currentTurnIsViewer,
      }) && lobby.status === 'PLAYING',
      youWonMatch,
      game,
    }
  }

  const game = await apiFetch<GameState>(`/api/games/${gameId}`)
  const youWonMatch = game.status === 'COMPLETED'
    ? (game.winnerIsViewer ?? (game.humanCardCount > game.opponentCardCount ? true : game.humanCardCount < game.opponentCardCount ? false : null))
    : null

  return {
    roomMode: false,
    viewerIsGuest: false,
    yourName: 'You',
    opponentName: `Bot · ${game.difficulty}`,
    opponentStatus: 'CONNECTED',
    roomClosed: false,
    closedReason: null,
    youAreCaller: computeCallerIsViewer({ roomMode: false, game }) && game.status === 'PLAYING',
    youWonMatch,
    game,
  }
}

export async function submitRoundPick(params: {
  gameId: string
  roomCode: string
  roundNumber: number
  statKey: string
  idempotencyKey: string
}): Promise<{ game: GameState; round: Round }> {
  const { gameId, roomCode, roundNumber, statKey, idempotencyKey } = params
  if (roomCode) {
    const token = sessionStorage.getItem(`room-token:${roomCode}`) ?? ''
    return apiFetch<{ game: GameState; round: Round }>(
      `/api/rooms/${roomCode}/games/${gameId}/rounds/${roundNumber}/pick`,
      {
        method: 'POST',
        body: JSON.stringify({ stat: statKey }),
        headers: {
          'X-Guest-Token': token,
          'Idempotency-Key': idempotencyKey,
        },
      },
    )
  }
  return apiFetch<{ game: GameState; round: Round }>(
    `/api/games/${gameId}/rounds/${roundNumber}/pick`,
    {
      method: 'POST',
      body: JSON.stringify({ stat: statKey }),
      headers: {
        'Idempotency-Key': idempotencyKey,
      },
    },
  )
}

export async function submitComputerTurn(params: {
  gameId: string
  roundNumber: number
  idempotencyKey: string
}): Promise<{ game: GameState; round: Round }> {
  const { gameId, roundNumber, idempotencyKey } = params
  return apiFetch<{ game: GameState; round: Round }>(
    `/api/games/${gameId}/rounds/${roundNumber}/computer-turn`,
    {
      method: 'POST',
      headers: {
        'Idempotency-Key': idempotencyKey,
      },
    },
  )
}

export async function requestRoomRematch(roomCode: string): Promise<string | null> {
  const token = sessionStorage.getItem(`room-token:${roomCode}`) ?? ''
  const lobby = await apiFetch<RoomLobby>(`/api/rooms/${roomCode}/rematch`, {
    method: 'POST',
    headers: { 'X-Guest-Token': token },
  })
  return lobby.gameId
}

export async function sendRoomHeartbeat(roomCode: string): Promise<RoomLobby> {
  const token = sessionStorage.getItem(`room-token:${roomCode}`) ?? ''
  return apiFetch<RoomLobby>(`/api/rooms/${roomCode}/heartbeat`, {
    method: 'POST',
    headers: { 'X-Guest-Token': token },
  })
}

export async function leaveRoomApi(roomCode: string): Promise<RoomLobby> {
  const token = sessionStorage.getItem(`room-token:${roomCode}`) ?? ''
  return apiFetch<RoomLobby>(`/api/rooms/${roomCode}/leave`, {
    method: 'POST',
    headers: { 'X-Guest-Token': token },
  })
}
