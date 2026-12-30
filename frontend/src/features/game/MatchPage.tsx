import { useState } from 'react'
import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { LeaveRoomModal } from '../room/components/LeaveRoomModal'
import { EmptyState, ErrorState } from '../shared/components/Status'
import { formatBannerText, getStatMeta } from '../shared/format/stats'
import { CardSkeleton } from '../shared/ui/CardSkeleton'
import {
  ClawSlashSvg,
  CrossedBatsIcon,
  EmberField,
  GoldCorners,
  LavaFissureSvg,
  StoneNoiseLayer,
  TorchSconce,
} from './components/BattlefieldDecor'
import { MatchResultModal } from './components/MatchResultModal'
import { RoundHistoryStrip } from './components/RoundHistoryStrip'
import { StatBattlePanel } from './components/StatBattlePanel'
import { TrumpCard, TrumpCardBack } from './components/TrumpCard'
import { useMatchController } from './hooks/useMatchController'
import './styles/match.css'
import '../../styles/war-theme.css'

function DeckPile({ count, label, variant }: { count: number; label: string; variant: 'you' | 'opp' }) {
  return (
    <div className={`deck-pile is-${variant}`} aria-label={`${label}: ${count} cards`}>
      <div className="deck-pile-inner">
        <CrossedBatsIcon size={24} />
        <strong className="deck-pile-count">{count}</strong>
        <span className="deck-pile-label">{label}</span>
      </div>
    </div>
  )
}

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
    syncStatus,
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
      <main className="battlefield-page">
        <div className="bf-topbar">
          <span className="bf-round-label">Preparing battlefield…</span>
        </div>
        <div className="bf-board">
          <div className="bf-zone-opp"><CardSkeleton label="Loading opponent" /></div>
          <div className="bf-seam"><div className="bf-vs-medallion">VS</div></div>
          <div className="bf-zone-you"><CardSkeleton label="Loading your card" /></div>
        </div>
      </main>
    )
  }

  if (error && !game) {
    return (
      <main className="page-container narrow">
        <h1 className="eyebrow" style={{ marginBottom: 12 }}>Match Battlefield</h1>
        <ErrorState message={error} onRetry={() => void load()} />
      </main>
    )
  }

  if (!game || !view) {
    return (
      <main className="page-container narrow">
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
            This match ended early because a player left the room. No winner was recorded.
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
    ? (revealed.callerIsHuman === false ? `Opponent called ${getStatMeta(revealed.pickedStat).label}` : `You called ${getStatMeta(revealed.pickedStat).label}`)
    : isCompleted
      ? 'Match complete'
      : game.tiePotCardCount > 0
        ? `Tie pot battle (${game.tiePotCardCount} in pot)`
        : youAreCaller
          ? 'Your call — pick a stat below'
          : roomMode
            ? 'Waiting for opponent to pick a stat'
            : 'Opponent calling — resolving turn…'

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
    : turnLabel

  return (
    <main className={`battlefield-page phase-${phase}`}>
      {/* Score / Round / Tie Pot Top Center */}
      <header className="bf-topbar">
        <button
          type="button"
          className="btn btn-outline"
          style={{ minHeight: 34, padding: '0 10px', fontSize: 11 }}
          onClick={() => (roomMode && game.status === 'PLAYING' ? setConfirmLeave(true) : navigate('/'))}
        >
          ← {roomMode && game.status === 'PLAYING' ? 'Leave' : 'Home'}
        </button>

        <div className="bf-score-center" aria-label="Match score">
          <div className={`bf-score-side is-you ${cardHighlight === 'win' ? 'score-bump' : ''}`}>
            <span>{yourName}</span>
            <strong>{game.humanCardCount}</strong>
            {streak >= 2 && <span className="streak-pill" aria-label={`${streak} win streak`}>{streak}x</span>}
          </div>

          <div className="bf-center-meta">
            <span className="bf-round-label">Round {displayRoundNumber}</span>
            <span className={`bf-pot-badge ${game.tiePotCardCount > 0 ? 'is-active' : ''}`}>
              Tie Pot: {game.tiePotCardCount}
            </span>
          </div>

          <div className={`bf-score-side is-opp ${oppHighlight === 'win' ? 'score-bump' : ''}`}>
            <strong>{game.opponentCardCount}</strong>
            <span>{opponentName}</span>
          </div>
        </div>

        <div className="bf-actions-right">
          <span className="live-match-pill">
            {roomMode ? `Room ${roomCode}` : game.difficulty}
          </span>
        </div>
      </header>

      {roomMode && (opponentStatus !== 'CONNECTED' || syncStatus === 'reconnecting') && (
        <div className="disconnect-banner" role="status">
          {opponentStatus === 'LEFT'
            ? 'Opponent left. Room closed.'
            : opponentStatus === 'DISCONNECTED'
              ? 'Opponent reconnecting — waiting for connection…'
              : 'Reconnecting to live match…'}
        </div>
      )}

      {error && (
        <div className="inline-banner-error" role="alert">
          <span>{error}</span>
          <button type="button" onClick={() => void load()}>Retry</button>
        </div>
      )}

      {phase === 'colliding' && <div className="impact-flash" aria-hidden="true" />}

      <div className="bf-layout">
        {/* Battle History Left */}
        <aside className="bf-history-panel" aria-label="Battle history">
          <div className="history-card-head">
            <strong>Battle History</strong>
            <span>{history.length} {history.length === 1 ? 'round' : 'rounds'}</span>
          </div>
          {history.length === 0 ? (
            <p className="history-empty">Resolved rounds appear here.</p>
          ) : (
            <RoundHistoryStrip rounds={history} />
          )}
        </aside>

        {/* Main Battlefield Board */}
        <section className="bf-board" aria-label="Battlefield">
          <GoldCorners />
          <TorchSconce side="left" />
          <TorchSconce side="right" />

          {/* OPPONENT RED ZONE (Top): deck pile left, zone label center, hidden card right */}
          <div className="bf-zone-opp">
            <StoneNoiseLayer />
            <ClawSlashSvg />
            <DeckPile count={game.opponentCardCount} label="Opp Deck" variant="opp" />
            <span className="bf-zone-banner">Opponent’s Zone</span>
            <div className={`duel-slot flip-scene ${isRevealed && view.opponentCard ? 'is-flipped' : ''} ${phase === 'colliding' ? 'collide-opp' : ''}`}>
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
          </div>

          {/* LAVA / STONE CENTER SEAM + GOLD VS + STAT CALL BUTTONS */}
          <div className="bf-seam">
            <LavaFissureSvg />
            <EmberField />
            <div className="bf-seam-row">
              <div className="bf-vs-medallion" aria-hidden="true">VS</div>
              <div className="banner-slot" aria-live="polite">
                <div className={`winner-banner tone-${isRevealed ? (revealed?.tie ? 'tie' : revealed?.winnerIsHuman === true ? 'win' : 'loss') : 'idle'}`}>
                  {bannerText}
                </div>
                {isRevealed && (
                  <button type="button" className="btn btn-teal" style={{ minHeight: 40, padding: '0 14px', fontSize: 12 }} onClick={nextRound}>
                    {isCompleted ? 'Final Result →' : 'Next Round →'}
                  </button>
                )}
                {!isRevealed && !isCompleted && !roomMode && !youAreCaller && (
                  <button
                    type="button"
                    className="btn btn-navy"
                    style={{ minHeight: 40, padding: '0 14px', fontSize: 12 }}
                    disabled={view.isLocked}
                    onClick={() => void triggerComputerTurn()}
                  >
                    {view.isLocked ? 'Resolving…' : 'Let Computer Call →'}
                  </button>
                )}
              </div>
            </div>

            {!view.showFinalResult && view.yourCard && (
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
                      : 'Computer is calling…'
                }
                pickingStat={pickingStat}
                onPick={key => void pick(key)}
              />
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
                onHome={() => navigate('/')}
              />
            )}
          </div>

          {/* YOUR BLUE ZONE (Bottom): your gold-framed card left, zone label center, your deck pile right */}
          <div className="bf-zone-you">
            <StoneNoiseLayer />
            <div className={`duel-slot ${phase === 'colliding' ? 'collide-you' : ''}`}>
              {view.yourCard ? (
                <TrumpCard card={view.yourCard} side="you" highlight={cardHighlight} />
              ) : (
                <CardSkeleton label="No active card" />
              )}
            </div>
            <span className="bf-zone-banner">Your Zone</span>
            <DeckPile count={game.humanCardCount} label="Your Deck" variant="you" />
          </div>
        </section>
      </div>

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
