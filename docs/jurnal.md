# Jurnal – Live Auction App

## 2026-11-24 — Primul context salvat și evaluarea stării după S1

**Obiectiv:** să notez unde e proiectul la finalul S1 și ce trebuie corectat întâi.
**Făcut:**
- Am comparat codul de pe `develop` cu sarcinile S1 din `docs/team/D.md` → D-S1-01…06 sunt deschise; gateway-ul are `permitAll()`.
- Am verificat autorii commit-urilor de pe toate ramurile → toate sunt ale lui D.
- Am verificat Raportul Tehnic (`docs/raport-tehnic/src/`) → e draftul v0.1 din 27.10; cap. 9 descrie securitatea ca implementată.

**A picat / abandonat:**
- Obiectivele S1 (entități, CRUD, autentificare + JWT la gateway) — neîndeplinite la 22.11.

**Decizii:** niciuna nouă.
**Următorul pas:** revizuirea Raportului Tehnic pe capitole până pe 26.11 și rescrierea cap. 9–10.
**Conversație:** —

## 2026-11-26 — Echipa pe GitHub, Raportul cap. 9–10 și începutul D-S1-01

**Obiectiv:** numele și conturile echipei peste tot, Raportul corectat pentru predare, apoi primul task de cod al lui D.
**Făcut:**
- Numele M/K/A/R în README, ghiduri, Cartă, Raport, `team.toml`; 7 documente Word/PDF regenerate → `80b839b`.
- CODEOWNERS activat cu username-urile; `assign-issues.sh` → 131 de issues asignate (D 28, M 20, K 23, A 40, R 20), 0 neasignate.
- Conflictele din PR #144 rezolvate cu merge din `develop` (păstrat „Luncașu Răzvan” cu diacritice; binarele regenerate) → `ebaf2f0`; PR-ul a intrat apoi în `main`.
- Raport cap. 9: notă „model proiectat” + tabel cu 14 măsuri (5 implementate, 1 parțial, 8 proiectate); cap. 10: „Stadiul la data predării” → `3e44919`, urcat.
- D-S1-01: David a scris `Role` și `TransactionType` (corecte); `User.java` început.

**A picat / abandonat:**
- Primul commit cu nume („Luncasu Razvan”) a intrat în conflict cu PR-urile #137/#139 făcute deja pe `develop` — ramura nu era actualizată.
- PR #144 țintea `main`, nu `develop` → `main` e acum cu 7 commit-uri înaintea lui `develop`.

**Decizii:** David scrie codul, asistentul ghidează pe pași și face review; lucru în VS Code, prezentare în IntelliJ.
**Următorul pas:** David termină `User.java` (import-uri, 3 câmpuri, constructor, getteri, 2 setteri) și cere review.
**Conversație:** —

## 2026-12-02 — Ghidul de revizuire pentru Raportul Tehnic (termen amânat: diseară)

**Obiectiv:** colegii să își revizuiască și să predea capitolele din Raport înainte de predarea de diseară.
**Făcut:**
- Am verificat capitolele 1, 2, 4–8 față de repo → 17/17 diagrame există; afirmațiile despre Docker/Compose sunt corecte; 6 probleme găsite (cap. 4 trimite la „secțiunea 4.6” în loc de 4.7; ADR-005 citat, dar inexistent; board-ul GitHub Project descris, dar necreat; datele 30.11 depășite în cap. 2 și 7; cloud-ul din cap. 1 prezentat ca făcut; cap. 4/6 la prezent, deși codul nu e scris).
- `docs/raport-tehnic/GHID-REVIZUIRE.md` + link din README-ul Raportului; comentarii cu checklist în #85, #64, #42, #105; termen 20:00, asamblare până la 22:00.
- PR #146 `d/user-gateway` → `develop`, îmbinat → `develop` sincronizat cu `main` (divergența din PR #144 rezolvată).

**A picat / abandonat:**
- Termenul de 30.11 ratat: de pe 27.11 nu existase niciun commit pe Raport.
- `User.java` (D-S1-01) n-a avansat în această sesiune.

**Decizii:** termenul nou e diseară (coordonator); termenul intern 20:00 (David).
**Următorul pas:** D actualizează datele 30.11 / 26.11 din cap. 9–10, recitește rezumatul și abstractul, apoi asamblează Raportul după 20:00 și îl predă.
**Conversație:** —

## 2026-12-07 — Recuperare: sesiunea 29.10–05.11 (Docker, harta de lectură, fără aprobări)

Intrare scrisă retroactiv, la închiderea unei conversații lungi începute pe 29.10.

**Obiectiv:** Docker funcțional local, documentație mai ușor de parcurs, un flux de PR fără blocaje.
**Făcut:**
- Fișierele-socket blocate din `%LOCALAPPDATA%\Docker\run` → șterse prin WSL (`wsl -d docker-desktop -- rm -f /mnt/host/c/...`); procedura e acum în `docs/team/README.md`.
- Review de PM al documentației → secțiunea „Ce citești și când” (~40 min lectură esențială) în `docs/team/README.md` (`6347730`).
- Aprobarea obligatorie scoasă: GitHub 0 aprobări pe `main`/`develop`; `CONTRIBUTING.md`, ghidurile, Raportul cap. 2, Carta și `setup.sh` aliniate; Word/PDF regenerate (`cfe58e0`, PR #134 îmbinat pe 05.11).
- Verificat azi: `required_approving_review_count` = 0 pe `develop`; 5 colaboratori pe repo.

**A picat / abandonat:**
- Pornirea Docker Desktop și verificarea completă `docker compose up` — oprite de David; ulterior (02.12) MySQL din Compose rula `healthy`.
- Mutarea unor sarcini DevOps de la R la D — începută, apoi anulată complet la cererea lui David (fișiere și issues #97, #100, #108, #112 readuse la starea inițială).
- `git reset` a picat cât timp Word ținea `.docx`-urile deschise → am așteptat terminarea procesului.

**Decizii:** fără aprobare obligatorie pe PR-uri; R își păstrează sarcinile (David).
**Următorul pas:** `git merge origin/develop` pe `d/user-gateway` (5 commit-uri în urmă), apoi David continuă `User.java` (D-S1-01).
**Conversație:** sesiunea Claude Code `5046e4b6-e1de-42d6-9f75-269d5fcb5b98`
