import React, { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, ApiError } from '../api';
import { NovaDisciplinaModal } from '../components/NovaDisciplinaModal';
import { FUSOS_COMUNS } from '../time';
import type { Disciplina } from '../types';

export function NovaTurmaPage() {
  const navigate = useNavigate();

  const [disciplinas, setDisciplinas] = useState<Disciplina[]>([]);
  const [titulo, setTitulo] = useState('');
  const [disciplinaId, setDisciplinaId] = useState<string>('');
  const [periodoLetivo, setPeriodoLetivo] = useState('2026.2');
  const [fusoHorario, setFusoHorario] = useState('America/Fortaleza');
  const [modalDisciplina, setModalDisciplina] = useState(false);
  const [salvando, setSalvando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    api.disciplinas
      .listar()
      .then((lista) => setDisciplinas(lista))
      .catch(() => {});
  }, []);

  const opcoesFuso = useMemo(() => {
    const tzLocal = Intl.DateTimeFormat().resolvedOptions().timeZone;
    if (tzLocal && !FUSOS_COMUNS.includes(tzLocal)) {
      return [tzLocal, ...FUSOS_COMUNS];
    }
    return FUSOS_COMUNS;
  }, []);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setErro(null);
    if (!disciplinaId) {
      setErro('Selecione uma disciplina.');
      return;
    }

    setSalvando(true);
    try {
      const criada = await api.turmas.criar({
        titulo: titulo.trim(),
        periodoLetivo: periodoLetivo.trim(),
        fusoHorario,
        disciplinaId: Number(disciplinaId),
      });
      navigate(`/turmas/${criada.id}`);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Não foi possível criar a turma.');
    } finally {
      setSalvando(false);
    }
  }

  return (
    <div className="page-narrow">
      <Link to="/turmas" className="back-link">
        ← Minhas turmas
      </Link>
      <h1 className="page-title" style={{ marginBottom: 18 }}>
        Nova turma
      </h1>

      <div className="card">
        {erro && <div className="alert-error">{erro}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="turma-titulo">
              Título
            </label>
            <input
              id="turma-titulo"
              type="text"
              className="form-input"
              placeholder="Ex.: Turma A"
              value={titulo}
              onChange={(e) => setTitulo(e.target.value)}
              maxLength={255}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="turma-disciplina">
              Disciplina
            </label>
            <select
              id="turma-disciplina"
              className="form-select"
              value={disciplinaId}
              onChange={(e) => setDisciplinaId(e.target.value)}
              required
            >
              <option value="">Selecione</option>
              {disciplinas.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.codigo} — {d.nome}
                </option>
              ))}
            </select>
            <button
              type="button"
              className="inline-link-btn"
              onClick={() => setModalDisciplina(true)}
            >
              + Nova disciplina
            </button>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="turma-periodo">
              Período letivo
            </label>
            <input
              id="turma-periodo"
              type="text"
              className="form-input"
              placeholder="2026.2"
              value={periodoLetivo}
              onChange={(e) => setPeriodoLetivo(e.target.value)}
              maxLength={255}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="turma-fuso">
              Fuso horário
            </label>
            <select
              id="turma-fuso"
              className="form-select"
              value={fusoHorario}
              onChange={(e) => setFusoHorario(e.target.value)}
              required
            >
              {opcoesFuso.map((tz) => (
                <option key={tz} value={tz}>
                  {tz}
                </option>
              ))}
            </select>
          </div>

          <div className="form-actions">
            <Link to="/turmas" className="btn btn-outline">
              Cancelar
            </Link>
            <button type="submit" className="btn btn-primary" disabled={salvando}>
              {salvando ? 'Criando...' : 'Criar turma'}
            </button>
          </div>
        </form>
      </div>

      <NovaDisciplinaModal
        aberto={modalDisciplina}
        aoFechar={() => setModalDisciplina(false)}
        aoCriar={(nova) => {
          setDisciplinas((prev) => [...prev, nova]);
          setDisciplinaId(String(nova.id));
          setModalDisciplina(false);
        }}
      />
    </div>
  );
}
