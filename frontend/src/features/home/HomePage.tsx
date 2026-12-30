import { useNavigate } from 'react-router-dom'

export default function HomePage() {
  const navigate = useNavigate()
  return (
    <main className="home">
      <section className="hero-card" aria-labelledby="game-title">
        <p className="eyebrow">Cricket trump cards</p>
        <h1 id="game-title">Legends</h1>
        <p className="subtitle">Choose your match and build the winning streak.</p>
      </section>
      <nav className="game-actions" aria-label="Game options">
        <button type="button" className="primary-action" onClick={() => navigate('/game/setup')}>Play vs Computer</button>
        <button type="button" className="secondary-action" onClick={() => navigate('/room/create')}>Play with Friend</button>
      </nav>
      <section className="quick-links" aria-label="More options">
        <button type="button" onClick={() => navigate('/room/join')}>Join Room</button>
        <button type="button" onClick={() => navigate('/collection')}>Collection</button>
        <button type="button" onClick={() => document.getElementById('how-to')?.scrollIntoView()}>How to Play</button>
      </section>
      <section id="how-to" className="how-to">
        <strong>How to play</strong>
        <p>Choose a stat before the reveal. The stronger card wins the round and takes the pot.</p>
      </section>
    </main>
  )
}
