<!-- Responsabil: K (Scrum Master). Versiunea 3 (07.12.2026): scurtată la 8–12 pagini. -->

# Metodologia de dezvoltare

Echipa lucrează după **Scrum** [2], cu practici **DevOps** pentru partea tehnică: integrare continuă, containere și livrare în cloud. Am ales Scrum în locul modelului Waterfall [1] pentru că cerințele se clarifică pe parcurs, iar proiectul are termene intermediare fixe: fiecare sprint livrează un increment funcțional, iar feedback-ul intră în sprintul următor. De exemplu, după observațiile coordonatorului la prima versiune a acestui raport, arhitectura a fost simplificată și backlog-ul a fost replanificat la începutul sprintului S3.

- **Roluri Scrum:** Product Owner (A), Scrum Master (K) și echipa de dezvoltare, formată din toți cei cinci membri.
- **Evenimente:** sprinturi de două săptămâni, cu planning, review și retrospectivă; stand-up asincron în chatul echipei.
- **Backlog:** poveștile utilizator și sarcinile sunt issues pe GitHub, cu criterii de acceptanță, prioritate MoSCoW și responsabil; fiecare sprint are un milestone.
- **Definition of Done:** codul compilează, testele trec, pull request-ul are integrarea continuă verde, iar funcționalitatea rulează în Docker Compose.
- **Git:** ramurile `main` (versiuni stabile), `develop` (integrare) și câte o ramură per membru; modificările intră doar prin pull request revizuit.

Tabelul: Calendarul sprinturilor

| Sprint | Perioada | Obiectiv |
|---|---|---|
| S0 | 28.10 – 08.11.2026 | mediul de lucru, scheletul aplicației, integrarea continuă |
| S1 | 09.11 – 22.11.2026 | diagramele UML, baza de date, contractele API |
| S2 | 23.11 – 06.12.2026 | Raportul Tehnic, primele entități |
| S3 | 07.12 – 20.12.2026 | autentificare, portofel, licitații, licitare live, paginile front-end |
| S4 | 04.01 – 17.01.2027 | decontare, notificări private, teste Postman, cloud, demonstrație |
