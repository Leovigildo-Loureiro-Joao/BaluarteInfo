# Análise de prontidão para lançamento — BaluarteInfo

**Data:** 24/11/2026
**Âmbito:** `api/` (Spring Boot), `baluarte/` (React), infraestrutura/deploy/CI, estado Git.
**Método:** análise estática profunda (3 frentes independentes), builds reais do frontend e da API, verificação do `dist/` gerado, inspeção de configuração e histórico Git. Nenhum segredo foi impresso.

---

## Veredicto

> **O site não está lançável hoje.** O frontend compila e a API tem uma base sólida, mas existem bloqueadores funcionais (build de produção a apontar para `localhost`, deploy do Render inválido, API que não compilava), de segurança (segredos reais no histórico, PII exposta, admin `admin/1234`) e de produto (recuperação de password inexistente, dashboard com dados fictícios).

Esforço estimado para um lançamento seguro: **4–5 dias de trabalho focado** (o plano está no fim).

---

## O que já está bom

- **Frontend compila**: `vite build` → 3741 módulos, 1m56s, sem erros (o build **não** corre type-check).
- **API com estrutura correta**: controllers/services/repositories, tratamento global de erros, paginação, Quartz para jobs, auditoria, Cloudinary/email/Gemini encapsulados.
- **Testes existentes**: 11 classes / 35 métodos com **H2 em memória** (`create-drop`) — podem correr em CI sem Postgres.
- **Segurança base sólida**: Spring Security com JWT, CORS fail-closed, roles carregadas da BD em cada pedido.
- **App JavaFX removida** (commit `f423aa3a remove admin javafx`) e referências limpas em Readme/docs/scripts/VS Code.
- **Infra Docker da API**: `api/Dockerfile` multi-stage, JRE 21, utilizador não-root.

---

## 🔴 Bloqueadores (P0) — impedem o lançamento

| # | Problema | Evidência | Ação |
|---|---|---|---|
| P0-1 | **API não compilava em `HEAD`** (`incrito` inexistente; `JaEstaMarcado` devolvia `InscritosModel` num `boolean`; falta de `;` no repositório) | `InscritosService.java:67,131`; `InscritosRepository.java:28` | ✅ **Corrigido nesta sessão**: `!JaEstaMarcado(...)`, `findByActividadeUserId(...).isPresent()` e `;` em falta. Validar com `mvn verify`. |
| P0-2 | **Build de produção do site chama `localhost`** | `baluarte/.env:2` (`http://localhost:8000`) + `baluarte/src/utils/api.js:3`; confirmado no bundle `dist/assets/index-*.js` | Definir `VITE_API_URL` no build do host; falhar build se ausente em produção. |
| P0-3 | **`render.yaml` não constrói**: `buildContext` não existe na spec (é `dockerContext`) e faltam envs obrigatórias | `render.yaml:7`; `api/Dockerfile:10`; `application.properties:27,49-51,85-86` | Corrigir campo, declarar `JWT_SECRET` (gerar), `DB_*`, `SMTP_*`, `CLOUDINARY_*`, `CORS_ALLOWED_ORIGINS`, `healthCheckPath: /health`. |
| P0-4 | **Frontend sem alvo de deploy** | `render.yaml` só tem a API; sem Dockerfile/Netlify/Vercel em `baluarte/` | Publicar `dist/` como static site (Render/Netlify/Vercel) com rewrites SPA. |
| P0-5 | **Segredos reais no histórico Git** (Cloudinary, Postgres, Gmail) e `JWT_SECRET` placeholder | `.env` em `599d75be`; `api/.env` em `6bf71e30`/`26e122a4`; `api/.env:8` | Rotacionar **todas** as credenciais; novo `JWT_SECRET` (≥32 bytes); gerir por secret manager; purgar histórico com `git filter-repo` (coordenado). |
| P0-6 | **Admin bootstrap `admin` / `1234` ativo** | `api/.../components/DataInitializer.java:31-37` | Criar admin único por env/migração, com password forte e troca obrigatória. |
| P0-7 | **PII pública**: `GET /user/actividade/{id}/inscritos` é público e devolve nome/email/telefone | `SecurityConfig.java:79`; `ActividadeController.java:247`; `ActividadeService.java:348`; `InscritosData.java:18-20` | Mover para `/admin/**` ou devolver apenas contagem/máscara; remover de `permitAll` e do filtro JWT. |
| P0-8 | **Schema sem migrações** (`ddl-auto=update`) e perfil `dev` fixo com `ALTER TABLE` no arranque | `application.properties:53,26`; `DevSchemaRepair.java:14,57` | Flyway com baseline; `ddl-auto=validate`; `SPRING_PROFILES_ACTIVE=prod`; restringir `DevSchemaRepair`. |
| P0-9 | **Recuperação de password não existe** (link morto) | `baluarte/src/pages/Auth/Login.jsx:130` (`to="#"`); sem rota `forgot/reset` | Implementar fluxo por email **ou** remover o link antes do lançamento (decisão de produto). |
| P0-10 | **Dashboard mostra dados fictícios** como fallback | `baluarte/src/pages/Admin/Dashboard.tsx:47-128,732` | Remover mocks; estados vazio/erro com retry. |
| P0-11 | **Sem CI e sem gates de qualidade**: testes nunca correm no build Docker (`-DskipTests`), `tsc` tem 55 erros, `npm run lint` falha | `api/Dockerfile:19`; `.github/workflows` inexistente; `baluarte/eslint.config.js:9`; `main.jsx:3-4` | Workflow CI: `mvn verify` + `npm ci && npm run lint && npx tsc --noEmit && npm run build`. |

