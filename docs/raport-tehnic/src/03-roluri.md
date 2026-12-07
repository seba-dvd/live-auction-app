<!-- Responsabil: D (Project Manager). Cerința (b): rolurile și responsabilitățile din echipă. Versiunea 2 (07.12.2026). -->

# Roluri și responsabilități

## Echipa

Cursul recomandă împărțirea responsabilităților pe dezvoltarea microserviciilor, Docker, CI/CD, baza de date și cloud, plus rolurile de Scrum Master, Product Owner, Technical Lead și Project Manager [1]. Fiecare membru are **un rol de coordonare** și **o componentă tehnică** pe care o deține, astfel încât toți cei cinci scriu cod de business.

Tabelul: Membrii echipei, rolurile și componentele deținute

| ID | Membru | Rol | Componente deținute |
|---|---|---|---|
| D | Pilat David Sebastian | Project Manager | api-gateway; user-service (conturi, autentificare, portofel) |
| M | Mituleci Tudor | Technical Lead | modulul `bid` din auction-service (plasarea ofertelor); contractele API și arhitectura |
| K | Kubanda Andrei | Scrum Master | modulul `auction` din auction-service (licitații, fotografii, planificator); designul bazei de date |
| A | Nicolescu Andreas | Product Owner | front-end-ul (React); backlog-ul produsului |
| R | Luncașu Răzvan | DevOps Engineer | modulul `live` din auction-service (WebSocket); Docker, CI/CD, cloud, Postman |

## Responsabilitățile rolurilor

Tabelul: Responsabilitățile rolurilor de coordonare

| Rol | Responsabilități |
|---|---|
| Project Manager (D) | administrează depozitul GitHub; integrează `develop` în `main` la final de sprint; urmărește termenele și riscurile; asamblează Raportul Tehnic și coordonează prezentările |
| Technical Lead (M) | deține contractele API și documentul de arhitectură; aprobă orice modificare de contract; stabilește convențiile de cod; coordonează deciziile de arhitectură și integrarea |
| Scrum Master (K) | facilitează evenimentele Scrum; ține la zi milestone-urile și etichetele; elimină blocajele sau le escaladează către Project Manager |
| Product Owner (A) | scrie și prioritizează poveștile utilizator; le acceptă la sprint review; realizează diagrama cazurilor de utilizare și scenariul de demonstrație |
| DevOps Engineer (R) | deține Dockerfile-urile, Docker Compose, CI/CD și mediul de cloud; întreține colecția Postman; îi ajută pe colegi la problemele de mediu |

## Matricea RACI

R = execută; A = răspunde și aprobă; C = consultat; I = informat.

Tabelul: Matricea RACI a proiectului

| Activitate | D | M | K | A | R |
|---|---|---|---|---|---|
| Planificare, termene, riscuri | A/R | C | C | C | C |
| Arhitectură și contracte API | C | A/R | C | C | C |
| Backlog și priorități | C | C | C | A/R | I |
| Evenimente Scrum | C | I | A/R | C | I |
| api-gateway și user-service | R | A | I | C | I |
| auction-service: licitații și baza de date | C | A | R | I | I |
| auction-service: oferte | C | A/R | C | I | I |
| auction-service: timp real; Docker, CI/CD, cloud | C | A | I | I | R |
| Front-end | I | A | I | R | I |
| Raport Tehnic și prezentări | A/R | R | R | R | R |

## Proprietatea codului

- Fiecare membru modifică doar folderele sau pachetele pe care le deține. În auction-service, proprietatea este pe module: `auction` (K), `bid` (M) și `live` (R), iar modulul `client`, cu apelurile către user-service, aparține lui K și M.
- Fișierele comune (Docker Compose, CI, contractele API, documentația de arhitectură) se modifică prin pull request revizuit de proprietarul lor. Fișierul `CODEOWNERS` cere automat această revizuire.
- Deciziile importante se documentează în ADR-uri, iar fiecare membru are un ghid individual cu sarcinile lui pe sprinturi.
