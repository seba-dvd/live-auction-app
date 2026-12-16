# Ghidul lui D — Project Manager · user-service + api-gateway

## 1. Pe scurt

- **Deții:**
  - `user-service`: conturile Spring Security (`users` + `authorities`), JWT, portofel, rezervări, decontări;
  - `api-gateway`: validarea JWT, header-ul `X-User-Name`, rutare, CORS.
- **Ramura ta:** `d/user-gateway`. PR-urile tale spre `develop` le revizuiește **M**.
- **Rolul de curs:** Project Manager, adică termene, riscuri, release-uri, Raportul Tehnic și prezentările.
- **Ce s-a schimbat pe 07.12** ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)):
  - utilizatorul e identificat prin `username`, cheia primară din `users`; nu mai există un id numeric;
  - gateway-ul propagă doar `X-User-Name` (= `sub` din JWT);
  - singurul serviciu care te apelează este auction-service: rezervări (modulul `bid`) și decontări (modulul `auction`).
- **Primele 3 acțiuni din S3:**
  1. retrimite Raportul Tehnic și anunță echipa (D-S3-01);
  2. termină entitățile, cu `User` pe `username` (D-S3-02);
  3. login-ul cu `JdbcUserDetailsManager` și JWT (D-S3-04): toți colegii depind de el.

## 2. Rolul tău

