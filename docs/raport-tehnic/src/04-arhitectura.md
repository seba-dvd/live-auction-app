<!-- Responsabil: M (Technical Lead), cu input de la A (use case), D și K (clase). Cerința 4: modelarea arhitecturii sistemului. Surse: docs/uml/class-diagram.puml, docs/uml/use-case.puml. Versiunea 4 (07.12.2026): structura cerută la curs. -->

# Modelarea arhitecturii sistemului

**Live Auction App** este o platformă web de licitații în timp real, cu monede virtuale: utilizatorii creează licitații și licitează, iar ofertele noi apar instantaneu la toți cei care urmăresc licitația. Sistemul are o arhitectură cu microservicii [3]: un API gateway, punctul unic de intrare, și două microservicii Spring Boot care comunică prin REST, **user-service** (conturi, autentificare, portofel) și **auction-service** (licitații, oferte, notificări prin WebSocket). Fiecare microserviciu are schema lui în baza de date (capitolul 3), iar toate componentele rulează în containere Docker, cu Docker Compose. Arhitectura este modelată prin diagrama de clase și diagrama cazurilor de utilizare.

## Diagrama de clase

Fiecare clasă are cele trei compartimente din curs [1]: numele, atributele cu tipul lor și operațiile. Relațiile folosite sunt asocierea cu multiplicități, compoziția (romb plin) și dependența (linie punctată cu săgeată). Clasele sunt grupate pe cele două microservicii.

![Diagrama de clase](../../diagrams/png/class-diagram.png)

- **user-service:** `User` (tabelul `users`) are unul sau mai multe roluri (`Authority`), un profil (`UserProfile`) și un portofel (`Wallet`). Portofelul compune rezervările (`WalletReservation`) și istoricul tranzacțiilor (`WalletTransaction`), iar `WalletSettlement` înregistrează fiecare decontare.
- **auction-service:** `Auction` păstrează starea licitației (preț, lider, sfârșit, stare) și compune până la cinci fotografii (`AuctionPhoto`); fiecare ofertă (`Bid`) aparține unei licitații.
- **Între microservicii** nu există asocieri între obiecte: clasele se referă una la alta prin username sau prin identificatorul licitației, ca dependențe `<<ref. logică>>`.

## Diagrama cazurilor de utilizare

Diagrama folosește notația din curs [1]: actorii stau în afara chenarului sistemului, asocierile sunt linii simple, iar relațiile `<<include>>` și `<<extend>>` sunt săgeți punctate.

![Diagrama cazurilor de utilizare](../../diagrams/png/use-case.png)

**Actorii.** *Vizitatorul* răsfoiește și urmărește licitațiile, își creează cont și se autentifică. *Utilizatorul autentificat* este o specializare a vizitatorului, iar *Licitantul* și *Vânzătorul* sunt specializări ale utilizatorului autentificat: un cont poate și vinde, și licita. *Planificatorul* este ceasul serverului, care pornește și închide licitațiile.

**Relațiile dintre cazuri:**
- „Plasare ofertă” include „Rezervare fonduri”, iar „Prelungire anti-sniping” o extinde, dacă oferta vine în ultimele 30 de secunde;
- „Încărcare fotografii” extinde „Creare licitație”, dacă vânzătorul adaugă fotografii;
- „Închidere licitație” include „Decontare”: câștigătorul plătește, iar vânzătorul încasează.
