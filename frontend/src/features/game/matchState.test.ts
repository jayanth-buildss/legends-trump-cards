import assert from 'node:assert/strict'
import test from 'node:test'
import { computeCallerIsViewer, normalizeRoundForViewer, selectMatchView, shouldRevealIncomingRound } from './matchState.ts'
import { formatBannerText, formatStatValue } from '../shared/format/stats.ts'
import type { Card, GameState, Round } from '../shared/api/types.ts'

const makeCard = (legendId: number, name: string, wickets: number, battingAverage: number, bowlingAverage: number | null = null): Card => ({
  legendId,
  name,
  country: 'India',
  role: 'BATTER',
  rarity: 'CLASSIC',
  era: '2010S',
  matches: 200,
  runs: 8000,
  battingAverage,
  strikeRate: 90,
  hundreds: 15,
  highestScore: 180,
  wickets,
  bowlingAverage,
  economy: bowlingAverage == null ? null : 5.0,
  catches: 100,
  overallRating: 68,
})

const virat = makeCard(1, 'Virat Kohli', 5, 58.74, 136.0)
const sanath = makeCard(2, 'Sanath Jayasuriya', 323, 32.36, 36.75)
const flintoff = makeCard(3, 'Andrew Flintoff', 169, 32.01, 24.38)

const round1: Round = {
  roundNumber: 1,
  pickedStat: 'WICKETS',
  humanValue: 5,
  opponentValue: 169,
  humanCard: virat,
  opponentCard: flintoff,
  callerIsHuman: false,
  winnerPlayerId: 'cpu',
  winnerIsHuman: false,
  tie: false,
  cardsTransferred: 2,
}

const stateAfterRound1: GameState = {
  gameId: 'g-1',
  status: 'PLAYING',
  cardsEach: 2,
  difficulty: 'HARD',
  humanCardCount: 1,
  opponentCardCount: 3,
  tiePotCardCount: 0,
  callerPlayerId: 'cpu',
  winnerPlayerId: null,
  callerIsViewer: false,
  winnerIsViewer: null,
  humanTopCard: sanath,
  lastRound: round1,
}

test('revealed phase locks BOTH cards to revealedRound (Sanath cannot bleed into Kohli vs Flintoff)', () => {
  const view = selectMatchView(stateAfterRound1, 'revealed', round1)
  assert.equal(view.isRevealed, true)
  assert.equal(view.yourCard?.name, 'Virat Kohli')
  assert.equal(view.opponentCard?.name, 'Andrew Flintoff')
  assert.equal(view.revealedRound?.humanValue, 5)
  assert.equal(view.revealedRound?.opponentValue, 169)
})

test('playing phase shows next top card and hides opponent card with no stale round', () => {
  const view = selectMatchView(stateAfterRound1, 'playing', null)
  assert.equal(view.isRevealed, false)
  assert.equal(view.yourCard?.name, 'Sanath Jayasuriya')
  assert.equal(view.opponentCard, null)
  assert.equal(view.revealedRound, null)
})

test('guest round normalization swaps cards, values, caller, and winner flags', () => {
  const guestView = normalizeRoundForViewer(round1, true)
  assert.equal(guestView?.humanCard.name, 'Andrew Flintoff')
  assert.equal(guestView?.opponentCard.name, 'Virat Kohli')
  assert.equal(guestView?.humanValue, 169)
  assert.equal(guestView?.opponentValue, 5)
  assert.equal(guestView?.callerIsHuman, true)
  assert.equal(guestView?.winnerIsHuman, true)
})

test('computeCallerIsViewer uses server flags for solo and friend rooms', () => {
  assert.equal(computeCallerIsViewer({ roomMode: false, game: stateAfterRound1 }), false)
  assert.equal(computeCallerIsViewer({ roomMode: true, game: stateAfterRound1, lobbyCurrentTurnIsViewer: true }), true)
  assert.equal(computeCallerIsViewer({ roomMode: true, game: stateAfterRound1, lobbyCurrentTurnIsViewer: false }), false)
})

test('stat formatting and banner text match ODI display rules', () => {
  assert.equal(formatStatValue('runs', 15449), '15,449')
  assert.equal(formatStatValue('battingAverage', 58.74), '58.74')
  assert.equal(formatStatValue('highestScore', 183, { notOut: true }), '183*')
  assert.equal(formatStatValue('highestScore', 183, { notOut: false }), '183')
  assert.equal(formatStatValue('bowlingAverage', null), 'N/Q')
  assert.equal(formatStatValue('economy', null), 'N/Q')
  assert.equal(
    formatBannerText('WICKETS', 5, 169, false, false),
    'Opponent wins wickets 169 vs 5',
  )
  assert.equal(
    formatBannerText('HIGHEST_SCORE', 183, 183, true, false, { humanNotOut: true, opponentNotOut: false }),
    'You win highest score 183* vs 183',
  )
})

test('shouldRevealIncomingRound triggers opponent reveal in playing phase and skips initial reload', () => {
  // Initial load / refresh never replays old round
  assert.equal(
    shouldRevealIncomingRound({
      initialized: false,
      inFlight: false,
      phase: 'playing',
      lastSeenRoundNumber: 0,
      incomingRound: round1,
    }),
    false,
  )
  // Waiting player receives opponent's new round while in playing phase -> reveal immediately
  assert.equal(
    shouldRevealIncomingRound({
      initialized: true,
      inFlight: false,
      phase: 'playing',
      lastSeenRoundNumber: 0,
      incomingRound: round1,
    }),
    true,
  )
  // Already seen round or currently holding a reveal screen -> do not re-trigger / hijack
  assert.equal(
    shouldRevealIncomingRound({
      initialized: true,
      inFlight: false,
      phase: 'playing',
      lastSeenRoundNumber: 1,
      incomingRound: round1,
    }),
    false,
  )
  assert.equal(
    shouldRevealIncomingRound({
      initialized: true,
      inFlight: false,
      phase: 'revealed',
      lastSeenRoundNumber: 0,
      incomingRound: round1,
    }),
    false,
  )
})