---

## 🟠 Alto (P1) — corrigir antes ou logo após o lançamento

| # | Problema | Evidência | Ação |
|---|---|---|---|
| A1 | Sem **rate limiting** em login/registo/público/IA | grep global sem limiter | Bucket4j/Redis por IP+email. |
| A2 | **IDOR em comentários**: `idUser` vem do body; editar/apagar não verifica dono | `ComentarioController.java:42-80`; `ComentarioService.java:60-72,109-119` | Usar `@AuthenticationPrincipal` e validar propriedade. |
| A3 | **`@Valid` inativo** (imports `javax.validation` em Boot 3 = `jakarta`) e sem política de password | `UserController.java:60`; `InfoIgrejaController.java:15`; `ComentarioDto.java:3,9`; `pom.xml:110-114` | Trocar imports, remover `validation-api`, `@Size(min=8)` etc. |
| A4 | **Quartz apaga estado a cada arranque** (`initialize-schema=always` + DDL com `DROP TABLE`), não cluster-safe | `application.properties:100-104`; `schema.sql:6-16` | `never` + migração; `isClustered=true` se houver réplicas. |
| A5 | **SMTP/Cloudinary bloqueantes**: sem timeouts SMTP, `.get(120s)` no thread do request | `application.properties:83-88`; `MensagemService.java:60`; `CloudDinaryService.java:126` | Timeouts SMTP + envio assíncrono + 202. |
| A6 | **Refresh token = JWT expirado** aceito 7 dias, sem rotação | `UserController.java:128-160`; `JwUtil.java:59-75` | Refresh token opaco/rotativo com hash em BD. |
| A7 | CORS default só localhost → produção bloqueada | `application.properties:29` | Definir domínio real no deploy. |
| A8 | Tokens em **localStorage**; guard admin só client-side | `auth.js:21-24`; `RequireAdmin.jsx:6-15` | Cookie httpOnly/refresh; **API já valida roles** (manter como barreira real). |
| A9 | **Bundle e assets gigantes**: JS 1,9 MB; `dist` 107,8 MB (vídeo 98,7 MB + mp3 7,7 MB **não usados**); repo ~380 MB em `assets` | build verificado; `Assets.jsx:8-9`; sem `React.lazy` | Mover media para Cloudinary/CDN, remover imports mortos, `React.lazy` + `manualChunks`. |
| A10 | **Sem timeouts de `fetch`** | `baluarte/src/utils/api.js:53-57` | `AbortSignal.timeout(15000)` por omissão. |
| A11 | **XSS**: `dangerouslySetInnerHTML` com HTML da API | `Salvacao.tsx:219`; `ArtigosDetails.tsx:397`; `VisualizarArtigoModal.tsx:52`; `ModalArtigo.tsx:618` | Sanitizar com DOMPurify. |
| A12 | Sem rota 404 nem ErrorBoundary | `App.jsx:41-92` | `path="*"` + ErrorBoundary. |
| A13 | `baluarte/.env` **versionado**; `.env.example` sem `VITE_API_URL` | `git ls-files`; `.env.example:27-28` | `git rm --cached`, `.gitignore`, criar `baluarte/.env.example`. |
| A14 | Build não corre testes | `api/Dockerfile:19` | CI com `verify`; imagem a partir do artefacto testado. |

