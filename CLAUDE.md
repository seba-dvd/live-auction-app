# CLAUDE.md: guidance for AI coding assistants

**Live Auction App** is a 5-person university project (Universitatea Transilvania din Brașov, course "Proiect de Software pentru Telecomunicații", Agile/Scrum). Users run live auctions with fake coins. The repo is a monorepo:
- 3 Spring Boot **4.1** services (Java 21, Maven, no Lombok): api-gateway, user-service, auction-service ([ADR-005](docs/decisions/ADR-005-arhitectura-simplificata.md), 07.12.2026)
- a React + Vite + TypeScript front-end
- MySQL 8.4
- Docker Compose and GitHub Actions CI

Team docs are in **Romanian**. Code, identifiers, comments and commit messages are in **English**.

## Before you change anything

1. Read these first:
   - [`docs/api-contracts.md`](docs/api-contracts.md), the single source of truth for endpoints, payloads, headers and events
   - the owner's guide [`docs/team/<ID>.md`](docs/team/README.md)
   - [`docs/architecture.md`](docs/architecture.md)
2. Only touch the folders owned by the person you are helping (table below). Shared files change through a PR reviewed by their owner.
3. If an endpoint, payload, header, error `code` or event changes, update `docs/api-contracts.md` in the same PR. The Technical Lead (M) approves contract changes.
4. Respect the skeleton's intent. The members implement the business logic themselves because it is graded. Explain, review and suggest; do not dump whole features.

## Folder map and ownership

| Path | Owner | Content |
|---|---|---|
| `api-gateway/` | D | Spring Cloud Gateway Server WebFlux, JWT validation, header propagation, CORS |
| `user-service/` | D | Auth (register/login, JWT issuing), users, wallet, reservations, settlements |
| `auction-service/` | K | Host service. Module `auction`: auctions, photos, lifecycle scheduler; shared `config/`, `exception/`, `pom.xml`, migrations |
| `auction-service/**/bid/` | M | Module `bid`: place bid (lock on the `auctions` row, reservation, anti-sniping), bid history |
| `auction-service/**/live/` | R | Module `live`: STOMP over WebSocket, JWT on CONNECT, events sent after commit |
| `auction-service/**/client/` | K + M | `WalletClient`, the only service-to-service call |
| `frontend/` | A | React SPA (router, auth context, live auction page) |
| `db/`, `docker-compose*.yml`, `.github/`, `postman/`, `tools/ws-test.html` | R | Infrastructure, CI/CD, Postman |
| `docs/api-contracts.md`, `docs/architecture.md`, `docs/decisions/`, `docs/uml/` | M | Contracts, architecture, ADRs, UML |
| `docs/database/` | K | Database design (each service owner keeps its own `V*__*.sql`) |
| `docs/product/` | A | Backlog, user stories |
| `docs/team/`, `docs/project-charter/`, `docs/raport-tehnic/`, root files | D | Team organization, charter, technical report assembly |

## Ports

gateway 8080 · user 8081 · auction 8082 (REST + `/ws`) · MySQL 3306 · front-end 5173 (Vite dev) / 3000 (nginx in Docker).

## Conventions (non-negotiable)

**Code structure**
- **Packages:** `ro.unitbv.liveauction.gateway` and `ro.unitbv.liveauction.user` use layered sub-packages (`config, controller, dto, entity, repository, service, exception`). `ro.unitbv.liveauction.auction` is split by feature: `auction` (K), `bid` (M), `live` (R), `client` (K + M), plus the shared `config` and `exception`. Each member works only in their own package; shared files change through a PR reviewed by K.
- **DTOs:** Java **records**. Never expose JPA entities from controllers. Bean Validation on every request body. Usernames match `^[a-zA-Z0-9_.-]{3,30}$`.

