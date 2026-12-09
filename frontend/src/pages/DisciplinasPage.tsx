import { useEffect, useMemo, useState } from 'react';
import { api, ApiError } from '../api';
import { useAuth } from '../AuthContext';
import { NovaDisciplinaModal } from '../components/NovaDisciplinaModal';
import type { Disciplina } from '../types';

export function DisciplinasPage() {
  const { usuario } = useAuth();
  const [disciplinas, setDisciplinas] = useState<Disciplina[]>([]);
  const [busca, setBusca] = useState('');
  const [modalAberto, setModalAberto] = useState(false);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    let ativo = true;
    setCarregando(true);
    api.disciplinas
      .listar()
      .then((lista) => {
        if (ativo) setDisciplinas(lista);
      })
      .catch((err) => {
        if (ativo) {
          setErro(err instanceof ApiError ? err.message : 'Erro ao carregar disciplinas.');
        }
      })
      .finally(() => {
        if (ativo) setCarregando(false);
      });
    return () => {
      ativo = false;
    };
  }, []);

  const filtradas = useMemo(() => {
    const termo = busca.trim().toLowerCase();
    if (!termo) return disciplinas;
    return disciplinas.filter(
      (d) =>
        d.codigo.toLowerCase().includes(termo) || d.nome.toLowerCase().includes(termo),
    );
  }, [disciplinas, busca]);

  return (
    <div className="page-container">
      <div className="page-header-row">
        <h1 className="page-title">Disciplinas</h1>
        {usuario?.professorHabilitado && (
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => setModalAberto(true)}
          >
            + Nova disciplina
          </button>
        )}
      </div>

      <div className="filter-toolbar">
        <input
          type="search"
          className="form-input search-input"
          placeholder="Buscar por código ou nome"
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
        />
      </div>

      {erro && <div className="alert-error">{erro}</div>}

      {carregando ? (
        <div className="empty-card">Carregando disciplinas...</div>
      ) : filtradas.length === 0 ? (
        <div className="empty-card">
          {disciplinas.length === 0
            ? 'Nenhuma disciplina cadastrada ainda.'
            : 'Nenhuma disciplina encontrada para a busca informada.'}
        </div>
      ) : (
        <div className="table-card">
          <table className="data-table">
            <thead>
              <tr>
                <th style={{ width: '28%' }}>Código</th>
                <th>Nome</th>
              </tr>
            </thead>
            <tbody>
              {filtradas.map((d) => (
                <tr key={d.id}>
                  <td>{d.codigo}</td>
                  <td>{d.nome}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <NovaDisciplinaModal
        aberto={modalAberto}
        aoFechar={() => setModalAberto(false)}
        aoCriar={(nova) => {
          setDisciplinas((prev) => [...prev, nova]);
          setModalAberto(false);
        }}
      />
    </div>
  );
}
