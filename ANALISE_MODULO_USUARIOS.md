# Análise do módulo de usuários

## Escopo e fonte da análise

Esta análise foi realizada sobre o monólito em `TEDUND1ADSNOTT1GR2_BACK`, sem alterar seus arquivos. O novo serviço é fisicamente independente em `C:\workspaceRS7\arquitetura_sistemas\user-service`.

## Arquitetura atual do monólito

O monólito usa Java 21, Spring Boot 3.5.16, Spring MVC, Spring Data JPA/Hibernate, PostgreSQL, Bean Validation e Spring Security com JWT HS256. A organização é um monólito modular com pacotes `modules` e `shared`; cada módulo possui controller, service, DTO, entity e repository.

Persistência atual é feita pela unidade de persistência do monólito. A configuração usa `ddl-auto=update`, não há Flyway/Liquibase. A segurança do serviço extraído é stateless, com Bearer JWT emitido pelo `security-service`; o perfil efetivo é recarregado do banco em cada requisição.

## Localização exata do módulo

| Responsabilidade | Pacotes/classes de origem |
|---|---|
| Usuário | `modules/usuarios/entities/Usuario.java` |
| Histórico | `modules/usuarios/entities/HistoricoInativacaoUsuario.java` |
| Perfis e tipos | `modules/usuarios/entities/TipoAcademico.java`, `shared/security/PerfilAcesso.java` |
| Casos de uso | `modules/usuarios/service/UsuarioService.java` |
| API | `modules/usuarios/controller/UsuarioController.java` |
| Persistência | `modules/usuarios/repositories/UsuarioRepository.java` e `HistoricoInativacaoUsuarioRepository.java` |
| Autenticação | `modules/autenticacao/**` e `shared/security/**` |

## Funcionalidades identificadas

- Cadastro de usuário com nome, e-mail institucional, matrícula, telefone, senha, perfil, tipo acadêmico e centro acadêmico.
- Consulta individual e listagem paginada.
- Atualização cadastral, opcionalmente trocando a senha.
- Inativação com motivo e histórico imutável.
- Perfis acumuláveis: perfil principal mais perfis adicionais.
- Validação de access tokens emitidos pelo `security-service`; login, refresh, logout e `/me` ficam fora deste serviço.
- BCrypt com força 12; e-mail normalizado para minúsculas.
- Unicidade de e-mail e matrícula, incluindo validação de colisão antes da persistência e restrições no banco.

## Contratos da API de origem

| Método | Endpoint | Regra de acesso | Destino no serviço |
|---|---|---|---|
| POST | `/api/usuarios` | Administrador | Mantido |
| GET | `/api/usuarios` | Administrador | Mantido, com `pagina`/`tamanho` |
| GET | `/api/usuarios/{id}` | Administrador | Mantido |
| PUT | `/api/usuarios/{id}` | Administrador | Mantido |
| PATCH | `/api/usuarios/{id}/inativacao` | Administrador | Mantido |
| GET | `/api/usuarios/{id}/inativacoes` | Administrador | Mantido |
| POST | `/api/auth/login` | Público | Removido; responsabilidade do `security-service` |
| POST | `/api/auth/refresh` | Público | Removido; responsabilidade do `security-service` |
| POST | `/api/auth/logout` | Público | Removido; responsabilidade do `security-service` |
| GET | `/api/auth/me` | Autenticado | Removido; responsabilidade do `security-service` |

O serviço novo usa nomes de campos em inglês internamente, mas preserva a semântica e os caminhos HTTP do contrato original. Um gateway pode fazer tradução de payloads se a equipe optar por nomes de domínio em português.

## Modelo de dados encontrado

### `usuarios`

`id`, `email_institucional`, `matricula_registro`, `senha_hash`, `perfil_acesso`, `ativo`, `nome_completo`, `telefone`, `tipo_academico`, `centro_academico_id`, `criado_em` e `versao`.

### `usuario_perfis_adicionais`

Coleção de perfis extras por usuário, com chave composta `(usuario_id, perfil)`.

### `historico_inativacoes_usuarios`

Registro de `usuario_id`, motivo, `autor_id` e instante da inativação. O autor é apenas um UUID, pois pertence ao contexto de identidade e não deve virar relacionamento com outro serviço.

## Dependências e relacionamentos

O relacionamento JPA mais importante do usuário era `Usuario -> CentroAcademico`. Esse centro pertence ao módulo institucional, portanto não foi copiado nem mantido como `@ManyToOne` no novo serviço. O serviço guarda apenas `centro_academico_id` e consulta o serviço institucional por uma porta `AcademicUnitGateway`.

Outros módulos do monólito dependem do usuário:

- reservas e solicitações de software guardam `solicitante_id`;
- auditoria guarda `usuario_id`;
- relatórios consultam docentes e históricos;
- segurança valida o JWT e carrega o usuário ativo para autorização contextual.

Esses consumidores deverão trocar relações JPA por IDs e chamadas HTTP/eventos. A extração não copia reserva, software, espaço, institucional, auditoria ou relatórios.

## Regras de negócio preservadas

1. E-mail e matrícula são únicos.
2. A senha recebida é armazenada somente como BCrypt.
3. O perfil `USUARIO` exige `tipo_academico` e centro acadêmico.
4. Um tipo acadêmico sem perfil `USUARIO` é inválido.
5. `COLABORADOR` exige centro acadêmico.
6. O centro precisa ser ativo; a instituição vinculada também precisa ser ativa.
7. Existe no máximo um colaborador ativo por centro dentro deste serviço.
8. Inativação é idempotente e cria histórico somente na transição ativo → inativo.
9. Alterações críticas usam lock pessimista e transação serializável.
10. JWT com `token_type=REFRESH` nunca é aceito como token de acesso.

## Problemas arquiteturais observados

- Usuários, centros acadêmicos, reservas e auditoria compartilham o mesmo banco e o mesmo grafo JPA.
- O módulo de usuários conhece diretamente serviços e entidades institucionais.
- `ddl-auto=update` dificulta versionamento e rollback do esquema.
- Relatórios e auditoria dependem de classes de DTO do módulo de usuários.
- A revogação imediata de JWT não existe; inativação é revalidada no banco em cada requisição, mas logout não mantém blacklist.
- O contrato de status do centro acadêmico precisa ser explicitado para permitir a extração.

## Estratégia de extração adotada

1. Criar um banco próprio `user_service` e deixar o esquema sob persistência JPA/Hibernate.
2. Copiar apenas o modelo de identidade: usuário, perfis adicionais e histórico de inativação.
3. Reaproveitar comportamento, não pacotes internos ou classes do monólito.
4. Remover `/api/auth/**` e direcionar autenticação para o `security-service` (Caminho A).
5. Validar centro acadêmico por uma API institucional (`GET /interno/centros-academicos/{id}/status`) através de uma porta de integração.
6. Propagar apenas UUIDs de usuário e centro para os demais serviços.
7. Migrar dados em uma etapa posterior com carga inicial, dupla leitura ou evento de sincronização; esta entrega não altera dados do monólito.

## Decisões pendentes para produção

- Definir o endpoint oficial e o contrato do serviço institucional para status de centro.
- Alinhar com o `security-service` o contrato de sincronização de contas.
- Definir estratégia de migração/backfill e período de compatibilidade dos dois bancos.
- Definir rotação compartilhada de `JWT_SECRET_BASE64`.
- Definir o domínio oficial do Angular para CORS no gateway.
- Definir o procedimento operacional para habilitar o bootstrap inicial e desligá-lo após o primeiro start.
