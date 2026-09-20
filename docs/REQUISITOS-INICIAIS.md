# Sistema de Monitoria Acadêmica

## Objetivo desta etapa

Construir a base do backend com Spring Boot e H2: mapeamento objeto-relacional (MOR), repositories, services e testes

## MOR: entidades principais

| Entidade | Campos iniciais | Relacionamentos JPA |
| --- | --- | --- |
| `Usuario` | `id`, `nome`, `email` | Referenciado pelas turmas e participações. E-mail obrigatório e único. |
| `Disciplina` | `id`, `nome`, `codigo` | Referenciada pelas turmas. Código obrigatório e único como convenção inicial do projeto. |
| `Turma` | `id`, `titulo`, `periodoLetivo`, `fusoHorario`, `status` | `@ManyToOne` para `Disciplina` e para `Usuario` como `professorResponsavel`. |
| `Participacao` | `id`, `papel`, `status` | `@ManyToOne` para `Usuario` e `Turma`; combinação `usuario_id + turma_id` única. |
| `Encontro` | `id`, `titulo`, `descricao`, `inicio`, `fim`, `modalidade`, `local`, `link`, `status` | `@ManyToOne` para `Turma` e para `Usuario` como `criador`. |

Enums necessários agora:

- `PapelTurma`: `PROFESSOR`, `MONITOR`, `ALUNO`.
- `StatusTurma`: `EM_PREPARACAO`, `ATIVA`.
- `StatusParticipacao`: `ATIVA` — nesta etapa há apenas vínculo direto, sem solicitação ou desligamento.
- `ModalidadeEncontro`: `PRESENCIAL`, `ONLINE`.
- `StatusEncontro`: `AGENDADO` — outros estados entram com seus respectivos fluxos.

Orientações de mapeamento:

- Usar `@Entity`, `@Id` e `@GeneratedValue(strategy = GenerationType.IDENTITY)`.
- Persistir enums com `@Enumerated(EnumType.STRING)`.
- Mapear as referências obrigatórias com `@JoinColumn(nullable = false)`.
- Usar `Instant` nos horários; armazenar o fuso da turma como identificador, por exemplo `America/Fortaleza`.
- Começar com relacionamentos unidirecionais; listas inversas com `@OneToMany` não são necessárias agora.
- Não usar remoção em cascata para usuários, disciplinas ou turmas.

**O papel pertence à participação, não ao usuário.** Uma pessoa pode ser aluna em uma turma e monitora em outra. Ao criar a turma, criar também a participação ativa de seu professor responsável, na mesma transação. Não permitir cadastrar outro professor nem alterar papéis nesta etapa.

## Services principais

Criar um repository por entidade, estendendo `JpaRepository<Entidade, Long>`. Cada service pode começar como uma classe concreta com `@Service`, sem interface e `Impl` duplicadas.

| Service | Operações iniciais | Regras principais |
| --- | --- | --- |
| `UsuarioService` | `cadastrar`, `buscarPorId`, `listar` | Nome e e-mail obrigatórios; formato de e-mail válido; normalizar e-mail e impedir duplicidade. |
| `DisciplinaService` | `cadastrar`, `buscarPorId`, `listar` | Nome e código obrigatórios; impedir código duplicado. |
| `TurmaService` | `criar`, `buscarPorId`, `listarPorUsuario`, `ativar` | Exigir disciplina e responsável existentes, título, período e fuso válido. Criar em preparação; apenas o responsável pode ativar. |
| `ParticipacaoService` | `vincularAluno`, `vincularMonitor`, `listarPorTurma` | Apenas o responsável vincula pessoas; impedir duplicidade; aceitar vínculos durante preparação ou em turma ativa. |
| `EncontroService` | `agendar`, `buscarPorId`, `listarPorTurma` | Exigir turma ativa e criador professor/monitor ativo da mesma turma; início anterior ao fim; presencial exige local, online exige link. |

As operações ligadas a turmas recebem o identificador do usuário que executa a ação e verificam seu vínculo. Consultas ficam restritas aos participantes ativos; em preparação, apenas o responsável consulta a turma. `listarPorUsuario` retorna somente as turmas acessíveis àquele usuário.

Como ainda não haverá login, esse identificador será fornecido pelos testes. Isso permite testar regras de domínio, mas não constitui autenticação. O responsável inicial será escolhido em dados de teste; habilitação administrativa de professores fica para a etapa de acesso.

Usar injeção por construtor e `@Transactional` nas operações de escrita. Quando uma referência não existir, lançar `RecursoNaoEncontradoException`; para regras inválidas, `RegraNegocioException`. Não retornar `null` para esconder erros.

Validar entradas também ao chamar services diretamente: usar validação de método com `@Validated`/`@Valid` ou verificações explícitas. Anotações destinadas apenas a futuros controllers não cobrem esta etapa.

## Testes prioritários

### Unitários dos services — JUnit 5 e Mockito

- Usuário válido é cadastrado; e-mail repetido ou inválido é rejeitado.
- Turma válida começa em preparação; disciplina ou responsável inexistente impede criação.
- Criação da turma também registra a participação do professor.
- Apenas o responsável consegue ativar a turma e vincular participantes.
- Vínculo duplicado é rejeitado; o mesmo usuário pode ter papéis diferentes em turmas distintas.
- Monitor da turma agenda encontro válido; aluno ou monitor de outra turma não agenda.
- Turma em preparação, horário inválido ou ausência de local/link impede agendamento.
- Pessoa sem vínculo não consulta encontros da turma.

### Persistência — H2 e `@DataJpaTest`

- Salvar e recuperar turma, disciplina, professor, participação e encontro com seus vínculos.
- Confirmar no banco as restrições únicas de e-mail, código da disciplina e usuário/turma, usando `flush` para forçar a verificação.
- Verificar consultas de participações e encontros por turma sem misturar registros de turmas diferentes.

Adicionar um teste de integração do `TurmaService` para confirmar que a turma e a participação do professor são gravadas juntas e que falha na segunda gravação desfaz a primeira.

## Configuração inicial do H2

Em `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:mem:monitoria
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=create-drop
```

O banco é temporário: seus dados são descartados ao encerrar a aplicação. Essa configuração serve para esta etapa local. Não é necessário console H2 nem API HTTP para executar os testes.

Depois de criar o projeto com Maven Wrapper, executar os testes com `./mvnw test` no Linux ou `mvnw.cmd test` no Windows.

## Ordem de implementação

1. Criar projeto, dependências e configuração H2.
2. Criar enums, entidades e repositories.
3. Implementar usuário e disciplina, com seus testes.
4. Implementar turma e participação, com seus testes.
5. Implementar agendamento e consulta de encontros, com seus testes.


