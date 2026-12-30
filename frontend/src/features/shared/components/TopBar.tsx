import { NavLink, useLocation, useNavigate } from 'react-router-dom'
import { CrossedBatsIcon } from '../../game/components/BattlefieldDecor'

export function TopBar() {
  const navigate = useNavigate()
  const { pathname } = useLocation()

  const isPlay = pathname.startsWith('/game')
  const isRoom = pathname.startsWith('/room')
  const isCollection = pathname.startsWith('/collection')

  function goHowTo() {
    if (pathname === '/') {
      document.getElementById('how-to')?.scrollIntoView({ behavior: 'smooth' })
    } else {
      navigate('/#how-to')
    }
  }

  return (
    <header className="topbar">
      <div className="topbar-inner">
        <button type="button" className="brand-link" onClick={() => navigate('/')} aria-label="Legends Trump Cards Home">
          <span className="brand-mark" aria-hidden="true">
            <CrossedBatsIcon size={24} />
          </span>
          <span className="brand-text">
            <strong>LEGENDS</strong>
            <small>TRUMP CARDS</small>
          </span>
        </button>

        <nav className="topbar-nav" aria-label="Primary navigation">
          <NavLink to="/" end className={({ isActive }) => `nav-tab ${isActive ? 'is-active' : ''}`}>
            Home
          </NavLink>
          <NavLink to="/game/setup" className={() => `nav-tab ${isPlay ? 'is-active' : ''}`}>
            Play
          </NavLink>
          <NavLink to="/collection" className={() => `nav-tab ${isCollection ? 'is-active' : ''}`}>
            Collection
          </NavLink>
          <NavLink to="/room/create" className={() => `nav-tab ${isRoom ? 'is-active' : ''}`}>
            Friend Room
          </NavLink>
          <button type="button" className="nav-tab nav-tab-btn" onClick={goHowTo}>
            How to Play
          </button>
        </nav>
      </div>
    </header>
  )
}
