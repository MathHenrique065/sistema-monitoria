import { useEffect, useMemo, useState } from 'react';
import { api, ApiError } from '../api';
import { useAuth } from '../AuthContext';
import type { UsuarioItem } from '../types';

type FiltroUsuarios = 'TODOS' | 'PROFESSORES' | 'NAO_HABILITADOS';

export function AdminUsuariosPage() {
  const { usuario: usuarioLogado, recarregarPerfil } = useAuth();
  const [usuarios, setUsuarios] = useState<UsuarioItem[]>([]);
  const [busca, setBusca] = useState('');
  const [filtro, setFiltro] = useState<FiltroUsuarios>('TODOS');
  const [habilitandoId, setHabilitandoId] = useState<number | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    let ativo = true;
    setCarregando(true);
    api.usuarios
      .listar()
      .then((lista) => {
        if (ativo) setUsuarios(lista);
      })
      .catch((err) => {
        if (ativo) {
          setErro(err instanceof ApiError ? err.message : 'Erro ao listar usuários.');
        }
      })
      .finally(() => {
        if (ativo) setCarregando(false);
      });
    return () => {
      ativo = false;
    };
  }, []);

  async function handleHabilitar(id: number) {
    setErro(null);
    setHabilitandoId(id);
    try {
      const atualizado = await api.usuarios.habilitarProfessor(id);
      setUsuarios((prev) => prev.map((u) => (u.id === id ? atualizado : u)));
      if (usuarioLogado?.id === id) {
        await recarregarPerfil();
      }
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Não foi possível habilitar o usuário.');
    } finally {
      setHabilitandoId(null);
    }
  }

  const filtrados = useMemo(() => {
    const termo = busca.trim().toLowerCase();
    return usuarios.filter((u) => {
      if (filtro === 'PROFESSORES' && !u.professorHabilitado) return false;
      if (filtro === 'NAO_HABILITADOS' && u.professorHabilitado) return false;
      if (!termo) return true;
      return (
        u.nome.toLowerCase().includes(termo) ||
        u.email.toLowerCase().includes(termo) ||
        String(u.id).includes(termo)
      );
    });
  }, [usuarios, busca, filtro]);

  return (
    <div className="page-container">
      <div className="page-header-row">
        <h1 className="page-title">Usuários</h1>
      </div>

      <div className="filter-toolbar">
        <input
          type="search"
          className="form-input search-input"
          placeholder="Buscar por nome ou e-mail"
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
        />

        <div className="segmented">
          <button
            type="button"
            className={`segmented-btn ${filtro === 'TODOS' ? 'active' : ''}`}
            onClick={() => setFiltro('TODOS')}
          >
            Todos
          </button>
          <button
            type="button"
            className={`segmented-btn ${filtro === 'PROFESSORES' ? 'active' : ''}`}
            onClick={() => setFiltro('PROFESSORES')}
          >
            Professores
          </button>
          <button
            type="button"
            className={`segmented-btn ${filtro === 'NAO_HABILITADOS' ? 'active' : ''}`}
            onClick={() => setFiltro('NAO_HABILITADOS')}
          >
            Não habilitados
          </button>
        </div>
      </div>

      {erro && <div className="alert-error">{erro}</div>}

      {carregando ? (
        <div className="empty-card">Carregando usuários...</div>
      ) : filtrados.length === 0 ? (
        <div className="empty-card">Nenhum usuário encontrado para o filtro selecionado.</div>
      ) : (
        <div className="table-card">
          <table className="data-table">
            <thead>
              <tr>
                <th style={{ width: '7%' }}>ID</th>
                <th style={{ width: '24%' }}>Nome</th>
                <th style={{ width: '32%' }}>E-mail</th>
                <th style={{ width: '18%' }}>Professor habilitado</th>
                <th>Ações</th>
              </tr>
            </thead>
            <tbody>
              {filtrados.map((u) => (
                <tr key={u.id}>
                  <td>{u.id}</td>
                  <td>{u.nome}</td>
                  <td>{u.email}</td>
                  <td>
                    {u.professorHabilitado ? (
                      <span className="badge badge-green">Sim</span>
                    ) : (
                      <span className="badge badge-gray">Não</span>
                    )}
                  </td>
                  <td>
                    {!u.professorHabilitado && (
                      <button
                        type="button"
                        className="btn btn-outline btn-sm"
                        disabled={habilitandoId === u.id}
                        onClick={() => handleHabilitar(u.id)}
                      >
                        {habilitandoId === u.id ? 'Habilitando...' : 'Habilitar como professor'}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
