import type {
  Disciplina,
  Encontro,
  ErroApi,
  ModalidadeEncontro,
  Participacao,
  PerfilUsuario,
  Turma,
  UsuarioItem,
} from './types';

interface CsrfTokenInfo {
  headerName: string;
  parameterName: string;
  token: string;
}

let cachedCsrf: CsrfTokenInfo | null = null;

export class ApiError extends Error {
  status: number;
  campos: Record<string, string>;

  constructor(status: number, mensagem: string, campos?: Record<string, string>) {
    super(mensagem);
    this.name = 'ApiError';
    this.status = status;
    this.campos = campos ?? {};
  }
}

export async function refreshCsrf(): Promise<CsrfTokenInfo> {
  const res = await fetch('/api/auth/csrf', {
    method: 'GET',
    credentials: 'include',
    headers: { Accept: 'application/json' },
  });
  if (!res.ok) {
    throw new ApiError(res.status, 'Não foi possível obter token de segurança.');
  }
  const data = (await res.json()) as CsrfTokenInfo;
  cachedCsrf = data;
  return data;
}

async function getCsrf(): Promise<CsrfTokenInfo> {
  if (cachedCsrf) return cachedCsrf;
  return refreshCsrf();
}

async function parseError(res: Response): Promise<ApiError> {
  try {
    const body = (await res.json()) as Partial<ErroApi>;
    const msg =
      body.mensagem ||
      (res.status === 401
        ? 'Autenticação necessária'
        : res.status === 403
          ? 'Acesso negado'
          : 'Erro inesperado ao comunicar com o servidor');
    return new ApiError(res.status, msg, body.campos);
  } catch {
    return new ApiError(
      res.status,
      res.status === 401
        ? 'Autenticação necessária'
        : res.status === 403
          ? 'Acesso negado'
          : `Erro HTTP ${res.status}`,
    );
  }
}

async function request<T>(
  path: string,
  options: RequestInit = {},
  retriedCsrf = false,
): Promise<T> {
  const method = (options.method || 'GET').toUpperCase();
  const isMutating = method !== 'GET' && method !== 'HEAD';

  const headers = new Headers(options.headers || {});
  if (!headers.has('Accept')) {
    headers.set('Accept', 'application/json');
  }

  if (isMutating) {
    const csrf = await getCsrf();
    headers.set(csrf.headerName, csrf.token);
  }

  const res = await fetch(path, {
    ...options,
    method,
    credentials: 'include',
    headers,
  });

  // Caso o token CSRF tenha rotacionado ou expirado em uma mutação, renova uma vez e repete
  if (res.status === 403 && isMutating && !retriedCsrf) {
    const cloned = res.clone();
    let text = '';
    try {
      text = await cloned.text();
    } catch {
      // ignora erro de leitura do corpo
    }
    if (text.includes('CSRF')) {
      cachedCsrf = null;
      await refreshCsrf();
      return request<T>(path, options, true);
    }
  }

  if (!res.ok) {
    throw await parseError(res);
  }

  if (res.status === 204) {
    return undefined as T;
  }

  return (await res.json()) as T;
}

export const api = {
  auth: {
    async me(): Promise<PerfilUsuario> {
      return request<PerfilUsuario>('/api/auth/me');
    },
    async cadastro(nome: string, email: string, senha: string): Promise<UsuarioItem> {
      cachedCsrf = null;
      await refreshCsrf();
      return request<UsuarioItem>('/api/auth/cadastro', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ nome, email, senha }),
      });
    },
    async login(email: string, senha: string): Promise<void> {
      cachedCsrf = null;
      await refreshCsrf();
      const body = new URLSearchParams({ email, senha });
      await request<void>('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: body.toString(),
      });
      // A sessão rotaciona no login do Spring Security; renova o CSRF imediatamente
      cachedCsrf = null;
      await refreshCsrf();
    },
    async logout(): Promise<void> {
      try {
        await request<void>('/api/auth/logout', { method: 'POST' });
      } finally {
        cachedCsrf = null;
      }
    },
  },

  turmas: {
    listar(): Promise<Turma[]> {
      return request<Turma[]>('/api/turmas');
    },
    buscar(id: number): Promise<Turma> {
      return request<Turma>(`/api/turmas/${id}`);
    },
    criar(dados: {
      titulo: string;
      periodoLetivo: string;
      fusoHorario: string;
      disciplinaId: number;
    }): Promise<Turma> {
      return request<Turma>('/api/turmas', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(dados),
      });
    },
    ativar(id: number): Promise<Turma> {
      return request<Turma>(`/api/turmas/${id}/ativacao`, {
        method: 'PUT',
      });
    },
  },

  disciplinas: {
    listar(): Promise<Disciplina[]> {
      return request<Disciplina[]>('/api/disciplinas');
    },
    buscar(id: number): Promise<Disciplina> {
      return request<Disciplina>(`/api/disciplinas/${id}`);
    },
    cadastrar(dados: { nome: string; codigo: string }): Promise<Disciplina> {
      return request<Disciplina>('/api/disciplinas', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(dados),
      });
    },
  },

  participacoes: {
    listar(turmaId: number): Promise<Participacao[]> {
      return request<Participacao[]>(`/api/turmas/${turmaId}/participacoes`);
    },
    vincularAlunoPorEmail(turmaId: number, email: string): Promise<Participacao> {
      return request<Participacao>(`/api/turmas/${turmaId}/participacoes/alunos/por-email`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email }),
      });
    },
    vincularMonitorPorEmail(turmaId: number, email: string): Promise<Participacao> {
      return request<Participacao>(`/api/turmas/${turmaId}/participacoes/monitores/por-email`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email }),
      });
    },
  },

  encontros: {
    listarPorTurma(turmaId: number): Promise<Encontro[]> {
      return request<Encontro[]>(`/api/turmas/${turmaId}/encontros`);
    },
    buscar(id: number): Promise<Encontro> {
      return request<Encontro>(`/api/encontros/${id}`);
    },
    agendar(
      turmaId: number,
      dados: {
        titulo: string;
        descricao?: string | null;
        inicio: string;
        fim: string;
        modalidade: ModalidadeEncontro;
        local?: string | null;
        link?: string | null;
      },
    ): Promise<Encontro> {
      return request<Encontro>(`/api/turmas/${turmaId}/encontros`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(dados),
      });
    },
  },

  usuarios: {
    listar(): Promise<UsuarioItem[]> {
      return request<UsuarioItem[]>('/api/usuarios');
    },
    habilitarProfessor(id: number): Promise<UsuarioItem> {
      return request<UsuarioItem>(`/api/usuarios/${id}/habilitacao-professor`, {
        method: 'PUT',
      });
    },
  },
};
