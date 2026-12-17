# Ghidul lui K — Scrum Master · modulul `auction` din auction-service + baza de date

## 1. Pe scurt

- **Deții:**
  - modulul `auction` din `auction-service`: licitații, fotografii, ciclul de viață;
  - fișierele comune ale serviciului: `config/`, `exception/`, `pom.xml`, `application*.yml`, migrațiile;
  - `WalletClient` (modulul `client`), împreună cu M;
  - designul bazei de date (`docs/database/`).
- **Ramura ta:** `k/auction`. PR-urile tale le revizuiește **M**; tu revizuiești PR-urile lui **A** și pe cele ale lui M și R care ating fișierele comune din auction-service.
- **Rolul de curs:** Scrum Master. Conduci ceremoniile, ții board-ul la zi și elimini blocajele.
- **Ce s-a schimbat pe 07.12** ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)):
  - auction-service găzduiește acum și modulele `bid` (M) și `live` (R); tu ești gazda serviciului;
  - tabelul `items` a dispărut: titlul și descrierea stau în `auctions`, iar fotografiile în `auction_photos`;
  - nu mai există `/internal/auctions/...` și nici `/internal/events`: M blochează direct rândul din `auctions` prin repository-ul tău, iar evenimentele tale ajung la `live` ca evenimente Spring;
  - vânzătorul, liderul și câștigătorul sunt `username`-uri (`sellerUsername`, `highestBidderUsername`, `winnerUsername`).
- **Primele 3 acțiuni din S3:**
  1. sprint planning pe 07.12, cu issues-urile noi (K-S3-07);
  2. entitățile `Auction`, `AuctionPhoto` și `AuctionRepository.findByIdForUpdate`, de care depinde M (K-S3-01);
  3. handler-ul comun de erori (K-S3-02), folosit de toate modulele.
- **Ai un `Clock` injectat în auction-service** (`ClockConfig`). Folosește-l peste tot în loc de `Instant.now()`, ca să poți testa ciclul de viață cu timp fix.

## 2. Rolul tău

| Responsabilitate | Frecvență |
|---|---|
| Sprint planning (45 min): obiectivul sprintului și issues mutate în milestone; A aduce prioritățile | prima zi a fiecărui sprint |
| Stand-up asincron: citești mesajele „Ieri / Azi / Blocaje” până la 22:00 și reacționezi la blocaje | zilnic |
| Sprint review (25 min, demo) + retrospectivă (20 min, o acțiune concretă de îmbunătățire) | ultima zi a sprintului |
| Ții board-ul la zi (coloanele Todo / In progress / In review / Done) | de 2–3 ori pe săptămână |
| Escaladezi blocajele nerezolvate în 48 h către D (check-in săptămânal de 15 min) | săptămânal |
| Ești gazda auction-service: revizuiești PR-urile lui M și R care ating fișierele comune | la cerere, în 24 h |
| Verifici că fiecare migrație nouă respectă designul și convențiile bazei de date | la fiecare migrație |

## 3. Ce deții

| Al tău | Doar prin PR, cu proprietarul ca reviewer |
|---|---|
| `auction-service/**/auction/**`, `config/`, `exception/`, `AuctionServiceApplication`, `pom.xml`, `application*.yml`, `db/migration/` | `bid/` (M), `live/` (R), `client/` (împreună cu M) |
| `docs/database/**` (README + diagramele ER) | `user-service/**/db/migration` (D): le revizuiești, nu le scrii; `docs/api-contracts.md` (M), `docker-compose*.yml` (R) |

**Nu atinge** `user-service/`, `api-gateway/` și `frontend/`.

## 4. Setup (o singură dată)

