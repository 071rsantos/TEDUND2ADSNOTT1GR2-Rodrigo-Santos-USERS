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
- `auth`: login, refresh, logout e contrato de identidade.
- `security`: JWT, BCrypt, principal e filtros Spring Security.
- `integration`: anti-corruption layer para o serviço institucional.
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
GET /api/centros-academicos/{id}/status
200 { "active": true, "institutionActive": true }
```

Um centro inexistente, inativo ou com instituição inativa é rejeitado. Falha de comunicação resulta em `502` e integração não configurada em `503`, evitando aceitar vínculo sem validação.

## Segurança

- BCrypt `$2b`, força 12.
- JWT HS256 com emissor, subject UUID, `iat`, `exp`, `jti` e `token_type`.
- Refresh token é aceito somente em `/api/auth/refresh`.
- O perfil é reconsultado no banco ao validar access token; mudanças de perfil entram em vigor sem esperar expiração.
- Cookies HttpOnly são opcionais e ativados por `JWT_COOKIES_ENABLED`.
- Com cookies ativos, CSRF usa cookie `XSRF-TOKEN` e header `X-XSRF-TOKEN`.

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