**Security**
- **Accounts:** the Spring Security JDBC tables `users(username, password, enabled)` + `authorities(username, authority)`; login uses `JdbcUserDetailsManager` + BCrypt. `username` is the user's identity everywhere (no numeric user id).
- **Authentication:** user-service issues HS256 JWTs with `sub` = username and `roles`, 60 min, secret `JWT_SECRET` ≥ 32 bytes.
- **Gateway duties:** the **api-gateway** validates JWTs. It strips client-sent `X-User-Name` and `X-Internal-Key`, then adds `X-User-Name` (= `sub`) from the token. Downstream services trust these headers and **never parse JWTs**.
- **WebSocket exception:** auction-service (module `live`) validates the JWT sent in the STOMP `CONNECT` frame (`Authorization: Bearer …`) to enable private queues.
- **Public routes:** `POST /api/auth/**`, `GET /api/auctions/**` except `GET /api/auctions/mine`, `GET /api/bids/auction/**`, `/ws/**`, `/actuator/health`. Everything else under `/api/**` requires a JWT.
- **Internal API:** `/internal/**` with header `X-Internal-Key: ${INTERNAL_API_KEY}`. Called service-to-service on the Docker network and **never routed by the gateway**, which answers 404.

**Service-to-service calls**
- **Clients:** Spring `RestClient` or `@HttpExchange` interfaces. The only call is auction-service → user-service (`WalletClient`, `/internal/wallet/**`), base URL `USER_SERVICE_URL` (default `http://localhost:8081`). Modules inside auction-service talk through Java calls and Spring events (`@TransactionalEventListener(AFTER_COMMIT)` for live messages), never HTTP. Timeouts: connect 2 s, read 5 s.
- **Stubs:** every client is an interface with a `@Profile("stub")` in-memory implementation.

**API behaviour**
- **Errors:** RFC 9457 `ProblemDetail` with an extra property `code` (e.g. `BID_TOO_LOW`), produced by a `@RestControllerAdvice`.
- **Time:** `Instant` in UTC everywhere and ISO-8601 in JSON. Inject the `Clock` bean and never call `Instant.now()` directly. Hibernate runs with `jdbc.time_zone: UTC` and `type.preferred_instant_jdbc_type: TIMESTAMP`, so `Instant` maps to `DATETIME(6)` columns.
- **Money:** coins are `long` / `BIGINT`, no decimals. Wallet invariant: `0 ≤ reserved ≤ balance`, `available = balance − reserved`.
- **Pagination:** Spring Data `Pageable`. Responses use the `PagedModel` JSON shape: `content` + `page{size, number, totalElements, totalPages}`.

**Persistence and configuration**
- **Migrations:** Flyway in `src/main/resources/db/migration`, with `ddl-auto: validate`. `V1__init.sql` was rewritten once, on 07.12.2026, for ADR-005 (everyone runs `docker compose down -v` once); from now on only new `V<n>__<desc>.sql` files.
- **Configuration:** `application.yml` uses `${ENV_VAR:local-default}`. Every service runs from IntelliJ against the Compose MySQL with zero extra setup.
- **Tests:** the default context-load test uses the `test` profile (H2 in MySQL mode, Flyway off, `create-drop`), so `./mvnw verify` needs neither MySQL nor Docker. Real-MySQL tests use Testcontainers and need Docker.

### Spring Boot 4 vs. Boot 3 tutorials
Most online tutorials target Boot 3. The differences that matter here:
- **Jackson:** Jackson 3, packages `tools.jackson.*`. Annotations stay `com.fasterxml.jackson.annotation.*`.
- **Spring Framework / Security:** Spring Framework 7 and Spring Security 7. Security uses the lambda DSL only: no `.and()`, no `authorizeRequests`, no `AntPathRequestMatcher`.
- **Hibernate:** Hibernate 7 (JPA 3.2).
- **Modular starters:** e.g. `spring-boot-starter-webmvc`, `spring-boot-starter-flyway`, and test starters such as `spring-boot-starter-webmvc-test`. Test annotations moved packages, e.g. `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`.
- **Mocks:** `@MockitoBean` replaces the removed `@MockBean`.
- **Testcontainers:** Testcontainers 2 renames artifacts and packages (`org.testcontainers.mysql.MySQLContainer`).
- **Gateway:** the gateway uses `spring-cloud-starter-gateway-server-webflux` and properties under `spring.cloud.gateway.server.webflux.*`.

## Commands

