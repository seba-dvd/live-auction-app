# Structura bazei de date

Responsabil: **K** (design final, verificarea tuturor migrațiilor). Fiecare proprietar de serviciu își scrie propriile migrații.
Sursa de adevăr pentru tabele sunt fișierele `V1__init.sql` din fiecare serviciu. Documentul de față le explică. Versiunea curentă corespunde arhitecturii simplificate din 07.12.2026 ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)).

| Schemă | Serviciu | Utilizator MySQL | Migrații |
|---|---|---|---|
| `user_db` | user-service | `user_service` | [user-service/…/V1__init.sql](../../user-service/src/main/resources/db/migration/V1__init.sql) |
| `auction_db` | auction-service | `auction_service` | [auction-service/…/V1__init.sql](../../auction-service/src/main/resources/db/migration/V1__init.sql) |

## 1. De ce „database-per-service” pe o singură instanță MySQL

- **Izolare:**
  - fiecare serviciu are schema lui și un utilizator MySQL cu drepturi **doar** pe acea schemă (`db/init/01-init.sh`);
  - un serviciu nu poate citi sau strica datele celuilalt, ci le cere prin API;
  - asta este regula de bază a microserviciilor.
- **Cost mic:** o singură instanță MySQL 8.4, adică un container, un volum și un singur backup.
- **Fără chei străine între scheme:**
  - coloanele `*_username` din `auction_db` sunt **referințe logice** spre `user_db.users.username`;
  - în interiorul unei scheme, relațiile au chei străine reale.

Decizia completă este în [ADR-004](../decisions/ADR-004-database-per-service.md).

## 2. Convenții

- **Motor:** InnoDB, set de caractere `utf8mb4`, colaționare `utf8mb4_0900_ai_ci`.
- **Chei primare:** `BIGINT AUTO_INCREMENT`, cu trei excepții:
  - `users.username`, cheia din schema Spring Security;
  - `authorities`, care are doar unicitatea (`username`, `authority`), ca în schema standard;
  - `wallet_settlements.auction_id`, care asigură idempotența decontării.
- **Momente de timp:** `DATETIME(6)` în **UTC**. În Java sunt `Instant`, cu `hibernate.jdbc.time_zone=UTC` și `hibernate.type.preferred_instant_jdbc_type=TIMESTAMP`.
- **Monede:** `BIGINT`, fără zecimale.
- **Enumerații:** `VARCHAR(20)` + `CHECK`. În Java: `@Enumerated(EnumType.STRING)` + `@JdbcTypeCode(SqlTypes.VARCHAR)`.
- **Nume:** `snake_case` în baza de date, `camelCase` în Java (`@Column(name = "...")`). Constrângerile au nume explicite: `pk_`, `fk_`, `uq_`, `ck_`, `ix_`.
- **Migrații:** Flyway, cu `ddl-auto: validate`. Hibernate doar verifică schema, nu o modifică.
  - Fișierele `V1__init.sql` au fost rescrise o singură dată, pe 07.12.2026, pentru arhitectura simplificată. Fiecare membru rulează o dată `docker compose down -v`.
  - De acum se adaugă doar fișiere noi `V2__...sql`, `V3__...sql`. Altfel apare eroarea Flyway „checksum mismatch” pe calculatoarele colegilor.

![Vedere de ansamblu](../diagrams/png/er-diagram.png)

## 3. `user_db` (user-service, D)

![user_db](../diagrams/png/er-user-db.png)

`users` și `authorities` sunt **schema JDBC standard din Spring Security** (Lecția 4, slide 17), citită direct de `JdbcUserDetailsManager`: aceleași coloane și tipuri ca în slide. Datele contului de care Spring Security nu are nevoie (`email`, `display_name`, `created_at`) stau în `user_profiles`, în relație 1:1 cu `users`.

