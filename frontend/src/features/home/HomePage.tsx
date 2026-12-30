import { useEffect } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'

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
            Call your strongest ODI career stat, reveal the opponent card, and claim the pot across Legend Core and Era Stars decks.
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

        {/* Purely decorative vector card fan — no invented player ratings or stats */}
        <div className="hero-fan" aria-hidden="true">
          <div className="fan-card fc-left">
            <span className="fan-card-badge">Rare</span>
            <div className="fan-card-emblem">
              <svg viewBox="0 0 48 48" width="38" height="38" fill="none">
                <path d="M24 4L42 12V25C42 35.5 34.4 42.2 24 45C13.6 42.2 6 35.5 6 25V12L24 4Z" stroke="currentColor" strokeWidth="2.5" />
                <path d="M16 32L31 14" stroke="#fff" strokeWidth="3" strokeLinecap="round" />
              </svg>
            </div>
            <div className="fan-card-foot">
              <strong>Legend Core</strong>
              <small>ODI EDITION</small>
            </div>
          </div>

          <div className="fan-card fc-center">
            <span className="fan-card-badge">Legend</span>
            <div className="fan-card-emblem">
              <svg viewBox="0 0 48 48" width="42" height="42" fill="none">
                <circle cx="24" cy="24" r="16" stroke="#fde047" strokeWidth="2.5" />
                <path d="M16 31L30 15" stroke="#fff" strokeWidth="3.2" strokeLinecap="round" />
                <circle cx="31" cy="30" r="4" fill="#fde047" />
              </svg>
            </div>
            <div className="fan-card-foot">
              <strong>Legends</strong>
              <small>2026 ODI DECK</small>
            </div>
          </div>

          <div className="fan-card fc-right">
            <span className="fan-card-badge">Epic</span>
            <div className="fan-card-emblem">
              <svg viewBox="0 0 48 48" width="38" height="38" fill="none">
                <polygon points="24,6 29,18 42,19 32,27 35,40 24,33 13,40 16,27 6,19 19,18" stroke="#e9d5ff" strokeWidth="2.3" />
              </svg>
            </div>
            <div className="fan-card-foot">
              <strong>Era Stars</strong>
              <small>ALL ERAS</small>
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
