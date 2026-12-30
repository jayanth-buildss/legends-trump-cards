import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import './App.css'
import HomePage from './features/home/HomePage'
import GameSetupPage from './features/game/GameSetupPage'
import MatchPage from './features/game/MatchPage'
import RoomCreatePage from './features/room/RoomCreatePage'
import RoomJoinPage from './features/room/RoomJoinPage'
import RoomLobbyPage from './features/room/RoomLobbyPage'
import CollectionPage from './features/collection/CollectionPage'

function App() {
  return (
    <BrowserRouter>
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
    </BrowserRouter>
  )
}

export default App