| Tabel | Coloană | Tip | Null | Cheie / constrângere | Descriere |
|---|---|---|---|---|---|
| `users` | `username` | VARCHAR(50) | nu | PK | `^[a-zA-Z0-9_.-]{3,30}$`; `sub` din JWT; nu se schimbă |
| | `password` | VARCHAR(500) | nu | | hash BCrypt |
| | `enabled` | TINYINT(1) | nu | implicit 1 | contul este activ |
| `authorities` | `username` | VARCHAR(45) | nu | FK → `users.username`; UQ (`username`, `authority`) | |
| | `authority` | VARCHAR(45) | nu | CHECK (`ROLE_USER`, `ROLE_ADMIN`) | un rol al utilizatorului |
| `user_profiles` | `username` | VARCHAR(50) | nu | PK, FK → `users.username` | relație 1:1 |
| | `email` | VARCHAR(254) | nu | UQ | |
| | `display_name` | VARCHAR(60) | nu | | |
| | `created_at` | DATETIME(6) | nu | | |
| `wallets` | `id` | BIGINT | nu | PK | |
| | `username` | VARCHAR(50) | nu | FK → `users.username`, UQ | relație 1:1 |
| | `balance` | BIGINT | nu | CHECK `0 ≤ reserved ≤ balance` | sold total |
| | `reserved` | BIGINT | nu | | suma rezervată pentru licitațiile active |
| | `version` | BIGINT | nu | | `@Version` (optimistic locking, plasă de siguranță) |
| | `updated_at` | DATETIME(6) | nu | | |
| `wallet_reservations` | `id` | BIGINT | nu | PK | |
| | `wallet_id` | BIGINT | nu | FK → `wallets.id` | |
| | `auction_id` | BIGINT | nu | referință logică, index | o rezervare per (portofel, licitație) |
| | `amount` | BIGINT | nu | CHECK > 0 | suma rezervată = ultima ofertă a utilizatorului |
| | `created_at`, `updated_at` | DATETIME(6) | nu | UQ (`wallet_id`, `auction_id`) | |
| `wallet_transactions` | `id` | BIGINT | nu | PK | |
| | `wallet_id` | BIGINT | nu | FK → `wallets.id`; index (`wallet_id`, `created_at`) | |
| | `type` | VARCHAR(20) | nu | CHECK (`SIGNUP_BONUS`, `TOP_UP`, `PAYMENT`, `PAYOUT`) | |
| | `amount` | BIGINT | nu | CHECK > 0 | mereu pozitiv; tipul dă sensul |
| | `auction_id` | BIGINT | da | referință logică | doar pentru `PAYMENT` / `PAYOUT` |
| | `created_at` | DATETIME(6) | nu | | |
| `wallet_settlements` | `auction_id` | BIGINT | nu | PK, referință logică | **idempotența decontării** |
| | `winner_username` | VARCHAR(50) | da | FK → `users.username` | `NULL` = fără oferte |
| | `seller_username` | VARCHAR(50) | nu | FK → `users.username` | |
| | `amount` | BIGINT | da | | |
| | `created_at` | DATETIME(6) | nu | | |

**Relații:**
- `users` 1 — 1..* `authorities` (fiecare utilizator are cel puțin `ROLE_USER`)
- `users` 1 — 1 `wallets`
- `wallets` 1 — 0..* `wallet_reservations`
- `wallets` 1 — 0..* `wallet_transactions`
- `users` 1 — 0..* `wallet_settlements`, de două ori: o dată ca vânzător și o dată, opțional, ca și câștigător

## 4. `auction_db` (auction-service, K)

![auction_db](../diagrams/png/er-auction-db.png)

Tabelele `auctions` și `auction_photos` aparțin modulului `auction` (K), iar `bids` aparține modulului `bid` (M).

