<!-- Responsabil: M (Technical Lead). Cerința (d): modelarea arhitecturii; comasează fostele capitole 4, 8 și 9. Surse: docs/architecture.md, docs/decisions/. Versiunea 2 (07.12.2026). -->

# Arhitectura sistemului

## Componentele sistemului

Aplicația are o **arhitectură cu microservicii** [3], [4]: două servicii Spring Boot, fiecare cu baza lui de date, în spatele unui **API gateway** [5], care este punctul unic de intrare pentru front-end. Disciplina cere cel puțin două microservicii, așa că ofertele și notificările în timp real, care lucrează direct pe datele licitației, sunt module ale auction-service, nu servicii separate.

![Diagrama de componente a sistemului](../../diagrams/png/component.png)

Tabelul: Componentele sistemului

| Componentă | Port | Responsabilitate | Date |
|---|---|---|---|
| frontend (React, servit de nginx) | 3000 | interfața web, conexiunea WebSocket, cronometrele | — |
| api-gateway (Spring Cloud Gateway) | 8080 | rutare, validarea JWT, propagarea identității, CORS | — |
| user-service | 8081 | conturi și roluri, autentificare, portofel, rezervări, decontări | `user_db` |
| auction-service | 8082 | modulele `auction` (licitații, fotografii, planificator), `bid` (oferte), `live` (timp real) și `client` (apelurile către user-service) | `auction_db` |
| MySQL 8.4 | 3306 | o instanță, două scheme, câte un utilizator per serviciu | — |

## Comunicarea între componente

- **Front-end → gateway → servicii:** REST/JSON. Gateway-ul trimite `/api/auth`, `/api/users` și `/api/wallet` la user-service, iar `/api/auctions`, `/api/bids` și `/ws` la auction-service.
- **auction-service → user-service:** REST pe rețeaua internă, cu header-ul `X-Internal-Key`, care conține o cheie secretă. Căile `/internal/**` nu au rută în gateway, deci nu sunt accesibile din exterior.
- **Timp real:** modulele `auction` și `bid` publică evenimente Spring, pe care modulul `live` le preia după commit și le trimite prin STOMP peste WebSocket [6]: pe topicul public al licitației (`/topic/auctions/{id}`) sau în coada privată a unui utilizator (`/user/queue/notifications`).

Tabelul: API-ul intern al user-service

| Endpoint | Apelat de | Scop |
|---|---|---|
| `PUT /internal/wallet/reservations` | modulul `bid` | rezervă suma ofertei în portofelul licitantului |
| `DELETE /internal/wallet/reservations` | modulul `bid` | eliberează rezervarea fostului lider |
| `POST /internal/wallet/settlements` | modulul `auction` | decontează o licitație încheiată, o singură dată (idempotent) |

## Plasarea unei oferte

Plasarea unei oferte este fluxul cel mai sensibil: mai mulți utilizatori pot licita simultan, iar oferta mută bani în celălalt serviciu. Modulul `bid` o execută într-o singură tranzacție, ținând un **lock pesimist** pe rândul licitației [7].

![Diagrama de secvență pentru plasarea unei oferte](../../diagrams/png/sequence-place-bid.png)

1. **Lock:** `SELECT … FOR UPDATE` pe rândul din `auctions`; ofertele simultane la aceeași licitație se execută una după alta.
2. **Verificări:** licitația trebuie să fie activă (altfel 409), licitantul nu poate fi vânzătorul (403), iar suma trebuie să fie cel puțin prețul de pornire, la prima ofertă, sau prețul curent plus incrementul minim (altfel 400).
3. **Rezervarea fondurilor** prin `WalletClient`; dacă fondurile nu ajung, oferta este respinsă (409).
4. **Actualizarea licitației și salvarea ofertei.** Dacă au rămas mai puțin de 30 de secunde, sfârșitul licitației se mută cu 30 de secunde (anti-sniping).
5. **Eliberarea rezervării fostului lider.**
6. **După commit:** `BID_PLACED` pe topicul licitației și `OUTBID` în coada fostului lider.

Notificările pleacă doar după commit, ca să nu anunțe o ofertă anulată. Alternativa, optimistic locking cu reîncercări, a fost respinsă, pentru că ar fi cerut compensarea rezervărilor la fiecare conflict.

## Ciclul de viață al licitației