1. **Instalează:**
   - Git;
   - Docker Desktop cu WSL2;
   - JDK 21 Temurin (<https://adoptium.net/temurin/releases/?version=21>);
   - IntelliJ IDEA (licența de student);
   - Postman;
   - MySQL Workbench (<https://dev.mysql.com/downloads/workbench/>), pentru diagramele EER.
2. **Clonează și configurează:**
   ```bash
   git clone https://github.com/seba-dvd/live-auction-app.git
   cd live-auction-app
   git checkout k/auction
   git merge origin/develop            # aduce arhitectura simplificată
   cp .env.example .env
   docker compose down -v              # o singură dată după 07.12: schemele s-au rescris
   docker compose up -d --build
   ```
3. **Conectează MySQL Workbench:** `localhost:3306`, utilizator `auction_service`, parolă `auction-service-dev-pw` (sau `root` / `root-dev-password` pentru ambele scheme).
4. **Deschide `auction-service/pom.xml` în IntelliJ** (SDK 21).

## 5. Cum rulezi și testezi partea ta

**auction-service în IntelliJ, restul în Docker:**
```bash
docker compose stop auction-service
# în .env decomentează DOCKER_AUCTION_SERVICE_URL=... și DOCKER_AUCTION_SERVICE_WS_URL=...
docker compose up -d
```
Rulează `AuctionServiceApplication` din IntelliJ. Fotografiile se salvează local în `auction-service/uploads/`, care e ignorat de git.

**Fără user-service:** rulează cu profilul `stub`. `WalletClient` folosește atunci implementarea din memorie.

**Testare directă**, cu header-ul pe care îl pune gateway-ul:
```bash
curl -s -X POST http://localhost:8082/api/auctions -H "X-User-Name: ion.vanzatorul" -H "Content-Type: application/json" \
     -d '{"title":"Aparat foto","description":"Funcțional","startingPrice":100,"minIncrement":10,"startTime":"2026-12-10T18:00:00Z","endTime":"2026-12-10T19:00:00Z"}'
curl -s "http://localhost:8082/api/auctions?status=ACTIVE&page=0&size=12"
```

**Teste și imagine:**
- **Teste:** `./mvnw -B verify`. În profilul `test`, jobul programat e oprit (`app.scheduling.enabled=false`), deci îl apelezi direct din test, cu un `Clock` fix. `MySqlSchemaTests` verifică migrațiile față de entități când Docker merge.
- **Reconstruiește doar containerul:** `docker compose up -d --build auction-service`.

## 6. Plan pe sprinturi

Sprinturile S0–S2 s-au încheiat cu Raportul Tehnic. Pe 07.12 arhitectura s-a simplificat ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)), iar sarcinile de cod rămase s-au rescris mai jos, pentru S3 și S4. Issues-urile vechi s-au închis cu trimitere la ADR-005.

### S3 · Timp real & integrare (07.12–20.12)

- [ ] **K-S3-01 · Entitățile Auction, AuctionPhoto și AuctionRepository**
  - **Ce:**
    - `Auction` și `AuctionPhoto` pe tabelele din `V1__init.sql`, cu enum-urile `AuctionStatus` și `SettlementStatus` (`@JdbcTypeCode(SqlTypes.VARCHAR)`);
    - metodele de stare din entitate, de exemplu `start()` și `end()`;
    - `AuctionRepository` cu `findByIdForUpdate` (`@Lock(PESSIMISTIC_WRITE)`), a cărui semnătură o stabilești cu M în prima zi.
  - **Gata când:** `MySqlSchemaTests` trece cu Docker pornit, iar serviciul pornește pe MySQL din Compose cu `ddl-auto: validate`.
  - **Depinde de:** —
  - **Etichete:** `area:auction` `type:feature` `priority:must`
- [ ] **K-S3-02 · Erorile comune: handler-ul ProblemDetail și codurile licitațiilor**
  - **Ce:** un singur `@RestControllerAdvice` pentru tot serviciul (ProblemDetail + `code`, `VALIDATION_FAILED` cu `errors[]`, `INTERNAL_ERROR` fără detalii) și o excepție de bază (`ApiException`, cu `status` și `code`) pe care o folosesc și M și R.
  - **Gata când:** un corp invalid dă 400 `VALIDATION_FAILED` cu lista câmpurilor; un test `@WebMvcTest` trece.
  - **Depinde de:** —
  - **Etichete:** `area:auction` `type:feature` `priority:must`
