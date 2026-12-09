import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, ApiError } from '../api';
import { zonedDateTimeToInstantIso } from '../time';
import type { ModalidadeEncontro, Turma } from '../types';

export function AgendarEncontroPage() {
  const { id } = useParams<{ id: string }>();
  const turmaId = Number(id);
  const navigate = useNavigate();

  const [turma, setTurma] = useState<Turma | null>(null);
  const [titulo, setTitulo] = useState('');
  const [descricao, setDescricao] = useState('');
  const [data, setData] = useState(() => {
    const hoje = new Date();
    const yyyy = hoje.getFullYear();
    const mm = String(hoje.getMonth() + 1).padStart(2, '0');
    const dd = String(hoje.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  });
  const [inicioHora, setInicioHora] = useState('10:00');
  const [fimHora, setFimHora] = useState('11:00');
  const [modalidade, setModalidade] = useState<ModalidadeEncontro>('PRESENCIAL');
  const [local, setLocal] = useState('');
  const [link, setLink] = useState('');

  const [salvando, setSalvando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    if (!turmaId || Number.isNaN(turmaId)) return;
    api.turmas
      .buscar(turmaId)
      .then((t) => setTurma(t))
      .catch((err) => {
        setErro(err instanceof ApiError ? err.message : 'Não foi possível carregar a turma.');
      });
  }, [turmaId]);

  const fuso = turma?.fusoHorario ?? 'America/Fortaleza';

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setErro(null);

    const inicioIso = zonedDateTimeToInstantIso(data, inicioHora, fuso);
    const fimIso = zonedDateTimeToInstantIso(data, fimHora, fuso);

    if (new Date(inicioIso).getTime() >= new Date(fimIso).getTime()) {
      setErro('O horário de início deve ser anterior ao horário de fim.');
      return;
    }

    if (modalidade === 'PRESENCIAL' && !local.trim()) {
      setErro('Informe o local do encontro presencial.');
      return;
    }

    if (modalidade === 'ONLINE' && !link.trim()) {
      setErro('Informe o link da reunião online (HTTP ou HTTPS).');
      return;
    }

    setSalvando(true);
    try {
      await api.encontros.agendar(turmaId, {
        titulo: titulo.trim(),
        descricao: descricao.trim() ? descricao.trim() : null,
        inicio: inicioIso,
        fim: fimIso,
        modalidade,
        local: modalidade === 'PRESENCIAL' ? local.trim() : null,
        link: modalidade === 'ONLINE' ? link.trim() : null,
      });
      navigate(`/turmas/${turmaId}?tab=agenda`);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Não foi possível agendar o encontro.');
    } finally {
      setSalvando(false);
    }
  }

  return (
    <div className="page-narrow">
      <Link to={`/turmas/${turmaId}?tab=agenda`} className="back-link">
        ← Agenda
      </Link>
      <h1 className="page-title" style={{ marginBottom: 18 }}>
        Agendar encontro
      </h1>

      <div className="card">
        {erro && <div className="alert-error">{erro}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="enc-titulo">
              Título
            </label>
            <input
              id="enc-titulo"
              type="text"
              className="form-input"
              placeholder="Ex.: Revisão de Algoritmos"
              value={titulo}
              onChange={(e) => setTitulo(e.target.value)}
              maxLength={255}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="enc-descricao">
              Descrição
            </label>
            <textarea
              id="enc-descricao"
              className="form-textarea"
              placeholder="Opcional"
              value={descricao}
              onChange={(e) => setDescricao(e.target.value)}
              maxLength={4000}
            />
            <div className="form-hint">{descricao.length}/4000</div>
          </div>

          <div className="form-group">
            <div className="form-row-3">
              <div>
                <label className="form-label" htmlFor="enc-data">
                  Data
                </label>
                <input
                  id="enc-data"
                  type="date"
                  className="form-input"
                  value={data}
                  onChange={(e) => setData(e.target.value)}
                  required
                />
              </div>
              <div>
                <label className="form-label" htmlFor="enc-inicio">
                  Início
                </label>
                <input
                  id="enc-inicio"
                  type="time"
                  className="form-input"
                  value={inicioHora}
                  onChange={(e) => setInicioHora(e.target.value)}
                  required
                />
              </div>
              <div>
                <label className="form-label" htmlFor="enc-fim">
                  Fim
                </label>
                <input
                  id="enc-fim"
                  type="time"
                  className="form-input"
                  value={fimHora}
                  onChange={(e) => setFimHora(e.target.value)}
                  required
                />
              </div>
            </div>
            <div className="form-hint">Horário no fuso da turma: {fuso}</div>
          </div>

          <div className="form-group">
            <span className="form-label">Modalidade</span>
            <div className="segmented">
              <button
                type="button"
                className={`segmented-btn ${modalidade === 'PRESENCIAL' ? 'active' : ''}`}
                onClick={() => setModalidade('PRESENCIAL')}
              >
                Presencial
              </button>
              <button
                type="button"
                className={`segmented-btn ${modalidade === 'ONLINE' ? 'active' : ''}`}
                onClick={() => setModalidade('ONLINE')}
              >
                Online
              </button>
            </div>
          </div>

          {modalidade === 'PRESENCIAL' ? (
            <div className="form-group">
              <label className="form-label" htmlFor="enc-local">
                Local
              </label>
              <input
                id="enc-local"
                type="text"
                className="form-input"
                placeholder="Ex.: Sala 10"
                value={local}
                onChange={(e) => setLocal(e.target.value)}
                maxLength={255}
                required
              />
            </div>
          ) : (
            <div className="form-group">
              <label className="form-label" htmlFor="enc-link">
                Link da reunião
              </label>
              <input
                id="enc-link"
                type="url"
                className="form-input"
                placeholder="https://meet.google.com/..."
                value={link}
                onChange={(e) => setLink(e.target.value)}
                maxLength={255}
                required
              />
            </div>
          )}

          <div className="form-actions">
            <Link to={`/turmas/${turmaId}?tab=agenda`} className="btn btn-outline">
              Cancelar
            </Link>
            <button type="submit" className="btn btn-primary" disabled={salvando}>
              {salvando ? 'Agendando...' : 'Agendar'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
