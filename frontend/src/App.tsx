import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './AuthContext';
import { Layout } from './components/Layout';
import { AdminUsuariosPage } from './pages/AdminUsuariosPage';
import { AgendarEncontroPage } from './pages/AgendarEncontroPage';
import { CadastroPage } from './pages/CadastroPage';
import { DisciplinasPage } from './pages/DisciplinasPage';
import { EncontroDetalhePage } from './pages/EncontroDetalhePage';
import { LoginPage } from './pages/LoginPage';
import { MinhasTurmasPage } from './pages/MinhasTurmasPage';
import { NovaTurmaPage } from './pages/NovaTurmaPage';
import { TurmaDetalhePage } from './pages/TurmaDetalhePage';

function RequireAuth({ children }: { children: React.ReactElement }) {
  const { usuario, carregando } = useAuth();
  if (carregando) {
    return (
      <div className="auth-wrapper">
        <div className="empty-card">Carregando sessão...</div>
      </div>
    );
  }
  if (!usuario) {
    return <Navigate to="/login" replace />;
  }
  return children;
}

function RequireAdmin({ children }: { children: React.ReactElement }) {
  const { usuario, carregando } = useAuth();
  if (carregando) return null;
  if (!usuario) return <Navigate to="/login" replace />;
  if (!usuario.administrador) return <Navigate to="/turmas" replace />;
  return children;
}

function PublicOnly({ children }: { children: React.ReactElement }) {
  const { usuario, carregando } = useAuth();
  if (carregando) {
    return (
      <div className="auth-wrapper">
        <div className="empty-card">Carregando...</div>
      </div>
    );
  }
  if (usuario) {
    return <Navigate to="/turmas" replace />;
  }
  return children;
}

export function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route
            path="/login"
            element={
              <PublicOnly>
                <LoginPage />
              </PublicOnly>
            }
          />
          <Route
            path="/cadastro"
            element={
              <PublicOnly>
                <CadastroPage />
              </PublicOnly>
            }
          />

          <Route
            element={
              <RequireAuth>
                <Layout />
              </RequireAuth>
            }
          >
            <Route path="/turmas" element={<MinhasTurmasPage />} />
            <Route path="/turmas/nova" element={<NovaTurmaPage />} />
            <Route path="/turmas/:id" element={<TurmaDetalhePage />} />
            <Route path="/turmas/:id/encontros/novo" element={<AgendarEncontroPage />} />
            <Route path="/encontros/:id" element={<EncontroDetalhePage />} />
            <Route path="/disciplinas" element={<DisciplinasPage />} />
            <Route
              path="/admin/usuarios"
              element={
                <RequireAdmin>
                  <AdminUsuariosPage />
                </RequireAdmin>
              }
            />
          </Route>

          <Route path="*" element={<Navigate to="/turmas" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
