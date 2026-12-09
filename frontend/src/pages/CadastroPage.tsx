import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../AuthContext';

export function CadastroPage() {
  const { entrar } = useAuth();
  const navigate = useNavigate();

  const [nome, setNome] = useState('');
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [confirmarSenha, setConfirmarSenha] = useState('');
  const [carregando, setCarregando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setErro(null);

    if (senha.length < 12) {
      setErro('A senha deve ter pelo menos 12 caracteres.');
      return;
    }
    if (senha !== confirmarSenha) {
      setErro('As senhas informadas não coincidem.');
      return;
    }

    setCarregando(true);
    try {
      await api.auth.cadastro(nome.trim(), email.trim(), senha);
      try {
        await entrar(email.trim(), senha);
        navigate('/turmas', { replace: true });
      } catch {
        navigate('/login', { replace: true, state: { cadastroSucesso: true } });
      }
    } catch (err) {
      if (err instanceof ApiError) {
        const camposMsg = Object.values(err.campos);
        setErro(camposMsg.length > 0 ? `${err.message}: ${camposMsg.join(', ')}` : err.message);
      } else {
        setErro('Não foi possível criar sua conta.');
      }
    } finally {
      setCarregando(false);
    }
  }

  return (
    <div className="auth-wrapper">
      <div className="auth-card">
        <h1 className="auth-title" style={{ marginBottom: 18 }}>
          Criar conta
        </h1>

        {erro && <div className="alert-error">{erro}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="cad-nome">
              Nome completo
            </label>
            <input
              id="cad-nome"
              type="text"
              className="form-input"
              placeholder="Ana Souza"
              value={nome}
              onChange={(e) => setNome(e.target.value)}
              maxLength={255}
              autoComplete="name"
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="cad-email">
              E-mail
            </label>
            <input
              id="cad-email"
              type="email"
              className="form-input"
              placeholder="seu@email.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              maxLength={255}
              autoComplete="email"
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="cad-senha">
              Senha
            </label>
            <input
              id="cad-senha"
              type="password"
              className="form-input"
              placeholder="••••••••••••"
              value={senha}
              onChange={(e) => setSenha(e.target.value)}
              minLength={12}
              maxLength={72}
              autoComplete="new-password"
              required
            />
            <div className="form-hint">Mínimo de 12 caracteres</div>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="cad-confirmar">
              Confirmar senha
            </label>
            <input
              id="cad-confirmar"
              type="password"
              className="form-input"
              placeholder="••••••••••••"
              value={confirmarSenha}
              onChange={(e) => setConfirmarSenha(e.target.value)}
              minLength={12}
              maxLength={72}
              autoComplete="new-password"
              required
            />
          </div>

          <div className="alert-info">
            Para criar turmas, um administrador precisa habilitar sua conta como professor.
          </div>

          <button type="submit" className="btn btn-primary btn-block" disabled={carregando}>
            {carregando ? 'Criando conta...' : 'Criar conta'}
          </button>
        </form>

        <div className="auth-footer">
          Já tem conta? <Link to="/login">Entrar</Link>
        </div>
      </div>
    </div>
  );
}
