import { useEffect } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { CrossedBatsIcon } from '../game/components/BattlefieldDecor'

export default function HomePage() {
  const navigate = useNavigate()
  const { hash } = useLocation()

  useEffect(() => {
    if (hash === '#how-to') {
      document.getElementById('how-to')?.scrollIntoView({ behavior: 'smooth' })
    }
  }, [hash])

  return (
    <main className="page-container">
      <section className="home-hero" aria-labelledby="game-title">
        <div>
          <span className="edition-pill">2026 ODI Edition</span>
          <h1 id="game-title" className="home-title">
            Legends<br />
            Trump <span>Cards</span>
          </h1>
          <p className="home-subtitle">
            Call your strongest ODI career stat, reveal the opponent card, and claim the pot from the unified 120-player Legends deck.
          </p>

          <div className="home-primary-actions">
            <button type="button" className="hero-cta-card is-teal" onClick={() => navigate('/game/setup')}>
              <span>
                <strong>Play vs Computer</strong>
                <small>Easy, Medium &amp; Hard AI</small>
              </span>
              <span aria-hidden="true">→</span>
            </button>

            <button type="button" className="hero-cta-card is-navy" onClick={() => navigate('/room/create')}>
              <span>
                <strong>Play with Friend</strong>
                <small>Online room code match</small>
              </span>
              <span aria-hidden="true">→</span>
            </button>
          </div>

          <div className="home-quick-grid" aria-label="More options">
            <button type="button" className="quick-tile" onClick={() => navigate('/room/join')}>
              <strong>Join Room</strong>
              <small>Enter room code</small>
            </button>
            <button type="button" className="quick-tile" onClick={() => navigate('/collection')}>
              <strong>Collection</strong>
              <small>Browse ODI cards</small>
            </button>
            <button type="button" className="quick-tile" onClick={() => document.getElementById('how-to')?.scrollIntoView({ behavior: 'smooth' })}>
              <strong>How to Play</strong>
              <small>Rules &amp; stats</small>
            </button>
          </div>
        </div>

        {/* Ornate Legends Card-Back Fan (original vector shield + crossed bats emblem) */}
        <div className="hero-fan" aria-hidden="true">
          <div className="fan-card fc-left">
            <span className="fan-card-badge">Rare</span>
            <div className="fan-card-emblem">
              <CrossedBatsIcon size={44} />
            </div>
            <div className="fan-card-foot">
              <strong>Legends</strong>
              <small>2026 ODI</small>
            </div>
          </div>

          <div className="fan-card fc-center">
            <span className="fan-card-badge">Legend</span>
            <div className="fan-card-emblem">
              <CrossedBatsIcon size={50} />
            </div>
            <div className="fan-card-foot">
              <strong>Legends</strong>
              <small>2026 ODI DECK</small>
            </div>
          </div>

          <div className="fan-card fc-right">
            <span className="fan-card-badge">Epic</span>
            <div className="fan-card-emblem">
              <CrossedBatsIcon size={44} />
            </div>
            <div className="fan-card-foot">
              <strong>Trump Card</strong>
              <small>ODI EDITION</small>
            </div>
          </div>
        </div>
      </section>

      <section id="how-to" className="surface-card howto-strip" aria-labelledby="howto-title">
        <div>
          <p className="eyebrow">How to play</p>
          <h2 id="howto-title" style={{ margin: 0, fontSize: 20, fontWeight: 900 }}>Three steps to win the pot</h2>
        </div>
        <div className="howto-grid">
          <article className="howto-step">
            <span className="howto-num">1</span>
            <div>
              <strong>Inspect your top card</strong>
              <p>Review career ODI stats and overall rating while the opponent card stays hidden.</p>
            </div>
          </article>
          <article className="howto-step">
            <span className="howto-num">2</span>
            <div>
              <strong>Call your best stat</strong>
              <p>Higher wins most stats. Lower wins Bowling Average and Economy.</p>
            </div>
          </article>
          <article className="howto-step">
            <span className="howto-num">3</span>
            <div>
              <strong>Claim ties &amp; take the deck</strong>
              <p>Ties build the tie pot for the next winner. Collect every card to win the match.</p>
            </div>
          </article>
        </div>
      </section>
    </main>
  )
}