---

## 🟡 Médio (P2)

- **Saúde real**: `/health` devolve `"OK"` fixo e `/actuator/health` exige auth → usar Actuator com `db`/`diskSpace` e probes (`HealthController.java:10`; `SecurityConfig.java:63`).
- **Erros 500** para JSON malformado/constraints; mensagens internas expostas (`GlobalExceptionHandler.java`).
- **N+1** em listagens e `open-in-view=true` a mascarar (`ActividadeService.java:348`; `InscritosService.java:171`).
- **Paginação sem limite de `size`** (`UserService.java:53`).
- **Transações em falta** em fluxos multi-escrita (mensagens, inscrições, login) (`MensagemService.java:102`; `InscritosService.java:58`).
- **Check-in QR não assinado** e sem role ADMIN (`InscritosService.java:115-246`).
- **Logout** marca conta `INATIVO` (mata todas as sessões) (`UserService.java:289`).
- **Headers de segurança** (CSP/HSTS) e Swagger público em prod.
- **Stack datada**: Spring Boot 3.3.0, jjwt 0.11.5, PDFBox 2.0.29.
- **Toolchain local**: só há **JDK 25** instalado e o Lombok fixado em 1.18.30 não o suporta (falha em `test-compile`); Docker/CI usam JDK 21. Instalar JDK 21 localmente (recomendado) ou atualizar o Lombok.
- **Mídia 380 MB no repositório** (vídeos de 94–101 MB em `baluarte/src/assets/sermoes/`).
- **SEO**: `index.html` com `lang="en"`/`<title>Vite + React</title>`, sem meta/OG/robots/sitemap.
- **Acessibilidade**: 97 `<label>` sem `htmlFor`; modais sem `aria-modal`/foco.
- **TypeScript `strict:false`** e 55 erros; ESLint só cobre `.js/.jsx`.
- **Google OAuth**: sem timeouts e não exige `email_verified` (`GoogleOAuthService.java:18,52`).
- **Registo Google não autentica** após sucesso (`Register.jsx:76-111`).
- **Perfil `/perfil/:userID`** ignora o parâmetro (`App.jsx:45`; `Perfil.tsx:806`).
- **Dependências mortas** (`styled-components`, `dayjs`, `zustand`, `clsx`, `@headlessui/react`, `@heroicons/react`) e **Tailwind v3+v4** misturados.
- **Setups quebrados**: `setups/run.sh` (caminho fixo, `export $(cat .env)`), `setups/screen.sh` (`FRONTEND_PATH=""`, comandos sem `\n`).
- **Docker legado** `docker/Dockerfile` (root, `spring-boot:run`, contexto inválido) e `api/docker-compose.yaml` com password versionada.

---

## 🟢 Baixo (P3)

