import { NavLink, Outlet } from 'react-router-dom';

function Layout() {
  return (
    <div className="app-shell">
      <header className="app-header">
        <div className="app-header__inner">
          <NavLink to="/" className="brand" aria-label="KrishiSaarthi home">
            <span className="brand__mark" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="none">
                <path d="M20 4C10 4 4 9 4 17c0 2 .5 3.5 1.5 4.5C6 14 11 8 20 4Z" fill="currentColor" />
                <path d="M4 20C7 15 12 11 18 9" stroke="#fff" strokeWidth="2" strokeLinecap="round" />
              </svg>
            </span>
            <span>KrishiSaarthi</span>
          </NavLink>

          <nav className="app-nav" aria-label="Main">
            <NavLink to="/" end>
              Chat
            </NavLink>
          </nav>
        </div>
      </header>

      <main className="app-main">
        <Outlet />
      </main>

      <footer className="app-footer">
        For agricultural guidance only. Follow local recommendations and official advisories.
      </footer>
    </div>
  );
}

export default Layout;