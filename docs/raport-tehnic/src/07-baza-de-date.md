<!-- Responsabil: K. Sursa: docs/database/README.md. Versiunea 3 (07.12.2026): scurtată la 8–12 pagini. -->

# Structura bazei de date

Datele stau într-o instanță MySQL 8.4, cu câte o schemă pentru fiecare serviciu: `user_db` (user-service) și `auction_db` (auction-service). Diagrama urmează stilul din curs [1]: fiecare tabel are toate coloanele cu tipul lor, cheile primare și străine sunt marcate, iar relațiile 1:1 și 1:n folosesc notația crow's foot. În interiorul unei scheme, relațiile au chei străine (linii continue); între scheme, coloanele `*_username` și `auction_id` sunt referințe logice (linii punctate). Schemele sunt create de migrațiile Flyway ale fiecărui serviciu.

![Structura bazei de date: tabelele și relațiile](../../diagrams/png/er-diagram.png)

Conturile folosesc exact tabelele Spring Security prezentate la curs [1], [4], citite de `JdbcUserDetailsManager`:

```sql
CREATE TABLE users (
    username VARCHAR(50)  NOT NULL PRIMARY KEY,
    password VARCHAR(500) NOT NULL, -- hash BCrypt
    enabled  TINYINT(1)   NOT NULL DEFAULT 1
);
CREATE TABLE authorities (
    username  VARCHAR(45) NOT NULL,
    authority VARCHAR(45) NOT NULL, -- ROLE_USER, ROLE_ADMIN
    FOREIGN KEY (username) REFERENCES users (username)
);
```

Codul: Tabelele users și authorities din migrația V1__init.sql (fragment)

Datele de profil (`email`, `display_name`, `created_at`) stau în tabelul `user_profiles`, legat 1:1 de `users`, astfel încât `users` și `authorities` rămân identice cu schema standard.

**Relațiile:** `users` 1:n `authorities`; `users` 1:1 `user_profiles` și 1:1 `wallets`; `wallets` 1:n `wallet_reservations` și 1:n `wallet_transactions`; `users` 1:n `wallet_settlements`, ca vânzător sau ca câștigător; `auctions` 1:n `auction_photos` (maximum cinci) și 1:n `bids`.
