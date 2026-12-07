# Diagrame UML

**Sursele sunt în PlantUML** (fișiere `.puml` text, ușor de revizuit în PR). Imaginile PNG generate stau în [../diagrams/png/](../diagrams/png/) și se comit împreună cu sursa. Diagramele descriu arhitectura din [ADR-005](../decisions/ADR-005-arhitectura-simplificata.md): api-gateway, user-service și auction-service.

**Cerințele cursului:**
- **în Raportul Tehnic** (Lecția 4, slide 18): diagrama de clase, diagrama cazurilor de utilizare și structura bazei de date;
- **notația** (Lecția 1, slide-urile 8–11 și 22; Lecția 4, slide 17): rezumată mai jos;
- **opționale:** diagramele de activitate și de componente.

Le avem pe toate, plus diagrame de secvență, de stări și de implementare.

| Diagramă | Sursă | Imagine | Proprietar |
|---|---|---|---|
| Cazuri de utilizare | [use-case.puml](use-case.puml) | [PNG](../diagrams/png/use-case.png) | A |
| Clase: modelul de domeniu (entitățile ambelor servicii) | [class-diagram.puml](class-diagram.puml) | [PNG](../diagrams/png/class-diagram.png) | M (asamblează, cu input de la D și K) |
| Clase: user-service (controller, service, repository, config) | [class-user-service.puml](class-user-service.puml) | [PNG](../diagrams/png/class-user-service.png) | D |
| Clase: auction-service (modulele auction, bid, live, client) | [class-auction-service.puml](class-auction-service.puml) | [PNG](../diagrams/png/class-auction-service.png) | K (bid: M, live: R) |
| Componente | [component.puml](component.puml) | [PNG](../diagrams/png/component.png) | M |
| Implementare (deployment) | [deployment.puml](deployment.puml) | [PNG](../diagrams/png/deployment.png) | R |
| Secvență: autentificare | [sequence-login.puml](sequence-login.puml) | [PNG](../diagrams/png/sequence-login.png) | D |
| Secvență: plasare ofertă | [sequence-place-bid.puml](sequence-place-bid.puml) | [PNG](../diagrams/png/sequence-place-bid.png) | M |
| Secvență: închidere și decontare | [sequence-auction-close.puml](sequence-auction-close.puml) | [PNG](../diagrams/png/sequence-auction-close.png) | K |
| Activitate: ciclul de viață | [activity-auction-lifecycle.puml](activity-auction-lifecycle.puml) | [PNG](../diagrams/png/activity-auction-lifecycle.png) | K |
| Stări: licitație | [state-auction.puml](state-auction.puml) | [PNG](../diagrams/png/state-auction.png) | K |
| Structura bazei de date (tabele și relații) | [../database/](../database/README.md) | `er-*.png` | K (schema `user_db`: D) |

Fișierele care încep cu `_` (`_style.puml`, `_er-style.puml`) nu sunt diagrame: conțin stilul comun și sunt incluse de celelalte.

## Notația folosită (ca la curs)

- **Clase** (Lecția 1, slide-urile 8–9):
  - fiecare clasă are trei compartimente: nume, atribute, operații (un compartiment gol rămâne vizibil);
  - vizibilitate `+` public, `-` privat, `#` protejat;
  - `atribut : Tip`, `operație(param : Tip) : TipReturnat`;
  - multiplicități `1`, `0..1`, `0..*`, `1..*`, `0..5`;
  - relații: asociere (linie continuă; săgeata arată navigabilitatea), compoziție (romb plin), moștenire și realizare (triunghi gol, cu linie continuă, respectiv punctată), dependență (linie punctată cu săgeată deschisă și stereotip, de exemplu `<<ref. logică>>`);
  - entitățile apar o singură dată, în modelul de domeniu; diagramele pe servicii arată doar clasele aplicației.
- **Cazuri de utilizare** (Lecția 1, slide-urile 10–11):
  - actorii stau în afara dreptunghiului sistemului;
  - asocierea actor–caz de utilizare e o linie simplă, fără săgeată;
  - generalizarea actorilor: triunghi gol spre actorul general;
  - `<<include>>`: săgeată punctată de la cazul de bază spre cel inclus;
  - `<<extend>>`: săgeată punctată de la extensie spre cazul de bază, cu condiția între paranteze drepte.
- **Baza de date** (Lecția 1, slide 22; Lecția 4, slide 17), ca în MySQL Workbench:
  - toate coloanele, cu tipul SQL;
  - cheie = cheie primară; roșu = cheie străină; albastru = coloană; violet = referință logică spre cealaltă schemă (fără cheie străină);
  - ◆ plin = NOT NULL, ◇ gol = poate fi NULL;
  - relații crow's foot (1:1, 1:n): linie continuă pentru o cheie străină, linie punctată pentru o referință logică;
  - diagramele pe schemă au un compartiment separat cu indecșii și constrângerile (UNIQUE, CHECK, INDEX).

## Cum modifici o diagramă

1. Editezi fișierul `.puml`. Extensia IntelliJ **PlantUML Integration** arată preview-ul live; alternativ, <https://www.plantuml.com/plantuml> (nu pune acolo date sensibile). Numele imaginii vine din `@startuml <nume>`: păstrează-l egal cu numele fișierului.
2. Regenerezi imaginile din rădăcina repo-ului: `bash tools/diagrams/render.sh` (doar Java 21; la prima rulare descarcă PlantUML ~13 MB). Pentru o singură diagramă: `bash tools/diagrams/render.sh docs/uml/use-case.puml`.
3. Faci commit cu ambele fișiere (`.puml` + `.png`) în același PR.
4. Pentru Raportul Tehnic, documentul Word se regenerează cu `bash tools/docgen/build.sh` (vezi [tools/docgen/README.md](../../tools/docgen/README.md)).
