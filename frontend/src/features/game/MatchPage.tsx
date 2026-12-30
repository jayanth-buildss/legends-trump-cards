import { useState } from 'react'
import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { LeaveRoomModal } from '../room/components/LeaveRoomModal'
import { EmptyState, ErrorState } from '../shared/components/Status'
import { formatBannerText, getStatMeta } from '../shared/format/stats'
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
  const [confirmLeave, setConfirmLeave] = useState(false)

  const {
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

  if (!game || !view) {
    return (
      <main className="page-container arena-shell">
        <EmptyState message="Match not found. Return home to start a new game." />
      </main>
    )
  }

  if (roomMode && roomClosed) {
    const reasonText = closedReason === 'DISCONNECT_TIMEOUT'
      ? 'Opponent disconnected. Room closed.'
      : 'Opponent left. Room closed.'
    return (
      <main className="page-container narrow">
        <div className="surface-card lobby-card" style={{ textAlign: 'center', padding: 28 }}>
          <p className="eyebrow">Match Abandoned</p>
          <h1 style={{ margin: 0, fontSize: 26, fontWeight: 900 }}>{reasonText}</h1>
          <p style={{ margin: 0, color: 'var(--text-muted)', fontSize: 14 }}>
            This match was ended early because a player left the room. No winner was recorded.
          </p>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10, marginTop: 8 }}>
            <button type="button" className="btn btn-teal" onClick={() => navigate('/room/create')}>Create New Room</button>
            <button type="button" className="btn btn-outline" onClick={() => navigate('/')}>Home</button>
          </div>
        </div>
      </main>
    )
  }

  const isCompleted = game.status === 'COMPLETED'
  const revealed = view.revealedRound
  const isRevealed = view.isRevealed && revealed != null
  const displayRoundNumber = isRevealed
    ? revealed.roundNumber
    : (game.lastRound?.roundNumber ?? 0) + (isCompleted ? 0 : 1)

  const turnLabel = isRevealed
    ? (revealed.callerIsHuman === false ? 'Opponent Called' : 'You Called')
    : isCompleted
      ? 'Match Complete'
      : game.tiePotCardCount > 0
        ? 'Tie Pot Battle'
        : youAreCaller
          ? 'Your Call'
          : 'Opponent Calling'

  const turnSub = isRevealed
    ? getStatMeta(revealed.pickedStat).label
    : isCompleted
      ? 'Final scores locked'
      : game.tiePotCardCount > 0
        ? 'Winner takes the pot'
        : youAreCaller
          ? 'Select a stat to compare'
          : roomMode
            ? 'Waiting for opponent pick'
            : 'Let computer call its stat'

  const turnTone = isRevealed
    ? (revealed.tie ? 'pot' : revealed.winnerIsHuman === true ? 'you' : 'opp')
    : isCompleted
      ? 'done'
      : game.tiePotCardCount > 0
        ? 'pot'
        : youAreCaller
          ? 'you'
          : 'opp'

  const cardHighlight = isRevealed
    ? (revealed.tie ? 'tie' : revealed.winnerIsHuman === true ? 'win' : 'loss')
    : null

  const oppHighlight = isRevealed
    ? (revealed.tie ? 'tie' : revealed.winnerIsHuman === false ? 'win' : 'loss')
    : null

  const bannerText = isRevealed
    ? formatBannerText(
        revealed.pickedStat,
        revealed.humanValue,
        revealed.opponentValue,
        revealed.winnerIsHuman ?? null,
        revealed.tie,
        {
          humanNotOut: Boolean(revealed.humanCard.highestScoreNotOut),
          opponentNotOut: Boolean(revealed.opponentCard.highestScoreNotOut),
        },
      )
    : null

  return (
    <main className={`page-container arena-shell phase-${phase}`}>
      <div className="arena-title-row">
        <div>
          <nav className="breadcrumb" aria-label="Breadcrumb">
            <button type="button" onClick={() => (roomMode && game.status === 'PLAYING' ? setConfirmLeave(true) : navigate('/'))}>Home</button>
            <span aria-hidden="true">›</span>
            <button type="button" onClick={() => (roomMode && game.status === 'PLAYING' ? setConfirmLeave(true) : navigate(roomMode ? '/room/create' : '/game/setup'))}>
              {roomMode ? 'Friend Room' : 'Play'}
            </button>
            <span aria-hidden="true">›</span>
            <strong>Match Centre</strong>
          </nav>
          <h1 className="arena-heading">Match Centre</h1>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <span className="live-match-pill">
            {roomMode ? `Room ${roomCode}` : `Vs ${game.difficulty}`}
          </span>
          {roomMode && game.status === 'PLAYING' && (
            <button type="button" className="btn btn-outline" style={{ minHeight: 34, padding: '0 12px', fontSize: 12 }} onClick={() => setConfirmLeave(true)}>
              Leave
            </button>
          )}
        </div>
      </div>

      {roomMode && opponentStatus !== 'CONNECTED' && (
        <div className="disconnect-banner" role="status">
          {opponentStatus === 'LEFT' ? 'Opponent left. Room closed.' : 'Opponent reconnecting — waiting for connection…'}
        </div>
      )}

      {error && (
        <div className="inline-banner-error" role="alert">
          <span>{error}</span>
          <button type="button" onClick={() => void load()}>Retry</button>
        </div>
      )}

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
          <strong className="kpi-num">R{displayRoundNumber}</strong>
        </div>

        <div className={`kpi-turn tone-${turnTone}`}>
          <strong>{turnLabel}</strong>
          <small>{turnSub}</small>
        </div>
      </section>

      {phase === 'colliding' && <div className="impact-flash" aria-hidden="true" />}

      <section className="arena-duel" aria-label="Current cards duel">
        <div className={`duel-slot slot-you ${phase === 'colliding' ? 'collide-you' : ''}`}>
          {view.yourCard ? (
            <TrumpCard card={view.yourCard} side="you" highlight={cardHighlight} />
          ) : (
            <CardSkeleton label="No active card" />
          )}
        </div>

        <div className="arena-vs-col" aria-hidden="true">
          <div className="arena-vs-badge">VS</div>
          <span className="vs-caption">{isRevealed ? 'Revealed' : 'Hidden until reveal'}</span>
        </div>

        <div className={`duel-slot slot-opp flip-scene ${isRevealed && view.opponentCard ? 'is-flipped' : ''} ${phase === 'colliding' ? 'collide-opp' : ''}`}>
          <div className="flip-inner">
            <div className="flip-face flip-front">
              <TrumpCardBack
                deckCount={game.opponentCardCount}
                tiePotCount={game.tiePotCardCount}
                thinking={!youAreCaller && !isCompleted && !roomMode && phase === 'colliding'}
                difficulty={game.difficulty}
              />
            </div>
            <div className="flip-face flip-back">
              {view.opponentCard && (
                <TrumpCard card={view.opponentCard} side="opponent" highlight={oppHighlight} />
              )}
            </div>
          </div>
        </div>
      </section>

      <div className="banner-slot" aria-live="polite" style={{ gap: 10, flexWrap: 'wrap' }}>
        {bannerText ? (
          <div className={`winner-banner tone-${revealed?.tie ? 'tie' : revealed?.winnerIsHuman === true ? 'win' : 'loss'}`} style={{ flex: 1 }}>
            {bannerText}
          </div>
        ) : (
          <div className="winner-banner tone-idle" style={{ flex: 1 }}>
            {isCompleted
              ? 'All rounds complete'
              : youAreCaller
                ? 'Choose a stat below to reveal the opponent card'
                : roomMode
                  ? 'Waiting for opponent to choose a stat'
                  : 'It is the computer’s turn to call a stat'}
          </div>
        )}

        {isRevealed && (
          <button type="button" className="btn btn-teal" onClick={nextRound}>
            {isCompleted ? 'View Final Result →' : 'Next Round →'}
          </button>
        )}

        {!isRevealed && !isCompleted && !roomMode && !youAreCaller && (
          <button
            type="button"
            className="btn btn-navy"
            disabled={view.isLocked}
            onClick={() => void triggerComputerTurn()}
          >
            {view.isLocked ? 'Resolving…' : 'Let Computer Call →'}
          </button>
        )}
      </div>

      {!view.showFinalResult && view.yourCard && (
        <div className="arena-bottom-grid">
          <StatBattlePanel
            card={view.yourCard}
            revealedRound={revealed}
            isRevealed={isRevealed}
            canPick={youAreCaller && !isRevealed && !view.isLocked && !isCompleted}
            disabledReason={
              isRevealed
                ? 'Click Next Round to continue'
                : roomMode
                  ? 'Waiting for opponent turn in room'
                  : 'Click "Let Computer Call" to reveal this round'
            }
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

      {view.showFinalResult && (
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

      <LeaveRoomModal
        open={confirmLeave}
        busy={leavingBusy}
        onCancel={() => setConfirmLeave(false)}
        onConfirm={() => {
          setConfirmLeave(false)
          void leaveMatchRoom()
        }}
      />
    </main>
  )
}