O licitație trece prin stările `SCHEDULED`, `ACTIVE` și `ENDED`. Tranzițiile sunt făcute de un job din modulul `auction`, care rulează la fiecare secundă. Jobul blochează și el rândul licitației, deci o ofertă și închiderea nu se pot suprapune. La închidere, licitația devine întâi `ENDED`, cu decontarea `PENDING`. Apelul de decontare către user-service se face după commit, ca lock-ul să nu fie ținut pe durata unui apel HTTP. Dacă user-service nu răspunde, decontarea se reîncearcă la următorul tick; fiind idempotentă, nu poate fi aplicată de două ori.

![Diagrama de stări a unei licitații](../../diagrams/png/state-auction.png)

## Securitate

**Conturile și rolurile** folosesc schema JDBC standard din Spring Security [8], adică tabelele `users` și `authorities` (capitolul 7). La autentificare, `JdbcUserDetailsManager` citește utilizatorul și rolurile lui, iar parola se compară cu hash-ul **BCrypt**. Dacă datele sunt corecte, user-service emite un **JSON Web Token** [9] semnat HS256, valabil 60 de minute, cu username-ul în `sub` și rolurile în `roles`.

![Autentificarea și propagarea identității prin gateway](../../diagrams/png/sequence-login.png)

- **Gateway-ul** validează tokenul pentru tot traficul HTTP; rutele protejate fără token valid primesc 401. Gateway-ul șterge header-ele de identitate trimise de client și adaugă `X-User-Name` din token, deci nimeni nu se poate da drept alt utilizator.
- **Serviciile** au încredere în `X-User-Name` și nu parsează tokenul. Excepție face conexiunea WebSocket: auction-service validează tokenul trimis la conectarea STOMP, iar coada privată este disponibilă doar conexiunilor autentificate.
- **Alte măsuri:** toate cererile sunt validate; fotografiile se acceptă doar ca jpeg, png sau webp de maximum 5 MB și se salvează sub nume aleatoare; secretele stau doar în variabile de mediu.

## Infrastructură și testare

- **Docker:** fiecare componentă are o imagine Docker, iar Docker Compose [10] pornește cele cinci containere (MySQL, user-service, auction-service, api-gateway, front-end), cu healthcheck-uri și ordine de pornire.
- **Integrare continuă:** GitHub Actions compilează și testează componentele modificate la fiecare push.
- **Cloud (S4):** imaginile se publică în GitHub Container Registry și rulează cu Docker Compose pe o mașină virtuală, cu doar porturile 80, 443 și 22 deschise.
- **Testare:** teste unitare (JUnit, Mockito), teste pe MySQL real cu Testcontainers (inclusiv oferte paralele), colecția Postman rulată automat cu Newman și scenariul de demonstrație din front-end.

## Decizii și tehnologii

Tabelul: Deciziile de arhitectură și alternativele respinse

| Decizie | Alternativă respinsă | Motiv |
|---|---|---|
| Două microservicii, cu module în auction-service (ADR-005) | patru servicii în spatele gateway-ului | disciplina cere minimum două; ofertele și notificările lucrează pe datele licitației |
| Tabelele Spring Security `users` și `authorities` (ADR-005) | tabel propriu, cu o coloană `role` | modelul din curs; autentificarea nu cere cod SQL propriu |
| Lock pesimist pe rândul licitației (ADR-001) | `@Version` și reîncercare | ordine strictă a ofertelor, fără compensări |
| Validarea JWT doar în gateway (ADR-002) | validarea în fiecare serviciu | un singur loc pentru securitate |
| O schemă per serviciu, pe o instanță MySQL (ADR-004) | o schemă comună | izolare între servicii, cu resurse puține |
| Evenimente Spring pentru timp real | broker de mesaje (RabbitMQ) | evenimentele se produc și se trimit în același serviciu |

Tabelul: Tehnologiile folosite

| Domeniu | Tehnologie | Versiune |
|---|---|---|
| Backend | Java; Spring Boot (Web MVC, Data JPA, Security, WebSocket) | 21; 4.1.2 |
| Gateway | Spring Cloud Gateway Server WebFlux | Spring Cloud 2025.1.4 |
| Persistență | MySQL, Hibernate ORM, Flyway | 8.4, 7.4, 12 |
| Front-end | React, TypeScript, Vite, STOMP.js | 19, 7.0, 8, 7.5 |
| Containere și CI/CD | Docker, Docker Compose, nginx, GitHub Actions | Compose v2, nginx 1.30 |
| Testare | JUnit, Mockito, Testcontainers, Postman / Newman | JUnit 6, Testcontainers 2 |
