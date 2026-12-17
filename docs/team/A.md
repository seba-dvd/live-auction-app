# Ghidul lui A — Product Owner · frontend

## 1. Pe scurt

- **Deții:**
  - `frontend/` (React 19 + TypeScript + Vite, `react-router-dom`, `@stomp/stompjs`);
  - backlog-ul de produs (`docs/product/backlog.md` și issues `type:story`);
  - diagrama de cazuri de utilizare.
- **Ramura ta:** `a/frontend`. PR-urile tale le revizuiește **K**.
- **Rolul de curs:** Product Owner. Prioritizezi backlog-ul, accepți poveștile la sprint review și pregătești scenariul de demo.
- **Ce s-a schimbat pe 07.12** ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)):
  - backend-ul are doar două servicii (user-service și auction-service), dar URL-urile tale rămân aceleași (`/api/...`, `/ws`);
  - utilizatorul e identificat prin `username`: `user.username` în `AuthContext`, `sellerUsername`, `highestBidderUsername`, `winnerUsername`, `bidderUsername` în răspunsuri; nu mai există un id numeric;
  - login-ul primește `{username, password}`.
- **Primele 3 acțiuni din S3:**
  1. revizuiește backlog-ul actualizat și adu prioritățile la planning (A-S3-01);
  2. structura aplicației și clientul API (A-S3-02);
  3. paginile de autentificare, imediat ce D are login-ul (A-S3-03).
- **Regula de aur:** în cod folosești **doar URL-uri relative** (`/api/...`, `/ws`). Vite (în dezvoltare) și nginx (în Docker) le trimit la gateway.

## 2. Rolul tău

| Responsabilitate | Frecvență |
|---|---|
| Ții backlog-ul la zi: povești noi, criterii „Dat fiind / Când / Atunci”, prioritate MoSCoW | săptămânal |
| Aduci prioritățile la sprint planning și explici fiecare poveste aleasă | prima zi a sprintului |
| Accepți sau respingi poveștile la sprint review, pe baza criteriilor de acceptanță | ultima zi a sprintului |
| Răspunzi la întrebările de produs ale echipei („cum trebuie să se comporte…?”) | continuu, în 24 h |
| Diagrama use case și descrierile cazurilor de utilizare | S1, apoi la schimbări |
| Scenariul de demonstrație (două browsere) și repetițiile lui | S3–S4 |

## 3. Ce deții

| Al tău | Doar prin PR, cu proprietarul ca reviewer |
|---|---|
| `frontend/**` | `frontend/Dockerfile` și `frontend/nginx.conf`, revizuite și de R |
| `docs/product/**`, `docs/uml/use-case.puml` | `docs/api-contracts.md` (M): dacă UI-ul are nevoie de un câmp nou, ceri schimbarea prin PR |

**Nu atinge** serviciile backend. Dacă un endpoint nu se comportă conform contractului, deschide un issue de tip bug pentru proprietarul lui.

## 4. Setup (o singură dată)

