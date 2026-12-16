# Ghidul lui R — DevOps Engineer · modulul `live` din auction-service + infrastructură

## 1. Pe scurt

- **Deții:**
  - modulul `live` din `auction-service`: STOMP peste WebSocket (`WebSocketConfig`, `JwtChannelInterceptor`, `LiveEventPublisher`);
  - `docker-compose*.yml`, Dockerfile-urile, `db/`, `.github/` (CI/CD);
  - mediul de cloud;
  - colecția Postman și `tools/ws-test.html`.
- **Ramura ta:** `r/devops`. PR-urile tale le revizuiește **D**; pentru modulul `live`, și **K**.
- **Rolul de curs:** DevOps Engineer. Ești **primul ajutor** pentru problemele de Docker ale colegilor.
- **Ce s-a schimbat pe 07.12** ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)):
  - notification-service nu mai există; WebSocket-ul e servit de auction-service pe `/ws`, prin gateway;
  - nu mai există `/internal/events`: modulele `auction` și `bid` publică evenimente Spring, iar tu le trimiți după commit (`@TransactionalEventListener(phase = AFTER_COMMIT)`);
  - numele `Principal` din conexiunea STOMP este **username-ul** (`sub` din JWT);
  - Compose are 5 containere: mysql, user-service, auction-service, api-gateway, frontend; MySQL are 2 scheme.
- **Primele 3 acțiuni din S3:**
  1. ajută-i pe toți să ruleze stack-ul nou după `docker compose down -v` (R-S3-01);
  2. `JwtChannelInterceptor` (R-S3-02);
  3. `LiveEventPublisher` pentru `BID_PLACED` (R-S3-03).
