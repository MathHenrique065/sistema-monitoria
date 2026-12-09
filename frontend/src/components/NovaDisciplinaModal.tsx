import React, { useState } from 'react';
import { api, ApiError } from '../api';
import type { Disciplina } from '../types';

interface Props {
  aberto: boolean;
  aoFechar: () => void;
  aoCriar: (disciplina: Disciplina) => void;
}

export function NovaDisciplinaModal({ aberto, aoFechar, aoCriar }: Props) {
  const [codigo, setCodigo] = useState('');
  const [nome, setNome] = useState('');
  const [salvando, setSalvando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  if (!aberto) return null;

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setErro(null);
    if (!codigo.trim() || !nome.trim()) {
      setErro('Informe o código e o nome da disciplina.');
      return;
    }
    setSalvando(true);
    try {
      const criada = await api.disciplinas.cadastrar({
        codigo: codigo.trim(),
        nome: nome.trim(),
      });
      setCodigo('');
      setNome('');
      aoCriar(criada);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Não foi possível criar a disciplina.');
    } finally {
      setSalvando(false);
    }
  }

  return (
    <div className="modal-backdrop" onClick={aoFechar}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <h2 className="modal-title">Nova disciplina</h2>
        {erro && <div className="alert-error">{erro}</div>}
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="disc-codigo">
              Código
            </label>
            <input
              id="disc-codigo"
              className="form-input"
              placeholder="Ex.: ALG"
              value={codigo}
              onChange={(e) => setCodigo(e.target.value)}
              maxLength={255}
              autoFocus
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label" htmlFor="disc-nome">
              Nome
            </label>
            <input
              id="disc-nome"
              className="form-input"
              placeholder="Ex.: Algoritmos"
              value={nome}
              onChange={(e) => setNome(e.target.value)}
              maxLength={255}
              required
            />
          </div>
          <div className="form-actions">
            <button type="button" className="btn btn-outline" onClick={aoFechar} disabled={salvando}>
              Cancelar
            </button>
            <button type="submit" className="btn btn-primary" disabled={salvando}>
              {salvando ? 'Salvando...' : 'Criar disciplina'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
