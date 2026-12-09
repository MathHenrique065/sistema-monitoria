import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../AuthContext';

export function Layout() {
  const { usuario, sair } = useAuth();
  const [menuAberto, setMenuAberto] = useState(false);
  const menuRef = useRef<HTMLDivElement>(null);
  const navigate = useNavigate();
  const location = useLocation();

  useEffect(() => {
    setMenuAberto(false);
  }, [location.pathname]);

  useEffect(() => {
    function aoClicarFora(e: MouseEvent) {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        setMenuAberto(false);
      }
    }
    document.addEventListener('mousedown', aoClicarFora);
    return () => document.removeEventListener('mousedown', aoClicarFora);
  }, []);

  const isTurmasContext =
    location.pathname.startsWith('/turmas') || location.pathname.startsWith('/encontros');

  async function handleSair() {
    await sair();
    navigate('/login', { replace: true });
  }

  return (
    <div>
      <header className="navbar">
        <div className="navbar-inner">
          <div className="navbar-left">
            <Link to="/turmas" className="navbar-brand">
              Monitoria
            </Link>
            <nav className="navbar-links">
              <NavLink
                to="/turmas"
                className={() => `navbar-link ${isTurmasContext ? 'active' : ''}`}
              >
                Minhas turmas
              </NavLink>
              <NavLink
                to="/disciplinas"
                className={({ isActive }) => `navbar-link ${isActive ? 'active' : ''}`}
              >
                Disciplinas
              </NavLink>
              {usuario?.administrador && (
                <NavLink
                  to="/admin/usuarios"
                  className={({ isActive }) => `navbar-link ${isActive ? 'active' : ''}`}
                >
                  Administração
                </NavLink>
              )}
            </nav>
          </div>

          {usuario && (
            <div className="user-menu-wrapper" ref={menuRef}>
              <button
                type="button"
                className="user-menu-trigger"
                onClick={() => setMenuAberto((prev) => !prev)}
              >
                <span>{usuario.nome}</span>
                <span style={{ fontSize: 11 }}>▾</span>
              </button>

              {menuAberto && (
                <div className="user-dropdown">
                  <div className="user-dropdown-header">
                    <div className="user-dropdown-name">{usuario.nome}</div>
                    <div className="user-dropdown-email">{usuario.email}</div>
                    <div className="user-dropdown-badges">
                      {usuario.administrador && (
                        <span className="badge badge-blue">Administrador</span>
                      )}
                      {usuario.professorHabilitado && (
                        <span className="badge badge-green">Professor habilitado</span>
                      )}
                      {!usuario.administrador && !usuario.professorHabilitado && (
                        <span className="badge badge-gray">Conta padrão</span>
                      )}
                    </div>
                  </div>
                  <button type="button" className="user-dropdown-item" onClick={handleSair}>
                    Sair da conta
                  </button>
                </div>
              )}
            </div>
          )}
        </div>
      </header>

      <main>
        <Outlet />
      </main>
    </div>
  );
}
