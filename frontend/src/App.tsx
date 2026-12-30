import './App.css'

function App() {
  return (
    <main className="home">
      <section className="hero-card" aria-labelledby="game-title">
        <p className="eyebrow">Cricket trump cards</p>
        <h1 id="game-title">Legends</h1>
        <p className="subtitle">Choose your match and build the winning streak.</p>
      </section>

      <nav className="game-actions" aria-label="Game options">
        <button type="button" className="primary-action">Play vs Computer</button>
        <button type="button" className="secondary-action">Play with Friend</button>
      </nav>

      <section className="quick-links" aria-label="More options">
        <button type="button">Join Room</button>
        <button type="button">Collection</button>
        <button type="button">How to Play</button>
      </section>
    </main>
  )
}

export default App
