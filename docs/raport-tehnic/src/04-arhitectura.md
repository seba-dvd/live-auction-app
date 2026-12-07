<!-- Responsabil: M (Technical Lead). Sursa detaliată: docs/architecture.md. Versiunea 3 (07.12.2026): scurtată la 8–12 pagini. -->

# Arhitectura sistemului

Aplicația are o **arhitectură cu microservicii** [3]: două servicii Spring Boot, fiecare cu schema lui de bază de date, în spatele unui **API gateway**, punctul unic de intrare pentru front-end. Ofertele și notificările în timp real lucrează direct pe datele licitației, de aceea sunt module ale auction-service, nu servicii separate.

![Diagrama de componente a sistemului](../../diagrams/png/component.png)

- **api-gateway** (Spring Cloud Gateway) rutează cererile, validează tokenul JWT și transmite identitatea utilizatorului în header-ul `X-User-Name`.
- **user-service** gestionează conturile, autentificarea, portofelul și decontările (schema `user_db`).
- **auction-service** (schema `auction_db`) are patru module: `auction` (licitații, fotografii și jobul care pornește și închide licitațiile), `bid` (plasarea ofertelor), `live` (WebSocket) și `client` (apelurile către user-service).

**Comunicarea.** Front-end-ul apelează serviciile prin gateway, cu REST/JSON. auction-service apelează user-service prin REST intern, protejat cu o cheie secretă (`X-Internal-Key`), ca să rezerve și să deconteze fonduri; căile `/internal/**` nu sunt expuse prin gateway. Evenimentele în timp real pleacă după commit prin STOMP peste WebSocket [6], pe topicul licitației sau în coada privată a unui utilizator.

**Plasarea unei oferte.** Modulul `bid` execută oferta într-o singură tranzacție, cu un lock pesimist (`SELECT … FOR UPDATE`) pe rândul licitației [7], deci ofertele simultane se execută una după alta. Pașii sunt: verifică licitația și suma minimă, rezervă fondurile în user-service, actualizează prețul și liderul, aplică anti-sniping și eliberează rezervarea fostului lider. Notificările pleacă doar după commit, ca să nu anunțe o ofertă anulată.

**Securitatea.** Conturile folosesc tabelele Spring Security `users` și `authorities` (capitolul 7). La autentificare, `JdbcUserDetailsManager` [4] citește utilizatorul și rolurile lui, iar parola se verifică cu BCrypt. user-service emite apoi un JSON Web Token [5] semnat HS256, valabil 60 de minute. Gateway-ul validează tokenul, șterge header-ele de identitate trimise de client și adaugă `X-User-Name`, deci nimeni nu se poate da drept alt utilizator.

**Infrastructura și testarea.** Fiecare componentă are o imagine Docker, iar Docker Compose pornește cinci containere: MySQL, user-service, auction-service, api-gateway și front-end. GitHub Actions compilează și testează codul la fiecare push, iar în sprintul S4 aplicația rulează pe o mașină virtuală în cloud. Testarea folosește teste unitare, teste pe MySQL real cu Testcontainers, colecția Postman și front-end-ul.

**Tehnologii:** Java 21, Spring Boot 4.1, Spring Cloud Gateway, MySQL 8.4 cu Flyway, React 19 cu TypeScript, Docker Compose și GitHub Actions.
