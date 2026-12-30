import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { EmptyState, ErrorState } from '../shared/components/Status'
import { formatBannerText } from '../shared/format/stats'
import { CardSkeleton } from '../shared/ui/CardSkeleton'
import { MatchResultModal } from './components/MatchResultModal'
import { RoundHistoryStrip } from './components/RoundHistoryStrip'
import { StatBattlePanel } from './components/StatBattlePanel'
import { TrumpCard, TrumpCardBack } from './components/TrumpCard'
import { useMatchController } from './hooks/useMatchController'
import './styles/match.css'

export default function MatchPage() {
  const { gameId } = useParams()
  const [searchParams] = useSearchParams()
  const roomCode = searchParams.get('room') ?? ''
  const navigate = useNavigate()

  const {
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
  } = useMatchController(gameId, roomCode)

  if (loading) {
    return (
      <main className="arena-shell">
        <header className="arena-header">
          <button type="button" className="arena-back" aria-label="Back to home" onClick={() => navigate('/')}>←</button>
          <div className="arena-header-center">
            <span className="arena-eyebrow">2026 ODI Edition</span>
            <strong className="arena-title">Preparing pitch…</strong>
          </div>
          <span className="arena-round-pill">R1</span>
        </header>
        <section className="arena-duel">
          <CardSkeleton label="Loading your card" />
          <div className="arena-vs-badge">VS</div>
          <CardSkeleton label="Loading opponent card" />
        </section>
      </main>
    )
  }

  if (error && !game) {
    return (
      <main className="arena-shell">
        <header className="arena-header">
          <button type="button" className="arena-back" aria-label="Back to home" onClick={() => navigate('/')}>←</button>
          <div className="arena-header-center">
            <span className="arena-eyebrow">Match</span>
            <strong className="arena-title">Unavailable</strong>
          </div>
          <span className="arena-round-pill">—</span>
        </header>
        <ErrorState message={error} onRetry={() => void load()} />
      </main>
    )
  }

  if (!game) {
    return (
      <main className="arena-shell">
        <EmptyState message="Match not found. Return home to start a new game." />
      </main>
    )
  }

  const isCompleted = game.status === 'COMPLETED'
  const showReveal = (phase === 'revealing' || phase === 'settled') && displayRound != null
  const currentRoundNumber = (game.lastRound?.roundNumber ?? 0) + (isCompleted ? 0 : 1)

  const turnLabel = isCompleted
    ? 'Match complete'
    : game.tiePotCardCount > 0
      ? 'Tie pot battle'
      : youAreCaller
        ? 'Your call'
        : 'Opponent calling'

  const turnTone = isCompleted
    ? 'done'
    : game.tiePotCardCount > 0
      ? 'pot'
      : youAreCaller
        ? 'you'
        : 'opp'

  const cardHighlight = showReveal && displayRound
    ? (displayRound.tie ? 'tie' : displayRound.winnerIsHuman === true ? 'win' : 'loss')
    : null

  const oppHighlight = showReveal && displayRound
    ? (displayRound.tie ? 'tie' : displayRound.winnerIsHuman === false ? 'win' : 'loss')
    : null

  const bannerText = showReveal && displayRound
    ? formatBannerText(
        displayRound.pickedStat,
        displayRound.humanValue,
        displayRound.opponentValue,
        displayRound.winnerIsHuman ?? null,
        displayRound.tie,
      )
    : null

  const yourCardToShow = showReveal && displayRound && phase === 'revealing'
    ? displayRound.humanCard
    : game.humanTopCard

  const oppCardRevealed = showReveal && displayRound ? displayRound.opponentCard : null

  return (
    <main className={`arena-shell phase-${phase}`}>
      <header className="arena-header">
        <button type="button" className="arena-back" aria-label="Back to home" onClick={() => navigate('/')}>
          ←
        </button>
        <div className="arena-header-center">
          <span className={`turn-pill tone-${turnTone}`}>{turnLabel}</span>
          <strong className="arena-title">{roomMode ? `Room ${roomCode}` : `Vs ${game.difficulty}`}</strong>
        </div>
        <span className="arena-round-pill">R{currentRoundNumber}</span>
      </header>

      {roomMode && !opponentConnected && (
        <div className="disconnect-banner" role="status">
          Opponent disconnected — waiting for reconnect…
        </div>
      )}

      {error && (
        <div className="inline-banner-error" role="alert">
          <span>{error}</span>
          <button type="button" onClick={() => void load()}>Retry</button>
        </div>
      )}

      <section className="arena-scoreboard" aria-label="Match scoreboard">
        <div className={`score-side score-you ${cardHighlight === 'win' ? 'score-bump' : ''}`}>
          <span className="score-name">{yourName}</span>
          <div className="score-num-row">
            <strong className="score-num">{game.humanCardCount}</strong>
            {streak >= 2 && (
              <span className="streak-pill" aria-label={`${streak} win streak`}>
                {streak}x
              </span>
            )}
          </div>
        </div>

        <div className={`score-pot ${game.tiePotCardCount > 0 ? 'pot-active' : ''}`}>
          <span>Tie pot</span>
          <strong>{game.tiePotCardCount}</strong>
        </div>

        <div className={`score-side score-opp ${oppHighlight === 'win' ? 'score-bump' : ''}`}>
          <span className="score-name">{opponentName}</span>
          <strong className="score-num">{game.opponentCardCount}</strong>
        </div>
      </section>

      {phase === 'colliding' && <div className="impact-flash" aria-hidden="true" />}

      <section className="arena-duel" aria-label="Current cards duel">
        <div className={`duel-slot slot-you ${phase === 'colliding' ? 'collide-you' : ''}`}>
          {yourCardToShow ? (
            <TrumpCard card={yourCardToShow} side="you" highlight={cardHighlight} />
          ) : (
            <CardSkeleton label="No active card" />
          )}
        </div>

        <div className="arena-vs-badge" aria-hidden="true">VS</div>

        <div className={`duel-slot slot-opp flip-scene ${showReveal && oppCardRevealed ? 'is-flipped' : ''} ${phase === 'colliding' ? 'collide-opp' : ''}`}>
          <div className="flip-inner">
            <div className="flip-face flip-front">
              <TrumpCardBack
                deckCount={game.opponentCardCount}
                tiePotCount={game.tiePotCardCount}
                thinking={!youAreCaller && !isCompleted && !roomMode}
                difficulty={game.difficulty}
              />
            </div>
            <div className="flip-face flip-back">
              {oppCardRevealed && (
                <TrumpCard card={oppCardRevealed} side="opponent" highlight={oppHighlight} />
              )}
            </div>
          </div>
        </div>
      </section>

      <div className="banner-slot" aria-live="polite">
        {bannerText ? (
          <div className={`winner-banner tone-${displayRound?.tie ? 'tie' : displayRound?.winnerIsHuman === true ? 'win' : 'loss'}`}>
            {bannerText}
          </div>
        ) : (
          <div className="winner-banner tone-idle">
            {isCompleted
              ? 'All rounds complete'
              : youAreCaller
                ? 'Pick a stat to reveal the opponent card'
                : 'Waiting for opponent to pick a stat'}
          </div>
        )}
      </div>

      {!isCompleted && game.humanTopCard && (
        <StatBattlePanel
          card={yourCardToShow ?? game.humanTopCard}
          revealedRound={displayRound}
          phase={phase}
          canPick={youAreCaller}
          disabledReason={roomMode ? 'Waiting for opponent turn in room' : 'Computer is choosing a stat…'}
          pickingStat={pickingStat}
          onPick={key => void pick(key)}
        />
      )}

      {isCompleted && (
        <MatchResultModal
          youWon={youWonMatch}
          youScore={game.humanCardCount}
          opponentScore={game.opponentCardCount}
          rounds={history}
          bestCard={bestCard}
          biggestWin={biggestWin}
          busy={rematchBusy}
          onRematch={() => void rematch()}
          onChangeDeck={() => navigate(roomMode ? '/room/create' : '/game/setup')}
          onShare={() => void shareResult()}
          shareNotice={shareNotice}
        />
      )}

      <RoundHistoryStrip rounds={history} />
    </main>
  )
}
