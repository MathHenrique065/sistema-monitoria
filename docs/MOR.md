# Mapeamento objeto-relacional

Todas as entidades usam chave primária `Long id`, gerada por `IDENTITY`. Enums são persistidos com `EnumType.STRING`.

| Tabela | Atributos Java | Referências obrigatórias |
| --- | --- | --- |
| usuario | id, nome, email | — |
| disciplina | id, nome, codigo | — |
| turma | id, titulo, periodoLetivo, fusoHorario, status | disciplina_id → disciplina; professor_responsavel_id → usuario |
| participacao | id, papel, status | usuario_id → usuario; turma_id → turma |
| encontro | id, titulo, descricao, inicio, fim, modalidade, local, link, status | turma_id → turma; criador_id → usuario |

Cada referência é `ManyToOne`, com carregamento `LAZY`, `optional = false` e `JoinColumn(nullable = false)`.
As colunas seguem a convenção snake_case do Spring/Hibernate.
Não há listas inversas nem cascatas de remoção.

| Relacionamento lógico | Cardinalidade |
| --- | --- |
| Disciplina → Turma | 1:N |
| Usuario (responsável) → Turma | 1:N |
| Usuario → Participacao | 1:N |
| Turma → Participacao | 1:N |
| Turma → Encontro | 1:N |
| Usuario (criador) → Encontro | 1:N |

Participacao representa o vínculo N:N entre usuário e turma, acrescentando papel e status. O papel não é atributo de Usuario.

## Restrições

- `usuario.email`: obrigatório e único.
- `disciplina.codigo`: obrigatório e único.
- `participacao (usuario_id, turma_id)`: combinação única, independentemente do papel.
- Todas as referências e atributos são obrigatórios, exceto descrição, local e link do encontro.
- Os services exigem local para presencial e link para online, descartando o campo da outra modalidade.
- Campos textuais limitados a 255 caracteres; descrição opcional até 4.000.
- Horários usam `Instant`; o fuso da turma é validado por `ZoneId` (ex.: America/Fortaleza).

A unicidade também é verificada nos services para erros de negócio claros; as restrições no banco protegem a persistência.
Autorização, fuso, formato de e-mail e coerência de horários são regras dos services, não substituídas pelo schema.

## Estados iniciais

| Enum | Valores |
| --- | --- |
| PapelTurma | PROFESSOR, MONITOR, ALUNO |
| StatusTurma | EM_PREPARACAO, ATIVA |
| StatusParticipacao | ATIVA |
| ModalidadeEncontro | PRESENCIAL, ONLINE |
| StatusEncontro | AGENDADO |

A criação da turma e da participação PROFESSOR acontece na mesma transação. Não há operação pública de service para cadastrar outro professor ou alterar papéis.
