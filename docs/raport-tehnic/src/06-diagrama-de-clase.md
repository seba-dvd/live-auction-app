<!-- Responsabil: M (asamblează), cu input de la D și K. Sursa: docs/uml/class-diagram.puml. Versiunea 3 (07.12.2026): scurtată la 8–12 pagini. -->

# Diagrama de clase

Fiecare clasă are cele trei compartimente din curs [1]: numele, atributele cu tipul lor și operațiile. Relațiile folosite sunt asocierea cu multiplicități, compoziția (romb plin) și dependența (linie punctată cu săgeată).

![Diagrama de clase: modelul de domeniu](../../diagrams/png/class-diagram.png)

- **user-service:** `User` (tabelul `users`) are unul sau mai multe roluri (`Authority`), un profil (`UserProfile`) și un portofel (`Wallet`). Portofelul compune rezervările (`WalletReservation`) și istoricul tranzacțiilor (`WalletTransaction`), iar `WalletSettlement` înregistrează fiecare decontare.
- **auction-service:** `Auction` păstrează starea licitației (preț, lider, sfârșit, stare) și compune până la cinci fotografii (`AuctionPhoto`); fiecare ofertă (`Bid`) aparține unei licitații.
- **Între servicii** nu există asocieri între obiecte: clasele se referă una la alta prin username sau prin identificatorul licitației, ca dependențe `<<ref. logică>>`.
