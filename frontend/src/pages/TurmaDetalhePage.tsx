import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../AuthContext';
import { formatBadgeDate, formatTimeRange, getInitials } from '../time';
import type { Disciplina, Encontro, PapelTurma, Participacao, Turma } from '../types';

type AbaTurma = 'visao-geral' | 'agenda' | 'participantes';
type FiltroAgenda = 'PROXIMOS' | 'PASSADOS';
type ModalVincularTipo = 'ALUNO' | 'MONITOR' | null;

const PAPEL_LABEL: Record<PapelTurma, string> = {
  PROFESSOR: 'Professor',
  MONITOR: 'Monitor',
  ALUNO: 'Aluno',
};

export function TurmaDetalhePage() {
  const { id } = useParams<{ id: string }>();
  const turmaId = Number(id);
  const { usuario } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();

  const abaParam = searchParams.get('tab');
  const abaAtiva: AbaTurma =
    abaParam === 'agenda' || abaParam === 'participantes' ? abaParam : 'visao-geral';

  const [turma, setTurma] = useState<Turma | null>(null);
  const [disciplina, setDisciplina] = useState<Disciplina | null>(null);
  const [participacoes, setParticipacoes] = useState<Participacao[]>([]);
  const [encontros, setEncontros] = useState<Encontro[]>([]);
  const [filtroAgenda, setFiltroAgenda] = useState<FiltroAgenda>('PROXIMOS');

  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);
  const [ativando, setAtivando] = useState(false);

  // Modal Vincular (T08b)
  const [modalTipo, setModalTipo] = useState<ModalVincularTipo>(null);
  const [emailVinculo, setEmailVinculo] = useState('');
  const [salvandoVinculo, setSalvandoVinculo] = useState(false);
  const [erroVinculo, setErroVinculo] = useState<string | null>(null);

  const selecionarAba = (aba: AbaTurma) => {
    if (aba === 'visao-geral') {
      setSearchParams({});
    } else {
      setSearchParams({ tab: aba });
    }
  };

  const carregarDados = useCallback(async () => {
    if (!turmaId || Number.isNaN(turmaId)) return;
    setCarregando(true);
    setErro(null);
    try {
      const [dadosTurma, listaPart, listaEnc] = await Promise.all([
        api.turmas.buscar(turmaId),
        api.participacoes.listar(turmaId),
        api.encontros.listarPorTurma(turmaId),
      ]);
      setTurma(dadosTurma);
      setParticipacoes(listaPart);
      setEncontros(listaEnc);

      try {
        const disc = await api.disciplinas.buscar(dadosTurma.disciplinaId);
        setDisciplina(disc);
      } catch {
        setDisciplina(null);
      }
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Não foi possível carregar a turma.');
    } finally {
      setCarregando(false);
    }
  }, [turmaId]);

  useEffect(() => {
    carregarDados();
  }, [carregarDados]);

  const meuPapel: PapelTurma = useMemo(() => {
    if (!usuario || !turma) return 'ALUNO';
    if (turma.professorResponsavelId === usuario.id) return 'PROFESSOR';
    const minha = participacoes.find((p) => p.usuarioId === usuario.id);
    return minha?.papel ?? 'ALUNO';
  }, [usuario, turma, participacoes]);

  const souResponsavel = Boolean(
    usuario && turma && turma.professorResponsavelId === usuario.id && meuPapel === 'PROFESSOR',
  );
  const possoAgendar =
    Boolean(turma && turma.status === 'ATIVA') &&
    (meuPapel === 'PROFESSOR' || meuPapel === 'MONITOR');

  const professores = useMemo(
    () => participacoes.filter((p) => p.papel === 'PROFESSOR'),
    [participacoes],
  );
  const monitores = useMemo(
    () => participacoes.filter((p) => p.papel === 'MONITOR'),
    [participacoes],
  );
  const alunos = useMemo(() => participacoes.filter((p) => p.papel === 'ALUNO'), [participacoes]);

  const agoraMs = Date.now();
  const proximosEncontros = useMemo(
    () => encontros.filter((e) => new Date(e.fim).getTime() >= agoraMs),
    [encontros, agoraMs],
  );
  const passadosEncontros = useMemo(
    () =>
      encontros
        .filter((e) => new Date(e.fim).getTime() < agoraMs)
        .slice()
        .reverse(),
    [encontros, agoraMs],
  );

  async function handleAtivarTurma() {
    if (!turma) return;
    setAtivando(true);
    setErro(null);
    try {
      const atualizada = await api.turmas.ativar(turma.id);
      setTurma(atualizada);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Não foi possível ativar a turma.');
    } finally {
      setAtivando(false);
    }
  }

  async function handleVincularSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!turma || !modalTipo) return;
    setErroVinculo(null);
    setSalvandoVinculo(true);
    try {
      const nova =
        modalTipo === 'ALUNO'
          ? await api.participacoes.vincularAlunoPorEmail(turma.id, emailVinculo.trim())
          : await api.participacoes.vincularMonitorPorEmail(turma.id, emailVinculo.trim());
      setParticipacoes((prev) => [...prev, nova]);
      setEmailVinculo('');
      setModalTipo(null);
    } catch (err) {
      setErroVinculo(err instanceof ApiError ? err.message : 'Erro ao vincular participante.');
    } finally {
      setSalvandoVinculo(false);
    }
  }

  function renderEncontroCard(enc: Encontro) {
    const tz = turma?.fusoHorario ?? 'America/Fortaleza';
    const { dia, mes } = formatBadgeDate(enc.inicio, tz);
    const intervalo = formatTimeRange(enc.inicio, enc.fim, tz);
    const localOuOnline = enc.modalidade === 'PRESENCIAL' ? enc.local : 'Online';

    return (
      <Link key={enc.id} to={`/encontros/${enc.id}`} className="encontro-card">
        <div className="encontro-left">
          <div className="date-box">
            <span className="date-box-day">{dia}</span>
            <span className="date-box-month">{mes}</span>
          </div>
          <div>
            <h3 className="encontro-title">{enc.titulo}</h3>
            <p className="encontro-sub">
              {intervalo}
              {localOuOnline ? ` · ${localOuOnline}` : ''}
            </p>
          </div>
        </div>

        <div className="badges-row">
          {enc.modalidade === 'PRESENCIAL' ? (
            <span className="badge badge-gray">Presencial</span>
          ) : (
            <span className="badge badge-blue">Online</span>
          )}
          <span className="badge badge-green">Agendado</span>
        </div>
      </Link>
    );
  }

  if (carregando) {
    return (
      <div className="page-container">
        <div className="empty-card">Carregando turma...</div>
      </div>
    );
  }

  if (erro && !turma) {
    return (
      <div className="page-container">
        <Link to="/turmas" className="back-link">
          ← Minhas turmas
        </Link>
        <div className="alert-error">{erro}</div>
      </div>
    );
  }

  if (!turma) return null;

  const listaAgendaAtual = filtroAgenda === 'PROXIMOS' ? proximosEncontros : passadosEncontros;

  return (
    <div className="page-container">
      <Link to="/turmas" className="back-link">
        ← Minhas turmas
      </Link>

      <div className="page-header-row" style={{ marginBottom: 8 }}>
        <div>
          <h1 className="page-title">{turma.titulo}</h1>
          {abaAtiva === 'visao-geral' && (
            <p className="page-subtitle">
              {disciplina ? `${disciplina.codigo} — ${disciplina.nome}` : `Disciplina #${turma.disciplinaId}`}
              {' · '}
              {turma.periodoLetivo}
              {' · '}
              {turma.fusoHorario}
            </p>
          )}
          <div className="badges-row" style={{ marginTop: 10 }}>
            {turma.status === 'ATIVA' ? (
              <span className="badge badge-green">Ativa</span>
            ) : (
              <span className="badge badge-yellow">Em preparação</span>
            )}
            <span className="badge badge-gray">{PAPEL_LABEL[meuPapel]}</span>
          </div>
        </div>

        <div>
          {souResponsavel && turma.status === 'EM_PREPARACAO' && (
            <button
              type="button"
              className="btn btn-primary"
              onClick={handleAtivarTurma}
              disabled={ativando}
            >
              {ativando ? 'Ativando...' : 'Ativar turma'}
            </button>
          )}
          {possoAgendar && abaAtiva === 'agenda' && (
            <Link to={`/turmas/${turma.id}/encontros/novo`} className="btn btn-primary">
              + Agendar encontro
            </Link>
          )}
        </div>
      </div>

      {erro && <div className="alert-error">{erro}</div>}

      <div className="tabs-bar" role="tablist">
        <button
          type="button"
          className={`tab-btn ${abaAtiva === 'visao-geral' ? 'active' : ''}`}
          onClick={() => selecionarAba('visao-geral')}
        >
          Visão geral
        </button>
        <button
          type="button"
          className={`tab-btn ${abaAtiva === 'agenda' ? 'active' : ''}`}
          onClick={() => selecionarAba('agenda')}
        >
          Agenda
        </button>
        <button
          type="button"
          className={`tab-btn ${abaAtiva === 'participantes' ? 'active' : ''}`}
          onClick={() => selecionarAba('participantes')}
        >
          Participantes
        </button>
      </div>

      {/* ===== T05: VISÃO GERAL ===== */}
      {abaAtiva === 'visao-geral' && (
        <div>
          {turma.status === 'EM_PREPARACAO' && souResponsavel && (
            <div className="banner-warning">
              <span>
                Turma em preparação — somente você vê esta turma. Vincule participantes e ative-a.
              </span>
              <button
                type="button"
                className="btn btn-outline btn-sm"
                onClick={() => selecionarAba('participantes')}
              >
                Vincular participantes
              </button>
            </div>
          )}

          <div className="stats-grid">
            <div className="stat-card">
              <div className="stat-value">{professores.length}</div>
              <div className="stat-label">
                {professores.length === 1 ? 'Professor' : 'Professores'}
              </div>
            </div>
            <div className="stat-card">
              <div className="stat-value">{monitores.length}</div>
              <div className="stat-label">Monitores</div>
            </div>
            <div className="stat-card">
              <div className="stat-value">{alunos.length}</div>
              <div className="stat-label">Alunos</div>
            </div>
          </div>

          <h2 className="section-title">Próximos encontros</h2>
          {proximosEncontros.length === 0 ? (
            <div className="empty-card">
              {turma.status === 'EM_PREPARACAO'
                ? 'Nenhum encontro agendado. Ative a turma para agendar encontros.'
                : 'Nenhum encontro agendado no momento.'}
            </div>
          ) : (
            <div className="encontros-list">{proximosEncontros.map(renderEncontroCard)}</div>
          )}
        </div>
      )}

      {/* ===== T06: AGENDA ===== */}
      {abaAtiva === 'agenda' && (
        <div>
          <div className="filter-toolbar">
            <div className="segmented">
              <button
                type="button"
                className={`segmented-btn ${filtroAgenda === 'PROXIMOS' ? 'active' : ''}`}
                onClick={() => setFiltroAgenda('PROXIMOS')}
              >
                Próximos
              </button>
              <button
                type="button"
                className={`segmented-btn ${filtroAgenda === 'PASSADOS' ? 'active' : ''}`}
                onClick={() => setFiltroAgenda('PASSADOS')}
              >
                Passados
              </button>
            </div>
          </div>

          {listaAgendaAtual.length === 0 ? (
            <div className="empty-card">
              {turma.status === 'EM_PREPARACAO'
                ? 'Nenhum encontro agendado. Ative a turma para agendar encontros.'
                : filtroAgenda === 'PROXIMOS'
                  ? 'Nenhum próximo encontro agendado.'
                  : 'Nenhum encontro passado registrado.'}
            </div>
          ) : (
            <div className="encontros-list">{listaAgendaAtual.map(renderEncontroCard)}</div>
          )}
        </div>
      )}

      {/* ===== T08: PARTICIPANTES ===== */}
      {abaAtiva === 'participantes' && (
        <div>
          <h2 className="section-title" style={{ marginTop: 4 }}>
            Professor responsável
          </h2>
          <div className="participants-list">
            {professores.map((prof) => {
              const nome = prof.usuarioNome || `Usuário #${prof.usuarioId}`;
              return (
                <div key={prof.id} className="participant-card">
                  <div className="participant-left">
                    <div className="avatar-circle">{getInitials(nome)}</div>
                    <div>
                      <div className="participant-name">{nome}</div>
                      {prof.usuarioEmail && (
                        <div className="participant-email">{prof.usuarioEmail}</div>
                      )}
                    </div>
                  </div>
                  <div className="badges-row">
                    <span className="badge badge-gray">Professor</span>
                  </div>
                </div>
              );
            })}
          </div>

          <div className="section-header-row">
            <h2 className="section-title">Monitores ({monitores.length})</h2>
            {souResponsavel && (
              <button
                type="button"
                className="btn btn-outline btn-sm"
                onClick={() => {
                  setErroVinculo(null);
                  setEmailVinculo('');
                  setModalTipo('MONITOR');
                }}
              >
                + Adicionar monitor
              </button>
            )}
          </div>
          {monitores.length === 0 ? (
            <div className="empty-card">Nenhum monitor vinculado a esta turma.</div>
          ) : (
            <div className="participants-list">
              {monitores.map((mon) => {
                const nome = mon.usuarioNome || `Usuário #${mon.usuarioId}`;
                return (
                  <div key={mon.id} className="participant-card">
                    <div className="participant-left">
                      <div className="avatar-circle">{getInitials(nome)}</div>
                      <div>
                        <div className="participant-name">{nome}</div>
                        {mon.usuarioEmail && (
                          <div className="participant-email">{mon.usuarioEmail}</div>
                        )}
                      </div>
                    </div>
                    <div className="badges-row">
                      <span className="badge badge-gray">Monitor</span>
                      <span className="badge badge-green">Ativa</span>
                    </div>
                  </div>
                );
              })}
            </div>
          )}

          <div className="section-header-row">
            <h2 className="section-title">Alunos ({alunos.length})</h2>
            {souResponsavel && (
              <button
                type="button"
                className="btn btn-outline btn-sm"
                onClick={() => {
                  setErroVinculo(null);
                  setEmailVinculo('');
                  setModalTipo('ALUNO');
                }}
              >
                + Adicionar aluno
              </button>
            )}
          </div>
          {alunos.length === 0 ? (
            <div className="empty-card">Nenhum aluno vinculado a esta turma.</div>
          ) : (
            <div className="participants-list">
              {alunos.map((alu) => {
                const nome = alu.usuarioNome || `Usuário #${alu.usuarioId}`;
                return (
                  <div key={alu.id} className="participant-card">
                    <div className="participant-left">
                      <div className="avatar-circle">{getInitials(nome)}</div>
                      <div>
                        <div className="participant-name">{nome}</div>
                        {alu.usuarioEmail && (
                          <div className="participant-email">{alu.usuarioEmail}</div>
                        )}
                      </div>
                    </div>
                    <div className="badges-row">
                      <span className="badge badge-gray">Aluno</span>
                      <span className="badge badge-green">Ativa</span>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* ===== T08b: MODAL VINCULAR ALUNO / MONITOR ===== */}
      {modalTipo && (
        <div
          className="modal-backdrop"
          onClick={() => {
            if (!salvandoVinculo) setModalTipo(null);
          }}
        >
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h2 className="modal-title">
              {modalTipo === 'ALUNO' ? 'Vincular aluno' : 'Vincular monitor'}
            </h2>

            {erroVinculo && <div className="alert-error">{erroVinculo}</div>}

            <form onSubmit={handleVincularSubmit}>
              <div className="form-group">
                <label className="form-label" htmlFor="vincular-email">
                  E-mail do usuário
                </label>
                <input
                  id="vincular-email"
                  type="email"
                  className="form-input"
                  placeholder="aluno@discente.ufma.br"
                  value={emailVinculo}
                  onChange={(e) => setEmailVinculo(e.target.value)}
                  autoFocus
                  required
                />
                <div className="form-hint">O usuário precisa já ter conta no sistema.</div>
              </div>

              <div className="form-actions">
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => setModalTipo(null)}
                  disabled={salvandoVinculo}
                >
                  Cancelar
                </button>
                <button type="submit" className="btn btn-primary" disabled={salvandoVinculo}>
                  {salvandoVinculo ? 'Vinculando...' : 'Vincular'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
