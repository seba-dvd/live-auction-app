<!-- Responsabil: K. Cerința 3: structura bazei de date (tabele, relații între ele). Sursa: docs/database/README.md. Versiunea 4 (07.12.2026): structura cerută la curs. -->

# Structura bazei de date

Datele stau într-o instanță MySQL 8.4, cu câte o schemă pentru fiecare microserviciu: `user_db` (user-service) și `auction_db` (auction-service). Diagrama urmează stilul din curs [1]: fiecare tabel are toate coloanele cu tipul lor, cheile primare și străine sunt marcate, iar relațiile 1:1 și 1:n folosesc notația crow's foot. În interiorul unei scheme, relațiile au chei străine (linii continue); între scheme, coloanele `*_username` și `auction_id` sunt referințe logice (linii punctate). Schemele sunt create de migrațiile Flyway ale fiecărui serviciu. Diagrama completă este în figura de la finalul capitolului.

Tabelul: Tabelele bazei de date

| Schemă | Tabel | Conține |
|---|---|---|
| `user_db` | `users` | conturile: username, parola (hash BCrypt), contul activ sau nu |
| | `authorities` | rolurile fiecărui cont: `ROLE_USER`, `ROLE_ADMIN` |
| | `user_profiles` | emailul, numele afișat și data creării contului |
| | `wallets` | portofelul: soldul și suma rezervată |
| | `wallet_reservations` | suma rezervată de un utilizator pentru o licitație |
| | `wallet_transactions` | istoricul mișcărilor de bani |
| | `wallet_settlements` | decontarea fiecărei licitații încheiate, o singură dată |
| `auction_db` | `auctions` | licitația: titlu, prețuri, interval, stare, lider și câștigător |
| | `auction_photos` | fotografiile unei licitații |
| | `bids` | istoricul ofertelor |

**Relațiile:** `users` 1:n `authorities`; `users` 1:1 `user_profiles` și 1:1 `wallets`; `wallets` 1:n `wallet_reservations` și 1:n `wallet_transactions`; `users` 1:n `wallet_settlements`, ca vânzător sau ca câștigător; `auctions` 1:n `auction_photos` (maximum cinci) și 1:n `bids`.

Conturile folosesc exact tabelele Spring Security prezentate la curs [1], [4], citite de `JdbcUserDetailsManager` la autentificare:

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

Datele de profil stau separat, în `user_profiles`, astfel încât `users` și `authorities` rămân identice cu schema standard.

![Structura bazei de date: tabelele și relațiile](../../diagrams/png/er-diagram.png){landscape}
