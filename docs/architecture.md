# Arhitectura sistemului

Responsabil: **M** (Technical Lead). Versiunea **v2**, 07.12.2026: arhitectura simplificată ([ADR-005](decisions/ADR-005-arhitectura-simplificata.md)).
Detaliile endpoint-urilor sunt în [api-contracts.md](api-contracts.md). Structura bazei de date este în [database/README.md](database/README.md). Deciziile de arhitectură sunt în [decisions/](decisions/README.md).

## 1. Scop și context

**Live Auction App** este o platformă de licitații în timp real cu monede virtuale:

- Utilizatorii primesc 1000 de monede la înregistrare.
- Fiecare utilizator poate crea licitații și poate licita la licitațiile altora.
- Toți cei care urmăresc o licitație văd instantaneu prețul, istoricul și cronometrul.
- Banii se rezervă la licitare, se eliberează când ești depășit și se decontează automat la final (câștigătorul plătește, vânzătorul încasează).

**Cerințele obligatorii ale cursului:**
- cel puțin 2 microservicii Spring Boot, cu comunicare REST între ele;
- bază de date SQL;
- Docker și Docker Compose;
- implementare în cloud;
- testare cu Postman și front-end;
- diagrame UML de clase și use case.

Sistemul are **două microservicii**, câte unul pentru fiecare domeniu: conturi și bani (user-service), respectiv licitații (auction-service). Ofertele și notificările live lucrează pe datele licitației, așa că sunt module ale auction-service, nu servicii separate.

## 2. Vedere de ansamblu

![Diagrama de componente](diagrams/png/component.png)

| Componentă | Port | Responsabilitate | Date | Responsabil |
|---|---|---|---|---|
| frontend (React + nginx) | 3000 (5173 dev) | interfața web, conexiunea STOMP, cronometre | — | A |
| api-gateway | 8080 | punct unic de intrare: rutare, validare JWT, propagarea identității, CORS, proxy WebSocket | — | D |
| user-service | 8081 | conturi și roluri (`users`, `authorities`), autentificare (emitere JWT), portofel, rezervări, decontări | `user_db` | D |
| auction-service | 8082 | licitații, fotografii, ciclul de viață, oferte, notificări live (STOMP) | `auction_db` | K, M, R |
| MySQL 8.4 | 3306 | o instanță, două scheme, un utilizator per serviciu | — | K (design), R (operare) |

**auction-service este împărțit pe module** (pachete Java), fiecare cu un responsabil:

| Pachet | Responsabil | Conține |
|---|---|---|
| `auction` | K | licitații, fotografii, `AuctionLifecycleJob` (pornirea și închiderea automată) |
| `bid` | M | plasarea ofertelor (lock, anti-sniping), istoricul ofertelor |
| `live` | R | configurarea STOMP, autentificarea la `CONNECT`, trimiterea evenimentelor |
| `client` | K și M | `WalletClient` (apelurile către user-service) și implementarea lui `stub` |
| `config`, `exception` | K | configurarea comună, `@RestControllerAdvice` |

## 3. Comunicare

| Tip | De la → la | Mecanism | Exemple |
|---|---|---|---|
| Public sincron | browser → gateway → serviciu | REST/JSON prin HTTP | `POST /api/bids`, `GET /api/auctions` |
| Intern sincron | auction-service → user-service | REST/JSON pe rețeaua Docker, cu `X-Internal-Key` | `PUT /internal/wallet/reservations` |
| Evenimente în proces | modulele `auction` și `bid` → modulul `live` | `ApplicationEventPublisher` + `@TransactionalEventListener(AFTER_COMMIT)` | `BID_PLACED`, `OUTBID` |
| Push către browser | auction-service → browser | STOMP peste WebSocket (prin gateway) | `/topic/auctions/42` |

**Singurul client între servicii este `WalletClient`**, din auction-service:

| Endpoint în user-service | Folosit de | Când |
|---|---|---|
| `PUT` / `DELETE /internal/wallet/reservations` | modulul `bid` | rezervarea la ofertă, eliberarea fostului lider |
| `POST /internal/wallet/settlements` | modulul `auction` | decontarea la închidere |