| Tabel | Coloană | Tip | Null | Cheie / constrângere | Descriere |
|---|---|---|---|---|---|
| `auctions` | `id` | BIGINT | nu | PK | |
| | `seller_username` | VARCHAR(50) | nu | referință logică → `users.username`; index | vânzătorul |
| | `title` | VARCHAR(120) | nu | | 3–120 de caractere |
| | `description` | VARCHAR(2000) | nu | | |
| | `starting_price`, `min_increment` | BIGINT | nu | CHECK ≥ 1 | |
| | `current_price` | BIGINT | nu | CHECK ≥ `starting_price` | egal cu `starting_price` până la prima ofertă |
| | `highest_bidder_username` | VARCHAR(50) | da | referință logică; CHECK: `NULL` ⇔ `bid_count = 0` | liderul curent |
| | `bid_count` | INT | nu | | |
| | `start_time`, `end_time` | DATETIME(6) | nu | CHECK `end_time > start_time` | `end_time` crește la anti-sniping |
| | `original_end_time` | DATETIME(6) | nu | CHECK `end_time ≥ original_end_time` | sfârșitul inițial |
| | `extension_count` | INT | nu | | numărul de prelungiri |
| | `status` | VARCHAR(20) | nu | CHECK (`SCHEDULED`, `ACTIVE`, `ENDED`); index (`status`, `start_time`), (`status`, `end_time`) | |
| | `winner_username` | VARCHAR(50) | da | referință logică | completat la închidere |
| | `final_price` | BIGINT | da | | completat la închidere |
| | `settlement_status` | VARCHAR(20) | nu | CHECK (`NONE`, `PENDING`, `DONE`) | reîncercarea decontării |
| | `created_at` | DATETIME(6) | nu | | |
| `auction_photos` | `id` | BIGINT | nu | PK | |
| | `auction_id` | BIGINT | nu | FK → `auctions.id` ON DELETE CASCADE | |
| | `filename` | VARCHAR(64) | nu | UQ | UUID + extensie |
| | `position` | INT | nu | UQ (`auction_id`, `position`), CHECK 0..4 | 0 = fotografia principală |
| `bids` | `id` | BIGINT | nu | PK | |
| | `auction_id` | BIGINT | nu | FK → `auctions.id`; index (`auction_id`, `created_at`) | istoricul per licitație |
| | `bidder_username` | VARCHAR(50) | nu | referință logică; index (`bidder_username`, `created_at`) | „ofertele mele” |
| | `amount` | BIGINT | nu | UQ (`auction_id`, `amount`), CHECK > 0 | sumele acceptate cresc strict |
| | `created_at` | DATETIME(6) | nu | | |

**Relații:**
- `auctions` 1 — 0..5 `auction_photos` (fotografiile se șterg odată cu licitația)
- `auctions` 1 — 0..* `bids`

**Observații:**
- Indexurile pe (`status`, `start_time`) și (`status`, `end_time`) servesc jobul care rulează la fiecare secundă.
- **Rândul din `auctions` este cel blocat** cu `SELECT … FOR UPDATE` la fiecare ofertă și la închidere. Ofertele la licitații diferite nu se blochează între ele.
- **Plasa de siguranță:** `UQ (auction_id, amount)` face ca un eventual bug de concurență (două oferte egale acceptate) să eșueze la insert în loc să corupă datele.

## 5. Operații critice și cum le protejează schema

| Operație | Protecție |
|---|---|
| Două oferte simultane la aceeași licitație | `SELECT … FOR UPDATE` pe rândul din `auctions` + `UQ (auction_id, amount)` în `bids` |
| Ofertă după închidere | oferta și jobul de închidere blochează același rând din `auctions`, deci se execută una după alta |
| Fonduri cheltuite de două ori | rezervări în `wallet_reservations` + `CHECK reserved ≤ balance` + lock pe portofel |
| Decontare executată de două ori (reîncercare) | PK `wallet_settlements.auction_id` |
| Deadlock la decontare | portofelele se blochează în ordinea alfabetică a `username` |
| Rol necunoscut | `CHECK authority IN ('ROLE_USER', 'ROLE_ADMIN')` |

## 6. Lucru practic

- **Conectare din MySQL Workbench sau IntelliJ:**
  - host `localhost`, port `3306` (sau `MYSQL_HOST_PORT` din `.env`);
  - utilizatorul serviciului (ex. `auction_service` / `auction-service-dev-pw`) sau `root` / `MYSQL_ROOT_PASSWORD`.
- **Diagrama EER din Workbench:** **Database → Reverse Engineer** pe schema dorită generează diagrama, utilă pentru raport alături de diagramele PlantUML din acest folder.
- **Reset complet** (șterge toate datele): `docker compose down -v`, apoi `docker compose up -d`.
- **O coloană nouă:**
  - fișier nou `V2__add_<ceva>.sql` în serviciul tău;
  - actualizezi entitatea;
  - rulezi serviciul: Flyway aplică migrația, Hibernate validează;
  - actualizezi acest document și diagrama ER.
- **Diagramele** se regenerează cu `bash tools/diagrams/render.sh` (surse: `er-*.puml` din acest folder).
