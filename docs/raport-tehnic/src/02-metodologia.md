<!-- Responsabil: K (Scrum Master). Cerința (a): modelul de dezvoltare ales și descrierea lui. Versiunea 2 (07.12.2026). -->

# Metodologia de dezvoltare

## Alegerea modelului

Echipa a comparat modelele de dezvoltare prezentate la curs [1], ținând cont de specificul proiectului: cinci membri cu roluri diferite, termene intermediare fixe și cerințe care se clarifică pe parcurs.

Tabelul: Comparația modelelor de dezvoltare

| Model | Potrivire pentru proiect |
|---|---|
| Waterfall (cascadă) | slabă: integrarea și testarea vin abia la final, iar schimbările târzii sunt costisitoare |
| Agile / Scrum | foarte bună: increment funcțional la fiecare sprint, roluri clare, adaptare după feedback |
| DevOps | complementară: integrarea continuă și containerele se folosesc în interiorul sprinturilor |
| Rapid Application Development | parțială: prototipare rapidă, dar fără procese pentru coordonarea a cinci persoane |

**Decizia:** echipa lucrează după **Scrum** [2] și folosește **practici DevOps** pentru calitatea tehnică: integrare continuă, containere Docker și livrare în cloud. Adaptarea după feedback a fost pusă în practică la începutul sprintului S3: după observațiile coordonatorului la prima versiune a acestui raport, arhitectura a fost simplificată (capitolul 4), iar backlog-ul a fost replanificat.

## Scrum în echipă

- **Roluri Scrum:** Product Owner (A), Scrum Master (K) și echipa de dezvoltare, formată din toți cei cinci membri. Rolurile suplimentare cerute de curs sunt descrise în capitolul 3.
- **Evenimente:** sprinturi de două săptămâni, cu sprint planning la început, sprint review și retrospectivă la final, plus stand-up asincron în chatul echipei.
- **Product backlog:** issues GitHub de tip `type:story`, cu criterii de acceptanță „Dat fiind / Când / Atunci” și prioritate MoSCoW.
- **Sprint backlog:** issues-urile din milestone-ul sprintului, etichetate cu responsabilul (`owner:*`) și zona de cod (`area:*`).
- **Increment:** codul integrat pe ramura `main` la finalul sprintului, marcat cu un tag de versiune.

**Definition of Done.** O sarcină este gata când codul compilează și testele trec, criteriile de acceptanță sunt îndeplinite, pull request-ul are CI-ul verde, contractele API sunt actualizate și funcționalitatea rulează în Docker Compose.

## Calendarul sprinturilor

Tabelul: Calendarul sprinturilor

| Sprint | Perioada | Obiectiv |
|---|---|---|
| S0, Pregătire | 28.10 – 08.11.2026 | mediul de lucru, scheletul aplicației, CI; prezentarea temei și a rolurilor |
| S1, Proiectare | 09.11 – 22.11.2026 | diagramele UML, baza de date, contractele API |
| S2, Raportul Tehnic | 23.11 – 06.12.2026 | Raportul Tehnic (02.12); începutul implementării entităților |
| S3, Fluxurile de bază | 07.12 – 20.12.2026 | arhitectura simplificată; autentificare, portofel, licitații, licitare live |
| S4, Finalizare | 04.01 – 17.01.2027 | decontare, notificări private, teste, Postman, cloud, demonstrație |

## Fluxul de lucru cu Git

- Codul stă într-un singur depozit GitHub (monorepo), cu ramurile `main` (versiuni stabile), `develop` (integrare) și câte o ramură personală per membru.
- Modificările intră în `develop` și `main` doar prin pull request cu CI verde; force-push-ul și ștergerea ramurilor sunt interzise.
- Mesajele de commit respectă convenția Conventional Commits, de exemplu `feat(bid): place bid with pessimistic lock`, iar fiecare pull request închide issue-ul lui prin `Closes #…`.