```bash
# whole stack
cp .env.example .env
docker compose up -d --build            # http://localhost:3000, gateway http://localhost:8080
docker compose up -d --build <service>  # rebuild one service
docker compose logs -f <service>
docker compose down                     # keep data;  down -v resets MySQL

# one backend service (from its folder)
./mvnw -B verify                        # build + tests (no MySQL needed)
./mvnw spring-boot:run                  # needs MySQL from Compose (port 3306 published by the override file)
./mvnw spring-boot:run -Dspring-boot.run.profiles=stub   # use in-memory stub clients

# front-end
cd frontend && npm ci && npm run dev    # http://localhost:5173, proxies /api and /ws to :8080
npm run build

# diagrams and Word documents
bash tools/diagrams/render.sh           # PlantUML -> docs/diagrams/png
bash tools/docgen/build.sh              # Markdown -> UNITBV-style .docx (+ PDF via Word)
```

## Git workflow

- **Branches:** `main` (stable; only PRs from `develop`, merged by D at sprint end). `develop` (integration; only PRs from personal branches). Personal branches: `d/user-gateway`, `m/bidding`, `k/auction`, `a/frontend`, `r/devops`.
- **Commits and PRs:** Conventional Commits with scope (`feat(bid): add bid history endpoint`). The PR body contains `Closes #<issue>`. Merge commits only.
- **After every merge into `develop`:** `git fetch origin && git merge origin/develop` on your branch.
- **Never** commit `.env`, secrets or tokens, and never force-push.

## Echipa și decizii

| ID | Membru | GitHub |
|---|---|---|
| D | Pilat David Sebastian | `seba-dvd` |
| M | Mituleci Tudor | `TudorMituleci` |
| K | Kubanda Andrei | `KubandaAndrei` |
| A | Nicolescu Andreas | `AndreasNicolescu` |
| R | Luncașu Răzvan | `adevaratulrazvanlrs` |

