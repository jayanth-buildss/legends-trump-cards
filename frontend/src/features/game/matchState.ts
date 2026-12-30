import type { Card, GameState, Round } from '../shared/api/types.ts'

export type MatchPhase = 'playing' | 'colliding' | 'revealed'

export type MatchViewModel = {
  yourCard: Card | null
  opponentCard: Card | null
  revealedRound: Round | null
  isRevealed: boolean
  isLocked: boolean
  showFinalResult: boolean
}

/**
 * Pure state-consistency selector.
 * Invariant: whenever a round is revealed, BOTH cards, the winner banner,
 * and the stat panel values MUST come exclusively from `revealedRound`
 * so the next round's card can never bleed into the previous round's result.
 */
export function selectMatchView(
  game: GameState,
  phase: MatchPhase,
  revealedRound: Round | null,
  finalResultDismissed = false,
): MatchViewModel {
  if (phase === 'revealed' && revealedRound != null) {
    return {
      yourCard: revealedRound.humanCard,
      opponentCard: revealedRound.opponentCard,
      revealedRound,
      isRevealed: true,
      isLocked: true,
      showFinalResult: false,
    }
  }

  return {
    yourCard: game.humanTopCard,
    opponentCard: null,
    revealedRound: null,
    isRevealed: false,
    isLocked: phase === 'colliding',
    showFinalResult: game.status === 'COMPLETED' && !finalResultDismissed,
  }
}

export function normalizeRoundForViewer(round: Round | null, viewerIsGuest: boolean): Round | null {
  if (!round || !viewerIsGuest) return round
  return {
    ...round,
    humanValue: round.opponentValue,
    opponentValue: round.humanValue,
    humanCard: round.opponentCard,
    opponentCard: round.humanCard,
    callerIsHuman: round.callerIsHuman == null ? undefined : !round.callerIsHuman,
    winnerIsHuman: round.winnerIsHuman == null ? null : !round.winnerIsHuman,
  }
}

export function computeCallerIsViewer(params: {
  roomMode: boolean
  game: GameState
  lobbyCurrentTurnIsViewer?: boolean
}): boolean {
  if (params.roomMode) {
    return params.lobbyCurrentTurnIsViewer === true
  }
  return params.game.callerIsViewer === true
}

/**
 * Determines whether an incoming polled/SSE snapshot contains a newly resolved
 * round that the waiting player has not seen yet (e.g. opponent just picked).
 * Never triggers on initial page load/reload so state stays exact without replaying.
 */
export function shouldRevealIncomingRound(params: {
  initialized: boolean
  inFlight: boolean
  phase: MatchPhase
  lastSeenRoundNumber: number
  incomingRound: Round | null | undefined
}): boolean {
  if (!params.initialized || params.inFlight || params.phase !== 'playing' || !params.incomingRound) return false
  return params.incomingRound.roundNumber > params.lastSeenRoundNumber
}
