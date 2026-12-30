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
    bestCard,
    biggestWin,
    load,
    pick,
    rematch,
  } = useMatchController(gameId, roomCode)

  if (loading) {
    return (
      <main className="page-container arena-shell">
        <div className="arena-title-row">
          <div>
            <nav className="breadcrumb" aria-label="Breadcrumb">
              <button type="button" onClick={() => navigate('/')}>Home</button>
              <span aria-hidden="true">›</span>
              <strong>Match Centre</strong>
            </nav>
            <h1 className="arena-heading">Match Centre</h1>
          </div>
          <span className="edition-pill">Loading…</span>
        </div>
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
      <main className="page-container arena-shell">
        <h1 className="arena-heading" style={{ marginBottom: 14 }}>Match Centre</h1>
        <ErrorState message={error} onRetry={() => void load()} />
      </main>
    )
  }

  if (!game) {
    return (
      <main className="page-container arena-shell">
        <EmptyState message="Match not found. Return home to start a new game." />
      </main>
    )
  }

  const isCompleted = game.status === 'COMPLETED'
  const showReveal = (phase === 'revealing' || phase === 'settled') && displayRound != null
  const currentRoundNumber = (game.lastRound?.roundNumber ?? 0) + (isCompleted ? 0 : 1)

  const turnLabel = isCompleted
    ? 'Match Complete'
    : game.tiePotCardCount > 0
      ? 'Tie Pot Battle'
      : youAreCaller
        ? 'Your Call'
        : 'Opponent Calling'

  const turnSub = isCompleted
    ? 'Final scores locked'
    : game.tiePotCardCount > 0
      ? 'Winner takes the pot'
      : youAreCaller
        ? 'Select a stat to compare'
        : 'Waiting for pick'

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
    <main className={`page-container arena-shell phase-${phase}`}>
      <div className="arena-title-row">
        <div>
          <nav className="breadcrumb" aria-label="Breadcrumb">
            <button type="button" onClick={() => navigate('/')}>Home</button>
            <span aria-hidden="true">›</span>
            <button type="button" onClick={() => navigate(roomMode ? '/room/create' : '/game/setup')}>
              {roomMode ? 'Friend Room' : 'Play'}
            </button>
            <span aria-hidden="true">›</span>
            <strong>Match Centre</strong>
          </nav>
          <h1 className="arena-heading">Match Centre</h1>
        </div>
        <span className="live-match-pill">
          {roomMode ? `Room ${roomCode}` : `Vs ${game.difficulty}`}
        </span>
      </div>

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

      {/* KPI Scoreboard Bar: You left, Tie pot center, Opponent right */}
      <section className="arena-kpi-bar" aria-label="Match scoreboard">
        <div className={`kpi-cell kpi-you ${cardHighlight === 'win' ? 'score-bump' : ''}`}>
          <span className="kpi-avatar" aria-hidden="true">{yourName.slice(0, 2).toUpperCase()}</span>
          <div>
            <small className="kpi-label">{yourName}</small>
            <div className="kpi-value-row">
              <strong className="kpi-num">{game.humanCardCount}</strong>
              <span className="kpi-unit">cards</span>
              {streak >= 2 && <span className="streak-pill" aria-label={`${streak} win streak`}>{streak}x</span>}
            </div>
          </div>
        </div>

        <div className={`kpi-cell kpi-pot ${game.tiePotCardCount > 0 ? 'pot-active' : ''}`}>
          <small className="kpi-label">Tie Pot</small>
          <strong className="kpi-num">{game.tiePotCardCount}</strong>
        </div>

        <div className={`kpi-cell kpi-opp ${oppHighlight === 'win' ? 'score-bump' : ''}`}>
          <div style={{ textAlign: 'right' }}>
            <small className="kpi-label">{opponentName}</small>
            <div className="kpi-value-row" style={{ justifyContent: 'flex-end' }}>
              <span className="kpi-unit">cards</span>
              <strong className="kpi-num">{game.opponentCardCount}</strong>
            </div>
          </div>
          <span className="kpi-avatar is-opp" aria-hidden="true">{roomMode ? opponentName.slice(0, 2).toUpperCase() : 'AI'}</span>
        </div>

        <div className="kpi-cell kpi-round">
          <small className="kpi-label">Round</small>
          <strong className="kpi-num">R{currentRoundNumber}</strong>
        </div>

        <div className={`kpi-turn tone-${turnTone}`}>
          <strong>{turnLabel}</strong>
          <small>{turnSub}</small>
        </div>
      </section>

      {phase === 'colliding' && <div className="impact-flash" aria-hidden="true" />}

      {/* Duel Stage: Your card left, VS, Opponent hidden card right */}
      <section className="arena-duel" aria-label="Current cards duel">
        <div className={`duel-slot slot-you ${phase === 'colliding' ? 'collide-you' : ''}`}>
          {yourCardToShow ? (
            <TrumpCard card={yourCardToShow} side="you" highlight={cardHighlight} />
          ) : (
            <CardSkeleton label="No active card" />
          )}
        </div>

        <div className="arena-vs-col" aria-hidden="true">
          <div className="arena-vs-badge">VS</div>
          <span className="vs-caption">{showReveal ? 'Revealed' : 'Hidden until reveal'}</span>
        </div>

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
                ? 'Choose a stat below to reveal the opponent card'
                : 'Waiting for opponent to choose a stat'}
          </div>
        )}
      </div>

      {!isCompleted && game.humanTopCard && (
        <div className="arena-bottom-grid">
          <StatBattlePanel
            card={yourCardToShow ?? game.humanTopCard}
            revealedRound={displayRound}
            phase={phase}
            canPick={youAreCaller}
            disabledReason={roomMode ? 'Waiting for opponent turn in room' : 'Computer is choosing a stat…'}
            pickingStat={pickingStat}
            onPick={key => void pick(key)}
          />

          <aside className="history-card surface-card" aria-label="Round history">
            <div className="history-card-head">
              <strong>Round History</strong>
              <span>{history.length} played</span>
            </div>
            {history.length === 0 ? (
              <p className="history-empty">Your resolved rounds will appear here.</p>
            ) : (
              <RoundHistoryStrip rounds={history} />
            )}
          </aside>
        </div>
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
        />
      )}
    </main>
  )
}
