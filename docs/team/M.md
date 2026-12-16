# Ghidul lui M — Technical Lead · modulul `bid` din auction-service

## 1. Pe scurt

- **Deții:**
  - modulul `bid` din `auction-service`: plasarea ofertelor cu lock pe licitație și istoricul ofertelor;
  - clientul `WalletClient` (modulul `client`), împreună cu K;
  - `docs/api-contracts.md`, `docs/architecture.md`, ADR-urile și diagramele UML.
- **Ramura ta:** `m/bidding`. PR-urile tale le revizuiește **D**; tu revizuiești PR-urile lui **D** și **K**.
- **Rolul de curs:** Technical Lead. Aprobi orice schimbare de contract și ai ultimul cuvânt în disputele tehnice.
- **Ce s-a schimbat pe 07.12** ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)):
  - bidding-service nu mai există; lucrezi în `auction-service`, în pachetul `ro.unitbv.liveauction.auction.bid`;
  - lock-ul se ia direct pe rândul din `auctions` (tabelul lui K), prin `AuctionRepository.findByIdForUpdate`; dispar `auction_bid_state` și apelurile HTTP spre licitații și notificări;
  - singurul apel HTTP rămas este `WalletClient` → user-service (rezervări);
  - notificările pleacă spre modulul `live` (R) ca evenimente Spring, după commit.
- **Primele 3 acțiuni din S3:**
  1. confirmă contractele v2 și ADR-005 (M-S3-01);
  2. stabilește cu K semnătura `findByIdForUpdate` și câmpurile din `Auction` pe care le modifici;
  3. scrie `WalletClient` cu stub-ul (M-S3-02), ca să nu aștepți după D.
