import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api } from './api';
import type { PerfilUsuario } from './types';

interface AuthContextValue {
  usuario: PerfilUsuario | null;
  carregando: boolean;
  recarregarPerfil: () => Promise<PerfilUsuario | null>;
  entrar: (email: string, senha: string) => Promise<PerfilUsuario>;
  sair: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [usuario, setUsuario] = useState<PerfilUsuario | null>(null);
  const [carregando, setCarregando] = useState(true);

  const recarregarPerfil = useCallback(async () => {
    try {
      const me = await api.auth.me();
      setUsuario(me);
      return me;
    } catch {
      setUsuario(null);
      return null;
    }
  }, []);

  useEffect(() => {
    recarregarPerfil().finally(() => setCarregando(false));
  }, [recarregarPerfil]);

  const entrar = useCallback(async (email: string, senha: string) => {
    await api.auth.login(email, senha);
    const me = await api.auth.me();
    setUsuario(me);
    return me;
  }, []);

  const sair = useCallback(async () => {
    await api.auth.logout();
    setUsuario(null);
  }, []);

  return (
    <AuthContext.Provider value={{ usuario, carregando, recarregarPerfil, entrar, sair }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth deve ser utilizado dentro de AuthProvider');
  }
  return ctx;
}
