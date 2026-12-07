<!-- Responsabil: D (Project Manager). Înlocuiește fostele capitole 8 (infrastructura), 9 (securitatea) și 10 (planul); conținutul lor esențial e acum în capitolele 4 și 8. Versiunea 2 (07.12.2026). -->

# Plan și concluzii

## Planul de implementare

Tabelul: Planul de implementare pentru sprinturile S3 și S4

| Sprint | Livrabile |
|---|---|
| S3 (07.12 – 20.12.2026) | autentificarea pe tabelele `users` și `authorities`, cu JWT; validarea tokenului în gateway; portofelul și API-ul intern; crearea, răsfoirea, pornirea și închiderea licitațiilor; plasarea ofertelor cu lock și anti-sniping; difuzarea live a ofertelor; paginile principale din front-end; aplicația completă în Docker Compose |
| S4 (04.01 – 17.01.2027) | decontarea la închidere; notificările private; testul cu oferte paralele; colecția Postman în CI; implementarea în cloud; scenariul de demonstrație și prezentarea finală |

**Stadiul la 07.12.2026:** proiectarea, contractele API, migrațiile bazei de date, scheletul serviciilor, Docker Compose și integrarea continuă sunt gata; logica de business se implementează în S3 și S4, după planul de mai sus.

## Riscuri

Tabelul: Riscurile principale ale proiectului

| Risc | Măsură |
|---|---|
| Întârzieri în implementare | sarcini mici, fiecare cu responsabil și termen; prioritate pentru funcționalitățile Must |
| Erori de concurență la licitare | lock pesimist, constrângeri unice, test automat cu oferte paralele |
| Integrarea târzie a modulelor | contracte API fixate; implementarea `stub` a `WalletClient` |
| Limitele mediului de cloud | doar două servicii Java și o instanță MySQL; o implementare de probă înainte de demonstrație |

## Concluzii

- Proiectul acoperă cerințele disciplinei: două microservicii Spring Boot care comunică prin REST, un API gateway, o bază de date MySQL cu câte o schemă per serviciu, containere Docker orchestrate cu Docker Compose și implementare în cloud.
- Arhitectura cu două servicii păstrează problemele interesante ale unei licitații live (concurența, banii, timpul real) și are mai puține componente de configurat și de integrat.
- Autentificarea folosește schema standard Spring Security, un model cunoscut și ușor de verificat.
- Corectitudinea se bazează pe mecanisme simple, care pot fi testate automat: lock-ul pe licitație, rezervarea fondurilor și decontarea idempotentă.

## Dezvoltări ulterioare

- Un broker de mesaje (RabbitMQ), pentru evenimente garantate și mai multe instanțe ale auction-service.
- Tokenuri semnate RS256, cu cheie publică, și tokenuri de reîmprospătare.
- Stocarea fotografiilor într-un serviciu de stocare de obiecte.
- Căutarea după titlu, anularea licitațiilor programate, notificările prin email.
