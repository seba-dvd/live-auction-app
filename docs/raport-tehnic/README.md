# Raport Tehnic: Proiectare (Tema 1, versiunea 3)

**Livrabilul de evaluare pe parcurs al cursului.** Prima versiune (02.12.2026) a primit 5 observații de la coordonator. **Versiunea 3 (07.12.2026)** le rezolvă astfel (versiunea 2, de 40 de pagini, a fost scurtată în aceeași zi la **11 pagini**):

| Observația coordonatorului | Ce s-a schimbat |
|---|---|
| 1. Prea multă informație redundantă | 11 pagini în loc de 65: 8 capitole scurte, doar diagramele cerute (componente, use case, clase, baza de date); detaliile rămân în `docs/` (contracte, arhitectură, ADR-uri) |
| 2. Arhitectura e prea complexă | două microservicii, user-service și auction-service, în spatele api-gateway ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)) |
| 3. Diagrama de clase nu respectă Lecția 1 (slide-urile 8–11) | clase cu trei compartimente, atribute și operații tipizate, relații cu multiplicități; use case cu asocieri simple, `<<include>>` și `<<extend>>` ([docs/uml/](../uml/README.md)) |
| 4. Baza de date: tabele și relații | diagrame în stil MySQL Workbench, cu toate coloanele, cheile și relațiile ([docs/database/](../database/README.md)) |
| 5. Spring Security: `users` și `authorities` ca în Lecția 4, slide 17 | exact coloanele și tipurile din slide, folosite de `JdbcUserDetailsManager`; datele de profil stau separat, în `user_profiles` (1:1) |

**Conținut cerut de curs** (Lecția 4, slide 18):
- (a) modelul de dezvoltare ales și descrierea lui;
- (b) rolurile și responsabilitățile din echipă;
- (c) structura bazei de date cu relațiile dintre tabele;
- (d) modelarea arhitecturii: diagrama de clase și diagrama use case.

**Formatul** respectă șablonul UNITBV (`Documentatie_Licenta.docx`):
- font UT Sans;
- capitole numerotate automat;
- figuri, tabele și coduri cu legendă („Figura N”, „Tabelul N”, „Codul N”);
- bibliografie cu `[n]`;
- antet diferit pe paginile pare și impare.

| Fișier | Conținut |
|---|---|
| [Raport_Tehnic_Proiectare.docx](Raport_Tehnic_Proiectare.docx) | documentul Word generat: **ce se predă** |
| [Raport_Tehnic_Proiectare.pdf](Raport_Tehnic_Proiectare.pdf) | exportul PDF |
| [src/](src/) | sursele Markdown, câte un fișier per capitol; **aici se editează** |
| [document.toml](document.toml) | titlul, coperta, ordinea capitolelor |

Instrucțiunile de revizuire pentru prima versiune (02.12) au rămas în [GHID-REVIZUIRE.md](GHID-REVIZUIRE.md); ele se referă la capitolele din versiunea 1.

## Capitole și responsabili

| Nr. | Capitol | Fișier sursă | Responsabil | Cerință curs |
|---|---|---|---|---|
| 1 | Descrierea aplicației | `src/01-descrierea-aplicatiei.md` | A | — |
| 2 | Metodologia de dezvoltare | `src/02-metodologia.md` | K | (a) |
| 3 | Roluri și responsabilități | `src/03-roluri.md` | D | (b) |
| 4 | Arhitectura sistemului: componente, comunicare, oferta, securitate, infrastructură | `src/04-arhitectura.md` | M | (d) |
| 5 | Diagrama cazurilor de utilizare | `src/05-cazuri-de-utilizare.md` | A | (d) |
| 6 | Diagrama de clase | `src/06-diagrama-de-clase.md` | M, cu input de la D și K | (d) |
| 7 | Structura bazei de date | `src/07-baza-de-date.md` | K | (c) |
| 8 | Concluzii și stadiu | `src/08-concluzii.md` | D | — |
| — | Bibliografie | `src/90-bibliografie.md` | D | — |

## Cum lucrezi la capitolul tău

1. Pe ramura ta, editezi `src/<capitol>.md`.
2. **Diagramele** le modifici în `docs/uml/*.puml` sau `docs/database/*.puml` și le regenerezi cu `bash tools/diagrams/render.sh`.
3. Regenerezi documentul Word cu `bash tools/docgen/build.sh raport` (detalii în [tools/docgen/README.md](../../tools/docgen/README.md)) și îl verifici vizual.
4. PR către `develop` cu D ca reviewer.

**Convenții Markdown pentru generator:**
- `# Titlu` = capitol, `##` = subcapitol, `###` = secțiune. Nu le numerota manual: Word le numerotează automat.
- **Figuri:** `![Legenda figurii](../../diagrams/png/nume.png)`. Legenda devine „Figura N. Legenda figurii”.
- **Figuri late:** cu `{landscape}` după imagine, figura apare pe o pagină orientată orizontal.
- **Tabele:** paragraful `Tabelul: Legenda tabelului` pus imediat **înaintea** unui tabel Markdown devine legenda tabelului.
- **Cod:** paragraful `Codul: Legenda codului` pus imediat **după** un bloc de cod devine legenda codului.
- **Citări:** `[3]`, cu intrarea corespunzătoare în `src/90-bibliografie.md`.

## Asamblare și predare (D)

- [x] 02.12.2026: versiunea 1 predată; observațiile coordonatorului primite.
- [x] 07.12.2026: versiunea 2 scrisă după observații, cu arhitectura și diagramele refăcute.
- [x] 07.12.2026: versiunea 3, scurtată la 11 pagini (maximum 12): capitolele curg unul după altul, fără liste de figuri, acronime, rezumat și abstract.
- [ ] Documentul se regenerează, iar cuprinsul și listele se actualizează (scriptul o face automat prin Word).
- [ ] Verificări: diacritice, legende, numerotarea figurilor, bibliografie, antet și subsol; maximum 12 pagini.
- [ ] Fontul **UT Sans** e instalat pe calculatorul care exportă PDF-ul (fonturile se descarcă de pe intranet.unitbv.ro).
- [ ] Retrimiterea la coordonator (.docx și .pdf), cu un mesaj scurt despre cum a fost rezolvată fiecare observație.