1. **Instalează:**
   - Git;
   - Docker Desktop cu WSL2;
   - Node.js 24 LTS (<https://nodejs.org/>, versiunea din `frontend/.nvmrc`);
   - VS Code (<https://code.visualstudio.com/>) sau IntelliJ IDEA;
   - Postman.
2. **Clonează și pornește:**
   ```bash
   git clone https://github.com/seba-dvd/live-auction-app.git
   cd live-auction-app
   git checkout a/frontend
   git merge origin/develop            # aduce arhitectura simplificată
   cp .env.example .env
   docker compose down -v              # o singură dată după 07.12: schemele s-au rescris
   docker compose up -d --build        # backend-ul complet (pentru tine, totul în Docker)
   cd frontend
   npm ci
   npm run dev                         # http://localhost:5173
   ```

## 5. Cum rulezi și testezi partea ta

- **Dezvoltare:**
  - backend-ul rulează în Docker, iar `npm run dev` pornește aplicația pe <http://localhost:5173>, cu hot reload;
  - Vite trimite `/api` și `/ws` la `http://localhost:8080` (`vite.config.ts`).
- **Verificare înainte de PR:** `npm run build` (verificare TypeScript + build) și `npm run lint`.
- **Ca în producție:** `docker compose up -d --build frontend`, apoi <http://localhost:3000> (nginx face proxy la gateway).
- **Fără backend gata:** lucrezi cu date mock într-un fișier `src/api/mock.ts`, cu aceeași formă ca în [api-contracts.md](../api-contracts.md). Comutarea se face cu o variabilă `VITE_USE_MOCKS=true` (Vite expune doar variabilele cu prefixul `VITE_`).
- **Testarea WebSocket-ului fără UI:** `tools/ws-test.html` (vezi ghidul lui R).

## 6. Plan pe sprinturi

Sprinturile S0–S2 s-au încheiat cu Raportul Tehnic. Pe 07.12 arhitectura s-a simplificat ([ADR-005](../decisions/ADR-005-arhitectura-simplificata.md)), iar sarcinile rămase s-au rescris mai jos, pentru S3 și S4. Issues-urile vechi s-au închis cu trimitere la ADR-005. Diagrama use case și capitolele tale din Raport sunt gata.

### S3 · Timp real & integrare (07.12–20.12)

- [ ] **A-S3-01 · Revizuiește backlog-ul actualizat și prioritizează S3**
  - **Ce:** verifici componentele și sprinturile țintă puse pe 07.12 în `docs/product/backlog.md`, ajustezi criteriile de acceptanță dacă e nevoie și aduci prioritățile la sprint planning.
  - **Gata când:** issues-urile `[US-nn]` au milestone-ul corect, iar echipa a acceptat ordinea la planning.
  - **Depinde de:** —
  - **Etichete:** `area:docs` `type:docs` `priority:must`
- [ ] **A-S3-02 · Structura aplicației: rute, AuthContext și clientul API**
  - **Ce:**
    - `AuthContext` (token și `user` cu `username`, persistate în `sessionStorage`), rute protejate cu întoarcere după login, meniul cu utilizatorul autentificat;
    - `src/api/client.ts`: un singur wrapper peste `fetch`, cu `Authorization: Bearer`, parsare JSON, erorile ProblemDetail transformate în `ApiError` (`status`, `code`, `detail`) și logout la 401.
  - **Gata când:** fără token, `/wallet` duce la `/login`, iar după login utilizatorul se întoarce la `/wallet`; toate apelurile trec prin wrapper.
  - **Depinde de:** —
  - **Etichete:** `area:frontend` `type:feature` `priority:must`
- [ ] **A-S3-03 · Autentificare și înregistrare**
  - **Ce:** formulare cu validare în client (aceleași reguli ca în contract) și apeluri reale prin gateway.
  - **Gata când:** US-01 și US-02 sunt acceptate; erorile `USERNAME_TAKEN`, `EMAIL_TAKEN` și `INVALID_CREDENTIALS` sunt afișate clar.
  - **Depinde de:** A-S3-02, D-S3-04.
  - **Etichete:** `area:frontend` `type:feature` `priority:must`
- [ ] **A-S3-04 · Lista și detaliile licitațiilor**
  - **Ce:**
    - lista cu tab-uri SCHEDULED / ACTIVE / ENDED și paginare (`GET /api/auctions`);
    - pagina de detalii: galeria, descrierea, prețurile, istoricul ofertelor (`GET /api/bids/auction/{id}`) și cronometrul calculat cu `serverTime` (§7.3).
  - **Gata când:** US-03 și US-04 sunt acceptate, inclusiv stările de încărcare, listă goală și eroare.
  - **Depinde de:** K-S3-04, M-S3-03 (până atunci, date mock în forma din contract).
  - **Etichete:** `area:frontend` `type:feature` `priority:must`
- [ ] **A-S3-05 · Crearea licitației și fotografiile**
  - **Ce:** formularul cu validări (start < sfârșit, durata maximă 7 zile), `POST /api/auctions`, apoi `POST /api/auctions/{id}/photos` (`FormData` cu câmpul `files`) și previzualizarea fotografiilor.
  - **Gata când:** US-05 și US-06 sunt acceptate.
  - **Depinde de:** K-S3-03, K-S3-05.
  - **Etichete:** `area:frontend` `type:feature` `priority:must`
- [ ] **A-S3-06 · Pagina live: STOMP, cronometru sincronizat și formularul de ofertă**
  - **Ce:**
    - `src/api/realtime.ts` (§7.3): abonarea la `/topic/auctions/{id}`, cu deconectare la ieșire (cleanup în `useEffect`);
    - `BID_PLACED` actualizează prețul, istoricul și sfârșitul (inclusiv la prelungire); offset-ul se recalculează din fiecare `serverTime`;
    - când cronometrul ajunge la zero, reîncarci detaliile prin REST (statusul devine `ENDED`);
    - formularul cu suma minimă sugerată și mesajele pentru `BID_TOO_LOW`, `OWN_AUCTION`, `AUCTION_NOT_ACTIVE`, `INSUFFICIENT_FUNDS`.
  - **Gata când:** US-07, US-08, US-09 și US-11 sunt acceptate; în două browsere, o ofertă apare în celălalt în cel mult o secundă.
  - **Depinde de:** M-S3-04, R-S3-04.
  - **Etichete:** `area:frontend` `type:feature` `priority:must`
- [ ] **A-S3-07 · Pagina portofelului**
  - **Ce:** soldul, suma rezervată și suma disponibilă, istoricul paginat și formularul de alimentare.
  - **Gata când:** US-13 și US-14 sunt acceptate.
  - **Depinde de:** D-S3-05.
  - **Etichete:** `area:frontend` `type:feature` `priority:must`

### S4 · Cloud & final (04.01–17.01)

- [ ] **A-S4-01 · Sfârșitul licitației și notificările private**
  - **Ce:**
    - `AUCTION_ENDED` pe pagina live afișează câștigătorul și prețul final;
    - o singură conexiune autentificată (JWT în `connectHeaders`), în layout, abonată la `/user/queue/notifications`;
    - toast-uri cu link spre licitație pentru `OUTBID`, `AUCTION_WON` și `AUCTION_SOLD`.
  - **Gata când:** US-10, US-12 și US-16 sunt acceptate.
  - **Depinde de:** R-S4-01.
  - **Etichete:** `area:frontend` `type:feature` `priority:should`
- [ ] **A-S4-02 · Licitațiile și ofertele mele**
  - **Ce:** o pagină cu două tab-uri: `GET /api/auctions/mine` și `GET /api/bids/mine`, paginat.
  - **Gata când:** US-15 e acceptată.
  - **Depinde de:** K-S3-03, M-S4-02.
  - **Etichete:** `area:frontend` `type:feature` `priority:should`
- [ ] **A-S4-03 · Finisare și build-ul de producție**
  - **Ce:** fiecare pagină are stările de încărcare, gol și eroare; layout-ul funcționează pe telefon (360 px); verifici cu R `frontend/Dockerfile` și `nginx.conf` (fallback SPA, proxy `/api` și `/ws`) pe <http://localhost:3000>.
  - **Gata când:** toate paginile, inclusiv refresh pe `/auctions/5`, merg din containerul nginx, pe desktop și pe mobil.
  - **Depinde de:** —
  - **Etichete:** `area:frontend` `type:feature` `priority:should`
- [ ] **A-S4-04 · Scenariul de demo, acceptanța și repetiția**
  - **Ce:**
    - pașii exacți ai demo-ului cu două browsere, conturile de test și datele inițiale (cu folderul Postman „Demo setup” al lui R);
    - parcurgi criteriile tuturor poveștilor Must și Should în mediul din cloud și închizi sau redeschizi issues-urile;
    - două repetiții cronometrate și un video de rezervă, dacă rețeaua cade.
  - **Gata când:** toate poveștile Must sunt acceptate, iar demo-ul încape în timpul alocat.
  - **Depinde de:** R-S4-05.
  - **Etichete:** `area:docs` `type:docs` `priority:must`

## 7. Specificație tehnică

### 7.1 Ce consumi (toate prin `/api` și `/ws`, relativ)

| Pagina | Endpoint-uri | Contract |
|---|---|---|
| `/login`, `/register` | `POST /api/auth/login`, `POST /api/auth/register` | [§5.1–5.2](../api-contracts.md#5-user-service-api-public) |
| `/` | `GET /api/auctions?status&page&size&sort` | §6.4 |
| `/auctions/:id` | `GET /api/auctions/{id}`, `GET /api/bids/auction/{id}`, `POST /api/bids`, STOMP `/topic/auctions/{id}` | §6.5, §7.1–7.2, §9 |
| `/auctions/new` | `POST /api/auctions`, `POST /api/auctions/{id}/photos` | §6.1–6.2 |
| `/wallet` | `GET /api/wallet`, `GET /api/wallet/transactions`, `POST /api/wallet/top-up` | §5.6–5.8 |
| global | STOMP `/user/queue/notifications` (cu JWT) | §9 |

**Structura recomandată:**
- `src/api/`: `client.ts`, `auth.ts`, `auctions.ts`, `bids.ts`, `wallet.ts`, `realtime.ts`, `types.ts` (tipurile din contracte);
- `src/context/AuthContext.tsx`;
- `src/pages/`: o pagină per rută;
- `src/components/`: `AuctionCard`, `Countdown`, `BidForm`, `BidHistory`, `Toasts`.

### 7.2 Erori

Răspunsurile de eroare au forma ProblemDetail:

```json
{ "status": 409, "detail": "...", "code": "INSUFFICIENT_FUNDS" }
```

Afișezi un mesaj în română ales după `code`, nu textul din `detail`. Un 401 pe o cerere protejată înseamnă token expirat: faci logout și redirecționezi la `/login`.

### 7.3 Codul care previne greșelile clasice

**Conexiunea STOMP relativă la pagină și cronometrul sincronizat cu serverul.** Codul a fost verificat cu `tsc`, cu setările proiectului:

```ts
import { Client, type IMessage } from '@stomp/stompjs'

export type AuctionEvent = {
  type: string
  auctionId: number
  serverTime: string
  data: Record<string, unknown>
}

export function connectToAuction(
  auctionId: number,
  token: string | null,
  onEvent: (event: AuctionEvent) => void,
): Client {
  const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
  const client = new Client({
    brokerURL: `${protocol}://${window.location.host}/ws`, // relative to the page: Vite / nginx proxy it
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    reconnectDelay: 3000,
  })
  client.onConnect = () => {
    client.subscribe(`/topic/auctions/${auctionId}`, (message: IMessage) =>
      onEvent(JSON.parse(message.body) as AuctionEvent),
    )
  }
  client.activate()
  return client // call client.deactivate() when the page unmounts (useEffect cleanup)
}

