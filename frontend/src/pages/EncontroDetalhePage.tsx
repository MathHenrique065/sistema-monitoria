import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api, ApiError } from '../api';
import { formatEncontroDateTimeLong } from '../time';
import type { Encontro, Turma } from '../types';

export function EncontroDetalhePage() {
  const { id } = useParams<{ id: string }>();
  const encontroId = Number(id);

  const [encontro, setEncontro] = useState<Encontro | null>(null);
  const [turma, setTurma] = useState<Turma | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    let ativo = true;
    async function carregar() {
      if (!encontroId || Number.isNaN(encontroId)) return;
      setCarregando(true);
      setErro(null);
      try {
        const enc = await api.encontros.buscar(encontroId);
        if (!ativo) return;
        setEncontro(enc);

        const t = await api.turmas.buscar(enc.turmaId);
        if (!ativo) return;
        setTurma(t);
      } catch (err) {
        if (ativo) {
          setErro(err instanceof ApiError ? err.message : 'Não foi possível carregar o encontro.');
        }
      } finally {
        if (ativo) setCarregando(false);
      }
    }
    carregar();
    return () => {
      ativo = false;
    };
  }, [encontroId]);

  if (carregando) {
    return (
      <div className="page-detail">
        <div className="empty-card">Carregando detalhes do encontro...</div>
      </div>
    );
  }

  if (erro || !encontro) {
    return (
      <div className="page-detail">
        <Link to="/turmas" className="back-link">
          ← Minhas turmas
        </Link>
        <div className="alert-error">{erro || 'Encontro não encontrado.'}</div>
      </div>
    );
  }

  const fuso = turma?.fusoHorario ?? 'America/Fortaleza';
  const dataHorarioTexto = formatEncontroDateTimeLong(encontro.inicio, encontro.fim, fuso);
  const modalidadeTexto =
    encontro.modalidade === 'ONLINE'
      ? 'Online'
      : encontro.local
        ? `Presencial · ${encontro.local}`
        : 'Presencial';

  return (
    <div className="page-detail">
      <Link to={`/turmas/${encontro.turmaId}?tab=agenda`} className="back-link">
        ← Agenda
      </Link>

      <div className="page-header-row" style={{ alignItems: 'center', marginBottom: 14 }}>
        <h1 className="page-title">{encontro.titulo}</h1>
        <span className="badge badge-green">Agendado</span>
      </div>

      <div className="detail-info-grid">
        <div className="detail-info-card">
          <div className="detail-info-label">Data e horário</div>
          <div className="detail-info-value">{dataHorarioTexto}</div>
        </div>
        <div className="detail-info-card">
          <div className="detail-info-label">Modalidade</div>
          <div className="detail-info-value">{modalidadeTexto}</div>
        </div>
      </div>

      {encontro.modalidade === 'ONLINE' && encontro.link && (
        <div>
          <a
            href={encontro.link}
            target="_blank"
            rel="noopener noreferrer"
            className="btn btn-primary"
          >
            Entrar na reunião
          </a>
        </div>
      )}

      <div className="detail-description-card">
        <h2 className="detail-description-title">Descrição</h2>
        <p className="detail-description-body">
          {encontro.descricao && encontro.descricao.trim().length > 0
            ? encontro.descricao
            : 'Nenhuma descrição informada.'}
        </p>
      </div>

      <div className="detail-footer-meta">
        Agendado por {encontro.criadorNome || `Usuário #${encontro.criadorId}`}
        {' · Turma: '}
        <Link to={`/turmas/${encontro.turmaId}`} style={{ fontWeight: 600 }}>
          {turma ? turma.titulo : `#${encontro.turmaId}`}
        </Link>
      </div>
    </div>
  );
}