- **Fluxul cel mai complex al proiectului îți aparține:** `POST /api/bids`. Citește de două ori [architecture.md §6.1](../architecture.md#61-plasarea-unei-oferte) și [ADR-001](../decisions/ADR-001-bid-concurrency.md).

## 2. Rolul tău

| Responsabilitate | Frecvență |
|---|---|
| Revizuiești și aprobi orice PR care modifică `docs/api-contracts.md` | la cerere, în 24 h |
| Revizuiești PR-urile lui D și K (backend), cu atenție la contracte, tranzacții și teste | la cerere, în 24 h |
| Conduci ziua de integrare („merge day”) cu D: toate ramurile intră în `develop`, rulezi scenariul complet | o dată pe sprint, înaintea review-ului |
| Ții la zi `architecture.md` și ADR-urile; scrii un ADR pentru fiecare decizie nouă | la nevoie |
| Ții diagramele UML la zi cu codul real | la schimbări |
| Stabilești convențiile de cod (vezi `CONTRIBUTING.md` §6a) și le aplici în review-uri | continuu |
| Decizi în disputele tehnice (după ce asculți ambele variante) | la nevoie |

## 3. Ce deții

| Al tău | Doar prin PR, cu proprietarul ca reviewer |
|---|---|
| `auction-service/**/bid/**`, `auction-service/**/client/**` (cu K) | `auction-service/**/auction/**`, `config/`, `exception/`, `pom.xml`, `application.yml` (K); `live/` (R) |
| `docs/api-contracts.md`, `docs/architecture.md`, `docs/decisions/**`, `docs/uml/**` | `docs/database/**` (K), `docs/team/**` (D), `docker-compose*.yml`, `.github/` (R) |

**Fișierele comune din auction-service:** codurile de eroare ale ofertelor le adaugi în handler-ul comun al lui K, iar o migrație nouă pentru `bids` (`V2__…`) trece prin PR revizuit de K.

**Nu atinge** `user-service/`, `api-gateway/`, `frontend/` și pachetele `auction`, `live`. Când ai nevoie de ceva acolo, deschide un issue pentru proprietar.

## 4. Setup (o singură dată)

1. **Instalează:**
   - Git (<https://git-scm.com/downloads>);
   - Docker Desktop cu WSL2 (<https://www.docker.com/products/docker-desktop/>);
   - JDK 21 Temurin (<https://adoptium.net/temurin/releases/?version=21>);
   - IntelliJ IDEA (licența de student: <https://www.jetbrains.com/community/education/>), cu plugin-ul **PlantUML Integration**;
   - Postman (<https://www.postman.com/downloads/>).
2. **Clonează și configurează:**
   ```bash
   git clone https://github.com/seba-dvd/live-auction-app.git
   cd live-auction-app
   git checkout m/bidding
   git merge origin/develop            # aduce arhitectura simplificată
   cp .env.example .env
   docker compose down -v              # o singură dată după 07.12: schemele s-au rescris
   docker compose up -d --build
   ```
3. **Deschide `auction-service/pom.xml` în IntelliJ** (Open as Project, SDK 21). Folderul vechi `bidding-service` nu mai există; dacă ți-a rămas local, îl poți șterge.

## 5. Cum rulezi și testezi partea ta

**Varianta hibridă:** auction-service în IntelliJ, restul în Docker.
```bash
docker compose stop auction-service
# în .env decomentează DOCKER_AUCTION_SERVICE_URL=... și DOCKER_AUCTION_SERVICE_WS_URL=...
docker compose up -d
```
Rulează `AuctionServiceApplication` din IntelliJ. Serviciul apelează user-service pe `localhost:8081` (port publicat de `docker-compose.override.yml`).

**Fără user-service:**
- **Profilul `stub`:** rulează cu el (`-Dspring-boot.run.profiles=stub` sau „Active profiles: stub” în IntelliJ), iar `WalletClient` folosește implementarea din memorie.
- **MySQL temporar:** rulează `TestAuctionServiceApplication` (din `src/test`), care pornește un MySQL Testcontainers, fără Compose.

**Testare directă**, cu header-ul pe care îl pune gateway-ul:
```bash
curl -s -X POST http://localhost:8082/api/bids -H "X-User-Name: ana.pop" \
     -H "Content-Type: application/json" -d '{"auctionId":42,"amount":150}'
curl -s "http://localhost:8082/api/bids/auction/42?page=0&size=20"
```

**Teste și imagine:**
- **Teste:** `./mvnw -B verify` în `auction-service`. `MySqlSchemaTests` rulează doar dacă Docker merge și verifică migrațiile față de entități.
- **Reconstruiește doar containerul:** `docker compose up -d --build auction-service`.

## 6. Plan pe sprinturi

Sprinturile S0–S2 s-au încheiat cu Raportul Tehnic. Pe 07.12 arhitectura s-a simplificat ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)), iar sarcinile de cod rămase s-au rescris mai jos, pentru S3 și S4. Issues-urile vechi s-au închis cu trimitere la ADR-005.

### S3 · Timp real & integrare (07.12–20.12)

- [ ] **M-S3-01 · Confirmă contractele v2 și ADR-005**
  - **Ce:** citești `api-contracts.md` v2, `architecture.md` și ADR-005; corecturile le faci prin PR; treci aprobarea ta în „Istoricul versiunilor” al contractelor.
  - **Gata când:** contractele v2 au „Aprobat: M”, iar ADR-005 are statusul „Acceptat”.
  - **Depinde de:** —
  - **Etichete:** `area:docs` `type:docs` `priority:must`
- [ ] **M-S3-02 · WalletClient: interfața, HttpWalletClient și StubWalletClient**
  - **Ce:**
    - interfața `WalletClient` cu `reserve`, `release` și `settle` ([contracte §8.1](../api-contracts.md#81-user-service-responsabil-d));
    - `HttpWalletClient` cu `RestClient` (§7.3): connect 2 s, read 5 s, header-ul `X-Internal-Key`; 409 devine `INSUFFICIENT_FUNDS`, iar un timeout devine 503 `SERVICE_UNAVAILABLE`;
    - `StubWalletClient` (`@Profile("stub")`), în memorie: acceptă rezervările până la un sold fix, de exemplu 1000.
  - **Gata când:** serviciul pornește cu și fără profilul `stub`; maparea erorilor are teste (`MockRestServiceServer`).
  - **Depinde de:** —
  - **Etichete:** `area:bid` `type:feature` `priority:must`
- [ ] **M-S3-03 · Entitatea Bid și istoricul ofertelor**
  - **Ce:** `Bid` pe tabelul `bids`, `BidRepository` și `GET /api/bids/auction/{auctionId}` (`PagedModel<BidHistoryItem>`, cele mai noi primele).
  - **Gata când:** răspunsul respectă forma din [contracte §7.2](../api-contracts.md#72-get-apibidsauctionauctionidpage0size20-public); `MySqlSchemaTests` trece cu Docker pornit.
  - **Depinde de:** K-S3-01.
  - **Etichete:** `area:bid` `type:feature` `priority:must`
- [ ] **M-S3-04 · POST /api/bids: fluxul complet**
  - **Ce:** `BidService.placeBid`, într-o singură tranzacție ([architecture §6.1](../architecture.md#61-plasarea-unei-oferte)):
    - lock cu `AuctionRepository.findByIdForUpdate`;
    - verificările: 409 `AUCTION_NOT_ACTIVE`, 403 `OWN_AUCTION`, 400 `BID_TOO_LOW`;
    - rezervarea prin `WalletClient.reserve`;
    - actualizarea licitației și anti-sniping (sub 30 s rămase: `endTime += 30 s`, `extensionCount++`);
    - inserarea ofertei și eliberarea rezervării fostului lider (la eșec doar se loghează).
  - **Gata când:** răspunde 201 cu `{bidId, auctionId, amount, endTime, extended}`, iar fiecare cod de eroare din [contracte §7.1](../api-contracts.md#71-post-apibids-jwt) apare în Postman.
  - **Depinde de:** M-S3-02, M-S3-03, K-S3-01.
  - **Etichete:** `area:bid` `type:feature` `priority:must`
- [ ] **M-S3-05 · Evenimentele BidPlacedEvent și OutbidEvent**
  - **Ce:** `placeBid` publică, prin `ApplicationEventPublisher`, `BidPlacedEvent` (datele pentru `BID_PLACED`) și, când liderul se schimbă, `OutbidEvent` (pentru `OUTBID`). Record-urile stau în pachetul `bid`, cu câmpurile din [contracte §9.3](../api-contracts.md#93-tipuri-de-evenimente).
  - **Gata când:** un test cu `@RecordApplicationEvents` arată că evenimentele se publică doar pe ramura de succes, iar R le poate consuma.
  - **Depinde de:** M-S3-04.
  - **Etichete:** `area:bid` `type:feature` `priority:must`
- [ ] **M-S3-06 · Teste unitare pentru BidService**
  - **Ce:** cu `StubWalletClient` sau Mockito și un `Clock` fix acoperi:
    - fiecare ramură de eroare;
    - prima ofertă (minimul este `startingPrice`);
    - mărirea propriei oferte (fără `release`);
    - anti-sniping-ul;
    - eliberarea fostului lider.
  - **Gata când:** toate cazurile sunt verzi în CI.
  - **Depinde de:** M-S3-04.
  - **Etichete:** `area:bid` `type:feature` `priority:must`

### S4 · Cloud & final (04.01–17.01)

- [ ] **M-S4-01 · Test de concurență pe MySQL (Testcontainers)**
  - **Ce:** 20 de oferte simultane la aceeași licitație, cu sume diferite: `UQ (auction_id, amount)` nu e încălcat niciodată, iar prețul final este maximul acceptat.
  - **Gata când:** testul trece de 10 ori la rând.
  - **Depinde de:** M-S3-04.
  - **Etichete:** `area:bid` `type:feature` `priority:must`
- [ ] **M-S4-02 · GET /api/bids/mine**
  - **Ce:** ofertele apelantului, paginat, cele mai noi primele ([contracte §7.3](../api-contracts.md#73-get-apibidsminepage0size20-jwt)).
  - **Gata când:** fără `X-User-Name` dă 401 prin gateway; forma răspunsului respectă contractul.
  - **Depinde de:** M-S3-03.
  - **Etichete:** `area:bid` `type:feature` `priority:should`
- [ ] **M-S4-03 · Test end-to-end anti-sniping (cu K)**
  - **Ce:** cu un `Clock` fix, o ofertă cu 10 s înainte de sfârșit prelungește licitația, iar jobul lui K nu o închide înainte de noul `endTime`.
  - **Gata când:** testul trece în CI.
  - **Depinde de:** M-S3-04, K-S3-06.
  - **Etichete:** `area:bid` `type:feature` `priority:must`
- [ ] **M-S4-04 · Postman: aserțiuni pentru bids**
  - **Ce:** teste în tab-ul „Tests” pentru fiecare cerere din folderul „auction-service (bids)”: status, câmpuri, coduri de eroare.
  - **Gata când:** folderul rulează verde în Newman (CI-ul lui R).
  - **Depinde de:** R-S4-02.
  - **Etichete:** `area:bid` `type:feature` `priority:must`
- [ ] **M-S4-05 · Diagramele UML după implementare**
  - **Ce:** actualizezi `class-auction-service.puml`, `class-diagram.puml` și `sequence-place-bid.puml` după codul real, apoi le regenerezi (`bash tools/diagrams/render.sh`).
  - **Gata când:** diagramele corespund codului de pe `develop`.
  - **Depinde de:** M-S3-04.
  - **Etichete:** `area:docs` `type:uml` `priority:should`
- [ ] **M-S4-06 · Partea ta din prezentarea finală: concurență și consistență**
  - **Ce:** 3–4 slide-uri: lock-ul pe licitație, rezervarea fondurilor, evenimentele după commit și testul de concurență.
  - **Gata când:** slide-urile sunt în prezentarea comună, iar repetiția a avut loc.
  - **Depinde de:** M-S4-01.
  - **Etichete:** `area:docs` `type:docs` `priority:must`

## 7. Specificație tehnică

### 7.1 Endpoint-uri pe care le expui

| Endpoint | Auth | Detalii |
|---|---|---|
| `POST /api/bids` | JWT (`X-User-Name`) | [contracte §7.1](../api-contracts.md#71-post-apibids-jwt) |
| `GET /api/bids/auction/{auctionId}` | public | §7.2 |
| `GET /api/bids/mine` | JWT | §7.3 |

### 7.2 Ce consumi

| Ce | De unde | Folosit la |
|---|---|---|
| `AuctionRepository.findByIdForUpdate` | modulul `auction` (K), în aceeași tranzacție | pasul 1: lock pe rândul licitației |
| entitatea `Auction` (`currentPrice`, `highestBidderUsername`, `bidCount`, `endTime`, `extensionCount`) | modulul `auction` (K) | pașii 2 și 4 |
| `PUT /internal/wallet/reservations` | user-service (D), prin `WalletClient.reserve` | pasul 3: rezervare (setează suma, nu o adună) |
| `DELETE /internal/wallet/reservations?username&auctionId` | user-service (D), prin `WalletClient.release` | pasul 5: fostul lider |
| `ApplicationEventPublisher` | Spring | pasul 6: evenimentele pentru modulul `live` (R) |

**Tabelul tău (`auction_db.bids`):** cheie străină reală spre `auctions`; `UQ (auction_id, amount)` este plasa de siguranță. Detaliile sunt în [database/README §4](../database/README.md#4-auction_db-auction-service-k).

**Clase recomandate:**
- `bid`: `Bid`, `BidRepository`, `BidService`, `BidQueryService`, `BidController`, record-urile `PlaceBidRequest`, `PlaceBidResponse`, `BidHistoryItem`, `MyBidItem`, `BidPlacedEvent`, `OutbidEvent`;
- `client`: `WalletClient`, `HttpWalletClient`, `StubWalletClient`, plus configurarea `RestClient`.

### 7.3 Codul care previne greșelile clasice

**Lock-ul pesimist** (`SELECT … FOR UPDATE`) pe rândul licitației. Metoda stă în repository-ul lui K; semnătura o stabiliți împreună:

```java
public interface AuctionRepository extends JpaRepository<Auction, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Auction a where a.id = :id")
    Optional<Auction> findByIdForUpdate(@Param("id") Long id);
}
```

**Evenimentele se publică în tranzacție, dar ajung la browser doar după commit.** Dacă tranzacția eșuează, nimeni nu primește „ai fost depășit” fals:

```java
// in BidService.placeBid(...), still inside the transaction
events.publishEvent(new BidPlacedEvent(auctionId, bid.getId(), amount, bidderUsername, bidCount, endTime, extended));
// the live module (R) listens with @TransactionalEventListener(phase = AFTER_COMMIT): nothing is sent on rollback
```

**Clientul REST cu timeouts.** Fără timeouts, un user-service blocat îți ține lock-ul licitației la nesfârșit:

```java
@Bean
RestClient userServiceRestClient(@Value("${app.clients.user-service-url}") String baseUrl,
                                 @Value("${app.internal-api-key}") String internalKey) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(Duration.ofSeconds(2));
    factory.setReadTimeout(Duration.ofSeconds(5));
    return RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(factory)
            .defaultHeader("X-Internal-Key", internalKey)
            .build();
}
```

### 7.4 Decizii și capcane

- **Momentul de referință:** `bidAt = Instant.now(clock)`, luat **după** ce ai obținut lock-ul și comparat cu `endTime`.
- **Licitantul își mărește propria ofertă:** rezervarea se **setează** la noua sumă (user-service calculează diferența). Nu chema `release` pe propria rezervare.
- **Regulile licitației:** dacă adaugi o metodă în `Auction` (de exemplu `applyBid(...)`), o faci într-un PR cu K ca reviewer, pentru că entitatea e a lui.
- **Rezervarea rămasă după un rollback** (de exemplu insert-ul eșuează după `reserve`) se eliberează la decontare. E o limitare cunoscută, descrisă în [architecture §6.1](../architecture.md#61-plasarea-unei-oferte); nu construi compensări complicate.
- **`@Transactional` pe o metodă `private` sau apelată din aceeași clasă nu are efect** (proxy). Ține metoda publică și apeleaz-o din controller.
- **`bidderUsername`** vine din `X-User-Name`. Nu chema user-service pentru el.
- **Timeouts:** un timeout devine 503 `SERVICE_UNAVAILABLE`. Nu reîncerca automat în interiorul lock-ului.

> **Spring Boot 4 vs. tutoriale Boot 3**
> - Spring Framework 7: `RestClient` și interfețele `@HttpExchange` sunt calea recomandată. `RestTemplate` e în mentenanță, iar `WebClient` nu e necesar într-un serviciu MVC.
> - Hibernate 7 / JPA 3.2: `jakarta.persistence.*`. `@Lock` și `LockModeType` sunt la fel.
> - În teste: `@MockitoBean` (nu `@MockBean`). Testcontainers 2 folosește `org.testcontainers.mysql.MySQLContainer` (artefactul `testcontainers-mysql`), iar `@ServiceConnection` configurează automat DataSource-ul.
> - Jackson 3: `tools.jackson.databind.json.JsonMapper`. Adnotările `@JsonProperty` rămân în `com.fasterxml.jackson.annotation`.

## 8. Dependențe

| Aștepți de la | Ce | Cum te deblochezi |
|---|---|---|
| K | `Auction` și `findByIdForUpdate` | stabiliți semnătura în prima zi; până atunci scrii testele cu un `Auction` construit manual |
| D | rezervările | `StubWalletClient` |
| R | trimiterea evenimentelor pe WebSocket | verifici publicarea în teste (`@RecordApplicationEvents`) |
| D | gateway cu JWT | trimiți manual `X-User-Name` |

| Așteaptă de la tine | Ce | Când |
|---|---|---|
| toți | contractele v2 confirmate | prima zi din S3 |
| A | `POST /api/bids` și istoricul ofertelor | S3 |
| R | `BidPlacedEvent`, `OutbidEvent` | S3 |
| K | `WalletClient.settle` | S4 |

## 9. Documentație

| Ce | Fișier | Termen |
|---|---|---|
| Contractele v2 și ADR-005 (confirmare) | `docs/api-contracts.md`, `docs/decisions/ADR-005-arhitectura-simplificata.md` | prima zi din S3 |
| Diagramele de clase și secvența de plasare a ofertei | `docs/uml/class-diagram.puml`, `class-auction-service.puml`, `sequence-place-bid.puml` | S4 |
| ADR-001, ADR-003 (finalizare) | `docs/decisions/` | S3 |
| `architecture.md`, `api-contracts.md` | la fiecare schimbare | continuu |

## 10. Git zilnic

```bash
git checkout m/bidding
git fetch origin && git merge origin/develop
# ... lucrezi ...
git status                                   # verifică să fie doar fișierele tale (bid/, client/, docs/)
git add auction-service/src/main/java/ro/unitbv/liveauction/auction/bid auction-service/src/test docs/
git commit -m "feat(bid): lock the auction row before reserving funds"
git push origin m/bidding
gh pr create --base develop --head m/bidding --title "feat(bid): place bid flow" --body "Closes #<nr>"
```

**Schimbare de contract:** în același PR modifici codul și `docs/api-contracts.md`, apoi treci versiunea în „Istoricul versiunilor”.

**Conflicte de merge:** [CONTRIBUTING §5](../../CONTRIBUTING.md#5-conflicte-de-merge). Lucrând trei oameni în auction-service, faceți `git merge origin/develop` des.

## 11. Definition of Done

- [ ] `./mvnw -B verify` e verde în `auction-service`, inclusiv `MySqlSchemaTests` când Docker merge;
- [ ] criteriile „Gata când…” sunt îndeplinite;
- [ ] fluxul de plasare a ofertei are teste pentru fiecare ramură de eroare;
- [ ] contractele și colecția Postman sunt actualizate;
- [ ] PR-ul are CI-ul verde;
- [ ] scenariul cu două browsere merge în stack-ul complet.

## 12. Resurse și ajutor

- **Spring Data JPA, locking:** <https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html>
- **Evenimente tranzacționale:** <https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html>
- **RestClient:** <https://docs.spring.io/spring-framework/reference/integration/rest-clients.html>
- **Testcontainers + Spring Boot:** <https://docs.spring.io/spring-boot/reference/testing/testcontainers.html>
- **MySQL InnoDB locking:** <https://dev.mysql.com/doc/refman/8.4/en/innodb-locking.html>
- **Pe cine întrebi:**
  - portofel și JWT: **D**;
  - licitații, baza de date și fișierele comune din auction-service: **K**;
  - WebSocket, Docker și CI: **R**;
  - ce are nevoie UI-ul: **A**.
- **Dacă folosești un asistent AI:** pune-l să citească întâi ghidul acesta, `docs/api-contracts.md` și convențiile din `CONTRIBUTING.md` §6a.
