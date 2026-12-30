import { NavLink, useLocation, useNavigate } from 'react-router-dom'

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
            <svg viewBox="0 0 32 32" width="22" height="22" fill="none">
              <rect x="4" y="3" width="24" height="26" rx="5" fill="#0d9488" />
              <rect x="7" y="6" width="18" height="20" rx="3" stroke="#e6fffb" strokeWidth="1.5" />
              <path d="M12 21L20 11" stroke="#fff" strokeWidth="2.4" strokeLinecap="round" />
              <circle cx="20.5" cy="19.5" r="2.6" fill="#fde047" />
            </svg>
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