// > 0 when the server clock is ahead of the browser clock
export function clockOffsetMs(serverTime: string): number {
  return Date.parse(serverTime) - Date.now()
}

export function remainingMs(endTime: string, offsetMs: number): number {
  return Math.max(0, Date.parse(endTime) - (Date.now() + offsetMs))
}
```

### 7.4 Decizii și capcane

- **Nu scrie niciodată `http://localhost:8080` în cod.** Totul e relativ. Altfel aplicația nu mai merge în Docker și în cloud.
- **Fără conexiuni duble:**
  - `StrictMode` montează componentele de două ori în dezvoltare, deci cleanup-ul din `useEffect` (`client.deactivate()`) e obligatoriu;
  - fă o singură conexiune pentru notificările private (în layout), nu una per pagină.
- **După reconectare** reîncarci prin REST detaliile și istoricul, ca să nu pierzi evenimente.
- **Cronometrul** folosește `endTime` din cel mai recent eveniment, pentru că anti-sniping-ul îl schimbă.
- **Fotografiile** se trimit cu `FormData` (fără `Content-Type` setat manual), câmpul `files`, cel mult 5.
- **Tokenul** stă în memorie plus `sessionStorage` (nu `localStorage`), iar la logout îl ștergi.
- **TypeScript 7:** proiectul are `verbatimModuleSyntax`, deci importurile de tipuri se scriu `import { type X }`.

