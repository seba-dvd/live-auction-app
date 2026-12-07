<!-- Responsabil: K. Cerința (c): structura bazei de date și relațiile dintre tabele. Sursă: docs/database/README.md. Versiunea 2 (07.12.2026). -->

# Structura bazei de date

## Principii

- **O schemă per serviciu** [4]: `user_db` aparține user-service, iar `auction_db` aparține auction-service. Fiecare serviciu are un utilizator MySQL cu drepturi doar pe schema lui, iar ambele scheme stau pe o singură instanță MySQL 8.4.
- **Relațiile din interiorul unei scheme** au chei străine reale. **Între scheme nu există chei străine:** coloanele `*_username` din `auction_db` și coloanele `auction_id` din `user_db` sunt referințe logice, a căror consistență o asigură fluxurile din capitolul 4.
- **Convenții:** motorul InnoDB, setul de caractere `utf8mb4`, momentele de timp ca `DATETIME(6)` în UTC, sumele de bani ca `BIGINT` (monede întregi), enumerările ca `VARCHAR` cu constrângeri `CHECK`.
- **Migrații:** schemele sunt create de Flyway [11] din fișierul `V1__init.sql` al fiecărui serviciu, iar Hibernate doar validează că entitățile corespund tabelelor.

Diagramele sunt desenate ca în MySQL Workbench: fiecare tabel are toate coloanele cu tipul SQL, cheia primară și cheile străine sunt marcate, iar relațiile folosesc notația crow's foot (1:1, 1:n). Liniile continue sunt chei străine, iar liniile punctate sunt referințe logice între scheme.

![Structura bazei de date: toate tabelele și relațiile](../../diagrams/png/er-diagram.png)

## Schema user_db

Conturile folosesc **tabelele Spring Security** [8] prezentate la curs [1]: `users(username, password, enabled)` și `authorities(username, authority)`, legate prin `username`. Pe lângă coloanele standard, `users` are trei coloane de profil: `email`, `display_name` și `created_at`. Astfel, autentificarea funcționează direct cu `JdbcUserDetailsManager`, fără cod SQL propriu.

```sql
CREATE TABLE users (
    username     VARCHAR(50)  NOT NULL,
    password     VARCHAR(500) NOT NULL, -- hash BCrypt
    enabled      TINYINT(1)   NOT NULL DEFAULT 1,
    email        VARCHAR(254) NOT NULL,
    display_name VARCHAR(60)  NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (username),
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE authorities (
    username  VARCHAR(50) NOT NULL,
    authority VARCHAR(50) NOT NULL,
    CONSTRAINT uq_authorities_username_authority UNIQUE (username, authority),
    CONSTRAINT fk_authorities_users FOREIGN KEY (username) REFERENCES users (username)
);
```

Codul: Tabelele Spring Security din migrația V1__init.sql a user-service (fragment)

![Schema user_db](../../diagrams/png/er-user-db.png)

Tabelul: Tabelele schemei user_db

| Tabel | Rol | Chei și constrângeri |
|---|---|---|
| `users` | conturile: schema Spring Security și profilul | PK `username`; UQ `email` |
| `authorities` | rolurile fiecărui cont (`ROLE_USER`, `ROLE_ADMIN`) | FK `username` → `users`; UQ (`username`, `authority`) |
| `wallets` | portofelul: sold și sumă rezervată | FK `username` → `users`, UQ (relație 1:1); CHECK `0 ≤ reserved ≤ balance` |
| `wallet_reservations` | suma rezervată de un utilizator pentru o licitație | FK `wallet_id` → `wallets`; UQ (`wallet_id`, `auction_id`) |
| `wallet_transactions` | istoricul mișcărilor de bani | FK `wallet_id` → `wallets`; `type` ∈ {SIGNUP_BONUS, TOP_UP, PAYMENT, PAYOUT} |
| `wallet_settlements` | decontările efectuate | PK `auction_id` (decontare idempotentă); FK `winner_username`, `seller_username` → `users` |

**Relații:** `users` 1 — 1..n `authorities`; `users` 1 — 1 `wallets`; `wallets` 1 — 0..n `wallet_reservations` și 1 — 0..n `wallet_transactions`; `users` 1 — 0..n `wallet_settlements`, ca vânzător sau ca și câștigător.

## Schema auction_db

![Schema auction_db](../../diagrams/png/er-auction-db.png)

Tabelul: Tabelele schemei auction_db

| Tabel | Rol | Chei și constrângeri |
|---|---|---|
| `auctions` | licitația și starea ei curentă: preț, lider, sfârșit, stare, decontare | PK `id`; `status` ∈ {SCHEDULED, ACTIVE, ENDED}; CHECK pe prețuri și intervale; indexuri (`status`, `start_time`) și (`status`, `end_time`) pentru job |
| `auction_photos` | fotografiile unei licitații | FK `auction_id` → `auctions` (ON DELETE CASCADE); UQ (`auction_id`, `position`), cu `position` între 0 și 4 |
| `bids` | istoricul ofertelor | FK `auction_id` → `auctions`; UQ (`auction_id`, `amount`) |

**Relații:** `auctions` 1 — 0..5 `auction_photos` și `auctions` 1 — 0..n `bids`.

## Integritatea operațiilor critice

Tabelul: Cum protejează schema operațiile critice

| Operație | Protecție |
|---|---|
| Oferte simultane la aceeași licitație | `SELECT … FOR UPDATE` pe rândul din `auctions` și UQ (`auction_id`, `amount`) în `bids` |
| Cheltuirea acelorași fonduri de două ori | o singură rezervare per licitație și CHECK `reserved ≤ balance` |
| Decontare repetată la reîncercare | cheia primară `wallet_settlements.auction_id` |
| Blocaj reciproc (deadlock) la decontare | portofelele se blochează mereu în ordinea alfabetică a username-ului |
