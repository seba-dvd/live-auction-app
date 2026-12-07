<!-- Responsabil: M (asamblează), cu input de la D și K. Cerința (d): diagrama de clase. Surse: docs/uml/class-*.puml. Versiunea 2 (07.12.2026). -->

# Diagrama de clase

**Notația** este cea din curs [1]:
- fiecare clasă are trei compartimente: numele, atributele (`- atribut : Tip`) și operațiile (`+ operație(param : Tip) : TipReturnat`);
- vizibilitatea este `+` (public), `-` (privat) sau `#` (protejat);
- relațiile folosite sunt asocierea (cu multiplicități și, unde contează, cu săgeata navigabilității), compoziția (romb plin), moștenirea (triunghi gol, linie continuă), realizarea unei interfețe (triunghi gol, linie punctată) și dependența (linie punctată cu săgeată și stereotip).

**Două niveluri, fără repetări:** modelul de domeniu arată entitățile ambelor servicii, iar diagramele pe servicii arată clasele aplicației (controllere, servicii, repository-uri, configurație), fără să repete entitățile.

## Modelul de domeniu

![Diagrama de clase: modelul de domeniu](../../diagrams/png/class-diagram.png)

- **user-service:** `User` are unul sau mai multe roluri (`Authority`, compoziție) și exact un portofel (`Wallet`). Portofelul compune rezervările (`WalletReservation`) și istoricul tranzacțiilor (`WalletTransaction`). `WalletSettlement` înregistrează fiecare decontare, cu vânzătorul și, opțional, câștigătorul.
- **auction-service:** `Auction` păstrează starea curentă a licitației (preț, lider, sfârșit, stare, decontare) și compune până la cinci fotografii (`AuctionPhoto`). Fiecare ofertă (`Bid`) aparține unei licitații.
- **Între servicii** nu există asocieri între obiecte: clasele se referă una la alta prin username sau prin identificatorul licitației, ca dependențe cu stereotipul `<<ref. logică>>`.

## user-service

Controllerele primesc cererile și le deleagă serviciilor. `AuthService` autentifică prin Spring Security și emite tokenul cu ajutorul `JwtService`. `WalletService` și `SettlementService` mișcă banii, repository-urile moștenesc `JpaRepository`, iar `InternalApiKeyFilter` protejează API-ul intern.

![Diagrama de clase: user-service](../../diagrams/png/class-user-service.png){landscape}

## auction-service

Clasele sunt grupate pe module, fiecare cu un responsabil:
- **`auction` (K):** `AuctionController`, `AuctionService`, `PhotoService` și `AuctionLifecycleJob`, jobul care pornește și închide licitațiile;
- **`bid` (M):** `BidController` și `BidService`, care plasează oferta sub lock;
- **`live` (R):** `WebSocketConfig`, `JwtChannelInterceptor`, care validează tokenul la conectare, și `LiveEventPublisher`, care trimite evenimentele după commit;
- **`client` (K și M):** interfața `WalletClient`, realizată de o implementare HTTP și de una în memorie, folosită în dezvoltare (profilul `stub`).

![Diagrama de clase: auction-service](../../diagrams/png/class-auction-service.png)