## 8. Dependențe

| Aștepți de la | Ce | Cum te deblochezi |
|---|---|---|
| D | login, register, portofel, gateway cu JWT | date mock + un token fals în `AuthContext` |
| K | listele, detaliile, crearea, fotografiile | date mock în forma din contract |
| M | ofertele, istoricul | mock + formularul care afișează erorile simulate |
| R | WebSocket-ul prin gateway și notificările | `tools/ws-test.html` + oferte plasate din Postman |

| Așteaptă de la tine | Ce | Când |
|---|---|---|
| echipa | prioritățile fiecărui sprint, acceptanța poveștilor | la fiecare sprint |
| D | scenariul de demo | S4 |

## 9. Documentație

| Ce | Fișier | Termen |
|---|---|---|
| Backlog-ul (componente, sprinturi țintă, criterii) | `docs/product/backlog.md` | prima zi din S3, apoi continuu |
| Diagrama use case (la schimbări de produs) | `docs/uml/use-case.puml` | la schimbări |
| Scenariul de demo | `docs/product/` | S4 |

## 10. Git zilnic

```bash
git checkout a/frontend
git fetch origin && git merge origin/develop
cd frontend && npm ci          # după merge, dacă package-lock.json s-a schimbat
# ... lucrezi ...
npm run build && npm run lint
git add frontend/ docs/product/
git commit -m "feat(frontend): live bid history with synced countdown"
git push origin a/frontend
gh pr create --base develop --head a/frontend --title "feat(frontend): live auction page" --body "Closes #<nr>"
```

