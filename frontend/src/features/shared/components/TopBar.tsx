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
              <path d="M16 3L27 8V17C27 23.2 22.3 27.6 16 29C9.7 27.6 5 23.2 5 17V8L16 3Z" stroke="#f5cb6c" strokeWidth="1.9" fill="#182742" />
              <path d="M11 21L21 10" stroke="#fde68a" strokeWidth="2.3" strokeLinecap="round" />
              <circle cx="20.5" cy="19.5" r="2.4" fill="#f97316" />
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