- **Atenție:** pe calculatorul lui D, Docker Desktop nu pornea din cauza unor fișiere rămase de la o sesiune veche. Soluția este în [README §8](README.md#8-depanare).

## 2. Rolul tău

| Responsabilitate | Frecvență |
|---|---|
| Ajuți colegii cu Docker Desktop, WSL2, porturi, memorie | la cerere, în aceeași zi |
| Revizuiești orice PR care atinge Dockerfile-urile, Compose sau CI (CODEOWNERS te cere automat) | la cerere |
| Ții CI-ul verde: investighezi eșecurile care nu țin de codul cuiva | continuu |
| Gestionezi variabilele de mediu și secretele (`.env.example`, GitHub Secrets, `.env` pe VM) | la schimbări |
| Ții structura colecției Postman; fiecare proprietar își adaugă aserțiunile | S3–S4 |
| Operezi mediul de cloud și livrarea automată | S4 |

## 3. Ce deții

| Al tău | Doar prin PR, cu proprietarul ca reviewer |
|---|---|
| `auction-service/**/live/**` | restul auction-service: `auction/`, `config/`, `pom.xml`, `application.yml` (K), `bid/` (M) |
| `docker-compose.yml`, `docker-compose.override.yml`, `docker-compose.prod.yml`, `*/Dockerfile`, `*/.dockerignore`, `db/**` | `docs/api-contracts.md` (M): de exemplu §9, evenimentele |
| `.github/workflows/**`, `postman/**`, `tools/ws-test.html` | `frontend/` (A); nginx-ul îl revizuiești împreună cu A |

## 4. Setup (o singură dată)

1. **Instalează:**
   - Git;
   - Docker Desktop cu WSL2 (<https://docs.docker.com/desktop/setup/install/windows-install/>);
   - JDK 21 Temurin;
   - IntelliJ IDEA;
   - Postman și Newman (`npm install -g newman`; Newman are nevoie de Node 24 LTS);
   - GitHub CLI (<https://cli.github.com/>).
2. **Clonează și pornește stack-ul:**
   ```bash
   git clone https://github.com/seba-dvd/live-auction-app.git
   cd live-auction-app
   git checkout r/devops
   git merge origin/develop                # aduce arhitectura simplificată
   cp .env.example .env
   docker compose down -v                  # o singură dată după 07.12: schemele s-au rescris
   docker compose up -d --build --wait     # așteaptă ca toate containerele să fie „healthy”
   docker compose ps
   ```
3. **Verifică:** `curl -s localhost:8080/actuator/health` (și pe porturile 8081–8082).

## 5. Cum rulezi și testezi partea ta

**auction-service din IntelliJ:**
```bash
docker compose stop auction-service
# în .env decomentează DOCKER_AUCTION_SERVICE_URL=... și DOCKER_AUCTION_SERVICE_WS_URL=...
docker compose up -d
```

**Testare manuală a WebSocket-ului:**
1. Servește pagina de test:
   ```bash
   python -m http.server 5500 --directory tools      # sau: npx --yes http-server tools -p 5500
   ```
2. Deschide <http://localhost:5500/ws-test.html>. Fișierul deschis direct (`file://`) are originea `null`, care e respinsă.
3. Conectează-te la `ws://localhost:8080/ws` și abonează-te la `/topic/auctions/1`.
4. Plasează o ofertă din Postman („auction-service (bids)” → „Place bid”) sau așteaptă pornirea unei licitații programate.

**Până când M și K publică evenimentele**, testezi modulul tău cu un test de integrare: publici un eveniment într-o tranzacție (`TransactionTemplate`) și verifici mesajul primit de un client STOMP de test (`WebSocketStompClient`).

**Colecția Postman în linie de comandă:**
```bash
newman run postman/live-auction.postman_collection.json -e postman/local.postman_environment.json
```

**Teste:** `./mvnw -B verify` în `auction-service`.

**Infrastructură:**
- **Validarea fișierelor Compose:** `docker compose config --quiet`.
- **Imaginea unui serviciu:** `docker compose build <serviciu>`.
- **Varianta de producție, local:** `docker compose -f docker-compose.yml -f docker-compose.prod.yml config`.

## 6. Plan pe sprinturi

Sprinturile S0–S2 s-au încheiat cu Raportul Tehnic. Pe 07.12 arhitectura s-a simplificat ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)), iar sarcinile rămase s-au rescris mai jos, pentru S3 și S4. Issues-urile vechi s-au închis cu trimitere la ADR-005.

### S3 · Timp real & integrare (07.12–20.12)

- [ ] **R-S3-01 · Stack-ul nou pe calculatorul fiecăruia**
  - **Ce:** după merge-ul simplificării, fiecare rulează `docker compose down -v` și `docker compose up -d --build --wait`; verifici că pornesc 5 containere `healthy` și că CI-ul construiește doar cele 3 servicii.
  - **Gata când:** toți au confirmat în chat, iar problemele rămase au issues.
  - **Depinde de:** D-S3-01.
  - **Etichete:** `area:devops` `type:infra` `priority:must`
- [ ] **R-S3-02 · JwtChannelInterceptor: JWT la STOMP CONNECT**
  - **Ce:**
    - un interceptor pe canalul de intrare validează `Authorization: Bearer …` din `CONNECT` cu `NimbusJwtDecoder` (HS256, `app.jwt.secret`);
    - numele `Principal` = `sub` (username);
    - token invalid: `CONNECT` refuzat; fără token: conexiune anonimă, doar pentru topicurile publice.
  - **Gata când:** în `tools/ws-test.html`, cu token valid te abonezi la `/user/queue/notifications`, iar cu token falsificat conexiunea e refuzată; există un test cu `WebSocketStompClient`.
  - **Depinde de:** —
  - **Etichete:** `area:live` `type:feature` `priority:must`
- [ ] **R-S3-03 · LiveEventPublisher: evenimentele publice după commit**
  - **Ce:**
    - metode `@TransactionalEventListener(phase = AFTER_COMMIT)` pentru `BidPlacedEvent` și `AuctionStartedEvent`;
    - anvelopa `{type, auctionId, serverTime, data}` ([contracte §9.2](../api-contracts.md#92-anvelopa-mesajului)), trimisă pe `/topic/auctions/{id}` cu `SimpMessagingTemplate`;
    - eșecul trimiterii doar se loghează.
  - **Gata când:** un test publică evenimentul într-o tranzacție: după commit mesajul ajunge, după rollback nu.
  - **Depinde de:** M-S3-05, K-S3-06 (până atunci folosești record-uri provizorii cu aceleași câmpuri).
  - **Etichete:** `area:live` `type:feature` `priority:must`
- [ ] **R-S3-04 · WebSocket prin gateway și tools/ws-test.html (cu D)**
  - **Ce:** ruta `/ws/**` din gateway spre `AUCTION_SERVICE_WS_URL`, originile permise (`WS_ALLOWED_ORIGIN_PATTERNS`) și pagina de test conectată la `ws://localhost:8080/ws`, pentru front-end-ul de pe 5173 și de pe 3000.
  - **Gata când:** o ofertă plasată din Postman apare în `ws-test.html` deschis prin gateway, din ambele origini.
  - **Depinde de:** R-S3-03, D-S3-06.
  - **Etichete:** `area:live` `type:feature` `priority:must`
- [ ] **R-S3-05 · Imaginile Docker în GHCR la push pe main**
  - **Ce:** un workflow construiește și publică imaginile celor 3 servicii și ale front-end-ului în GHCR, cu tag-urile `latest` și SHA-ul commit-ului.
  - **Gata când:** după un push pe `main`, imaginile apar în pachetele repository-ului.
  - **Depinde de:** —
  - **Etichete:** `area:devops` `type:infra` `priority:must`
- [ ] **R-S3-06 · ADR-006: alegerea platformei cloud**
  - **Ce:** compari 2–3 variante (de exemplu o VM Azure for Students, Oracle Cloud Free Tier, un VPS) după cost, efort și suportul pentru WebSocket; decizia o scrii în `docs/decisions/ADR-006-cloud-platform.md`.
  - **Gata când:** ADR-ul are statusul „Acceptat”, iar contul sau VM-ul e creat.
  - **Depinde de:** —
  - **Etichete:** `area:devops` `type:docs` `priority:must`

### S4 · Cloud & final (04.01–17.01)

- [ ] **R-S4-01 · Notificările private și sfârșitul licitației**
  - **Ce:**
    - `OutbidEvent` → `OUTBID` pe coada privată a liderului anterior, cu `convertAndSendToUser(username, "/queue/notifications", …)`;
    - `AuctionEndedEvent` → `AUCTION_ENDED` pe topic, plus `AUCTION_WON` (câștigătorul) și `AUCTION_SOLD` (vânzătorul) pe cozile private.
  - **Gata când:** în două browsere, licitantul depășit primește `OUTBID`; la închidere, câștigătorul și vânzătorul primesc mesajele lor.
  - **Depinde de:** R-S3-02, M-S3-05, K-S4-01.
  - **Etichete:** `area:live` `type:feature` `priority:must`
- [ ] **R-S4-02 · Newman în CI, pe stack-ul Compose**
  - **Ce:** un job pornește `docker compose up -d --build --wait` și rulează colecția Postman cu Newman.
  - **Gata când:** CI-ul rulează colecția la fiecare PR spre `develop`, iar un test picat oprește job-ul.
  - **Depinde de:** —
  - **Etichete:** `area:devops` `type:infra` `priority:must`
- [ ] **R-S4-03 · Implementarea în cloud și CD la push pe main**
  - **Ce:** stack-ul rulează pe VM cu `docker-compose.prod.yml` și imaginile din GHCR; un workflow actualizează VM-ul la push pe `main`.
  - **Gata când:** un commit pe `main` ajunge în cloud fără pași manuali.
  - **Depinde de:** R-S3-05, R-S3-06.
  - **Etichete:** `area:devops` `type:infra` `priority:must`
- [ ] **R-S4-04 · Porturile 80/443/22 și HTTPS**
  - **Ce:** doar porturile 80, 443 și 22 deschise; HTTPS cu Let's Encrypt (de exemplu prin Caddy sau nginx în fața front-end-ului), ca WebSocket-ul să meargă pe `wss://`.
  - **Gata când:** aplicația se deschide pe `https://`, iar pagina live primește evenimente.
  - **Depinde de:** R-S4-03.
  - **Etichete:** `area:devops` `type:infra` `priority:should`
- [ ] **R-S4-05 · Smoke test după livrare și folderul Postman „Demo setup”**
  - **Ce:** după fiecare livrare, un pas din workflow verifică `/actuator/health` și un login; folderul „Demo setup” creează conturile și licitațiile din scenariul lui A.
  - **Gata când:** o livrare eșuată e semnalată în Actions, iar datele de demo se creează dintr-un singur run.
  - **Depinde de:** R-S4-03.
  - **Etichete:** `area:devops` `type:infra` `priority:must`

## 7. Specificație tehnică

### 7.1 Ce expui

| Element | Auth | Detalii |
|---|---|---|
| STOMP `/ws`: `/topic/auctions/{id}`, `/user/queue/notifications` | JWT opțional la CONNECT | [contracte §9](../api-contracts.md#9-websocket--stomp-și-evenimente) |

**Evenimentele pe care le primești** (evenimente Spring, în același proces):

| Eveniment Java | Publicat de | Trimiți |
|---|---|---|
| `BidPlacedEvent` | `bid` (M) | `BID_PLACED` pe `/topic/auctions/{id}` |
| `OutbidEvent` | `bid` (M) | `OUTBID` pe coada privată a liderului anterior |
| `AuctionStartedEvent` | `auction` (K) | `AUCTION_STARTED` pe topic |
| `AuctionEndedEvent` | `auction` (K), după decontare | `AUCTION_ENDED` pe topic, `AUCTION_WON` și `AUCTION_SOLD` pe cozile private |

Tu nu apelezi alte servicii.

**Clase recomandate (`live`):** `WebSocketConfig` (există), `JwtChannelInterceptor`, `LiveEventPublisher`, `EventEnvelope` (record), `EventType` (enum).

### 7.2 Infrastructura pe scurt

| Fișier | Rol |
|---|---|
| `docker-compose.yml` | MySQL 8.4 + user-service + auction-service + api-gateway + front-end; healthcheck-uri; `mem_limit` 512m; rețeaua `auction-net`; volumele `mysql-data` și `auction-uploads`; publică doar 8080 și 3000 |
| `docker-compose.override.yml` | dezvoltare: publică 3306 (`MYSQL_HOST_PORT`) și 8081–8082 |
| `docker-compose.prod.yml` | imagini GHCR, nimic publicat în afară de front-end |
| `db/init/01-init.sh` | creează schemele `user_db` și `auction_db` și câte un utilizator per serviciu (doar la primul start, cu volumul gol) |
| `.github/workflows/ci.yml` | detectează componentele modificate; matrix Maven pentru cele 3 servicii + build front-end |
| `*/Dockerfile` | multi-stage (Temurin 21 JDK → JRE), utilizator fără drepturi de root, cache BuildKit pentru Maven |
| `postman/` | colecția (API public + intern) și mediul `local` |

### 7.3 Codul care previne greșelile clasice

**Validarea JWT la CONNECT.** Folosește `MessageHeaderAccessor.getAccessor`; un `StompHeaderAccessor.wrap` ar modifica o copie, iar utilizatorul nu s-ar mai seta:

```java
@Override
public Message<?> preSend(Message<?> message, MessageChannel channel) {
    // getAccessor returns the mutable accessor of this message; StompHeaderAccessor.wrap(message) would be a copy
    StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
    if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            Jwt jwt = jwtDecoder.decode(header.substring(7));   // invalid token -> exception -> CONNECT refused
            Principal user = jwt::getSubject;                   // principal name = username
            accessor.setUser(user);
        }
    }
    return message;
}
```

**Decodorul și înregistrarea interceptorului** în `WebSocketConfig`. Dependența `spring-security-oauth2-jose` este deja în `auction-service/pom.xml`:

```java
// în constructorul interceptorului
SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
this.jwtDecoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();

// în WebSocketConfig
@Override
public void configureClientInboundChannel(ChannelRegistration registration) {
    registration.interceptors(jwtChannelInterceptor);
}
```

**Trimiterea după commit.** Dacă tranzacția ofertei face rollback, metoda nu rulează deloc:

```java
@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
public void onBidPlaced(BidPlacedEvent event) {
    try {
        messaging.convertAndSend("/topic/auctions/" + event.auctionId(), envelope(EventType.BID_PLACED, event));
    } catch (RuntimeException ex) {
        log.warn("BID_PLACED for auction {} not delivered: {}", event.auctionId(), ex.getMessage());
    }
}
```

### 7.4 Decizii și capcane

- **Nu adăuga `spring-boot-starter-security`** în auction-service. Ar bloca toate endpoint-urile cu login implicit. JWT-ul se validează doar cu biblioteca JOSE, în interceptor; restul identității vine din `X-User-Name`, pus de gateway.
- **`convertAndSendToUser(username, …)`:** primul argument este numele principalului, adică username-ul.
- **`@TransactionalEventListener` fără tranzacție activă nu rulează** (implicit `fallbackExecution = false`). Dacă un mesaj nu pleacă, verifică dacă evenimentul a fost publicat dintr-o metodă `@Transactional`.
- **Simple broker-ul este în memorie:** la repornirea serviciului, clienții se reconectează singuri (`reconnectDelay`), iar front-end-ul reîncarcă datele prin REST.
- **Originile WebSocket:** `WS_ALLOWED_ORIGIN_PATTERNS` trebuie să includă originea paginii (în cloud, domeniul public).
- **nginx:** pentru `/ws` sunt necesare `proxy_http_version 1.1`, `Upgrade` și `Connection "upgrade"`, plus `proxy_read_timeout` mare. Toate sunt deja în `frontend/nginx.conf`.
- **Compose:**
  - `depends_on: condition: service_healthy` așteaptă doar pornirea, nu și recuperarea după o cădere;
  - healthcheck-ul MySQL folosește TCP (`-h 127.0.0.1`), ca să nu fie „healthy” în timpul scripturilor de inițializare.
- **Secrete:**
  - niciodată în workflow-uri în clar, doar `${{ secrets.X }}`;
  - în producție, `.env` stă doar pe VM, cu valori diferite de `.env.example`.
- **CRLF:** scripturile `.sh` și `mvnw` trebuie să aibă LF (`.gitattributes` se ocupă) și drept de execuție în git (`git update-index --chmod=+x`).

> **Spring Boot 4 vs. tutoriale Boot 3**
> - Starterul WebSocket este `spring-boot-starter-websocket`, iar starterul web este `spring-boot-starter-webmvc` (nu `spring-boot-starter-web`).
> - Jackson 3 serializează `Instant` ca text ISO-8601 în mod implicit; nu mai trebuie `WRITE_DATES_AS_TIMESTAMPS=false`.
> - Actuator: endpoint-urile expuse se setează cu `management.endpoints.web.exposure.include` (aici `health,info`). Healthcheck-urile Compose folosesc `/actuator/health`.
> - În teste: `@MockitoBean` în loc de `@MockBean`.

## 8. Dependențe

| Aștepți de la | Ce | Cum te deblochezi |
|---|---|---|
| D | JWT-ul emis de user-service (secretul comun) | generezi un token de test cu același secret (jwt.io, HS256, `sub` = un username) |
| M, K | evenimentele Spring | record-uri provizorii cu aceleași câmpuri și testele tale |
| D | acces de administrator pentru secrete și protecție | îi ceri lui D să ruleze comenzile `gh api` |

| Așteaptă de la tine | Ce | Când |
|---|---|---|
| toți | stack-ul nou care rulează local, CI verde | prima zi din S3 |
| A | WebSocket prin gateway (S3), cozile private (S4) | S3–S4 |
| D | implementarea în cloud pentru prezentarea finală | S4 |

## 9. Documentație

| Ce | Fișier | Termen |
|---|---|---|
| ADR-006 (cloud) | `docs/decisions/ADR-006-cloud-platform.md` | S3 |
| Diagrama de deployment | `docs/uml/deployment.puml` | S4, după cloud |
| Depanare Docker (README-ul echipei) | `docs/team/README.md` §8 | continuu |

## 10. Git zilnic

```bash
git checkout r/devops
git fetch origin && git merge origin/develop
# ... lucrezi ...
git add auction-service/src/main/java/ro/unitbv/liveauction/auction/live docker-compose*.yml .github/ postman/
git commit -m "feat(live): send bid events after commit"
git push origin r/devops
gh pr create --base develop --head r/devops --title "feat(live): bid events over STOMP" --body "Closes #<nr>"
```

**Conflicte de merge:** [CONTRIBUTING §5](../../CONTRIBUTING.md#5-conflicte-de-merge). Pentru fișierele YAML, verifică după rezolvare cu `docker compose config --quiet`.

## 11. Definition of Done

- [ ] `./mvnw -B verify` e verde în `auction-service`; `docker compose config --quiet` trece;
- [ ] criteriile „Gata când…” sunt îndeplinite;
- [ ] colecția Postman rulează în Newman;
- [ ] nu există secrete în fișiere sau în loguri de CI;
- [ ] PR-ul are CI-ul verde;
- [ ] `docker compose up -d --build --wait` trece pe un calculator „curat”.

## 12. Resurse și ajutor

- **Spring WebSocket / STOMP:** <https://docs.spring.io/spring-framework/reference/web/websocket/stomp.html>
- **Autentificarea STOMP cu token:** <https://docs.spring.io/spring-framework/reference/web/websocket/stomp/authentication-token-based.html>
- **Evenimente tranzacționale:** <https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html>
- **Docker Compose:** <https://docs.docker.com/compose/>
- **Healthcheck-uri:** <https://docs.docker.com/reference/compose-file/services/#healthcheck>
- **GitHub Actions:** <https://docs.github.com/en/actions>
- **Publicarea imaginilor în GHCR:** <https://docs.github.com/en/packages/managing-github-packages-using-github-actions-workflows/publishing-and-installing-a-package-with-github-actions>
- **Newman:** <https://learning.postman.com/docs/collections/using-newman-cli/command-line-integration-with-newman/>
- **Pe cine întrebi:**
  - JWT, gateway și secrete: **D**;
  - contractele evenimentelor: **M**;
  - închiderea licitațiilor și fișierele comune din auction-service: **K**;
  - front-end și nginx: **A**.
- **Dacă folosești un asistent AI:** pune-l să citească întâi ghidul acesta, `docs/api-contracts.md` și convențiile din `CONTRIBUTING.md` §6a.
