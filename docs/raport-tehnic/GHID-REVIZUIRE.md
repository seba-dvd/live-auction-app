# Raportul Tehnic: revizuirea de diseară (02.12.2026)

Raportul se predă **diseară**. Fiecare capitol are deja o versiune completă (v0.1), deci **nu scrii de la zero**: citești capitolul tău, corectezi ce e greșit sau depășit și confirmi că îl poți susține la prezentare.

| Ce | Până la |
|---|---|
| Capitolul tău revizuit, pe GitHub (PR sau comentariu în issue) | **ora 20:00** |
| D asamblează, regenerează Word/PDF și trimite documentul pe chat | ora 22:00 |
| Predarea către coordonator | diseară |

## Cine ce revizuiește

| Membru | Capitole | Issue |
|---|---|---|
| Nicolescu Andreas (A) | 1 Descrierea aplicației, 5 Cazuri de utilizare | #85 |
| Kubanda Andrei (K) | 2 Metodologia, 7 Baza de date | #64 |
| Mituleci Tudor (M) | 4 Arhitectura, 6 Diagrama de clase | #42 |
| Luncașu Răzvan (R) | 8 Infrastructura | #105 |
| Pilat David Sebastian (D) | 3, 9, 10, acronime, bibliografie, rezumat; asamblarea | #18 |

## Ce verifici în capitolul tău (toți)

1. **Corectitudinea:** tot ce scrie se potrivește cu ce am decis în echipă și cu repo-ul (porturi, nume de tabele, endpoint-uri, versiuni).
2. **„Proiectat” vs „implementat”:** codul de business nu e scris încă. Unde textul descrie ceva ca deja făcut, dar e doar planificat, reformulează („este proiectat să…”, „va fi implementat în S3”), la fel ca în capitolul 9.
3. **Date depășite:** termenul de 30.11 s-a schimbat; nu lăsa date care au trecut ca și cum ar urma.
4. **Poți explica totul:** la prezentare te poate întreba coordonatorul despre orice rând din capitolul tău. Dacă nu înțelegi ceva, întreabă în chat acum, nu atunci.
5. **Forma:** diacritice, fără numerotare manuală a titlurilor, figurile și tabelele cu legendă (convențiile sunt în [README](README.md#cum-lucrezi-la-capitolul-tău)).

## Ce am găsit deja, pe capitole

**Capitolul 1 (A)**
- Tabelul „Cerințele disciplinei”: rândul „Implementare în cloud” descrie livrarea automată ca existentă. E planificată pentru S3–S4: adaugă „(planificat, S3–S4)”.
- Verifică tabelul de funcționalități față de backlog-ul din `docs/product/backlog.md` (priorități Must/Should).

**Capitolul 5 (A)**
- Deschide `docs/diagrams/png/use-case.png` și verifică că relațiile include/extend descrise în text apar exact așa în diagramă.

**Capitolul 2 (K)**
- „Sprint backlog: … vizibile pe board-ul GitHub Project”: board-ul nu a fost creat. Fie scrii că sprint backlog-ul e urmărit prin milestone-urile și etichetele issues-urilor, fie îl creăm până la prezentare.
- Calendarul: la S2 scrie „Raport Tehnic (30.11)”; actualizează cu termenul nou.
- Evenimentele Scrum: descrie-le cum le facem efectiv (stand-up-ul în chat, planning, review). Dacă unele nu au avut loc, nu le prezenta ca rutină.

**Capitolul 7 (K)**
- „Prima versiune (`V1__init.sql`) poate fi modificată până la 30.11.2026”: data a trecut. Reformulează: „a fost înghețată la 30.11.2026; orice schimbare se face printr-o migrație nouă (`V2__…`)”.

**Capitolul 4 (M)**
- Primul paragraf trimite la „secțiunea 4.6”, dar „Alternative considerate” este **4.7** (4.6 este „Comunicarea în timp real”).
- Fluxul de plasare a ofertei și ciclul de viață sunt descrise la prezent. Adaugă la începutul capitolului o frază că arhitectura descrisă este cea proiectată, iar implementarea urmează în S2–S3.

**Capitolul 6 (M)**
- Aceeași notă: diagramele de clase arată proiectarea. Spune asta explicit în secțiunea „Convenții”.

**Capitolul 8 (R)**
- „Alegerea furnizorului este documentată în ADR-005”: ADR-005 nu există. Fie scrii pe scurt ADR-005 în `docs/decisions/` (șablonul e `ADR-000-template.md`), fie reformulezi: „va fi documentată în ADR-005 (S3)”.
- Restul (Dockerfile-uri, Compose, limite de memorie, healthcheck-uri) e verificat și corect.

## Cum trimiți modificările

**Varianta recomandată (Git):**
```bash
git fetch origin
git checkout <ramura-ta>             # m/bidding, k/auction, a/frontend, r/devops
git merge origin/develop             # ia ultima versiune a capitolelor
# editezi docs/raport-tehnic/src/<capitolul-tău>.md
git add docs/raport-tehnic/src/
git commit -m "docs(raport): review chapter <n>"
git push origin <ramura-ta>
gh pr create --base develop --title "docs(raport): chapter <n>" --body "Closes #<issue>"
```
**Nu rula** `tools/docgen/build.sh`: documentul Word îl regenerează D la asamblare (are nevoie de Word și Python configurate).

**Varianta rapidă (dacă Git îți ia prea mult timp diseară):** scrie în issue-ul tău, ca un comentariu, ce trebuie schimbat („la linia X, înlocuiește … cu …”). D aplică modificările.

**În ambele cazuri:** scrie în chat „cap. <n> gata” când ai terminat.