**Conflicte de merge:** [CONTRIBUTING §5](../../CONTRIBUTING.md#5-conflicte-de-merge). Dacă conflictul e în `package-lock.json`, acceptă versiunea din `develop`, rulează `npm install`, apoi comite lock-ul regenerat.

## 11. Definition of Done

- [ ] `npm run build` și `npm run lint` trec;
- [ ] criteriile „Dat fiind / Când / Atunci” ale poveștii sunt îndeplinite;
- [ ] pagina are stări de încărcare, gol și eroare;
- [ ] doar URL-uri relative; nu există secrete în cod;
- [ ] PR-ul are CI-ul verde;
- [ ] funcționează și pe <http://localhost:3000> (nginx).

## 12. Resurse și ajutor

- **React:** <https://react.dev/learn>
- **React Router:** <https://reactrouter.com/>
- **Vite, server proxy:** <https://vite.dev/config/server-options#server-proxy>
- **STOMP.js:** <https://stomp-js.github.io/guide/stompjs/using-stompjs-v5.html>
- **TypeScript:** <https://www.typescriptlang.org/docs/>
- **User stories și criterii de acceptanță:** Scrum Guide (<https://scrumguides.org>)
- **Pe cine întrebi:**
  - contractele API: **M**;
  - login, JWT și portofel: **D**;
  - licitațiile și fotografiile: **K**;
  - WebSocket, nginx și Docker: **R**;
  - procesul Scrum și board-ul: **K**.
- **Dacă folosești un asistent AI:** pune-l să citească întâi ghidul acesta, `docs/api-contracts.md` și convențiile din `CONTRIBUTING.md` §6a.
- **Interfața:** regulile de stil, textele, stările paginilor și testul cu utilizatori sunt în [ui-ux.md](ui-ux.md).
