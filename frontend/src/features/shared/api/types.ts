export type Card = {
  legendId: number
  name: string
  country: string
  role: string
  rarity: string
  era?: string | null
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
}

export type Round = {
  roundNumber: number
  pickedStat: string
  humanValue: number | null
  opponentValue: number | null
  humanCard: Card
  opponentCard: Card
  callerIsHuman?: boolean
  winnerPlayerId: string | null
  winnerIsHuman?: boolean | null
  tie: boolean
  cardsTransferred: number
}

export type GameState = {
  gameId: string
  status: string
  cardsEach: number
  difficulty: string
  humanCardCount: number
  opponentCardCount: number
  tiePotCardCount: number
  callerPlayerId: string | null
  winnerPlayerId: string | null
  callerIsViewer?: boolean
  winnerIsViewer?: boolean | null
  humanTopCard: Card | null
  lastRound: Round | null
}

export type CreateGameRequest = {
  deck?: string
  cardsEach: number
  difficulty: string
  displayName: string
}

export type CreateRoomResponse = {
  roomCode: string
  hostGuestToken: string
}

export type JoinRoomResponse = {
  roomCode: string
  guestGuestToken: string
}

export type RoomPlayer = {
  id?: string
  playerId?: string
  displayName: string
  role: 'HOST' | 'GUEST'
  ready: boolean
  connectionStatus: 'CONNECTED' | 'DISCONNECTED'
  currentPlayer?: boolean
  isCaller?: boolean
}

export type RoomLobby = {
  roomCode: string
  status: 'WAITING' | 'READY' | 'PLAYING' | 'COMPLETED' | 'REMATCH'
  gameId: string | null
  cardsEach: number
  deckCode: string
  difficulty: string
  players: RoomPlayer[]
  viewerRole?: 'HOST' | 'GUEST'
  currentTurnPlayerId: string | null
  currentTurnIsViewer?: boolean
  callerCardCount: number
  opponentCardCount: number
  tiePotCardCount: number
  callerTopCard: Card | null
  lastRound: Round | null
  updatedAt: string
}
