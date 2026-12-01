# user-service

Microsserviço independente para gerenciamento de usuários, extraído conceitualmente do monólito de espaços acadêmicos. A autenticação e emissão de JWT pertencem ao `security-service`; o monólito original não é alterado nem é dependência de build/runtime.

## Responsabilidades

- cadastro, consulta, atualização, paginação e inativação de usuários;
- histórico de inativação;
- perfis `ADMINISTRADOR`, `COLABORADOR` e `USUARIO`, inclusive perfis acumulados;
- sincronização de criação, atualização e inativação de contas com o `security-service`;
- integração por API com o serviço institucional para validar centros acadêmicos.

## Tecnologias

Java 21, Spring Boot 3.5.16, Spring MVC, Spring Security Resource Server, Spring Data JPA/Hibernate, PostgreSQL, Bean Validation, OpenAPI, JUnit 5/Mockito e Docker Compose.

## Execução local

1. Instale Java 21, Maven e PostgreSQL.
2. Crie um banco `user_service` e configure `SPRING_DATASOURCE_*`.
3. Gere um segredo Base64 com pelo menos 32 bytes e exporte `JWT_SECRET_BASE64`.
4. Configure `JWT_ISSUER=urn:espacos-academicos`, `JWT_SECRET_BASE64`, `GATEWAY_SHARED_SECRET`,
   `INTERNAL_SYNC_KEY` e, para vínculos acadêmicos, `INSTITUTIONAL_SERVICE_BASE_URL`.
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

No Docker integrado, o PostgreSQL e o serviço HTTP ficam disponíveis somente na rede Compose (`expose`);
o gateway deve ser o único componente publicado externamente.

Em um banco novo, habilite opcionalmente `APP_BOOTSTRAP_ENABLED=true` e forneça
`BOOTSTRAP_ADMIN_NAME`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_REGISTRATION`,
`BOOTSTRAP_ADMIN_PHONE` e `BOOTSTRAP_ADMIN_PASSWORD`. O bootstrap só executa quando não
há nenhum usuário e nunca redefine credenciais existentes.

## Endpoints

| Método | Endpoint | Observação |
|---|---|---|
| GET | `/api/internal/usuarios/{id}/contexto` | `X-Internal-Key`; contexto mínimo para outros serviços |
| GET | `/interno/relatorios/docentes` | `X-Internal-Key`; docentes e inativações para relatórios |
| POST | `/api/usuarios` | requer `ROLE_ADMINISTRADOR` |
| GET | `/api/usuarios?pagina=0&tamanho=20` | requer `X-Gateway-Secret`; paginação |
| GET | `/api/usuarios/{id}` | consulta |
| PUT | `/api/usuarios/{id}` | atualização |
| PATCH | `/api/usuarios/{id}/inativacao` | motivo obrigatório |
| GET | `/api/usuarios/{id}/inativacoes` | histórico paginado |

Todas as rotas `/api/**` públicas para o gateway exigem `X-Gateway-Secret`; rotas `/api/internal/**`
exigem `X-Internal-Key`. As rotas `/interno/**` também exigem `X-Internal-Key` (ou `X-Chave-Interna`).
O endpoint `GET /actuator/health/**` e `GET /actuator/info` são liberados
para health checks. CORS é desabilitado quando `CORS_ALLOWED_ORIGINS` está vazio.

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
