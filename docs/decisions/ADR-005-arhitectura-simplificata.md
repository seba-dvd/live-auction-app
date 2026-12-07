# ADR-005: Arhitectură simplificată: două microservicii și schema Spring Security

- **Status:** Acceptat
- **Data:** 07.12.2026
- **Proprietar:** D (PM), în urma feedback-ului coordonatorului
- **Aprobat de:** M (la review-ul PR-ului)

## Context

**Feedback-ul coordonatorului la Raportul Tehnic de proiectare** (07.12.2026):
- arhitectura v1 (api-gateway + 4 microservicii) este prea complexă;
- pentru Spring Security trebuie folosite tabelele `users` și `authorities` din Lecția 4, slide 17;
- diagramele de clase și cea a bazei de date trebuie refăcute după Lecția 1.

**Ce cere cursul** (Lecția 1, slide 4): minimum 2 microservicii Spring Boot cu comunicare REST, bază de date SQL, Docker și Docker Compose, cloud.

**Problemele variantei v1:**
- O ofertă cerea trei apeluri sincrone din bidding-service (citirea licitației, rezervarea fondurilor, `bid-placed`), plus o compensare când ultimul eșua.
- Starea licitației era păstrată de două ori: în `auction_db.auctions` și în `bidding_db.auction_bid_state`.
- notification-service primea fiecare eveniment printr-un apel HTTP în plus (`POST /internal/events`).
- MySQL, gateway-ul, cele 4 servicii și front-end-ul însemnau 7 containere pe fiecare laptop.

**Momentul:** la începutul S3 niciun serviciu nu are încă entități, date reale sau logică de business. Schimbarea costă acum doar documente, schelete și issues.

## Opțiuni analizate

1. **Păstrăm cele 4 servicii.** Contrazice feedback-ul, iar complexitatea nu aduce beneficii la scara proiectului.
2. **Trei servicii: user, auction și bidding** (notificările intră în auction-service).
   - (+) Ofertele rămân un serviciu separat.
   - (−) Rămân apelurile sincrone și compensarea la fiecare ofertă, iar starea licitației rămâne dublată.
3. **Două servicii: user-service și auction-service**; ofertele și notificările live devin module ale auction-service.
   - (+) O ofertă face un singur apel de rețea (rezervarea fondurilor) și nu mai are nevoie de compensare.
   - (+) Starea licitației are o singură sursă de adevăr, iar lock-ul se ia direct pe rândul din `auctions`.
   - (+) Notificările devin evenimente Spring în proces, fără HTTP.
   - (−) Trei membri (K, M, R) lucrează în același serviciu.
4. **Monolit.** Nu respectă cerința de minimum 2 microservicii.

## Decizie

**Opțiunea 3**, împreună cu schema Spring Security din curs:

1. **Servicii:** api-gateway (D), user-service (D) și auction-service, cu modulele `auction` (K), `bid` (M), `live` (R) și `client` (K și M). Se șterg bidding-service, notification-service și schema `bidding_db`.
2. **Conturi:**
   - se folosește schema JDBC standard Spring Security, `users(username PK, password, enabled)` și `authorities(username, authority)`, prin `JdbcUserDetailsManager`;
   - `users` și `authorities` au exact coloanele și tipurile din slide; `email`, `display_name` și `created_at` stau în `user_profiles` (1:1 cu `users`). Decizie din 07.12.2026, după merge-ul #156: V1 din user-service s-a rescris încă o dată, în aceeași zi, înainte ca cineva să aibă date sau entități pe el.
3. **Identitate:** `username` identifică utilizatorul peste tot:
   - cheia primară din `users` și `sub` din JWT;
   - header-ul `X-User-Name` (dispare `X-User-Id`);
   - coloanele `*_username` din `auction_db` și din tabelele portofelului.
4. **Licitații:** tabelele `items` și `auction_bid_state` dispar. Titlul și descrierea trec în `auctions`, iar ofertele blochează direct rândul licitației.
5. **Notificări:** evenimente Spring publicate în tranzacție și trimise de modulul `live` după commit (`@TransactionalEventListener(AFTER_COMMIT)`). Dispare `POST /internal/events`.
6. **API intern:** rămâne doar portofelul din user-service (`/internal/wallet/reservations`, `/internal/wallet/settlements`).
7. **Migrații:**
   - fișierele `V1__init.sql` ale ambelor servicii se rescriu, ca excepție unică de la regula „după 30.11 doar `V2+`”, pentru că nu există date reale;
   - fiecare membru rulează o singură dată `docker compose down -v`.

## Consecințe

- **Mai simplu:**
  - 5 containere în loc de 7;
  - un singur client între servicii (`WalletClient`);
  - securitatea urmează exact modelul din curs.
- **Riscuri acceptate:**
  - Trei membri lucrează în auction-service. Riscul de conflicte scade prin pachete separate, CODEOWNERS pe pachete și interfețe stabilite la începutul S3: evenimentele Java și `WalletClient`.
  - Ofertele nu se mai pot scala separat de licitații, ceea ce nu contează la scara proiectului.
- **De făcut** (PR-ul `chore/simplify-architecture`):
  - contractele API trec la v2;
  - se actualizează arhitectura, ADR-001…004, diagramele UML și ER, Raportul Tehnic, ghidurile echipei și issues pentru S3–S4;
  - Docker Compose, CI-ul și scriptul de inițializare a bazei de date trec la 2 servicii și 2 scheme.