- 2026-10-29 — `docs/team/README.md` are secțiunea „Ce citești și când” (lectură esențială ~40 min); `.md` e sursa, Word/PDF sunt copii; după 30.11 sursa adevărului pentru schemă e `docs/architecture.md` + `docs/database/README.md` (David, PR #134).
- 2026-11-05 — **fără aprobare obligatorie** pe `main` și `develop` (`required_approving_review_count: 0`); PR-ul rămâne obligatoriu, force-push și ștergerea interzise; DoD = „PR-ul are CI-ul verde” (David, PR #134).
- 2026-11 — mutarea unor sarcini DevOps de la R la D a fost **anulată** complet; R rămâne cu cele 20 de sarcini (David).
- 2026-11-26 — numele membrilor în README, ghiduri, Cartă, Raport și pe copertele Word; CODEOWNERS activat; toate cele 131 de issues deschise asignate (D 28, M 20, K 23, A 40, R 20) (David).
- 2026-11-26 — pe sarcinile notate ale lui D, **David scrie codul**, iar asistentul explică pe pași, cu fragmente parțiale, și face review. Documentația (Raport, ghiduri) o poate redacta asistentul (David).
- 2026-11-26 — David lucrează în **VS Code** (Extension Pack for Java, JDK 21) și prezintă la final în **IntelliJ**; instrucțiunile de rulare se dau pentru VS Code (David).
- 2026-11-26 — Raportul cap. 9–10 descrie securitatea ca „proiectată” și are tabele de stadiu datate 26.11 (David).
- 2026-12-02 — termenul Raportului a fost amânat de coordonator pentru **02.12 seara**; colegii își revizuiesc capitolele până la **20:00**, D asamblează până la 22:00. Instrucțiunile: `docs/raport-tehnic/GHID-REVIZUIRE.md` + comentarii în #42, #64, #85, #105 (David).
- 2026-12-07 — **excepție** de la regula din 26.11: la cererea lui David, asistentul a scris entitățile `User`, `Authority`, `UserProfile` și enum-ul `Role` din D-S3-02; restul sarcinii (`Wallet`, `WalletTransaction`, repository-urile) și sarcinile următoare le scrie tot David (David).
- 2026-12-07 — după observațiile coordonatorului la Raportul Tehnic, arhitectura devine **api-gateway + user-service + auction-service**: ofertele sunt modulul `bid` (M), iar notificările live modulul `live` (R), ambele în auction-service. Conturile stau în `users` + `authorities`, exact ca în Lecția 4, slide 17, iar `username` e identitatea peste tot. `V1__init.sql` s-a rescris o dată (toți rulează `docker compose down -v`). Raportul s-a scurtat la 8 capitole și se retrimite; ghidurile și issues s-au refăcut pentru S3–S4 ([ADR-005](docs/decisions/ADR-005-arhitectura-simplificata.md)) (David).

## Capcane cunoscute

- **Enum-uri JPA pe MySQL:** Hibernate 7 mapează `@Enumerated(EnumType.STRING)` implicit pe tipul MySQL `ENUM`, iar coloanele noastre sunt `VARCHAR(20)` → `ddl-auto: validate` pică. Se pune `@JdbcTypeCode(SqlTypes.VARCHAR)` pe câmp.
- Testele din `user-service` rulează pe H2 cu `create-drop` și Flyway oprit (`application-test.yml`), deci `V1__init.sql` (CHECK-uri, unicități) nu e verificat în CI; `ddl-auto: validate` poate pica abia în Docker.
- `user-service/src/main/resources/application.yml` are o valoare implicită publică pentru `JWT_SECRET`; un JAR pornit fără variabilă rulează cu ea.
- `scripts/github/setup.sh` are `"required_status_checks": null` și 0 aprobări: nimic nu blochează tehnic merge-ul; „CI verde” e doar regulă de echipă.
- **Docker Desktop pe Windows:** fișierele-socket rămase în `%LOCALAPPDATA%\Docker\run` (reparse point AF_UNIX) nu se pot șterge din Windows (eroarea 1920); se șterg din WSL: `wsl -d docker-desktop -- rm -f /mnt/host/c/Users/<user>/AppData/Local/Docker/run/<fișier>`, apoi `wsl --terminate docker-desktop`.
- **XAMPP ocupă portul 3306:** se pornește Compose cu `MYSQL_HOST_PORT=3307`, iar serviciile din IDE cu `DB_PORT=3307`.
- **`tools/docgen/build.sh`:** Word (COM, `update_fields.ps1`) ține `.docx`-urile blocate cât rulează; `git reset`/checkout pe ele pică până se termină procesul (nu-l opri forțat).
- Nu există `pom.xml` rădăcină: fiecare serviciu se construiește din folderul lui (`./mvnw`).
- `scripts/github/create_issues.py` pică în consola Windows la caracterele cu diacritice (UTF-8); neremediat (ocolire probabilă, netestată: `PYTHONIOENCODING=utf-8`).
- Docs pentru oameni despre Docker/porturi: `docs/team/README.md` (depanare).
- Raportul Tehnic (cap. 4) descrie securitatea (`users`/`authorities` + JWT) ca proiectată; în cod, gateway-ul are încă `anyExchange().permitAll()`.
- **`users`/`authorities` sunt exact ca în Lecția 4, slide 17** (inclusiv `VARCHAR(45)` în `authorities`); `email`, `display_name`, `created_at` stau în `user_profiles` (1:1). Înregistrarea salvează prin JPA; `JdbcUserDetailsManager` servește la login.
- **`AUCTION_ENDED` pleacă după decontare** (architecture §6.2). În S3, jobul închide licitația ca `PENDING`, fără eveniment, iar front-end-ul reîncarcă detaliile când cronometrul ajunge la zero. Evenimentul, împreună cu `AUCTION_WON` și `AUCTION_SOLD`, vine în S4, cu decontarea.
- **Trei membri în auction-service (K, M, R):** fiecare lucrează doar în pachetul lui (`auction`, `bid`, `live`). Fișierele comune (`pom.xml`, `application.yml`, handler-ul de erori, migrațiile) se schimbă prin PR revizuit de K; `@TransactionalEventListener(AFTER_COMMIT)` nu rulează dacă evenimentul nu e publicat într-o tranzacție.

- **Unelte locale:** hook-ul GateGuard cere, la prima modificare a fiecărui fișier și la comenzile Bash „distructive”, referințele, scopul și instrucțiunea citată; în PowerShell, `gh ... --jq '...'` se strică la ghilimele, deci `gh` cu `--jq` se rulează din Bash.

## Unde am rămas

Actualizat 2026-12-07, prima zi din sprintul S3 (07.12–20.12).

- **Raportul Tehnic:** coordonatorul a cerut 5 remedieri:
  - mai puțină redundanță;
  - o arhitectură mai simplă;
  - diagramele de clase și use case după Lecția 1, slide 8–11;
  - diagrama bazei de date;
  - `users`/`authorities` după Lecția 4, slide 17.
- **Remedierea** e în `develop` (PR #156, merge-uit pe 07.12):
  - ADR-005 + contractele v2 (`b5765b0`);
  - diagramele refăcute (`eb49ac8`);
  - Raportul scurtat la 8 capitole / 40 de pagini (`703bbd8`);
  - codul și infrastructura pe 2 servicii (`8dae69f`);
  - ghidurile, backlog-ul și Carta pentru S3–S4 (`b55a5ed`);
  - `scripts/github/sync_issues.py` (`71b2140`), aplicat pe 07.12: 61 de issues create, 19 povești US actualizate, 110 sarcini vechi închise ca „not planned”, milestone-urile S0–S2 închise; toate cele 80 de issues deschise (S3: 46, S4: 34) au responsabil.

  Verificat pe 07.12 într-un worktree curat:
  - `./mvnw verify` e verde în toate trei serviciile, inclusiv `MySqlSchemaTests` pe MySQL 8.4;
  - stack-ul nou pornește cu toate containerele `healthy`, iar Flyway aplică ambele V1;
  - gateway-ul rutează `/api/*` și `/ws` (101 pentru origini `localhost`, 403 pentru altele).

- **Raportul la 9 pagini** (maximum 12, la cererea lui David): PR #218 (`docs/raport-scurt` → `develop`), deschis pe 07.12.
  - Conține exact cele 4 părți cerute la curs: modelul de dezvoltare, roluri, baza de date, arhitectura (diagrama de clase + use case).
  - `users(username, password, enabled)` și `authorities(username, authority)` sunt exact ca în Lecția 4, slide 17; profilul e în `user_profiles` (1:1). `V1__init.sql` din user-service e rescris din nou.
  - Issues #158 (D-S3-02) și #159 (D-S3-03) sunt actualizate. PDF-ul a fost verificat vizual.
- **Rămâne:**
  - pe calculatorul lui David rulează încă stack-ul vechi cu 5 servicii (pornește singur cu Docker Desktop): după merge, `docker compose down -v`, apoi `docker compose up -d --build`;
  - retrimiterea Raportului și mesajul pentru echipă.
- **D-S3-02 (fostul D-S1-01):** `User` (users + `authorities` ca `@ElementCollection` de `Authority`), `UserProfile` (`@MapsId` pe username) și `Role` (cu `authority()` → `ROLE_USER`/`ROLE_ADMIN`) sunt scrise de asistent, **necomise**, pe `develop`, alături de `TransactionType.java` al lui David. Verificate pe 07.12: `./mvnw verify` verde, o probă salvare + citire pe MySQL 8.4 (în tranzacție anulată) trece, iar user-service pornește healthy în Compose cu `ddl-auto: validate`. Rămân `Wallet`, `WalletTransaction` și repository-urile (`docs/team/D.md` §6–7); David mută fișierele pe `d/user-gateway` și le comite acolo.
- **Mediul:** Docker merge, dar Spring Boot Extension Pack pentru VS Code nu e instalat încă.
- **Ramurile colegilor:** `m/bidding`, `k/auction`, `a/frontend` și `r/devops` n-au lucru peste schelet, deci simplificarea nu strică munca nimănui. Tag-urile `v0.x` nu există.
- **Rămase deschise:** board-ul GitHub Project (cere `gh auth refresh -s project`).

Istoricul sesiunilor: `docs/jurnal.md`.