- [ ] **K-S3-03 · POST /api/auctions și GET /api/auctions/mine**
  - **Ce:**
    - validările din [contracte §6.1](../api-contracts.md#61-post-apiauctions-jwt): titlu, descriere, prețuri, timpi, durata între 1 minut și 7 zile;
    - vânzătorul vine din `X-User-Name`, iar statusul inițial se decide cu `Clock`;
    - `GET /api/auctions/mine`, paginat.
  - **Gata când:** răspunde 201 cu `Location` și 400 `INVALID_AUCTION_TIMES`; există teste unitare cu `Clock` fix.
  - **Depinde de:** K-S3-01, K-S3-02.
  - **Etichete:** `area:auction` `type:feature` `priority:must`
- [ ] **K-S3-04 · GET /api/auctions (filtru, paginare, sortare) și GET /api/auctions/{id}**
  - **Ce:** `PagedModel<AuctionSummary>` cu filtrul `status` și `AuctionDetails` cu `serverTime`.
  - **Gata când:** răspunsurile respectă exact formele din contracte §6.4–6.5; 404 `AUCTION_NOT_FOUND` e tratat.
  - **Depinde de:** K-S3-01.
  - **Etichete:** `area:auction` `type:feature` `priority:must`
- [ ] **K-S3-05 · Încărcarea și servirea fotografiilor**
  - **Ce:** `POST /api/auctions/{id}/photos` (maximum 5, jpeg/png/webp, 5 MB, nume UUID, doar vânzătorul) și `GET /api/auctions/photos/{filename}`.
  - **Gata când:** fiecare eroare din contracte §6.2 apare în Postman; un nume ca `../../etc/passwd` dă 404.
  - **Depinde de:** K-S3-03.
  - **Etichete:** `area:auction` `type:feature` `priority:should`
- [ ] **K-S3-06 · Jobul de ciclu de viață: SCHEDULED → ACTIVE → ENDED**
  - **Ce:**
    - `AuctionLifecycleJob` cu `@Scheduled(fixedDelay = 1000)` și `Clock`;
    - pornirea: `SCHEDULED → ACTIVE` și `AuctionStartedEvent`;
    - închiderea: lock, re-verificarea lui `endTime`, `ENDED`, câștigătorul și prețul final, `settlementStatus = PENDING`;
    - fiecare licitație în tranzacția ei.
  - **Gata când:** testele cu `Clock` fix acoperă pornirea, închiderea cu și fără oferte și prelungirea prin anti-sniping (licitația nu se închide înainte de noul `endTime`).
  - **Depinde de:** K-S3-01.
  - **Etichete:** `area:auction` `type:feature` `priority:must`
- [ ] **K-S3-07 · Ceremoniile S3: planning, review și retrospectivă**
  - **Ce:** sprint planning pe 07.12, cu issues-urile noi mutate în milestone-ul S3; board-ul la zi; sprint review și retrospectivă pe 20.12, cu o acțiune concretă.
  - **Gata când:** notele de review și acțiunea din retrospectivă sunt într-un issue.
  - **Depinde de:** —
  - **Etichete:** `area:docs` `type:chore` `priority:must`

### S4 · Cloud & final (04.01–17.01)

- [ ] **K-S4-01 · Decontarea la închidere și reîncercarea PENDING**
  - **Ce:**
    - după commit-ul închiderii, `WalletClient.settle(...)`, fără lock ținut pe durata apelului HTTP;
    - la succes: `settlementStatus = DONE` și `AuctionEndedEvent` (din care modulul `live` trimite `AUCTION_ENDED`, `AUCTION_WON`, `AUCTION_SOLD`);
    - la eșec: rămâne `PENDING` și se reîncearcă la fiecare tick.
  - **Gata când:** cu user-service oprit, licitația rămâne `PENDING`; după repornire se decontează o singură dată.
  - **Depinde de:** K-S3-06, D-S4-01, M-S3-02.
  - **Etichete:** `area:auction` `type:feature` `priority:must`
- [ ] **K-S4-02 · Postman: aserțiuni pentru auctions**
  - **Ce:** teste în tab-ul „Tests” pentru fiecare cerere a ta: status, câmpuri, coduri de eroare.
  - **Gata când:** folderul rulează verde în Newman (CI-ul lui R).
  - **Depinde de:** R-S4-02.
  - **Etichete:** `area:auction` `type:feature` `priority:must`
- [ ] **K-S4-03 · Diagramele de activitate și de stări după implementare**
  - **Ce:** actualizezi `activity-auction-lifecycle.puml`, `state-auction.puml` și `sequence-auction-close.puml` după codul real și le regenerezi.
  - **Gata când:** diagramele corespund codului de pe `develop`.
  - **Depinde de:** K-S4-01.
  - **Etichete:** `area:docs` `type:uml` `priority:should`
- [ ] **K-S4-04 · (opțional) Anularea unei licitații programate**
  - **Ce:** vânzătorul poate anula o licitație `SCHEDULED` (US-18); contractul se extinde prin PR aprobat de M.
  - **Gata când:** licitația anulată nu mai apare în liste; o licitație `ACTIVE` nu poate fi anulată.
  - **Depinde de:** K-S3-03.
  - **Etichete:** `area:auction` `type:feature` `priority:could`
- [ ] **K-S4-05 · (opțional) Căutare după titlu**
  - **Ce:** parametrul `q` pe `GET /api/auctions` (US-19), cu `LIKE` pe titlu.
  - **Gata când:** căutarea funcționează împreună cu filtrul și paginarea.
  - **Depinde de:** K-S3-04.
  - **Etichete:** `area:auction` `type:feature` `priority:could`
- [ ] **K-S4-06 · Ceremoniile S4 și retrospectiva întregului proiect**
  - **Ce:** planning pe 04.01, review pe 17.01 și o retrospectivă a întregului proiect: ce a mers, ce nu, ce ați face altfel.
  - **Gata când:** concluziile sunt notate într-un issue și folosite în prezentarea finală.
  - **Depinde de:** —
  - **Etichete:** `area:docs` `type:chore` `priority:must`

## 7. Specificație tehnică

### 7.1 Endpoint-uri pe care le expui

| Endpoint | Auth | Detalii |
|---|---|---|
| `POST /api/auctions` | JWT (`X-User-Name`) | [contracte §6.1](../api-contracts.md#6-auction-service-api-public) |
| `POST /api/auctions/{id}/photos` | JWT, doar vânzătorul | §6.2 |
| `GET /api/auctions/photos/{filename}`, `GET /api/auctions`, `GET /api/auctions/{id}` | public | §6.3–6.5 |
| `GET /api/auctions/mine` | JWT | §6.6 |

### 7.2 Ce consumi și ce oferi celorlalte module

- **Spre user-service:** doar `POST /internal/wallet/settlements`, prin `WalletClient.settle` (S4).
- **Spre modulul `bid` (M):** `AuctionRepository.findByIdForUpdate` și entitatea `Auction`; M actualizează prețul, liderul și `endTime` în tranzacția lui.
- **Spre modulul `live` (R):** evenimentele `AuctionStartedEvent` și `AuctionEndedEvent`, publicate cu `ApplicationEventPublisher` în tranzacția ta.

**Tabelele tale (`auction_db`):** `auctions` și `auction_photos`, cu detaliile în [database/README §4](../database/README.md#4-auction_db-auction-service-k). Indexurile pe `(status, start_time)` și `(status, end_time)` există pentru jobul tău.

**Clase recomandate:**
- `auction`: `Auction`, `AuctionPhoto`, `AuctionStatus`, `SettlementStatus`, `AuctionRepository`, `AuctionPhotoRepository`, `AuctionService`, `PhotoService`, `AuctionLifecycleJob`, `AuctionController`, record-urile DTO și cele două evenimente;
- `exception`: `ApiException`, `GlobalExceptionHandler`.

### 7.3 Codul care previne greșelile clasice

**Timpul vine din `Clock`** (bean-ul există în `ClockConfig`). În teste înlocuiești bean-ul cu `Clock.fixed(...)`:

```java
@Bean
Clock clock() {
    return Clock.systemUTC();
}
```

**Lock-ul pe licitație** la închidere: același `findByIdForUpdate` pe care îl folosește M la oferte, deci oferta și închiderea se execută una după alta.

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select a from Auction a where a.id = :id")
Optional<Auction> findByIdForUpdate(@Param("id") Long id);
```

### 7.4 Decizii și capcane

- **Închiderea în doi pași:**
  1. tranzacția 1: lock, re-verificare, `ENDED` + `PENDING`, apoi commit;
  2. **după** commit, apelul HTTP de decontare (S4).

  Nu ține lock-ul bazei de date pe durata unui apel HTTP.
- **Re-verifică `endTime` după lock:** între interogare și lock, anti-sniping-ul poate muta sfârșitul.
- **Un singur tick lent nu blochează următorul:** `fixedDelay` așteaptă terminarea tick-ului. Procesează licitațiile pe rând, fiecare în tranzacția ei, ca o eroare să nu oprească restul.
- **Fotografii:**
  - verifică tipul real (primii octeți sau `ImageIO`), nu doar `Content-Type`-ul trimis de client;
  - numele de pe disc este UUID + extensie;
  - nu construi niciodată calea din `{filename}` fără să validezi formatul UUID (atacuri de tip `../../`).
- **Câmpuri:**
  - `currentPrice` pornește egal cu `startingPrice`;
  - `bidCount = 0` înseamnă „fără oferte”, deci `winnerUsername` și `finalPrice` rămân `null` la închidere.
- **`@Scheduled` în teste:** e oprit în profilul `test`. Apelează direct `auctionLifecycleJob.tick()`.
- **Evenimentele** se publică în metode `@Transactional`. Listener-ii lui R sunt `AFTER_COMMIT` și nu rulează dacă nu există o tranzacție activă.

> **Spring Boot 4 vs. tutoriale Boot 3**
> - Hibernate 7 + MySQL: în acest proiect `Instant` se mapează pe `DATETIME(6)` prin `hibernate.type.preferred_instant_jdbc_type: TIMESTAMP` (deja configurat). Nu schimba coloanele în `TIMESTAMP`.
> - Upload multipart: limitele sunt în `spring.servlet.multipart.*` (deja 5 MB / 30 MB). Pentru excepția de dimensiune, prinde `MaxUploadSizeExceededException` și transform-o în `PHOTO_TOO_LARGE`.
> - `@ConditionalOnProperty` și `@EnableScheduling` funcționează la fel. Vezi `SchedulingConfig`.
> - În teste: `@MockitoBean` în loc de `@MockBean`; `@DataJpaTest` este în `org.springframework.boot.data.jpa.test.autoconfigure`.

## 8. Dependențe

| Aștepți de la | Ce | Cum te deblochezi |
|---|---|---|
| D | decontările (`/internal/wallet/settlements`) | `StubWalletClient` (răspunde 200) |
| M | `WalletClient` (interfața și stub-ul) | M îl scrie la începutul S3 |
| D | gateway cu JWT | trimiți manual `X-User-Name` |

| Așteaptă de la tine | Ce | Când |
|---|---|---|
| M | `Auction` + `findByIdForUpdate`, handler-ul de erori | primele zile din S3 |
| R | `AuctionStartedEvent`, `AuctionEndedEvent` | S3 / S4 |
| A | listele, detaliile, crearea, fotografiile | S3 |
| echipa | ceremoniile și board-ul | fiecare sprint |

## 9. Documentație

| Ce | Fișier | Termen |
|---|---|---|
| Structura bazei de date (la fiecare migrație nouă) | `docs/database/README.md`, `docs/database/er-*.puml` | la schimbări |
| Diagramele de activitate, de stări, secvența de închidere | `docs/uml/activity-…`, `state-…`, `sequence-auction-close.puml` | S4 |
| ADR-004 (o schemă per serviciu) | `docs/decisions/ADR-004-database-per-service.md` | la schimbări |

## 10. Git zilnic

```bash
git checkout k/auction
git fetch origin && git merge origin/develop
# ... lucrezi ...
git status                                   # doar fișierele tale: auction/, config/, exception/, docs/database/
git add auction-service/ docs/database/
git commit -m "feat(auction): close expired auctions"
git push origin k/auction
gh pr create --base develop --head k/auction --title "feat(auction): lifecycle job" --body "Closes #<nr>"
```

**Conflicte de merge:** [CONTRIBUTING §5](../../CONTRIBUTING.md#5-conflicte-de-merge). Schemele se schimbă **doar** prin migrații noi `V2__…`; `V1__init.sql` nu se mai modifică.

## 11. Definition of Done

- [ ] `./mvnw -B verify` e verde, inclusiv `MySqlSchemaTests` când Docker merge;
- [ ] criteriile „Gata când…” sunt îndeplinite;
- [ ] tranzițiile de stare au teste cu `Clock` fix;
- [ ] contractele, colecția Postman, `docs/database/README.md` și diagramele ER sunt actualizate;
- [ ] PR-ul are CI-ul verde;
- [ ] funcționează în stack-ul complet.

## 12. Resurse și ajutor

- **Scrum Guide 2020:** <https://scrumguides.org/scrum-guide.html>
- **GitHub Projects:** <https://docs.github.com/en/issues/planning-and-tracking-with-projects>
- **Task scheduling în Spring:** <https://docs.spring.io/spring-framework/reference/integration/scheduling.html>
- **Spring Data JPA, paginare și sortare:** <https://docs.spring.io/spring-data/jpa/reference/repositories/query-methods-details.html>
- **Flyway:** <https://documentation.red-gate.com/fd/>
- **MySQL Workbench, reverse engineering:** <https://dev.mysql.com/doc/workbench/en/wb-reverse-engineering.html>
- **Pe cine întrebi:**
  - fluxul ofertelor și contractele: **M**;
  - decontările: **D**;
  - evenimentele WebSocket și Docker: **R**;
  - ce afișează UI-ul: **A**.
- **Dacă folosești un asistent AI:** pune-l să citească întâi ghidul acesta, `docs/api-contracts.md` și convențiile din `CONTRIBUTING.md` §6a.
