# Arquitetura do user-service

## Visão

O `user-service` é um microsserviço Spring Boot independente, organizado em camadas e com fronteiras de domínio claras:

```text
HTTP (controllers)
        |
DTOs + validação
        |
Casos de uso (services)
        |
Domínio + portas (entities, repositories, AcademicUnitGateway)
        |
PostgreSQL próprio / adaptador HTTP institucional
```

As entidades JPA ficam restritas ao serviço. Controllers nunca retornam entidades diretamente.

## Pacotes

- `user.domain`: entidades e enums do agregado de usuário.
- `user.api`: controllers e DTOs REST.
- `user.service`: regras transacionais de cadastro, atualização e inativação.
- `user.repository`: interfaces Spring Data JPA.
- `security`: validação JWT, BCrypt para o material sincronizado, principal e filtros de gateway/chave interna.
- `integration`: anti-corruption layer para institucional e sincronização de contas no `security-service`.
- `shared`: erros e paginação.

## Limites de dados

O banco próprio contém somente:

```text
usuarios 1 ---- N usuario_perfis_adicionais
usuarios 1 ---- N historico_inativacoes_usuarios
```

`centro_academico_id` e `autor_id` são referências externas por UUID. Não existem foreign keys para bancos de outros serviços e não existe `@ManyToOne` para entidade externa.

## Integração institucional

`AcademicUnitGateway` é a porta de domínio. `RestAcademicUnitGateway` é o adaptador HTTP configurado por `INSTITUTIONAL_SERVICE_BASE_URL`. O contrato esperado é:

```http
GET /interno/centros-academicos/{id}/status
X-Internal-Key: <INTERNAL_SYNC_KEY>
200 { "active": true, "institutionActive": true }
```

Um centro inexistente, inativo ou com instituição inativa é rejeitado. Falha de comunicação resulta em `502` e integração não configurada em `503`, evitando aceitar vínculo sem validação.

## Segurança e integração de identidade

- BCrypt `$2b`, força 12.
- JWT HS256 é somente validado neste serviço, com `JWT_ISSUER=urn:espacos-academicos` e
  `JWT_SECRET_BASE64` compartilhados com o `security-service`.
- Não há endpoints `/api/auth/**`; tokens são emitidos pelo `security-service`.
- Rotas `/api/**` exigem `X-Gateway-Secret`; rotas `/api/internal/**` exigem `X-Internal-Key`.
- O perfil é reconsultado no banco ao validar access token; mudanças de perfil entram em vigor sem esperar expiração.
- Criação e atualização enviam `PUT /internal/contas/{id}` ao `security-service`; inativação envia
  `PATCH /internal/contas/{id}/inativacao`, sempre com `X-Internal-Key`.

Contrato de sincronização:

```http
PUT /internal/contas/{id}
X-Internal-Key: <INTERNAL_SYNC_KEY>
Content-Type: application/json
```

```json
{ "nomeCompleto": "Pessoa", "emailInstitucional": "pessoa@instituicao.edu",
  "matriculaRegistro": "2026001", "senhaHash": "$2b$12$...",
  "perfilAcesso": "USUARIO", "perfisAdicionais": [], "tipoAcademico": "ALUNO",
  "centroAcademicoId": "uuid-ou-null", "ativo": true }
```

```http
PATCH /internal/contas/{id}/inativacao
X-Internal-Key: <INTERNAL_SYNC_KEY>
Content-Type: application/json
```

```json
{ "reason": "DESLIGAMENTO", "authorId": "uuid" }
```

O relatório interno de docentes é exposto em `GET /interno/relatorios/docentes` com
`X-Internal-Key` e não inclui senha ou hash de senha.

## Descoberta e observabilidade

O serviço possui Eureka Client (Spring Cloud `2025.0.3`) e Actuator. A descoberta é habilitada com
`EUREKA_CLIENT_ENABLED=true`; ficam expostos somente `GET /actuator/health/**` e `GET /actuator/info`.

## Persistência

O serviço usa exclusivamente Spring Data JPA/Hibernate com PostgreSQL. A configuração usa `ddl-auto=update`, conforme a decisão do projeto, sem Flyway, Liquibase, scripts SQL ou acesso JDBC manual. Credenciais e segredo JWT vêm exclusivamente de variáveis de ambiente.

## Evolução e integração com o monólito

Durante a migração, o monólito deve consumir o serviço por API ou evento, nunca por classes Java ou banco compartilhado. Uma estratégia segura é:

1. publicar o serviço com leitura dos dados migrados;
2. executar backfill dos usuários;
3. habilitar dupla escrita temporária ou eventos de usuário;
4. trocar consumidores para os endpoints do serviço;
5. retirar entidades e tabelas de usuários do monólito somente após reconciliação.

Esta entrega implementa o serviço e a fronteira, mas não executa migração de dados do ambiente do monólito.