- Ficheiros de IDE versionados (`.classpath`, `.project`, `.settings`, `nbactions.xml`, `.vscode/*`).
- `.gitignore` sem `.vite/`, `dist/`, `node_modules/`, `*.mp3`, `*.jar`.
- `console.log/error` em produção; textos/asset de template (`vite.svg`, versículo hardcoded, links sociais genéricos).
- Código morto: `FileService.java`, `schema.sql`, `CloudDinaryService.generateUniqueName`, regra `/test/**`, props Jetty.
- `com.suapacote=DEBUG` (typo) em `application.properties:16`.
- Documentação desatualizada (`Readme.md` com data 2025/ZuluJDK, `baluarte/README.md` genérico).

---

## Plano para esta semana

### Dia 1 — Desbloquear build e deploy
1. `mvn verify` verde e commit do fix `InscritosService` (P0-1).
2. Corrigir `render.yaml` (`dockerContext`, envs, healthcheck) (P0-3).
3. Definir `VITE_API_URL` no host e remover `.env` do Git (P0-2, A13).
4. Rotacionar credenciais (Cloudinary, BD, Gmail, Google, Gemini, JWT) (P0-5).

### Dia 2 — Segurança da API
5. Fechar PII de inscritos (P0-7) e admin `1234` (P0-6).
6. Corrigir `jakarta.validation` + política de password (A3), IDOR de comentários (A2).
7. Rate limiting (A1), timeouts SMTP (A5), headers/CSP (Médio).

### Dia 3 — Frontend pronto para produção
8. Resolver recuperação de password (P0-9) e remover mocks do Dashboard (P0-10).
9. Remover vídeo/mp3 não usados e adicionar `React.lazy` (A9); 404 + ErrorBoundary (A12).
10. Timeout global de `fetch` (A10) e sanitização HTML (A11).

### Dia 4 — Qualidade e dados
11. CI com `mvn verify` + `npm run lint && tsc --noEmit && npm run build` (P0-11).
12. Corrigir os 55 erros de TS e alargar ESLint a `.tsx`; `strict:true` progressivo.
13. Flyway com baseline e `ddl-auto=validate` (P0-8); Quartz `never` (A4).

### Dia 5 — Ensaio de lançamento
14. Smoke test completo (ver checklist).
15. Monitorização/uptime + logs; backup da BD; plano de rollback.

---

## Checklist go/no-go (manual, no dia do lançamento)

- [ ] `main` pushed e CI verde.
- [ ] Deploy da API com todas as envs; `/health` a 200.
- [ ] Deploy do frontend com `VITE_API_URL` de produção; login real funciona.
- [ ] `CORS_ALLOWED_ORIGINS` contém o domínio final (sem barra final).
- [ ] Google OAuth: origem autorizada no Google Cloud Console.
- [ ] SMTP testado de ponta a ponta (registo, inscrição, mensagem).
- [ ] Cloudinary: upload e delete reais.
- [ ] Admin criado manualmente com password forte; `admin/1234` inexistente.
- [ ] Fluxo de inscrição + QR + check-in validado.
- [ ] Backup inicial da BD e teste de restauro.
- [ ] `dist` sem binários grandes (idealmente < 2 MB de JS + imagens otimizadas).
- [ ] Política de privacidade/termos (há PII de inscritos e membros).
- [ ] Monitorização (uptime + erros) e alertas.

---

## Comandos úteis

```powershell
# API
cd api
mvn -B verify                     # build + testes (H2)
mvn -B -DskipTests package        # só artefacto

# Frontend
cd baluarte
npm ci
npm run lint
npx tsc --noEmit
npm run build
npm run preview

# Cobertura de endpoints
python scripts/generate-api-coverage.py   # 139 rotas, 50 sem uso no baluarte
```

---

## Decisões que dependem de ti

1. **Recuperação de password**: implementar já ou remover o link no lançamento?
2. **Hospedagem do frontend**: Render static site, Netlify ou Vercel?
3. **Plano Render**: o free faz spin-down e mata jobs Quartz — subir de plano ou desativar Quartz em produção?
4. **Media**: mover vídeos/áudio para Cloudinary/CDN (recomendado) ou manter no repositório?
5. **Histórico Git**: purgar segredos com `git filter-repo` (reescreve hashes) ou apenas rotacionar credenciais?
