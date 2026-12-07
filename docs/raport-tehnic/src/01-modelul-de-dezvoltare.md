<!-- Responsabil: K (Scrum Master). Cerința 1: alegerea și descrierea modelului de dezvoltare software. Versiunea 4 (07.12.2026): structura cerută la curs. -->

# Alegerea și descrierea modelului de dezvoltare software

**Alegerea.** Dintre modelele de dezvoltare prezentate la curs [1], echipa a ales **Scrum** [2], completat cu practici **DevOps**. Modelul Waterfall (cascadă) a fost respins, pentru că integrarea și testarea ar veni abia la final, iar o schimbare de cerințe ar fi costisitoare. Scrum se potrivește proiectului: cerințele se clarifică pe parcurs, există termene intermediare fixe, iar fiecare sprint livrează un increment funcțional. Adaptarea după feedback s-a văzut deja: după observațiile coordonatorului la prima versiune a acestui raport, arhitectura a fost simplificată, iar backlog-ul a fost replanificat la începutul sprintului S3.

**Descrierea.** Echipa aplică Scrum astfel:
- **roluri:** Product Owner (A), Scrum Master (K) și echipa de dezvoltare, formată din toți cei cinci membri;
- **evenimente:** sprinturi de două săptămâni, cu planning la început, review și retrospectivă la final și stand-up asincron în chatul echipei;
- **backlog:** poveștile utilizator și sarcinile sunt issues pe GitHub, cu criterii de acceptanță, prioritate MoSCoW și responsabil; fiecare sprint are un milestone;
- **Definition of Done:** codul compilează, testele trec, pull request-ul are integrarea continuă verde, iar funcționalitatea rulează în Docker Compose;
- **practici DevOps:** integrare continuă cu GitHub Actions la fiecare push, containere Docker și livrare în cloud;
- **Git:** ramurile `main` (versiuni stabile), `develop` (integrare) și câte o ramură per membru; modificările intră doar prin pull request revizuit.

Tabelul: Calendarul sprinturilor

| Sprint | Perioada | Obiectiv |
|---|---|---|
| S0 | 28.10 – 08.11.2026 | mediul de lucru, scheletul aplicației, integrarea continuă |
| S1 | 09.11 – 22.11.2026 | diagramele UML, baza de date, contractele API |
| S2 | 23.11 – 06.12.2026 | Raportul Tehnic, primele entități |
| S3 | 07.12 – 20.12.2026 | autentificare, portofel, licitații, licitare live, paginile front-end |
| S4 | 04.01 – 17.01.2027 | decontare, notificări private, teste Postman, cloud, demonstrație |
