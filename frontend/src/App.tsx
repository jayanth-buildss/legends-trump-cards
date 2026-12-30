import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import './App.css'
import './styles/war-theme.css'
import HomePage from './features/home/HomePage'
import GameSetupPage from './features/game/GameSetupPage'
import MatchPage from './features/game/MatchPage'
import RoomCreatePage from './features/room/RoomCreatePage'
import RoomJoinPage from './features/room/RoomJoinPage'
import RoomLobbyPage from './features/room/RoomLobbyPage'
import CollectionPage from './features/collection/CollectionPage'
import { TopBar } from './features/shared/components/TopBar'

function App() {
  return (
    <BrowserRouter>
      <div className="app-frame">
        <TopBar />
        <div className="app-content">
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/game/setup" element={<GameSetupPage />} />
            <Route path="/game/:gameId" element={<MatchPage />} />
            <Route path="/room/create" element={<RoomCreatePage />} />
            <Route path="/room/join" element={<RoomJoinPage />} />
            <Route path="/room/join/:code" element={<RoomJoinPage />} />
            <Route path="/room/:code/lobby" element={<RoomLobbyPage />} />
            <Route path="/collection" element={<CollectionPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </div>
        <footer className="site-footer">
          <span>
            Built with <span className="footer-heart" aria-label="love">♥</span> by J — a boy who grew up loving cricket trump cards.
          </span>
          <span className="footer-sep" aria-hidden="true">·</span>
          <a
            href="https://github.com/jayanth-buildss/legends-trump-cards"
            target="_blank"
            rel="noopener noreferrer"
          >
            View source on GitHub
          </a>
        </footer>
      </div>
    </BrowserRouter>
  )
}

export default App