`WalletClient` folosește `RestClient` sau o interfață `@HttpExchange`:
- **Timeouts:** connect 2 s, read 5 s.
- **Stub:** are o implementare în memorie, activată cu profilul `stub`, ca modulele să poată fi dezvoltate înainte ca user-service să fie gata ([ADR-003](decisions/ADR-003-rest-clients-stub-profile.md)).

## 4. Modelul de securitate

![Autentificare și propagarea identității](diagrams/png/sequence-login.png)

1. **Conturi și roluri:**
   - Se folosește schema JDBC standard din Spring Security: `users(username, password, enabled)` și `authorities(username, authority)`.
   - user-service autentifică cererile cu `DaoAuthenticationProvider` peste `JdbcUserDetailsManager`.
   - Parolele se salvează doar ca hash BCrypt.
2. **Emiterea tokenului:**
   - Tokenul este un JWT HS256, cu `sub` = username și `roles` = autoritățile (`ROLE_USER`, `ROLE_ADMIN`), valabil 60 de minute.
   - Secretul `JWT_SECRET` (≥ 32 de octeți) e partajat cu gateway-ul și cu auction-service, care îl folosește doar pentru WebSocket.
3. **Validarea la gateway:**
   - api-gateway validează JWT-ul pentru tot traficul HTTP.
   - Șterge header-ele `X-User-Name` și `X-Internal-Key` trimise de client, apoi adaugă `X-User-Name` din token.
   - Serviciile au încredere în acest header și nu parsează JWT-uri ([ADR-002](decisions/ADR-002-gateway-auth-internal-key.md)).
   - Rutele publice sunt listate în [api-contracts.md §2.3](api-contracts.md#23-rute-publice-fără-jwt).
4. **API intern:**
   - `/internal/**` nu are rută în gateway, așa că primește 404 din exterior.
   - user-service verifică header-ul `X-Internal-Key`.
   - În producție, porturile 8081 și 8082 nu se publică.
5. **WebSocket:**
   - auction-service validează JWT-ul trimis în cadrul STOMP `CONNECT`; numele `Principal` devine username-ul.
   - Coada privată `/user/queue/notifications` e disponibilă doar conexiunilor autentificate.
   - Conexiunile anonime se pot abona doar la topicurile publice.
6. **Alte măsuri:**
   - Fotografiile primesc nume UUID, iar tipul și dimensiunea lor se verifică.
   - CORS se configurează doar în gateway.
   - Secretele vin din variabile de mediu: `.env`, care nu se comite.

## 5. Proprietatea datelor

Fiecare serviciu are **schema lui** și **utilizatorul lui MySQL**, cu drepturi doar pe propria schemă ([ADR-004](decisions/ADR-004-database-per-service.md)).

| Date | Proprietar | Ceilalți le obțin prin |
|---|---|---|
| utilizatori, roluri, portofele, rezervări, tranzacții, decontări | user-service (`user_db`) | `/api/users/*`, `/api/wallet/*`, `/internal/wallet/*` |
| licitații, fotografii, oferte | auction-service (`auction_db`) | `/api/auctions/*`, `/api/bids/*` |
| conexiuni și abonări WebSocket | auction-service (în memorie) | — |

**Reguli:**
- **Fără chei străine între scheme.** Coloanele `*_username` din `auction_db` sunt referințe logice spre `user_db.users.username`. În interiorul unei scheme, relațiile au chei străine reale (de exemplu `bids.auction_id → auctions.id`).
- **Username-ul nu se mai schimbă după înregistrare.** De aceea poate fi copiat în alte tabele fără sincronizare: istoricul ofertelor se afișează fără niciun apel la user-service.
- **Consistența dintre servicii** e asigurată de lock-ul pe licitație, de operațiile idempotente (rezervări, decontări) și de reîncercarea decontărilor `PENDING`.

## 6. Fluxuri principale

### 6.1 Plasarea unei oferte

![Plasarea unei oferte](diagrams/png/sequence-place-bid.png)

Totul se întâmplă în modulul `bid` din auction-service, într-o singură metodă `@Transactional`:

1. **Lock pe licitație.**
   - Rândul din `auctions` se citește cu `SELECT … FOR UPDATE` (`@Lock(PESSIMISTIC_WRITE)`).
   - Ofertele simultane la aceeași licitație se execută una după alta. Ofertele la licitații diferite nu se blochează între ele.
2. **Verificări, pe rândul blocat:**
   - 409 `AUCTION_NOT_ACTIVE` dacă licitația nu e `ACTIVE` sau dacă `endTime ≤ acum`;
   - 403 `OWN_AUCTION` dacă licitantul este vânzătorul;
   - 400 `BID_TOO_LOW` sub suma minimă: `startingPrice` dacă nu există oferte, altfel `currentPrice + minIncrement`.
3. **Rezervarea fondurilor.**
   - Se apelează `PUT /internal/wallet/reservations` pentru licitant: rezervarea lui devine noua sumă.
   - Un 409 `INSUFFICIENT_FUNDS` se propagă. Un timeout dă 503 `SERVICE_UNAVAILABLE`.
4. **Actualizarea licitației.**
   - Se actualizează `currentPrice`, `highestBidderUsername`, `bidCount` și se aplică anti-sniping (mai jos).
   - Se inserează oferta în `bids`.
5. **Eliberarea fostului lider.** Dacă liderul anterior e altul decât licitantul, se cheamă `DELETE` pe rezervarea lui. La eșec doar se loghează: decontarea finală o eliberează oricum.
6. **Commit, apoi notificările.**
   - Modulul `bid` publică `BidPlacedEvent` și, dacă liderul s-a schimbat, `OutbidEvent`.
   - Modulul `live` le primește **după commit** și trimite `BID_PLACED` pe topicul licitației, respectiv `OUTBID` liderului anterior.

> **Regula de prezentat:** tot ce mișcă bani se întâmplă **cât timp ținem lock-ul licitației**. După commit se trimit doar notificările.

**Anti-sniping.** Dacă oferta vine cu mai puțin de 30 s înainte de `endTime`, atunci `endTime += 30 s` și `extensionCount++`.

**Alternative și limitări:**
- **Optimistic locking:** varianta cu `@Version` și reîncercare este analizată în [ADR-001](decisions/ADR-001-bid-concurrency.md).
- **Limitare cunoscută:** dacă commit-ul eșuează după pasul 3, rezervarea rămâne în user-service până la decontare. Decontarea eliberează toate rezervările licitației (§10).

### 6.2 Ciclul de viață și închiderea automată

![Diagrama de stări a licitației](diagrams/png/state-auction.png)

În modulul `auction` rulează `AuctionLifecycleJob`, cu `@Scheduled(fixedDelay = 1000)` și `Clock` injectat:

- **Pornire.** `SCHEDULED → ACTIVE` când `startTime ≤ acum`, apoi evenimentul `AUCTION_STARTED`.
- **Închidere.** `ACTIVE → ENDED` când `endTime ≤ acum`:
  1. lock pe rând și re-verificare (anti-sniping poate fi mutat `endTime`);
  2. `status = ENDED`, `winnerUsername` și `finalPrice` din `highestBidderUsername` / `currentPrice`, `settlementStatus = PENDING`;
  3. commit.
- **Decontare.** `POST /internal/wallet/settlements`:
  - la succes: `settlementStatus = DONE`, apoi `AUCTION_ENDED` (topic), `AUCTION_WON` (câștigător) și `AUCTION_SOLD` (vânzător);
  - la eșec: rămâne `PENDING` și se reîncearcă la fiecare tick (decontarea e idempotentă per `auctionId`).

![Activitatea jobului de ciclu de viață](diagrams/png/activity-auction-lifecycle.png)

![Închiderea și decontarea](diagrams/png/sequence-auction-close.png)

## 7. Timp real

- **Endpoint:** STOMP peste WebSocket simplu, la `/ws`, servit de auction-service. Front-end-ul se conectează relativ, la `ws(s)://<host>/ws`; nginx sau Vite fac proxy către gateway, care face proxy către auction-service.
- **Broker:** simple broker în memorie. Topicul public este `/topic/auctions/{id}`, iar coada privată `/user/queue/notifications`, cu `convertAndSendToUser(username, …)`.
- **Mesaje:** anvelopa `{type, auctionId, serverTime, data}` și cele 6 tipuri de evenimente sunt descrise în [api-contracts.md §9](api-contracts.md#9-websocket--stomp-și-evenimente).
- **Cronometru:** front-end-ul calculează `offset = serverTime − ceasClient` la fiecare mesaj și la `GET /api/auctions/{id}`, apoi afișează `endTime − (ceasClient + offset)`. Nu folosește ceasul brut al clientului, care poate fi decalat cu minute.
- **Reconectare:** la reconectare, front-end-ul reîncarcă detaliile și istoricul prin REST, ca să nu piardă evenimente.

## 8. Implementare și operare

![Diagrama de implementare](diagrams/png/deployment.png)

- **Local:**
  - `docker compose up -d --build` pornește MySQL, api-gateway, user-service, auction-service și front-end-ul, cu healthcheck-uri și limită de 512 MB per serviciu Java.
  - `docker-compose.override.yml` publică portul MySQL și porturile serviciilor pentru dezvoltare.
- **CI:** GitHub Actions construiește și testează doar componentele modificate. PR-urile spre `main` construiesc tot.
- **CD și cloud (R, S4):**
  - imaginile se publică în GHCR la push pe `main`;
  - o mașină virtuală rulează `docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d`;
  - deploy-ul se face prin SSH din GitHub Actions;
  - sunt deschise doar porturile 80, 443 și 22;
  - alegerea furnizorului de cloud se documentează în ADR-006.

## 9. Decizii și alternative

| Decizie | Alternativă respinsă | Motiv |
|---|---|---|
| 2 microservicii, cu module în auction-service ([ADR-005](decisions/ADR-005-arhitectura-simplificata.md)) | 4 microservicii în spatele gateway-ului (v1) | cerința cursului e „minim 2”; ofertele și notificările lucrează pe datele licitației |
| Schema Spring Security `users` + `authorities` ([ADR-005](decisions/ADR-005-arhitectura-simplificata.md)) | tabel propriu cu coloana `role` | modelul din curs; `JdbcUserDetailsManager` funcționează fără cod propriu |
| Lock pesimist pe rândul licitației ([ADR-001](decisions/ADR-001-bid-concurrency.md)) | `@Version` + reîncercare | ordine strictă a ofertelor, simplu de explicat și de testat |
| Autentificare la gateway + cheie internă ([ADR-002](decisions/ADR-002-gateway-auth-internal-key.md)) | fiecare serviciu validează JWT-ul | un singur loc pentru securitate, servicii mai simple |
| RestClient + profil `stub` ([ADR-003](decisions/ADR-003-rest-clients-stub-profile.md)) | Feign / WebClient | parte din Spring Framework 7, fără dependențe în plus |
| Database-per-service pe o instanță ([ADR-004](decisions/ADR-004-database-per-service.md)) | o singură schemă comună | izolare reală între servicii, cost mic |
| Evenimente Spring în proces pentru notificări | broker de mesaje (RabbitMQ / Kafka) | cine produce evenimentele și cine le trimite sunt în același serviciu |
| Docker DNS + variabile de mediu | Config Server, Service Registry (Eureka) | 2 servicii fixe într-o singură rețea Compose |
| Controllere REST cu DTO-uri | Spring Data REST | contracte stabile, validare și coduri de eroare controlate |

## 10. Limitări cunoscute și evoluții

- **Consistența între servicii:**
  - e asigurată prin lock, idempotență și reîncercări, fără tranzacții distribuite;
  - un commit eșuat după rezervare lasă o rezervare „orfană” până la decontare;
  - evoluție: transactional outbox sau saga.
- **Notificările sunt best effort.** Un eveniment pierdut se recuperează prin REST la reîncărcare. Evoluție: RabbitMQ (STOMP broker relay).
- **O singură instanță de auction-service:** simple broker-ul și jobul programat presupun asta. Scalarea orizontală ar cere un broker extern și un lock distribuit pentru job (de exemplu ShedLock).
- **Reziliență:** fără circuit breaker (evoluție: Resilience4j).
- **Securitate:**
  - JWT HS256 cu secret partajat, fără revocare (logout = ștergerea tokenului din client);
  - evoluție: RS256 + JWKS, refresh tokens.
- **Stocare:** fotografiile stau pe un volum Docker local (evoluție: stocare obiect, de tip S3/Blob).
