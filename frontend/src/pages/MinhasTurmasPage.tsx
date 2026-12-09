import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../AuthContext';
import type { Disciplina, PapelTurma, Turma } from '../types';

type FiltroStatus = 'TODAS' | 'ATIVA' | 'EM_PREPARACAO';

const PAPEL_LABEL: Record<PapelTurma, string> = {
  PROFESSOR: 'Professor',
  MONITOR: 'Monitor',
  ALUNO: 'Aluno',
};

export function MinhasTurmasPage() {
  const { usuario } = useAuth();
  const [turmas, setTurmas] = useState<Turma[]>([]);
  const [disciplinasMap, setDisciplinasMap] = useState<Record<number, Disciplina>>({});
  const [papeisMap, setPapeisMap] = useState<Record<number, PapelTurma>>({});
  const [busca, setBusca] = useState('');
  const [filtroStatus, setFiltroStatus] = useState<FiltroStatus>('TODAS');
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    let ativo = true;

    async function carregar() {
      setCarregando(true);
      setErro(null);
      try {
        const [listaTurmas, listaDisciplinas] = await Promise.all([
          api.turmas.listar(),
          api.disciplinas.listar(),
        ]);

        if (!ativo) return;

        const mapDisc: Record<number, Disciplina> = {};
        for (const d of listaDisciplinas) {
          mapDisc[d.id] = d;
        }
        setDisciplinasMap(mapDisc);
        setTurmas(listaTurmas);

        if (usuario) {
          const novoPapeis: Record<number, PapelTurma> = {};
          const pendentes: Turma[] = [];

          for (const t of listaTurmas) {
            if (t.professorResponsavelId === usuario.id) {
              novoPapeis[t.id] = 'PROFESSOR';
            } else {
              pendentes.push(t);
            }
          }

          if (pendentes.length > 0) {
            const resultados = await Promise.allSettled(
              pendentes.map((t) => api.participacoes.listar(t.id)),
            );
            resultados.forEach((res, idx) => {
              const turma = pendentes[idx];
              if (res.status === 'fulfilled') {
                const minha = res.value.find((p) => p.usuarioId === usuario.id);
                if (minha) {
                  novoPapeis[turma.id] = minha.papel;
                }
              }
            });
          }

          if (ativo) {
            setPapeisMap(novoPapeis);
          }
        }
      } catch (err) {
        if (ativo) {
          setErro(err instanceof ApiError ? err.message : 'Erro ao carregar suas turmas.');
        }
      } finally {
        if (ativo) setCarregando(false);
      }
    }

    carregar();
    return () => {
      ativo = false;
    };
  }, [usuario]);

  const turmasFiltradas = useMemo(() => {
    const termo = busca.trim().toLowerCase();
    return turmas.filter((t) => {
      if (filtroStatus !== 'TODAS' && t.status !== filtroStatus) {
        return false;
      }
      if (!termo) return true;
      const disc = disciplinasMap[t.disciplinaId];
      const textoDisciplina = disc ? `${disc.codigo} ${disc.nome}`.toLowerCase() : '';
      return (
        t.titulo.toLowerCase().includes(termo) ||
        t.periodoLetivo.toLowerCase().includes(termo) ||
        textoDisciplina.includes(termo)
      );
    });
  }, [turmas, busca, filtroStatus, disciplinasMap]);

  return (
    <div className="page-container">
      <div className="page-header-row">
        <h1 className="page-title">Minhas turmas</h1>
        {usuario?.professorHabilitado && (
          <Link to="/turmas/nova" className="btn btn-primary">
            + Nova turma
          </Link>
        )}
      </div>

      <div className="filter-toolbar">
        <input
          type="search"
          className="form-input search-input"
          placeholder="Buscar por título ou disciplina"
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
        />

        <div className="segmented" role="tablist" aria-label="Filtrar turmas por status">
          <button
            type="button"
            className={`segmented-btn ${filtroStatus === 'TODAS' ? 'active' : ''}`}
            onClick={() => setFiltroStatus('TODAS')}
          >
            Todas
          </button>
          <button
            type="button"
            className={`segmented-btn ${filtroStatus === 'ATIVA' ? 'active' : ''}`}
            onClick={() => setFiltroStatus('ATIVA')}
          >
            Ativas
          </button>
          <button
            type="button"
            className={`segmented-btn ${filtroStatus === 'EM_PREPARACAO' ? 'active' : ''}`}
            onClick={() => setFiltroStatus('EM_PREPARACAO')}
          >
            Em preparação
          </button>
        </div>
      </div>

      {erro && <div className="alert-error">{erro}</div>}

      {carregando ? (
        <div className="empty-card">Carregando turmas...</div>
      ) : turmasFiltradas.length === 0 ? (
        <div className="empty-card">
          {turmas.length === 0
            ? usuario?.professorHabilitado
              ? 'Você ainda não participa de nenhuma turma. Clique em "+ Nova turma" para criar a primeira.'
              : 'Você ainda não está vinculado a nenhuma turma ativa.'
            : 'Nenhuma turma encontrada para o filtro selecionado.'}
        </div>
      ) : (
        <div className="turmas-grid">
          {turmasFiltradas.map((turma) => {
            const disc = disciplinasMap[turma.disciplinaId];
            const papel =
              papeisMap[turma.id] ??
              (turma.professorResponsavelId === usuario?.id ? 'PROFESSOR' : 'ALUNO');
            return (
              <Link key={turma.id} to={`/turmas/${turma.id}`} className="turma-card">
                <h2 className="turma-card-title">{turma.titulo}</h2>
                <p className="turma-card-meta">
                  {disc ? `${disc.codigo} · ${disc.nome}` : `Disciplina #${turma.disciplinaId}`}
                </p>
                <p className="turma-card-meta">{turma.periodoLetivo}</p>

                <div className="badges-row">
                  {turma.status === 'ATIVA' ? (
                    <span className="badge badge-green">Ativa</span>
                  ) : (
                    <span className="badge badge-yellow">Em preparação</span>
                  )}
                  <span className="badge badge-gray">{PAPEL_LABEL[papel]}</span>
                </div>
              </Link>
            );
          })}
        </div>
      )}
    </div>
  );
}
