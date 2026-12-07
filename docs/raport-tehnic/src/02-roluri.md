<!-- Responsabil: D (Project Manager). Cerința 2: desemnarea și descrierea rolurilor și responsabilităților. Versiunea 4 (07.12.2026): structura cerută la curs. -->

# Roluri și responsabilități în cadrul echipei

Fiecare membru are un rol de coordonare, dintre cele recomandate la curs [1], și o componentă tehnică pe care o implementează.

Tabelul: Membrii echipei, rolurile și responsabilitățile

| ID | Membru | Rol | Responsabilități |
|---|---|---|---|
| D | Pilat David Sebastian | Project Manager | termenele și riscurile, depozitul GitHub, Raportul Tehnic; api-gateway și user-service |
| M | Mituleci Tudor | Technical Lead | contractele API și arhitectura; modulul `bid` (oferte) din auction-service |
| K | Kubanda Andrei | Scrum Master | evenimentele Scrum, designul bazei de date; modulul `auction` (licitații, planificator) |
| A | Nicolescu Andreas | Product Owner | backlog-ul și prioritățile, scenariul de demonstrație; front-end-ul React |
| R | Luncașu Răzvan | DevOps Engineer | Docker, integrare și livrare continuă, cloud, Postman; modulul `live` (WebSocket) |

Fiecare membru modifică doar codul pe care îl deține. Fișierele comune (Docker Compose, contractele API, configurația) se schimbă prin pull request revizuit de proprietarul lor, regulă impusă automat de fișierul `CODEOWNERS`.