| Responsabilitate | Frecvență |
|---|---|
| Administrezi repository-ul: invitații, protecția ramurilor, setări, secrete GitHub | la nevoie |
| Faci PR-ul `develop → main` la final de sprint, apoi merge și tag `v0.<sprint>.0` | la 2 săptămâni |
| Check-in cu Scrum Master-ul (K): blocaje, riscuri, termene | săptămânal, 15 min |
| Actualizezi registrul riscurilor ([README](README.md#6-registrul-riscurilor)) | la fiecare sprint review |
| Urmărești termenele disciplinei (prezentarea de stadiu, predarea finală) și le anunți cu o săptămână înainte | continuu |
| Ții la zi Raportul Tehnic și Carta proiectului | la schimbări |
| Pregătești prezentările de stadiu și finală, împreună cu toată echipa | S3, S4 |
| Revizuiești PR-urile lui M și R | la cerere, în 24 h |

## 3. Ce deții

| Al tău (modifici liber pe ramura ta) | Doar prin PR, cu proprietarul ca reviewer |
|---|---|
| `user-service/**`, `api-gateway/**` | `docs/api-contracts.md` (M), `docker-compose*.yml` și `.github/` (R) |
| `docs/team/**`, `docs/project-charter/**`, `docs/raport-tehnic/**` | `docs/database/**` (K) |
| fișierele din rădăcină (`README.md`, `CONTRIBUTING.md`) | |

**Nu atinge** `auction-service/` și `frontend/`. Dacă ai nevoie de ceva acolo, deschide un issue pentru proprietar.

## 4. Setup (o singură dată)

1. **Instalează:**
   - Git (<https://git-scm.com/downloads>);
   - Docker Desktop cu WSL2 (<https://www.docker.com/products/docker-desktop/>);
   - JDK 21 Temurin (<https://adoptium.net/temurin/releases/?version=21>);
   - VS Code cu Extension Pack for Java sau IntelliJ IDEA (licența de student: <https://www.jetbrains.com/community/education/>);
   - Postman (<https://www.postman.com/downloads/>);
   - GitHub CLI (<https://cli.github.com/>).
2. **Autentifică GitHub CLI:** `gh auth login`. Pentru board, cere și scope-ul `project`: `gh auth refresh -s project`.
3. **Clonează și configurează:**
   ```bash
   git clone https://github.com/seba-dvd/live-auction-app.git
   cd live-auction-app
   git checkout d/user-gateway
   cp .env.example .env
   docker compose up -d --build
   ```
4. **O singură dată după 07.12:** `docker compose down -v`, apoi `docker compose up -d --build`. Schemele `V1__init.sql` s-au rescris, iar volumul vechi ar da „checksum mismatch” în Flyway.
5. **Verifică:** <http://localhost:8080/actuator/health> trebuie să arate `{"status":"UP"}`.

## 5. Cum rulezi și testezi partea ta

**user-service din IDE, restul în Docker:**
```bash
docker compose stop user-service
# în .env decomentează:  DOCKER_USER_SERVICE_URL=http://host.docker.internal:8081
docker compose up -d                  # gateway-ul și auction-service te apelează pe calculatorul tău
```
Apoi rulezi `UserServiceApplication`. Se conectează la MySQL din Compose pe `localhost:3306`, cu valorile implicite din `application.yml`.

**Testează direct pe portul tău**, fără gateway, trimițând manual header-ele pe care le pune gateway-ul sau auction-service:
```bash
curl -s http://localhost:8081/api/users/me -H "X-User-Name: ana.pop"
curl -s -X PUT http://localhost:8081/internal/wallet/reservations -H "X-Internal-Key: dev-only-internal-api-key" \
     -H "Content-Type: application/json" -d '{"username":"ana.pop","auctionId":42,"amount":150}'
```

**Apoi prin gateway:** în Postman folosești folderul „user-service”, cu „Register” și apoi „Login”. Tokenul se salvează automat.

**Gateway-ul** îl rulezi tot din IDE, după `docker compose stop api-gateway`. Rutele lui implicite sunt `localhost:8081` și `localhost:8082`.

**Teste și imagine:**
- **Teste:** `./mvnw -B verify` în folderul serviciului (nu au nevoie de MySQL).
- **Reconstruiește doar containerul tău:** `docker compose up -d --build user-service` (sau `api-gateway`).

## 6. Plan pe sprinturi

Sprinturile S0–S2 s-au încheiat cu Raportul Tehnic. Pe 07.12 arhitectura s-a simplificat ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)), iar sarcinile de cod rămase s-au rescris mai jos, pentru S3 și S4. Issues-urile vechi s-au închis cu trimitere la ADR-005.

### S3 · Timp real & integrare (07.12–20.12)

- [ ] **D-S3-01 · Retrimite Raportul Tehnic și anunță noua arhitectură**
  - **Ce:**
    - după merge-ul PR-ului `chore/simplify-architecture`, trimiți coordonatorului `Raport_Tehnic_Proiectare.pdf`, cu un mesaj scurt despre cele 5 observații rezolvate;
    - anunți echipa: `git fetch origin && git merge origin/develop` pe fiecare ramură, `docker compose down -v`, apoi `docker compose up -d --build`; fiecare își citește ghidul nou.
  - **Gata când:** Raportul e trimis, iar toți 5 au confirmat în chat că stack-ul nou pornește.
  - **Depinde de:** —
  - **Etichete:** `area:docs` `type:docs` `priority:must`
- [x] **D-S3-02 · Entitățile User, Wallet, WalletTransaction și repository-urile**
  - **Ce:**
    - `User` pe tabelul `users`: `@Id String username`, `password` (hash BCrypt), `boolean enabled` (exact coloanele din Lecția 4, slide 17);
    - `UserProfile` pe `user_profiles`: `@Id String username`, `email`, `displayName`, `createdAt` (1:1 cu `User`);
    - rolurile din `authorities`, ca `@ElementCollection` pe `User` (§7.3), cu valorile exacte `ROLE_USER` și `ROLE_ADMIN` (CHECK-ul din `V1__init.sql` le cere așa);
    - `Wallet` (1:1 cu `User` prin `username`, cu `@Version`) și `WalletTransaction` cu enum-ul `TransactionType`;
    - `UserRepository`, `UserProfileRepository`, `WalletRepository` (cu `findByUsernameForUpdate`), `WalletTransactionRepository`.
  - **Gata când:** serviciul pornește pe MySQL din Compose cu `ddl-auto: validate`, iar `./mvnw -B verify` e verde.
  - **Depinde de:** —
  - **Etichete:** `area:user` `type:feature` `priority:must`
- [x] **D-S3-03 · Înregistrare cont**
  - **Ce:** `POST /api/auth/register`, într-o singură tranzacție:
    - validare și hash BCrypt;
    - verificarea unicității username-ului și a emailului;
    - rândul din `users`, rolul `ROLE_USER` din `authorities` și profilul din `user_profiles`;
    - portofelul cu 1000 de monede și tranzacția `SIGNUP_BONUS`.
  - **Gata când:** răspunde 201 cu `UserDto` și `Location: /api/users/{username}`, 409 `USERNAME_TAKEN` / `EMAIL_TAKEN` și 400 `VALIDATION_FAILED`; are teste unitare.
  - **Depinde de:** D-S3-02.
  - **Etichete:** `area:user` `type:feature` `priority:must`
- [x] **D-S3-04 · Login cu JdbcUserDetailsManager și emiterea JWT**
  - **Ce:**
    - `JdbcUserDetailsManager` peste `DataSource` și `DaoAuthenticationProvider` cu `BCryptPasswordEncoder` (§7.3);
    - `POST /api/auth/login` cu `{username, password}`;
    - JWT HS256 cu `sub` = username, `roles` din `authorities` și `exp` de 60 de minute.
  - **Gata când:** răspunde 200 `{accessToken, tokenType, expiresIn, user}` și 401 `INVALID_CREDENTIALS`, cu același mesaj pentru orice eșec; tokenul se decodează pe <https://jwt.io> cu claims corecte.
  - **Depinde de:** D-S3-03.
  - **Etichete:** `area:user` `type:feature` `priority:must`
- [x] **D-S3-05 · Profil și portofel**
  - **Ce:**
    - `GET/PUT /api/users/me` și `GET /api/users/{username}`;
    - `GET /api/wallet`, `GET /api/wallet/transactions` (`PagedModel`, cele mai noi primele) și `POST /api/wallet/top-up`;
    - identitatea vine din `X-User-Name`, conform [api-contracts §5](../api-contracts.md#5-user-service-api-public).
  - **Gata când:** cererile din Postman trec prin gateway; 404 `USER_NOT_FOUND` e tratat; alimentarea cu 0 sau 10001 dă 400.
  - **Depinde de:** D-S3-02.
  - **Etichete:** `area:user` `type:feature` `priority:must`
- [x] **D-S3-06 · Gateway: validarea JWT, rutele publice și X-User-Name**
  - **Ce:**
    - resource server reactiv cu decodor HS256 (§7.3) și rutele publice din [api-contracts §2.3](../api-contracts.md#23-rute-publice-fără-jwt);
    - un `GlobalFilter` șterge `X-User-Name` și `X-Internal-Key` primite de la client și adaugă `X-User-Name` = `sub`;
    - un token expirat pe o rută publică trece ca cerere anonimă (ADR-002);
    - 401/403 ca ProblemDetail JSON.
  - **Gata când:**
    - `GET /api/wallet` fără token dă 401, cu token dă 200;
    - `GET /api/auctions` merge fără token, iar `GET /api/auctions/mine` fără token dă 401;
    - un `X-User-Name` falsificat de client nu ajunge la servicii.
  - **Depinde de:** D-S3-04.
  - **Etichete:** `area:gateway` `type:feature` `priority:must`
- [x] **D-S3-07 · API intern: filtrul X-Internal-Key și rezervările**
  - **Ce:**
    - un filtru pe `/internal/**` compară header-ul cu `app.internal-api-key`; dacă lipsește sau diferă, 401 `INTERNAL_KEY_INVALID`;
    - entitatea `WalletReservation` și `PUT /internal/wallet/reservations`: setează rezervarea (nu adună), cu `available + rezervareaCurentă ≥ amount`, altfel 409 `INSUFFICIENT_FUNDS`;
    - `DELETE /internal/wallet/reservations` idempotent;
    - lock `PESSIMISTIC_WRITE` pe portofel.
  - **Gata când:**
    - rezervarea de 150, apoi 200 pe aceeași licitație dă `reserved = 200` (nu 350);
    - DELETE de două ori dă 204 de fiecare dată;
    - fără cheie dă 401; există teste unitare și un test MockMvc pentru filtru.
  - **Depinde de:** D-S3-02.
  - **Etichete:** `area:user` `type:feature` `priority:must`
- [ ] **D-S3-08 · Prezentarea stadiului și release v0.3.0**
  - **Ce:** slide-uri și un demo scurt (înregistrare, login, licitație, ofertă live), pregătite cu toată echipa; apoi PR `develop → main`, merge și tag `v0.3.0`.
  - **Gata când:** prezentarea a avut loc, iar tag-ul există pe `main`.
  - **Depinde de:** sprint review S3.
  - **Etichete:** `area:docs` `type:docs` `priority:must`

### S4 · Cloud & final (04.01–17.01)

- [x] **D-S4-01 · Decontări idempotente: POST /internal/wallet/settlements**
  - **Ce:** decontarea respectă [api-contracts §8.1](../api-contracts.md#81-user-service-responsabil-d):
    - plata câștigătorului (`PAYMENT`) și încasarea vânzătorului (`PAYOUT`);
    - eliberarea celorlalte rezervări ale licitației;
    - rândul din `wallet_settlements`;
    - lock-uri pe portofele în ordinea alfabetică a `username`.
  - **Gata când:**
    - al doilea apel cu același `auctionId` dă `alreadySettled: true`, fără mișcări de bani;
    - licitația fără oferte nu mută bani;
    - există teste unitare.
  - **Depinde de:** D-S3-07.
  - **Etichete:** `area:user` `type:feature` `priority:must`
- [x] **D-S4-02 · Test de concurență pentru portofel**
  - **Ce:** 20 de fire rezervă în paralel pentru același utilizator, la licitații diferite; suma rezervărilor acceptate nu depășește niciodată soldul. Adaugi Testcontainers MySQL în `user-service/pom.xml`, ca în auction-service.
  - **Gata când:** testul trece de 10 ori la rând, iar invariantul e verificat în baza de date.
  - **Depinde de:** D-S3-07.
  - **Etichete:** `area:user` `type:feature` `priority:should`
- [ ] **D-S4-03 · Postman: aserțiuni pentru auth, users și wallet**
  - **Ce:** teste în tab-ul „Tests” pentru fiecare cerere a ta: status, câmpuri, coduri de eroare.
  - **Gata când:** folderul rulează verde în Newman (CI-ul lui R).
  - **Depinde de:** R-S4-02.
  - **Etichete:** `area:user` `type:feature` `priority:must`
- [ ] **D-S4-04 · Secretele de producție (cu R)**
  - **Ce:** `JWT_SECRET`, `INTERNAL_API_KEY` și parolele MySQL noi, generate aleator, în `.env` pe VM și în GitHub Secrets.
  - **Gata când:** producția nu folosește nicio valoare din `.env.example`.
  - **Depinde de:** R-S4-03.
  - **Etichete:** `area:devops` `type:infra` `priority:must`
- [ ] **D-S4-05 · Revizuirea securității (OWASP Top 10)**
  - **Ce:** parcurgi lista OWASP Top 10 pentru aplicație și notezi constatările și corecturile în issues.
  - **Gata când:** fiecare punct are „ok” sau un issue rezolvat; capitolul de arhitectură din Raport e actualizat.
  - **Depinde de:** —
  - **Etichete:** `area:gateway` `type:docs` `priority:should`
- [ ] **D-S4-06 · Prezentarea finală și release v1.0.0**
  - **Ce:** conduci prezentarea finală; scenariul de demo îl pregătește A, cu repetiție completă în cloud. La final, PR `develop → main` și tag `v1.0.0`.
  - **Gata când:** prezentarea a avut loc, iar `v1.0.0` e pe `main`.
  - **Depinde de:** A-S4-04.
  - **Etichete:** `area:docs` `type:docs` `priority:must`

## 7. Specificație tehnică

### 7.1 Endpoint-uri pe care le expui

| Serviciu | Endpoint | Auth | Detalii |
|---|---|---|---|
| user | `POST /api/auth/register`, `POST /api/auth/login` | public | [contracte §5.1–5.2](../api-contracts.md#5-user-service-api-public) |
| user | `GET/PUT /api/users/me`, `GET /api/users/{username}` | JWT | §5.3–5.5 |
| user | `GET /api/wallet`, `GET /api/wallet/transactions`, `POST /api/wallet/top-up` | JWT | §5.6–5.8 |
| user | `PUT/DELETE /internal/wallet/reservations`, `POST /internal/wallet/settlements` | `X-Internal-Key` | [§8.1](../api-contracts.md#81-user-service-responsabil-d) |
| gateway | `/api/**` și `/ws/**` | JWT, cu excepția rutelor publice | `api-gateway/src/main/resources/application.yml` |

**Cine te apelează:** doar auction-service, prin `WalletClient`: rezervări (modulul `bid`, M) și decontări (modulul `auction`, K). **Tu nu apelezi** niciun alt serviciu.

### 7.2 Tabelele tale (`user_db`)

`users`, `authorities`, `wallets`, `wallet_reservations`, `wallet_transactions`, `wallet_settlements`, cu detaliile în [database/README §3](../database/README.md#3-user_db-user-service-d).

**Reguli:**
- **`users` + `authorities`** sunt schema JDBC standard din Spring Security (Lecția 4, slide 17). Login-ul le citește prin `JdbcUserDetailsManager`.
- **Invariant:** `0 ≤ reserved ≤ balance`; `available = balance − reserved` se calculează, nu se stochează.
- **Sume:** `amount` din tranzacții este mereu pozitiv, iar tipul dă sensul.
- **Clase recomandate:**
  - `entity`: `User`, `Wallet`, `WalletReservation`, `WalletTransaction`, `WalletSettlement`;
  - `service`: `AuthService`, `JwtService`, `UserService`, `WalletService`, `ReservationService`, `SettlementService`;
  - `controller`: `AuthController`, `UserController`, `WalletController`, `InternalWalletController`;
  - `config`: `SecurityConfig` (`JdbcUserDetailsManager`, `PasswordEncoder`, `JwtEncoder`), `InternalKeyFilter`.

### 7.3 Codul care previne greșelile clasice

**Rolurile din `authorities`, pe entitatea `User`.** Tabelul nu are cheie primară proprie, deci nu devine entitate separată:

```java
@ElementCollection(fetch = FetchType.EAGER)
@CollectionTable(name = "authorities", joinColumns = @JoinColumn(name = "username"))
@Column(name = "authority")
private Set<String> authorities = new HashSet<>();
```

**Login-ul peste tabelele Spring Security.** Interogările implicite din `JdbcUserDetailsManager` citesc exact `users(username, password, enabled)` și `authorities(username, authority)`:

```java
@Bean
JdbcUserDetailsManager userDetailsManager(DataSource dataSource) {
    return new JdbcUserDetailsManager(dataSource);
}

@Bean
AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);   // Security 7: constructor only
    provider.setPasswordEncoder(encoder);
    return new ProviderManager(provider);
}
```

**Emiterea JWT HS256.** Fără `JwsHeader` cu HS256, Nimbus caută o cheie RSA și eșuează cu „Failed to select a JWK signing key”:

```java
@Bean
JwtEncoder jwtEncoder(@Value("${app.jwt.secret}") String secret) {
    SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    return new NimbusJwtEncoder(new ImmutableSecret<>(key));
}

// în JwtService
JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer("live-auction-user-service")
        .subject(username)
        .issuedAt(now)
        .expiresAt(now.plus(Duration.ofMinutes(60)))
        .claim("roles", roles)
        .build();
JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
```

**Decodorul din gateway și ordinea rutelor.** `/api/auctions/mine` trebuie declarată **înaintea** lui `/api/auctions/**`, pentru că prima regulă potrivită câștigă:

```java
@Bean
ReactiveJwtDecoder reactiveJwtDecoder(@Value("${app.jwt.secret}") String secret) {
    SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    return NimbusReactiveJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
}

// în SecurityConfig
.authorizeExchange(exchanges -> exchanges
        .pathMatchers(HttpMethod.OPTIONS).permitAll()
        .pathMatchers(HttpMethod.POST, "/api/auth/**").permitAll()
        .pathMatchers(HttpMethod.GET, "/api/auctions/mine").authenticated()   // before /api/auctions/**
        .pathMatchers(HttpMethod.GET, "/api/auctions/**", "/api/bids/auction/**").permitAll()
        .pathMatchers("/ws/**", "/actuator/health").permitAll()
        .anyExchange().authenticated())
.oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
```

**Erorile în format ProblemDetail**, cu proprietatea `code`. `ApiException` este o excepție proprie, cu `status` și `code`:

```java
@ExceptionHandler(ApiException.class)
ProblemDetail handleApi(ApiException ex) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
    problem.setProperty("code", ex.getCode());
    return problem;
}
```

### 7.4 Decizii și capcane

- **Înregistrarea se face prin JPA.** `users` are exact coloanele din slide, deci `JdbcUserDetailsManager.createUser` ar merge, dar profilul, portofelul și bonusul se salvează oricum prin repository-uri. Salvezi tot prin JPA (`UserRepository`, `UserProfileRepository`, `WalletRepository`) în aceeași tranzacție, iar `JdbcUserDetailsManager` îl folosești la login.
- **`enabled` este `TINYINT(1)` în MySQL și `boolean` în Java.** Verifică pornirea cu `ddl-auto: validate` pe MySQL real, nu doar pe H2. Dacă validarea reclamă tipul coloanei, adaugă `@Column(columnDefinition = "TINYINT(1)")`.
- **Enum-uri:** `TransactionType` are nevoie de `@Enumerated(EnumType.STRING)` + `@JdbcTypeCode(SqlTypes.VARCHAR)` (coloana e `VARCHAR(20)`, nu `ENUM`).
- **Token expirat pe o rută publică.** Cu `oauth2ResourceServer`, un token invalid e respins cu 401 **chiar și** pe rutele `permitAll`, pentru că filtrul de bearer token rulează înaintea autorizării. Ca navigarea să nu se blocheze:
  - fie ignori header-ul `Authorization` pe rutele publice, cu un `ServerAuthenticationConverter` propriu;
  - fie îl elimini înainte de filtrul de securitate.

  Documentează alegerea în ADR-002.
- **Ordinea filtrelor din gateway:** ștergerea header-elor se face pe **toate** cererile, iar adăugarea `X-User-Name` doar după autentificare.
- **Lock-ul portofelului:** `@Lock(PESSIMISTIC_WRITE)` pe `findByUsernameForUpdate`. În decontare blochezi portofelele **sortate după username**, altfel două decontări simultane pot face deadlock.
- **Tranzacții:** înregistrarea (user + rol + portofel + bonus) și decontarea se fac fiecare într-o singură tranzacție (`@Transactional` pe metoda din service, nu pe controller).
- **Parole:** BCrypt are limita de 72 de octeți (validează `@Size(max = 72)`). Nu loga niciodată parole sau tokenuri.
- **Izolarea tranzacțiilor cu lock (găsită de `WalletConcurrencyTests`, 17.12):** MySQL rulează implicit în `REPEATABLE READ`. Acolo, o tranzacție care a așteptat lock-ul unui portofel vede rândul blocat proaspăt (citire `FOR UPDATE`), dar celelalte citiri (rezervările, `wallet_settlements`) văd instantaneul de dinaintea așteptării. Două decontări simultane ale aceleiași licitații eliberau astfel rezervările de două ori. De aceea `ReservationService` și `SettlementService` folosesc `@Transactional(isolation = READ_COMMITTED)`.
- **Ordinea INSERT-urilor la înregistrare:** `Wallet` are id `IDENTITY`, deci INSERT-ul lui pleacă imediat, iar FK-ul spre `users` cere ca rândul `users` să existe deja. De aceea `AuthService` face `saveAndFlush(user)` înainte de portofel. Pe H2 nu se vede (schema din entități nu are acest FK); `MySqlSchemaTests` o verifică pe MySQL.
- **Rolurile din JWT:** după un login cu parolă, Spring Security 7 adaugă în `Authentication` și autoritatea `FACTOR_PASSWORD`, care nu e un rol. Claim-ul `roles` se ia din tabelul `authorities` (aceeași listă ca `UserDto.roles`), nu din `authentication.getAuthorities()`.

> **Spring Boot 4 vs. tutoriale Boot 3**
> - Spring Security 7 acceptă doar DSL-ul lambda: nu există `.and()` sau `authorizeRequests()`, ci doar `authorizeHttpRequests(...)` / `authorizeExchange(...)`. `DaoAuthenticationProvider` primește `UserDetailsService` în constructor.
> - Starterul se numește `spring-boot-starter-security-oauth2-resource-server` (nu `spring-boot-starter-oauth2-resource-server`).
> - Jackson 3: `ObjectMapper` / `JsonMapper` sunt în `tools.jackson.databind`; adnotările rămân `com.fasterxml.jackson.annotation`.
> - În teste, folosește `@MockitoBean` în loc de `@MockBean` (eliminat). `@WebMvcTest` este în `org.springframework.boot.webmvc.test.autoconfigure`.
> - Proprietățile gateway-ului sunt sub `spring.cloud.gateway.server.webflux.*`, iar starterul este `spring-cloud-starter-gateway-server-webflux`.

## 8. Dependențe

| Aștepți de la | Ce | Cum te deblochezi |
|---|---|---|
| R | Compose, CI, cheile din `.env` | există deja în schelet |
| M | confirmarea contractelor v2 | contractele din `api-contracts.md` sunt scrise; urmează-le |

| Așteaptă de la tine | Ce | Când |
|---|---|---|
| toți | login, JWT și gateway-ul cu `X-User-Name` | prima săptămână din S3 |
| A | înregistrare, login, profil, portofel | S3 |
| M | rezervările (PUT/DELETE) | S3 (M are `StubWalletClient` până atunci) |
| R | secretul JWT comun, pentru STOMP CONNECT | S3 (există în `.env`) |
| K | decontările | S4 (K are stub până atunci) |

Până când gateway-ul validează JWT, ceilalți își testează modulele trimițând manual `X-User-Name`.

## 9. Documentație

| Ce | Fișier | Termen |
|---|---|---|
| Raportul Tehnic revizuit (retrimitere) | `docs/raport-tehnic/` → `bash tools/docgen/build.sh raport` | 08.12 |
| ADR-002 (finalizare: tokenul expirat pe rute publice) | `docs/decisions/ADR-002-gateway-auth-internal-key.md` | S3 |
| Diagrama de clase user-service, secvența de autentificare | `docs/uml/class-user-service.puml`, `sequence-login.puml` | la schimbări |
| Carta proiectului și ghidurile echipei | `docs/project-charter/src/`, `docs/team/` | la schimbări |

## 10. Git zilnic

```bash
git checkout d/user-gateway
git fetch origin && git merge origin/develop          # la începutul zilei și după orice merge în develop
# ... lucrezi ...
git add user-service/ api-gateway/
git commit -m "feat(user): add wallet top-up endpoint"
git push origin d/user-gateway
gh pr create --base develop --head d/user-gateway --title "feat(user): wallet top-up" --body "Closes #<nr>"
```

**Release la final de sprint (doar tu):**
```bash
gh pr create --base main --head develop --title "release: v0.3.0" --body "Sprint S3"
# după merge:
git fetch origin && git tag -a v0.3.0 origin/main -m "Sprint S3" && git push origin v0.3.0
```

**Conflicte de merge:** urmează [CONTRIBUTING §5](../../CONTRIBUTING.md#5-conflicte-de-merge).

## 11. Definition of Done

- [ ] `./mvnw -B verify` e verde în `user-service` / `api-gateway`;
- [ ] criteriile „Gata când…” ale task-ului sunt îndeplinite;
- [ ] fiecare regulă de bani are test: rezervare, eliberare, decontare;
- [ ] contractele și colecția Postman sunt actualizate;
- [ ] nu există secrete în cod sau în loguri;
- [ ] PR-ul spre `develop` are CI-ul verde;
- [ ] funcționează în stack-ul complet (`docker compose up -d --build`).

## 12. Resurse și ajutor

- **Spring Security, autentificare JDBC (`users` + `authorities`):** <https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/jdbc.html>
- **Spring Security, resource server JWT:** <https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html> și varianta reactivă: <https://docs.spring.io/spring-security/reference/reactive/oauth2/resource-server/jwt.html>
- **Spring Cloud Gateway (Server WebFlux):** <https://docs.spring.io/spring-cloud-gateway/reference/>
- **Spring Data JPA, locking:** <https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html>
- **ProblemDetail (RFC 9457):** <https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html>
- **Pe cine întrebi:**
  - contracte și arhitectură: **M**;
  - baza de date și fișierele comune din auction-service: **K**;
  - Docker, CI, WebSocket și cloud: **R**;
  - front-end și ce așteaptă UI-ul: **A**.
- **Dacă folosești un asistent AI:** pune-l să citească întâi ghidul acesta, `docs/api-contracts.md` și convențiile din `CONTRIBUTING.md` §6a.
