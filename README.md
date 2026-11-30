# user-service

Microsserviço independente para gerenciamento de usuários e autenticação, extraído conceitualmente do monólito de espaços acadêmicos. O monólito original não é alterado nem é dependência de build/runtime.

## Responsabilidades

- cadastro, consulta, atualização, paginação e inativação de usuários;
- histórico de inativação;
- perfis `ADMINISTRADOR`, `COLABORADOR` e `USUARIO`, inclusive perfis acumulados;
- login por e-mail/matrícula, JWT access/refresh, logout e `/me`;
- integração somente por API com o serviço institucional para validar centros acadêmicos.

## Tecnologias

Java 21, Spring Boot 3.5.16, Spring MVC, Spring Security Resource Server, Spring Data JPA/Hibernate, PostgreSQL, Bean Validation, OpenAPI, JUnit 5/Mockito e Docker Compose.

## Execução local

1. Instale Java 21, Maven e PostgreSQL.
2. Crie um banco `user_service` e configure `SPRING_DATASOURCE_*`.
3. Gere um segredo Base64 com pelo menos 32 bytes e exporte `JWT_SECRET_BASE64`.
4. Configure `JWT_ISSUER` e, para vínculos acadêmicos, `INSTITUTIONAL_SERVICE_BASE_URL`.
5. Execute:

```powershell
mvnw.cmd spring-boot:run
```

A aplicação fica em `http://localhost:8081`. O Swagger fica em `http://localhost:8081/swagger-ui.html`.

## Docker Compose

Copie `.env.example` para `.env`, substitua o segredo por um valor aleatório e execute:

```powershell
docker compose up --build
```

O PostgreSQL é exposto localmente na porta `5433`; o serviço HTTP na `8081`.

Em um banco novo, habilite opcionalmente `APP_BOOTSTRAP_ENABLED=true` e forneça
`BOOTSTRAP_ADMIN_NAME`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_REGISTRATION`,
`BOOTSTRAP_ADMIN_PHONE` e `BOOTSTRAP_ADMIN_PASSWORD`. O bootstrap só executa quando não
há nenhum usuário e nunca redefine credenciais existentes.

## Endpoints

| Método | Endpoint | Observação |
|---|---|---|
| POST | `/api/auth/login` | `{ "identifier": "...", "password": "..." }` |
| POST | `/api/auth/refresh` | body `refreshToken` ou cookie |
| POST | `/api/auth/logout` | limpa cookies |
| GET | `/api/auth/me` | usuário autenticado |
| GET | `/api/internal/usuarios/{id}/contexto` | contexto mínimo para outros serviços autenticados |
| POST | `/api/usuarios` | requer `ROLE_ADMINISTRADOR` |
| GET | `/api/usuarios?page=0&size=20` | paginação |
| GET | `/api/usuarios/{id}` | consulta |
| PUT | `/api/usuarios/{id}` | atualização |
| PATCH | `/api/usuarios/{id}/inativacao` | motivo obrigatório |
| GET | `/api/usuarios/{id}/inativacoes` | histórico paginado |

## Testes e validação

```powershell
mvnw.cmd clean verify
```

Os testes unitários não dependem do monólito. Testes PostgreSQL podem usar Testcontainers quando Docker estiver disponível.

## Documentos

- `ANALISE_MODULO_USUARIOS.md`: análise, mapeamento, dependências e estratégia.
- `ARQUITETURA.md`: fronteiras, dados, segurança e integração.
- `src/main/resources/application.yml`: configuração do Hibernate para persistência JPA em PostgreSQL.

## Limitações conhecidas

- A migração/backfill dos usuários existentes ainda deve ser executada pelo ambiente de implantação.
- O serviço institucional precisa disponibilizar o endpoint de status documentado.
- Não há blacklist server-side de JWT; rotação de segredo invalida tokens globalmente.

# TEDUND2ADSNOTT1GR2-Rodrigo-Santos-USERS
